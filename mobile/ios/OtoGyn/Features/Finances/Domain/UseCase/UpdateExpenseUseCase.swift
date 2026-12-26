struct UpdateExpenseUseCase: Sendable {
    private let repository: FinanceRepository

    init(repository: FinanceRepository) {
        self.repository = repository
    }

    func callAsFunction(id: String, draft: ExpenseDraft, keepsDate: Bool) async throws {
        try await repository.updateExpense(
            id: id, draft: try FinanceValidation.validated(draft), keepsDate: keepsDate
        )
    }
}
