import Foundation
import Testing

@testable import OtoGyn

@Suite(.serialized)
struct DashboardRemoteDataSourceTest {
    private let storage: DashboardTokenStorage
    private let expirations: DashboardCounter
    private let dataSource: DashboardRemoteDataSourceImpl
    private let repository: DashboardRepositoryImpl

    init() {
        DashboardStubURLProtocol.reset()
        let configuration = ApiClient.defaultConfiguration()
        configuration.protocolClasses = [DashboardStubURLProtocol.self]
        let storage = DashboardTokenStorage(token: "stored")
        let expirations = DashboardCounter()
        let apiClient = ApiClient(
            baseUrl: "https://dashboard.test",
            tokenStorage: storage,
            onSessionExpired: { expirations.increment() },
            configuration: configuration
        )
        let dataSource = DashboardRemoteDataSourceImpl(apiClient: apiClient)
        self.storage = storage
        self.expirations = expirations
        self.dataSource = dataSource
        repository = DashboardRepositoryImpl(remoteDataSource: dataSource)
    }

    @Test
    func summary_getsSummaryEndpoint() async throws {
        let body = Self.summaryJson
        DashboardStubURLProtocol.responder = { _ in (200, body) }

        let dto = try await dataSource.summary()

        #expect(dto.totalToday == 6)
        #expect(dto.activeConsultationLabel == "10:30")
        let request = try #require(DashboardStubURLProtocol.requests.first)
        #expect(request.httpMethod == "GET")
        #expect(request.url?.path() == "/api/dashboard/summary")
        #expect(request.value(forHTTPHeaderField: "Authorization") == "Bearer stored")
    }

    @Test
    func todayAppointments_getsTodayEndpoint() async throws {
        let body = Self.appointmentsJson
        DashboardStubURLProtocol.responder = { _ in (200, body) }

        let dto = try #require(try await dataSource.todayAppointments().first)

        #expect(dto.id == "a1")
        #expect(dto.patientName == "Paciente Ficticio")
        #expect(dto.serviceName == "Consulta ORL")
        #expect(dto.timeLabel == "10:30 - 11:00")
        #expect(dto.status == "scheduled")
        #expect(dto.statusLabel == "Programada")
        #expect(!dto.isUrgent)
        let request = try #require(DashboardStubURLProtocol.requests.first)
        #expect(request.httpMethod == "GET")
        #expect(request.url?.path() == "/api/appointments/today")
    }

    @Test
    func load_combinesSummaryAndAppointments() async throws {
        let summaryBody = Self.summaryJson
        let appointmentsBody = Self.appointmentsJson
        DashboardStubURLProtocol.responder = { request in
            switch request.url?.path() {
            case "/api/dashboard/summary": (200, summaryBody)
            case "/api/appointments/today": (200, appointmentsBody)
            default: (404, "{}")
            }
        }

        let data = try await repository.load()

        #expect(
            data == DashboardData(
                summary: DashboardSummary(
                    totalToday: 6,
                    completedToday: 2,
                    pendingToday: 3,
                    urgentToday: 1,
                    activeConsultationLabel: "10:30"
                ),
                appointments: [
                    TodayAppointment(
                        id: "a1",
                        patientName: "Paciente Ficticio",
                        serviceName: "Consulta ORL",
                        timeLabel: "10:30 - 11:00",
                        status: "scheduled",
                        statusLabel: "Programada",
                        isUrgent: false
                    ),
                ]
            )
        )
    }

    @Test
    func invalidJson_throwsServer() async {
        for body in ["<html>", "{}", "", #"{"totalToday":1}"#] {
            DashboardStubURLProtocol.responder = { _ in (200, body) }

            await #expect(throws: AppError.server) {
                _ = try await dataSource.summary()
            }
            await #expect(throws: AppError.server) {
                _ = try await dataSource.todayAppointments()
            }
            await #expect(throws: AppError.server) {
                _ = try await repository.load()
            }
        }
    }

    @Test
    func unauthorizedEndsSession() async {
        DashboardStubURLProtocol.responder = { _ in (401, "{}") }

        await #expect(throws: AppError.unauthorized) {
            _ = try await dataSource.summary()
        }
        #expect(storage.read() == nil)
        #expect(expirations.value == 1)
    }

    private static let summaryJson = """
    {"totalToday":6,"completedToday":2,"pendingToday":3,"urgentToday":1,"activeConsultationLabel":"10:30"}
    """

    private static let appointmentsJson = """
    [{"id":"a1","patientId":"p1","serviceId":"s1","professionalId":null,"patientName":"Paciente Ficticio","serviceName":"Consulta ORL","startAt":"2026-06-19T15:30:00.000Z","endAt":"2026-06-19T16:00:00.000Z","timeLabel":"10:30 - 11:00","status":"scheduled","statusLabel":"Programada","isUrgent":false,"reason":null,"notes":null}]
    """
}

private final class DashboardTokenStorage: TokenStorage, @unchecked Sendable {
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

private final class DashboardCounter: @unchecked Sendable {
    private let lock = NSLock()
    private var count = 0

    var value: Int {
        lock.withLock { count }
    }

    func increment() {
        lock.withLock { count += 1 }
    }
}

private final class DashboardStubURLProtocol: URLProtocol {
    private static let lock = NSLock()
    nonisolated(unsafe) private static var recorded: [URLRequest] = []
    nonisolated(unsafe) static var responder: (URLRequest) -> (status: Int, body: String) = { _ in (200, "{}") }

    static var requests: [URLRequest] {
        lock.withLock { recorded }
    }

    static func reset() {
        lock.withLock { recorded = [] }
        responder = { _ in (200, "{}") }
    }

    override class func canInit(with request: URLRequest) -> Bool { true }
    override class func canonicalRequest(for request: URLRequest) -> URLRequest { request }
    override func stopLoading() {}

    override func startLoading() {
        Self.lock.withLock { Self.recorded.append(request) }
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
