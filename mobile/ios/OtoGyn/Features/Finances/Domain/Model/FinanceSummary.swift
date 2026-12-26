struct FinanceMonth: Equatable, Sendable {
    /// `yyyy-MM`.
    let monthKey: String
    let income: Double
    let expenses: Double
    let balance: Double
}

struct FinanceSummary: Equatable, Sendable {
    /// Oldest first; the last one is the current month.
    let months: [FinanceMonth]
}
