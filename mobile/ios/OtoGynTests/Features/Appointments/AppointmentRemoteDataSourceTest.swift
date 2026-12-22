import Foundation
import Testing

@testable import OtoGyn

@Suite(.serialized)
struct AppointmentRemoteDataSourceTest {
    private let storage: AppointmentTokenStorage
    private let expirations: AppointmentCounter
    private let repository: AppointmentRepositoryImpl

    init() {
        AppointmentStubURLProtocol.reset()
        let configuration = ApiClient.defaultConfiguration()
        configuration.protocolClasses = [AppointmentStubURLProtocol.self]
        let storage = AppointmentTokenStorage(token: "stored")
        let expirations = AppointmentCounter()
        let apiClient = ApiClient(
            baseUrl: "https://appointments.test",
            tokenStorage: storage,
            onSessionExpired: { expirations.increment() },
            configuration: configuration
        )
        self.storage = storage
        self.expirations = expirations
        repository = AppointmentRepositoryImpl(
            remoteDataSource: AppointmentRemoteDataSourceImpl(apiClient: apiClient)
        )
    }

    @Test
    func list_sendsQuery() async throws {
        AppointmentStubURLProtocol.responder = { _ in (200, Self.pageJson) }

        let page = try await repository.list(
            query: AppointmentQuery(search: "Peña & Núñez+", filter: .currentWeek, page: 2)
        )

        #expect(page.items.first?.id == "a1")
        #expect(page.allTotal == 30)
        #expect(page.page == 2)
        let request = try #require(AppointmentStubURLProtocol.requests.first)
        #expect(request.httpMethod == "GET")
        #expect(request.url?.path() == "/api/appointments")
        #expect(request.value(forHTTPHeaderField: "Authorization") == "Bearer stored")
        let query = try #require(request.url?.query(percentEncoded: true))
        #expect(
            query.split(separator: "&").sorted() == [
                "filter=current_week",
                "page=2",
                "pageSize=20",
                "search=Pe%C3%B1a%20%26%20N%C3%BA%C3%B1ez%2B",
            ]
        )
    }

    @Test
    func list_sendsEveryFilterName() async throws {
        AppointmentStubURLProtocol.responder = { _ in (200, Self.pageJson) }
        let filters: [AppointmentFilter] = [.all, .today, .currentWeek, .lastWeek, .currentMonth, .lastMonth]

        for filter in filters {
            _ = try await repository.list(query: AppointmentQuery(filter: filter))
        }

        let sent = AppointmentStubURLProtocol.requests.compactMap { request in
            URLComponents(url: request.url!, resolvingAgainstBaseURL: false)?
                .queryItems?.first { $0.name == "filter" }?.value
        }
        #expect(sent == ["all", "today", "current_week", "last_week", "current_month", "last_month"])
    }

    @Test
    func detail_getsById() async throws {
        AppointmentStubURLProtocol.responder = { _ in (200, Self.detailJson) }

        let detail = try await repository.get(id: "a1")

        #expect(detail.id == "a1")
        #expect(detail.status == .confirmed)
        #expect(detail.statusLabel == "Confirmada")
        #expect(detail.agreedPrice == 150.5)
        let request = try #require(AppointmentStubURLProtocol.requests.first)
        #expect(request.httpMethod == "GET")
        #expect(request.url?.path() == "/api/appointments/a1")
    }

    @Test
    func changeStatus_postsStatus() async throws {
        AppointmentStubURLProtocol.responder = { _ in (200, "{}") }

        try await repository.changeStatus(id: "a1", status: .confirmed)

        let request = try #require(AppointmentStubURLProtocol.requests.first)
        #expect(request.httpMethod == "POST")
        #expect(request.url?.path() == "/api/appointments/a1/status")
        let body = try #require(try JSONSerialization.jsonObject(with: AppointmentStubURLProtocol.bodies[0]) as? [String: Any])
        #expect(body["status"] as? String == "confirmed")
    }

    @Test
    func cancel_postsToCancel() async throws {
        AppointmentStubURLProtocol.responder = { _ in (200, "{}") }

        try await repository.cancel(id: "a1")

        let request = try #require(AppointmentStubURLProtocol.requests.first)
        #expect(request.httpMethod == "POST")
        #expect(request.url?.path() == "/api/appointments/a1/cancel")
    }

    @Test
    func serverRejection_keepsItsMessage() async {
        AppointmentStubURLProtocol.responder = { _ in
            (400, #"{"statusMessage":"Solo admin_doctor puede cambiar el estado de una cita completada."}"#)
        }

        await #expect(
            throws: AppError.validation(
                "Solo admin_doctor puede cambiar el estado de una cita completada."
            )
        ) {
            try await repository.changeStatus(id: "a1", status: .completed)
        }
    }

    @Test
    func invalidJson_throwsServer() async {
        for body in ["<html>", "{}", "", #"{"items":[]}"#] {
            AppointmentStubURLProtocol.responder = { _ in (200, body) }

            await #expect(throws: AppError.server) {
                _ = try await repository.list(query: AppointmentQuery())
            }
            await #expect(throws: AppError.server) {
                _ = try await repository.get(id: "a1")
            }
        }
    }

    @Test
    func unauthorizedEndsSession() async {
        AppointmentStubURLProtocol.responder = { _ in (401, "{}") }

        await #expect(throws: AppError.unauthorized) {
            _ = try await repository.get(id: "a1")
        }
        #expect(storage.read() == nil)
        #expect(expirations.value == 1)
    }

    private static let pageJson = """
    {"items":[{"id":"a1","patientId":"p1","serviceId":"s1","professionalId":null,"patientName":"Paciente Ficticio","serviceName":"Consulta ORL","startAt":"2026-06-19T15:30:00.000Z","endAt":"2026-06-19T16:00:00.000Z","timeLabel":"10:30 - 11:00","status":"scheduled","statusLabel":"Programada","isUrgent":false,"reason":null,"notes":null,"paymentStatus":"pending","linkedPayment":null}],"total":21,"allTotal":30,"page":2,"pageSize":20,"totalPages":2}
    """

    private static let detailJson = """
    {"id":"a1","patientId":"p1","serviceId":"s1","professionalId":null,"patientName":"Paciente Ficticio","serviceName":"Consulta ORL","startAt":"2026-06-19T15:30:00.000Z","endAt":"2026-06-19T16:00:00.000Z","timeLabel":"10:30 - 11:00","status":"confirmed","statusLabel":"Confirmada","isUrgent":false,"reason":null,"notes":null,"agreedPrice":150.5,"linkedPayment":null}
    """
}

