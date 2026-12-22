import Foundation

protocol PatientRemoteDataSource: Sendable {
    func list(search: String, filter: PatientFilter, page: Int) async throws -> PatientPageDto
    func detail(id: String) async throws -> PatientDto
    func create(_ request: PatientRequestDto) async throws -> PatientDto
    func update(id: String, _ request: PatientRequestDto) async throws -> PatientDto
}

struct PatientRemoteDataSourceImpl: PatientRemoteDataSource {
    private static let path = "/api/patients"
    private static let pageSize = 20

    private let apiClient: ApiClient

    init(apiClient: ApiClient) {
        self.apiClient = apiClient
    }

    func list(search: String, filter: PatientFilter, page: Int) async throws -> PatientPageDto {
        try await send(
            ApiRequest(
                method: .get,
                path: Self.path,
                query: [
                    "search": search,
                    "filter": queryValue(filter),
                    "page": String(page),
                    "pageSize": String(Self.pageSize),
                ]
            )
        )
    }

    func detail(id: String) async throws -> PatientDto {
        try await send(ApiRequest(method: .get, path: "\(Self.path)/\(id)"))
    }

    func create(_ request: PatientRequestDto) async throws -> PatientDto {
        try await send(
            ApiRequest(method: .post, path: Self.path, body: try JSONEncoder().encode(request))
        )
    }

    func update(id: String, _ request: PatientRequestDto) async throws -> PatientDto {
        try await send(
            ApiRequest(method: .patch, path: "\(Self.path)/\(id)", body: try JSONEncoder().encode(request))
        )
    }

    private func queryValue(_ filter: PatientFilter) -> String {
        switch filter {
        case .all: "all"
        case .today: "today"
        case .urgent: "urgent"
        case .followUp: "follow_up"
        }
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
