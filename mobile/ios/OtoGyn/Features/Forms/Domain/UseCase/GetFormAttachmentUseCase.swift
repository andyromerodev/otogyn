struct GetFormAttachmentUseCase: Sendable {
    private let repository: FormsRepository

    init(repository: FormsRepository) {
        self.repository = repository
    }

    func callAsFunction(formId: String, key: String) async throws -> FormAttachment {
        try await repository.attachment(formId: formId, key: key)
    }
}
