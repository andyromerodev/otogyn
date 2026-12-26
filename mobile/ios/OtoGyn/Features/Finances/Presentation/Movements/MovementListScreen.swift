import SwiftUI

/// Every movement of the selected month, as the overview already loaded them.
/// It presents the editor itself: the overview underneath cannot present over it.
struct MovementListScreen<Editor: View>: View {
    @Environment(\.dismiss) private var dismiss
    let viewModel: FinanceOverviewViewModel
    @ViewBuilder let editor: (Movement) -> Editor

    @State private var editing: Movement?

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
                    if !viewModel.state.hasContent {
                        if let error = viewModel.state.error {
                            ErrorView(message: error) {
                                viewModel.onIntent(.retry)
                            }
                        } else {
                            LoadingSkeleton(variant: .finances)
                        }
                    } else if viewModel.state.movements.isEmpty {
                        Text("No hay movimientos en este mes.")
                            .font(OtoGynTypography.emptyState)
                            .foregroundStyle(OtoGynTheme.textSecondary)
                            .multilineTextAlignment(.center)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 24)
                    } else {
                        MovementRows(movements: viewModel.state.movements) { editing = $0 }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.top, 16)
                .padding(.bottom, 24)
            }
        }
        .background(OtoGynTheme.background)
        .toolbar(.hidden, for: .navigationBar)
        .fullScreenCover(item: $editing) { movement in
            editor(movement)
        }
    }
}
