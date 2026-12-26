import Foundation
import Testing

@testable import OtoGyn

struct FinanceMapperTest {
    private func decode<Body: Decodable>(_ json: String) throws -> Body {
        try JSONDecoder().decode(Body.self, from: Data(json.utf8))
    }

    @Test
    func summary_keepsTheSeriesOrder() throws {
        let dto: FinanceSummaryDto = try decode("""
        {"monthKey":"2026-12","series":[
        {"monthKey":"2026-11","monthLabel":"noviembre","income":10,"expenses":4,"balance":6},
        {"monthKey":"2026-12","monthLabel":"diciembre","income":20.5,"expenses":0,"balance":20.5}]}
        """)

        #expect(FinanceMapper.toDomain(dto) == FinanceSummary(months: [
            FinanceMonth(monthKey: "2026-11", income: 10, expenses: 4, balance: 6),
            FinanceMonth(monthKey: "2026-12", income: 20.5, expenses: 0, balance: 20.5),
        ]))
    }

    @Test
    func payment_becomesAMovement() throws {
        let dto: PaymentDto = try decode("""
        {"id":"p1","patientName":null,"amount":150,"method":"tarjeta","concept":"Consulta",
        "paidAt":"2026-12-01T05:00:00.000Z"}
        """)

        #expect(try FinanceMapper.toDomain(dto) == Movement(
            id: "p1", kind: .payment(patientName: nil, method: .card),
            description: "Consulta", amount: 150, date: FinanceFixtures.date("2026-12-01T05:00:00Z")
        ))
    }

    @Test
    func expense_becomesAMovement() throws {
        let dto: ExpenseDto = try decode("""
        {"id":"e1","amount":900,"description":"Alquiler","expenseDate":"2026-12-01T05:00:00Z","categoryName":"Local"}
        """)

        var expected = FinanceFixtures.expense("e1", "2026-12-01T05:00:00Z")
        expected.categoryName = "Local"
        #expect(try FinanceMapper.toDomain(dto) == expected)
    }

    @Test
    func movements_keepWhatTheEditFormsNeed() throws {
        let payment: PaymentDto = try decode("""
        {"id":"p1","patientId":"pa","patientName":"Ana","amount":1,"method":"efectivo","concept":"c",
        "notes":"n","paidAt":"2026-12-01T05:00:00.000Z"}
        """)
        let expense: ExpenseDto = try decode("""
        {"id":"e1","categoryId":"c1","categoryName":"Local","amount":1,"description":"d","notes":"m",
        "expenseDate":"2026-12-01T05:00:00.000Z"}
        """)

        let paid = try FinanceMapper.toDomain(payment)
        let spent = try FinanceMapper.toDomain(expense)

        #expect(paid.patientId == "pa")
        #expect(paid.notes == "n")
        #expect(spent.categoryId == "c1")
        #expect(spent.categoryName == "Local")
        #expect(spent.notes == "m")
    }

    @Test
    func unknownMethodOrDate_isAServerError() throws {
        let method: PaymentDto = try decode(
            #"{"id":"p","amount":1,"method":"yape","concept":"c","paidAt":"2026-12-01T05:00:00.000Z"}"#
        )
        let date: ExpenseDto = try decode(#"{"id":"e","amount":1,"description":"d","expenseDate":"ayer"}"#)

        #expect(throws: AppError.server) { try FinanceMapper.toDomain(method) }
        #expect(throws: AppError.server) { try FinanceMapper.toDomain(date) }
    }

    @Test
    func draft_isSentAtLimaMidnight() {
        let request = FinanceMapper.toRequest(PaymentDraft(
            concept: "Consulta", amount: 150, method: .cash, paidOn: "2026-12-03",
            patientId: nil, notes: nil
        ))

        #expect(request.paidAt == "2026-12-03T05:00:00.000Z")
        #expect(request.method == "efectivo")
    }
}
