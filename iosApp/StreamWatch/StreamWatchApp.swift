import SwiftUI

@main
struct StreamWatchApp: App {
    @StateObject private var updates = AppUpdates()
    @Environment(\.scenePhase) private var phase

    var body: some Scene {
        WindowGroup {
            ZStack(alignment: .bottom) {
                ContentView()
                UpdateHint(updates: updates)
            }
            .animation(.spring(response: 0.35, dampingFraction: 0.85), value: updates.available)
            .environmentObject(updates)
        }
        .onChange(of: phase) { now in
            // Every time StreamWatch comes to the front: is there a newer version in AppHub?
            if now == .active { Task { await updates.check() } }
        }
    }
}
