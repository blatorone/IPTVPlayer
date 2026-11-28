import SwiftUI

/// The look of the Android app: near-black surfaces, rounded cards, the accent gradient of the
/// app icon (blue → purple → pink) for borders and selection.
enum Theme {
    static let surface = Color(hex: 0x080808)
    static let containerLow = Color(hex: 0x0D0D0D)
    static let container = Color(hex: 0x141414)
    static let containerHigh = Color(hex: 0x1E1E1E)
    static let containerHighest = Color(hex: 0x292929)
    static let onSurface = Color(hex: 0xF5F5F5)
    static let onSurfaceVariant = Color(hex: 0xB3B3B3)
    static let outline = Color(hex: 0x383838)
    static let accent = Color(hex: 0xA855F7)
    static let gradient = LinearGradient(colors: [Color(hex: 0x3B82F6), Color(hex: 0xA855F7), Color(hex: 0xFF4D8D)],
                                         startPoint: .topLeading, endPoint: .bottomTrailing)
    static let corner: CGFloat = 12
}

extension Color {
    init(hex: UInt32) {
        self.init(red: Double((hex >> 16) & 0xFF) / 255, green: Double((hex >> 8) & 0xFF) / 255, blue: Double(hex & 0xFF) / 255)
    }
}

/// A row like the Android menu and settings rows: dark card, the selected one with the accent
/// tint and a gradient border.
struct MenuRow<Label: View>: View {
    var selected = false
    let action: () -> Void
    @ViewBuilder let label: () -> Label

    var body: some View {
        Button(action: action) {
            label()
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 14).padding(.vertical, 11)
                .background(selected ? Theme.accent.opacity(0.18) : Theme.containerHigh,
                            in: RoundedRectangle(cornerRadius: Theme.corner))
                .overlay {
                    if selected { RoundedRectangle(cornerRadius: Theme.corner).strokeBorder(Theme.gradient, lineWidth: 2) }
                }
        }
        .buttonStyle(.plain)
        .foregroundStyle(Theme.onSurface)
    }
}

/// Section header like Android's ("KATEGORIEN" with the accent bar).
struct SectionHeader: View {
    let title: String
    var subtitle: String?

    var body: some View {
        HStack(spacing: 9) {
            RoundedRectangle(cornerRadius: 2).fill(Theme.gradient).frame(width: 3, height: 22)
            VStack(alignment: .leading, spacing: 0) {
                Text(title).font(.headline).foregroundStyle(Theme.onSurface)
                if let subtitle { Text(subtitle.uppercased()).font(.caption2).foregroundStyle(Theme.onSurfaceVariant) }
            }
        }
    }
}

/// A dark panel with rounded corners (the columns of the Live-TV page).
struct Panel<Content: View>: View {
    @ViewBuilder let content: () -> Content

    var body: some View {
        VStack(alignment: .leading, spacing: 8, content: content)
            .padding(10)
            .frame(maxHeight: .infinity, alignment: .top)
            .background(Theme.container, in: RoundedRectangle(cornerRadius: Theme.corner))
    }
}
