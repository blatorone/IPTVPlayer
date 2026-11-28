import Foundation

struct Channel: Codable, Hashable, Identifiable {
    var name: String
    var command: String
    var genreId: String?
    var logo: String?
    var direct: Bool
    var streamId: String?
    var number: Int?
    var id: String { "\(streamId ?? name)|\(command)" }
}

struct Genre: Codable, Hashable, Identifiable {
    var id: String
    var name: String
}

enum PortalError: LocalizedError {
    case address, handshake, blocked, status(Int), noChannels, noLink

    var errorDescription: String? {
        switch self {
        case .address: return "Die Portaladresse ist ungültig."
        case .handshake: return "Das Portal antwortet nicht wie erwartet."
        case .blocked: return "Das Portal hat den Zugang gesperrt (MAC nicht freigeschaltet oder abgelaufen)."
        case .status(let code): return "Das Portal meldet HTTP \(code)."
        case .noChannels: return "Das Portal liefert keine Sender."
        case .noLink: return "Das Portal liefert keinen Stream-Link."
        }
    }
}

/// Stalker / MAG portal client, following StalkerPortal.kt of the Android app.
actor StalkerClient {
    let portal: Portal
    private let mac: String
    private let endpoints: [URL]
    private var endpoint: URL
    private var token: String?
    private let session: URLSession

    init(portal: Portal) throws {
        self.portal = portal
        mac = StalkerClient.normalizeMac(portal.mac)
        endpoints = try StalkerClient.endpoints(for: portal.address)
        endpoint = endpoints[0]
        let configuration = URLSessionConfiguration.ephemeral
        configuration.timeoutIntervalForRequest = 15
        configuration.httpShouldSetCookies = false
        session = URLSession(configuration: configuration, delegate: NoRedirects(), delegateQueue: nil)
    }

    static func normalizeMac(_ value: String) -> String {
        let hex = value.uppercased().filter { $0.isHexDigit }
        guard hex.count == 12 else { return value.uppercased() }
        return stride(from: 0, to: 12, by: 2).map { i in
            String(hex[hex.index(hex.startIndex, offsetBy: i)..<hex.index(hex.startIndex, offsetBy: i + 2)])
        }.joined(separator: ":")
    }

    /// portal.php, server/load.php or stalker_portal/server/load.php below the given address.
    static func endpoints(for address: String) throws -> [URL] {
        guard var components = URLComponents(string: address.trimmingCharacters(in: .whitespaces)),
              let scheme = components.scheme, ["http", "https"].contains(scheme), components.host != nil else {
            throw PortalError.address
        }
        var path = components.path
        while path.hasSuffix("/") { path.removeLast() }
        for suffix in ["/index.html", "/c"] where path.hasSuffix(suffix) { path.removeLast(suffix.count) }
        let paths: [String]
        if path.hasSuffix(".php") { paths = [path] }
        else if path.hasSuffix("/stalker_portal") { paths = ["\(path)/server/load.php", "\(path)/portal.php"] }
        else { paths = ["\(path)/portal.php", "\(path)/server/load.php", "\(path)/stalker_portal/server/load.php"] }
        components.query = nil
        components.fragment = nil
        return paths.compactMap { p in var c = components; c.path = p; return c.url }
    }

    // MARK: Requests

    private func request(_ type: String, _ action: String, token: String? = nil,
                         parameters: [String: String] = [:], target: URL? = nil) async throws -> Any {
        var components = URLComponents(url: target ?? endpoint, resolvingAgainstBaseURL: false)!
        components.queryItems = [URLQueryItem(name: "type", value: type), URLQueryItem(name: "action", value: action),
                                 URLQueryItem(name: "JsHttpRequest", value: "1-xml")]
            + parameters.sorted { $0.key < $1.key }.map { URLQueryItem(name: $0.key, value: $0.value) }
        var request = URLRequest(url: components.url!)
        request.setValue("mac=\(mac)", forHTTPHeaderField: "Cookie")
        request.setValue("Mozilla/5.0 (QtEmbedded; U; Linux; C) AppleWebKit/533.3 (KHTML, like Gecko) MAG200 stbapp ver: 2 rev: 250 Safari/533.3",
                         forHTTPHeaderField: "User-Agent")
        if let token { request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization") }
        let (data, response) = try await session.data(for: request)
        let status = (response as? HTTPURLResponse)?.statusCode ?? 0
        if action == "create_link", [301, 302, 303, 307, 308].contains(status),
           let location = (response as? HTTPURLResponse)?.value(forHTTPHeaderField: "Location"),
           let url = URL(string: location, relativeTo: target ?? endpoint) {
            return url.absoluteString
        }
        guard status == 200 else { throw PortalError.status(status) }
        let json = try JSONSerialization.jsonObject(with: data, options: [.fragmentsAllowed])
        if let object = json as? [String: Any], let js = object["js"] { return js }
        return json
    }

    /// Handshake and profile; the first endpoint that answers is kept.
    private func openSession() async throws -> String {
        if let token { return token }
        var lastError: Error = PortalError.handshake
        for candidate in [endpoint] + endpoints {
            do {
                guard let response = try await request("stb", "handshake", parameters: ["token": "", "prehash": "false"], target: candidate) as? [String: Any],
                      let token = response["token"] as? String, !token.isEmpty else { throw PortalError.handshake }
                let profile = try? await request("stb", "get_profile", token: token, target: candidate) as? [String: Any]
                if let blocked = profile?["blocked"], "\(blocked)" == "1" || "\(blocked)" == "true" { throw PortalError.blocked }
                endpoint = candidate
                self.token = token
                return token
            } catch PortalError.blocked {
                throw PortalError.blocked
            } catch {
                lastError = error
            }
        }
        if case PortalError.status(let code) = lastError, [401, 403].contains(code) { throw PortalError.blocked }
        throw lastError
    }

    // MARK: Live TV

    func genres() async throws -> [Genre] {
        let token = try await openSession()
        let response = try await request("itv", "get_genres", token: token)
        return entries(response).compactMap { entry in
            guard let id = text(entry, "id"), let name = text(entry, "title", "name"), id != "*" else { return nil }
            return Genre(id: id, name: name)
        }
    }

    func channels() async throws -> [Channel] {
        let token = try await openSession()
        if let response = try? await request("itv", "get_all_channels", token: token) {
            let all = entries(response).compactMap(parseChannel)
            if !all.isEmpty { return all }
        }
        // Fallback: page by page.
        var channels: [Channel] = []
        var seen = Set<String>()
        for page in 1...2000 {
            let response = try await request("itv", "get_ordered_list", token: token, parameters: ["p": "\(page)", "fav": "0", "genre": "*"])
            let parsed = entries(response).compactMap(parseChannel)
            let total = (response as? [String: Any])?["total_items"].flatMap { Int("\($0)") } ?? -1
            if parsed.isEmpty || !seen.insert(parsed.map(\.id).joined()).inserted { break }
            channels += parsed
            if total >= 0 && channels.count >= total { break }
        }
        if channels.isEmpty { throw PortalError.noChannels }
        return channels
    }

    /// The playable URL of a channel (direct, or create_link at the portal).
    func streamURL(for channel: Channel) async throws -> URL {
        let command = Self.clean(channel.command)
        if channel.direct, let url = URL(string: command), ["http", "https"].contains(url.scheme ?? "") { return url }
        let token = try await openSession()
        let response = try await request("itv", "create_link", token: token,
                                         parameters: ["cmd": channel.command, "series": "", "forced_storage": "", "disable_ad": "0", "download": "0"])
        let link: String?
        if let object = response as? [String: Any] { link = text(object, "cmd", "command", "url") }
        else { link = response as? String }
        guard let link, let url = URL(string: Self.clean(link), relativeTo: endpoint)?.absoluteURL,
              ["http", "https"].contains(url.scheme ?? "") else { throw PortalError.noLink }
        return url
    }

    // MARK: Parsing

    static func clean(_ command: String) -> String {
        var value = command.trimmingCharacters(in: .whitespaces)
        for prefix in ["ffmpeg ", "ffrt ", "auto ", "ffplay "] where value.lowercased().hasPrefix(prefix) {
            value = String(value.dropFirst(prefix.count)).trimmingCharacters(in: .whitespaces)
        }
        return value.trimmingCharacters(in: CharacterSet(charactersIn: "\"'"))
    }

    private func entries(_ response: Any) -> [[String: Any]] {
        func unwrap(_ value: Any) -> [[String: Any]] {
            if let array = value as? [[String: Any]] { return array }
            if let object = value as? [String: Any] {
                if let data = object["data"] { return unwrap(data) }
                return object.filter { Int($0.key) != nil }.sorted { (Int($0.key) ?? 0) < (Int($1.key) ?? 0) }
                    .compactMap { $0.value as? [String: Any] }
            }
            return []
        }
        return unwrap(response)
    }

    private func text(_ entry: [String: Any], _ names: String...) -> String? {
        for name in names {
            if let value = entry[name], !(value is NSNull) {
                let string = "\(value)".trimmingCharacters(in: .whitespaces)
                if !string.isEmpty { return string }
            }
        }
        return nil
    }

    private func parseChannel(_ entry: [String: Any]) -> Channel? {
        guard let name = text(entry, "name", "title") else { return nil }
        let cmds = entry["cmds"]
        let command = text(entry, "cmd", "command")
            ?? (cmds as? [String: Any]).flatMap { text($0, "cmd") }
            ?? (cmds as? [[String: Any]])?.first.flatMap { text($0, "cmd") }
        guard let command else { return nil }
        let direct = text(entry, "use_http_tmp_link") == "0" &&
            ["wowza_tmp_link", "use_load_balancing", "nginx_secure_link"].allSatisfy { [nil, "0"].contains(text(entry, $0)) }
        var logo = text(entry, "logo", "logo_url", "stream_icon")
        if let value = logo, !value.hasPrefix("http") {
            logo = URL(string: value, relativeTo: endpoint)?.absoluteString
        }
        return Channel(name: name, command: command, genreId: text(entry, "tv_genre_id", "genre_id", "category_id"),
                       logo: logo, direct: direct, streamId: text(entry, "id", "ch_id", "stream_id"),
                       number: text(entry, "number", "num", "channel_number").flatMap { Int($0) })
    }
}

/// create_link may answer with a redirect: its target is the stream, not to be followed here.
private final class NoRedirects: NSObject, URLSessionTaskDelegate {
    func urlSession(_ session: URLSession, task: URLSessionTask, willPerformHTTPRedirection response: HTTPURLResponse,
                    newRequest request: URLRequest) async -> URLRequest? { nil }
}
