@MainActor
struct AccountContainer {
    private let signOut: SignOutUseCase

    init(signOut: SignOutUseCase) {
        self.signOut = signOut
    }

    func makeAccountViewModel(session: UserSession) -> AccountViewModel {
        AccountViewModel(session: session, signOut: signOut)
    }
}
