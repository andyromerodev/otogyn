struct ListExpenseCategoriesUseCase: Sendable {
    private let repository: FinanceRepository

    init(repository: FinanceRepository) {
        self.repository = repository
    }

    func callAsFunction() async throws -> [ExpenseCategory] {
        try await repository.expenseCategories()
    }
}
