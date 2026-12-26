import SwiftUI

struct FinanceOverviewScreen: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @State private var viewModel: FinanceOverviewViewModel
    @State private var isShowingMovements = false
    @State private var isRegistering = false
    @State private var isRegisteringExpense = false
    @State private var editing: Movement?
    private let makePaymentFormViewModel: (Movement?) -> PaymentFormViewModel
    private let makeExpenseFormViewModel: (Movement?) -> ExpenseFormViewModel

    @ScaledMetric(relativeTo: .largeTitle) private var balanceSize: CGFloat = 36
    /// Keeps the last rows reachable above both floating buttons.
    @ScaledMetric(relativeTo: .body) private var actionsClearance: CGFloat = 164

    init(
        viewModel: FinanceOverviewViewModel,
        makePaymentFormViewModel: @escaping (Movement?) -> PaymentFormViewModel,
        makeExpenseFormViewModel: @escaping (Movement?) -> ExpenseFormViewModel
    ) {
        _viewModel = State(initialValue: viewModel)
        self.makePaymentFormViewModel = makePaymentFormViewModel
        self.makeExpenseFormViewModel = makeExpenseFormViewModel
    }

    var body: some View {
        VStack(spacing: 0) {
            ScreenTopBar(
                title: "Finanzas",
                systemImage: "arrow.left",
                accessibilityLabel: "Volver"
            ) {
                dismiss()
            }
            .padding(.horizontal, 16)
            .padding(.top, 8)

            ZStack(alignment: .bottomTrailing) {
                content
                VStack(alignment: .trailing, spacing: 12) {
                    PrimaryExtendedFab(title: "Registrar gasto", isSecondary: true) {
                        viewModel.onIntent(.registerExpenseClicked)
                    }
                    PrimaryExtendedFab(title: "Registrar pago") {
                        viewModel.onIntent(.registerPaymentClicked)
                    }
                }
                .padding(16)
            }
        }
        .background(OtoGynTheme.background)
        .toolbar(.hidden, for: .navigationBar)
        .navigationDestination(isPresented: $isShowingMovements) {
            MovementListScreen(viewModel: viewModel, editor: editor)
        }
        .fullScreenCover(isPresented: $isRegistering) {
            PaymentFormScreen(viewModel: makePaymentFormViewModel(nil)) {
                viewModel.onIntent(.movementChanged)
            }
        }
        .fullScreenCover(isPresented: $isRegisteringExpense) {
            ExpenseFormScreen(viewModel: makeExpenseFormViewModel(nil)) {
                viewModel.onIntent(.movementChanged)
            }
        }
        .fullScreenCover(item: $editing) { movement in
            editor(movement)
        }
        .task {
            viewModel.onIntent(.load)
        }
        .onChange(of: viewModel.state.error) { _, error in
            // VoiceOver does not read a text that just appears.
            if let error {
                AccessibilityNotification.Announcement(error).post()
            }
        }
        .onChange(of: viewModel.pendingEffects.count, initial: true) {
            for effect in viewModel.consumeEffects() {
                switch effect {
                case .openMovements:
                    isShowingMovements = true
                case .openPaymentForm:
                    isRegistering = true
                case .openExpenseForm:
                    isRegisteringExpense = true
                case let .openEditor(movement):
                    editing = movement
                }
            }
        }
    }

    @ViewBuilder
    private func editor(_ movement: Movement) -> some View {
        switch movement.kind {
        case .payment:
            PaymentFormScreen(viewModel: makePaymentFormViewModel(movement)) {
                viewModel.onIntent(.movementChanged)
            }
        case .expense:
            ExpenseFormScreen(viewModel: makeExpenseFormViewModel(movement)) {
                viewModel.onIntent(.movementChanged)
            }
        }
    }

    private var content: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 8) {
                if !viewModel.state.chips.isEmpty {
                    monthChips
                }
                if let error = viewModel.state.error {
                    ErrorView(message: error) {
                        viewModel.onIntent(.retry)
                    }
                }
                if viewModel.state.showSkeleton {
                    LoadingSkeleton(variant: .finances)
                } else if viewModel.state.hasContent, let month = viewModel.state.month {
                    hero(month)
                    tiles(month)
                    movementsSection
                }
            }
            .padding(.horizontal, 16)
            .padding(.top, 12)
            .padding(.bottom, actionsClearance)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .refreshable {
            viewModel.onIntent(.refresh)
            await viewModel.loadTask?.value
        }
    }

    /// Scrolls sideways, so a month name is never broken.
    private var monthChips: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(viewModel.state.chips, id: \.monthKey) { month in
                    OtoGynFilterChip(
                        label: FinanceFormatting.monthName(month.monthKey),
                        isSelected: month.monthKey == viewModel.state.selectedMonthKey
                    ) {
                        viewModel.onIntent(.monthSelected(month.monthKey))
                    }
                }
            }
        }
    }

    private func hero(_ month: FinanceMonth) -> some View {
        ZStack(alignment: .topTrailing) {
            OtoGynTheme.primary
            SoftStarShape()
                .fill(Color.white.opacity(0.12))
                .frame(width: 130, height: 130)
                .offset(x: 16, y: -18)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 6) {
                Text("Balance del mes")
                    .font(.footnote.weight(.bold))
                    .foregroundStyle(OtoGynTheme.primarySoft)
                Text(FinanceFormatting.money(month.balance))
                    .font(.system(size: balanceSize, weight: .heavy))
                    .foregroundStyle(.white)
                    .lineLimit(1)
                    .minimumScaleFactor(0.4)
                if let previous = viewModel.state.previousMonth {
                    Text(FinanceFormatting.delta(
                        balance: month.balance,
                        previousBalance: previous.balance,
                        previousMonthKey: previous.monthKey
                    ))
                    .font(.callout)
                    .foregroundStyle(OtoGynTheme.primarySoft)
                    .fixedSize(horizontal: false, vertical: true)
                }
            }
            .padding(.vertical, 24)
            .padding(.horizontal, 24)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .clipShape(
            UnevenRoundedRectangle(
                topLeadingRadius: 44,
                bottomLeadingRadius: 12,
                bottomTrailingRadius: 44,
                topTrailingRadius: 44,
                style: .continuous
            )
        )
        .accessibilityElement(children: .combine)
    }

    private func tiles(_ month: FinanceMonth) -> some View {
        // One column with accessibility text sizes, so the amounts keep their size.
        let columns = Array(
            repeating: GridItem(.flexible(), spacing: 8),
            count: dynamicTypeSize.isAccessibilitySize ? 1 : 2
        )
        return LazyVGrid(columns: columns, spacing: 8) {
            FinanceTile(
                label: "Ingresos",
                amount: FinanceFormatting.money(month.income),
                background: OtoGynTheme.primarySoft,
                foreground: OtoGynTheme.onPrimaryContainer
            )
            FinanceTile(
                label: "Gastos",
                amount: FinanceFormatting.money(month.expenses),
                background: OtoGynTheme.urgentTile,
                foreground: OtoGynTheme.onUrgentTile
            )
        }
    }

    @ViewBuilder
    private var movementsSection: some View {
        HStack(alignment: .center, spacing: 8) {
            Text("Movimientos")
                .font(OtoGynTypography.sectionTitle)
                .foregroundStyle(OtoGynTheme.textPrimary)
                .lineLimit(1)
                .minimumScaleFactor(0.6)
                .accessibilityAddTraits(.isHeader)
            Spacer(minLength: 8)
            Button {
                viewModel.onIntent(.viewAllClicked)
            } label: {
                Text("Ver todos")
                    .font(.subheadline.weight(.bold))
                    .foregroundStyle(OtoGynTheme.primary)
                    .lineLimit(1)
                    .frame(minHeight: 44)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .layoutPriority(1)
        }
        if viewModel.state.movements.isEmpty {
            Text("No hay movimientos en este mes.")
                .font(OtoGynTypography.emptyState)
                .foregroundStyle(OtoGynTheme.textSecondary)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 24)
        } else {
            MovementRows(movements: viewModel.state.latestMovements) {
                viewModel.onIntent(.movementClicked($0))
            }
        }
    }
}

private struct FinanceTile: View {
    let label: String
    let amount: String
    let background: Color
    let foreground: Color

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(amount)
                .font(.title3.weight(.heavy))
                .lineLimit(1)
                .minimumScaleFactor(0.5)
            Text(label)
                .font(.footnote.weight(.medium))
                .lineLimit(1)
        }
        .foregroundStyle(foreground)
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.vertical, 14)
        .padding(.horizontal, 16)
        .background(background)
        .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
        .accessibilityElement(children: .combine)
    }
}
