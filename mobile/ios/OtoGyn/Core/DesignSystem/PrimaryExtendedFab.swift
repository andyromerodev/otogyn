import SwiftUI

/// The primary "add" floating button used on Inicio, Citas and Pacientes.
struct PrimaryExtendedFab: View {
    let title: String
    /// A softer fill, for an action stacked above the main one.
    var isSecondary = false
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 10) {
                Image(systemName: "plus")
                    .font(.system(size: 20, weight: .semibold))
                    .accessibilityHidden(true)
                Text(title)
                    .font(OtoGynTypography.fabLabel)
            }
            .foregroundStyle(isSecondary ? OtoGynTheme.onPrimaryContainer : .white)
            .padding(.horizontal, 22)
            .padding(.vertical, 16)
            .frame(minHeight: 56)
            .background(isSecondary ? OtoGynTheme.primarySoft : OtoGynTheme.primary)
            .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
            .shadow(color: Color.black.opacity(0.18), radius: 10, x: 0, y: 4)
        }
        .buttonStyle(.plain)
    }
}
