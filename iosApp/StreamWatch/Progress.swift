import Foundation

/// Saved playback positions for "Fortsetzen" (per portal and title/episode), like the Android app:
/// a title counts as watched near its end; started ones show their share in percent.
enum WatchProgress {
    private static let defaults = UserDefaults.standard

    static func key(portal: Portal, title: Title) -> String { "progress|\(portal.id)|\(title.id)" }

    static func position(_ key: String) -> Double { defaults.double(forKey: "\(key)|position") }
    static func duration(_ key: String) -> Double { defaults.double(forKey: "\(key)|duration") }
    static func completed(_ key: String) -> Bool { defaults.bool(forKey: "\(key)|completed") }

    /// Share watched (0…100) of a started title, nil when not started or finished.
    static func percent(_ key: String) -> Int? {
        let position = position(key), duration = duration(key)
        guard !completed(key), position > 0, duration > 0 else { return nil }
        return min(99, max(1, Int(position * 100 / duration)))
    }

    static func save(_ key: String, position: Double, duration: Double) {
        guard duration > 0, position.isFinite, duration.isFinite else { return }
        if position / duration > 0.95 {
            defaults.set(true, forKey: "\(key)|completed")
            defaults.removeObject(forKey: "\(key)|position")
        } else {
            defaults.set(false, forKey: "\(key)|completed")
            defaults.set(position, forKey: "\(key)|position")
        }
        defaults.set(duration, forKey: "\(key)|duration")
    }

    static func reset(_ key: String) {
        defaults.removeObject(forKey: "\(key)|position")
        defaults.set(false, forKey: "\(key)|completed")
    }
}

/// What a saved position belongs to, for "Weiter schauen": the film, or the series and its episode.
struct ResumeEntry: Codable {
    var section: String
    var portalId: String
    var title: Title
    var series: Title?
    var updatedAt: Date
}

extension WatchProgress {
    private static let indexKey = "progress|entries"

    /// Called when a film or episode starts: remembered for "Weiter schauen".
    static func remember(_ key: String, entry: ResumeEntry) {
        var all = entries()
        all[key] = entry
        if let data = try? JSONEncoder().encode(all) { UserDefaults.standard.set(data, forKey: indexKey) }
    }

    static func entries() -> [String: ResumeEntry] {
        guard let data = UserDefaults.standard.data(forKey: indexKey) else { return [:] }
        return (try? JSONDecoder().decode([String: ResumeEntry].self, from: data)) ?? [:]
    }

    /// Started, not finished titles of a section and portal, newest first; a series appears once.
    static func continuing(section: VodSection, portalId: String) -> [ResumeEntry] {
        var seen = Set<String>()
        return entries().filter { key, entry in
            entry.section == section.rawValue && entry.portalId == portalId && percent(key) != nil
        }
        .map(\.value)
        .sorted { $0.updatedAt > $1.updatedAt }
        .filter { seen.insert(($0.series ?? $0.title).id).inserted }
    }
}

/// Favourite Live-TV channels, by name (the same channel at every portal).
enum Favorites {
    private static let key = "favorites|live"

    static func names() -> [String] { UserDefaults.standard.stringArray(forKey: key) ?? [] }

    static func contains(_ channel: Channel) -> Bool { names().contains(Store.label(channel.name)) }

    static func toggle(_ channel: Channel) {
        var list = names()
        let name = Store.label(channel.name)
        if let index = list.firstIndex(of: name) { list.remove(at: index) } else { list.append(name) }
        UserDefaults.standard.set(list, forKey: key)
    }
}

/// "Merkliste" per portal and section (films or series).
enum Watchlist {
    private static func key(_ section: VodSection, _ portalId: String) -> String { "watchlist|\(portalId)|\(section.rawValue)" }

    static func titles(_ section: VodSection, portalId: String) -> [Title] {
        guard let data = UserDefaults.standard.data(forKey: key(section, portalId)) else { return [] }
        return (try? JSONDecoder().decode([Title].self, from: data)) ?? []
    }

    static func contains(_ title: Title, _ section: VodSection, portalId: String) -> Bool {
        titles(section, portalId: portalId).contains { $0.id == title.id }
    }

    static func toggle(_ title: Title, _ section: VodSection, portalId: String) {
        var list = titles(section, portalId: portalId)
        if let index = list.firstIndex(where: { $0.id == title.id }) { list.remove(at: index) } else { list.insert(title, at: 0) }
        if let data = try? JSONEncoder().encode(list) { UserDefaults.standard.set(data, forKey: key(section, portalId)) }
    }
}
