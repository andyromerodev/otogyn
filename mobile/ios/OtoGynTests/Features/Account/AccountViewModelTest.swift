import Testing

@testable import OtoGyn

@MainActor
struct AccountViewModelTest {
    private let repository = FakeSignOutRepository()

    private func makeViewModel(role: UserRole = .assistant) -> AccountViewModel {
        AccountViewModel(
            session: UserSession(userId: "u1", name: "Ana", email: "ana@otogyn.test", role: role),
            signOut: SignOutUseCase(repository: repository)
        )
    }

    @Test
    func signOut_emitsSignedOut() async {
        let viewModel = makeViewModel()

        viewModel.onIntent(.signOut)
        #expect(viewModel.state.isSigningOut)
        await viewModel.signOutTask?.value

        #expect(repository.signOuts == 1)
        #expect(viewModel.consumeEffects() == [.signedOut])
    }

    @Test
    func signOut_whenServerFails_stillEmitsSignedOut() async {
        repository.error = AppError.server
        let viewModel = makeViewModel()

        viewModel.onIntent(.signOut)
        await viewModel.signOutTask?.value

        #expect(viewModel.consumeEffects() == [.signedOut])
    }

    @Test
    func signOut_twice_callsUseCaseOnce() async {
        let viewModel = makeViewModel()

        viewModel.onIntent(.signOut)
        viewModel.onIntent(.signOut)
        await viewModel.signOutTask?.value

        #expect(repository.signOuts == 1)
    }

    @Test
    func openForms_isForBothRoles() {
        for role in [UserRole.adminDoctor, .assistant] {
            let viewModel = makeViewModel(role: role)

            viewModel.onIntent(.openForms)

            #expect(viewModel.state.showsForms)
            #expect(viewModel.consumeEffects() == [.openForms])
        }
    }

    @Test
    func state_showsTheUserAndTheRole() {
        let assistant = makeViewModel().state
        let doctor = makeViewModel(role: .adminDoctor).state

        #expect(assistant.session.name == "Ana")
        #expect(assistant.session.email == "ana@otogyn.test")
        #expect(assistant.roleName == "Asistente")
        #expect(doctor.roleName == "Doctora administradora")
    }

    @Test
    func finances_isOnlyForTheAdminDoctor() {
        #expect(makeViewModel(role: .adminDoctor).state.showsFinances)
        #expect(!makeViewModel(role: .assistant).state.showsFinances)
    }

    @Test
    func openFinances_emitsOnlyForTheAdminDoctor() {
        let doctor = makeViewModel(role: .adminDoctor)
        let assistant = makeViewModel()

        doctor.onIntent(.openFinances)
        assistant.onIntent(.openFinances)

        #expect(doctor.consumeEffects() == [.openFinances])
        #expect(assistant.consumeEffects().isEmpty)
    }
}

private final class FakeSignOutRepository: AuthRepository, @unchecked Sendable {
    var error: Error?
    private(set) var signOuts = 0

    func signIn(email: String, password: String) async throws -> UserSession { throw AppError.server }
    func currentSession() async throws -> UserSession? { nil }
    func hasStoredSession() -> Bool { false }

    func signOut() async throws {
        signOuts += 1
        if let error { throw error }
    }
}
