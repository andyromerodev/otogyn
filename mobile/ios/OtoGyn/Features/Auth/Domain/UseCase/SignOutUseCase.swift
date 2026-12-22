struct SignOutUseCase: Sendable {
    private let repository: AuthRepository

    init(repository: AuthRepository) {
        self.repository = repository
    }

    func callAsFunction() async throws {
        try await repository.signOut()
    }
}
