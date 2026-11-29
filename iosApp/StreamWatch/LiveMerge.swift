import Foundation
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

    /// Builds the list again when the portals or their channel lists changed.
    func rebuild(store: Store) async {
        let sources = store.liveSources()
        let countries = store.liveCountries
        let key = sources.map { "\($0.portal.id):\($0.channels.count)" }.joined(separator: ",") + "|" + countries.joined(separator: ",")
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
        guard let result = try? await IosLiveCatalog.shared.build(sources: shared, countries: Set(countries)) else { return }
        var map: [String: [(portal: Portal, channel: Channel)]] = [:]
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
            return CategoryEntry(genre: Genre(id: "merged-\(index)-\(category.name)", name: category.name), channels: channels)
        }
        streams = map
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

    /// All streams of a channel of the merged list (best first); empty for an unknown channel.
    func streams(of channel: Channel) -> [(portal: Portal, channel: Channel)] { streams[channel.id] ?? [] }
}
