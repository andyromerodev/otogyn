import Foundation
import Testing

@testable import OtoGyn

@MainActor
struct LoginViewModelTest {
    private let repository = FakeAuthRepository()

    private func makeViewModel(email: String = "ana@otogyn.test") -> LoginViewModel {
        let viewModel = LoginViewModel(signIn: SignInUseCase(repository: repository))
        viewModel.onIntent(.emailChanged(email))
        viewModel.onIntent(.passwordChanged("secret"))
        return viewModel
    }

    private func submit(failingWith error: Error) async -> LoginViewModel {
        repository.result = .failure(error)
        let viewModel = makeViewModel()
        viewModel.onIntent(.submit)
        await viewModel.submitTask?.value
        return viewModel
    }

    private func expectMessage(_ message: String, for error: Error) async {
        let viewModel = await submit(failingWith: error)

        #expect(viewModel.state.error == message)
        #expect(viewModel.state.isLoading == false)
        #expect(viewModel.pendingEffects.isEmpty)
    }

    @Test
    func submit_success_emitsSignedIn() async {
        let viewModel = makeViewModel(email: "  ana@otogyn.test \n")

        viewModel.onIntent(.submit)
        #expect(viewModel.state.isLoading)
        await viewModel.submitTask?.value

        #expect(repository.signIns.map(\.email) == ["ana@otogyn.test"])
        #expect(repository.signIns.map(\.password) == ["secret"])
        #expect(viewModel.consumeEffects() == [.signedIn(FakeAuthRepository.session)])
        #expect(viewModel.state.isLoading == false)
        #expect(viewModel.state.error == nil)
        #expect(viewModel.state.password == "")
    }

    @Test
    func submit_failure_keepsPassword() async {
        let viewModel = await submit(failingWith: AppError.unauthorized)

        #expect(viewModel.state.password == "secret")
    }

    @Test
    func submit_wrongCredentials_showsMessage() async {
        await expectMessage("Correo o contraseña incorrectos.", for: AppError.unauthorized)
    }

    @Test
    func submit_deactivatedUser_showsMessage() async {
        await expectMessage(
            "Tu usuario fue desactivado. Contacta a la doctora administradora.",
            for: AppError.forbidden
        )
    }

    @Test
    func submit_offline_showsMessage() async {
        await expectMessage("Sin conexión. Revisa tu internet e inténtalo de nuevo.", for: AppError.network)
    }

    @Test
    func submit_otherFailures_showMessage() async {
        let generic = "Ocurrió un error en el servidor. Inténtalo de nuevo."

        await expectMessage(generic, for: AppError.server)
        await expectMessage(generic, for: AppError.notFound)
        await expectMessage(generic, for: TokenStorageError.saveFailed(-34018))
    }

    @Test
    func submit_validationError_showsFixedMessage() async {
        await expectMessage(
            "No se pudo iniciar sesión. Revisa el correo e inténtalo en unos segundos.",
            for: AppError.validation("Too many requests")
        )
    }

    @Test
    func canSubmit_requiresEmailPasswordAndNotLoading() {
        #expect(LoginState(email: "a@otogyn.test", password: "x").canSubmit)
        #expect(!LoginState(email: " \n", password: "x").canSubmit)
        #expect(!LoginState(email: "a@otogyn.test", password: "").canSubmit)
        #expect(!LoginState(email: "a@otogyn.test", password: "x", isLoading: true).canSubmit)
    }

    @Test
    func initialMessage_isShown_andReplacedByTheNextAttempt() async {
        repository.result = .failure(AppError.network)
        let viewModel = LoginViewModel(
            signIn: SignInUseCase(repository: repository),
            message: "Tu sesión venció. Vuelve a entrar."
        )
        #expect(viewModel.state.error == "Tu sesión venció. Vuelve a entrar.")

        viewModel.onIntent(.submit)
        #expect(viewModel.state.error == nil)
        await viewModel.submitTask?.value

        #expect(viewModel.state.error == "Sin conexión. Revisa tu internet e inténtalo de nuevo.")
    }

    @Test
    func typing_keepsError() async {
        let viewModel = await submit(failingWith: AppError.network)
        let message = viewModel.state.error

        viewModel.onIntent(.emailChanged("otra@otogyn.test"))
        viewModel.onIntent(.passwordChanged("otra"))

        #expect(message != nil)
        #expect(viewModel.state.error == message)
    }

    @Test
    func submit_again_clearsPreviousError() async {
        let viewModel = await submit(failingWith: AppError.network)
        repository.result = .success(FakeAuthRepository.session)

        viewModel.onIntent(.submit)

        #expect(viewModel.state.error == nil)
        await viewModel.submitTask?.value
        #expect(viewModel.pendingEffects == [.signedIn(FakeAuthRepository.session)])
    }

    @Test
    func submit_twice_callsUseCaseOnce() async {
        let viewModel = makeViewModel()

        viewModel.onIntent(.submit)
        let first = viewModel.submitTask
        viewModel.onIntent(.submit)
        await first?.value
        await viewModel.submitTask?.value

        #expect(repository.signIns.count == 1)
    }
}

private final class FakeAuthRepository: AuthRepository, @unchecked Sendable {
    static let session = UserSession(userId: "u1", name: "Ana", email: "ana@otogyn.test", role: .assistant)

    var result: Result<UserSession, Error> = .success(FakeAuthRepository.session)
    private(set) var signIns: [(email: String, password: String)] = []

    func signIn(email: String, password: String) async throws -> UserSession {
        signIns.append((email, password))
        return try result.get()
    }

    func signOut() async throws {}
    func currentSession() async throws -> UserSession? { nil }
    func hasStoredSession() -> Bool { false }
}
