import SwiftUI
import UniformTypeIdentifiers
import Shared

/// StreamWatch for iOS, stage 1: portals from the Android backup, Live-TV categories, channels,
/// search (shared Kotlin logic) and playback.
struct ContentView: View {
    @StateObject private var store = Store()

    var body: some View {
        Group {
            if store.portals.isEmpty {
                WelcomeView(store: store)
            } else {
                LiveView(store: store)
            }
        }
        .preferredColorScheme(.dark)
        .tint(Color(red: 0.66, green: 0.33, blue: 0.97))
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
        VStack(spacing: 20) {
            Image(systemName: "play.tv").font(.system(size: 56)).foregroundStyle(.tint)
            Text("StreamWatch").font(.largeTitle.bold())
            Text("Übernimm deine Portale aus der Sicherung der Android-App (Einstellungen → Sicherung → Sicherung erstellen). Lege die Datei z. B. in „Dateien“ oder iCloud Drive ab.")
                .multilineTextAlignment(.center).foregroundStyle(.secondary)
            Button("Sicherung importieren") { importing = true }.buttonStyle(.borderedProminent).controlSize(.large)
            Button("Portal von Hand hinzufügen") { sources = true }.controlSize(.large)
        }
        .padding(32)
        .modifier(BackupImporter(store: store, isPresented: $importing))
        .sheet(isPresented: $sources) { SourcesView(store: store) }
    }
}

// MARK: Live TV

struct LiveView: View {
    @ObservedObject var store: Store
    @State private var query = ""
    @State private var playing: Channel?
    @State private var importing = false
    @State private var sources = false

    var body: some View {
        NavigationStack {
            List {
                if let error = store.error {
                    Section { Label(error, systemImage: "exclamationmark.triangle").foregroundStyle(.orange) }
                }
                if !query.trimmingCharacters(in: .whitespaces).isEmpty {
                    let results = searchResults
                    Section(results.isEmpty ? "Keine Treffer" : "\(results.count) Treffer") {
                        ForEach(results) { channel in ChannelRow(channel: channel) { playing = channel } }
                    }
                } else if store.channels.isEmpty {
                    Section { if store.loading { ProgressView("Sender werden geladen …") } else { Text("Noch keine Sender geladen.") } }
                } else {
                    Section("Kategorien") {
                        NavigationLink { ChannelListView(title: "Alle Sender", channels: store.channels) { playing = $0 } } label: {
                            CategoryRow(name: "Alle Sender", count: store.channels.count)
                        }
                        ForEach(categories) { entry in
                            NavigationLink { ChannelListView(title: entry.genre.name, channels: entry.channels) { playing = $0 } } label: {
                                CategoryRow(name: entry.genre.name, count: entry.channels.count)
                            }
                        }
                    }
                }
            }
            .navigationTitle("Live-TV")
            .searchable(text: $query, prompt: "Sender suchen")
            .refreshable { await store.refresh() }
            .toolbar {
                ToolbarItem(placement: .navigationBarLeading) {
                    Menu {
                        Picker("Portal", selection: Binding(get: { store.selectedPortalId }, set: { id in
                            if let portal = store.portals.first(where: { $0.id == id }) { store.select(portal) }
                        })) {
                            ForEach(store.portals) { portal in Text(portal.label).tag(Optional(portal.id)) }
                        }
                        Button { sources = true } label: { Label("Quellen verwalten", systemImage: "list.bullet") }
                        Button { importing = true } label: { Label("Weitere Sicherung importieren", systemImage: "square.and.arrow.down") }
                    } label: {
                        Label(store.selectedPortal?.label ?? "Portal", systemImage: "antenna.radiowaves.left.and.right")
                    }
                }
                ToolbarItem(placement: .navigationBarTrailing) {
                    if store.loading { ProgressView() } else {
                        Button { Task { await store.refresh() } } label: { Label("Aktualisieren", systemImage: "arrow.clockwise") }
                    }
                }
            }
            .task { if store.channels.isEmpty { await store.refresh() } }
        }
        .sheet(isPresented: $sources) { SourcesView(store: store) }
        .modifier(BackupImporter(store: store, isPresented: $importing))
        .fullScreenCover(item: $playing) { channel in
            if let portal = store.selectedPortal, let client = try? store.client(for: portal) {
                PlayerView(channel: channel, client: client)
            }
        }
    }

    /// Categories in the portal's order with their channels; channels without a known category go last.
    private var categories: [CategoryEntry] {
        let byGenre = Dictionary(grouping: store.channels) { $0.genreId ?? "" }
        var list = store.genres.compactMap { genre in byGenre[genre.id].map { CategoryEntry(genre: genre, channels: $0) } }
        let known = Set(store.genres.map(\.id))
        let rest = store.channels.filter { !known.contains($0.genreId ?? "") }
        if !rest.isEmpty { list.append(CategoryEntry(genre: Genre(id: "-", name: "Ohne Kategorie"), channels: rest)) }
        return list
    }

    /// The shared search of the Android app (Kotlin): every word must match.
    private var searchResults: [Channel] {
        let term = query.trimmingCharacters(in: .whitespaces)
        return Array(store.channels.lazy.filter { SearchKt.matchesSearch(name: $0.name, term: term) }.prefix(300))
    }
}

struct CategoryEntry: Identifiable {
    let genre: Genre
    let channels: [Channel]
    var id: String { genre.id }
}

struct CategoryRow: View {
    let name: String
    let count: Int

    var body: some View {
        HStack {
            Text(name)
            Spacer()
            Text("\(count)").foregroundStyle(.secondary).monospacedDigit()
        }
    }
}

struct ChannelListView: View {
    let title: String
    let channels: [Channel]
    let onPlay: (Channel) -> Void

    var body: some View {
        List(channels) { channel in ChannelRow(channel: channel) { onPlay(channel) } }
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
    }
}

struct ChannelRow: View {
    let channel: Channel
    let onPlay: () -> Void

    var body: some View {
        Button(action: onPlay) {
            HStack(spacing: 12) {
                AsyncImage(url: channel.logo.flatMap(URL.init(string:))) { image in
                    image.resizable().scaledToFit()
                } placeholder: {
                    Image(systemName: "tv").foregroundStyle(.secondary)
                }
                .frame(width: 44, height: 30)
                Text(channel.name).foregroundStyle(.primary).lineLimit(2)
                Spacer()
                Image(systemName: "play.fill").foregroundStyle(.tint)
            }
        }
    }
}
