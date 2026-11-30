import SwiftUI
import AVKit
import UniformTypeIdentifiers
import Shared

/// StreamWatch for iOS in the look of the current Android app: top bar with the logo and the
/// areas, near-black surfaces, MenuButton/SettingRow look, accent gradient.
struct ContentView: View {
    @StateObject private var store = Store()
    // Changing the accent redraws everything in the new colours.
    @AppStorage("accent") private var accent = "BETA_IOS"
    @Environment(\.verticalSizeClass) private var heightClass

    var body: some View {
        GeometryReader { geo in
            Group {
                if store.portals.isEmpty { WelcomeView(store: store) } else { RootView(store: store).id(accent) }
            }
            .environment(\.metrics, Metrics(size: geo.size, compactHeight: heightClass == .compact))
        }
        .preferredColorScheme(.dark)
        .tint(Theme.accent)
        .background(Theme.surface.ignoresSafeArea())
    }
}

enum Destination: String, CaseIterable, Identifiable {
    case live, movies, series, search, settings
    var id: String { rawValue }
    var label: String {
        switch self {
        case .live: return "Live-TV"
        case .movies: return "Filme"
        case .series: return "Serien"
        case .search: return "Suche"
        case .settings: return "Einstellungen"
        }
    }
    var icon: String {
        switch self {
        case .live: return "tv"
        case .movies: return "film"
        case .series: return "play.rectangle.on.rectangle"
        case .search: return "magnifyingglass"
        case .settings: return "gearshape"
        }
    }
}

struct RootView: View {
    @Environment(\.metrics) private var metrics
    @ObservedObject var store: Store
    @SceneStorage("destination") private var destination: Destination = .live

    var body: some View {
        VStack(spacing: metrics.s(8)) {
            // Top navigation like Android: logo and the areas in a rounded bar.
            HStack(spacing: 8) {
                StreamWatchLogo(height: metrics.logo)
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 4) {
                        ForEach(Destination.allCases) { entry in
                            Button { destination = entry } label: {
                                HStack(spacing: 9) { Image(systemName: entry.icon).frame(width: 20); Text(entry.label).font(.callout.weight(.medium)) }
                            }
                            .buttonStyle(MenuButtonStyle(selected: destination == entry, tint: true))
                        }
                    }
                }
            }
            .padding(.horizontal, metrics.s(10)).padding(.vertical, metrics.compact ? 0 : metrics.s(4))
            .background(Theme.container, in: RoundedRectangle(cornerRadius: 14))

            Group {
                switch destination {
                case .live: LiveView(store: store)
                case .movies: SharedVodView(store: store, section: .movies).id("movies-\(store.selectedPortalId ?? "")")
                case .series: SharedVodView(store: store, section: .series).id("series-\(store.selectedPortalId ?? "")")
                case .search: SearchView(store: store)
                case .settings: SettingsView(store: store)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .padding(metrics.pagePadding)
        .background(Theme.surface.ignoresSafeArea())
    }
}

// MARK: Backup import

struct BackupImporter: ViewModifier {
    @ObservedObject var store: Store
    @Binding var isPresented: Bool
    @State private var pending: Data?
    @State private var password = ""
    @State private var askPassword = false
    @State private var message: String?

    func body(content: Content) -> some View {
        content
            .fileImporter(isPresented: $isPresented, allowedContentTypes: [.data, .item]) { result in
                guard case .success(let url) = result else { return }
                let access = url.startAccessingSecurityScopedResource()
                defer { if access { url.stopAccessingSecurityScopedResource() } }
                guard let data = try? Data(contentsOf: url) else { message = "Die Datei ließ sich nicht lesen."; return }
                if BackupReader.isProtected(data) { pending = data; password = ""; askPassword = true } else { read(data, password: nil) }
            }
            .alert("Passwort der Sicherung", isPresented: $askPassword) {
                SecureField("Passwort", text: $password)
                Button("Öffnen") { if let pending { read(pending, password: password) } }
                Button("Abbrechen", role: .cancel) { pending = nil }
            }
            .alert("Sicherung", isPresented: Binding(get: { message != nil }, set: { if !$0 { message = nil } })) {
                Button("OK", role: .cancel) {}
            } message: { Text(message ?? "") }
    }

