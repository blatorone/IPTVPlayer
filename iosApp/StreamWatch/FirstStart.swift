import SwiftUI
import UIKit
import Shared

/// The first start as in the Android app: the language question, then the terms. On iOS everybody
/// accepts them once (also existing installs, with the update that brought them); afterwards only
/// a new install asks again. The acceptance is reported to AppHub, where the admin sees who agreed.
@MainActor
final class FirstStart: ObservableObject {
    /// Raised only when a changed text has to be accepted again.
    static let termsVersion = 1

    enum Stage { case language, terms, done }
    @Published private(set) var stage: Stage

    private let defaults = UserDefaults.standard

    init() {
        if defaults.integer(forKey: "disclaimer_accepted_version") >= Self.termsVersion {
            stage = .done
        } else if defaults.bool(forKey: "first_language_chosen") {
            stage = .terms
        } else {
            stage = .language
        }
        // An acceptance that could not be sent (no connection) is sent with the next start.
        if stage == .done && !defaults.bool(forKey: "disclaimer_reported") { Task { await report() } }
    }

    /// The chosen language ("" = the device language); the terms then appear in it.
    func chose(tag: String, mirror: Bool) {
        if tag.isEmpty {
            defaults.removeObject(forKey: "app_language")
            defaults.removeObject(forKey: "AppleLanguages")
        } else {
            defaults.set(tag, forKey: "app_language")
            defaults.set([tag], forKey: "AppleLanguages")
        }
        defaults.set(mirror, forKey: "mirror_rtl")
        defaults.set(true, forKey: "first_language_chosen")
        stage = .terms
    }

    func accept() {
        defaults.set(Self.termsVersion, forKey: "disclaimer_accepted_version")
        defaults.set(Date().timeIntervalSince1970, forKey: "disclaimer_accepted_at")
        defaults.set(false, forKey: "disclaimer_reported")
        stage = .done
        Task { await report() }
    }

    /// "App beenden": back to the home screen (the terms come again with the next start).
    func leave() {
        UIApplication.shared.perform(#selector(NSXPCConnection.suspend))
    }

    /// Tells AppHub that this device accepted the terms (model, versions, language; no portal data).
    private func report() async {
        var request = URLRequest(url: AppUpdates.origin.appendingPathComponent("api/consent"))
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        let info = Bundle.main.infoDictionary ?? [:]
        let body: [String: Any] = [
            "app": "streamwatch",
            "terms": defaults.integer(forKey: "disclaimer_accepted_version"),
            "accepted_at": Int(defaults.double(forKey: "disclaimer_accepted_at")),
            "version": info["CFBundleShortVersionString"] as? String ?? "",
            "build": info["CFBundleVersion"] as? String ?? "",
            "model": Self.model(),
            "system": UIDevice.current.systemVersion,
            "vendor": UIDevice.current.identifierForVendor?.uuidString ?? "",
            "language": defaults.string(forKey: "app_language") ?? IosFirstStart.shared.deviceLanguageTag()
        ]
        request.httpBody = try? JSONSerialization.data(withJSONObject: body)
        if let (_, response) = try? await URLSession.shared.data(for: request),
           (response as? HTTPURLResponse)?.statusCode == 200 {
            defaults.set(true, forKey: "disclaimer_reported")
        }
    }

    /// The model identifier ("iPhone15,2"), the same AppHub knows from the device registration.
    private static func model() -> String {
        var info = utsname()
        uname(&info)
        return withUnsafeBytes(of: &info.machine) { raw in
            String(decoding: raw.prefix { $0 != 0 }, as: UTF8.self)
        }
    }
}

/// The two pages of the first start (shared code of the Android app).
struct FirstStartView: View {
    @ObservedObject var start: FirstStart

    var body: some View {
        switch start.stage {
        case .language:
            ComposePage {
                IosFirstStart.shared.languageController(accentKey: Theme.accentKey) { tag, mirror in
                    Task { @MainActor in start.chose(tag: tag, mirror: mirror.boolValue) }
                }
            }
            .id("language")
        case .terms:
            ComposePage {
                IosFirstStart.shared.termsController(accentKey: Theme.accentKey,
                                                     onAccept: { Task { @MainActor in start.accept() } },
                                                     onExit: { Task { @MainActor in start.leave() } })
            }
            .id("terms")
        case .done:
            EmptyView()
        }
    }
}

/// A page of the shared Compose code, full screen.
struct ComposePage: UIViewControllerRepresentable {
    let make: () -> UIViewController
    func makeUIViewController(context: Context) -> UIViewController { make() }
    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
