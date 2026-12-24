import Foundation
import Network
import Testing

@testable import OtoGyn

@Suite(.serialized)
struct ApiClientTest {
    private let baseUrl = "https://api.test"
    private let tokenStorage = InMemoryTokenStorage()
    private let expirations = Counter()

    init() {
        StubURLProtocol.reset()
    }

    private func makeClient(baseUrl: String? = nil, stubbed: Bool = true) -> ApiClient {
        let configuration = ApiClient.defaultConfiguration()
        if stubbed {
            configuration.protocolClasses = [StubURLProtocol.self]
        }
        let expirations = expirations
        return ApiClient(
            baseUrl: baseUrl ?? self.baseUrl,
            tokenStorage: tokenStorage,
            onSessionExpired: { expirations.increment() },
            configuration: configuration
        )
    }

    private func error(for status: Int, body: String = "{}") async -> AppError? {
        StubURLProtocol.handler = { _ in .response(status: status, body: body) }
        do {
            _ = try await makeClient().send(ApiRequest(method: .get, path: "/api/patients"))
            return nil
        } catch {
            return error as? AppError
        }
    }

    @Test
    func sendsBearerToken_whenRequiresAuth() async throws {
        tokenStorage.save("t1")

        _ = try await makeClient().send(ApiRequest(method: .get, path: "/api/patients"))

        #expect(StubURLProtocol.requests.first?.value(forHTTPHeaderField: "Authorization") == "Bearer t1")
    }

    @Test
    func omitsToken_whenAuthNotRequired() async throws {
        tokenStorage.save("t1")

        _ = try await makeClient().send(
            ApiRequest(method: .post, path: "/api/auth/sign-in/email", requiresAuth: false)
        )

        #expect(StubURLProtocol.requests.count == 1)
        #expect(StubURLProtocol.requests.first?.value(forHTTPHeaderField: "Authorization") == nil)
    }

    @Test
    func sendsMethodQueryAndJsonContentType() async throws {
        _ = try await makeClient().send(
            ApiRequest(method: .patch, path: "/api/patients", query: ["search": "+52 55&a"], body: Data("{}".utf8))
        )

        let request = try #require(StubURLProtocol.requests.first)
        #expect(request.httpMethod == "PATCH")
        #expect(request.url?.absoluteString == "https://api.test/api/patients?search=%2B52%2055%26a")
        #expect(request.value(forHTTPHeaderField: "Content-Type") == "application/json")
    }

    @Test
    func returnsBodyAndLowercasedHeaders() async throws {
        StubURLProtocol.handler = { _ in
            .response(status: 200, body: "{\"ok\":true}", headers: ["Set-Auth-Token": "abc"])
        }

        let response = try await makeClient().send(ApiRequest(method: .get, path: "/api/patients"))

        #expect(response.body == Data("{\"ok\":true}".utf8))
        #expect(response.headers["set-auth-token"] == "abc")
    }

    @Test
    func mapsStatusCodes() async {
        #expect(await error(for: 401) == .unauthorized)
        #expect(await error(for: 403) == .forbidden)
        #expect(await error(for: 404) == .notFound)
        #expect(await error(for: 400, body: "{\"message\":\"m\"}") == .validation("m"))
        #expect(await error(for: 422, body: "{\"message\":\"m\"}") == .validation("m"))
        #expect(await error(for: 500) == .server)
        #expect(await error(for: 400, body: "<html>") == .server)
    }

    @Test
    func validationMessage_usesMessage_thenStatusMessage() async {
        let accented = await error(for: 400, body: "{\"statusMessage\":\"Categoria\",\"message\":\"Categoría\"}")
        let statusOnly = await error(for: 400, body: "{\"statusMessage\":\"phone: Too short\"}")
        let generic = await error(for: 400, body: "{\"statusMessage\":\"Cita no encontrada\",\"message\":\"Server Error\"}")

        #expect(accented == .validation("Categoría"))
        #expect(statusOnly == .validation("phone: Too short"))
        #expect(generic == .validation("Cita no encontrada"))
    }

