import Foundation
import SwiftUI
import Shared

/// The Live-TV list of all active portals, merged and sorted into categories with the rules of the
/// Android app (shared IosLiveCatalog): the same channel of several portals is one entry, and its
/// streams are tried in turn when one does not play.
@MainActor
final class LiveMerge: ObservableObject {
    @Published private(set) var categories: [CategoryEntry] = []
    @Published private(set) var merging = false
    private var streams: [String: [(portal: Portal, channel: Channel)]] = [:]
    private var signature = ""
    private var again = false
    private var allNames: [String: [String]] = [:]

    /// Builds the list again when the portals or their channel lists changed.
    func rebuild(store: Store) async {
        let sources = store.liveSources()
        let countries = store.liveCountries
        let key = sources.map { "\($0.portal.id):\($0.channels.count)" }.joined(separator: ",") + "|" + countries.joined(separator: ",") + "|\(store.editsVersion)|\(store.mergeSources)|\(mergeWithin(store))"
        guard !sources.isEmpty, key != signature else { return }
        // A change while merging (e.g. the country choice) is built right after.
        if merging { again = true; return }
        merging = true
        defer {
            merging = false
            if again { again = false; Task { await rebuild(store: store) } }
        }
        let shared = sources.map { source in
            IosLiveSource(address: source.portal.address, mac: source.portal.mac,
                          channels: source.channels.map(\.sharedChannel),
                          genres: source.genres.reduce(into: [String: String]()) { $0[$1.id] = $1.name })
        }
        guard let result = try? await IosLiveCatalog.shared.build(sources: shared, countries: Set(countries), mergeWithin: mergeWithin(store)) else { return }
        var map: [String: [(portal: Portal, channel: Channel)]] = [:]
        var names: [String: [String]] = [:]
        categories = result.enumerated().map { index, category in
            let channels = category.channels.compactMap { live -> Channel? in
                guard let first = live.variants.first else { return nil }
                var display = Channel(shared: first.channel)
                display.name = live.name
                map[display.id] = live.variants.compactMap { variant in
                    let at = Int(variant.sourceIndex)
                    return at < sources.count ? (sources[at].portal, Channel(shared: variant.channel)) : nil
                }
                return display
            }
            let entry = CategoryEntry(genre: Genre(id: "merged-\(index)-\(category.name)", name: category.name), channels: channels)
            names[entry.id] = category.allNames
            return entry
        }
        streams = map
        allNames = names
        signature = key
    }

    /// The countries of the channels of all active portals (for the country choice).
    static func countries(store: Store) async -> [IosLiveCountry] {
        let shared = store.liveSources().map { source in
            IosLiveSource(address: source.portal.address, mac: source.portal.mac,
                          channels: source.channels.map(\.sharedChannel),
                          genres: source.genres.reduce(into: [String: String]()) { $0[$1.id] = $1.name })
        }
        return (try? await IosLiveCatalog.shared.countries(sources: shared)) ?? []
    }

    /// "Sendervarianten innerhalb des Portals zusammenführen" for the chosen portal (sources not merged).
    private func mergeWithin(_ store: Store) -> Bool {
        store.mergedPortals.contains(store.selectedPortalId ?? "")
    }

    /// Channel menu "Verschieben": one step up or down in its category (stored like on Android).
    func move(_ channel: Channel, in category: CategoryEntry, up: Bool, store: Store) {
        IosLiveCatalog.shared.move(category: category.genre.name, all: allNames[category.id] ?? category.channels.map(\.name),
                                   shown: category.channels.map(\.name), name: channel.name, up: up)
        store.editsVersion += 1
    }

    /// Channel menu "Ausblenden" / settings "Einblenden" (stored like on Android, by channel name).
    static func setHidden(_ name: String, _ hide: Bool, store: Store) {
        IosLiveCatalog.shared.setHidden(name: name, hide: hide)
        store.editsVersion += 1
    }

    /// All streams of a channel of the merged list (best first); empty for an unknown channel.
    func streams(of channel: Channel) -> [(portal: Portal, channel: Channel)] { streams[channel.id] ?? [] }
}

/// The category list of Live-TV from the shared code (Android buttons and category menu).
struct SharedCategoryPanel: UIViewControllerRepresentable {
    let names: [String]
    let counts: [Int]
    let selected: String?
    let onSelect: (String) -> Void
    let onAction: (String, String) -> Void

    final class Coordinator {
        var panel: IosCategoryPanel?
        var onSelect: ((String) -> Void)?
        var onAction: ((String, String) -> Void)?
    }

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIViewController(context: Context) -> UIViewController {
        let coordinator = context.coordinator
        coordinator.onSelect = onSelect
        coordinator.onAction = onAction
        let panel = IosCategoryPanel(onSelect: { coordinator.onSelect?($0) },
                                     onAction: { name, action in coordinator.onAction?(name, action) })
        coordinator.panel = panel
        panel.show(list: names, channelCounts: counts.map { KotlinInt(int: Int32($0)) }, open: selected)
        return panel.controller(accentKey: Theme.accentKey)
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {
        context.coordinator.onSelect = onSelect
        context.coordinator.onAction = onAction
        context.coordinator.panel?.show(list: names, channelCounts: counts.map { KotlinInt(int: Int32($0)) }, open: selected)
    }
}
