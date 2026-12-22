struct GetDashboardUseCase: Sendable {
    private let repository: DashboardRepository

    init(repository: DashboardRepository) {
        self.repository = repository
    }

    func callAsFunction() async throws -> DashboardData {
        try await repository.load()
    }
}
