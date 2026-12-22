@MainActor
final class AppRootViewModel: MviViewModel<AppRootState, AppRootIntent, Never> {
    private static let expiredMessage = "Tu sesión venció. Vuelve a entrar."

    private let getCurrentSession: GetCurrentSessionUseCase
    private let signOut: SignOutUseCase
    private let hasStoredSession: HasStoredSessionUseCase
    private(set) var startTask: Task<Void, Never>?

    init(
        getCurrentSession: GetCurrentSessionUseCase,
        signOut: SignOutUseCase,
        hasStoredSession: HasStoredSessionUseCase,
        sessionManager: SessionManager
    ) {
        self.getCurrentSession = getCurrentSession
        self.signOut = signOut
        self.hasStoredSession = hasStoredSession
        super.init(initialState: .loading)

        let expired = sessionManager.expired
        Task { [weak self] in
            for await _ in expired {
                self?.handleSessionExpired()
            }
        }
    }

    override func onIntent(_ intent: AppRootIntent) {
        switch intent {
        case .start:
            // Only the first one loads: the view can ask again when it reappears.
            if startTask == nil {
                load()
            }
        case .retry:
            if case .failed = state {
                load()
            }
        case let .signedIn(session):
            setState { $0 = .signedIn(session) }
        case .signedOut:
            // An expiry message already on screen stays.
            if case .signedOut = state { return }
            setState { $0 = .signedOut(message: nil) }
        }
    }

    /// Runs on every expiry notice. A stale one, after a newer login saved a token, is ignored.
    func handleSessionExpired() {
        guard case .signedIn = state, !hasStoredSession() else { return }
        setState { $0 = .signedOut(message: Self.expiredMessage) }
    }

    private func load() {
        setState { $0 = .loading }
        startTask = Task {
            let next = await resolveSession()
            setState { $0 = next }
        }
    }

    private func resolveSession() async -> AppRootState {
        do {
            guard let session = try await getCurrentSession() else { return .signedOut(message: nil) }
            return .signedIn(session)
        } catch {
            switch error as? AppError {
            case .unauthorized:
                return .signedOut(message: Self.expiredMessage)
            case .forbidden:
                // The user is leaving either way: a failed sign-out changes nothing.
                try? await signOut()
                return .signedOut(message: "Tu usuario fue desactivado. Contacta a la doctora administradora.")
            case .network:
                return .failed(message: "Sin conexión. Revisa tu internet e inténtalo de nuevo.")
            default:
                return .failed(message: "Ocurrió un error en el servidor. Inténtalo de nuevo.")
            }
        }
    }
}
