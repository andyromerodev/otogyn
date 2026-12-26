import Foundation
import Testing

@testable import OtoGyn

@Suite(.serialized)
struct FormsRemoteDataSourceTest {
    private let repository: FormsRepositoryImpl

    private static let preEvaluation = """
    {"id":"f1","patientId":null,"fullName":"Ana Prueba","phone":"999","attachmentKeys":["k.pdf"],
    "understandsVirtualConditions":false,"mainReasons":[],"associatedSymptoms":[],"aggravatingFactors":[],
    "status":"pending_review","createdAt":"2026-12-01T05:00:00.000Z"}
    """

    init() {
        FormsStubURLProtocol.reset()
        let configuration = ApiClient.defaultConfiguration()
        configuration.protocolClasses = [FormsStubURLProtocol.self]
        let apiClient = ApiClient(
            baseUrl: "https://forms.test",
            tokenStorage: FormsTokenStorage(),
            onSessionExpired: {},
            configuration: configuration
        )
        repository = FormsRepositoryImpl(remoteDataSource: FormsRemoteDataSourceImpl(apiClient: apiClient))
    }

    private var sent: [String] {
        FormsStubURLProtocol.requests.map { "\($0.httpMethod ?? "") \($0.url?.path() ?? "")" }
    }

    private func query(_ request: URLRequest) -> [String: String] {
        let items = URLComponents(url: request.url!, resolvingAgainstBaseURL: false)?.queryItems ?? []
        return Dictionary(uniqueKeysWithValues: items.map { ($0.name, $0.value ?? "") })
    }

    @Test
    func preEvaluations_sendSearchFilterAndPage() async throws {
        FormsStubURLProtocol.responder = { _ in
            (200, #"{"items":[\#(Self.preEvaluation)],"total":1,"allTotal":4,"page":2,"pageSize":10,"totalPages":2}"#, [:])
        }

        let page = try await repository.preEvaluations(search: "ana", filter: .pendingReview, page: 2)

        #expect(sent == ["GET /api/pre-evaluation-forms"])
        #expect(query(FormsStubURLProtocol.requests[0]) == [
            "search": "ana", "filter": "pending_review", "page": "2", "pageSize": "10",
        ])
        #expect(page.allTotal == 4)
        #expect(page.totalPages == 2)
        #expect(page.items.first?.understandsVirtualConditions == false)
    }

    @Test
    func detail_delete_link_andCreatePatient_useTheirRoutes() async throws {
        FormsStubURLProtocol.responder = { request in
            let path = request.url!.path()
            if path.hasSuffix("create-patient") {
                return (200, #"{"patient":{"id":"p9","fullName":"Ana Prueba"},"form":\#(Self.preEvaluation)}"#, [:])
            }
            return (200, request.httpMethod == "DELETE" ? #"{"success":true}"# : Self.preEvaluation, [:])
        }

        _ = try await repository.preEvaluation(id: "f1")
        try await repository.deletePreEvaluation(id: "f1")
        _ = try await repository.linkPreEvaluation(id: "f1", patientId: "p1")
        let created = try await repository.createPatient(fromPreEvaluation: "f1")

        #expect(sent == [
            "GET /api/pre-evaluation-forms/f1",
            "DELETE /api/pre-evaluation-forms/f1",
            "POST /api/pre-evaluation-forms/f1/link",
            "POST /api/pre-evaluation-forms/f1/create-patient",
        ])
        let body = try #require(
            try JSONSerialization.jsonObject(with: FormsStubURLProtocol.bodies[2]) as? [String: String]
        )
        #expect(body == ["patientId": "p1"])
        #expect(created.patientName == "Ana Prueba")
    }

    @Test
    func attachment_readsBytesAndContentType() async throws {
        FormsStubURLProtocol.responder = { _ in (200, "PDF", ["Content-Type": "application/pdf"]) }

        let attachment = try await repository.attachment(formId: "f1", key: "k.pdf")

        #expect(sent == ["GET /api/pre-evaluation-forms/f1/attachments/k.pdf"])
        #expect(attachment.kind == .pdf)
        #expect(attachment.data == Data("PDF".utf8))
    }

    @Test
    func presurgical_listDetailAndReview_useTheirRoutes() async throws {
        FormsStubURLProtocol.responder = { request in
            request.url!.path() == "/api/presurgical-forms"
                ? (200, #"{"items":[],"total":0,"allTotal":0,"page":1,"pageSize":10,"totalPages":1}"#, [:])
                : (200, FormsFixtures.presurgical, [:])
        }

        _ = try await repository.presurgicalForms(search: "", filter: .all, page: 1)
        let form = try await repository.presurgicalForm(id: "s1")
        try await repository.reviewPresurgicalForm(id: "s1")

        #expect(sent == [
            "GET /api/presurgical-forms",
            "GET /api/presurgical-forms/s1",
            "POST /api/presurgical-forms/s1/review",
        ])
        #expect(form.answers.symptoms.chestPain == "yes")
    }

    @Test
    func unreadableBody_isAServerError() async {
        FormsStubURLProtocol.responder = { _ in (200, "nope", [:]) }

        await #expect(throws: AppError.server) {
            try await repository.preEvaluation(id: "f1")
        }
    }
}

