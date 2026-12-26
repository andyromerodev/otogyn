import SwiftUI
import UIKit

struct FormField: View {
    let label: String
    var placeholder: String? = nil
    @Binding var text: String
    var keyboardType: UIKeyboardType = .default
    var isSecure: Bool = false
    var errorMessage: String? = nil
    /// `.vertical` grows with the text.
    var axis: Axis = .horizontal

    @FocusState private var isFocused: Bool

    private var borderColor: Color {
        if errorMessage != nil { return OtoGynTheme.error }
        if isFocused { return OtoGynTheme.primary }
        return OtoGynTheme.fieldBorder
    }

    private var fieldShape: RoundedRectangle {
        RoundedRectangle(cornerRadius: 18, style: .continuous)
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(label)
                .font(OtoGynTypography.fieldLabel)
                .foregroundStyle(OtoGynTheme.textPrimary)
                .accessibilityHidden(true)

            Group {
                if isSecure {
                    SecureField(placeholder ?? "", text: $text)
                } else if let placeholder {
                    TextField(
                        "",
                        text: $text,
                        prompt: Text(placeholder).foregroundStyle(OtoGynTheme.textSecondary),
                        axis: axis
                    )
                } else {
                    TextField("", text: $text, axis: axis)
                }
            }
            .focused($isFocused)
            .font(OtoGynTypography.formValue)
            .foregroundStyle(OtoGynTheme.textPrimary)
            .keyboardType(keyboardType)
            .padding(.horizontal, 14)
            .padding(.vertical, axis == .vertical ? 10 : 0)
            .frame(
                maxWidth: .infinity,
                minHeight: axis == .vertical ? 88 : 56,
                alignment: axis == .vertical ? .topLeading : .leading
            )
            .background(OtoGynTheme.card)
            .overlay {
                fieldShape.stroke(borderColor, lineWidth: 1.5)
            }
            .clipShape(fieldShape)
            .contentShape(fieldShape)
            .onTapGesture {
                isFocused = true
            }
            .accessibilityLabel(fieldAccessibilityLabel)

            if let errorMessage {
                Text(errorMessage)
                    .font(.footnote)
                    .foregroundStyle(OtoGynTheme.error)
                    .accessibilityHidden(true)
            }
        }
    }

    private var fieldAccessibilityLabel: String {
        guard let errorMessage else {
            return label
        }
        return "\(label). \(errorMessage)"
    }
}

extension View {
    /// Tab roots show no title bar: the tab bar already names the screen.
    /// The empty top inset keeps scrolled content from showing under the status bar.
    func hidesTabRootTitle() -> some View {
        toolbar(.hidden, for: .navigationBar)
            .safeAreaInset(edge: .top, spacing: 0) {
                Color.clear
                    .frame(height: 0)
                    .background(OtoGynTheme.background)
            }
    }
}
