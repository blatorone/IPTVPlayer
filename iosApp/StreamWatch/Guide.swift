import Foundation
import SwiftUI

/// A programme of the portal guide (like PortalProgramme on Android).
struct Programme: Hashable {
    var title: String
    var start: Date?
    var end: Date?
    var description: String?
}

extension StalkerClient {
    /// The guide of all channels at once (get_epg_info, 24 h), like Android; nil when the portal
    /// does not offer it.
    func bulkProgrammes() async throws -> [String: [Programme]] {
        let token = try await sessionToken()
        let answer = try await call("itv", "get_epg_info", token: token, parameters: ["period": "24"])
        guard let response = answer as? [String: Any] else { return [:] }
        let channels = (response["data"] as? [String: Any]) ?? response
        var result: [String: [Programme]] = [:]
        for (id, value) in channels {
            let rows = (value as? [[String: Any]]) ?? ((value as? [String: Any])?["data"] as? [[String: Any]]) ?? []
            let programmes = rows.compactMap { programme($0) }
            if !programmes.isEmpty { result[id] = programmes }
        }
        return result
    }

    /// The short guide of one channel (get_short_epg), the fallback of Android as well.
    func shortProgrammes(channelId: String) async throws -> [Programme] {
        let token = try await sessionToken()
        let response = try await call("itv", "get_short_epg", token: token, parameters: ["ch_id": channelId, "size": "100"])
        return list(response).compactMap { programme($0) }
    }

    private func programme(_ row: [String: Any]) -> Programme? {
        guard let title = field(row, "name", "title") else { return nil }
        return Programme(title: GuideText.decode(title),
                         start: GuideText.time(field(row, "start_timestamp", "start", "time")),
                         end: GuideText.time(field(row, "stop_timestamp", "end_timestamp", "stop", "time_to")),
                         description: field(row, "descr", "description", "plot").map(GuideText.decode))
    }
}

enum GuideText {
    /// Some portals send the texts Base64-encoded (decodeProgrammeText on Android).
    static func decode(_ value: String) -> String {
        guard value.count >= 8, value.range(of: #"^[A-Za-z0-9+/]+={0,2}$"#, options: .regularExpression) != nil,
              let data = Data(base64Encoded: value), let text = String(data: data, encoding: .utf8)?.trimmingCharacters(in: .whitespacesAndNewlines),
              text.contains(where: \.isLetter), !text.unicodeScalars.contains(where: { CharacterSet.controlCharacters.contains($0) && !CharacterSet.whitespacesAndNewlines.contains($0) })
        else { return value }
        return text
    }

    /// Epoch seconds or milliseconds, or "yyyy-MM-dd HH:mm:ss" in local time (portalProgrammeTime).
    static func time(_ value: String?) -> Date? {
        guard let text = value?.trimmingCharacters(in: .whitespaces), !text.isEmpty else { return nil }
        if let number = Int64(text) {
            if (1_000_000_000...9_999_999_999).contains(number) { return Date(timeIntervalSince1970: TimeInterval(number)) }
            if (1_000_000_000_000...9_999_999_999_999).contains(number) { return Date(timeIntervalSince1970: TimeInterval(number / 1000)) }
        }
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        for format in ["yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd'T'HH:mm:ss", "yyyyMMddHHmmss"] {
            formatter.dateFormat = format
            if let date = formatter.date(from: String(text.prefix(19))) { return date }
        }
        return nil
    }
}

/// The guide of the chosen portal: the bulk guide once (6 h, a failed or empty one again after
/// 10 minutes), single channels from the short guide on demand.
@MainActor
final class GuideStore: ObservableObject {
    @Published private(set) var programmes: [String: [Programme]] = [:]
    /// What the portal answered, shown while there is no guide ("Programmdaten: …").
    @Published private(set) var status: String?
    private var bulkLoadedAt: Date?
    private var bulkComplete = false
    private var loading: Set<String> = []
    private var portalId: String?

    func reset(for portal: Portal?) {
        guard portal?.id != portalId else { return }
        portalId = portal?.id
        programmes = [:]
        status = nil
        bulkLoadedAt = nil
        loading = []
    }

    func current(_ channel: Channel, at now: Date = Date()) -> Programme? {
        guard let list = channel.streamId.flatMap({ programmes[$0] }) else { return nil }
        return list.first { ($0.start ?? .distantPast) <= now && now < ($0.end ?? .distantFuture) }
    }

    func next(_ channel: Channel, at now: Date = Date()) -> Programme? {
        channel.streamId.flatMap { programmes[$0] }?.first { ($0.start ?? .distantPast) > now }
    }

    func load(_ channel: Channel, client: StalkerClient) async {
        guard let id = channel.streamId, programmes[id] == nil, !loading.contains(id) else { return }
        loading.insert(id)
        defer { loading.remove(id) }
        let age = bulkLoadedAt.map { Date().timeIntervalSince($0) } ?? .infinity
        if age > (bulkComplete ? 6 * 3600 : 600), !loading.contains("*") {
            loading.insert("*")
            var bulk: [String: [Programme]] = [:]
            do {
                bulk = try await client.bulkProgrammes()
                status = "Gesamtprogramm: \(bulk.count) Sender"
            } catch {
                status = "Gesamtprogramm: \(error.localizedDescription)"
            }
            loading.remove("*")
            bulkLoadedAt = Date()
            bulkComplete = !bulk.isEmpty
            programmes.merge(bulk) { _, new in new }
        }
        if programmes[id] == nil {
            do {
                let list = try await client.shortProgrammes(channelId: id)
                programmes[id] = list
                if list.isEmpty, bulkComplete == false { status = (status ?? "") + " · Kurzprogramm: leer" }
            } catch {
                programmes[id] = []
                status = (status ?? "") + " · Kurzprogramm: \(error.localizedDescription)"
            }
        }
    }
}

/// "18:30 – 19:15" in local time.
func guideTimes(_ programme: Programme) -> String {
    let formatter = DateFormatter()
    formatter.dateFormat = "HH:mm"
    return [programme.start, programme.end].compactMap { $0.map(formatter.string(from:)) }.joined(separator: " – ")
}
