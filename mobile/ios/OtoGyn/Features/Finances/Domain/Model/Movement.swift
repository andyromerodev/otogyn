import Foundation

enum MovementKind: Equatable, Sendable {
    case payment(patientName: String?, method: PaymentMethod)
    case expense
}

/// Money in (a payment) or out (an expense).
struct Movement: Equatable, Sendable, Identifiable {
    let id: String
    let kind: MovementKind
    /// The concept of a payment or the description of an expense.
    let description: String
    let amount: Double
    let date: Date
    /// What the edit forms start from; `patientId` is of payments and the category of expenses.
    var patientId: String? = nil
    var categoryId: String? = nil
    var categoryName: String? = nil
    var notes: String? = nil
}
