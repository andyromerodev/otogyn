struct FinanceMonthDto: Decodable, Sendable {
    let monthKey: String
    let income: Double
    let expenses: Double
    let balance: Double
}

struct FinanceSummaryDto: Decodable, Sendable {
    let series: [FinanceMonthDto]
}

struct PaymentDto: Decodable, Sendable {
    let id: String
    let patientName: String?
    let amount: Double
    let method: String
    let concept: String
    let paidAt: String
}

struct PaymentPageDto: Decodable, Sendable {
    let items: [PaymentDto]
    let totalPages: Int
}

struct ExpenseDto: Decodable, Sendable {
    let id: String
    let amount: Double
    let description: String
    let expenseDate: String
}

struct ExpensePageDto: Decodable, Sendable {
    let items: [ExpenseDto]
    let totalPages: Int
}

/// Nil optionals are left out of the JSON.
struct PaymentRequestDto: Encodable, Sendable {
    let concept: String
    let amount: Double
    let method: String
    let paidAt: String
    let patientId: String?
    let notes: String?
}
