import SwiftUI

/// One size rule for the whole app, taken from the space the window really has: bars, buttons,
/// previews, rows and posters all scale by the same factor, so iPhone and iPad look alike and
/// everything fits together. Reference is an 11" iPad in landscape (1194 × 834 points).
struct Metrics {
    /// 0.62 (small iPhone in landscape) … 1.15 (large iPad).
    let scale: CGFloat
    /// Little height (iPhone in landscape): texts that are only hints are left out.
    let compact: Bool

    init(size: CGSize, compactHeight: Bool) {
        let raw = min(size.width / 1194, size.height / 834)
        scale = min(1.15, max(0.62, raw.isFinite && raw > 0 ? raw : 1))
        compact = compactHeight || size.height < 500
    }

    /// A size of the reference layout in this window.
    func s(_ value: CGFloat) -> CGFloat { (value * scale).rounded() }

    var logo: CGFloat { max(18, s(26)) }
    /// Buttons keep a touchable height.
    var buttonHeight: CGFloat { max(32, s(44)) }
    var buttonPadding: EdgeInsets { EdgeInsets(top: max(3, s(6)), leading: max(9, s(12)), bottom: max(3, s(6)), trailing: max(9, s(12))) }
    var pagePadding: EdgeInsets { EdgeInsets(top: compact ? 4 : s(8), leading: s(16), bottom: compact ? 4 : s(8), trailing: s(16)) }
    var preview: CGSize { CGSize(width: s(250), height: s(140)) }
    var rowHeight: CGFloat { max(32, s(42)) }
    var sidePanel: CGFloat { max(170, s(240)) }
    var settingsMenu: CGFloat { max(170, s(230)) }
    var posterWidth: CGFloat { max(92, s(120)) }
    var posterHeight: CGFloat { max(120, s(170)) }
    var detailPoster: CGSize { CGSize(width: max(96, s(150)), height: max(140, s(220))) }
    var episodeThumb: CGSize { CGSize(width: max(84, s(112)), height: max(47, s(63))) }
}

private struct MetricsKey: EnvironmentKey {
    static let defaultValue = Metrics(size: CGSize(width: 1194, height: 834), compactHeight: false)
}

extension EnvironmentValues {
    var metrics: Metrics {
        get { self[MetricsKey.self] }
        set { self[MetricsKey.self] = newValue }
    }
}
