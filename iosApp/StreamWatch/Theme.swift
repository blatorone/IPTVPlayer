import SwiftUI

/// The look of the current Android app (MainActivity.kt / BrandLogo.kt): near-black surfaces,
/// buttons without background that light up with the gradient border, the selected entry in the
/// accent colour, the StreamWatch logo in the top bar.
enum Theme {
    static let surface = Color(hex: 0x080808)
    static let containerLow = Color(hex: 0x0D0D0D)
    static let container = Color(hex: 0x141414)
    static let containerHigh = Color(hex: 0x1E1E1E)
    static let containerHighest = Color(hex: 0x292929)
    static let onSurface = Color(hex: 0xF5F5F5)
    static let onSurfaceVariant = Color(hex: 0xB3B3B3)
    static let outline = Color(hex: 0x383838)
    /// The chosen accent gradient (Einstellungen → Darstellung; default: the one of the app icon).
    static var current: AccentGradient {
        let id = UserDefaults.standard.string(forKey: "accent") ?? "BETA_IOS"
        return AccentGradient.all.first { $0.id == id } ?? AccentGradient.all.first { $0.id == "BETA_IOS" }!
    }
    /// Text and thin lines: the middle colour of the gradient (like Android).
    static var accent: Color { current.middle }
    static var gradientColors: [Color] { current.colors.map { Color(hex: $0) } }
    static var gradient: LinearGradient { LinearGradient(colors: gradientColors, startPoint: .topLeading, endPoint: .bottomTrailing) }
    static let logoGradient = LinearGradient(colors: [Color(hex: 0xA855F7), Color(hex: 0xFF4D8D)], startPoint: .leading, endPoint: .trailing)
    static let corner: CGFloat = 12
}

extension Color {
    init(hex: UInt32) {
        self.init(red: Double((hex >> 16) & 0xFF) / 255, green: Double((hex >> 8) & 0xFF) / 255, blue: Double(hex & 0xFF) / 255)
    }
}

/// Android's MenuButton: no background; pressed (on TV: focused) brighter with the gradient border;
/// selected with a light accent tint, or ([tint]) with the symbol and text in the accent colour.
struct MenuButtonStyle: ButtonStyle {
    var selected = false
    var tint = false

    func makeBody(configuration: Configuration) -> some View {
        MenuButtonBody(configuration: configuration, selected: selected, tint: tint)
    }
}

/// The last touched button keeps its frame until another one is touched, like the focus on the TV.
@MainActor
final class TouchFocus: ObservableObject {
    static let shared = TouchFocus()
    @Published var last: UUID?
}

private struct MenuButtonBody: View {
    let configuration: ButtonStyleConfiguration
    let selected: Bool
    let tint: Bool
    @State private var id = UUID()
    @ObservedObject private var focus = TouchFocus.shared
    @Environment(\.verticalSizeClass) private var heightClass

    var body: some View {
        let framed = configuration.isPressed || focus.last == id
        configuration.label
            .foregroundStyle(selected && tint ? Theme.accent : Theme.onSurface)
            .padding(.horizontal, heightClass == .compact ? 10 : 12).padding(.vertical, heightClass == .compact ? 3 : 6)
            .frame(minHeight: heightClass == .compact ? 34 : 44)
            .background(
                RoundedRectangle(cornerRadius: Theme.corner).fill(
                    configuration.isPressed ? Theme.containerHighest : (selected && !tint ? Theme.accent.opacity(0.18) : .clear))
            )
            .overlay {
                if framed { RoundedRectangle(cornerRadius: Theme.corner).strokeBorder(Theme.gradient, lineWidth: 2) }
            }
            .contentShape(RoundedRectangle(cornerRadius: Theme.corner))
            .onChange(of: configuration.isPressed) { pressed in if pressed { focus.last = id } }
    }
}

/// A full-width row of a list (categories, channels, settings) in the MenuButton look.
struct MenuRow<Label: View>: View {
    var selected = false
    var tint = false
    let action: () -> Void
    @ViewBuilder let label: () -> Label

    var body: some View {
        Button(action: action) { label().frame(maxWidth: .infinity, alignment: .leading) }
            .buttonStyle(MenuButtonStyle(selected: selected, tint: tint))
    }
}

/// Android's SettingRow: always a card (surfaceContainerHigh), 52 high, with value or "›".
struct SettingRow: View {
    let title: String
    var value: String?
    var on: Bool?
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 12) {
                Text(title).frame(maxWidth: .infinity, alignment: .leading).lineLimit(2)
                if let on {
                    Capsule().fill(on ? Theme.accent : Theme.containerHighest).frame(width: 44, height: 26)
                        .overlay(alignment: on ? .trailing : .leading) { Circle().fill(.white).padding(3) }
                } else if let value {
                    Text(value).font(.callout.weight(.medium)).foregroundStyle(Theme.accent).lineLimit(1)
                } else {
                    Text("›").font(.title2).foregroundStyle(Theme.onSurfaceVariant)
                }
            }
            .padding(.horizontal, 16).padding(.vertical, 8)
            .frame(minHeight: 52)
            .background(Theme.containerHigh, in: RoundedRectangle(cornerRadius: Theme.corner))
        }
        .buttonStyle(.plain)
        .foregroundStyle(Theme.onSurface)
    }
}

