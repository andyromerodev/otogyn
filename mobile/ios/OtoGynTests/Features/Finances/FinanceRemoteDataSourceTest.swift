import Foundation
import Testing

@testable import OtoGyn

@Suite(.serialized)
struct FinanceRemoteDataSourceTest {
    private let repository: FinanceRepositoryImpl

    init() {
        FinanceStubURLProtocol.reset()
        let configuration = ApiClient.defaultConfiguration()
        configuration.protocolClasses = [FinanceStubURLProtocol.self]
        let apiClient = ApiClient(
            baseUrl: "https://finances.test",
            tokenStorage: FinanceTokenStorage(),
            onSessionExpired: {},
            configuration: configuration
        )
        repository = FinanceRepositoryImpl(
            remoteDataSource: FinanceRemoteDataSourceImpl(apiClient: apiClient)
        )
    }

    private func query(_ request: URLRequest) -> [String: String] {
        let items = URLComponents(url: request.url!, resolvingAgainstBaseURL: false)?.queryItems ?? []
        return Dictionary(uniqueKeysWithValues: items.map { ($0.name, $0.value ?? "") })
    }

    @Test
    func summary_getsTheSummary() async throws {
        FinanceStubURLProtocol.responder = { _ in (200, #"{"series":[]}"#) }

        let summary = try await repository.summary()

        #expect(summary.months.isEmpty)
        #expect(FinanceStubURLProtocol.requests.first?.url?.path() == "/api/finances/summary")
    }

    @Test
    func createExpense_postsTheDayAtLimaMidnight() async throws {
        FinanceStubURLProtocol.responder = { _ in (200, "{}") }

        try await repository.createExpense(ExpenseDraft(
            description: "Luz", categoryId: "c1", amount: 12.5, spentOn: "2026-12-03", notes: nil
        ))

        let request = try #require(FinanceStubURLProtocol.requests.first)
        #expect(request.httpMethod == "POST")
        #expect(request.url?.path() == "/api/expenses")
        let body = try #require(
            try JSONSerialization.jsonObject(with: FinanceStubURLProtocol.bodies[0]) as? [String: Any]
        )
        #expect(body as NSDictionary == [
            "categoryId": "c1", "amount": 12.5, "description": "Luz",
            "expenseDate": "2026-12-03T05:00:00.000Z",
        ] as NSDictionary)
    }

    @Test
    func payments_fetchesEveryPage() async throws {
        FinanceStubURLProtocol.responder = { request in
            let page = URLComponents(url: request.url!, resolvingAgainstBaseURL: false)!
                .queryItems!.first { $0.name == "page" }!.value!
            return (200, """
            {"items":[{"id":"p\(page)","amount":1,"method":"efectivo","concept":"c",
            "paidAt":"2026-12-01T05:00:00.000Z"}],"totalPages":3}
            """)
        }

        let movements = try await repository.payments(from: "from", to: "to")

        #expect(movements.map(\.id) == ["p1", "p2", "p3"])
        #expect(query(FinanceStubURLProtocol.requests[0]) == [
            "paidAtFrom": "from", "paidAtTo": "to", "page": "1", "pageSize": "50",
        ])
        #expect(FinanceStubURLProtocol.requests[0].url?.path() == "/api/payments")
    }

    @Test
    func expenses_sendsTheRange() async throws {
        FinanceStubURLProtocol.responder = { _ in (200, #"{"items":[],"totalPages":0}"#) }

        let movements = try await repository.expenses(from: "from", to: "to")

        #expect(movements.isEmpty)
        #expect(FinanceStubURLProtocol.requests.count == 1)
        #expect(FinanceStubURLProtocol.requests[0].url?.path() == "/api/expenses")
        #expect(query(FinanceStubURLProtocol.requests[0]) == [
            "expenseDateFrom": "from", "expenseDateTo": "to", "page": "1", "pageSize": "50",
        ])
    }

    @Test
    func register_postsThePaymentWithoutEmptyFields() async throws {
        try await repository.register(PaymentDraft(
            concept: "Consulta", amount: 150.5, method: .transfer, paidOn: "2026-12-03",
            patientId: nil, notes: nil
        ))

        let request = try #require(FinanceStubURLProtocol.requests.first)
        #expect(request.httpMethod == "POST")
        #expect(request.url?.path() == "/api/payments")
        let body = try #require(
            try JSONSerialization.jsonObject(with: FinanceStubURLProtocol.bodies[0]) as? [String: Any]
        )
        #expect(Set(body.keys) == ["concept", "amount", "method", "paidAt"])
        #expect(body["amount"] as? Double == 150.5)
        #expect(body["method"] as? String == "transferencia")
    }

    private func sentBody() throws -> [String: Any] {
        try #require(
            try JSONSerialization.jsonObject(with: FinanceStubURLProtocol.bodies[0]) as? [String: Any]
        )
    }

    private var sent: [String] {
        FinanceStubURLProtocol.requests.map { "\($0.httpMethod ?? "") \($0.url?.path() ?? "")" }
    }

    @Test
    func updatePayment_patchesWithExplicitNullsAndWithoutLinksOrAKeptDate() async throws {
        try await repository.updatePayment(
            id: "p1",
            draft: PaymentDraft(
                concept: "Consulta", amount: 150, method: .card, paidOn: "2026-12-03",
                patientId: nil, notes: nil
            ),
            keepsDate: true
        )

        #expect(sent == ["PATCH /api/payments/p1"])
        let body = try sentBody()
        #expect(Set(body.keys) == ["concept", "amount", "method", "patientId", "notes"])
        #expect(body["patientId"] is NSNull)
        #expect(body["notes"] is NSNull)
    }

    @Test
    func updatePayment_sendsAChangedDateAtLimaMidnight() async throws {
        try await repository.updatePayment(
            id: "p1",
            draft: PaymentDraft(
                concept: "c", amount: 1, method: .cash, paidOn: "2026-12-03", patientId: "x", notes: "n"
            ),
            keepsDate: false
        )

        let body = try sentBody()
        #expect(body["paidAt"] as? String == "2026-12-03T05:00:00.000Z")
        #expect(body["patientId"] as? String == "x")
        #expect(body["notes"] as? String == "n")
    }

    @Test
    func updateExpense_omitsAKeptCategoryAndDate() async throws {
        try await repository.updateExpense(
            id: "e1",
            draft: ExpenseDraft(
                description: "Luz", categoryId: nil, amount: 90, spentOn: "2026-12-03", notes: nil
            ),
            keepsDate: true
        )

        #expect(sent == ["PATCH /api/expenses/e1"])
        let body = try sentBody()
        #expect(Set(body.keys) == ["description", "amount", "notes"])
        #expect(body["notes"] is NSNull)
    }

    @Test
    func updateExpense_sendsAChangedCategoryAndDate() async throws {
        try await repository.updateExpense(
            id: "e1",
            draft: ExpenseDraft(
                description: "Luz", categoryId: "c2", amount: 90, spentOn: "2026-12-03", notes: "n"
            ),
            keepsDate: false
        )

        let body = try sentBody()
        #expect(body["categoryId"] as? String == "c2")
        #expect(body["expenseDate"] as? String == "2026-12-03T05:00:00.000Z")
    }

    @Test
    func delete_callsTheResource() async throws {
        try await repository.deletePayment(id: "p1")
        try await repository.deleteExpense(id: "e1")

        #expect(sent == ["DELETE /api/payments/p1", "DELETE /api/expenses/e1"])
    }

    @Test
    func expenseCategories_readsTheList() async throws {
        FinanceStubURLProtocol.responder = { _ in (200, #"[{"id":"c1","name":"Local","isActive":true}]"#) }

        let categories = try await repository.expenseCategories()

        #expect(categories == [ExpenseCategory(id: "c1", name: "Local")])
        #expect(sent == ["GET /api/expense-categories"])
    }

    @Test
    func register_keepsTheServerMessage() async {
        FinanceStubURLProtocol.responder = { _ in (400, #"{"message":"Paciente no encontrado"}"#) }

        await #expect(throws: AppError.validation("Paciente no encontrado")) {
            try await repository.register(PaymentDraft(
                concept: "c", amount: 1, method: .cash, paidOn: "2026-12-03", patientId: "x", notes: "n"
            ))
        }
    }
}

private struct FinanceTokenStorage: TokenStorage {
    func read() -> String? { "stored" }
    func save(_ token: String) {}
    func clear() {}
    func clear(ifEquals token: String) -> Bool { false }
}

private final class FinanceStubURLProtocol: URLProtocol {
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
