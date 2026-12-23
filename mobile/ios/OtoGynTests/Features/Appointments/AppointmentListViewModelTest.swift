import Testing

@testable import OtoGyn

@MainActor
struct AppointmentListViewModelTest {
    private let repository = ControlledAppointmentRepository()
    private let sleeper = ControlledSleeper()

    private func makeViewModel() -> AppointmentListViewModel {
        let sleeper = sleeper
        return AppointmentListViewModel(
            listAppointments: ListAppointmentsUseCase(repository: repository),
            sleep: { try await sleeper.sleep($0) }
        )
    }

    /// Sends the intent, answers the request it makes and waits for the state to settle.
    private func send(
        _ intent: AppointmentListIntent,
        to viewModel: AppointmentListViewModel,
        answering result: Result<AppointmentPage, Error>
    ) async {
        let index = repository.calls.count
        viewModel.onIntent(intent)
        await eventually { repository.calls.count > index }
        repository.answer(index, with: result)
        await viewModel.loadTask?.value
    }

    @Test
    func createClickedEmitsOpenCreate() {
        let viewModel = makeViewModel()

        viewModel.onIntent(.createClicked)

        #expect(viewModel.consumeEffects() == [.openCreate])
    }

    @Test
    func loadShowsFirstPage() async {
        let viewModel = makeViewModel()

        viewModel.onIntent(.load)
        #expect(viewModel.state.isLoading)
        await eventually { repository.calls.count == 1 }
        repository.answer(0, with: .success(page(["a1", "a2"], allTotal: 7, totalPages: 2)))
        await viewModel.loadTask?.value

        #expect(repository.calls == [ListCall(search: "", filter: .all, page: 1)])
        #expect(viewModel.state.appointments.map(\.id) == ["a1", "a2"])
        #expect(viewModel.state.allTotal == 7)
        #expect(viewModel.state.canLoadMore)
        #expect(!viewModel.state.isLoading)
        #expect(viewModel.state.error == nil)
    }

