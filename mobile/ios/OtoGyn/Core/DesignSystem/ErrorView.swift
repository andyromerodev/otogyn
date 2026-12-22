import SwiftUI

struct ErrorView: View {
    let message: String
    var retryTitle: String = "Reintentar"
    var onRetry: (() -> Void)? = nil

    var body: some View {
        VStack(spacing: 16) {
            Text(message)
                .font(.body)
                .foregroundStyle(OtoGynTheme.error)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)

            if let onRetry {
                PrimaryButton(title: retryTitle, action: onRetry)
            }
        }
        .frame(maxWidth: .infinity)
        .padding(16)
    }
}