enum FormsFixtures {
    static let presurgical = """
    {"id":"s1","patientId":null,"fullName":"Luis Prueba","documentId":"00000000","birthDate":null,
    "phone":"999","email":null,"proposedProcedure":"Septoplastia","weightKg":70,"heightCm":170,
    "answers":{"symptoms":{"feverOrInfection":"no","chestPain":"yes","details":null},
    "conditions":["asthma"],"history":{"surgeries":[{"procedure":"Amígdalas","anesthesiaType":null,
    "complications":null}]},"allergies":{"items":[]},"risks":{},"medications":{"items":[],"flags":[]},
    "substances":{},"recovery":{}},
    "declarantName":"Luis Prueba","declarantDocumentId":"00000000",
    "consentAcceptedAt":"2026-12-01T05:00:00.000Z","consentTextVersion":"v1",
    "status":"pending_review","createdAt":"2026-12-01T05:00:00.000Z"}
    """
}

private final class FormsTokenStorage: TokenStorage, @unchecked Sendable {
    func read() -> String? { "token" }
    func save(_ token: String) {}
    func clear() {}
    func clear(ifEquals token: String) -> Bool { false }
}

private final class FormsStubURLProtocol: URLProtocol {
    nonisolated(unsafe) static var responder: (URLRequest) -> (Int, String, [String: String]) = { _ in (200, "{}", [:]) }
    nonisolated(unsafe) static var requests: [URLRequest] = []
    nonisolated(unsafe) static var bodies: [Data] = []

    static func reset() {
        requests = []
        bodies = []
    }

    override class func canInit(with request: URLRequest) -> Bool { true }
    override class func canonicalRequest(for request: URLRequest) -> URLRequest { request }
    override func stopLoading() {}

    override func startLoading() {
        Self.requests.append(request)
        Self.bodies.append(Self.body(of: request))
        let (status, body, headers) = Self.responder(request)
        let response = HTTPURLResponse(
            url: request.url!, statusCode: status, httpVersion: nil, headerFields: headers
        )!
        client?.urlProtocol(self, didReceive: response, cacheStoragePolicy: .notAllowed)
        client?.urlProtocol(self, didLoad: Data(body.utf8))
        client?.urlProtocolDidFinishLoading(self)
    }

    private static func body(of request: URLRequest) -> Data {
        guard let stream = request.httpBodyStream else { return request.httpBody ?? Data() }
        stream.open()
        defer { stream.close() }
        var data = Data()
        var buffer = [UInt8](repeating: 0, count: 1024)
        while stream.hasBytesAvailable {
            let read = stream.read(&buffer, maxLength: buffer.count)
            if read <= 0 { break }
            data.append(buffer, count: read)
        }
        return data
    }
}
