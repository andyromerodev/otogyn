struct FinanceRepositoryImpl: FinanceRepository {
    private let remoteDataSource: FinanceRemoteDataSource

    init(remoteDataSource: FinanceRemoteDataSource) {
        self.remoteDataSource = remoteDataSource
    }

    func summary() async throws -> FinanceSummary {
        FinanceMapper.toDomain(try await remoteDataSource.summary())
    }

    func payments(from: String, to: String) async throws -> [Movement] {
        try await everyPage { page in
            let result = try await remoteDataSource.payments(from: from, to: to, page: page)
            return (try result.items.map(FinanceMapper.toDomain), result.totalPages)
        }
    }

    func expenses(from: String, to: String) async throws -> [Movement] {
        try await everyPage { page in
            let result = try await remoteDataSource.expenses(from: from, to: to, page: page)
            return (try result.items.map(FinanceMapper.toDomain), result.totalPages)
        }
    }

    func register(_ draft: PaymentDraft) async throws {
        try await remoteDataSource.createPayment(FinanceMapper.toRequest(draft))
    }

    func updatePayment(id: String, draft: PaymentDraft, keepsDate: Bool) async throws {
        try await remoteDataSource.updatePayment(
            id: id, FinanceMapper.toUpdateRequest(draft, keepsDate: keepsDate)
        )
    }

    func deletePayment(id: String) async throws {
        try await remoteDataSource.deletePayment(id: id)
    }

    func createExpense(_ draft: ExpenseDraft) async throws {
        try await remoteDataSource.createExpense(FinanceMapper.toRequest(draft))
    }

    func updateExpense(id: String, draft: ExpenseDraft, keepsDate: Bool) async throws {
        try await remoteDataSource.updateExpense(
            id: id, FinanceMapper.toUpdateRequest(draft, keepsDate: keepsDate)
        )
    }

    func deleteExpense(id: String) async throws {
        try await remoteDataSource.deleteExpense(id: id)
    }

    func expenseCategories() async throws -> [ExpenseCategory] {
        try await remoteDataSource.expenseCategories().map(FinanceMapper.toDomain)
    }

    private func everyPage(
        _ load: (Int) async throws -> (items: [Movement], totalPages: Int)
    ) async throws -> [Movement] {
        var movements: [Movement] = []
        var page = 1
        while true {
            let result = try await load(page)
            movements += result.items
            // An empty page ends it too, so a wrong total cannot loop forever.
            if page >= result.totalPages || result.items.isEmpty { return movements }
            page += 1
        }
    }
}
