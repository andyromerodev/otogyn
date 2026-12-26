/// `from` and `to` are inclusive ISO instants; both lists come complete, newest first.
protocol FinanceRepository: Sendable {
    func summary() async throws -> FinanceSummary
    func payments(from: String, to: String) async throws -> [Movement]
    func expenses(from: String, to: String) async throws -> [Movement]
    func register(_ draft: PaymentDraft) async throws
    /// With `keepsDate` the stored instant is not touched.
    func updatePayment(id: String, draft: PaymentDraft, keepsDate: Bool) async throws
    func deletePayment(id: String) async throws
    func createExpense(_ draft: ExpenseDraft) async throws
    func updateExpense(id: String, draft: ExpenseDraft, keepsDate: Bool) async throws
    func deleteExpense(id: String) async throws
    /// Only the active ones.
    func expenseCategories() async throws -> [ExpenseCategory]
}
