import SwiftUI

struct LoadingView: View {
    var message: String = "Cargando..."

    var body: some View {
        VStack(spacing: 12) {
            ProgressView()
                .tint(OtoGynTheme.primary)

            Text(message)
                .font(.body)
                .foregroundStyle(OtoGynTheme.textPrimary)
        }
        .accessibilityElement(children: .combine)
        .accessibilityLabel(message)
    }
}
