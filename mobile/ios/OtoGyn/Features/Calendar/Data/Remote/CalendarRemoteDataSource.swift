import Foundation

protocol CalendarRemoteDataSource: Sendable {
    func month(date: String) async throws -> CalendarMonthDto
    func day(date: String) async throws -> CalendarDayDto
}

struct CalendarRemoteDataSourceImpl: CalendarRemoteDataSource {
    private static let monthPath = "/api/calendar/month"
    private static let dayPath = "/api/calendar/day"

    private let apiClient: ApiClient

    init(apiClient: ApiClient) {
        self.apiClient = apiClient
    }

    func month(date: String) async throws -> CalendarMonthDto {
        try await send(ApiRequest(method: .get, path: Self.monthPath, query: ["date": date]))
    }

    func day(date: String) async throws -> CalendarDayDto {
        try await send(ApiRequest(method: .get, path: Self.dayPath, query: ["date": date]))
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
