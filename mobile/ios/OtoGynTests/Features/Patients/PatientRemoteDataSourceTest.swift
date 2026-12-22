import Foundation
import Testing

@testable import OtoGyn

@Suite(.serialized)
struct PatientRemoteDataSourceTest {
    private let dataSource: PatientRemoteDataSourceImpl

    init() {
        PatientStubURLProtocol.reset()
        let configuration = ApiClient.defaultConfiguration()
        configuration.protocolClasses = [PatientStubURLProtocol.self]
        dataSource = PatientRemoteDataSourceImpl(
            apiClient: ApiClient(
                baseUrl: "https://patients.test",
                tokenStorage: StoredTokenStorage(),
                onSessionExpired: {},
                configuration: configuration
            )
        )
    }

    @Test
    func list_sendsQuery() async throws {
        PatientStubURLProtocol.body = """
        {"items":[],"total":0,"allTotal":3,"page":2,"pageSize":20,"totalPages":2}
        """

        let page = try await dataSource.list(search: "José & Peña+1", filter: .followUp, page: 2)

        #expect(page.allTotal == 3)
        let request = try #require(PatientStubURLProtocol.requests.first)
        #expect(request.httpMethod == "GET")
        #expect(request.url?.path() == "/api/patients")
        #expect(request.value(forHTTPHeaderField: "Authorization") == "Bearer stored")
        let query = try #require(request.url?.query(percentEncoded: true))
        #expect(
            query.split(separator: "&").sorted() == [
                "filter=follow_up", "page=2", "pageSize=20", "search=Jos%C3%A9%20%26%20Pe%C3%B1a%2B1",
            ]
        )
    }

    @Test
    func list_sendsEveryFilterName() async throws {
        PatientStubURLProtocol.body = #"{"items":[],"total":0,"allTotal":0,"page":1,"totalPages":1}"#

        for filter in [PatientFilter.all, .today, .urgent, .followUp] {
            _ = try await dataSource.list(search: "", filter: filter, page: 1)
        }

        let sent = PatientStubURLProtocol.requests.compactMap { request in
            URLComponents(url: request.url!, resolvingAgainstBaseURL: false)?
                .queryItems?.first { $0.name == "filter" }?.value
        }
        #expect(sent == ["all", "today", "urgent", "follow_up"])
    }

    @Test
    func detail_getsById() async throws {
        PatientStubURLProtocol.body = Self.patientJson

        let dto = try await dataSource.detail(id: "p1")

        #expect(dto.id == "p1")
        #expect(PatientStubURLProtocol.requests.first?.httpMethod == "GET")
        #expect(PatientStubURLProtocol.requests.first?.url?.path() == "/api/patients/p1")
    }

    @Test
    func create_postsToCollection() async throws {
        PatientStubURLProtocol.body = Self.patientJson

        _ = try await dataSource.create(PatientMapper.toRequest(Self.input))

        #expect(PatientStubURLProtocol.requests.first?.httpMethod == "POST")
        #expect(PatientStubURLProtocol.requests.first?.url?.path() == "/api/patients")
    }

    @Test
    func update_sendsEveryField() async throws {
        PatientStubURLProtocol.body = Self.patientJson

        _ = try await dataSource.update(id: "p1", PatientMapper.toRequest(Self.input))
        _ = try await dataSource.update(
            id: "p1",
            PatientMapper.toRequest(
                PatientInput(
                    fullName: "Paciente Ficticio", phone: "000000000", email: nil, birthDate: nil,
                    documentId: nil, administrativeNotes: nil, isUrgent: false
                )
            )
        )

        let request = try #require(PatientStubURLProtocol.requests.first)
        #expect(request.httpMethod == "PATCH")
        #expect(request.url?.path() == "/api/patients/p1")
        let bodies = try PatientStubURLProtocol.bodies.map {
            try #require(try JSONSerialization.jsonObject(with: $0) as? [String: Any])
        }
        try #require(bodies.count == 2)
        let keys = ["administrativeNotes", "birthDate", "documentId", "email", "fullName", "isUrgent", "phone"]
        #expect(bodies[0].keys.sorted() == keys)
        #expect(bodies[0]["fullName"] as? String == "Paciente Ficticio")
        #expect(bodies[0]["phone"] as? String == "000000000")
        #expect(bodies[0]["email"] as? String == "paciente@otogyn.test")
        #expect(bodies[0]["birthDate"] as? String == "1990-03-01")
        #expect(bodies[0]["documentId"] as? String == "DOC-TEST")
        #expect(bodies[0]["administrativeNotes"] as? String == "Nota de prueba")
        #expect(bodies[0]["isUrgent"] as? Bool == true)
        // Without a value the key still travels, as null.
        #expect(bodies[1].keys.sorted() == keys)
        for key in ["administrativeNotes", "birthDate", "documentId", "email"] {
            #expect(bodies[1][key] is NSNull)
        }
        #expect(bodies[1]["isUrgent"] as? Bool == false)
    }

    @Test
    func invalidJson_throwsServer() async {
        let request = PatientMapper.toRequest(Self.input)
        for body in ["<html>", "{}", "", #"{"id":"p1","fullName":"Paciente"}"#] {
            PatientStubURLProtocol.body = body

            await #expect(throws: AppError.server) {
                _ = try await dataSource.list(search: "", filter: .all, page: 1)
            }
            await #expect(throws: AppError.server) { _ = try await dataSource.detail(id: "p1") }
            await #expect(throws: AppError.server) { _ = try await dataSource.create(request) }
            await #expect(throws: AppError.server) { _ = try await dataSource.update(id: "p1", request) }
        }
    }

    private static let input = PatientInput(
        fullName: "Paciente Ficticio",
        phone: "000000000",
        email: "paciente@otogyn.test",
        birthDate: BirthDate(year: 1990, month: 3, day: 1),
        documentId: "DOC-TEST",
        administrativeNotes: "Nota de prueba",
        isUrgent: true
    )

    private static let patientJson = """
    {"id":"p1","fullName":"Paciente Ficticio","phone":"000000000","email":null,"birthDate":null,
    "documentId":null,"administrativeNotes":null,"isUrgent":false}
    """
}

