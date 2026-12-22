import Foundation
import Testing

@testable import OtoGyn

@MainActor
struct AppRootViewModelTest {
    private let repository = FakeSessionRepository()
    private let sessionManager = SessionManager()

    private let session = UserSession(userId: "u1", name: "Ana", email: "ana@otogyn.test", role: .assistant)
    private let expiredMessage = "Tu sesión venció. Vuelve a entrar."

    private func makeViewModel() -> AppRootViewModel {
        AppRootViewModel(
            getCurrentSession: GetCurrentSessionUseCase(repository: repository),
            signOut: SignOutUseCase(repository: repository),
            hasStoredSession: HasStoredSessionUseCase(repository: repository),
            sessionManager: sessionManager
        )
    }

    private func start(_ viewModel: AppRootViewModel) async {
        viewModel.onIntent(.start)
        await viewModel.startTask?.value
    }

    private func signedInViewModel() async -> AppRootViewModel {
        repository.hasToken = true
        repository.result = .success(session)
        let viewModel = makeViewModel()
        await start(viewModel)
        return viewModel
    }

    @Test
    func start_withoutToken_isSignedOut() async {
        repository.result = .success(nil)
        let viewModel = makeViewModel()
        #expect(viewModel.state == .loading)

        await start(viewModel)

        #expect(viewModel.state == .signedOut(message: nil))
    }

    @Test
    func start_withValidToken_isSignedIn() async {
        let viewModel = await signedInViewModel()

        #expect(viewModel.state == .signedIn(session))
    }

    @Test
    func start_offlineWithToken_isFailed_andRetryWorks() async {
        repository.hasToken = true
        repository.result = .failure(AppError.network)
        let viewModel = makeViewModel()

        await start(viewModel)

        #expect(viewModel.state == .failed(message: "Sin conexión. Revisa tu internet e inténtalo de nuevo."))
        #expect(repository.hasToken)
        #expect(repository.signOuts == 0)

        repository.result = .success(session)
        viewModel.onIntent(.retry)
        #expect(viewModel.state == .loading)
        await viewModel.startTask?.value

        #expect(viewModel.state == .signedIn(session))
    }

    @Test
    func start_serverError_isFailed() async {
        repository.hasToken = true
        repository.result = .failure(AppError.server)
        let viewModel = makeViewModel()

        await start(viewModel)

        #expect(viewModel.state == .failed(message: "Ocurrió un error en el servidor. Inténtalo de nuevo."))
        #expect(repository.hasToken)
        #expect(repository.signOuts == 0)
    }

    @Test
    func start_unauthorized_isSignedOut() async {
        repository.result = .failure(AppError.unauthorized)
        let viewModel = makeViewModel()

        await start(viewModel)

        #expect(viewModel.state == .signedOut(message: expiredMessage))
    }

    @Test
    func start_deactivatedUser_isSignedOutWithMessage() async {
        repository.hasToken = true
        repository.result = .failure(AppError.forbidden)
        let viewModel = makeViewModel()

        await start(viewModel)

        #expect(
            viewModel.state
                == .signedOut(message: "Tu usuario fue desactivado. Contacta a la doctora administradora.")
        )
        #expect(repository.signOuts == 1)
    }

    @Test
    func start_twice_loadsOnce() async {
        repository.result = .success(nil)
        let viewModel = makeViewModel()

        viewModel.onIntent(.start)
        viewModel.onIntent(.start)
        await viewModel.startTask?.value
        await start(viewModel)

        #expect(repository.calls == 1)
    }

    @Test
    func sessionExpired_showsMessage() async {
        let viewModel = await signedInViewModel()

        repository.hasToken = false
        let sessionManager = sessionManager
        await Task.detached { sessionManager.notifyExpired() }.value
        await waitUntil { viewModel.state != .signedIn(session) }

        #expect(viewModel.state == .signedOut(message: expiredMessage))
    }

    @Test
    func sessionExpired_whileSignedOut_isIgnored() async {
        repository.result = .success(nil)
        let viewModel = makeViewModel()
        await start(viewModel)

        viewModel.handleSessionExpired()

        #expect(viewModel.state == .signedOut(message: nil))
    }

    @Test
    func sessionExpired_afterNewerLogin_isIgnored() async {
        let viewModel = await signedInViewModel()
        repository.hasToken = true

        viewModel.handleSessionExpired()

        #expect(viewModel.state == .signedIn(session))
    }

    @Test
    func sessionExpired_whileLoading_isIgnored() {
        let viewModel = makeViewModel()

        viewModel.handleSessionExpired()

        #expect(viewModel.state == .loading)
    }

    @Test
    func signedIn_isSignedIn() {
        let viewModel = makeViewModel()

        viewModel.onIntent(.signedIn(session))

        #expect(viewModel.state == .signedIn(session))
    }

    @Test
    func signedOut_keepsTheExpirationMessage() async {
        let viewModel = await signedInViewModel()
        repository.hasToken = false
        viewModel.handleSessionExpired()

        viewModel.onIntent(.signedOut)

        #expect(viewModel.state == .signedOut(message: expiredMessage))
    }

    @Test
    func signedOut_hasNoMessage() async {
        let viewModel = await signedInViewModel()

        viewModel.onIntent(.signedOut)

        #expect(viewModel.state == .signedOut(message: nil))
    }

    private func waitUntil(_ condition: () -> Bool) async {
        for _ in 0..<200 where !condition() {
            try? await Task.sleep(for: .milliseconds(10))
        }
    }
}

private final class FakeSessionRepository: AuthRepository, @unchecked Sendable {
    var result: Result<UserSession?, Error> = .success(nil)
    var hasToken = false
    private(set) var calls = 0
    private(set) var signOuts = 0

    func signIn(email: String, password: String) async throws -> UserSession { throw AppError.server }
    func hasStoredSession() -> Bool { hasToken }

    func signOut() async throws {
        signOuts += 1
        hasToken = false
    }

    func currentSession() async throws -> UserSession? {
        calls += 1
        return try result.get()
    }
}
