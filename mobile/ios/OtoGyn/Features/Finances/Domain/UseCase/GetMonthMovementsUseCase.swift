import Foundation

struct GetMonthMovementsUseCase: Sendable {
    private let repository: FinanceRepository

    init(repository: FinanceRepository) {
        self.repository = repository
    }

    /// Payments and expenses of a `yyyy-MM` month, newest first. On the same instant payments go first.
    func callAsFunction(monthKey: String) async throws -> [Movement] {
        let range = try Self.bounds(of: monthKey)
        async let payments = repository.payments(from: range.from, to: range.to)
        async let expenses = repository.expenses(from: range.from, to: range.to)
        let merged = try await payments + expenses
        // `sorted` does not promise to keep ties in order, so the position breaks them.
        return merged.enumerated()
            .sorted { lhs, rhs in
                lhs.element.date == rhs.element.date
                    ? lhs.offset < rhs.offset
                    : lhs.element.date > rhs.element.date
            }
            .map(\.element)
    }

    /// Lima (UTC-5) midnight of the first day up to the last millisecond before the next month.
    private static func bounds(of monthKey: String) throws -> (from: String, to: String) {
        let parts = monthKey.split(separator: "-")
        guard parts.count == 2, let year = Int(parts[0]), let month = Int(parts[1]),
              (1...12).contains(month)
        else { throw AppError.server }
        let next = month == 12 ? (year: year + 1, month: 1) : (year: year, month: month + 1)
        return (
            String(format: "%04d-%02d-01T05:00:00.000Z", year, month),
            String(format: "%04d-%02d-01T04:59:59.999Z", next.year, next.month)
        )
    }
}
