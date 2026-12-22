struct ListPatientsUseCase: Sendable {
    private let repository: PatientRepository

    init(repository: PatientRepository) {
        self.repository = repository
    }

    func callAsFunction(search: String, filter: PatientFilter, page: Int) async throws -> PatientPage {
        try await repository.list(search: search, filter: filter, page: page)
    }
}
