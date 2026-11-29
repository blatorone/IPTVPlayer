import SwiftUI

/// Films or series of the chosen portal: categories on the left, posters on the right (loads more
/// while scrolling), details with "Fortsetzen" and for series seasons and episodes.
struct VodView: View {
    @Environment(\.metrics) private var metrics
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
    /// "Mein Bereich" like Android: continue watching and the watchlist.
    @State private var myArea = false

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            // Categories in one row under the top bar, like Android.
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    Button { detail = nil; myArea = true } label: {
                        Label("Mein Bereich", systemImage: "person.crop.circle").font(.callout.weight(.medium))
                    }
                    .buttonStyle(MenuButtonStyle(selected: myArea))
                    ForEach(categories) { entry in
                        Button { detail = nil; myArea = false; open(entry) } label: { Text(entry.name).font(.callout.weight(.medium)).lineLimit(1) }
                            .buttonStyle(MenuButtonStyle(selected: !myArea && entry.id == category?.id))
                    }
                }
            }
            if let detail {
                TitleDetailView(store: store, section: section, title: detail) { self.detail = nil }
            } else if myArea {
                MyAreaView(store: store, section: section) { detail = $0 }
            } else {
            ScrollView {
                if let error { Text(error).foregroundStyle(.orange).padding() }
                LazyVGrid(columns: [GridItem(.adaptive(minimum: metrics.posterWidth), spacing: metrics.s(12))], spacing: metrics.s(12)) {
                    ForEach(titles) { title in
                        Button { detail = title } label: { PosterCard(title: title, progress: percent(title)) }
                            .buttonStyle(.plain)
                            .onAppear { if title.id == titles.last?.id { Task { await loadMore() } } }
                    }
                }
                if loading { ProgressView().padding() }
            }
            }
        }
        .task(id: store.selectedPortalId) { await loadCategories() }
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
    @Environment(\.metrics) private var metrics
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
            .frame(height: metrics.posterHeight)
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
    @Environment(\.metrics) private var metrics
    @ObservedObject var store: Store
    let section: VodSection
    let title: Title
    let onBack: () -> Void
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
                    .frame(width: metrics.detailPoster.width, height: metrics.detailPoster.height).clipShape(RoundedRectangle(cornerRadius: 12))
                VStack(alignment: .leading, spacing: 10) {
                    Text(title.name).font(.title2.bold())
                    if let year = title.year { Text(String(year)).foregroundStyle(Theme.onSurfaceVariant) }
                    if section == .movies { playButtons(for: title) }
                    if let portal = store.selectedPortal {
                        let saved = Watchlist.contains(title, section, portalId: portal.id)
                        MenuRow(selected: saved, tint: true, action: { Watchlist.toggle(title, section, portalId: portal.id); refresh += 1 }) {
                            Label("Merkliste", systemImage: saved ? "bookmark.fill" : "bookmark")
                        }.fixedSize()
                    }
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
            Button(action: onBack) { Label("Zurück", systemImage: "chevron.left") }.buttonStyle(MenuButtonStyle()).padding(8)
        }
        .simultaneousGesture(DragGesture(minimumDistance: 40).onEnded { value in
            // Two fingers are taken by scrolling; a swipe right goes back like the remote's left.
            if value.translation.width > 120 && abs(value.translation.height) < 60 { onBack() }
        })
        .id(refresh)
        .task { if section == .series { await loadSeasons() } }
        .onChange(of: playing?.id) { _ in
            // Remembered for "Weiter schauen" (the series is shown there, not the episode).
            guard let request = playing, let portal = store.selectedPortal else { return }
            WatchProgress.remember(WatchProgress.key(portal: portal, title: request.title), entry: ResumeEntry(
                section: section.rawValue, portalId: portal.id, title: request.title,
                series: section == .series ? title : nil, updatedAt: Date()))
        }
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

    /// An episode like Android: 16:9 picture with the number, the title as button, the description,
    /// and the state ("Angefangen · 42 %" / "Gesehen") with a progress bar.
    private func episodeRow(_ episode: Title) -> some View {
        let key = key(episode)
        let percent = key.flatMap(WatchProgress.percent)
        let watched = key.map(WatchProgress.completed) ?? false
        let label = episode.episode.map { number in
            episode.name == title.name || episode.name == season?.name ? "Folge \(number)" : "\(episode.name) (Folge \(number))"
        } ?? episode.name
        let play = { playing = PlayRequest(title: episode, startAt: percent != nil ? (key.map(WatchProgress.position) ?? 0) : 0) }
        return HStack(alignment: .top, spacing: 12) {
            ZStack {
                Theme.containerHighest
                Text(label).font(.caption2).padding(4).foregroundStyle(Theme.onSurfaceVariant)
                AsyncImage(url: (episode.poster ?? title.poster).flatMap(URL.init(string:))) { image in image.resizable().scaledToFill() } placeholder: { Color.clear }
            }
            .frame(width: metrics.episodeThumb.width, height: metrics.episodeThumb.height)
            .clipShape(RoundedRectangle(cornerRadius: 10))
            .onTapGesture(perform: play)
            VStack(alignment: .leading, spacing: 4) {
                Button(action: play) { Text(label).font(.callout.weight(.medium)).lineLimit(1) }
                    .buttonStyle(MenuButtonStyle())
                Text(episode.description ?? "Keine deutsche Beschreibung vorhanden.")
                    .font(.caption).foregroundStyle(Theme.onSurfaceVariant).lineLimit(3)
                Text(watched ? "Gesehen" : percent.map { "Angefangen · \($0) %" } ?? "Nicht gesehen").font(.caption2)
                if watched || percent != nil {
                    GeometryReader { geo in
                        ZStack(alignment: .leading) {
                            Capsule().fill(Theme.containerHighest)
                            Capsule().fill(Theme.gradient).frame(width: geo.size.width * CGFloat(watched ? 100 : percent ?? 0) / 100)
                        }
                    }
                    .frame(height: 4)
                }
            }
        }
        .padding(.vertical, 4)
    }

    private func loadSeasons() async {
        guard let portal = store.selectedPortal, let client = try? store.client(for: portal) else { return }
        loadingSeasons = true
        defer { loadingSeasons = false }
        seasons = (try? await client.seasons(of: title)) ?? []
        season = seasons.first
    }
}

