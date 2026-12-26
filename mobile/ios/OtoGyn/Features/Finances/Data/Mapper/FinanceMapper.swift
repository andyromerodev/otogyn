import Foundation

enum FinanceMapper {
    static func toDomain(_ dto: FinanceSummaryDto) -> FinanceSummary {
        FinanceSummary(months: dto.series.map {
            FinanceMonth(monthKey: $0.monthKey, income: $0.income, expenses: $0.expenses, balance: $0.balance)
        })
    }

    static func toDomain(_ dto: PaymentDto) throws -> Movement {
        guard let method = PaymentMethod.allCases.first(where: { wire($0) == dto.method }) else {
            throw AppError.server
        }
        return Movement(
            id: dto.id,
            kind: .payment(patientName: dto.patientName, method: method),
            description: dto.concept,
            amount: dto.amount,
            date: try instant(dto.paidAt),
            patientId: dto.patientId,
            notes: dto.notes
        )
    }

    static func toDomain(_ dto: ExpenseDto) throws -> Movement {
        Movement(
            id: dto.id,
            kind: .expense,
            description: dto.description,
            amount: dto.amount,
            date: try instant(dto.expenseDate),
            categoryId: dto.categoryId,
            categoryName: dto.categoryName,
            notes: dto.notes
        )
    }

    static func toRequest(_ draft: PaymentDraft) -> PaymentRequestDto {
        PaymentRequestDto(
            concept: draft.concept,
            amount: draft.amount,
            method: wire(draft.method),
            paidAt: limaMidnight(draft.paidOn),
            patientId: draft.patientId,
            notes: draft.notes
        )
    }

    static func toUpdateRequest(_ draft: PaymentDraft, keepsDate: Bool) -> PaymentUpdateRequestDto {
        PaymentUpdateRequestDto(
            concept: draft.concept,
            amount: draft.amount,
            method: wire(draft.method),
            paidAt: keepsDate ? nil : limaMidnight(draft.paidOn),
            patientId: draft.patientId,
            notes: draft.notes
        )
    }

    static func toRequest(_ draft: ExpenseDraft) throws -> ExpenseRequestDto {
        // The use case already asked for it.
        guard let categoryId = draft.categoryId else {
            throw AppError.validation("Selecciona una categoría.")
        }
        return ExpenseRequestDto(
            categoryId: categoryId,
            amount: draft.amount,
            description: draft.description,
            expenseDate: limaMidnight(draft.spentOn),
            notes: draft.notes
        )
    }

    static func toUpdateRequest(_ draft: ExpenseDraft, keepsDate: Bool) -> ExpenseUpdateRequestDto {
        ExpenseUpdateRequestDto(
            description: draft.description,
            categoryId: draft.categoryId,
            amount: draft.amount,
            expenseDate: keepsDate ? nil : limaMidnight(draft.spentOn),
            notes: draft.notes
        )
    }

    static func toDomain(_ dto: ExpenseCategoryDto) -> ExpenseCategory {
        ExpenseCategory(id: dto.id, name: dto.name)
    }

    /// Lima midnight of the chosen day, the same as the web.
    private static func limaMidnight(_ day: String) -> String {
        "\(day)T05:00:00.000Z"
    }

    private static func wire(_ method: PaymentMethod) -> String {
        switch method {
        case .cash: "efectivo"
        case .card: "tarjeta"
        case .transfer: "transferencia"
        }
    }

    private static func instant(_ value: String) throws -> Date {
        let formatter = ISO8601DateFormatter()
        formatter.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        if let date = formatter.date(from: value) {
            return date
        }
        formatter.formatOptions = [.withInternetDateTime]
        guard let date = formatter.date(from: value) else { throw AppError.server }
        return date
    }
}