    private func read(_ data: Data, password: String?) {
        do {
            let portals = try BackupReader.portals(from: data, password: password)
            store.importPortals(portals)
            pending = nil
            message = portals.count == 1 ? "1 Portal übernommen." : "\(portals.count) Portale übernommen."
            Task { await store.refresh() }
        } catch {
            message = error.localizedDescription
        }
    }
}

struct WelcomeView: View {
    @ObservedObject var store: Store
    @State private var importing = false
    @State private var sources = false

    var body: some View {
        VStack(spacing: 18) {
            StreamWatchLogo(height: 44)
            Text("Übernimm deine Portale aus der Sicherung der Android-App (Einstellungen → Sicherung) oder trage ein Portal von Hand ein.")
                .multilineTextAlignment(.center).foregroundStyle(Theme.onSurfaceVariant).frame(maxWidth: 520)
            VStack(spacing: 8) {
                SettingRow(title: "Sicherung importieren") { importing = true }
                SettingRow(title: "Portal von Hand hinzufügen") { sources = true }
            }
            .frame(maxWidth: 420)
        }
        .padding(32)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Theme.surface.ignoresSafeArea())
        .modifier(BackupImporter(store: store, isPresented: $importing))
        .sheet(isPresented: $sources) { SourcesView(store: store) }
    }
}

// MARK: Live TV

/// Live-TV like the Android guide: preview and programme info at the top, the channels below;
/// the categories come in from the left (button or swipe right). First tap previews a channel,
/// the second tap (or a tap on the preview) opens it in full screen.
struct LiveView: View {
    @Environment(\.metrics) private var metrics
    @ObservedObject var store: Store
    @StateObject private var preview = LivePreview()
    @StateObject private var guide = GuideStore()
    @StateObject private var merge = LiveMerge()
    @State private var guideHandle = GuideHandle()
    @State private var category: CategoryEntry?
    @State private var highlighted: Channel?
    @State private var fullscreen: Channel?
    @State private var showCategories = false
    private var compact: Bool { metrics.compact }

    var body: some View { decorate(layout) }

