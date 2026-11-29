import SwiftUI

/// Updates of StreamWatch from AppHub: the newest build is checked whenever the app comes to the
/// front; "Installieren" opens AppHub in Safari, which knows this device (cookie from its
/// registration) and starts the installation at once. StreamWatch is then in the background, so
/// iOS can replace it right away.
@MainActor
final class AppUpdates: ObservableObject {
    static let origin = URL(string: "https://apphub.streamwatchiptv.workers.dev")!
    struct Latest: Decodable, Equatable { let version: String; let build: Int }

    @Published var available: Latest?
    @Published var checking = false
    @Published var lastCheck: Date?
    /// "Später" hides the hint until the next start.
    @Published var hidden = false

    let installedVersion = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "?"
    let installedBuild = Int(Bundle.main.infoDictionary?["CFBundleVersion"] as? String ?? "") ?? 0

    func check() async {
        checking = true
        defer { checking = false; lastCheck = Date() }
        guard let (data, response) = try? await URLSession.shared.data(from: Self.origin.appendingPathComponent("api/latest/streamwatch")),
              (response as? HTTPURLResponse)?.statusCode == 200,
              let latest = try? JSONDecoder().decode(Latest.self, from: data) else { return }
        available = latest.build > installedBuild ? latest : nil
    }

    func install() {
        UIApplication.shared.open(Self.origin.appendingPathComponent("u/streamwatch"))
    }
}

/// The hint at the bottom when a newer StreamWatch is available.
struct UpdateHint: View {
    @ObservedObject var updates: AppUpdates

    var body: some View {
        if let update = updates.available, !updates.hidden {
            HStack(spacing: 12) {
                Image(systemName: "arrow.down.circle.fill").font(.title2)
                VStack(alignment: .leading, spacing: 2) {
                    Text("Update verfügbar").font(.subheadline.weight(.semibold))
                    Text("StreamWatch \(update.version) (\(update.build))").font(.caption).opacity(0.85)
                }
                Spacer()
                Button("Später") { updates.hidden = true }
                    .font(.subheadline).opacity(0.85)
                Button("Installieren") { updates.install() }
                    .font(.subheadline.weight(.semibold))
                    .padding(.horizontal, 14).padding(.vertical, 8)
                    .background(Capsule().fill(.white.opacity(0.22)))
            }
            .foregroundStyle(.white)
            .padding(14)
            .background(
                RoundedRectangle(cornerRadius: 18, style: .continuous)
                    .fill(LinearGradient(colors: [Color(red: 0.23, green: 0.51, blue: 0.96), Color(red: 0.55, green: 0.36, blue: 0.96),
                                                  Color(red: 0.93, green: 0.28, blue: 0.60)],
                                         startPoint: .leading, endPoint: .trailing))
                    .shadow(color: .black.opacity(0.35), radius: 14, y: 6)
            )
            .padding(.horizontal, 16)
            .padding(.bottom, 20)
            .frame(maxWidth: 640)
            .transition(.move(edge: .bottom).combined(with: .opacity))
        }
    }
}
