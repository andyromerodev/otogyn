struct ReviewPresurgicalFormUseCase: Sendable {
    private let repository: FormsRepository

    init(repository: FormsRepository) {
        self.repository = repository
    }

    /// Marks it reviewed and reads it again, as the web does.
    func callAsFunction(id: String) async throws -> PresurgicalForm {
        try await repository.reviewPresurgicalForm(id: id)
        return try await repository.presurgicalForm(id: id)
    }
}
