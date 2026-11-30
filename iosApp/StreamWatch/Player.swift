import AVKit
import SwiftUI
import VLCKitSPM

/// Full-screen playback of a channel, film or episode. Apple's player is used where it can (HLS,
/// MP4: with AirPlay and picture in picture); everything else (MKV, AVI, raw TS, …) plays with VLC.
/// A portal link with "extension=ts" is tried as HLS first.
struct PlayerView: View {
    let title: String
    /// Films and episodes: where the position is saved (nil for Live-TV).
    var resumeKey: String?
    /// Start position in seconds (0 = from the beginning).
    var startAt: Double = 0
    /// Live-TV: the channel one step up (+1) or down (-1), for swiping up and down like Android.
    var zap: ((Int) -> (String, () async throws -> URL, [() async throws -> URL])?)? = nil
    /// The same stream at other portals, tried in turn when this one fails.
    var fallbacks: [() async throws -> URL] = []
    let resolve: () async throws -> URL
    @State private var remaining: [() async throws -> URL] = []
    /// All streams of the channel playing (first the chosen one), for the second round of the automatic switch.
    @State private var sources: [() async throws -> URL] = []
    @State private var round = 0
    @State private var switching = false
    @Environment(\.dismiss) private var dismiss
    @StateObject private var model = PlayerModel()
    @State private var shownTitle: String?
    @State private var showTitle = false

    var body: some View {
        ZStack {
            Color.black.ignoresSafeArea()
            if let player = model.player {
                VideoPlayerController(player: player, onSwipe: swiped).ignoresSafeArea()
            } else if let vlc = model.vlc {
                VLCPlayerScreen(player: vlc, model: model, onSwipe: swiped)
            }
            if let message = model.message, remaining.isEmpty, !switching {
                VStack(spacing: 16) {
                    Text(shownTitle ?? title).font(.headline)
                    Text(message).multilineTextAlignment(.center)
                    Button("Schließen") { dismiss() }.buttonStyle(.borderedProminent)
                }
                .foregroundStyle(.white).padding()
            } else if model.player == nil && model.vlc == nil {
                ProgressView(title).tint(.white).foregroundStyle(.white)
            }
        }
        .overlay(alignment: .topLeading) {
            Button { dismiss() } label: {
                Image(systemName: "xmark").font(.headline).padding(10).background(.ultraThinMaterial, in: Circle())
            }
            .padding()
        }
        .overlay(alignment: .bottom) {
            // The automatic switch (like the Android app): the stream hung or broke off, the next portal takes over.
            if switching {
                Label("Wechsel zum nächsten Portal …", systemImage: "arrow.triangle.2.circlepath")
                    .font(.callout).padding(.horizontal, 14).padding(.vertical, 8)
                    .background(.ultraThinMaterial, in: Capsule()).padding(.bottom, 24)
            }
        }
        .overlay(alignment: .top) {
            if showTitle {
                Text(shownTitle ?? title).font(.headline).padding(.horizontal, 14).padding(.vertical, 8)
                    .background(.ultraThinMaterial, in: Capsule()).padding(.top, 12)
                    .transition(.opacity)
            }
        }
        .statusBarHidden()
        .task {
            remaining = fallbacks
            sources = [resolve] + fallbacks
            model.watchLive = resumeKey == nil
            await model.start(resolve: resolve, resumeKey: resumeKey, startAt: startAt)
        }
        // Failed, hung or ended (Live-TV): the next portal with this stream; when all were tried, Live-TV
        // goes through them once more (like the Android app), then the message shows.
        .onChange(of: model.message) { message in
            guard message != nil else { return }
            if remaining.isEmpty, resumeKey == nil, round == 0, !sources.isEmpty {
                round = 1
                remaining = sources
            }
            guard !remaining.isEmpty else { switching = false; return }
            let next = remaining.removeFirst()
            switching = true
            model.stop()
            Task {
                await model.start(resolve: next, resumeKey: resumeKey, startAt: 0)
                try? await Task.sleep(nanoseconds: 2_500_000_000)
                if model.message == nil { switching = false }
            }
        }
        .onDisappear { model.stop() }
    }

