import Foundation

protocol AppointmentRemoteDataSource: Sendable {
    func list(query: AppointmentQuery) async throws -> AppointmentPageDto
    func detail(id: String) async throws -> AppointmentDetailDto
    func changeStatus(id: String, status: AppointmentStatus) async throws
    func cancel(id: String) async throws
    func listPatients(search: String) async throws -> [PatientOptionDto]
    func listServices(search: String) async throws -> [ServiceDto]
    func availableSlots(serviceId: String, date: String, excludeId: String?) async throws -> [SlotDto]
    func create(_ request: AppointmentRequestDto) async throws
    func update(id: String, _ request: AppointmentRequestDto) async throws
}

struct AppointmentRemoteDataSourceImpl: AppointmentRemoteDataSource {
    private static let path = "/api/appointments"
    private static let pageSize = 20

    private let apiClient: ApiClient

    init(apiClient: ApiClient) {
        self.apiClient = apiClient
    }

    func list(query: AppointmentQuery) async throws -> AppointmentPageDto {
        try await send(
            ApiRequest(
                method: .get,
                path: Self.path,
                query: [
                    "search": query.search,
                    "filter": filterValue(query.filter),
                    "page": String(query.page),
                    "pageSize": String(Self.pageSize),
                ]
            )
        )
    }

    func detail(id: String) async throws -> AppointmentDetailDto {
        try await send(ApiRequest(method: .get, path: "\(Self.path)/\(id)"))
    }

    func changeStatus(id: String, status: AppointmentStatus) async throws {
        _ = try await apiClient.send(
            ApiRequest(
                method: .post,
                path: "\(Self.path)/\(id)/status",
                body: try JSONEncoder().encode(ChangeStatusRequestDto(status: statusValue(status)))
            )
        )
    }

    func cancel(id: String) async throws {
        _ = try await apiClient.send(ApiRequest(method: .post, path: "\(Self.path)/\(id)/cancel"))
    }

    func listPatients(search: String) async throws -> [PatientOptionDto] {
        try await send(
            ApiRequest(method: .get, path: "\(Self.path)/patients", query: ["search": search])
        )
    }

    func listServices(search: String) async throws -> [ServiceDto] {
        try await send(
            ApiRequest(method: .get, path: "/api/services", query: ["search": search])
        )
    }

    func availableSlots(serviceId: String, date: String, excludeId: String?) async throws -> [SlotDto] {
        var query = ["serviceId": serviceId, "date": date]
        if let excludeId {
            query["excludeAppointmentId"] = excludeId
        }
        return try await send(
            ApiRequest(method: .get, path: "\(Self.path)/available-slots", query: query)
        )
    }

    func create(_ request: AppointmentRequestDto) async throws {
        _ = try await apiClient.send(
            ApiRequest(method: .post, path: Self.path, body: try JSONEncoder().encode(request))
        )
    }

    func update(id: String, _ request: AppointmentRequestDto) async throws {
        _ = try await apiClient.send(
            ApiRequest(method: .patch, path: "\(Self.path)/\(id)", body: try JSONEncoder().encode(request))
        )
    }

    private func filterValue(_ filter: AppointmentFilter) -> String {
        switch filter {
        case .all: "all"
        case .today: "today"
        case .currentWeek: "current_week"
        case .lastWeek: "last_week"
        case .currentMonth: "current_month"
        case .lastMonth: "last_month"
        }
    }

    private func statusValue(_ status: AppointmentStatus) -> String {
        switch status {
        case .scheduled: "scheduled"
        case .confirmed: "confirmed"
        case .checkedIn: "checked_in"
        case .inProgress: "in_progress"
        case .completed: "completed"
        case .cancelled: "cancelled"
        case .noShow: "no_show"
        case .unknown: "unknown"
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