    @Test
    func filterChangeRestartsAtPageOne() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["a1"], totalPages: 3)))
        await send(.loadMore, to: viewModel, answering: .success(page(["a2"], page: 2, totalPages: 3)))

        await send(.filterSelected(.lastMonth), to: viewModel, answering: .success(page(["b1"], totalPages: 2)))

        #expect(repository.calls.last == ListCall(search: "", filter: .lastMonth, page: 1))
        #expect(viewModel.state.filter == .lastMonth)
        #expect(viewModel.state.appointments.map(\.id) == ["b1"])
        #expect(viewModel.state.canLoadMore)
        #expect(!viewModel.state.showSkeleton)

        await send(.loadMore, to: viewModel, answering: .success(page(["b2"], page: 2, totalPages: 2)))

        #expect(repository.calls.last == ListCall(search: "", filter: .lastMonth, page: 2))
    }

    @Test
    func loadsNextPage() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["a1", "a2"], totalPages: 2)))

        viewModel.onIntent(.loadMore)
        viewModel.onIntent(.loadMore)
        #expect(viewModel.state.isLoadingMore)
        await eventually { repository.calls.count == 2 }
        repository.answer(1, with: .success(page(["a2", "a3"], page: 2, totalPages: 2)))
        await viewModel.loadTask?.value

        #expect(repository.calls.map(\.page) == [1, 2])
        #expect(viewModel.state.appointments.map(\.id) == ["a1", "a2", "a3"])
        #expect(!viewModel.state.isLoadingMore)
        #expect(!viewModel.state.canLoadMore)
    }

    @Test
    func staleSearchResultIsIgnored() async {
        let viewModel = makeViewModel()

        viewModel.onIntent(.searchChanged("an"))
        await eventually { sleeper.durations.count == 1 }
        sleeper.wakeAll()
        await eventually { repository.calls.count == 1 }
        let stale = viewModel.loadTask

        viewModel.onIntent(.searchChanged("ana"))
        await eventually { sleeper.durations.count == 2 }
        sleeper.wakeAll()
        await eventually { repository.calls.count == 2 }

        repository.answer(1, with: .success(page(["ana"])))
        await viewModel.loadTask?.value
        repository.answer(0, with: .success(page(["an"], allTotal: 99)))
        await stale?.value

        #expect(viewModel.state.appointments.map(\.id) == ["ana"])
        #expect(viewModel.state.allTotal == 1)
        #expect(!viewModel.state.isLoading)
    }

    @Test
    func searchWaits300msAndSendsOnlyLastQuery() async {
        let viewModel = makeViewModel()

        viewModel.onIntent(.searchChanged("a"))
        viewModel.onIntent(.searchChanged("an"))
        viewModel.onIntent(.searchChanged("ana"))
        #expect(viewModel.state.search == "ana")
        await eventually { sleeper.durations.count == 3 }

        #expect(sleeper.durations.allSatisfy { $0 == .milliseconds(300) })
        #expect(repository.calls.isEmpty)

        sleeper.wakeAll()
        await eventually { repository.calls.count == 1 }
        repository.answer(0, with: .success(page(["a1"])))
        await viewModel.loadTask?.value

        #expect(repository.calls == [ListCall(search: "ana", filter: .all, page: 1)])
        #expect(viewModel.state.appointments.map(\.id) == ["a1"])
    }

    @Test
    func refreshFailureKeepsCurrentList() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["a1", "a2"], allTotal: 2, totalPages: 2)))

        await send(.refresh, to: viewModel, answering: .failure(AppError.network))

        #expect(repository.calls.last?.page == 1)
        #expect(viewModel.state.appointments.map(\.id) == ["a1", "a2"])
        #expect(viewModel.state.canLoadMore)
        #expect(viewModel.state.error == "Sin conexión. Revisa tu internet e inténtalo de nuevo.")
        #expect(!viewModel.state.isLoading)
        #expect(!viewModel.state.isRefreshing)
    }

    @Test
    func appointmentChangedRefreshesLoadedListSilently() async {
        let viewModel = makeViewModel()
        viewModel.onIntent(.appointmentChanged)
        #expect(repository.calls.isEmpty)

        await send(.load, to: viewModel, answering: .success(page(["old"])))

        viewModel.onIntent(.appointmentChanged)
        #expect(viewModel.state.isLoading)
        #expect(!viewModel.state.showSkeleton)
        #expect(!viewModel.state.isRefreshing)
        #expect(viewModel.state.appointments.map(\.id) == ["old"])
        await eventually { repository.calls.count == 2 }
        repository.answer(1, with: .success(page(["new"])))
        await viewModel.loadTask?.value

        #expect(repository.calls.count == 2)
        #expect(viewModel.state.appointments.map(\.id) == ["new"])
        #expect(!viewModel.state.isLoading)
        #expect(!viewModel.state.isRefreshing)
    }

    @Test
    func appointmentChangedCancelsPendingLoad() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["oldAll"], totalPages: 2)))
        await send(.filterSelected(.lastMonth), to: viewModel, answering: .success(page(["oldMonth"], totalPages: 2)))
        #expect(viewModel.state.appointments.map(\.id) == ["oldMonth"])

        viewModel.onIntent(.loadMore)
        await eventually { repository.calls.count == 3 }
        let pending = viewModel.loadTask
        #expect(viewModel.state.isLoadingMore)
        #expect(viewModel.state.filter == .lastMonth)

        viewModel.onIntent(.appointmentChanged)
        #expect(viewModel.state.isLoading)
        #expect(!viewModel.state.isLoadingMore)
        #expect(!viewModel.state.showSkeleton)
        #expect(!viewModel.state.isRefreshing)
        for _ in 0..<100 where repository.calls.count < 4 {
            await Task.yield()
        }
        if repository.calls.count == 4 {
            repository.answer(3, with: .success(page(["newMonth"], totalPages: 2)))
            await viewModel.loadTask?.value
        }
        repository.answer(2, with: .success(page(["staleMore"], page: 2, totalPages: 2)))
        await pending?.value

        #expect(repository.calls.count == 4)
        #expect(repository.calls.last == ListCall(search: "", filter: .lastMonth, page: 1))
        #expect(viewModel.state.appointments.map(\.id) == ["newMonth"])
        #expect(viewModel.state.filter == .lastMonth)
        #expect(!viewModel.state.isLoading)
        #expect(!viewModel.state.isLoadingMore)
        #expect(!viewModel.state.showSkeleton)
        #expect(!viewModel.state.isRefreshing)
    }

    @Test
    func pullToRefreshShowsIndicator() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["a1"])))

        viewModel.onIntent(.refresh)
        #expect(viewModel.state.isLoading)
        #expect(viewModel.state.isRefreshing)
        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.appointments.map(\.id) == ["a1"])
        await eventually { repository.calls.count == 2 }
        repository.answer(1, with: .success(page(["a2"])))
        await viewModel.loadTask?.value

        #expect(!viewModel.state.isRefreshing)
        #expect(viewModel.state.appointments.map(\.id) == ["a2"])
    }

    @Test
    func listShowsSkeletonOnFirstLoad() async {
        let viewModel = makeViewModel()

        viewModel.onIntent(.load)
        #expect(viewModel.state.showSkeleton)
        await eventually { repository.calls.count == 1 }
        repository.answer(0, with: .success(page(["a1"])))
        await viewModel.loadTask?.value

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.appointments.map(\.id) == ["a1"])
    }

    @Test
    func appointmentClickEmitsOpenDetail() {
        let viewModel = makeViewModel()

        viewModel.onIntent(.appointmentClicked("a7"))

        #expect(viewModel.consumeEffects() == [.openDetail("a7")])
    }

    private func page(
        _ ids: [String],
        allTotal: Int? = nil,
        page: Int = 1,
        totalPages: Int = 1
    ) -> AppointmentPage {
        AppointmentPage(
            items: ids.map { FakeAppointmentRepository.appointment(id: $0) },
            total: ids.count,
            allTotal: allTotal ?? ids.count,
            page: page,
            totalPages: totalPages
        )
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

private struct ListCall: Equatable {
    let search: String
    let filter: AppointmentFilter
    let page: Int
}

/// Each request stays open until the test answers it, in any order. It ignores cancellation on purpose.
@MainActor
private final class ControlledAppointmentRepository: AppointmentRepository {
    private(set) var calls: [ListCall] = []
    private var pending: [Int: CheckedContinuation<AppointmentPage, Error>] = [:]

    func list(query: AppointmentQuery) async throws -> AppointmentPage {
        try await withCheckedThrowingContinuation { continuation in
            pending[calls.count] = continuation
            calls.append(ListCall(search: query.search, filter: query.filter, page: query.page))
        }
    }

    func answer(_ index: Int, with result: Result<AppointmentPage, Error>) {
        pending.removeValue(forKey: index)?.resume(with: result)
    }

    func get(id: String) async throws -> AppointmentDetail { throw AppError.server }
    func changeStatus(id: String, status: AppointmentStatus) async throws { throw AppError.server }
    func cancel(id: String) async throws { throw AppError.server }
    func listPatients(search: String) async throws -> [PatientOption] { throw AppError.server }
    func listServices(search: String) async throws -> [Service] { throw AppError.server }
    func availableSlots(serviceId: String, date: String, excludeId: String?) async throws -> [Slot] {
        throw AppError.server
    }
    func create(_ draft: AppointmentDraft) async throws { throw AppError.server }
    func update(id: String, _ draft: AppointmentDraft) async throws { throw AppError.server }
}

@MainActor
private final class ControlledSleeper {
    private(set) var durations: [Duration] = []
    private var sleeping: [CheckedContinuation<Void, Never>] = []

    func sleep(_ duration: Duration) async throws {
        await withCheckedContinuation { continuation in
            durations.append(duration)
            sleeping.append(continuation)
        }
        try Task.checkCancellation()
    }

    func wakeAll() {
        let woken = sleeping
        sleeping = []
        woken.forEach { $0.resume() }
    }
}
