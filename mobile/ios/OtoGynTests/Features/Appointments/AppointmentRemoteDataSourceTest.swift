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
    func listPatients_sendsSearch() async throws {
        AppointmentStubURLProtocol.responder = { _ in
            (200, #"[{"id":"p1","fullName":"Paciente Ficticio","phone":"900000000"}]"#)
        }

        let patients = try await repository.listPatients(search: "ana")

        #expect(patients == [PatientOption(id: "p1", fullName: "Paciente Ficticio")])
        let request = try #require(AppointmentStubURLProtocol.requests.first)
        #expect(request.httpMethod == "GET")
        #expect(request.url?.path() == "/api/appointments/patients")
        #expect(request.url?.queryItem("search") == "ana")
        #expect(request.value(forHTTPHeaderField: "Authorization") == "Bearer stored")
    }

    @Test
    func listServices_sendsSearch() async throws {
        AppointmentStubURLProtocol.responder = { _ in
            (200, #"[{"id":"s1","name":"Consulta ORL","defaultDurationMinutes":30,"price":120.5,"isActive":true}]"#)
        }

        let services = try await repository.listServices(search: "cons")

        #expect(services == [
            Service(
                id: "s1", name: "Consulta ORL", defaultDurationMinutes: 30,
                price: 120.5, isActive: true
            ),
        ])
        let request = try #require(AppointmentStubURLProtocol.requests.first)
        #expect(request.httpMethod == "GET")
        #expect(request.url?.path() == "/api/services")
        #expect(request.url?.queryItem("search") == "cons")
    }

    @Test
    func availableSlots_sendsQuery() async throws {
        AppointmentStubURLProtocol.responder = { _ in
            (200, """
            [{"startsAt":"2026-06-19T15:30:00.000Z","endsAt":"2026-06-19T16:00:00.000Z","durationMinutes":30}]
            """)
        }

        let slots = try await repository.availableSlots(serviceId: "s1", date: "2026-06-19", excludeId: "a1")

        #expect(slots == [
            Slot(
                startsAt: "2026-06-19T15:30:00.000Z",
                endsAt: "2026-06-19T16:00:00.000Z",
                durationMinutes: 30
            ),
        ])
        let request = try #require(AppointmentStubURLProtocol.requests.first)
        #expect(request.httpMethod == "GET")
        #expect(request.url?.path() == "/api/appointments/available-slots")
        #expect(request.url?.queryItem("serviceId") == "s1")
        #expect(request.url?.queryItem("date") == "2026-06-19")
        #expect(request.url?.queryItem("excludeAppointmentId") == "a1")
    }

    @Test
    func availableSlots_withoutExcludeOmitsParameter() async throws {
        AppointmentStubURLProtocol.responder = { _ in (200, "[]") }

        _ = try await repository.availableSlots(serviceId: "s1", date: "2026-06-19", excludeId: nil)

        let request = try #require(AppointmentStubURLProtocol.requests.first)
        #expect(request.url?.queryItem("serviceId") == "s1")
        #expect(request.url?.queryItem("date") == "2026-06-19")
        #expect(request.url?.queryItem("excludeAppointmentId") == nil)
    }

    @Test
    func create_sendsTheWholeRecord() async throws {
        AppointmentStubURLProtocol.responder = { _ in (200, "{}") }

        try await repository.create(Self.draft)

        let request = try #require(AppointmentStubURLProtocol.requests.first)
        #expect(request.httpMethod == "POST")
        #expect(request.url?.path() == "/api/appointments")
        let body = try #require(
            try JSONSerialization.jsonObject(with: AppointmentStubURLProtocol.bodies[0]) as? [String: Any]
        )
        #expect(Set(body.keys) == [
            "patientId", "serviceId", "agreedPrice", "professionalId",
            "startAt", "isUrgent", "reason", "notes",
        ])
        #expect(body["patientId"] as? String == "p1")
        #expect(body["serviceId"] as? String == "s1")
        #expect((body["agreedPrice"] as? NSNumber)?.doubleValue == 150.5)
        #expect(body["professionalId"] as? String == "d1")
        #expect(body["startAt"] as? String == "2026-06-19T09:00")
        #expect(body["isUrgent"] as? Bool == true)
        #expect(body["reason"] as? String == "Motivo inventado")
        #expect(body["notes"] as? String == "Nota inventada")
    }

    @Test
    func update_patchesTheWholeRecordIncludingNulls() async throws {
        AppointmentStubURLProtocol.responder = { _ in (200, "{}") }

        try await repository.update(
            id: "a1",
            Self.draft.with(agreedPrice: nil, professionalId: nil, reason: nil, notes: nil)
        )

        let request = try #require(AppointmentStubURLProtocol.requests.first)
        #expect(request.httpMethod == "PATCH")
        #expect(request.url?.path() == "/api/appointments/a1")
        let body = try #require(
            try JSONSerialization.jsonObject(with: AppointmentStubURLProtocol.bodies[0]) as? [String: Any]
        )
        #expect(Set(body.keys) == [
            "patientId", "serviceId", "agreedPrice", "professionalId",
            "startAt", "isUrgent", "reason", "notes",
        ])
        #expect(body["agreedPrice"] is NSNull)
        #expect(body["professionalId"] is NSNull)
        #expect(body["reason"] is NSNull)
        #expect(body["notes"] is NSNull)
    }

    @Test
    func saveRejection_keepsItsMessage() async {
        AppointmentStubURLProtocol.responder = { _ in
            (400, #"{"statusMessage":"No puede existir una cita que choque con otra cita activa."}"#)
        }

        await #expect(
            throws: AppError.validation(
                "No puede existir una cita que choque con otra cita activa."
            )
        ) {
            try await repository.create(Self.draft)
        }
    }

    @Test
    func optionsInvalidJson_throwsServer() async {
        for body in ["<html>", "{}", "", #"[{"id":"p1"}]"#] {
            AppointmentStubURLProtocol.responder = { _ in (200, body) }

            await #expect(throws: AppError.server) {
                _ = try await repository.listPatients(search: "")
            }
            await #expect(throws: AppError.server) {
                _ = try await repository.listServices(search: "")
            }
            await #expect(throws: AppError.server) {
                _ = try await repository.availableSlots(serviceId: "s1", date: "2026-06-19", excludeId: nil)
            }
        }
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

    private static let draft = AppointmentDraft(
        patientId: "p1",
        serviceId: "s1",
        agreedPrice: 150.5,
        professionalId: "d1",
        startAt: "2026-06-19T09:00",
        isUrgent: true,
        reason: "Motivo inventado",
        notes: "Nota inventada"
    )
}

private extension AppointmentDraft {
    func with(
        agreedPrice: Double?,
        professionalId: String?,
        reason: String?,
        notes: String?
    ) -> AppointmentDraft {
        AppointmentDraft(
            patientId: patientId,
            serviceId: serviceId,
            agreedPrice: agreedPrice,
            professionalId: professionalId,
            startAt: startAt,
            isUrgent: isUrgent,
            reason: reason,
            notes: notes
        )
    }
}

private extension URL {
    func queryItem(_ name: String) -> String? {
        URLComponents(url: self, resolvingAgainstBaseURL: false)?
            .queryItems?
            .first { $0.name == name }?
            .value
    }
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
