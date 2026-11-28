import SwiftUI

/// Films or series of the chosen portal: categories on the left, posters on the right (loads more
/// while scrolling), details with "Fortsetzen" and for series seasons and episodes.
struct VodView: View {
    @ObservedObject var store: Store
    let section: VodSection
    @State private var categories: [Genre] = []
    @State private var category: Genre?
    @State private var titles: [Title] = []
    @State private var page = 1
    @State private var hasMore = true
    @State private var loading = false
    @State private var error: String?
    @State private var detail: Title?

    var body: some View {
        HStack(alignment: .top, spacing: 14) {
            Panel {
                SectionHeader(title: section.title, subtitle: "Kategorien")
                ScrollView {
                    LazyVStack(spacing: 6) {
                        ForEach(categories) { entry in
                            MenuRow(selected: entry.id == category?.id, action: { open(entry) }) {
                                Text(entry.name).lineLimit(1)
                            }
                        }
                    }
                }
            }
            .frame(width: 250)

            ScrollView {
                if let error { Text(error).foregroundStyle(.orange).padding() }
                LazyVGrid(columns: [GridItem(.adaptive(minimum: 120), spacing: 12)], spacing: 12) {
                    ForEach(titles) { title in
                        Button { detail = title } label: { PosterCard(title: title, progress: percent(title)) }
                            .buttonStyle(.plain)
                            .onAppear { if title.id == titles.last?.id { Task { await loadMore() } } }
                    }
                }
                if loading { ProgressView().padding() }
            }
        }
        .padding(14)
        .task(id: store.selectedPortalId) { await loadCategories() }
        .sheet(item: $detail) { title in
            TitleDetailView(store: store, section: section, title: title)
        }
    }

    private func percent(_ title: Title) -> Int? {
        guard section == .movies, let portal = store.selectedPortal else { return nil }
        return WatchProgress.percent(WatchProgress.key(portal: portal, title: title))
    }

    private func loadCategories() async {
        guard let portal = store.selectedPortal, let client = try? store.client(for: portal) else { return }
        do {
            categories = try await client.categories(section)
            error = nil
            if let first = categories.first, category == nil || !categories.contains(where: { $0.id == category?.id }) { open(first) }
        } catch {
            self.error = error.localizedDescription
        }
    }

    private func open(_ entry: Genre) {
        category = entry
        titles = []
        page = 1
        hasMore = true
        Task { await loadMore() }
    }

    private func loadMore() async {
        guard !loading, hasMore, let category, let portal = store.selectedPortal, let client = try? store.client(for: portal) else { return }
        loading = true
        defer { loading = false }
        do {
            let result = try await client.titles(section, category: category.id, page: page, loaded: titles.count)
            guard category.id == self.category?.id else { return }
            let known = Set(titles.map(\.id))
            titles += result.titles.filter { !known.contains($0.id) }
            hasMore = result.hasMore
            page += 1
        } catch {
            hasMore = false
            self.error = error.localizedDescription
        }
    }
}

struct PosterCard: View {
    let title: Title
    var progress: Int?

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            AsyncImage(url: title.poster.flatMap(URL.init(string:))) { image in
                image.resizable().scaledToFill()
            } placeholder: {
                ZStack {
                    Theme.containerHighest
                    Image(systemName: "film").font(.title).foregroundStyle(Theme.onSurfaceVariant)
                }
            }
            .frame(height: 170)
            .frame(maxWidth: .infinity)
            .clipped()
            .overlay(alignment: .bottom) {
                if let progress {
                    GeometryReader { geo in
                        Rectangle().fill(Theme.gradient).frame(width: geo.size.width * CGFloat(progress) / 100, height: 4)
                    }
                    .frame(height: 4)
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 10))
            Text(title.name).font(.caption.weight(.semibold)).lineLimit(2).foregroundStyle(Theme.onSurface)
            if let year = title.year { Text(String(year)).font(.caption2).foregroundStyle(Theme.onSurfaceVariant) }
        }
        .padding(8)
        .background(Theme.container, in: RoundedRectangle(cornerRadius: Theme.corner))
    }
}

/// Details of a film or series: poster, description, play/resume; series with seasons and episodes.
struct TitleDetailView: View {
    @ObservedObject var store: Store
    let section: VodSection
    let title: Title
    @Environment(\.dismiss) private var dismiss
    @State private var seasons: [Season] = []
    @State private var season: Season?
    @State private var loadingSeasons = false
    @State private var playing: PlayRequest?
    @State private var refresh = 0

