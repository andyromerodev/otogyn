@MainActor
final class DashboardViewModel: MviViewModel<DashboardState, DashboardIntent, DashboardEffect> {
    private let getDashboard: GetDashboardUseCase
    private(set) var loadTask: Task<Void, Never>?

    init(getDashboard: GetDashboardUseCase) {
        self.getDashboard = getDashboard
        super.init(initialState: DashboardState())
    }

    override func onIntent(_ intent: DashboardIntent) {
        switch intent {
        case .load:
            // First load and retry: does nothing while loading or with content on screen.
            guard !state.isLoading, state.summary == nil else { return }
            loadDashboard(showSkeleton: true)
        case .refresh:
            loadDashboard(showSkeleton: false, showRefreshIndicator: true)
        case .tabShown, .foregrounded:
            refreshInBackground()
        case .appointmentChanged:
            // A change must also cancel an in-flight load, whose answer would be stale.
            loadDashboard(showSkeleton: false, showRefreshIndicator: false)
        case let .appointmentClicked(id):
            sendEffect(.openDetail(id))
        case .allAppointmentsClicked:
            sendEffect(.openAppointments)
        case .newAppointmentClicked:
            sendEffect(.openCreate)
        }
    }

    /// Silent refresh when content is on screen; a coalesced load never repeats a running one.
    private func refreshInBackground() {
        guard !state.isLoading else { return }
        loadDashboard(showSkeleton: state.summary == nil, showRefreshIndicator: false)
    }

    /// Cancels the previous load. The view model is not retained while waiting, so signing out
    /// releases it, and the dashboard data with it, even with a request in flight.
    private func loadDashboard(showSkeleton: Bool, showRefreshIndicator: Bool = false) {
        loadTask?.cancel()
        setState {
            $0.isLoading = true
            $0.isRefreshing = showRefreshIndicator
            $0.showSkeleton = showSkeleton
            $0.error = nil
        }
        loadTask = Task { [weak self, getDashboard] in
            do {
                let data = try await getDashboard()
                guard !Task.isCancelled else { return }
                self?.show(data)
            } catch {
                guard !Task.isCancelled else { return }
                self?.fail(error)
            }
        }
    }

    private func show(_ data: DashboardData) {
        setState {
            $0.summary = data.summary
            $0.appointments = data.appointments
            $0.isLoading = false
            $0.isRefreshing = false
            $0.showSkeleton = false
            $0.error = nil
        }
    }

    private func fail(_ error: Error) {
        setState {
            $0.isLoading = false
            $0.isRefreshing = false
            $0.showSkeleton = false
            $0.error = DashboardErrorMessage.of(error)
        }
    }
}
