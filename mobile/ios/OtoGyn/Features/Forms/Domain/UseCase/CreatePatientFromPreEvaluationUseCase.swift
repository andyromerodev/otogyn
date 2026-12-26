struct CreatePatientFromPreEvaluationUseCase: Sendable {
    private let repository: FormsRepository

    init(repository: FormsRepository) {
        self.repository = repository
    }

    func callAsFunction(id: String) async throws -> PreEvaluationPatientCreation {
        try await repository.createPatient(fromPreEvaluation: id)
    }
}
