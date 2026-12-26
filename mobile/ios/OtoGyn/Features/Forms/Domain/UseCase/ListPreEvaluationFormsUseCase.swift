struct ListPreEvaluationFormsUseCase: Sendable {
    private let repository: FormsRepository

    init(repository: FormsRepository) {
        self.repository = repository
    }

    func callAsFunction(search: String, filter: FormsFilter, page: Int) async throws -> FormsPage<PreEvaluationForm> {
        try await repository.preEvaluations(search: FormsSearch.normalized(search), filter: filter, page: page)
    }
}
