struct UpdatePatientUseCase: Sendable {
    private let repository: PatientRepository

    init(repository: PatientRepository) {
        self.repository = repository
    }

    func callAsFunction(id: String, _ input: PatientInput) async throws -> Patient {
        try await repository.update(id: id, try PatientInputValidator.validate(input))
    }
}
