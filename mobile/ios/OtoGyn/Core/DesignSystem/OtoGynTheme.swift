import SwiftUI

enum OtoGynTheme {
    static let primary = Color(hex: 0x0F766E)
    static let primarySoft = Color(hex: 0xD7F4EF)
    static let onPrimaryContainer = Color(hex: 0x0A3D39)
    static let background = Color(hex: 0xF5FCFB)
    static let textPrimary = Color(hex: 0x103B39)
    static let textSecondary = Color(hex: 0x5B7775)
    static let tonalSurface = Color(hex: 0xE9F6F4)
    static let completedTile = Color(hex: 0xDFF0ED)
    static let pendingTile = Color(hex: 0xFFE3C7)
    static let onPendingTile = Color(hex: 0x5A3200)
    static let urgentTile = Color(hex: 0xF9DEDC)
    static let onUrgentTile = Color(hex: 0x410E0B)
    static let card = Color(hex: 0xFFFFFF)
    static let fieldBorder = Color(hex: 0xABCFCD)
    static let urgentBadge = Color(hex: 0xB3261E)
    static let error = Color(hex: 0xB3261E)
    /// Light tint paired with `error` (~5.14:1 WCAG AA contrast).
    static let errorSoft = Color(hex: 0xF9DEDC)
}

extension Color {
    init(hex: UInt32) {
        let red = Double((hex >> 16) & 0xFF) / 255
        let green = Double((hex >> 8) & 0xFF) / 255
        let blue = Double(hex & 0xFF) / 255

        self.init(.sRGB, red: red, green: green, blue: blue, opacity: 1)
    }
}

private struct OtoGynThemeModifier: ViewModifier {
    func body(content: Content) -> some View {
        content
            .tint(OtoGynTheme.primary)
            .foregroundStyle(OtoGynTheme.textPrimary)
            .background {
                OtoGynTheme.background.ignoresSafeArea()
            }
            .preferredColorScheme(.light)
    }
}

extension View {
    func otoGynTheme() -> some View {
        modifier(OtoGynThemeModifier())
    }
}