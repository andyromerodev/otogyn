struct DeleteExpenseUseCase: Sendable {
    private let repository: FinanceRepository

    init(repository: FinanceRepository) {
        self.repository = repository
    }

    func callAsFunction(id: String) async throws {
        try await repository.deleteExpense(id: id)
    }
}
