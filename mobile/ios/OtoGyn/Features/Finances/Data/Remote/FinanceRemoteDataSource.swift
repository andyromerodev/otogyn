import Foundation

protocol FinanceRemoteDataSource: Sendable {
    func summary() async throws -> FinanceSummaryDto
    func payments(from: String, to: String, page: Int) async throws -> PaymentPageDto
    func expenses(from: String, to: String, page: Int) async throws -> ExpensePageDto
    func createPayment(_ request: PaymentRequestDto) async throws
}

struct FinanceRemoteDataSourceImpl: FinanceRemoteDataSource {
    private static let pageSize = 50

    private let apiClient: ApiClient

    init(apiClient: ApiClient) {
        self.apiClient = apiClient
    }

    func summary() async throws -> FinanceSummaryDto {
        try await send(ApiRequest(method: .get, path: "/api/finances/summary"))
    }

    func payments(from: String, to: String, page: Int) async throws -> PaymentPageDto {
        try await send(
            ApiRequest(
                method: .get,
                path: "/api/payments",
                query: [
                    "paidAtFrom": from,
                    "paidAtTo": to,
                    "page": String(page),
                    "pageSize": String(Self.pageSize),
                ]
            )
        )
    }

    func expenses(from: String, to: String, page: Int) async throws -> ExpensePageDto {
        try await send(
            ApiRequest(
                method: .get,
                path: "/api/expenses",
                query: [
                    "expenseDateFrom": from,
                    "expenseDateTo": to,
                    "page": String(page),
                    "pageSize": String(Self.pageSize),
                ]
            )
        )
    }

    func createPayment(_ request: PaymentRequestDto) async throws {
        _ = try await apiClient.send(
            ApiRequest(method: .post, path: "/api/payments", body: try JSONEncoder().encode(request))
        )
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
