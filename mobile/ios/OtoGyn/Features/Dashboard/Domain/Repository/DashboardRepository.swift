protocol DashboardRepository: Sendable {
    func load() async throws -> DashboardData
}
