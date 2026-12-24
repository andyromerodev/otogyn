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

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(label)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(OtoGynTheme.textPrimary)
                .accessibilityHidden(true)

            Group {
                if isSecure {
                    SecureField(placeholder ?? label, text: $text)
                } else {
                    TextField(placeholder ?? label, text: $text, axis: axis)
                        .padding(.vertical, axis == .vertical ? 8 : 0)
                }
            }
            .focused($isFocused)
            .font(.body)
            .keyboardType(keyboardType)
            .frame(minHeight: 44)
            .padding(.horizontal, 12)
            .background(Color.white)
            .overlay {
                RoundedRectangle(cornerRadius: 10)
                    .stroke(
                        errorMessage == nil
                            ? OtoGynTheme.primary.opacity(0.5)
                            : OtoGynTheme.error,
                        lineWidth: 1
                    )
            }
            .clipShape(RoundedRectangle(cornerRadius: 10))
            .contentShape(Rectangle())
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

/// Search field for tab roots: `.searchable` needs the navigation bar, which they hide.
struct SearchField: View {
    let prompt: String
    @Binding var text: String

    var body: some View {
        HStack(spacing: 8) {
            Image(systemName: "magnifyingglass")
                .foregroundStyle(OtoGynTheme.textSecondary)
                .accessibilityHidden(true)
            TextField(prompt, text: $text)
                .submitLabel(.search)
                .autocorrectionDisabled()
                .textInputAutocapitalization(.never)
                .accessibilityLabel(prompt)
            if !text.isEmpty {
                Button {
                    text = ""
                } label: {
                    Image(systemName: "xmark.circle.fill")
                        .foregroundStyle(OtoGynTheme.textSecondary)
                        .frame(minWidth: 44, minHeight: 44)
                }
                .accessibilityLabel("Borrar búsqueda")
            }
        }
        .frame(minHeight: 44)
        .padding(.leading, 12)
        .background(Color.white)
        .clipShape(RoundedRectangle(cornerRadius: 10))
        .overlay {
            RoundedRectangle(cornerRadius: 10)
                .stroke(OtoGynTheme.primary.opacity(0.5), lineWidth: 1)
        }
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
