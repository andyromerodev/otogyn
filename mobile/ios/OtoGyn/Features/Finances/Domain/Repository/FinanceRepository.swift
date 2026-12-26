/// `from` and `to` are inclusive ISO instants; both lists come complete, newest first.
protocol FinanceRepository: Sendable {
    func summary() async throws -> FinanceSummary
    func payments(from: String, to: String) async throws -> [Movement]
    func expenses(from: String, to: String) async throws -> [Movement]
    func register(_ draft: PaymentDraft) async throws
}
