import SwiftUI

struct ErrorView: View {
    let message: String
    var retryTitle: String = "Reintentar"
    var onRetry: (() -> Void)? = nil

    var body: some View {
        VStack(spacing: 16) {
            Text(message)
                .font(.body)
                .foregroundStyle(OtoGynTheme.textPrimary)
                .multilineTextAlignment(.center)

            if let onRetry {
                PrimaryButton(title: retryTitle, action: onRetry)
            }
        }
        .padding(24)
        .frame(maxWidth: .infinity)
        .background(OtoGynTheme.primarySoft)
        .clipShape(RoundedRectangle(cornerRadius: 16))
    }
}
