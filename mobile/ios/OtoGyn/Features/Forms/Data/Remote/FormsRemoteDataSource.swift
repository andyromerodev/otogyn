import Foundation

protocol FormsRemoteDataSource: Sendable {
    func preEvaluations(search: String, filter: String, page: Int) async throws -> FormsPageDto<PreEvaluationDto>
    func preEvaluation(id: String) async throws -> PreEvaluationDto
    func deletePreEvaluation(id: String) async throws
    func linkPreEvaluation(id: String, _ request: LinkPreEvaluationRequestDto) async throws -> PreEvaluationDto
    func createPatient(fromPreEvaluation id: String) async throws -> PreEvaluationCreatedPatientDto
    func attachment(formId: String, key: String) async throws -> AttachmentDto
    func presurgicalForms(search: String, filter: String, page: Int) async throws -> FormsPageDto<PresurgicalDto>
    func presurgicalForm(id: String) async throws -> PresurgicalDto
    func reviewPresurgicalForm(id: String) async throws
}

struct FormsRemoteDataSourceImpl: FormsRemoteDataSource {
    private static let pageSize = 10
    private static let preEvaluationPath = "/api/pre-evaluation-forms"
    private static let presurgicalPath = "/api/presurgical-forms"

    private let apiClient: ApiClient

    init(apiClient: ApiClient) {
        self.apiClient = apiClient
    }

    func preEvaluations(search: String, filter: String, page: Int) async throws -> FormsPageDto<PreEvaluationDto> {
        try await send(listRequest(Self.preEvaluationPath, search: search, filter: filter, page: page))
    }

    func preEvaluation(id: String) async throws -> PreEvaluationDto {
        try await send(ApiRequest(method: .get, path: "\(Self.preEvaluationPath)/\(id)"))
    }

    func deletePreEvaluation(id: String) async throws {
        _ = try await apiClient.send(ApiRequest(method: .delete, path: "\(Self.preEvaluationPath)/\(id)"))
    }

    func linkPreEvaluation(id: String, _ request: LinkPreEvaluationRequestDto) async throws -> PreEvaluationDto {
        try await send(ApiRequest(
            method: .post,
            path: "\(Self.preEvaluationPath)/\(id)/link",
            body: try JSONEncoder().encode(request)
        ))
    }

    func createPatient(fromPreEvaluation id: String) async throws -> PreEvaluationCreatedPatientDto {
        try await send(ApiRequest(method: .post, path: "\(Self.preEvaluationPath)/\(id)/create-patient"))
    }

    func attachment(formId: String, key: String) async throws -> AttachmentDto {
        let response = try await apiClient.send(
            ApiRequest(method: .get, path: "\(Self.preEvaluationPath)/\(formId)/attachments/\(key)")
        )
        return AttachmentDto(data: response.body, contentType: response.headers["content-type"] ?? "")
    }

    func presurgicalForms(search: String, filter: String, page: Int) async throws -> FormsPageDto<PresurgicalDto> {
        try await send(listRequest(Self.presurgicalPath, search: search, filter: filter, page: page))
    }

    func presurgicalForm(id: String) async throws -> PresurgicalDto {
        try await send(ApiRequest(method: .get, path: "\(Self.presurgicalPath)/\(id)"))
    }

    func reviewPresurgicalForm(id: String) async throws {
        _ = try await apiClient.send(ApiRequest(method: .post, path: "\(Self.presurgicalPath)/\(id)/review"))
    }

    private func listRequest(_ path: String, search: String, filter: String, page: Int) -> ApiRequest {
        var query = ["filter": filter, "page": String(page), "pageSize": String(Self.pageSize)]
        if !search.isEmpty {
            query["search"] = search
        }
        return ApiRequest(method: .get, path: path, query: query)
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
