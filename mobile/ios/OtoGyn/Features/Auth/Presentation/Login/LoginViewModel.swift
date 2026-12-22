@MainActor
final class LoginViewModel: MviViewModel<LoginState, LoginIntent, LoginEffect> {
    private let signIn: SignInUseCase
    private(set) var submitTask: Task<Void, Never>?

    init(signIn: SignInUseCase, message: String? = nil) {
        self.signIn = signIn
        // A notice from the app root: the next attempt replaces it.
        super.init(initialState: LoginState(error: message))
    }

    override func onIntent(_ intent: LoginIntent) {
        switch intent {
        case let .emailChanged(value):
            setState { $0.email = value }
        case let .passwordChanged(value):
            setState { $0.password = value }
        case .submit:
            submit()
        }
    }

    private func submit() {
        guard !state.isLoading else { return }
        setState {
            $0.isLoading = true
            $0.error = nil
        }
        let email = state.email
        let password = state.password

        submitTask = Task {
            do {
                let session = try await signIn(email: email, password: password)
                setState {
                    $0.isLoading = false
                    $0.password = ""
                }
                sendEffect(.signedIn(session))
            } catch {
                setState {
                    $0.isLoading = false
                    $0.error = error is CancellationError ? nil : Self.message(for: error)
                }
            }
        }
    }

    private static func message(for error: Error) -> String {
        switch error as? AppError {
        case .unauthorized:
            "Correo o contraseña incorrectos."
        case .forbidden:
            "Tu usuario fue desactivado. Contacta a la doctora administradora."
        case .network:
            "Sin conexión. Revisa tu internet e inténtalo de nuevo."
        case .validation:
            // The server text can be in English or too technical.
            "No se pudo iniciar sesión. Revisa el correo e inténtalo en unos segundos."
        case .notFound, .server, nil:
            "Ocurrió un error en el servidor. Inténtalo de nuevo."
        }
    }
}
