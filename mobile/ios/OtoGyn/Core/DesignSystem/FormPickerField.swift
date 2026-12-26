import SwiftUI

/// A labelled, tappable field that opens a picker or a date dialog.
struct FormPickerField: View {
    let label: String
    let value: String
    var isPlaceholder: Bool = false
    let systemImage: String
    var isEnabled: Bool = true
    let action: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(label)
                .font(OtoGynTypography.fieldLabel)
                .foregroundStyle(OtoGynTheme.textPrimary)
                .accessibilityHidden(true)
            Button(action: action) {
                HStack(spacing: 10) {
                    Text(value)
                        .font(OtoGynTypography.formValue)
                        .foregroundStyle(
                            isPlaceholder ? OtoGynTheme.textSecondary : OtoGynTheme.textPrimary
                        )
                        .multilineTextAlignment(.leading)
                        .fixedSize(horizontal: false, vertical: true)
                    Spacer(minLength: 0)
                    Image(systemName: systemImage)
                        .font(.system(size: 18, weight: .medium))
                        .foregroundStyle(OtoGynTheme.primary)
                        .accessibilityHidden(true)
                }
                .padding(.horizontal, 14)
                .padding(.vertical, 12)
                .frame(maxWidth: .infinity, minHeight: 56, alignment: .leading)
                .background(OtoGynTheme.card)
                .overlay {
                    RoundedRectangle(cornerRadius: 18, style: .continuous)
                        .stroke(OtoGynTheme.fieldBorder, lineWidth: 1.5)
                }
                .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
                .contentShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
            }
            .buttonStyle(.plain)
            .disabled(!isEnabled)
            .opacity(isEnabled ? 1 : 0.5)
            .accessibilityLabel(label)
            .accessibilityValue(value)
        }
    }
}