    private var layout: some View {
        VStack(alignment: .leading, spacing: compact ? 4 : 6) {
            HStack(alignment: .top, spacing: metrics.s(16)) {
                ZStack {
                    Theme.containerLow
                    if let player = preview.player {
                        PlayerLayerView(player: player)
                    } else {
                        Image(systemName: "tv").font(.largeTitle).foregroundStyle(Theme.onSurfaceVariant)
                    }
                    if preview.loading { ProgressView() }
                }
                .frame(width: metrics.preview.width, height: metrics.preview.height)
                .clipShape(RoundedRectangle(cornerRadius: 12))
                .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(preview.channel != nil ? Theme.accent : .clear, lineWidth: 1.5))
                .onTapGesture { if let channel = preview.channel ?? highlighted { openFullscreen(channel) } }

                VStack(alignment: .leading, spacing: 5) {
                    if let channel = highlighted ?? preview.channel {
                        let current = guide.current(channel)
                        Text(current.map { "\(channel.name) · \(guideTimes($0))" } ?? channel.name)
                            .font(.callout.weight(.medium)).foregroundStyle(Theme.accent).lineLimit(1)
                        Text(current?.title ?? "Keine Programmdaten").font(compact ? .headline : .title2.weight(.semibold)).lineLimit(1).minimumScaleFactor(0.7)
                        if let current, let start = current.start, let end = current.end, end > start {
                            let now = Date()
                            HStack(spacing: 8) {
                                ProgressView(value: min(1, max(0, now.timeIntervalSince(start) / end.timeIntervalSince(start)))).frame(width: 72)
                                Text("noch \(Int((end.timeIntervalSince(now) + 59) / 60)) Min").font(.caption2).foregroundStyle(Theme.onSurfaceVariant)
                            }
                        }
                        if let text = current?.description { Text(text).font(.caption).lineLimit(compact ? 1 : 3) }
                        if current == nil, let status = guide.status {
                            Text("Programmdaten: \(status)").font(.caption2).foregroundStyle(Theme.onSurfaceVariant).lineLimit(2)
                        }
                        if let message = preview.message { Text(message).font(.caption).foregroundStyle(.orange) }
                        if !compact {
                            Text(preview.channel == channel ? "Tippen auf das Bild oder noch einmal auf den Sender: Vollbild" : "Noch einmal tippen: abspielen")
                                .font(.caption).foregroundStyle(Theme.onSurfaceVariant)
                        }
                    } else {
                        Text(category?.genre.name ?? "Live-TV").font(.callout.weight(.medium)).foregroundStyle(Theme.accent)
                        Text("Sender wählen").font(.title2.weight(.semibold))
                    }
                }
            }
            .frame(maxWidth: .infinity, maxHeight: metrics.preview.height, alignment: .leading)
            .frame(height: metrics.preview.height)
            .clipped()

            HStack(spacing: 8) {
                Button { withAnimation { showCategories.toggle() } } label: {
                    HStack(spacing: 8) { Image(systemName: "sidebar.left"); Text(category?.genre.name ?? "Kategorien").lineLimit(1) }
                }
                .buttonStyle(MenuButtonStyle(selected: showCategories, tint: true))
                Spacer()
                if let error = store.error { Text(error).font(.caption).foregroundStyle(.orange).lineLimit(1) }
                if store.loading { ProgressView() } else {
                    Button { Task { await store.refresh() } } label: { Image(systemName: "arrow.clockwise") }.buttonStyle(MenuButtonStyle())
                }
            }

            HStack(alignment: .top, spacing: 8) {
                if showCategories {
                    // The category list of the Android app (shared buttons; long press: move, hide).
                    SharedCategoryPanel(names: categories.map { $0.genre.name }, counts: categories.map { $0.channels.count },
                                        selected: category?.genre.name, onSelect: { name in
                                            category = categories.first { $0.genre.name == name }
                                            withAnimation { showCategories = false }
                                        }, onAction: { name, action in categoryAction(name, action) })
                    .clipShape(RoundedRectangle(cornerRadius: 12))
                    .frame(width: metrics.sidePanel)
                    .transition(.move(edge: .leading))
                }
                // The programme guide of the Android app (shared ProgrammeTimeline).
                if store.channels.isEmpty {
                    Text(store.loading ? "Sender werden geladen …" : "Noch keine Sender geladen.").foregroundStyle(Theme.onSurfaceVariant).padding()
                        .frame(maxWidth: .infinity, alignment: .topLeading)
                } else if let portal = store.selectedPortal {
                    SharedGuideView(portal: portal, channels: category?.channels ?? [], playingId: preview.channel?.streamId,
                                    sources: guideSources(fallback: portal),
                                    handle: guideHandle, onMenuAction: { menuAction($0, $1) },
                                    onHighlight: { highlighted = $0 }, onPlay: { tap($0) })
                        .id(portal.id)
                }
            }
        }
    }

    private func decorate(_ layout: some View) -> some View {
        layout
        .simultaneousGesture(DragGesture(minimumDistance: 30).onEnded { value in
            // Like Android: swipe left = remote left opens the categories, swipe right closes them.
            if abs(value.translation.width) > abs(value.translation.height) * 1.2 {
                withAnimation { showCategories = value.translation.width < 0 }
            }
        })
        .task {
            if store.channels.isEmpty { await store.refresh() }
            await store.loadOtherPortals()
            await merge.rebuild(store: store)
        }
        .onChange(of: store.otherChannels.count) { _ in Task { await merge.rebuild(store: store) } }
        .onChange(of: store.liveCountries) { _ in Task { await merge.rebuild(store: store) } }
        .onChange(of: store.editsVersion) { _ in Task { await merge.rebuild(store: store) } }
        .onChange(of: merge.categories.count) { _ in keepCategory() }
        .onAppear { guide.reset(for: store.selectedPortal) }
        .onChange(of: store.selectedPortalId) { _ in guide.reset(for: store.selectedPortal) }
        .onChange(of: store.channels.count) { _ in Task { await merge.rebuild(store: store) }; keepCategory() }
        .onAppear { if category == nil { category = categories.first } }
        .onDisappear { preview.stop() }
        .fullScreenCover(item: $fullscreen, onDismiss: { if let channel = highlighted { start(channel) } }) { channel in
            if let links = links(for: channel) {
                PlayerView(title: channel.name, zap: { step in zap(step) },
                           fallbacks: links.fallbacks) { try await links.primary() }
            }
        }
    }

    /// Keeps the open category when it still exists, otherwise opens the first one.
    private func keepCategory() {
        if category == nil || !categories.contains(where: { $0.id == category?.id }) { category = categories.first }
    }

    /// The portal of each shown channel (merged list: the portal of its first stream).
    private func guideSources(fallback: Portal) -> [Portal] {
        (category?.channels ?? []).map { channel -> Portal in merge.streams(of: channel).first?.portal ?? fallback }
    }

    /// A row of the category menu (Android window) was chosen: move one step or hide (like on Android).
    private func categoryAction(_ name: String, _ action: String) {
        switch action {
        case "up", "down":
            IosLiveCatalog.shared.moveCategory(shown: categories.dropFirst().map { $0.genre.name }, name: name, up: action == "up")
        case "hide": IosLiveCatalog.shared.setCategoryHidden(name: name, hide: true)
        default: return
        }
        store.editsVersion += 1
    }

    /// A row of the channel menu (the Android window in the shared guide) was chosen.
    private func menuAction(_ channel: Channel, _ action: String) {
        switch action {
        case "up", "down": if let category { merge.move(channel, in: category, up: action == "up", store: store) }
        case "hide", "show": LiveMerge.setHidden(channel.name, action == "hide", store: store)
        case "epg": if let id = channel.streamId { guideHandle.guide?.refresh(id: id) }
        default: break
        }
    }

    private func tap(_ channel: Channel) {
        if preview.channel == channel || highlighted == channel && preview.channel != nil { openFullscreen(channel); return }
        if highlighted == channel { start(channel); return }
        highlighted = channel
        start(channel)
    }

    private func start(_ channel: Channel) {
        guard let links = links(for: channel) else { return }
        preview.play(channel, primary: links.primary, fallbacks: links.fallbacks)
    }

    /// The stream links of a channel: with several portals all its streams of the merged list (best
    /// first, the others are tried in turn), otherwise the chosen portal and the same name elsewhere.
    private func links(for channel: Channel) -> (primary: () async throws -> URL, fallbacks: [() async throws -> URL])? {
        let resolvers = merge.streams(of: channel).compactMap { entry -> (() async throws -> URL)? in
            guard let client = try? store.client(for: entry.portal) else { return nil }
            return { try await client.streamURL(for: entry.channel) }
        }
        if let first = resolvers.first { return (first, Array(resolvers.dropFirst())) }
        guard let portal = store.selectedPortal, let client = try? store.client(for: portal) else { return nil }
        return ({ try await client.streamURL(for: channel) }, store.alternatives(for: channel))
    }

    /// Full screen: swipe up = next channel, down = previous one (in the open category), like Android.
    private func zap(_ step: Int) -> (String, () async throws -> URL, [() async throws -> URL])? {
        let list = category?.channels ?? []
        guard let current = highlighted, let index = list.firstIndex(of: current), !list.isEmpty else { return nil }
        let next = list[(index + step + list.count) % list.count]
        highlighted = next
        guard let links = links(for: next) else { return nil }
        return (next.name, links.primary, links.fallbacks)
    }

    private func openFullscreen(_ channel: Channel) {
        preview.stop()
        fullscreen = channel
    }

    /// "Alle Sender", then the categories in the portal's order; channels without a category last.
    private var categories: [CategoryEntry] {
        // Several portals: the merged list with the categories of the Android app.
        if !merge.categories.isEmpty { return merge.categories }
        guard !store.channels.isEmpty else { return [] }
        let byGenre = Dictionary(grouping: store.channels) { $0.genreId ?? "" }
        var list = [CategoryEntry(genre: Genre(id: "*", name: "Alle Sender"), channels: store.channels)]
        list += store.genres.compactMap { genre in byGenre[genre.id].map { CategoryEntry(genre: genre, channels: $0) } }
        let known = Set(store.genres.map(\.id))
        let rest = store.channels.filter { !known.contains($0.genreId ?? "") }
        if !rest.isEmpty && rest.count != store.channels.count { list.append(CategoryEntry(genre: Genre(id: "-", name: "Ohne Kategorie"), channels: rest)) }
        return list
    }
}

