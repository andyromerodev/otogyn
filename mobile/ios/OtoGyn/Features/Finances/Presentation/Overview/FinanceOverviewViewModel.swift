@MainActor
final class FinanceOverviewViewModel: MviViewModel<FinanceOverviewState, FinanceOverviewIntent, FinanceOverviewEffect> {
    private let getSummary: GetFinanceSummaryUseCase
    private let getMovements: GetMonthMovementsUseCase
    private(set) var loadTask: Task<Void, Never>?

    init(getSummary: GetFinanceSummaryUseCase, getMovements: GetMonthMovementsUseCase) {
        self.getSummary = getSummary
        self.getMovements = getMovements
        super.init(initialState: FinanceOverviewState())
    }

    override func onIntent(_ intent: FinanceOverviewIntent) {
        switch intent {
        case .load:
            guard !state.isLoading, !state.hasContent else { return }
            load(refreshSummary: true)
        case .retry, .refresh:
            load(refreshSummary: true)
        case .movementChanged:
            // The rows on screen are stale: opening one would let a save restore its old values.
            setState {
                $0.summary = nil
                $0.loadedMonthKey = nil
                $0.movements = []
            }
            load(refreshSummary: true)
        case let .monthSelected(monthKey):
            guard monthKey != state.selectedMonthKey else { return }
            setState { $0.selectedMonthKey = monthKey }
            load(refreshSummary: false)
        case let .movementClicked(movement):
            sendEffect(.openEditor(movement))
        case .viewAllClicked:
            sendEffect(.openMovements)
        case .registerPaymentClicked:
            sendEffect(.openPaymentForm)
        case .registerExpenseClicked:
            sendEffect(.openExpenseForm)
        }
    }

    /// The summary covers every month, so a month change only needs the movements.
    private func load(refreshSummary: Bool) {
        loadTask?.cancel()
        setState {
            $0.isLoading = true
            $0.error = nil
        }
        let cached = refreshSummary ? nil : state.summary
        let selected = state.selectedMonthKey
        // Not retained while waiting, so signing out releases the screen.
        loadTask = Task { [weak self, getSummary, getMovements] in
            do {
                let summary: FinanceSummary
                if let cached {
                    summary = cached
                } else {
                    summary = try await getSummary()
                }
                // A month that is no longer offered falls back to the current one.
                let offered = FinanceOverviewState(summary: summary).chips.map(\.monthKey)
                guard let monthKey = selected.flatMap({ offered.contains($0) ? $0 : nil }) ?? offered.first
                else { throw AppError.server }
                let movements = try await getMovements(monthKey: monthKey)
                guard !Task.isCancelled else { return }
                self?.setState {
                    $0.summary = summary
                    $0.selectedMonthKey = monthKey
                    $0.loadedMonthKey = monthKey
                    $0.movements = movements
                    $0.isLoading = false
                }
            } catch {
                guard !Task.isCancelled else { return }
                self?.setState {
                    $0.isLoading = false
                    $0.error = FinanceErrorMessage.of(error)
                }
            }
        }
    }
}
