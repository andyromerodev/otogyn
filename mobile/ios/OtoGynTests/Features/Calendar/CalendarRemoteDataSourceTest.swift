import Foundation
import Testing

@testable import OtoGyn

@Suite(.serialized)
struct CalendarRemoteDataSourceTest {
    private let storage: CalendarTokenStorage
    private let expirations: CalendarCounter
    private let dataSource: CalendarRemoteDataSourceImpl
    private let repository: CalendarRepositoryImpl

    init() {
        CalendarStubURLProtocol.reset()
        let configuration = ApiClient.defaultConfiguration()
        configuration.protocolClasses = [CalendarStubURLProtocol.self]
        let storage = CalendarTokenStorage(token: "stored")
        let expirations = CalendarCounter()
        let apiClient = ApiClient(
            baseUrl: "https://calendar.test",
            tokenStorage: storage,
            onSessionExpired: { expirations.increment() },
            configuration: configuration
        )
        let dataSource = CalendarRemoteDataSourceImpl(apiClient: apiClient)
        self.storage = storage
        self.expirations = expirations
        self.dataSource = dataSource
        repository = CalendarRepositoryImpl(remoteDataSource: dataSource)
    }

    @Test
    func month_getsMonthEndpointWithDate() async throws {
        CalendarStubURLProtocol.responder = { _ in (200, Self.monthJson) }

        let month = try await repository.month(date: "2026-06-12")

        #expect(month.selectedDate == "2026-06-12")
        #expect(month.days.last?.appointmentsCount == 2)
        let request = try #require(CalendarStubURLProtocol.requests.first)
        #expect(request.httpMethod == "GET")
        #expect(request.url?.path() == "/api/calendar/month")
        #expect(request.url?.queryItem("date") == "2026-06-12")
        #expect(request.value(forHTTPHeaderField: "Authorization") == "Bearer stored")
    }

    @Test
    func day_getsDayEndpointWithDate() async throws {
        CalendarStubURLProtocol.responder = { _ in (200, Self.dayJson) }

        let day = try await repository.day(date: "2026-06-12")

        #expect(day.date == "2026-06-12")
        #expect(day.appointments.first?.patientName == "Paciente Ficticio")
        #expect(day.blockedSlots.first?.reason == "Reunión inventada")
        let request = try #require(CalendarStubURLProtocol.requests.first)
        #expect(request.httpMethod == "GET")
        #expect(request.url?.path() == "/api/calendar/day")
        #expect(request.url?.queryItem("date") == "2026-06-12")
    }

    @Test
    func invalidJson_throwsServer() async {
        for body in ["<html>", "{}", "", #"{"selectedDate":"2026-06-12"}"#] {
            CalendarStubURLProtocol.responder = { _ in (200, body) }

            await #expect(throws: AppError.server) {
                _ = try await dataSource.month(date: "2026-06-12")
            }
            await #expect(throws: AppError.server) {
                _ = try await dataSource.day(date: "2026-06-12")
            }
        }
    }

    @Test
    func unauthorizedEndsSession() async {
        CalendarStubURLProtocol.responder = { _ in (401, "{}") }

        await #expect(throws: AppError.unauthorized) {
            _ = try await dataSource.month(date: "2026-06-12")
        }
        #expect(storage.read() == nil)
        #expect(expirations.value == 1)
    }

    private static let monthJson = """
    {"monthStart":"2026-06-01","monthEnd":"2026-06-30","selectedDate":"2026-06-12","days":[{"date":"2026-06-01","dayOfMonth":1,"isCurrentMonth":true,"isToday":false,"hasAppointments":false,"appointmentsCount":0},{"date":"2026-06-12","dayOfMonth":12,"isCurrentMonth":true,"isToday":true,"hasAppointments":true,"appointmentsCount":2}]}
    """

    private static let dayJson = """
    {"date":"2026-06-12","weekday":5,"isWorkday":true,"availabilityWindows":[{"startTime":"09:00","endTime":"13:00"}],"appointments":[{"id":"a1","patientName":"Paciente Ficticio","serviceName":"Consulta ORL","startAt":"2026-06-12T15:30:00.000Z","endAt":"2026-06-12T16:00:00.000Z","durationMinutes":30,"status":"confirmed","statusLabel":"Confirmada","isUrgent":true}],"blockedSlots":[{"id":"b1","startsAt":"2026-06-12T17:00:00.000Z","endsAt":"2026-06-12T17:30:00.000Z","reason":"Reunión inventada"}],"freeSlots":[{"startsAt":"2026-06-12T18:00:00.000Z","endsAt":"2026-06-12T18:30:00.000Z","durationMinutes":30}]}
    """
}

private extension URL {
    func queryItem(_ name: String) -> String? {
        URLComponents(url: self, resolvingAgainstBaseURL: false)?
            .queryItems?
            .first { $0.name == name }?
            .value
    }
}

private final class CalendarTokenStorage: TokenStorage, @unchecked Sendable {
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

private final class CalendarCounter: @unchecked Sendable {
    private let lock = NSLock()
    private var count = 0

    var value: Int {
        lock.withLock { count }
    }

    func increment() {
        lock.withLock { count += 1 }
    }
}

private final class CalendarStubURLProtocol: URLProtocol {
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
