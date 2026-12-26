import SwiftUI

/// Soft tappable row with a checkbox, shared by the appointment and patient forms.
struct CheckboxRow: View {
    let label: String
    @Binding var isOn: Bool
    var isEnabled: Bool = true

    var body: some View {
        Button {
            isOn.toggle()
        } label: {
            HStack(spacing: 12) {
                ZStack {
                    RoundedRectangle(cornerRadius: 6, style: .continuous)
                        .fill(isOn ? OtoGynTheme.primary : Color.clear)
                    RoundedRectangle(cornerRadius: 6, style: .continuous)
                        .stroke(OtoGynTheme.primary, lineWidth: 2)
                    if isOn {
                        Image(systemName: "checkmark")
                            .font(.system(size: 14, weight: .bold))
                            .foregroundStyle(.white)
                    }
                }
                .frame(width: 24, height: 24)
                .accessibilityHidden(true)

                Text(label)
                    .font(OtoGynTypography.formValue)
                    .foregroundStyle(OtoGynTheme.textPrimary)
                    .multilineTextAlignment(.leading)
                    .fixedSize(horizontal: false, vertical: true)

                Spacer(minLength: 0)
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 10)
            .frame(maxWidth: .infinity, minHeight: 52, alignment: .leading)
            .background(OtoGynTheme.tonalSurface)
            .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
        }
        .buttonStyle(.plain)
        .disabled(!isEnabled)
        .opacity(isEnabled ? 1 : 0.5)
        .accessibilityRepresentation {
            Toggle(label, isOn: $isOn)
                .toggleStyle(.switch)
                .disabled(!isEnabled)
        }
    }
}