    /// Swipe up = next channel, down = previous one (Live-TV); swipe right closes like back.
    private func swiped(_ direction: UISwipeGestureRecognizer.Direction) {
        if direction == .right { dismiss(); return }
        guard let zap, direction == .up || direction == .down, let next = zap(direction == .up ? 1 : -1) else { return }
        shownTitle = next.0
        remaining = next.2
        sources = [next.1] + next.2
        round = 0
        withAnimation { showTitle = true }
        model.stop()
        Task {
            await model.start(resolve: next.1, resumeKey: nil, startAt: 0)
            try? await Task.sleep(nanoseconds: 3_000_000_000)
            withAnimation { showTitle = false }
        }
    }
}

/// UIKit swipe recognisers for a player view: they do not cancel the player's own touches.
final class SwipeCoordinator: NSObject, UIGestureRecognizerDelegate {
    var onSwipe: ((UISwipeGestureRecognizer.Direction) -> Void)?

    func attach(to view: UIView) {
        for direction in [UISwipeGestureRecognizer.Direction.up, .down, .left, .right] {
            let recognizer = UISwipeGestureRecognizer(target: self, action: #selector(swiped(_:)))
            recognizer.direction = direction
            recognizer.cancelsTouchesInView = false
            recognizer.delegate = self
            view.addGestureRecognizer(recognizer)
        }
    }

    @objc private func swiped(_ recognizer: UISwipeGestureRecognizer) { onSwipe?(recognizer.direction) }

    func gestureRecognizer(_ gestureRecognizer: UIGestureRecognizer,
                           shouldRecognizeSimultaneouslyWith other: UIGestureRecognizer) -> Bool { true }
}

@MainActor
final class PlayerModel: ObservableObject {
    @Published var player: AVPlayer?
    @Published var vlc: VLCMediaPlayer?
    @Published var message: String?
    /// VLC: current time and length in seconds, playing or paused (for the own controls).
    @Published var time: Double = 0
    @Published var length: Double = 0
    @Published var playing = false
    /// Live-TV: a stream that stands still for 10 s, breaks off or ends counts as failed (automatic switch).
    var watchLive = false
    private var watchdog: Timer?
    private var lastPosition: Double = -1
    private var lastAdvance = Date()
    private var everPlayed = false
    private var endObservers: [NSObjectProtocol] = []

    private var observation: NSKeyValueObservation?
    private var candidates: [URL] = []
    private var original: URL?
    private var resumeKey: String?
    private var startAt: Double = 0
    private var timeObserver: Any?
    private var readyTimeout: Task<Void, Never>?
    private var ticker: Timer?
    private var lastSave = Date.distantPast

    func start(resolve: () async throws -> URL, resumeKey: String?, startAt: Double) async {
        self.resumeKey = resumeKey
        self.startAt = startAt
        message = nil
        try? AVAudioSession.sharedInstance().setCategory(.playback, mode: .moviePlayback)
        try? AVAudioSession.sharedInstance().setActive(true)
        do {
            let url = try await resolve()
            original = url
            candidates = Self.appleCandidates(for: url)
            playNext()
            startWatchdog()
        } catch {
            message = error.localizedDescription
        }
    }

    /// The links Apple's player gets to try; containers it cannot read go straight to VLC.
    static func appleCandidates(for url: URL) -> [URL] {
        let text = url.absoluteString
        var list: [URL] = []
        if text.contains("extension=ts"), let hls = URL(string: text.replacingOccurrences(of: "extension=ts", with: "extension=m3u8")) {
            list.append(hls)
        }
        let ext = url.pathExtension.lowercased()
        if !["mkv", "avi", "ts", "flv", "wmv", "webm", "mpg", "mpeg", "divx", "xvid", "3gp"].contains(ext) && !text.contains("extension=ts") {
            list.append(url)
        }
        return list
    }

