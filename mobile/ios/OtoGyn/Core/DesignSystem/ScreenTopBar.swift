import SwiftUI

/// Shared top bar for the detail and form screens: a soft square action then the title.
struct ScreenTopBar: View {
    let title: String
    let systemImage: String
    let accessibilityLabel: String
    var isEnabled: Bool = true
    let action: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            Button(action: action) {
                Image(systemName: systemImage)
                    .font(.system(size: 20, weight: .semibold))
                    .foregroundStyle(OtoGynTheme.primary)
                    .frame(width: 48, height: 48)
                    .background(OtoGynTheme.tonalSurface)
                    .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    .contentShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
            }
            .buttonStyle(.plain)
            .disabled(!isEnabled)
            .opacity(isEnabled ? 1 : 0.5)
            .accessibilityLabel(accessibilityLabel)

            Text(title)
                .font(OtoGynTypography.sectionTitle)
                .foregroundStyle(OtoGynTheme.textPrimary)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)

            Spacer(minLength: 0)
        }
    }
}
