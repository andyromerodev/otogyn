struct GetFinanceSummaryUseCase: Sendable {
    private let repository: FinanceRepository

    init(repository: FinanceRepository) {
        self.repository = repository
    }

    func callAsFunction() async throws -> FinanceSummary {
        try await repository.summary()
    }
}