/// The small Live-TV preview (Apple's player, muted controls; full screen opens the real player).
@MainActor
final class LivePreview: ObservableObject {
    @Published var player: AVPlayer?
    @Published var channel: Channel?
    @Published var loading = false
    @Published var message: String?
    private var task: Task<Void, Never>?

    func play(_ channel: Channel, client: StalkerClient, fallbacks: [() async throws -> URL] = []) {
        play(channel, primary: { try await client.streamURL(for: channel) }, fallbacks: fallbacks)
    }

    func play(_ channel: Channel, primary: @escaping () async throws -> URL, fallbacks: [() async throws -> URL] = []) {
        stop()
        self.channel = channel
        loading = true
        task = Task {
            do {
                var url: URL?
                var lastError: Error?
                for resolve in [primary] + fallbacks {
                    do { url = try await resolve(); break } catch { lastError = error }
                }
                guard let url else { throw lastError ?? PortalError.noLink }
                guard !Task.isCancelled else { return }
                let item = AVPlayerItem(url: PlayerModel.appleCandidates(for: url).first ?? url)
                let player = AVPlayer(playerItem: item)
                self.player = player
                player.play()
            } catch {
                message = error.localizedDescription
            }
            loading = false
        }
    }

    func stop() {
        task?.cancel()
        player?.pause()
        player = nil
        channel = nil
        message = nil
        loading = false
    }
}

