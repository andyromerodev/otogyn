@MainActor
final class AccountViewModel: MviViewModel<AccountState, AccountIntent, AccountEffect> {
    private let signOut: SignOutUseCase
    private(set) var signOutTask: Task<Void, Never>?

    init(session: UserSession, signOut: SignOutUseCase) {
        self.signOut = signOut
        super.init(initialState: AccountState(session: session))
    }

    override func onIntent(_ intent: AccountIntent) {
        switch intent {
        case .openFinances:
            guard state.showsFinances else { return }
            sendEffect(.openFinances)
        case .openForms:
            guard state.showsForms else { return }
            sendEffect(.openForms)
        case .signOut:
            guard !state.isSigningOut else { return }
            setState { $0.isSigningOut = true }
            signOutTask = Task {
                // The token is gone even when this fails, so the user leaves anyway.
                try? await signOut()
                sendEffect(.signedOut)
            }
        }
    }
}
