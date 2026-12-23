import Testing

@testable import OtoGyn

@MainActor
struct PatientListViewModelTest {
    private let repository = ControlledPatientRepository()
    private let sleeper = ControlledSleeper()

    private func makeViewModel() -> PatientListViewModel {
        let sleeper = sleeper
        return PatientListViewModel(
            listPatients: ListPatientsUseCase(repository: repository),
            sleep: { try await sleeper.sleep($0) }
        )
    }

    /// Sends the intent, answers the request it makes and waits for the state to settle.
    private func send(
        _ intent: PatientListIntent,
        to viewModel: PatientListViewModel,
        answering result: Result<PatientPage, Error>
    ) async {
        let index = repository.calls.count
        viewModel.onIntent(intent)
        await eventually { repository.calls.count > index }
        repository.answer(index, with: result)
        await viewModel.loadTask?.value
    }

    @Test
    func load_showsFirstPage() async {
        let viewModel = makeViewModel()

        viewModel.onIntent(.load)
        #expect(viewModel.state.isLoading)
        await eventually { repository.calls.count == 1 }
        repository.answer(0, with: .success(page(["1", "2"], allTotal: 7, totalPages: 2)))
        await viewModel.loadTask?.value

        #expect(repository.calls == [ListCall(search: "", filter: .all, page: 1)])
        #expect(viewModel.state.patients.map(\.id) == ["1", "2"])
        #expect(viewModel.state.allTotal == 7)
        #expect(viewModel.state.canLoadMore)
        #expect(!viewModel.state.isLoading)
        #expect(viewModel.state.error == nil)
    }

    @Test
    func load_failure_showsErrorAndRetryWorks() async {
        let viewModel = makeViewModel()

        await send(.load, to: viewModel, answering: .failure(AppError.network))

        #expect(viewModel.state.error == "Sin conexión. Revisa tu internet e inténtalo de nuevo.")
        #expect(!viewModel.state.isLoading)
        #expect(viewModel.state.patients.isEmpty)

        await send(.load, to: viewModel, answering: .success(page(["1"])))

        #expect(viewModel.state.error == nil)
        #expect(viewModel.state.patients.map(\.id) == ["1"])
    }

    @Test
    func load_failure_messageDependsOnTheError() async {
        let viewModel = makeViewModel()

        await send(.load, to: viewModel, answering: .failure(AppError.validation("Filtro no válido.")))
        #expect(viewModel.state.error == "Ocurrió un error en el servidor. Inténtalo de nuevo.")

        await send(.load, to: viewModel, answering: .failure(AppError.server))
        #expect(viewModel.state.error == "Ocurrió un error en el servidor. Inténtalo de nuevo.")
    }

    @Test
    func load_doesNothing_whileLoadingOrAfterASuccess() async {
        let viewModel = makeViewModel()
        viewModel.onIntent(.load)
        let task = viewModel.loadTask

        viewModel.onIntent(.load)
        #expect(viewModel.loadTask == task)

        await eventually { repository.calls.count == 1 }
        repository.answer(0, with: .success(page(["1"])))
        await task?.value
        viewModel.onIntent(.load)

        #expect(viewModel.loadTask == task)
        #expect(!viewModel.state.isLoading)
    }

