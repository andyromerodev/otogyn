struct HasStoredSessionUseCase: Sendable {
    private let repository: AuthRepository

    init(repository: AuthRepository) {
        self.repository = repository
    }

    func callAsFunction() -> Bool {
        repository.hasStoredSession()
    }
}