struct PlayerLayerView: UIViewRepresentable {
    let player: AVPlayer

    final class LayerView: UIView {
        override class var layerClass: AnyClass { AVPlayerLayer.self }
        var playerLayer: AVPlayerLayer { layer as! AVPlayerLayer }
    }

    func makeUIView(context: Context) -> LayerView {
        let view = LayerView()
        view.playerLayer.videoGravity = .resizeAspect
        view.playerLayer.player = player
        return view
    }

    func updateUIView(_ view: LayerView, context: Context) { view.playerLayer.player = player }
}

struct CategoryEntry: Identifiable {
    let genre: Genre
    let channels: [Channel]
    var id: String { genre.id }
}

/// A channel cell of the Android guide: number, logo, name; the playing one with a play mark and frame.
struct GuideRow: View {
    @Environment(\.metrics) private var metrics
    let channel: Channel
    var highlighted = false
    var playing = false
    /// iPhone in landscape: lower rows, without the "next" column.
    var compact = false
    var current: Programme?
    var next: Programme?
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            GeometryReader { geo in
            let free = max(0, geo.size.width - 4)
            HStack(spacing: 2) {
                // Channel cell (Android: weight 1.25 of the row).
                HStack(spacing: 6) {
                    Text(channel.number.map(String.init) ?? "").font(.caption.monospacedDigit()).frame(width: 32, alignment: .leading)
                    AsyncImage(url: channel.logo.flatMap(URL.init(string:))) { image in image.resizable().scaledToFit() } placeholder: { Color.clear }
                        .frame(width: 28, height: 24)
                    Text(channel.name).font(.callout.weight(.medium)).lineLimit(2).frame(maxWidth: .infinity, alignment: .leading)
                    if playing { Image(systemName: "play.fill").font(.caption2) }
                }
                .padding(.horizontal, 6)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(highlighted ? Theme.accent.opacity(0.22) : Theme.containerHigh)
                .overlay { if playing { RoundedRectangle(cornerRadius: 4).strokeBorder(Theme.accent, lineWidth: 1.5) } }
                .clipShape(RoundedRectangle(cornerRadius: 4))
                .frame(width: free * (compact ? 0.45 : 0.40))
                // Programme cells: now (with progress) and next.
                programmeCell(current, live: true).frame(width: free * (compact ? 0.55 : 0.36))
                if !compact { programmeCell(next, live: false).frame(width: free * 0.24) }
            }
            }
            .frame(maxWidth: .infinity)
            .frame(height: metrics.rowHeight)
        }
        .buttonStyle(.plain)
        .foregroundStyle(Theme.onSurface)
    }

    @ViewBuilder private func programmeCell(_ programme: Programme?, live: Bool) -> some View {
        VStack(alignment: .leading, spacing: 1) {
            Text(programme?.title ?? (live ? "Keine Programmdaten" : "")).font(.caption.weight(.medium)).lineLimit(1)
            if let programme { Text(guideTimes(programme)).font(.caption2).foregroundStyle(Theme.onSurfaceVariant) }
        }
        .padding(.horizontal, 6)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
        .background(alignment: .leading) {
            ZStack(alignment: .leading) {
                Theme.container
                if live, let programme, let start = programme.start, let end = programme.end, end > start {
                    GeometryReader { geo in
                        Theme.accent.opacity(0.16)
                            .frame(width: geo.size.width * min(1, max(0, Date().timeIntervalSince(start) / end.timeIntervalSince(start))))
                    }
                }
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 4))
    }
}

