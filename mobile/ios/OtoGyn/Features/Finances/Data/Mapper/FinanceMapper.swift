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
            date: try instant(dto.paidAt)
        )
    }

    static func toDomain(_ dto: ExpenseDto) throws -> Movement {
        Movement(
            id: dto.id,
            kind: .expense,
            description: dto.description,
            amount: dto.amount,
            date: try instant(dto.expenseDate)
        )
    }

    static func toRequest(_ draft: PaymentDraft) -> PaymentRequestDto {
        PaymentRequestDto(
            concept: draft.concept,
            amount: draft.amount,
            method: wire(draft.method),
            // Lima midnight of the chosen day, the same as the web.
            paidAt: "\(draft.paidOn)T05:00:00.000Z",
            patientId: draft.patientId,
            notes: draft.notes
        )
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
