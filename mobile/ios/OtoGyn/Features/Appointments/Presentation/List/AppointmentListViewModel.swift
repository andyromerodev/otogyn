@MainActor
final class AppointmentListViewModel: MviViewModel<AppointmentListState, AppointmentListIntent, AppointmentListEffect> {
    typealias Sleep = @Sendable (Duration) async throws -> Void

    private static let searchDelay = Duration.milliseconds(300)

    /// What the list on screen answers.
    private struct LoadedList {
        let search: String
        let filter: AppointmentFilter
        let page: Int
        let totalPages: Int
    }

    private let listAppointments: ListAppointmentsUseCase
    private let sleep: Sleep
    private var loaded: LoadedList?
    private(set) var loadTask: Task<Void, Never>?

    init(listAppointments: ListAppointmentsUseCase, sleep: @escaping Sleep = { try await Task.sleep(for: $0) }) {
        self.listAppointments = listAppointments
        self.sleep = sleep
        super.init(initialState: AppointmentListState())
    }

    override func onIntent(_ intent: AppointmentListIntent) {
        switch intent {
        case .load:
            // First load and retry only: with appointments on screen it does nothing.
            guard !isBusy, state.appointments.isEmpty, loaded == nil || state.error != nil else { return }
            loadFirstPage()
        case .refresh:
            loadFirstPage(showSkeleton: false, showRefreshIndicator: true)
        case .appointmentChanged:
            // Loaded or in flight: cancel the pending load and reload the current query silently.
            guard loaded != nil || isBusy else { return }
            loadFirstPage(showSkeleton: false, showRefreshIndicator: false)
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
        case let .appointmentClicked(id):
            sendEffect(.openDetail(id))
        case .createClicked:
            sendEffect(.openCreate)
        }
    }

    private var isBusy: Bool {
        state.isLoading || state.isLoadingMore
    }

    private func loadFirstPage(
        after delay: Duration? = nil,
        showSkeleton: Bool = true,
        showRefreshIndicator: Bool = false
    ) {
        setState {
            $0.isLoading = true
            $0.isRefreshing = showRefreshIndicator
            $0.isLoadingMore = false
            $0.showSkeleton = showSkeleton
            $0.error = nil
        }
        fetch(page: 1, after: delay)
    }

    /// Cancels the previous load. The view model is not retained while waiting, so signing out
    /// releases it, and the appointments with it, even with a request in flight.
    private func fetch(page: Int, after delay: Duration? = nil) {
        loadTask?.cancel()
        let search = state.search
        let filter = state.filter
        loadTask = Task { [weak self, listAppointments, sleep] in
            do {
                if let delay {
                    try await sleep(delay)
                }
                let result = try await listAppointments(
                    AppointmentQuery(search: search, filter: filter, page: page)
                )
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

    private func show(_ result: AppointmentPage, for list: LoadedList) {
        loaded = list
        let kept = list.page == 1 ? [] : state.appointments
        var ids = Set(kept.map(\.id))
        let added = result.items.filter { ids.insert($0.id).inserted }
        setState {
            $0.appointments = kept + added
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
            $0.isRefreshing = false
            $0.isLoadingMore = false
            $0.showSkeleton = false
        }
    }

    /// The list stays only if it answers the same search and filter that just failed.
    private func fail(_ error: Error, search: String, filter: AppointmentFilter) {
        let kept = loaded.flatMap { $0.search == search && $0.filter == filter ? $0 : nil }
        loaded = kept
        setState {
            if let kept {
                $0.canLoadMore = kept.page < kept.totalPages
            } else {
                $0.appointments = []
                $0.canLoadMore = false
            }
            $0.isLoading = false
            $0.isRefreshing = false
            $0.isLoadingMore = false
            $0.showSkeleton = false
            $0.error = AppointmentErrorMessage.of(error)
        }
    }
}