/// The play mark of the logo: rounded triangle with two cut-out stripes, in the gradient.
struct StreamWatchMark: View {
    var body: some View {
        Canvas { context, size in
            // Source geometry (BrandLogo.kt): triangle (196,146) (196,366) (376,256), stroke 44,
            // stripes y 226–242 and 272–288 from x 150 to 410, visible area 160..424 × 124..388.
            let scale = min(size.width, size.height) / 264
            func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: (x - 160) * scale, y: (y - 124) * scale) }
            var triangle = Path()
            triangle.move(to: p(196, 146)); triangle.addLine(to: p(196, 366)); triangle.addLine(to: p(376, 256)); triangle.closeSubpath()
            // The logo keeps its own colours whatever the accent is (like Android).
            let shading = GraphicsContext.Shading.linearGradient(
                Gradient(colors: [Color(hex: 0x3B82F6), Color(hex: 0xA855F7), Color(hex: 0xFF4D8D)]), startPoint: .zero, endPoint: CGPoint(x: size.width, y: size.height))
            context.drawLayer { layer in
                layer.fill(triangle, with: shading)
                layer.stroke(triangle, with: shading, style: StrokeStyle(lineWidth: 44 * scale, lineJoin: .round))
                layer.blendMode = .destinationOut
                layer.fill(Path(CGRect(x: p(150, 226).x, y: p(150, 226).y, width: 260 * scale, height: 16 * scale)), with: .color(.black))
                layer.fill(Path(CGRect(x: p(150, 272).x, y: p(150, 272).y, width: 260 * scale, height: 16 * scale)), with: .color(.black))
            }
        }
    }
}

/// "StreamWatch": the mark, "Stream" in white, "Watch" in the logo gradient.
struct StreamWatchLogo: View {
    var height: CGFloat = 28

    var body: some View {
        HStack(spacing: height * 0.28) {
            StreamWatchMark().frame(width: height, height: height)
            (Text("Stream").foregroundColor(.white) + Text("Watch").foregroundColor(Theme.accent))
                .font(.system(size: height * 0.78, weight: .heavy))
                .overlay {
                    // "Watch" in the gradient: the gradient masked by the text, white part left alone.
                    HStack(spacing: 0) {
                        Text("Stream").foregroundColor(.clear)
                        Text("Watch").foregroundStyle(Theme.logoGradient)
                    }
                    .font(.system(size: height * 0.78, weight: .heavy))
                }
                .lineLimit(1)
                .fixedSize()
        }
    }
}

/// Section header of the Android lists ("KATEGORIEN" under the title, accent bar on the left).
struct SectionHeader: View {
    let title: String
    var subtitle: String?

    var body: some View {
        HStack(spacing: 9) {
            RoundedRectangle(cornerRadius: 4).fill(Theme.accent).frame(width: 3, height: 22)
            VStack(alignment: .leading, spacing: 0) {
                Text(title).font(.headline).foregroundStyle(Theme.onSurface).lineLimit(1)
                if let subtitle { Text(subtitle.uppercased()).font(.caption2).foregroundStyle(Theme.onSurfaceVariant) }
            }
        }
    }
}

/// A dark panel with rounded corners (surfaceContainer, like the Android columns).
struct Panel<Content: View>: View {
    var corner: CGFloat = 16
    @ViewBuilder let content: () -> Content

    var body: some View {
        VStack(alignment: .leading, spacing: 6, content: content)
            .padding(8)
            .frame(maxHeight: .infinity, alignment: .top)
            .background(Theme.container, in: RoundedRectangle(cornerRadius: corner))
    }
}

extension AccentGradient {
    /// The middle colour (three colours: the middle one, two: halfway), like `color` on Android.
    var middle: Color {
        if colors.count == 3 { return Color(hex: colors[1]) }
        let a = colors[0], b = colors[colors.count - 1]
        func mix(_ shift: UInt32) -> UInt32 { (((a >> shift) & 0xFF) + ((b >> shift) & 0xFF)) / 2 }
        return Color(hex: (mix(16) << 16) | (mix(8) << 8) | mix(0))
    }

    var threeColours: Bool { colors.count == 3 }
    var swatch: LinearGradient { LinearGradient(colors: colors.map { Color(hex: $0) }, startPoint: .topLeading, endPoint: .bottomTrailing) }
}

/// Einstellungen → Darstellung: the 80 gradients of the Android app (two-colour, then three-colour).
struct AccentPicker: View {
    @AppStorage("accent") private var accent = "BETA_IOS"

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("Zweifarbig").font(.subheadline.weight(.semibold))
            grid(AccentGradient.all.filter { !$0.threeColours })
            Text("Dreifarbig").font(.subheadline.weight(.semibold))
            grid(AccentGradient.all.filter(\.threeColours))
            Text(AccentGradient.all.first { $0.id == accent }?.name ?? "").font(.caption).foregroundStyle(Theme.onSurfaceVariant)
        }
    }

    private func grid(_ list: [AccentGradient]) -> some View {
        LazyVGrid(columns: [GridItem(.adaptive(minimum: 44), spacing: 10)], spacing: 10) {
            ForEach(list) { gradient in
                Button { accent = gradient.id } label: {
                    Circle().fill(gradient.swatch).frame(width: 40, height: 40)
                        .overlay {
                            if gradient.id == accent { Image(systemName: "checkmark").font(.headline).foregroundStyle(.white) }
                            else if gradient.apple { Image(systemName: "apple.logo").font(.caption).foregroundStyle(.white) }
                        }
                        .padding(3)
                        .overlay(Circle().strokeBorder(gradient.id == accent ? Color(hex: 0x9E9E9E) : .clear, lineWidth: 3))
                }
                .buttonStyle(.plain)
                .accessibilityLabel(gradient.name)
            }
        }
    }
}
