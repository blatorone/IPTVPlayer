import Foundation
import Security
import SwiftUI

/// Portals (in the keychain: address and MAC are access data), the chosen portal and the cached
/// channel lists of each portal (in the app's caches, so the start is fast).
@MainActor
final class Store: ObservableObject {
    @Published private(set) var portals: [Portal] = []
    @Published var selectedPortalId: String? {
        didSet { UserDefaults.standard.set(selectedPortalId, forKey: "selectedPortal") }
    }
    @Published private(set) var genres: [Genre] = []
    @Published private(set) var channels: [Channel] = []
    @Published private(set) var loading = false
    @Published var error: String?

    private var clients: [String: StalkerClient] = [:]
    /// Channel lists of the other active portals: the same channel is tried there when the chosen
    /// portal does not deliver it (like the merged portals on Android).
    @Published private(set) var otherChannels: [String: [Channel]] = [:]
    /// Categories of the other active portals (for the merged Live-TV list).
    @Published private(set) var otherGenres: [String: [Genre]] = [:]
    /// "Quellen zusammenführen" (like Android, on by default): the channels of all active portals in one list.
    @Published var mergeSources: Bool = UserDefaults.standard.object(forKey: "mergeSources") as? Bool ?? true {
        didSet { UserDefaults.standard.set(mergeSources, forKey: "mergeSources") }
    }
    /// Portals (ids) whose channel variants are merged when the sources are not merged.
    @Published var mergedPortals: [String] = UserDefaults.standard.stringArray(forKey: "mergedPortals") ?? [] {
        didSet { UserDefaults.standard.set(mergedPortals, forKey: "mergedPortals") }
    }

    /// Counts the channel edits (order, hidden), so Live-TV is built again.
    @Published var editsVersion = 0

    /// The countries shown in Live-TV (codes as on Android); empty: all countries.
    @Published var liveCountries: [String] = UserDefaults.standard.stringArray(forKey: "liveCountries") ?? [] {
        didSet { UserDefaults.standard.set(liveCountries, forKey: "liveCountries") }
    }
    private var othersLoading = false

    init() {
        portals = Keychain.loadPortals()
        selectedPortalId = UserDefaults.standard.string(forKey: "selectedPortal")
        if selectedPortal == nil { selectedPortalId = portals.first(where: \.enabled)?.id ?? portals.first?.id }
        loadCache()
    }

    var selectedPortal: Portal? { portals.first { $0.id == selectedPortalId } }

    func importPortals(_ imported: [Portal]) {
        var merged = portals
        for portal in imported where !merged.contains(where: { $0.id == portal.id }) { merged.append(portal) }
        portals = merged
        Keychain.savePortals(merged)
        if selectedPortal == nil { selectedPortalId = merged.first(where: \.enabled)?.id ?? merged.first?.id }
    }

    func removePortal(_ portal: Portal) {
        portals.removeAll { $0.id == portal.id }
        Keychain.savePortals(portals)
        try? FileManager.default.removeItem(at: cacheURL(for: portal))
        if selectedPortalId == portal.id { selectedPortalId = portals.first?.id; loadCache() }
    }

    /// A portal entered by hand (address and MAC, checked like in the Android app).
    func addPortal(address: String, mac: String) throws {
        let address = address.trimmingCharacters(in: .whitespaces)
        _ = try StalkerClient.endpoints(for: address)
        let hex = mac.uppercased().filter(\.isHexDigit)
        guard hex.count == 12, mac.uppercased().allSatisfy({ $0.isHexDigit || $0 == ":" || $0 == "-" }) else {
            throw PortalInputError.mac
        }
        let portal = Portal(address: address, mac: StalkerClient.normalizeMac(hex))
        guard !portals.contains(where: { $0.id == portal.id }) else { throw PortalInputError.duplicate }
        importPortals([portal])
        if portals.count == 1 { select(portal) }
    }

    func setEnabled(_ portal: Portal, _ enabled: Bool) {
        guard let index = portals.firstIndex(where: { $0.id == portal.id }) else { return }
        portals[index].enabled = enabled
        Keychain.savePortals(portals)
    }

    func select(_ portal: Portal) {
        selectedPortalId = portal.id
        otherChannels = [:]
        genres = []
        channels = []
        loadCache()
        Task { await refresh() }
    }

    func client(for portal: Portal) throws -> StalkerClient {
        if let client = clients[portal.id] { return client }
        let client = try StalkerClient(portal: portal)
        clients[portal.id] = client
        return client
    }

    /// Loads categories and channels of the chosen portal (cache first, then the portal).
    func refresh() async {
        guard let portal = selectedPortal, !loading else { return }
        loading = true
        error = nil
        defer { loading = false }
        do {
            let client = try client(for: portal)
            async let loadedGenres = client.genres()
            let loadedChannels = try await client.channels()
            let genreList = (try? await loadedGenres) ?? []
            guard portal.id == selectedPortalId else { return }
            genres = genreList
            channels = loadedChannels
            saveCache(for: portal)
        } catch {
            if portal.id == selectedPortalId { self.error = error.localizedDescription }
        }
    }

