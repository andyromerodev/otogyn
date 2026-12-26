struct RegisterExpenseUseCase: Sendable {
    private let repository: FinanceRepository

    init(repository: FinanceRepository) {
        self.repository = repository
    }

    func callAsFunction(_ draft: ExpenseDraft) async throws {
        try await repository.createExpense(try FinanceValidation.validated(draft, requiresCategory: true))
    }
}