/// Simple channel row (search results).
struct ChannelRow: View {
    let channel: Channel
    let onPlay: () -> Void

    var body: some View { GuideRow(channel: channel, onTap: onPlay) }
}

// MARK: Search

/// Search over the Live-TV channels with the shared logic of the Android app (Kotlin).
struct SearchView: View {
    @ObservedObject var store: Store
    @State private var query = ""
    @State private var playing: Channel?

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            TextField("Suche", text: $query)
                .padding(14)
                .overlay(RoundedRectangle(cornerRadius: 6).strokeBorder(Theme.outline))
                .autocorrectionDisabled()
            let results = results
            if !query.trimmingCharacters(in: .whitespaces).isEmpty {
                Text(results.isEmpty ? "Keine Treffer" : "Live-TV (\(results.count))").font(.caption).foregroundStyle(Theme.onSurfaceVariant)
            }
            ScrollView { LazyVStack(spacing: 2) { ForEach(results) { channel in ChannelRow(channel: channel) { playing = channel } } } }
        }
        .fullScreenCover(item: $playing) { channel in
            if let portal = store.selectedPortal, let client = try? store.client(for: portal) {
                PlayerView(title: channel.name) { try await client.streamURL(for: channel) }
            }
        }
    }

    private var results: [Channel] {
        let term = query.trimmingCharacters(in: .whitespaces)
        guard !term.isEmpty else { return [] }
        return Array(store.channels.lazy.filter { SearchKt.matchesSearch(name: $0.name, term: term) }.prefix(300))
    }
}

// MARK: Settings

/// Settings like Android: sections on the left, the rows of the chosen section on the right.
struct SettingsView: View {
    @Environment(\.metrics) private var metrics
    @EnvironmentObject private var updates: AppUpdates
    @ObservedObject var store: Store
    @SceneStorage("settingsSection") private var section = "Quellen"
    @State private var sources = false
    @State private var importing = false
    @State private var countries: [IosLiveCountry] = []
    private var hiddenChannels: [String] { _ = store.editsVersion; return IosLiveCatalog.shared.hiddenNames() }
    private var hiddenCategories: [String] { _ = store.editsVersion; return IosLiveCatalog.shared.hiddenCategoryNames() }
    private let sections = ["Quellen", "Länder", "Sender", "Darstellung", "Bedienung", "Sicherung", "Über"]