    private func playNext() {
        readyTimeout?.cancel()
        guard !candidates.isEmpty else { playWithVLC(); return }
        let item = AVPlayerItem(url: candidates.removeFirst())
        observation = item.observe(\.status, options: [.new]) { [weak self] item, _ in
            Task { @MainActor in
                guard let self else { return }
                if item.status == .failed { self.playNext() }
                else if item.status == .readyToPlay {
                    self.readyTimeout?.cancel()
                    if self.startAt > 1 {
                        item.seek(to: CMTime(seconds: self.startAt, preferredTimescale: 600), completionHandler: nil)
                        self.startAt = 0
                    }
                }
            }
        }
        if let player { player.replaceCurrentItem(with: item) } else { player = AVPlayer(playerItem: item) }
        if watchLive {
            endObservers.forEach(NotificationCenter.default.removeObserver)
            endObservers = [AVPlayerItem.didPlayToEndTimeNotification, AVPlayerItem.failedToPlayToEndTimeNotification].map { name in
                NotificationCenter.default.addObserver(forName: name, object: item, queue: .main) { [weak self] _ in
                    Task { @MainActor in self?.message = "Der Stream ist abgebrochen." }
                }
            }
        }
        player?.play()
        // Apple's player sometimes never answers for formats it cannot read: give up after 12 s.
        readyTimeout = Task { [weak self] in
            try? await Task.sleep(nanoseconds: 12_000_000_000)
            guard !Task.isCancelled, let self, self.player?.currentItem?.status != .readyToPlay else { return }
            self.playNext()
        }
        if resumeKey != nil, timeObserver == nil, let player {
            timeObserver = player.addPeriodicTimeObserver(forInterval: CMTime(seconds: 10, preferredTimescale: 1), queue: .main) { [weak self] _ in
                Task { @MainActor in self?.savePosition() }
            }
        }
    }

    private func playWithVLC() {
        guard let url = original else { message = "Kein Stream-Link."; return }
        if let timeObserver { player?.removeTimeObserver(timeObserver) }
        timeObserver = nil
        observation = nil
        player?.pause()
        player = nil
        let media = VLCMedia(url: url)
        media.addOption(":network-caching=1500")
        if startAt > 1 { media.addOption(":start-time=\(Int(startAt))") }
        startAt = 0
        let vlc = VLCMediaPlayer()
        vlc.media = media
        self.vlc = vlc
        vlc.play()
        ticker = Timer.scheduledTimer(withTimeInterval: 0.5, repeats: true) { [weak self] _ in
            Task { @MainActor in self?.tick() }
        }
    }

    private func startWatchdog() {
        watchdog?.invalidate()
        lastPosition = -1
        lastAdvance = Date()
        everPlayed = false
        guard watchLive else { return }
        watchdog = Timer.scheduledTimer(withTimeInterval: 1, repeats: true) { [weak self] _ in
            Task { @MainActor in self?.checkProgress() }
        }
    }

    private func checkProgress() {
        guard watchLive, message == nil else { return }
        let position: Double
        if let item = player?.currentItem { position = item.currentTime().seconds }
        else if let vlc { position = Double(vlc.time.intValue) / 1000 }
        else { return }
        if position.isFinite, position > lastPosition + 0.2 {
            if lastPosition >= 0 { everPlayed = true }
            lastPosition = position
            lastAdvance = Date()
            return
        }
        // Standing still: 10 s while it already played, 20 s from the start (slow portals).
        let limit: TimeInterval = everPlayed ? 10 : 20
        if Date().timeIntervalSince(lastAdvance) > limit { message = "Der Stream hängt." }
    }

    private func tick() {
        guard let vlc else { return }
        time = Double(vlc.time.intValue) / 1000
        length = Double(vlc.media?.length.intValue ?? 0) / 1000
        playing = vlc.isPlaying
        if vlc.state == .error { message = "Dieser Stream lässt sich nicht abspielen." }
        if watchLive, vlc.state == .ended || vlc.state == .stopped, everPlayed, message == nil { message = "Der Stream ist abgebrochen." }
        if Date().timeIntervalSince(lastSave) > 10 { savePosition(); lastSave = Date() }
    }

    func togglePause() {
        guard let vlc else { return }
        if vlc.isPlaying { vlc.pause() } else { vlc.play() }
    }

    func skip(_ seconds: Int32) {
        guard let vlc else { return }
        if seconds > 0 { vlc.jumpForward(seconds) } else { vlc.jumpBackward(-seconds) }
    }

    func seek(to fraction: Double) {
        vlc?.position = Float(max(0, min(1, fraction)))
    }

    private func savePosition() {
        guard let key = resumeKey else { return }
        if let item = player?.currentItem {
            let duration = item.duration.seconds
            if duration.isFinite, duration > 0 { WatchProgress.save(key, position: item.currentTime().seconds, duration: duration) }
        } else if vlc != nil, length > 0 {
            WatchProgress.save(key, position: time, duration: length)
        }
    }

