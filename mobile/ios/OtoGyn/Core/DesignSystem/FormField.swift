import SwiftUI
import UIKit

struct FormField: View {
    let label: String
    var placeholder: String? = nil
    @Binding var text: String
    var keyboardType: UIKeyboardType = .default
    var isSecure: Bool = false
    var errorMessage: String? = nil

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(label)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(OtoGynTheme.textPrimary)

            Group {
                if isSecure {
                    SecureField(placeholder ?? label, text: $text)
                } else {
                    TextField(placeholder ?? label, text: $text)
                }
            }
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
                            : Color.red,
                        lineWidth: 1
                    )
            }
            .clipShape(RoundedRectangle(cornerRadius: 10))
            .accessibilityLabel(label)

            if let errorMessage {
                Text(errorMessage)
                    .font(.footnote)
                    .foregroundStyle(Color.red)
            }
        }
    }
}
