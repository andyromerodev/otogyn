struct GetPatientDetailUseCase: Sendable {
    private let repository: PatientRepository

    init(repository: PatientRepository) {
        self.repository = repository
    }

    func callAsFunction(id: String) async throws -> Patient {
        try await repository.detail(id: id)
    }
}
