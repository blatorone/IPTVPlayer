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
