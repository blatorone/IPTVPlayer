import Foundation
import Shared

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
        try await shared.groups(movies: section == .movies).map { Genre(id: $0.id, name: $0.name) }
    }

    func titles(_ section: VodSection, category: String, page: Int, loaded: Int) async throws -> TitlePage {
        let catalog = try await shared.titles(movies: section == .movies, category: category, page: Int32(page))
        let titles = catalog.titles.map(Title.init(shared:))
        let total = catalog.total.map { Int(truncating: $0) }
        return TitlePage(titles: titles, hasMore: !titles.isEmpty && (total.map { loaded + titles.count < $0 } ?? true))
    }

    func seasons(of series: Title) async throws -> [Season] {
        try await shared.seasons(series: series.sharedTitle).map { season in
            Season(number: season.number.map { Int(truncating: $0) }, name: season.title.name,
                   episodes: season.episodes.map(Title.init(shared:)))
        }
    }

    /// The playable URL of a film or an episode (create_link with type vod).
    func streamURL(for title: Title) async throws -> URL {
        guard title.command != nil else { throw PortalError.noLink }
        let link = try await shared.titleUrl(title: title.sharedTitle)
        guard let url = URL(string: link) else { throw PortalError.noLink }
        return url
    }
}

extension Title {
    init(shared title: PortalTitle) {
        self.init(name: title.name, portalId: title.id, command: title.command, episode: title.episode,
                  categoryId: title.categoryId, poster: title.poster, year: title.year.map { Int(truncating: $0) },
                  description: title.description_)
    }

    /// The film or episode as the shared portal code knows it.
    var sharedTitle: PortalTitle {
        IosPortalKt.portalTitle(name: name, id: portalId, command: command, episode: episode, poster: poster)
    }
}
