@MainActor
struct DashboardContainer {
    let getDashboard: GetDashboardUseCase

    init(apiClient: ApiClient) {
        let repository = DashboardRepositoryImpl(
            remoteDataSource: DashboardRemoteDataSourceImpl(apiClient: apiClient)
        )
        getDashboard = GetDashboardUseCase(repository: repository)
    }

    func makeDashboardViewModel() -> DashboardViewModel {
        DashboardViewModel(getDashboard: getDashboard)
    }
}
