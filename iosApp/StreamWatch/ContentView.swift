import SwiftUI
import Shared

/// First screen of the iOS app: shows that the shared Kotlin logic works on iOS.
/// The real app (portals, channels, guide, player) follows step by step.
struct ContentView: View {
    @State private var query = "spider-man"
    private let sample = "Spider-Man: Brand New Day"

    var body: some View {
        NavigationStack {
            Form {
                Section("StreamWatch für iOS") {
                    Text("Erste Version – Gerüst. Die gemeinsame Logik kommt aus Kotlin.")
                        .font(.footnote)
                }
                Section("Test der gemeinsamen Suche") {
                    TextField("Suche", text: $query)
                    LabeledContent(sample, value: SearchKt.matchesSearch(name: sample, term: query) ? "passt" : "passt nicht")
                    LabeledContent("Normalisiert", value: TextNormalizationKt.normalizedLabel(value: "  Das   Erste ＨＤ "))
                }
            }
            .navigationTitle("StreamWatch")
        }
    }
}