/// "Mein Bereich": "Weiter schauen" (started, not finished) and the "Merkliste".
struct MyAreaView: View {
    @Environment(\.metrics) private var metrics
    @ObservedObject var store: Store
    let section: VodSection
    let onOpen: (Title) -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                if let portal = store.selectedPortal {
                    let continuing = WatchProgress.continuing(section: section, portalId: portal.id)
                    SectionHeader(title: "Weiter schauen")
                    if continuing.isEmpty { Text("Noch nichts angefangen.").font(.caption).foregroundStyle(Theme.onSurfaceVariant) }
                    shelf(continuing.map { entry in
                        (entry.series ?? entry.title, WatchProgress.percent(WatchProgress.key(portal: portal, title: entry.title)))
                    })
                    let saved = Watchlist.titles(section, portalId: portal.id)
                    SectionHeader(title: "Merkliste")
                    if saved.isEmpty { Text("Noch nichts gemerkt – in den Details auf „Merkliste“ tippen.").font(.caption).foregroundStyle(Theme.onSurfaceVariant) }
                    shelf(saved.map { ($0, nil) })
                }
            }
        }
    }

    private func shelf(_ items: [(Title, Int?)]) -> some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 12) {
                ForEach(items, id: \.0.id) { item in
                    Button { onOpen(item.0) } label: { PosterCard(title: item.0, progress: item.1).frame(width: metrics.s(130)) }.buttonStyle(.plain)
                }
            }
        }
    }
}