    @Test
    func noConnection_mapsToNetwork() async {
        for code in [URLError.Code.notConnectedToInternet, .timedOut] {
            StubURLProtocol.handler = { _ in .failure(URLError(code)) }

            await #expect(throws: AppError.network) {
                _ = try await makeClient().send(ApiRequest(method: .get, path: "/api/patients"))
            }
        }
    }

    @Test
    func cancellation_isNotMappedToNetwork() async throws {
        StubURLProtocol.handler = { _ in .hang }
        let client = makeClient()

        let task = Task { try await client.send(ApiRequest(method: .get, path: "/api/patients")) }
        for _ in 0..<200 where StubURLProtocol.requests.isEmpty {
            try await Task.sleep(for: .milliseconds(10))
        }
        task.cancel()

        await #expect(throws: CancellationError.self) {
            _ = try await task.value
        }
    }

    @Test
    func unauthorized_clearsTokenAndNotifies() async {
        tokenStorage.save("t1")

        let result = await error(for: 401)

        #expect(result == .unauthorized)
        #expect(tokenStorage.read() == nil)
        #expect(expirations.value == 1)
    }

    @Test
    func unauthorized_whenAuthNotRequired_keepsToken() async {
        tokenStorage.save("t1")
        StubURLProtocol.handler = { _ in .response(status: 401) }

        await #expect(throws: AppError.unauthorized) {
            _ = try await makeClient().send(
                ApiRequest(method: .post, path: "/api/auth/sign-in/email", requiresAuth: false)
            )
        }

        #expect(tokenStorage.read() == "t1")
        #expect(expirations.value == 0)
    }

    @Test
    func unauthorized_fromOldToken_keepsNewToken() async {
        tokenStorage.save("t1")
        let tokenStorage = tokenStorage
        StubURLProtocol.handler = { _ in
            tokenStorage.save("t2")
            return .response(status: 401)
        }

        await #expect(throws: AppError.unauthorized) {
            _ = try await makeClient().send(ApiRequest(method: .get, path: "/api/patients"))
        }

        #expect(StubURLProtocol.requests.first?.value(forHTTPHeaderField: "Authorization") == "Bearer t1")
        #expect(tokenStorage.read() == "t2")
        #expect(expirations.value == 0)
    }

    @Test
    func unauthorized_withoutStoredToken_notifies() async {
        let result = await error(for: 401)

        #expect(result == .unauthorized)
        #expect(expirations.value == 1)
    }

    @Test
    func concurrentUnauthorized_clearsTokenAndNotifies() async {
        tokenStorage.save("t1")
        StubURLProtocol.handler = { _ in .response(status: 401) }
        let client = makeClient()

        await withTaskGroup(of: Void.self) { group in
            for _ in 0..<10 {
                group.addTask {
                    _ = try? await client.send(ApiRequest(method: .get, path: "/api/patients"))
                }
            }
        }

        #expect(StubURLProtocol.requests.count == 10)
        #expect(tokenStorage.read() == nil)
        #expect(expirations.value >= 1)
    }

    @Test
    func unlisted4xx_withoutReadableMessage_mapsToServer() async {
        #expect(await error(for: 400, body: "{}") == .server)
        #expect(await error(for: 409, body: "{\"statusMessage\":\"\",\"message\":\"\"}") == .server)
        #expect(await error(for: 422, body: "{\"message\":1}") == .server)
        #expect(await error(for: 400, body: "") == .server)
        #expect(await error(for: 400, body: "{\"statusMessage\":\"\",\"message\":\"m\"}") == .validation("m"))
    }

    @Test
    func listedStatusCodes_ignoreBody() async {
        #expect(await error(for: 401, body: "<html>") == .unauthorized)
        #expect(await error(for: 403, body: "<html>") == .forbidden)
        #expect(await error(for: 404, body: "") == .notFound)
    }

    @Test
    func unauthorized_saveBeforeClear_keepsNewToken() async {
        tokenStorage.save("t1")
        let tokenStorage = tokenStorage
        StubURLProtocol.handler = { _ in
            // A login finishes right when the 401 is being handled.
            tokenStorage.onNextAccess { tokenStorage.save("t2") }
            return .response(status: 401)
        }

        await #expect(throws: AppError.unauthorized) {
            _ = try await makeClient().send(ApiRequest(method: .get, path: "/api/patients"))
        }

        #expect(tokenStorage.read() == "t2")
        #expect(expirations.value == 0)
    }

    @Test
    func path_neverChangesHost() async throws {
        let paths = ["api/patients", "@evil.test/x", ".evil.test/x", "//evil.test/x", "/api/patients"]
        for base in [baseUrl, baseUrl + "/"] {
            let client = makeClient(baseUrl: base)
            for path in paths {
                _ = try await client.send(ApiRequest(method: .get, path: path))
            }
        }

        let urls = StubURLProtocol.requests.compactMap(\.url)
        #expect(urls.count == paths.count * 2)
        #expect(urls.allSatisfy { $0.host() == "api.test" && $0.user() == nil })
        #expect(urls.first?.absoluteString == "https://api.test/api/patients")
    }

    @Test
    func timeout_limitsTheWholeRequest() {
        let configuration = ApiClient.defaultConfiguration()

        #expect(configuration.timeoutIntervalForRequest == 20)
        #expect(configuration.timeoutIntervalForResource == 20)
    }

    @Test
    func doesNotFollowRedirects() async throws {
        let server = try await LoopbackServer.start(redirects: ["/first": "/second"])
        defer { server.stop() }
        tokenStorage.save("t1")
        let client = makeClient(baseUrl: "http://127.0.0.1:\(server.port)", stubbed: false)

        await #expect(throws: AppError.server) {
            _ = try await client.send(ApiRequest(method: .get, path: "/first"))
        }

        #expect(server.requests.count == 1)
    }

    // Uses a real loopback server: cookie handling happens in the HTTP loader, which URLProtocol replaces.
    @Test
    func doesNotSendCookies() async throws {
        let server = try await LoopbackServer.start()
        defer { server.stop() }
        let client = makeClient(baseUrl: "http://127.0.0.1:\(server.port)", stubbed: false)

        _ = try await client.send(ApiRequest(method: .get, path: "/first"))
        _ = try await client.send(ApiRequest(method: .get, path: "/second"))

        #expect(server.requests.count == 2)
        #expect(server.requests.allSatisfy { !$0.lowercased().contains("\r\ncookie:") })
    }
}

