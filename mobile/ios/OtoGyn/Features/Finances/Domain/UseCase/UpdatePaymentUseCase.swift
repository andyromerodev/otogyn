struct UpdatePaymentUseCase: Sendable {
    private let repository: FinanceRepository

    init(repository: FinanceRepository) {
        self.repository = repository
    }

    func callAsFunction(id: String, draft: PaymentDraft, keepsDate: Bool) async throws {
        try await repository.updatePayment(
            id: id, draft: try FinanceValidation.validated(draft), keepsDate: keepsDate
        )
    }
}
