struct ListPresurgicalFormsUseCase: Sendable {
    private let repository: FormsRepository

    init(repository: FormsRepository) {
        self.repository = repository
    }

    func callAsFunction(search: String, filter: FormsFilter, page: Int) async throws -> FormsPage<PresurgicalForm> {
        try await repository.presurgicalForms(search: FormsSearch.normalized(search), filter: filter, page: page)
    }
}
