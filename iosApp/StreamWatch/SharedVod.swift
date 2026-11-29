import Shared
import SwiftUI

/// Films and series with the pages of the Android app (shared TitleBrowser): category row, title
/// grid with shelves, details, seasons and episodes. "Mein Bereich" stays the iOS page for now.
struct SharedVodView: View {
    @ObservedObject var store: Store
    let section: VodSection
    @State private var myArea = false
    @State private var detail: Title?
    @State private var playing: PlayItem?
    @State private var message: String?
    @State private var refresh = 0

    struct PlayItem: Identifiable {
        let title: Title
        let url: URL
        let startAt: Double
        var id: String { "\(title.id)|\(startAt)" }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack(spacing: 6) {
                Button { detail = nil; myArea.toggle() } label: {
                    Label(myArea ? "Kategorien" : "Mein Bereich", systemImage: myArea ? "square.grid.2x2" : "person.crop.circle")
                        .font(.callout.weight(.medium))
                }
                .buttonStyle(MenuButtonStyle(selected: myArea))
                if let message { Text(message).font(.caption).foregroundStyle(.orange).lineLimit(1) }
            }
            if myArea {
                if let detail {
                    TitleDetailView(store: store, section: section, title: detail) { self.detail = nil }
                } else {
                    MyAreaView(store: store, section: section) { detail = $0 }
                }
            } else if let portal = store.selectedPortal {
                SharedCatalogView(portal: portal, movies: section == .movies, refresh: refresh,
                                  onPlay: { title, url, startAt in
                                      message = nil
                                      WatchProgress.remember(WatchProgress.key(portal: portal, title: title), entry: ResumeEntry(
                                          section: section.rawValue, portalId: portal.id, title: title, series: nil, updatedAt: Date()))
                                      playing = PlayItem(title: title, url: url, startAt: startAt)
                                  },
                                  onMessage: { message = $0 })
                    .id(portal.id)
            }
        }
        .fullScreenCover(item: $playing, onDismiss: { refresh += 1 }) { item in
            if let portal = store.selectedPortal {
                PlayerView(title: item.title.name, resumeKey: WatchProgress.key(portal: portal, title: item.title),
                           startAt: item.startAt) { item.url }
            }
        }
    }
}

/// What the shared pages ask the iOS app: playing and the saved positions (WatchProgress).
final class VodHost: NSObject, IosVodHost {
    let portal: Portal
    var onPlay: ((Title, URL, Double) -> Void)?
    var onMessage: ((String) -> Void)?

    init(portal: Portal) { self.portal = portal }

    private func key(_ title: PortalTitle) -> String { WatchProgress.key(portal: portal, title: Title(shared: title)) }

    func play(title: PortalTitle, url: String, startAt: Double) {
        guard let address = URL(string: url) else { return }
        onPlay?(Title(shared: title), address, startAt)
    }

    func percent(title: PortalTitle) -> Int32 { Int32(WatchProgress.percent(key(title)) ?? -1) }
    func position(title: PortalTitle) -> Double { WatchProgress.position(key(title)) }
    func completed(title: PortalTitle) -> Bool { WatchProgress.completed(key(title)) }
    func message(text: String) { onMessage?(text) }
}

struct SharedCatalogView: UIViewControllerRepresentable {
    let portal: Portal
    let movies: Bool
    let refresh: Int
    let onPlay: (Title, URL, Double) -> Void
    let onMessage: (String) -> Void

    final class Coordinator {
        var catalog: IosCatalog?
        var host: VodHost?
        var refresh = 0
    }

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIViewController(context: Context) -> UIViewController {
        let host = VodHost(portal: portal)
        host.onPlay = onPlay
        host.onMessage = onMessage
        let catalog = IosCatalog(address: portal.address, mac: portal.mac, movies: movies, host: host)
        context.coordinator.host = host
        context.coordinator.catalog = catalog
        context.coordinator.refresh = refresh
        return catalog.controller(accentKey: Theme.accentKey)
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {
        context.coordinator.host?.onPlay = onPlay
        context.coordinator.host?.onMessage = onMessage
        if context.coordinator.refresh != refresh {
            context.coordinator.refresh = refresh
            context.coordinator.catalog?.refreshProgress()
        }
    }
}