    var body: some View {
        HStack(alignment: .top, spacing: metrics.s(20)) {
            Panel {
                ForEach(sections, id: \.self) { entry in
                    MenuRow(selected: entry == section, tint: true, action: { section = entry }) { Text(entry) }
                }
            }
            .frame(width: metrics.settingsMenu)

            ScrollView {
                VStack(alignment: .leading, spacing: 6) {
                    Text(section).font(.headline).foregroundStyle(Theme.accent)
                    switch section {
                    case "Quellen":
                        SettingRow(title: "Portale verwalten") { sources = true }
                        ForEach(store.portals) { portal in
                            SettingRow(title: portal.label, value: portal.id == store.selectedPortalId ? "aktiv" : (portal.enabled ? nil : "aus")) {
                                store.select(portal)
                            }
                        }
                        // Like the Android app: the channels of all active portals in one list, or only the chosen
                        // portal (then optionally with its channel variants merged).
                        SettingRow(title: "Quellen zusammenführen", value: store.mergeSources ? "an" : "aus") {
                            store.mergeSources.toggle()
                            store.editsVersion += 1
                        }
                        if !store.mergeSources, let id = store.selectedPortalId {
                            SettingRow(title: "Sendervarianten innerhalb des Portals zusammenführen",
                                       value: store.mergedPortals.contains(id) ? "an" : "aus") {
                                if store.mergedPortals.contains(id) { store.mergedPortals.removeAll { $0 == id } } else { store.mergedPortals.append(id) }
                                store.editsVersion += 1
                            }
                        }
                    case "Länder":
                        Text("Live-TV zeigt nur die Sender der gewählten Länder. Keine Auswahl: alle Länder.")
                            .font(.caption).foregroundStyle(Theme.onSurfaceVariant)
                        if countries.isEmpty { Text("Länder werden ermittelt …").foregroundStyle(Theme.onSurfaceVariant) }
                        ForEach(countries.map { $0.code }, id: \.self) { code in
                            SettingRow(title: countries.first { $0.code == code }?.name ?? code,
                                       value: store.liveCountries.contains(code) ? "an" : nil) {
                                if store.liveCountries.contains(code) { store.liveCountries.removeAll { $0 == code } } else { store.liveCountries.append(code) }
                            }
                        }
                        if !store.liveCountries.isEmpty {
                            SettingRow(title: "Alle Länder zeigen") { store.liveCountries = [] }
                        }
                    case "Sender":
                        Text("Ausgeblendete Sender (lange auf einen Sender im Programmführer tippen, um ihn auszublenden). Antippen blendet ihn wieder ein.")
                            .font(.caption).foregroundStyle(Theme.onSurfaceVariant)
                        if hiddenChannels.isEmpty { Text("Keine Sender ausgeblendet.").foregroundStyle(Theme.onSurfaceVariant) }
                        ForEach(hiddenChannels, id: \.self) { name in
                            SettingRow(title: name, value: "einblenden") { LiveMerge.setHidden(name, false, store: store) }
                        }
                        Text("Ausgeblendete Kategorien").font(.subheadline).foregroundStyle(Theme.onSurfaceVariant).padding(.top, 8)
                        if hiddenCategories.isEmpty { Text("Keine Kategorien ausgeblendet.").foregroundStyle(Theme.onSurfaceVariant) }
                        ForEach(hiddenCategories, id: \.self) { name in
                            SettingRow(title: name, value: "einblenden") {
                                IosLiveCatalog.shared.setCategoryHidden(name: name, hide: false)
                                store.editsVersion += 1
                            }
                        }
                    case "Darstellung":
                        SharedAccentPalette().frame(height: 640)
                    case "Bedienung":
                        Text("Touch (Wischen und Tippen)").font(.subheadline).foregroundStyle(Theme.onSurfaceVariant)
                        SettingRow(title: "Nach links wischen (Live-TV): Kategorien öffnen") {}
                        SettingRow(title: "Nach rechts wischen (Live-TV): Kategorien schließen") {}
                        SettingRow(title: "Nach oben wischen (Vollbild): Nächster Sender") {}
                        SettingRow(title: "Nach unten wischen (Vollbild): Vorheriger Sender") {}
                        SettingRow(title: "Auf das Vollbild tippen: Player-Steuerung anzeigen") {}
                        Text("Wie in der Android-App. Eigene Belegungen kommen mit einem der nächsten Updates.").font(.caption).foregroundStyle(Theme.onSurfaceVariant)
                    case "Sicherung":
                        SettingRow(title: "Sicherung der Android-App importieren") { importing = true }
                    default:
                        SettingRow(title: "Version", value: "\(updates.installedVersion) (\(updates.installedBuild))") {}
                        if let update = updates.available {
                            SettingRow(title: "Update installieren", value: "\(update.version) (\(update.build))") { updates.install() }
                        } else {
                            SettingRow(title: "Nach Updates suchen",
                                       value: updates.checking ? "prüft …" : (updates.lastCheck == nil ? nil : "aktuell")) {
                                Task { await updates.check() }
                            }
                        }
                    }
                }
            }
        }
        .sheet(isPresented: $sources) { SourcesView(store: store) }
        .task(id: section) { if section == "Länder" && countries.isEmpty { countries = await LiveMerge.countries(store: store) } }
        .modifier(BackupImporter(store: store, isPresented: $importing))
    }
}

