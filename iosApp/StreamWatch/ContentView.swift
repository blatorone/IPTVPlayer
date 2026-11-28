import SwiftUI
import UniformTypeIdentifiers
import Shared

/// StreamWatch for iOS, in the look of the Android app: menu on the left (Live-TV, Filme, Serien,
/// Suche, Einstellungen), dark surfaces, the accent gradient.
struct ContentView: View {
    @StateObject private var store = Store()

    var body: some View {
        Group {
            if store.portals.isEmpty { WelcomeView(store: store) } else { RootView(store: store) }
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
    @ObservedObject var store: Store
    @State private var destination: Destination = .live

    var body: some View {
        HStack(spacing: 0) {
            // Main menu like the Android app.
            VStack(alignment: .leading, spacing: 6) {
                Text("StreamWatch").font(.headline).foregroundStyle(Theme.gradient).padding(.bottom, 8)
                ForEach(Destination.allCases) { entry in
                    MenuRow(selected: destination == entry, action: { destination = entry }) {
                        Label(entry.label, systemImage: entry.icon).lineLimit(1)
                    }
                }
                Spacer()
                if let portal = store.selectedPortal {
                    Text(portal.label).font(.caption2).foregroundStyle(Theme.onSurfaceVariant).lineLimit(1)
                }
            }
            .padding(12)
            .frame(width: 190)
            .background(Theme.containerLow)

            Group {
                switch destination {
                case .live: LiveView(store: store)
                case .movies: VodView(store: store, section: .movies).id("movies-\(store.selectedPortalId ?? "")")
                case .series: VodView(store: store, section: .series).id("series-\(store.selectedPortalId ?? "")")
                case .search: SearchView(store: store)
                case .settings: SettingsView(store: store)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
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
            Image(systemName: "play.tv").font(.system(size: 56)).foregroundStyle(Theme.gradient)
            Text("StreamWatch").font(.largeTitle.bold())
            Text("Übernimm deine Portale aus der Sicherung der Android-App (Einstellungen → Sicherung) oder trage ein Portal von Hand ein.")
                .multilineTextAlignment(.center).foregroundStyle(Theme.onSurfaceVariant).frame(maxWidth: 520)
            HStack(spacing: 12) {
                MenuRow(selected: true, action: { importing = true }) { Label("Sicherung importieren", systemImage: "square.and.arrow.down") }.fixedSize()
                MenuRow(action: { sources = true }) { Label("Portal von Hand hinzufügen", systemImage: "plus") }.fixedSize()
            }
        }
        .padding(32)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Theme.surface.ignoresSafeArea())
        .modifier(BackupImporter(store: store, isPresented: $importing))
        .sheet(isPresented: $sources) { SourcesView(store: store) }
    }
}

// MARK: Live TV

struct LiveView: View {
    @ObservedObject var store: Store
    @State private var category: CategoryEntry?
    @State private var playing: Channel?

    var body: some View {
        HStack(alignment: .top, spacing: 14) {
            Panel {
                SectionHeader(title: category?.genre.name ?? "Live-TV", subtitle: "Kategorien")
                if let error = store.error { Text(error).font(.caption).foregroundStyle(.orange) }
                if store.channels.isEmpty {
                    if store.loading { ProgressView("Sender werden geladen …") } else { Text("Noch keine Sender geladen.").foregroundStyle(Theme.onSurfaceVariant) }
                }
                ScrollView {
                    LazyVStack(spacing: 6) {
                        ForEach(categories) { entry in
                            MenuRow(selected: entry.id == category?.id, action: { category = entry }) {
                                HStack { Text(entry.genre.name).lineLimit(1); Spacer(); Text("\(entry.channels.count)").foregroundStyle(Theme.onSurfaceVariant) }
                            }
                        }
                    }
                }
            }
            .frame(width: 280)

            Panel {
                HStack {
                    SectionHeader(title: category?.genre.name ?? "Sender", subtitle: "Sender")
                    Spacer()
                    if store.loading { ProgressView() } else {
                        Button { Task { await store.refresh() } } label: { Image(systemName: "arrow.clockwise") }
                    }
                }
                ScrollView {
                    LazyVStack(spacing: 6) {
                        ForEach(category?.channels ?? []) { channel in ChannelRow(channel: channel) { playing = channel } }
                    }
                }
            }
        }
        .padding(14)
        .task { if store.channels.isEmpty { await store.refresh() } }
        .onChange(of: store.channels.count) { _ in if category == nil || !categories.contains(where: { $0.id == category?.id }) { category = categories.first } }
        .onAppear { if category == nil { category = categories.first } }
        .fullScreenCover(item: $playing) { channel in
            if let portal = store.selectedPortal, let client = try? store.client(for: portal) {
                PlayerView(title: channel.name) { try await client.streamURL(for: channel) }
            }
        }
    }

    /// "Alle Sender", then the categories in the portal's order; channels without a category last.
    private var categories: [CategoryEntry] {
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

struct CategoryEntry: Identifiable {
    let genre: Genre
    let channels: [Channel]
    var id: String { genre.id }
}

struct ChannelRow: View {
    let channel: Channel
    let onPlay: () -> Void

    var body: some View {
        MenuRow(action: onPlay) {
            HStack(spacing: 12) {
                if let number = channel.number { Text("\(number)").font(.caption.monospacedDigit()).foregroundStyle(Theme.onSurfaceVariant).frame(width: 34, alignment: .trailing) }
                AsyncImage(url: channel.logo.flatMap(URL.init(string:))) { image in image.resizable().scaledToFit() } placeholder: {
                    Image(systemName: "tv").foregroundStyle(Theme.onSurfaceVariant)
                }
                .frame(width: 44, height: 28)
                Text(channel.name).lineLimit(1)
                Spacer()
                Image(systemName: "play.fill").foregroundStyle(Theme.accent)
            }
        }
    }
}

// MARK: Search

/// Search over the Live-TV channels with the shared logic of the Android app (Kotlin).
struct SearchView: View {
    @ObservedObject var store: Store
    @State private var query = ""
    @State private var playing: Channel?

    var body: some View {
        Panel {
            SectionHeader(title: "Suche", subtitle: "Live-TV")
            TextField("Sender suchen", text: $query)
                .padding(12).background(Theme.containerHigh, in: RoundedRectangle(cornerRadius: Theme.corner))
                .autocorrectionDisabled()
            let results = results
            if !query.trimmingCharacters(in: .whitespaces).isEmpty {
                Text(results.isEmpty ? "Keine Treffer" : "\(results.count) Treffer").font(.caption).foregroundStyle(Theme.onSurfaceVariant)
            }
            ScrollView {
                LazyVStack(spacing: 6) { ForEach(results) { channel in ChannelRow(channel: channel) { playing = channel } } }
            }
        }
        .padding(14)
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

struct SettingsView: View {
    @ObservedObject var store: Store
    @State private var sources = false
    @State private var importing = false

    var body: some View {
        Panel {
            SectionHeader(title: "Einstellungen")
            MenuRow(action: { sources = true }) { Label("Quellen (Portale)", systemImage: "antenna.radiowaves.left.and.right") }
            MenuRow(action: { importing = true }) { Label("Sicherung der Android-App importieren", systemImage: "square.and.arrow.down") }
            Text("Portal für Live-TV, Filme und Serien").font(.caption).foregroundStyle(Theme.onSurfaceVariant).padding(.top, 8)
            ForEach(store.portals) { portal in
                MenuRow(selected: portal.id == store.selectedPortalId, action: { store.select(portal) }) {
                    HStack { Text(portal.label); Spacer(); if !portal.enabled { Text("aus").foregroundStyle(Theme.onSurfaceVariant) } }
                }
            }
            Spacer()
            Text("StreamWatch für iOS · Version \(Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "") (\(Bundle.main.infoDictionary?["CFBundleVersion"] as? String ?? ""))")
                .font(.caption2).foregroundStyle(Theme.onSurfaceVariant)
        }
        .padding(14)
        .sheet(isPresented: $sources) { SourcesView(store: store) }
        .modifier(BackupImporter(store: store, isPresented: $importing))
    }
}
