import AVKit
import SwiftUI

/// Full-screen playback of a channel: asks the portal for the link, then plays it with AVPlayer
/// (AirPlay and picture in picture included). AVPlayer cannot play raw MPEG-TS over HTTP, so a
/// portal link with "extension=ts" is tried as HLS ("extension=m3u8") first, then as it is.
struct PlayerView: View {
    let title: String
    /// Films and episodes: where the position is saved (nil for Live-TV).
    var resumeKey: String?
    /// Start position in seconds (0 = from the beginning).
    var startAt: Double = 0
    let resolve: () async throws -> URL
    @Environment(\.dismiss) private var dismiss
    @StateObject private var model = PlayerModel()

    var body: some View {
        ZStack {
            Color.black.ignoresSafeArea()
            if let player = model.player {
                VideoPlayerController(player: player).ignoresSafeArea()
            }
            if let message = model.message {
                VStack(spacing: 16) {
                    Text(title).font(.headline)
                    Text(message).multilineTextAlignment(.center)
                    Button("Schließen") { dismiss() }.buttonStyle(.borderedProminent)
                }
                .foregroundStyle(.white).padding()
            } else if model.player == nil {
                ProgressView(title).tint(.white).foregroundStyle(.white)
            }
        }
        .overlay(alignment: .topLeading) {
            Button { dismiss() } label: {
                Image(systemName: "xmark").font(.headline).padding(10).background(.ultraThinMaterial, in: Circle())
            }
            .padding()
        }
        .task { await model.start(resolve: resolve, resumeKey: resumeKey, startAt: startAt) }
        .onDisappear { model.stop() }
    }
}

@MainActor
final class PlayerModel: ObservableObject {
    @Published var player: AVPlayer?
    @Published var message: String?
    private var observation: NSKeyValueObservation?
    private var candidates: [URL] = []
    private var resumeKey: String?
    private var startAt: Double = 0
    private var timeObserver: Any?

    func start(resolve: () async throws -> URL, resumeKey: String?, startAt: Double) async {
        self.resumeKey = resumeKey
        self.startAt = startAt
        try? AVAudioSession.sharedInstance().setCategory(.playback, mode: .moviePlayback)
        try? AVAudioSession.sharedInstance().setActive(true)
        do {
            let url = try await resolve()
            candidates = Self.variants(of: url)
            playNext()
        } catch {
            message = error.localizedDescription
        }
    }

    static func variants(of url: URL) -> [URL] {
        let text = url.absoluteString
        var list: [URL] = []
        if text.contains("extension=ts"), let hls = URL(string: text.replacingOccurrences(of: "extension=ts", with: "extension=m3u8")) {
            list.append(hls)
        }
        list.append(url)
        return list
    }

    private func playNext() {
        guard !candidates.isEmpty else {
            message = "Dieser Stream lässt sich auf dem iPhone nicht abspielen (Stream-Format)."
            player = nil
            return
        }
        let item = AVPlayerItem(url: candidates.removeFirst())
        observation = item.observe(\.status, options: [.new]) { [weak self] item, _ in
            Task { @MainActor in
                if item.status == .failed { self?.playNext() }
                else if item.status == .readyToPlay, let self, self.startAt > 1 {
                    item.seek(to: CMTime(seconds: self.startAt, preferredTimescale: 600), completionHandler: nil)
                    self.startAt = 0
                }
            }
        }
        if let player { player.replaceCurrentItem(with: item) } else { player = AVPlayer(playerItem: item) }
        player?.play()
        // Films and episodes: save the position every 10 seconds.
        if resumeKey != nil, timeObserver == nil, let player {
            timeObserver = player.addPeriodicTimeObserver(forInterval: CMTime(seconds: 10, preferredTimescale: 1), queue: .main) { [weak self] _ in
                Task { @MainActor in self?.savePosition() }
            }
        }
    }

    private func savePosition() {
        guard let key = resumeKey, let item = player?.currentItem else { return }
        let duration = item.duration.seconds
        let position = item.currentTime().seconds
        if duration.isFinite, duration > 0 { WatchProgress.save(key, position: position, duration: duration) }
    }

    func stop() {
        savePosition()
        if let timeObserver { player?.removeTimeObserver(timeObserver) }
        timeObserver = nil
        observation = nil
        player?.pause()
        player = nil
    }
}

/// AVPlayerViewController: native controls, AirPlay, picture in picture.
struct VideoPlayerController: UIViewControllerRepresentable {
    let player: AVPlayer

    func makeUIViewController(context: Context) -> AVPlayerViewController {
        let controller = AVPlayerViewController()
        controller.player = player
        controller.allowsPictureInPicturePlayback = true
        controller.canStartPictureInPictureAutomaticallyFromInline = true
        return controller
    }

    func updateUIViewController(_ controller: AVPlayerViewController, context: Context) {
        if controller.player !== player { controller.player = player }
    }
}
