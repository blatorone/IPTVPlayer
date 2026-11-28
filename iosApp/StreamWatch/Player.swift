import AVKit
import SwiftUI

/// Full-screen playback of a channel: asks the portal for the link, then plays it with AVPlayer
/// (AirPlay and picture in picture included). AVPlayer cannot play raw MPEG-TS over HTTP, so a
/// portal link with "extension=ts" is tried as HLS ("extension=m3u8") first, then as it is.
struct PlayerView: View {
    let channel: Channel
    let client: StalkerClient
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
                    Text(channel.name).font(.headline)
                    Text(message).multilineTextAlignment(.center)
                    Button("Schließen") { dismiss() }.buttonStyle(.borderedProminent)
                }
                .foregroundStyle(.white).padding()
            } else if model.player == nil {
                ProgressView(channel.name).tint(.white).foregroundStyle(.white)
            }
        }
        .overlay(alignment: .topLeading) {
            Button { dismiss() } label: {
                Image(systemName: "xmark").font(.headline).padding(10).background(.ultraThinMaterial, in: Circle())
            }
            .padding()
        }
        .task { await model.start(channel: channel, client: client) }
        .onDisappear { model.stop() }
    }
}

@MainActor
final class PlayerModel: ObservableObject {
    @Published var player: AVPlayer?
    @Published var message: String?
    private var observation: NSKeyValueObservation?
    private var candidates: [URL] = []

    func start(channel: Channel, client: StalkerClient) async {
        try? AVAudioSession.sharedInstance().setCategory(.playback, mode: .moviePlayback)
        try? AVAudioSession.sharedInstance().setActive(true)
        do {
            let url = try await client.streamURL(for: channel)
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
            message = "Dieser Sender lässt sich auf dem iPhone nicht abspielen (Stream-Format)."
            player = nil
            return
        }
        let item = AVPlayerItem(url: candidates.removeFirst())
        observation = item.observe(\.status, options: [.new]) { [weak self] item, _ in
            Task { @MainActor in
                if item.status == .failed { self?.playNext() }
            }
        }
        if let player { player.replaceCurrentItem(with: item) } else { player = AVPlayer(playerItem: item) }
        player?.play()
    }

    func stop() {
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
