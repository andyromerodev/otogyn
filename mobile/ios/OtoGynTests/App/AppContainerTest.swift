import Foundation
import Testing

@testable import OtoGyn

@MainActor
struct AppContainerTest {
    private let defaultsName = "com.tamayoclinic.otogyn.tests.\(UUID().uuidString)"
    private let tokenStorage = ContainerTokenStorage()

    private func makeContainer(defaults: UserDefaults) -> AppContainer {
        let configuration = ApiClient.defaultConfiguration()
        configuration.protocolClasses = [UnauthorizedURLProtocol.self]
        return AppContainer(
            baseUrl: "https://api.test",
            tokenStorage: tokenStorage,
            defaults: defaults,
            configuration: configuration
        )
    }

    @Test
    func firstLaunch_clearsTheTokenLeftByAPreviousInstall() throws {
        let defaults = try #require(UserDefaults(suiteName: defaultsName))
        defer { defaults.removePersistentDomain(forName: defaultsName) }
        tokenStorage.save("old")

        _ = makeContainer(defaults: defaults)

        #expect(tokenStorage.read() == nil)
    }

    @Test
    func laterLaunches_keepTheToken() throws {
        let defaults = try #require(UserDefaults(suiteName: defaultsName))
        defer { defaults.removePersistentDomain(forName: defaultsName) }
        _ = makeContainer(defaults: defaults)
        tokenStorage.save("t1")

        _ = makeContainer(defaults: defaults)

        #expect(tokenStorage.read() == "t1")
    }

    @Test
    func expiredToken_reachesTheSessionManager() async throws {
        let defaults = try #require(UserDefaults(suiteName: defaultsName))
        defer { defaults.removePersistentDomain(forName: defaultsName) }
        let container = makeContainer(defaults: defaults)
        tokenStorage.save("t1")

        _ = try? await container.auth.getCurrentSession()

        // The stream buffers the event. The deadline keeps a missing one from hanging the run.
        let expired = container.sessionManager.expired
        let received = Task {
            for await _ in expired { return true }
            return false
        }
        let deadline = Task {
            try await Task.sleep(for: .seconds(2))
            received.cancel()
        }
        #expect(await received.value)
        deadline.cancel()
        #expect(tokenStorage.read() == nil)
    }
}

private final class ContainerTokenStorage: TokenStorage, @unchecked Sendable {
    private var token: String?

    func read() -> String? { token }
    func save(_ token: String) { self.token = token }
    func clear() { token = nil }

    func clear(ifEquals token: String) -> Bool {
        guard self.token == token else { return false }
        self.token = nil
        return true
    }
}

/// Answers 401 to everything, without touching the network.
private final class UnauthorizedURLProtocol: URLProtocol {
    override class func canInit(with request: URLRequest) -> Bool { true }
    override class func canonicalRequest(for request: URLRequest) -> URLRequest { request }

    override func startLoading() {
        guard let url = request.url,
              let response = HTTPURLResponse(url: url, statusCode: 401, httpVersion: nil, headerFields: nil)
        else { return }
        client?.urlProtocol(self, didReceive: response, cacheStoragePolicy: .notAllowed)
        client?.urlProtocol(self, didLoad: Data("{}".utf8))
        client?.urlProtocolDidFinishLoading(self)
    }

    override func stopLoading() {}
}
