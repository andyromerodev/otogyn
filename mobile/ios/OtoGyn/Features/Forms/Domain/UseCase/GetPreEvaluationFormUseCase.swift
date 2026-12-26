struct GetPreEvaluationFormUseCase: Sendable {
    private let repository: FormsRepository

    init(repository: FormsRepository) {
        self.repository = repository
    }

    func callAsFunction(id: String) async throws -> PreEvaluationForm {
        try await repository.preEvaluation(id: id)
    }
}
