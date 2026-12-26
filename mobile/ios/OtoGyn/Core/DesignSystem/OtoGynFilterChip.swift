import SwiftUI

struct OtoGynFilterChip: View {
    let label: String
    let isSelected: Bool
    var isEnabled: Bool = true
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(label)
                .font(isSelected ? OtoGynTypography.chip.weight(.bold) : OtoGynTypography.chip)
                .foregroundStyle(isSelected ? Color.white : OtoGynTheme.textPrimary)
                .padding(.horizontal, 14)
                .padding(.vertical, 8)
                .background(isSelected ? OtoGynTheme.primary : OtoGynTheme.tonalSurface)
                .clipShape(Capsule())
                .frame(minHeight: 44)
                .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .disabled(!isEnabled)
        .opacity(isEnabled ? 1 : 0.5)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}
