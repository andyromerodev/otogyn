struct DashboardRepositoryImpl: DashboardRepository {
    private let remoteDataSource: DashboardRemoteDataSource

    init(remoteDataSource: DashboardRemoteDataSource) {
        self.remoteDataSource = remoteDataSource
    }

    func load() async throws -> DashboardData {
        async let summary = remoteDataSource.summary()
        async let appointments = remoteDataSource.todayAppointments()
        let loadedSummary = try await summary
        let loadedAppointments = try await appointments
        return DashboardData(
            summary: DashboardMapper.toDomain(loadedSummary),
            appointments: loadedAppointments.map(DashboardMapper.toDomain)
        )
    }
}
