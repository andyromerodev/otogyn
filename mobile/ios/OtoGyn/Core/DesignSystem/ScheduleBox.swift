import SwiftUI

/// Tonal box for a date or time in an agenda row; shared by Inicio, Citas and Calendario.
struct ScheduleBox<Content: View>: View {
    private let content: Content

    init(@ViewBuilder content: () -> Content) {
        self.content = content()
    }

    var body: some View {
        VStack(spacing: 0) {
            content
        }
        .padding(.horizontal, 6)
        .padding(.vertical, 6)
        .frame(minWidth: 56, minHeight: 48)
        .background(OtoGynTheme.tonalSurface)
        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
    }
}
