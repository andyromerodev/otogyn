import Testing

@testable import OtoGyn

@MainActor
struct FinanceOverviewViewModelTest {
    private let repository = FakeFinanceRepository()

    init() {
        repository.summaryResult = .success(FinanceFixtures.summary())
        repository.paymentsResult = .success((1...5).map {
            FinanceFixtures.payment("p\($0)", "2026-12-0\($0)T05:00:00Z")
        })
    }

    private func makeViewModel() -> FinanceOverviewViewModel {
        FinanceOverviewViewModel(
            getSummary: GetFinanceSummaryUseCase(repository: repository),
            getMovements: GetMonthMovementsUseCase(repository: repository)
        )
    }

    private func loaded() async -> FinanceOverviewViewModel {
        let viewModel = makeViewModel()
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value
        return viewModel
    }

    @Test
    func load_selectsTheCurrentMonth() async {
        let viewModel = makeViewModel()

        viewModel.onIntent(.load)
        #expect(viewModel.state.showSkeleton)
        await viewModel.loadTask?.value

        let state = viewModel.state
        #expect(!state.showSkeleton)
        #expect(state.chips.map(\.monthKey) == ["2026-12", "2026-11", "2026-10"])
        #expect(state.selectedMonthKey == "2026-12")
        #expect(state.month?.balance == 3530)
        #expect(state.previousMonth?.monthKey == "2026-11")
        #expect(state.movements.count == 5)
        #expect(state.latestMovements.map(\.id) == ["p5", "p4", "p3", "p2"])
    }

    @Test
    func load_afterContent_doesNothing() async {
        let viewModel = await loaded()

        viewModel.onIntent(.load)
        await viewModel.loadTask?.value

        #expect(repository.summaryCalls == 1)
    }

    @Test
    func monthSelected_showsTheSkeletonAndLoadsThatMonth() async {
        let viewModel = await loaded()

        viewModel.onIntent(.monthSelected("2026-10"))
        #expect(viewModel.state.showSkeleton)
        #expect(viewModel.state.selectedMonthKey == "2026-10")
        await viewModel.loadTask?.value

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.month?.balance == 500)
        #expect(viewModel.state.previousMonth?.monthKey == "2026-09")
        #expect(repository.paymentRanges.last?.first == "2026-10-01T05:00:00.000Z")
        #expect(repository.summaryCalls == 1)
    }

    @Test
    func failure_showsTheErrorAndRetryRecovers() async {
        repository.paymentsResult = .failure(AppError.network)
        let viewModel = await loaded()

        #expect(viewModel.state.error == "Sin conexión. Revisa tu internet e inténtalo de nuevo.")
        #expect(!viewModel.state.hasContent)

        repository.paymentsResult = .success([])
        viewModel.onIntent(.retry)
        await viewModel.loadTask?.value

        #expect(viewModel.state.error == nil)
        #expect(viewModel.state.hasContent)
    }

    @Test
    func refresh_reloadsWithoutSkeletonAndKeepsContentOnFailure() async {
        let viewModel = await loaded()
        repository.summaryResult = .failure(AppError.server)

        viewModel.onIntent(.refresh)
        #expect(!viewModel.state.showSkeleton)
        await viewModel.loadTask?.value

        #expect(viewModel.state.hasContent)
        #expect(viewModel.state.error != nil)
        #expect(repository.summaryCalls == 2)
    }

    @Test
    func movementChanged_reloads() async {
        let viewModel = await loaded()

        viewModel.onIntent(.movementChanged)
        await viewModel.loadTask?.value

        #expect(repository.summaryCalls == 2)
    }

    @Test
    func movementChanged_neverKeepsTheOldRowsWhenTheReloadFails() async {
        let viewModel = await loaded()
        repository.paymentsResult = .failure(AppError.network)

        viewModel.onIntent(.movementChanged)
        await viewModel.loadTask?.value

        #expect(viewModel.state.movements.isEmpty)
        #expect(!viewModel.state.hasContent)
    }

    @Test
    func navigationIntents_emitEffects() async {
        let viewModel = await loaded()

        viewModel.onIntent(.viewAllClicked)
        viewModel.onIntent(.registerPaymentClicked)
        viewModel.onIntent(.registerExpenseClicked)

        #expect(viewModel.consumeEffects() == [.openMovements, .openPaymentForm, .openExpenseForm])
    }

    @Test
    func movementClicked_opensItsEditor() async {
        let viewModel = await loaded()
        let payment = FinanceFixtures.payment("p1", "2026-12-01T05:00:00Z")

        viewModel.onIntent(.movementClicked(payment))

        #expect(viewModel.consumeEffects() == [.openEditor(payment)])
    }
}
