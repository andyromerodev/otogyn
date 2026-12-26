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
    let patientId: String?
    let patientName: String?
    let amount: Double
    let method: String
    let concept: String
    let paidAt: String
    let notes: String?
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
    let categoryId: String?
    let categoryName: String?
    let notes: String?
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

/// A nil date is left out; a nil patient or notes is sent as `null`, which clears it.
/// The appointment and consultation are never sent, so the server keeps them.
struct PaymentUpdateRequestDto: Encodable, Sendable {
    let concept: String
    let amount: Double
    let method: String
    let paidAt: String?
    let patientId: String?
    let notes: String?

    private enum CodingKeys: String, CodingKey {
        case concept, amount, method, paidAt, patientId, notes
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(concept, forKey: .concept)
        try container.encode(amount, forKey: .amount)
        try container.encode(method, forKey: .method)
        try container.encodeIfPresent(paidAt, forKey: .paidAt)
        try container.encode(patientId, forKey: .patientId)
        try container.encode(notes, forKey: .notes)
    }
}

/// Nil notes are left out of the JSON.
struct ExpenseRequestDto: Encodable, Sendable {
    let categoryId: String
    let amount: Double
    let description: String
    let expenseDate: String
    let notes: String?
}

/// A nil category or date is left out; nil notes are sent as `null`.
struct ExpenseUpdateRequestDto: Encodable, Sendable {
    let description: String
    let categoryId: String?
    let amount: Double
    let expenseDate: String?
    let notes: String?

    private enum CodingKeys: String, CodingKey {
        case description, categoryId, amount, expenseDate, notes
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(description, forKey: .description)
        try container.encodeIfPresent(categoryId, forKey: .categoryId)
        try container.encode(amount, forKey: .amount)
        try container.encodeIfPresent(expenseDate, forKey: .expenseDate)
        try container.encode(notes, forKey: .notes)
    }
}

struct ExpenseCategoryDto: Decodable, Sendable {
    let id: String
    let name: String
}