    @Test
    func search_failure_dropsTheListOfThePreviousQuery() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["1"], totalPages: 2)))

        viewModel.onIntent(.searchChanged("ana"))
        #expect(viewModel.state.isLoading)
        await eventually { sleeper.durations.count == 1 }
        sleeper.wakeAll()
        await eventually { repository.calls.count == 2 }
        repository.answer(1, with: .failure(AppError.network))
        await viewModel.loadTask?.value

        #expect(viewModel.state.patients.isEmpty)
        #expect(!viewModel.state.canLoadMore)
        #expect(viewModel.state.error != nil)
    }

    @Test
    func filter_failure_dropsTheListOfThePreviousFilter() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["1"])))

        await send(.filterSelected(.today), to: viewModel, answering: .failure(AppError.server))

        #expect(viewModel.state.patients.isEmpty)
    }

    @Test
    func filterSelected_withTheSameFilter_doesNothing() {
        let viewModel = makeViewModel()

        viewModel.onIntent(.filterSelected(.all))

        #expect(viewModel.loadTask == nil)
    }

    @Test
    func search_waits300ms_andSendsOnlyLastQuery() async {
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
        repository.answer(0, with: .success(page(["1"])))
        await viewModel.loadTask?.value

        #expect(repository.calls == [ListCall(search: "ana", filter: .all, page: 1)])
        #expect(viewModel.state.patients.map(\.id) == ["1"])
    }

    @Test
    func search_ignoresStaleResponse() async {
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

        #expect(viewModel.state.patients.map(\.id) == ["ana"])
        #expect(viewModel.state.allTotal == 1)
        #expect(!viewModel.state.isLoading)
    }

    @Test
    func searchChanged_withTheSameText_doesNothing() {
        let viewModel = makeViewModel()

        viewModel.onIntent(.searchChanged(""))

        #expect(viewModel.loadTask == nil)
        #expect(!viewModel.state.isLoading)
    }

    @Test
    func filterSelected_resetsToFirstPage() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["1"], totalPages: 3)))
        await send(.loadMore, to: viewModel, answering: .success(page(["2"], page: 2, totalPages: 3)))

        await send(.filterSelected(.urgent), to: viewModel, answering: .success(page(["9"], totalPages: 2)))

        #expect(repository.calls.last == ListCall(search: "", filter: .urgent, page: 1))
        #expect(viewModel.state.filter == .urgent)
        #expect(viewModel.state.patients.map(\.id) == ["9"])
        #expect(sleeper.durations.isEmpty)

        await send(.loadMore, to: viewModel, answering: .success(page(["10"], page: 2, totalPages: 2)))

        #expect(repository.calls.last == ListCall(search: "", filter: .urgent, page: 2))
    }

    @Test
    func loadMore_appendsWithoutDuplicates() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["1", "2"], totalPages: 2)))

        viewModel.onIntent(.loadMore)
        viewModel.onIntent(.loadMore)
        #expect(viewModel.state.isLoadingMore)
        await eventually { repository.calls.count == 2 }
        repository.answer(1, with: .success(page(["2", "3"], page: 2, totalPages: 2)))
        await viewModel.loadTask?.value

        #expect(repository.calls.map(\.page) == [1, 2])
        #expect(viewModel.state.patients.map(\.id) == ["1", "2", "3"])
        #expect(!viewModel.state.isLoadingMore)
        #expect(!viewModel.state.canLoadMore)
    }

    @Test
    func loadMore_atLastPage_doesNothing() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["1"])))
        let task = viewModel.loadTask

        viewModel.onIntent(.loadMore)

        #expect(viewModel.loadTask == task)
        #expect(!viewModel.state.isLoadingMore)
        #expect(repository.calls.count == 1)
    }

    @Test
    func loadMore_failure_keepsTheListAndCanBeRetried() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["1"], totalPages: 2)))

        await send(.loadMore, to: viewModel, answering: .failure(AppError.server))

        #expect(viewModel.state.patients.map(\.id) == ["1"])
        #expect(viewModel.state.error != nil)
        #expect(!viewModel.state.isLoadingMore)

        await send(.loadMore, to: viewModel, answering: .success(page(["2"], page: 2, totalPages: 2)))

        #expect(repository.calls.map(\.page) == [1, 2, 2])
        #expect(viewModel.state.error == nil)
    }

    @Test
    func loadMore_whileASearchIsWaiting_doesNotCancelIt() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["1"], totalPages: 2)))
        viewModel.onIntent(.searchChanged("ana"))
        let search = viewModel.loadTask

        viewModel.onIntent(.loadMore)

        #expect(viewModel.loadTask == search)
        #expect(search?.isCancelled == false)
        await eventually { sleeper.durations.count == 1 }
        sleeper.wakeAll()
        await eventually { repository.calls.count == 2 }
        repository.answer(1, with: .success(page(["2"])))
        await search?.value
    }

    @Test
    func refresh_failure_keepsCurrentList() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["1", "2"], allTotal: 2, totalPages: 2)))

        await send(.refresh, to: viewModel, answering: .failure(AppError.network))

        #expect(repository.calls.last?.page == 1)
        #expect(viewModel.state.patients.map(\.id) == ["1", "2"])
        #expect(viewModel.state.allTotal == 2)
        #expect(viewModel.state.canLoadMore)
        #expect(viewModel.state.error != nil)
        #expect(!viewModel.state.isLoading)
    }

    @Test
    func load_withPatientsOnScreen_doesNothing_evenAfterAFailedRefresh() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["1"])))
        await send(.refresh, to: viewModel, answering: .failure(AppError.network))
        let task = viewModel.loadTask

        viewModel.onIntent(.load)

        #expect(viewModel.loadTask == task)
        #expect(!viewModel.state.isLoading)
        #expect(viewModel.state.error != nil)
    }

    @Test
    func loadMore_duplicateOnlyPage_continuesWithTheNextOne() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["1"], totalPages: 3)))

        viewModel.onIntent(.loadMore)
        await eventually { repository.calls.count == 2 }
        repository.answer(1, with: .success(page(["1"], page: 2, totalPages: 3)))
        await eventually { repository.calls.count == 3 }
        #expect(viewModel.state.isLoadingMore)
        repository.answer(2, with: .success(page(["2"], page: 3, totalPages: 3)))
        await viewModel.loadTask?.value

        #expect(repository.calls.map(\.page) == [1, 2, 3])
        #expect(viewModel.state.patients.map(\.id) == ["1", "2"])
        #expect(!viewModel.state.isLoadingMore)
        #expect(!viewModel.state.canLoadMore)
    }

    @Test
    func twoQuickTaps_pushOneDetail() {
        var path: [PatientRoute] = []

        PatientListScreen.push(.detail(id: "p1", hasUrgentAppointment: false), onto: &path)
        PatientListScreen.push(.detail(id: "p2", hasUrgentAppointment: true), onto: &path)

        #expect(path == [.detail(id: "p1", hasUrgentAppointment: false)])
    }

    @Test
    func list_showsSkeletonOnFirstLoad() async {
        let viewModel = makeViewModel()

        viewModel.onIntent(.load)
        #expect(viewModel.state.showSkeleton)
        await eventually { repository.calls.count == 1 }
        repository.answer(0, with: .success(page(["1"])))
        await viewModel.loadTask?.value

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.patients.map(\.id) == ["1"])
    }

    @Test
    func list_showsSkeletonWhenSearchChanges() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["1"])))

        viewModel.onIntent(.searchChanged("ana"))
        #expect(viewModel.state.showSkeleton)
        await eventually { sleeper.durations.count == 1 }
        sleeper.wakeAll()
        await eventually { repository.calls.count == 2 }
        repository.answer(1, with: .success(page(["2"])))
        await viewModel.loadTask?.value

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.search == "ana")
        #expect(viewModel.state.patients.map(\.id) == ["2"])
    }

    @Test
    func list_showsSkeletonWhenFilterChanges() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["1"])))

        viewModel.onIntent(.filterSelected(.urgent))
        #expect(viewModel.state.showSkeleton)
        await eventually { repository.calls.count == 2 }
        repository.answer(1, with: .success(page(["9"])))
        await viewModel.loadTask?.value

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.filter == .urgent)
        #expect(viewModel.state.patients.map(\.id) == ["9"])
    }

    @Test
    func list_hidesSkeletonWhenRefreshStarts() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["1", "2"])))

        viewModel.onIntent(.refresh)
        #expect(viewModel.state.isLoading)
        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.patients.map(\.id) == ["1", "2"])
        await eventually { repository.calls.count == 2 }
        repository.answer(1, with: .success(page(["1", "2", "3"])))
        await viewModel.loadTask?.value

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.patients.map(\.id) == ["1", "2", "3"])
    }

    @Test
    func list_hidesSkeletonWhenLoadMoreStarts() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["1"], totalPages: 2)))

        viewModel.onIntent(.loadMore)
        #expect(viewModel.state.isLoadingMore)
        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.patients.map(\.id) == ["1"])
        await eventually { repository.calls.count == 2 }
        repository.answer(1, with: .success(page(["2"], page: 2, totalPages: 2)))
        await viewModel.loadTask?.value

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.patients.map(\.id) == ["1", "2"])
    }

    @Test
    func list_hidesSkeletonOnSearchFailure() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["1"])))

        viewModel.onIntent(.searchChanged("zz"))
        #expect(viewModel.state.showSkeleton)
        await eventually { sleeper.durations.count == 1 }
        sleeper.wakeAll()
        await eventually { repository.calls.count == 2 }
        repository.answer(1, with: .failure(AppError.server))
        await viewModel.loadTask?.value

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.patients.isEmpty)
        #expect(viewModel.state.error != nil)
    }

    @Test
    func list_hidesSkeletonOnRefreshFailure() async {
        let viewModel = makeViewModel()
        await send(.load, to: viewModel, answering: .success(page(["1", "2"])))

        await send(.refresh, to: viewModel, answering: .failure(AppError.network))

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.patients.map(\.id) == ["1", "2"])
        #expect(viewModel.state.error == "Sin conexión. Revisa tu internet e inténtalo de nuevo.")
    }

    @Test
    func clicks_emitNavigationEffects() {
        let viewModel = makeViewModel()

        viewModel.onIntent(.patientClicked("p1"))
        viewModel.onIntent(.createClicked)

        #expect(viewModel.consumeEffects() == [.openDetail("p1"), .openCreate])
    }

    /// Signing out removes the screen, which owns the view model and with it the patient data.
    @Test
    func signOut_releasesTheListData_evenWithARequestInFlight() async {
        var viewModel: PatientListViewModel? = makeViewModel()
        viewModel?.onIntent(.load)
        let task = viewModel?.loadTask
        await eventually { repository.calls.count == 1 }
        weak let released = viewModel

        viewModel = nil

        #expect(released == nil)
        repository.answer(0, with: .success(page(["1"])))
        await task?.value
    }

    private func page(_ ids: [String], allTotal: Int = 1, page: Int = 1, totalPages: Int = 1) -> PatientPage {
        PatientPage(
            items: ids.map {
                Patient(
                    id: $0, fullName: "Paciente \($0)", phone: "900000000", email: nil, birthDate: nil,
                    documentId: nil, administrativeNotes: nil, isUrgent: false, hasUrgentAppointment: false
                )
            },
            total: ids.count,
            allTotal: allTotal,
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
    let filter: PatientFilter
    let page: Int
}

/// Each request stays open until the test answers it, in any order. It ignores cancellation on purpose.
@MainActor
private final class ControlledPatientRepository: PatientRepository {
    private(set) var calls: [ListCall] = []
    private var pending: [Int: CheckedContinuation<PatientPage, Error>] = [:]

    func list(search: String, filter: PatientFilter, page: Int) async throws -> PatientPage {
        try await withCheckedThrowingContinuation { continuation in
            pending[calls.count] = continuation
            calls.append(ListCall(search: search, filter: filter, page: page))
        }
    }

    func answer(_ index: Int, with result: Result<PatientPage, Error>) {
        pending.removeValue(forKey: index)?.resume(with: result)
    }

    func detail(id: String) async throws -> Patient { throw AppError.server }
    func create(_ input: PatientInput) async throws -> Patient { throw AppError.server }
    func update(id: String, _ input: PatientInput) async throws -> Patient { throw AppError.server }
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