private final class InMemoryTokenStorage: TokenStorage, @unchecked Sendable {
    private let lock = NSLock()
    private var token: String?

    private var hook: (() -> Void)?

    /// Runs once, at the next `read` (after it) or `clear(ifEquals:)` (before it).
    func onNextAccess(_ action: @escaping () -> Void) { lock.withLock { hook = action } }

    private func runHook() {
        let action = lock.withLock {
            defer { hook = nil }
            return hook
        }
        action?()
    }

    func read() -> String? {
        let current = lock.withLock { token }
        runHook()
        return current
    }

    func save(_ token: String) { lock.withLock { self.token = token } }
    func clear() { lock.withLock { token = nil } }

    func clear(ifEquals expected: String) -> Bool {
        runHook()
        return lock.withLock {
            guard token == expected else { return false }
            token = nil
            return true
        }
    }
}

private final class Counter: @unchecked Sendable {
    private let lock = NSLock()
    private var count = 0

    var value: Int { lock.withLock { count } }
    func increment() { lock.withLock { count += 1 } }
}

private enum Stub {
    case response(status: Int, body: String = "{}", headers: [String: String] = [:])
    case failure(URLError)
    case hang
}

private final class StubURLProtocol: URLProtocol {
    private static let lock = NSLock()
    nonisolated(unsafe) private static var recorded: [URLRequest] = []
    nonisolated(unsafe) static var handler: (URLRequest) -> Stub = { _ in .response(status: 200) }

    static var requests: [URLRequest] { lock.withLock { recorded } }

    static func reset() {
        lock.withLock { recorded = [] }
        handler = { _ in .response(status: 200) }
    }

    override class func canInit(with request: URLRequest) -> Bool { true }
    override class func canonicalRequest(for request: URLRequest) -> URLRequest { request }
    override func stopLoading() {}

    override func startLoading() {
        Self.lock.withLock { Self.recorded.append(request) }
        switch Self.handler(request) {
        case let .response(status, body, headers):
            let response = HTTPURLResponse(
                url: request.url!, statusCode: status, httpVersion: "HTTP/1.1", headerFields: headers
            )!
            client?.urlProtocol(self, didReceive: response, cacheStoragePolicy: .notAllowed)
            client?.urlProtocol(self, didLoad: Data(body.utf8))
            client?.urlProtocolDidFinishLoading(self)
        case let .failure(error):
            client?.urlProtocol(self, didFailWithError: error)
        case .hang:
            break
        }
    }
}

/// Minimal HTTP server that answers with a Set-Cookie header, or a 302 for the paths in `redirects`.
private final class LoopbackServer: @unchecked Sendable {
    private let lock = NSLock()
    private let queue = DispatchQueue(label: "LoopbackServer")
    private let listener: NWListener
    private var recorded: [String] = []

    var requests: [String] { lock.withLock { recorded } }
    var port: UInt16 { listener.port?.rawValue ?? 0 }

    private let redirects: [String: String]

    private init(redirects: [String: String]) throws {
        self.redirects = redirects
        listener = try NWListener(using: .tcp, on: .any)
    }

    static func start(redirects: [String: String] = [:]) async throws -> LoopbackServer {
        let server = try LoopbackServer(redirects: redirects)
        server.listener.newConnectionHandler = { [unowned server] connection in
            connection.start(queue: server.queue)
            server.receive(on: connection, buffer: Data())
        }
        try await withCheckedThrowingContinuation { (continuation: CheckedContinuation<Void, Error>) in
            server.listener.stateUpdateHandler = { [unowned server] state in
                switch state {
                case .ready:
                    server.listener.stateUpdateHandler = nil
                    continuation.resume()
                case let .failed(error):
                    server.listener.stateUpdateHandler = nil
                    continuation.resume(throwing: error)
                default:
                    break
                }
            }
            server.listener.start(queue: server.queue)
        }
        return server
    }

    func stop() {
        listener.cancel()
    }

    private func receive(on connection: NWConnection, buffer: Data) {
        connection.receive(minimumIncompleteLength: 1, maximumLength: 65_536) { [self] data, _, isComplete, error in
            var buffer = buffer
            buffer.append(data ?? Data())
            let head = String(decoding: buffer, as: UTF8.self)
            guard head.contains("\r\n\r\n") else {
                if !isComplete, error == nil { receive(on: connection, buffer: buffer) }
                return
            }
            lock.withLock { recorded.append(head) }
            let path = head.split(separator: " ").dropFirst().first.map(String.init) ?? ""
            let status = redirects[path].map { "302 Found\r\nLocation: \($0)" } ?? "200 OK"
            let response = "HTTP/1.1 \(status)\r\nSet-Cookie: session=abc; Path=/\r\n"
                + "Content-Length: 2\r\nConnection: close\r\n\r\n{}"
            connection.send(content: Data(response.utf8), completion: .contentProcessed { _ in connection.cancel() })
        }
    }
}
