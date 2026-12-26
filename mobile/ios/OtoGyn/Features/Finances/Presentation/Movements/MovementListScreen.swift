import SwiftUI

/// Every movement of the selected month, as the overview already loaded them.
struct MovementListScreen: View {
    @Environment(\.dismiss) private var dismiss
    let movements: [Movement]

    var body: some View {
        VStack(spacing: 0) {
            ScreenTopBar(
                title: "Movimientos",
                systemImage: "arrow.left",
                accessibilityLabel: "Volver"
            ) {
                dismiss()
            }
            .padding(.horizontal, 16)
            .padding(.top, 8)

            ScrollView {
                Group {
                    if movements.isEmpty {
                        Text("No hay movimientos en este mes.")
                            .font(OtoGynTypography.emptyState)
                            .foregroundStyle(OtoGynTheme.textSecondary)
                            .multilineTextAlignment(.center)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 24)
                    } else {
                        MovementRows(movements: movements)
                    }
                }
                .padding(.horizontal, 16)
                .padding(.top, 16)
                .padding(.bottom, 24)
            }
        }
        .background(OtoGynTheme.background)
        .toolbar(.hidden, for: .navigationBar)
    }
}
