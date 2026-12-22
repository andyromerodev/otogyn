struct GetCurrentSessionUseCase: Sendable {
    private let repository: AuthRepository

    init(repository: AuthRepository) {
        self.repository = repository
    }

    func callAsFunction() async throws -> UserSession? {
        try await repository.currentSession()
    }
}
