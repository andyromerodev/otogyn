import Foundation
import Testing

@testable import OtoGyn

@Suite(.serialized)
struct AuthRemoteDataSourceTest {
    private let dataSource: AuthRemoteDataSourceImpl

    init() {
        AuthStubURLProtocol.reset()
        let configuration = ApiClient.defaultConfiguration()
        configuration.protocolClasses = [AuthStubURLProtocol.self]
        dataSource = AuthRemoteDataSourceImpl(
            apiClient: ApiClient(
                baseUrl: "https://auth.test",
                tokenStorage: StoredTokenStorage(),
                onSessionExpired: {},
                configuration: configuration
            )
        )
    }

    @Test
    func signIn_postsCredentialsWithoutToken_andReturnsHeader() async throws {
        AuthStubURLProtocol.headers = ["set-auth-token": "abc.def%3D"]

        let token = try await dataSource.signIn(
            SignInRequestDto(email: "ana@otogyn.test", password: "secret", rememberMe: true)
        )

        #expect(token == "abc.def%3D")
        let request = try #require(AuthStubURLProtocol.requests.first)
        #expect(request.httpMethod == "POST")
        #expect(request.url?.path() == "/api/auth/sign-in/email")
        #expect(request.value(forHTTPHeaderField: "Authorization") == nil)
        let body = try #require(AuthStubURLProtocol.bodies.first)
        let json = try #require(try JSONSerialization.jsonObject(with: body) as? [String: Any])
        #expect(json["email"] as? String == "ana@otogyn.test")
        #expect(json["password"] as? String == "secret")
        #expect(json["rememberMe"] as? Bool == true)
    }

    @Test
    func signOut_postsWithToken() async throws {
        try await dataSource.signOut()

        let request = try #require(AuthStubURLProtocol.requests.first)
        #expect(request.httpMethod == "POST")
        #expect(request.url?.path() == "/api/auth/sign-out")
        #expect(request.value(forHTTPHeaderField: "Authorization") == "Bearer stored")
    }

    @Test
    func sessionContext_decodesResponse() async throws {
        AuthStubURLProtocol.body = """
        {"userId":"u1","organizationId":"o1","role":"assistant","name":"Ana","email":"ana@otogyn.test"}
        """

        let dto = try await dataSource.sessionContext()

        #expect(dto.userId == "u1")
        #expect(dto.role == "assistant")
        #expect(dto.name == "Ana")
        #expect(dto.email == "ana@otogyn.test")
        #expect(AuthStubURLProtocol.requests.first?.url?.path() == "/api/auth/session-context")
    }

    @Test
    func sessionContext_invalidJson_throwsServer() async {
        for body in ["<html>", "{}", "", #"{"userId":"u1","role":"assistant"}"#] {
            AuthStubURLProtocol.body = body

            await #expect(throws: AppError.server) { _ = try await dataSource.sessionContext() }
        }
    }
}

private struct StoredTokenStorage: TokenStorage {
    func read() -> String? { "stored" }
    func save(_ token: String) throws {}
    func clear() {}
    func clear(ifEquals token: String) -> Bool { false }
}

private final class AuthStubURLProtocol: URLProtocol {
    private static let lock = NSLock()
    nonisolated(unsafe) private static var recorded: [(URLRequest, Data)] = []
    nonisolated(unsafe) static var body = "{}"
    nonisolated(unsafe) static var headers: [String: String] = [:]

    static var requests: [URLRequest] { lock.withLock { recorded.map(\.0) } }
    static var bodies: [Data] { lock.withLock { recorded.map(\.1) } }

    static func reset() {
        lock.withLock { recorded = [] }
        body = "{}"
        headers = [:]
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
            url: request.url!, statusCode: 200, httpVersion: "HTTP/1.1", headerFields: Self.headers
        )!
        client?.urlProtocol(self, didReceive: response, cacheStoragePolicy: .notAllowed)
        client?.urlProtocol(self, didLoad: Data(Self.body.utf8))
        client?.urlProtocolDidFinishLoading(self)
    }
}