/// The guide of the Live-TV page, for the channel menu.
final class GuideHandle { weak var guide: IosGuide? }

/// The programme guide of the Android app (shared/ui/ProgrammeTimeline.kt) inside the Live-TV page.
struct SharedGuideView: UIViewControllerRepresentable {
    let portal: Portal
    let channels: [Channel]
    let playingId: String?
    /// The portal of each channel (merged list: the portal of its first stream); empty: all from [portal].
    var sources: [Portal] = []
    /// Gives the Live-TV page the guide (channel menu "EPG aktualisieren").
    var handle: GuideHandle? = nil
    /// Long press on a channel: the channel menu.
    var onMenu: ((Channel) -> Void)? = nil
    /// The channel menu of the Android app (shared window): "up", "down", "hide", "show", "epg".
    var onMenuAction: ((Channel, String) -> Void)? = nil
    let onHighlight: (Channel) -> Void
    let onPlay: (Channel) -> Void

    final class Coordinator {
        var guide: IosGuide?
        var onHighlight: ((Channel) -> Void)?
        var onPlay: ((Channel) -> Void)?
        var onMenu: ((Channel) -> Void)?
        var onMenuAction: ((Channel, String) -> Void)?
    }

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIViewController(context: Context) -> UIViewController {
        let coordinator = context.coordinator
        coordinator.onHighlight = onHighlight
        coordinator.onPlay = onPlay
        let guide = IosGuide(address: portal.address, mac: portal.mac,
                             onHighlight: { coordinator.onHighlight?(Channel(shared: $0)) },
                             onPlay: { coordinator.onPlay?(Channel(shared: $0)) })
        coordinator.guide = guide
        coordinator.onMenu = onMenu
        guide.onMenu = { coordinator.onMenu?(Channel(shared: $0)) }
        if onMenuAction != nil {
            coordinator.onMenuAction = onMenuAction
            guide.onMenuAction = { channel, action in coordinator.onMenuAction?(Channel(shared: channel), action) }
        }
        handle?.guide = guide
        hand(channels, to: guide)
        guide.setPlaying(id: playingId)
        return guide.controller(accentKey: Theme.accentKey)
    }

    private func hand(_ channels: [Channel], to guide: IosGuide) {
        if sources.count == channels.count && !channels.isEmpty {
            guide.showFrom(list: channels.map { $0.sharedChannel }, addresses: sources.map { $0.address }, macs: sources.map { $0.mac })
        } else {
            guide.show(list: channels.map { $0.sharedChannel })
        }
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {
        context.coordinator.onHighlight = onHighlight
        context.coordinator.onPlay = onPlay
        context.coordinator.onMenu = onMenu
        context.coordinator.onMenuAction = onMenuAction
        if let guide = context.coordinator.guide { hand(channels, to: guide) }
        context.coordinator.guide?.setPlaying(id: playingId)
    }
}