    func stop() {
        savePosition()
        watchdog?.invalidate()
        watchdog = nil
        endObservers.forEach(NotificationCenter.default.removeObserver)
        endObservers = []
        readyTimeout?.cancel()
        ticker?.invalidate()
        ticker = nil
        if let timeObserver { player?.removeTimeObserver(timeObserver) }
        timeObserver = nil
        observation = nil
        player?.pause()
        player = nil
        vlc?.stop()
        vlc = nil
    }
}

/// AVPlayerViewController: native controls, AirPlay, picture in picture.
struct VideoPlayerController: UIViewControllerRepresentable {
    let player: AVPlayer
    var onSwipe: ((UISwipeGestureRecognizer.Direction) -> Void)?

    func makeCoordinator() -> SwipeCoordinator { SwipeCoordinator() }

    func makeUIViewController(context: Context) -> AVPlayerViewController {
        let controller = AVPlayerViewController()
        controller.player = player
        controller.allowsPictureInPicturePlayback = true
        controller.canStartPictureInPictureAutomaticallyFromInline = true
        context.coordinator.onSwipe = onSwipe
        context.coordinator.attach(to: controller.view)
        return controller
    }

    func updateUIViewController(_ controller: AVPlayerViewController, context: Context) {
        if controller.player !== player { controller.player = player }
        context.coordinator.onSwipe = onSwipe
    }
}

/// VLC playback with own controls (tap shows or hides them).
struct VLCPlayerScreen: View {
    let player: VLCMediaPlayer
    @ObservedObject var model: PlayerModel
    var onSwipe: ((UISwipeGestureRecognizer.Direction) -> Void)?
    @State private var controls = true
    @State private var scrubbing: Double?

    var body: some View {
        ZStack {
            VLCVideoView(player: player, onSwipe: onSwipe).ignoresSafeArea()
                .contentShape(Rectangle())
                .onTapGesture { withAnimation { controls.toggle() } }
            if controls {
                VStack {
                    Spacer()
                    HStack(spacing: 36) {
                        Button { model.skip(-10) } label: { Image(systemName: "gobackward.10") }
                        Button { model.togglePause() } label: { Image(systemName: model.playing ? "pause.fill" : "play.fill").font(.largeTitle) }
                        Button { model.skip(10) } label: { Image(systemName: "goforward.10") }
                    }
                    .font(.title)
                    .foregroundStyle(.white)
                    if model.length > 0 {
                        HStack {
                            Text(clock(scrubbing.map { $0 * model.length } ?? model.time)).monospacedDigit()
                            Slider(value: Binding(get: { scrubbing ?? (model.time / model.length) }, set: { scrubbing = $0 }),
                                   in: 0...1) { editing in
                                if !editing, let value = scrubbing { model.seek(to: value); scrubbing = nil }
                            }
                            Text(clock(model.length)).monospacedDigit()
                        }
                        .font(.caption).foregroundStyle(.white)
                        .padding(.horizontal, 24)
                    }
                }
                .padding(.bottom, 24)
                .background(LinearGradient(colors: [.clear, .black.opacity(0.7)], startPoint: .center, endPoint: .bottom).ignoresSafeArea())
            }
        }
    }

    private func clock(_ seconds: Double) -> String {
        let total = Int(max(0, seconds))
        let h = total / 3600, m = total / 60 % 60, s = total % 60
        return h > 0 ? String(format: "%d:%02d:%02d", h, m, s) : String(format: "%d:%02d", m, s)
    }
}

/// The view VLC draws into.
struct VLCVideoView: UIViewRepresentable {
    let player: VLCMediaPlayer
    var onSwipe: ((UISwipeGestureRecognizer.Direction) -> Void)?

    func makeCoordinator() -> SwipeCoordinator { SwipeCoordinator() }

    func makeUIView(context: Context) -> UIView {
        let view = UIView()
        view.backgroundColor = .black
        player.drawable = view
        context.coordinator.onSwipe = onSwipe
        context.coordinator.attach(to: view)
        return view
    }

    func updateUIView(_ view: UIView, context: Context) { context.coordinator.onSwipe = onSwipe }
}