    /// Loads the channel lists of the other active portals once per start: from the cache when it is
    /// younger than a day, otherwise from the portal (one after the other, in the background).
    func loadOtherPortals() async {
        guard !othersLoading else { return }
        othersLoading = true
        defer { othersLoading = false }
        for portal in portals where portal.enabled && portal.id != selectedPortalId && otherChannels[portal.id] == nil {
            let url = cacheURL(for: portal)
            let age = (try? url.resourceValues(forKeys: [.contentModificationDateKey]).contentModificationDate).map { Date().timeIntervalSince($0) } ?? .infinity
            if let data = try? Data(contentsOf: url), let cache = try? JSONDecoder().decode(Cache.self, from: data) {
                otherChannels[portal.id] = cache.channels
                otherGenres[portal.id] = cache.genres
                if age < 86_400 { continue }
            }
            guard let client = try? client(for: portal), let list = try? await client.channels() else { continue }
            let genreList = (try? await client.genres()) ?? []
            otherChannels[portal.id] = list
            otherGenres[portal.id] = genreList
            if let data = try? JSONEncoder().encode(Cache(genres: genreList, channels: list)) { try? data.write(to: url, options: .atomic) }
        }
    }

    /// All active portals with their channels and categories (the chosen one first), for merging.
    func liveSources() -> [(portal: Portal, channels: [Channel], genres: [Genre])] {
        var list: [(portal: Portal, channels: [Channel], genres: [Genre])] = []
        if let selected = selectedPortal, !channels.isEmpty { list.append((selected, channels, genres)) }
        guard mergeSources else { return list }
        for portal in portals where portal.enabled && portal.id != selectedPortalId {
            if let others = otherChannels[portal.id], !others.isEmpty { list.append((portal, others, otherGenres[portal.id] ?? [])) }
        }
        return list
    }

    /// The same channel (by name) at the other active portals, as stream links to try in turn.
    func alternatives(for channel: Channel) -> [() async throws -> URL] {
        let key = Store.label(channel.name)
        return portals.filter { $0.enabled && $0.id != selectedPortalId }.compactMap { portal in
            guard let match = otherChannels[portal.id]?.first(where: { Store.label($0.name) == key }),
                  let client = try? client(for: portal) else { return nil }
            return { try await client.streamURL(for: match) }
        }
    }

    nonisolated static func label(_ name: String) -> String {
        name.folding(options: [.caseInsensitive, .diacriticInsensitive], locale: nil).filter { $0.isLetter || $0.isNumber }
    }

    // MARK: Cache

    private struct Cache: Codable { var genres: [Genre]; var channels: [Channel] }

    private func cacheURL(for portal: Portal) -> URL {
        let name = portal.id.data(using: .utf8)!.base64EncodedString().replacingOccurrences(of: "/", with: "_")
        return FileManager.default.urls(for: .cachesDirectory, in: .userDomainMask)[0].appendingPathComponent("portal-\(name).json")
    }

    private func loadCache() {
        guard let portal = selectedPortal, let data = try? Data(contentsOf: cacheURL(for: portal)),
              let cache = try? JSONDecoder().decode(Cache.self, from: data) else { return }
        genres = cache.genres
        channels = cache.channels
    }

    private func saveCache(for portal: Portal) {
        if let data = try? JSONEncoder().encode(Cache(genres: genres, channels: channels)) {
            try? data.write(to: cacheURL(for: portal), options: .atomic)
        }
    }
}

/// The portal list as one keychain entry (only on this device, not in backups of the iPhone).
enum Keychain {
    private static let account = "portals"
    private static let service = "StreamWatch"

    static func loadPortals() -> [Portal] {
        let query: [String: Any] = [kSecClass as String: kSecClassGenericPassword, kSecAttrService as String: service,
                                    kSecAttrAccount as String: account, kSecReturnData as String: true]
        var result: AnyObject?
        guard SecItemCopyMatching(query as CFDictionary, &result) == errSecSuccess, let data = result as? Data else { return [] }
        return (try? JSONDecoder().decode([Portal].self, from: data)) ?? []
    }

    static func savePortals(_ portals: [Portal]) {
        guard let data = try? JSONEncoder().encode(portals) else { return }
        let query: [String: Any] = [kSecClass as String: kSecClassGenericPassword, kSecAttrService as String: service,
                                    kSecAttrAccount as String: account]
        SecItemDelete(query as CFDictionary)
        var add = query
        add[kSecValueData as String] = data
        add[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        SecItemAdd(add as CFDictionary, nil)
    }
}

enum PortalInputError: LocalizedError {
    case mac, duplicate

    var errorDescription: String? {
        switch self {
        case .mac: return "Die MAC-Adresse ist ungültig (12 Zeichen 0–9 und A–F, z. B. 00:1A:79:12:34:56)."
        case .duplicate: return "Dieses Portal ist schon eingetragen."
        }
    }
}