    struct PlayRequest: Identifiable {
        let title: Title
        let startAt: Double
        var id: String { "\(title.id)|\(startAt)" }
    }

    var body: some View {
        ScrollView {
            HStack(alignment: .top, spacing: 18) {
                AsyncImage(url: title.poster.flatMap(URL.init(string:))) { image in image.resizable().scaledToFit() } placeholder: { Theme.containerHighest }
                    .frame(width: 150, height: 220).clipShape(RoundedRectangle(cornerRadius: 12))
                VStack(alignment: .leading, spacing: 10) {
                    Text(title.name).font(.title2.bold())
                    if let year = title.year { Text(String(year)).foregroundStyle(Theme.onSurfaceVariant) }
                    if section == .movies { playButtons(for: title) }
                    Text(title.description ?? "Keine Beschreibung vorhanden.").font(.callout).foregroundStyle(Theme.onSurfaceVariant)
                }
                Spacer(minLength: 0)
            }
            .padding(18)

            if section == .series {
                VStack(alignment: .leading, spacing: 10) {
                    SectionHeader(title: "Staffeln")
                    if loadingSeasons { ProgressView() }
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(seasons) { entry in
                                MenuRow(selected: entry.id == season?.id, action: { season = entry }) {
                                    Text(entry.number.map { "Staffel \($0)" } ?? entry.name).fixedSize()
                                }
                                .fixedSize()
                            }
                        }
                    }
                    if let season {
                        ForEach(season.episodes) { episode in episodeRow(episode) }
                    }
                }
                .padding(.horizontal, 18).padding(.bottom, 18)
            }
        }
        .background(Theme.surface)
        .overlay(alignment: .topTrailing) {
            Button { dismiss() } label: { Image(systemName: "xmark.circle.fill").font(.title2).foregroundStyle(Theme.onSurfaceVariant) }.padding()
        }
        .id(refresh)
        .task { if section == .series { await loadSeasons() } }
        .fullScreenCover(item: $playing, onDismiss: { refresh += 1 }) { request in
            if let portal = store.selectedPortal, let client = try? store.client(for: portal) {
                PlayerView(title: request.title.name, resumeKey: WatchProgress.key(portal: portal, title: request.title),
                           startAt: request.startAt) { try await client.streamURL(for: request.title) }
            }
        }
    }

    private func key(_ title: Title) -> String? { store.selectedPortal.map { WatchProgress.key(portal: $0, title: title) } }

    @ViewBuilder private func playButtons(for title: Title) -> some View {
        let key = key(title)
        let percent = key.flatMap(WatchProgress.percent)
        HStack(spacing: 10) {
            if let key, let percent {
                MenuRow(selected: true, action: { playing = PlayRequest(title: title, startAt: WatchProgress.position(key)) }) {
                    Label("Fortsetzen · \(percent) %", systemImage: "play.fill")
                }.fixedSize()
                MenuRow(action: { WatchProgress.reset(key); playing = PlayRequest(title: title, startAt: 0) }) {
                    Label("Von vorn", systemImage: "arrow.counterclockwise")
                }.fixedSize()
            } else {
                MenuRow(selected: true, action: { playing = PlayRequest(title: title, startAt: 0) }) {
                    Label("Abspielen", systemImage: "play.fill")
                }.fixedSize()
            }
        }
    }

    private func episodeRow(_ episode: Title) -> some View {
        let key = key(episode)
        let percent = key.flatMap(WatchProgress.percent)
        let watched = key.map(WatchProgress.completed) ?? false
        return MenuRow(action: {
            playing = PlayRequest(title: episode, startAt: percent != nil ? (key.map(WatchProgress.position) ?? 0) : 0)
        }) {
            HStack {
                Text(episode.episode.map { "Folge \($0)" } ?? "Folge").bold()
                if episode.name != title.name && episode.name != season?.name { Text(episode.name).lineLimit(1).foregroundStyle(Theme.onSurfaceVariant) }
                Spacer()
                if watched { Text("Gesehen").font(.caption).foregroundStyle(Theme.onSurfaceVariant) }
                else if let percent { Text("Angefangen · \(percent) %").font(.caption).foregroundStyle(Theme.accent) }
                Image(systemName: "play.fill").foregroundStyle(Theme.accent)
            }
        }
    }

    private func loadSeasons() async {
        guard let portal = store.selectedPortal, let client = try? store.client(for: portal) else { return }
        loadingSeasons = true
        defer { loadingSeasons = false }
        seasons = (try? await client.seasons(of: title)) ?? []
        season = seasons.first
    }
}
