struct DeletePreEvaluationFormUseCase: Sendable {
    private let repository: FormsRepository

    init(repository: FormsRepository) {
        self.repository = repository
    }

    func callAsFunction(id: String) async throws {
        try await repository.deletePreEvaluation(id: id)
    }
}
