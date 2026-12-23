import Foundation

protocol DashboardRemoteDataSource: Sendable {
    func summary() async throws -> DashboardSummaryDto
    func todayAppointments() async throws -> [TodayAppointmentDto]
}

struct DashboardRemoteDataSourceImpl: DashboardRemoteDataSource {
    private static let summaryPath = "/api/dashboard/summary"
    private static let todayPath = "/api/appointments/today"

    private let apiClient: ApiClient

    init(apiClient: ApiClient) {
        self.apiClient = apiClient
    }

    func summary() async throws -> DashboardSummaryDto {
        try await send(ApiRequest(method: .get, path: Self.summaryPath))
    }

    func todayAppointments() async throws -> [TodayAppointmentDto] {
        try await send(ApiRequest(method: .get, path: Self.todayPath))
    }

    private func send<Body: Decodable>(_ request: ApiRequest) async throws -> Body {
        let response = try await apiClient.send(request)
        do {
            return try JSONDecoder().decode(Body.self, from: response.body)
        } catch {
            throw AppError.server
        }
    }
}
