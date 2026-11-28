import Foundation

/// Films and series of a Stalker portal (get_categories, get_ordered_list, seasons, create_link),
/// following StalkerPortal.kt.
enum VodSection: String, CaseIterable, Identifiable {
    case movies = "vod", series = "series"
    var id: String { rawValue }
    var title: String { self == .movies ? "Filme" : "Serien" }
}

struct Title: Codable, Hashable, Identifiable {
    var name: String
    var portalId: String?
    var command: String?
    var episode: String?
    var categoryId: String?
    var poster: String?
    var year: Int?
    var description: String?
    var id: String { "\(portalId ?? name)|\(episode ?? "")" }
}

struct Season: Hashable, Identifiable {
    var number: Int?
    var name: String
    var episodes: [Title]
    var id: String { number.map(String.init) ?? name }
}

struct TitlePage {
    var titles: [Title]
    var hasMore: Bool
}

extension StalkerClient {
    func categories(_ section: VodSection) async throws -> [Genre] {
        let token = try await sessionToken()
        let response = try await call(section.rawValue, "get_categories", token: token)
        var seen = Set<String>()
        return list(response).compactMap { row in
            guard let id = field(row, "id", "category_id"), let name = field(row, "title", "name"), id != "*",
                  seen.insert(id).inserted else { return nil }
            return Genre(id: id, name: name)
        }
    }

    func titles(_ section: VodSection, category: String, page: Int, loaded: Int) async throws -> TitlePage {
        let token = try await sessionToken()
        let response = try await call(section.rawValue, "get_ordered_list", token: token,
                                      parameters: ["category": category, "p": "\(page)"])
        let titles = list(response).compactMap { row -> Title? in
            guard let name = field(row, "name", "title") else { return nil }
            return Title(name: name, portalId: field(row, "id", "movie_id", "stream_id"), command: field(row, "cmd", "command"),
                         categoryId: field(row, "category_id", "genre_id"),
                         poster: absolute(field(row, "screenshot_uri", "cover", "movie_image", "stream_icon", "logo")),
                         year: field(row, "year", "release_year").flatMap { Int($0) } ?? field(row, "release_date", "releasedate").flatMap { Int($0.prefix(4)) },
                         description: field(row, "description", "plot", "about", "overview"))
        }
        let total = (response as? [String: Any])?["total_items"].flatMap { Int("\($0)") }
        return TitlePage(titles: titles, hasMore: !titles.isEmpty && (total.map { loaded + titles.count < $0 } ?? true))
    }

    func seasons(of series: Title) async throws -> [Season] {
        guard let id = series.portalId else { return [] }
        let token = try await sessionToken()
        var result: [String: Season] = [:]
        var order: [String] = []
        var rows = 0
        for page in 1...50 {
            let response = try await call("series", "get_ordered_list", token: token, parameters: ["movie_id": id, "p": "\(page)"])
            let entries = list(response)
            if entries.isEmpty { break }
            let before = result.values.reduce(0) { $0 + $1.episodes.count }
            for entry in entries {
                let seasonName = field(entry, "season_name", "name", "title") ?? series.name
                let number = field(entry, "season_number", "season_num", "season").flatMap { Int($0) }
                    ?? seasonName.range(of: #"\d+"#, options: .regularExpression).flatMap { Int(seasonName[$0]) }
                let key = number.map(String.init) ?? field(entry, "season_id") ?? seasonName
                let command = field(entry, "cmd", "command")
                var episodes: [Title] = []
                let rowsValue = entry["series"] ?? entry["episodes"]
                if let objects = rowsValue as? [[String: Any]] {
                    for (offset, row) in objects.enumerated() {
                        guard let link = field(row, "cmd", "command") ?? command else { continue }
                        episodes.append(Title(name: field(row, "name", "title") ?? seasonName, portalId: field(row, "id", "episode_id"),
                                              command: link, episode: field(row, "episode", "episode_number", "number") ?? "\(offset + 1)",
                                              poster: absolute(field(row, "screenshot_uri", "screenshot", "cover", "movie_image", "logo")),
                                              description: field(row, "description", "plot", "about", "overview")))
                    }
                } else if let numbers = rowsValue as? [Any], let command {
                    for number in numbers {
                        let episode = "\(number)"
                        if !episode.isEmpty {
                            episodes.append(Title(name: seasonName, portalId: "\(id):\(key)", command: command, episode: episode))
                        }
                    }
                } else if let command {
                    episodes.append(Title(name: seasonName, portalId: field(entry, "id", "episode_id"), command: command,
                                          episode: field(entry, "episode", "episode_number"),
                                          description: field(entry, "description", "plot", "about", "overview")))
                }
                guard !episodes.isEmpty else { continue }
                if var season = result[key] {
                    season.episodes += episodes.filter { e in !season.episodes.contains { $0.id == e.id } }
                    result[key] = season
                } else {
                    result[key] = Season(number: number, name: seasonName, episodes: episodes)
                    order.append(key)
                }
            }
            rows += entries.count
            let total = (response as? [String: Any])?["total_items"].flatMap { Int("\($0)") } ?? -1
            if result.values.reduce(0, { $0 + $1.episodes.count }) == before || (total >= 0 && rows >= total) { break }
        }
        return order.compactMap { result[$0] }.sorted { ($0.number ?? .max) < ($1.number ?? .max) }
    }

    /// The playable URL of a film or an episode (create_link with type vod).
    func streamURL(for title: Title) async throws -> URL {
        guard let command = title.command else { throw PortalError.noLink }
        let token = try await sessionToken()
        let response = try await call("vod", "create_link", token: token,
                                      parameters: ["cmd": command, "series": title.episode ?? "", "forced_storage": "", "disable_ad": "0", "download": "0"])
        return try link(from: response)
    }
}
