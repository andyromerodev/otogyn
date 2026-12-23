@MainActor
final class PatientListViewModel: MviViewModel<PatientListState, PatientListIntent, PatientListEffect> {
    typealias Sleep = @Sendable (Duration) async throws -> Void

    private static let searchDelay = Duration.milliseconds(300)
    private static let networkMessage = "Sin conexión. Revisa tu internet e inténtalo de nuevo."
    private static let serverMessage = "Ocurrió un error en el servidor. Inténtalo de nuevo."

    /// What the list on screen answers.
    private struct LoadedList {
        let search: String
        let filter: PatientFilter
        let page: Int
        let totalPages: Int
    }

    private let listPatients: ListPatientsUseCase
    private let sleep: Sleep
    private var loaded: LoadedList?
    private(set) var loadTask: Task<Void, Never>?

    init(listPatients: ListPatientsUseCase, sleep: @escaping Sleep = { try await Task.sleep(for: $0) }) {
        self.listPatients = listPatients
        self.sleep = sleep
        super.init(initialState: PatientListState())
    }

    override func onIntent(_ intent: PatientListIntent) {
        switch intent {
        case .load:
            // First load and retry only: with patients on screen it does nothing.
            guard !isBusy, state.patients.isEmpty, loaded == nil || state.error != nil else { return }
            loadFirstPage()
        case .refresh:
            loadFirstPage(showSkeleton: false)
        case let .searchChanged(search):
            guard search != state.search else { return }
            setState {
                $0.search = search
                $0.canLoadMore = false
            }
            loadFirstPage(after: Self.searchDelay)
        case let .filterSelected(filter):
            guard filter != state.filter else { return }
            setState {
                $0.filter = filter
                $0.canLoadMore = false
            }
            loadFirstPage()
        case .loadMore:
            guard state.canLoadMore, !isBusy, let loaded else { return }
            setState {
                $0.isLoadingMore = true
                $0.error = nil
            }
            fetch(page: loaded.page + 1)
        case let .patientClicked(id):
            sendEffect(.openDetail(id))
        case .createClicked:
            sendEffect(.openCreate)
        }
    }

    private var isBusy: Bool {
        state.isLoading || state.isLoadingMore
    }

    private func loadFirstPage(after delay: Duration? = nil, showSkeleton: Bool = true) {
        setState {
            $0.isLoading = true
            $0.isLoadingMore = false
            $0.showSkeleton = showSkeleton
            $0.error = nil
        }
        fetch(page: 1, after: delay)
    }

    /// Cancels the previous load. The view model is not retained while waiting, so signing out
    /// releases it, and the patients with it, even with a request in flight.
    private func fetch(page: Int, after delay: Duration? = nil) {
        loadTask?.cancel()
        let search = state.search
        let filter = state.filter
        loadTask = Task { [weak self, listPatients, sleep] in
            do {
                if let delay {
                    try await sleep(delay)
                }
                let result = try await listPatients(search: search, filter: filter, page: page)
                // A newer load owns the state now.
                guard !Task.isCancelled else { return }
                self?.show(result, for: LoadedList(
                    search: search, filter: filter, page: page, totalPages: result.totalPages
                ))
            } catch {
                guard !Task.isCancelled else { return }
                self?.fail(error, search: search, filter: filter)
            }
        }
    }

    private func show(_ result: PatientPage, for list: LoadedList) {
        loaded = list
        let kept = list.page == 1 ? [] : state.patients
        var ids = Set(kept.map(\.id))
        let added = result.items.filter { ids.insert($0.id).inserted }
        setState {
            $0.patients = kept + added
            $0.allTotal = result.allTotal
        }
        // A page with nothing new would leave the spinner on screen with nobody to ask for the next one.
        if list.page > 1, added.isEmpty, list.page < list.totalPages {
            fetch(page: list.page + 1)
            return
        }
        setState {
            $0.canLoadMore = list.page < list.totalPages
            $0.isLoading = false
            $0.isLoadingMore = false
            $0.showSkeleton = false
        }
    }

    /// The list stays only if it answers the same search and filter that just failed.
    private func fail(_ error: Error, search: String, filter: PatientFilter) {
        let kept = loaded.flatMap { $0.search == search && $0.filter == filter ? $0 : nil }
        loaded = kept
        setState {
            if let kept {
                $0.canLoadMore = kept.page < kept.totalPages
            } else {
                $0.patients = []
                $0.canLoadMore = false
            }
            $0.isLoading = false
            $0.isLoadingMore = false
            $0.showSkeleton = false
            $0.error = (error as? AppError) == .network ? Self.networkMessage : Self.serverMessage
        }
    }
}