private struct StoredTokenStorage: TokenStorage {
    func read() -> String? { "stored" }
    func save(_ token: String) throws {}
    func clear() {}
    func clear(ifEquals token: String) -> Bool { false }
}

private final class PatientStubURLProtocol: URLProtocol {
    private static let lock = NSLock()
    nonisolated(unsafe) private static var recorded: [(URLRequest, Data)] = []
    nonisolated(unsafe) static var body = "{}"

    static var requests: [URLRequest] { lock.withLock { recorded.map(\.0) } }
    static var bodies: [Data] { lock.withLock { recorded.map(\.1) } }

    static func reset() {
        lock.withLock { recorded = [] }
        body = "{}"
    }

    override class func canInit(with request: URLRequest) -> Bool { true }
    override class func canonicalRequest(for request: URLRequest) -> URLRequest { request }
    override func stopLoading() {}

    override func startLoading() {
        // URLSession hands the body to URLProtocol as a stream.
        var sent = Data()
        if let stream = request.httpBodyStream {
            stream.open()
            defer { stream.close() }
            var buffer = [UInt8](repeating: 0, count: 1024)
            while case let count = stream.read(&buffer, maxLength: buffer.count), count > 0 {
                sent.append(contentsOf: buffer[0..<count])
            }
        }
        Self.lock.withLock { Self.recorded.append((request, sent)) }
        let response = HTTPURLResponse(
            url: request.url!, statusCode: 200, httpVersion: "HTTP/1.1", headerFields: nil
        )!
        client?.urlProtocol(self, didReceive: response, cacheStoragePolicy: .notAllowed)
        client?.urlProtocol(self, didLoad: Data(Self.body.utf8))
        client?.urlProtocolDidFinishLoading(self)
    }
}
