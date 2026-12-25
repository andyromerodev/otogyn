import Testing

@testable import OtoGyn

@MainActor
struct DashboardViewModelTest {
    private let repository = FakeDashboardRepository()

    private func makeViewModel() -> DashboardViewModel {
        DashboardViewModel(getDashboard: GetDashboardUseCase(repository: repository))
    }

    private func load(_ viewModel: DashboardViewModel) async {
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value
    }

    private func refresh(_ viewModel: DashboardViewModel) async {
        viewModel.onIntent(.refresh)
        await viewModel.loadTask?.value
    }

    @Test
    func loadsSummaryAndTodayAppointments() async {
        let summary = FakeDashboardRepository.summary()
        let appointments = [
            FakeDashboardRepository.appointment(id: "a1"),
            FakeDashboardRepository.appointment(id: "a2", isUrgent: true),
        ]
        repository.result = .success(DashboardData(summary: summary, appointments: appointments))
        let viewModel = makeViewModel()

        viewModel.onIntent(.load)
        #expect(viewModel.state.isLoading)
        await viewModel.loadTask?.value

        #expect(repository.calls == 1)
        #expect(viewModel.state.summary == summary)
        #expect(viewModel.state.appointments == appointments)
        #expect(!viewModel.state.isLoading)
        #expect(!viewModel.state.isRefreshing)
        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.error == nil)
    }

    @Test
    func showsSkeletonOnFirstLoadOnly() async {
        repository.holdsLoad = true
        let viewModel = makeViewModel()

        viewModel.onIntent(.load)
        #expect(viewModel.state.showSkeleton)
        await eventually { repository.isHolding }
        repository.release()
        await viewModel.loadTask?.value

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.summary == FakeDashboardRepository.summary())

        // Load is first load and retry only: it does nothing with content on screen.
        viewModel.onIntent(.load)
        #expect(repository.calls == 1)

        repository.result = .success(DashboardData(summary: FakeDashboardRepository.summary(totalToday: 0), appointments: []))
        viewModel.onIntent(.refresh)
        #expect(viewModel.state.isLoading)
        #expect(viewModel.state.isRefreshing)
        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.summary == FakeDashboardRepository.summary())
        await eventually { repository.isHolding }
        repository.release()
        await viewModel.loadTask?.value

        #expect(!viewModel.state.showSkeleton)
        #expect(!viewModel.state.isRefreshing)
        #expect(viewModel.state.summary?.totalToday == 0)
    }

    @Test
    func keepsContentWhenRefreshFails() async {
        let data = FakeDashboardRepository.data()
        repository.result = .success(data)
        let viewModel = makeViewModel()
        await load(viewModel)

        repository.result = .failure(AppError.network)
        await refresh(viewModel)

        #expect(repository.calls == 2)
        #expect(viewModel.state.summary == data.summary)
        #expect(viewModel.state.appointments == data.appointments)
        #expect(viewModel.state.error == "Sin conexión. Revisa tu internet e inténtalo de nuevo.")
        #expect(!viewModel.state.isLoading)
        #expect(!viewModel.state.isRefreshing)
        #expect(!viewModel.state.showSkeleton)
    }

    @Test
    func firstLoadFailure_showsErrorAndRetryWorks() async {
        repository.result = .failure(AppError.network)
        let viewModel = makeViewModel()

        await load(viewModel)
        #expect(viewModel.state.error == "Sin conexión. Revisa tu internet e inténtalo de nuevo.")
        #expect(viewModel.state.summary == nil)
        #expect(!viewModel.state.isLoading)
        #expect(!viewModel.state.showSkeleton)

        repository.result = .success(FakeDashboardRepository.data())
        await load(viewModel)

        #expect(viewModel.state.summary == FakeDashboardRepository.summary())
        #expect(viewModel.state.error == nil)
    }

    @Test
    func returningToTabRefreshesSilently() async {
        repository.result = .success(FakeDashboardRepository.data())
        let viewModel = makeViewModel()
        await load(viewModel)
        #expect(repository.calls == 1)

        repository.holdsLoad = true
        repository.result = .success(
            DashboardData(summary: FakeDashboardRepository.summary(totalToday: 9), appointments: [])
        )
        viewModel.onIntent(.tabShown)
        #expect(viewModel.state.isLoading)
        #expect(!viewModel.state.isRefreshing)
        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.summary == FakeDashboardRepository.summary())
        await eventually { repository.isHolding }
        repository.release()
        await viewModel.loadTask?.value

        #expect(repository.calls == 2)
        #expect(viewModel.state.summary?.totalToday == 9)
        #expect(!viewModel.state.isLoading)
        #expect(!viewModel.state.isRefreshing)
        #expect(!viewModel.state.showSkeleton)
    }

    @Test
    func foregroundRefreshesSilently() async {
        repository.result = .success(FakeDashboardRepository.data())
        let viewModel = makeViewModel()
        await load(viewModel)
        #expect(repository.calls == 1)

        repository.holdsLoad = true
        repository.result = .success(
            DashboardData(summary: FakeDashboardRepository.summary(urgentToday: 5), appointments: [])
        )
        viewModel.onIntent(.foregrounded)
        #expect(viewModel.state.isLoading)
        #expect(!viewModel.state.isRefreshing)
        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.summary == FakeDashboardRepository.summary())
        await eventually { repository.isHolding }
        repository.release()
        await viewModel.loadTask?.value

        #expect(repository.calls == 2)
        #expect(viewModel.state.summary?.urgentToday == 5)
        #expect(!viewModel.state.isLoading)
        #expect(!viewModel.state.isRefreshing)
        #expect(!viewModel.state.showSkeleton)
    }

    @Test
    func appointmentChangedRefreshesSilently() async {
        repository.result = .success(FakeDashboardRepository.data())
        let viewModel = makeViewModel()
        await load(viewModel)
        #expect(repository.calls == 1)

        repository.holdsLoad = true
        repository.result = .success(
            DashboardData(
                summary: FakeDashboardRepository.summary(totalToday: 7),
                appointments: [FakeDashboardRepository.appointment(id: "a9", statusLabel: "Confirmada")]
            )
        )
        viewModel.onIntent(.appointmentChanged)
        #expect(viewModel.state.isLoading)
        #expect(!viewModel.state.isRefreshing)
        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.summary == FakeDashboardRepository.summary())
        await eventually { repository.isHolding }
        repository.release()
        await viewModel.loadTask?.value

        #expect(repository.calls == 2)
        #expect(viewModel.state.summary?.totalToday == 7)
        #expect(viewModel.state.appointments.first?.statusLabel == "Confirmada")
        #expect(!viewModel.state.isLoading)
        #expect(!viewModel.state.isRefreshing)
    }

    @Test
    func appointmentChangedCancelsPendingLoad() async {
        let old = DashboardData(summary: FakeDashboardRepository.summary(totalToday: 1), appointments: [])
        let updated = DashboardData(
            summary: FakeDashboardRepository.summary(totalToday: 8),
            appointments: [FakeDashboardRepository.appointment(id: "a9", statusLabel: "Confirmada")]
        )
        repository.result = .success(FakeDashboardRepository.data())
        let viewModel = makeViewModel()
        await load(viewModel)

        repository.holdsLoad = true
        repository.result = .success(old)
        viewModel.onIntent(.refresh)
        await eventually { repository.isHolding }
        let pending = viewModel.loadTask
        #expect(viewModel.state.isLoading)
        #expect(viewModel.state.isRefreshing)

        repository.holdsLoad = false
        repository.result = .success(updated)
        viewModel.onIntent(.appointmentChanged)
        #expect(viewModel.state.isLoading)
        #expect(!viewModel.state.isRefreshing)
        #expect(!viewModel.state.showSkeleton)

        repository.release()
        await pending?.value
        await viewModel.loadTask?.value

        #expect(repository.calls == 3)
        #expect(viewModel.state.summary == updated.summary)
        #expect(viewModel.state.appointments == updated.appointments)
        #expect(!viewModel.state.isLoading)
        #expect(!viewModel.state.isRefreshing)
    }

    @Test
    func pullToRefreshShowsIndicator() async {
        repository.result = .success(FakeDashboardRepository.data())
        let viewModel = makeViewModel()
        await load(viewModel)

        repository.holdsLoad = true
        viewModel.onIntent(.refresh)
        #expect(viewModel.state.isLoading)
        #expect(viewModel.state.isRefreshing)
        #expect(!viewModel.state.showSkeleton)
        await eventually { repository.isHolding }
        repository.release()
        await viewModel.loadTask?.value

        #expect(!viewModel.state.isLoading)
        #expect(!viewModel.state.isRefreshing)
    }

    @Test
    func tappingAppointmentEmitsOpenDetail() {
        let viewModel = makeViewModel()

        viewModel.onIntent(.appointmentClicked("a7"))

        #expect(viewModel.consumeEffects() == [.openDetail("a7")])
    }

    @Test
    func tappingAllAppointmentsEmitsOpenAppointments() {
        let viewModel = makeViewModel()

        viewModel.onIntent(.allAppointmentsClicked)

        #expect(viewModel.consumeEffects() == [.openAppointments])
    }

    @Test
    func tappingNewAppointmentEmitsOpenCreate() {
        let viewModel = makeViewModel()

        viewModel.onIntent(.newAppointmentClicked)

        #expect(viewModel.consumeEffects() == [.openCreate])
    }
}

/// Polls with a deadline, so a request that never happens fails the test instead of hanging it.
@MainActor
private func eventually(_ condition: () -> Bool) async {
    for _ in 0..<2000 where !condition() {
        try? await Task.sleep(for: .milliseconds(1))
    }
    #expect(condition())
}
