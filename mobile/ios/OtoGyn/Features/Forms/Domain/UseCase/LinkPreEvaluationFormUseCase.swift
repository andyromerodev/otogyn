struct LinkPreEvaluationFormUseCase: Sendable {
    private let repository: FormsRepository

    init(repository: FormsRepository) {
        self.repository = repository
    }

    func callAsFunction(id: String, patientId: String) async throws -> PreEvaluationForm {
        try await repository.linkPreEvaluation(id: id, patientId: patientId)
    }
}
