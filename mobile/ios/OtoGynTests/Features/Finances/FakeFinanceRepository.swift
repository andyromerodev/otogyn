import Foundation

@testable import OtoGyn

final class FakeFinanceRepository: FinanceRepository, @unchecked Sendable {
    var summaryResult: Result<FinanceSummary, Error> = .success(FinanceSummary(months: []))
    var paymentsResult: Result<[Movement], Error> = .success([])
    var expensesResult: Result<[Movement], Error> = .success([])
    var registerError: Error?
    private(set) var paymentRanges: [[String]] = []
    private(set) var expenseRanges: [[String]] = []
    private(set) var registered: [PaymentDraft] = []
    private(set) var summaryCalls = 0
    var changeError: Error?
    var categoriesResult: Result<[ExpenseCategory], Error> = .success([])
    private(set) var updatedPayments: [PaymentUpdate] = []
    private(set) var updatedExpenses: [ExpenseUpdate] = []
    private(set) var deletedPayments: [String] = []
    private(set) var deletedExpenses: [String] = []
    private(set) var createdExpenses: [ExpenseDraft] = []

    struct PaymentUpdate: Equatable {
        let id: String
        let draft: PaymentDraft
        let keepsDate: Bool
    }

    struct ExpenseUpdate: Equatable {
        let id: String
        let draft: ExpenseDraft
        let keepsDate: Bool
    }

    func createExpense(_ draft: ExpenseDraft) async throws {
        createdExpenses.append(draft)
        if let changeError { throw changeError }
    }

    func updatePayment(id: String, draft: PaymentDraft, keepsDate: Bool) async throws {
        updatedPayments.append(PaymentUpdate(id: id, draft: draft, keepsDate: keepsDate))
        if let changeError { throw changeError }
    }

    func deletePayment(id: String) async throws {
        deletedPayments.append(id)
        if let changeError { throw changeError }
    }

    func updateExpense(id: String, draft: ExpenseDraft, keepsDate: Bool) async throws {
        updatedExpenses.append(ExpenseUpdate(id: id, draft: draft, keepsDate: keepsDate))
        if let changeError { throw changeError }
    }

    func deleteExpense(id: String) async throws {
        deletedExpenses.append(id)
        if let changeError { throw changeError }
    }

    func expenseCategories() async throws -> [ExpenseCategory] {
        try categoriesResult.get()
    }

    func summary() async throws -> FinanceSummary {
        summaryCalls += 1
        return try summaryResult.get()
    }

    func payments(from: String, to: String) async throws -> [Movement] {
        paymentRanges.append([from, to])
        return try paymentsResult.get()
    }

    func expenses(from: String, to: String) async throws -> [Movement] {
        expenseRanges.append([from, to])
        return try expensesResult.get()
    }

    func register(_ draft: PaymentDraft) async throws {
        registered.append(draft)
        if let registerError { throw registerError }
    }
}

enum FinanceFixtures {
    static func summary() -> FinanceSummary {
        FinanceSummary(months: [
            FinanceMonth(monthKey: "2026-09", income: 100, expenses: 50, balance: 50),
            FinanceMonth(monthKey: "2026-10", income: 1000, expenses: 500, balance: 500),
            FinanceMonth(monthKey: "2026-11", income: 4000, expenses: 880, balance: 3120),
            FinanceMonth(monthKey: "2026-12", income: 4430, expenses: 900, balance: 3530),
        ])
    }

    static func date(_ iso: String) -> Date {
        ISO8601DateFormatter().date(from: iso)!
    }

    static func payment(_ id: String, _ iso: String) -> Movement {
        Movement(
            id: id, kind: .payment(patientName: nil, method: .cash),
            description: "Consulta", amount: 150, date: date(iso)
        )
    }

    static func expense(_ id: String, _ iso: String) -> Movement {
        Movement(id: id, kind: .expense, description: "Alquiler", amount: 900, date: date(iso))
    }
}
