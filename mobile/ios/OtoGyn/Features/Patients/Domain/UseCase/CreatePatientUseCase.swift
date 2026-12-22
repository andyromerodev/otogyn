struct CreatePatientUseCase: Sendable {
    private let repository: PatientRepository

    init(repository: PatientRepository) {
        self.repository = repository
    }

    func callAsFunction(_ input: PatientInput) async throws -> Patient {
        try await repository.create(try PatientInputValidator.validate(input))
    }
}