private final class AppointmentTokenStorage: TokenStorage, @unchecked Sendable {
    private let lock = NSLock()
    private var token: String?

    init(token: String?) {
        self.token = token
    }

    func read() -> String? {
        lock.withLock { token }
    }

    func save(_ token: String) {
        lock.withLock { self.token = token }
    }

    func clear() {
        lock.withLock { token = nil }
    }

    func clear(ifEquals token: String) -> Bool {
        lock.withLock {
            guard self.token == token else { return false }
            self.token = nil
            return true
        }
    }
}

private final class AppointmentCounter: @unchecked Sendable {
    private let lock = NSLock()
    private var count = 0

    var value: Int {
        lock.withLock { count }
    }

    func increment() {
        lock.withLock { count += 1 }
    }
}

private final class AppointmentStubURLProtocol: URLProtocol {
    private static let lock = NSLock()
    nonisolated(unsafe) private static var recorded: [(URLRequest, Data)] = []
    nonisolated(unsafe) static var responder: (URLRequest) -> (status: Int, body: String) = { _ in (200, "{}") }

    static var requests: [URLRequest] {
        lock.withLock { recorded.map(\.0) }
    }

    static var bodies: [Data] {
        lock.withLock { recorded.map(\.1) }
    }

    static func reset() {
        lock.withLock { recorded = [] }
        responder = { _ in (200, "{}") }
    }

    override class func canInit(with request: URLRequest) -> Bool { true }
    override class func canonicalRequest(for request: URLRequest) -> URLRequest { request }
    override func stopLoading() {}

    override func startLoading() {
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
        let response = Self.responder(request)
        guard let url = request.url,
              let http = HTTPURLResponse(
                  url: url, statusCode: response.status, httpVersion: "HTTP/1.1", headerFields: nil
              )
        else { return }
        client?.urlProtocol(self, didReceive: http, cacheStoragePolicy: .notAllowed)
        client?.urlProtocol(self, didLoad: Data(response.body.utf8))
        client?.urlProtocolDidFinishLoading(self)
    }
}
