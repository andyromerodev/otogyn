struct GetPresurgicalFormUseCase: Sendable {
    private let repository: FormsRepository

    init(repository: FormsRepository) {
        self.repository = repository
    }

    func callAsFunction(id: String) async throws -> PresurgicalForm {
        try await repository.presurgicalForm(id: id)
    }
}
