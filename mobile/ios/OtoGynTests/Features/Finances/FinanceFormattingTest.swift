import SwiftUI
import Testing

@testable import OtoGyn

struct FinanceFormattingTest {
    @Test
    func money_usesCommaThousandsAndDotDecimals() {
        #expect(FinanceFormatting.money(1234.5) == "S/ 1,234.50")
        #expect(FinanceFormatting.money(0) == "S/ 0.00")
        #expect(FinanceFormatting.money(999) == "S/ 999.00")
        #expect(FinanceFormatting.money(99_999_999.99) == "S/ 99,999,999.99")
        #expect(FinanceFormatting.money(-100) == "- S/ 100.00")
    }

    @Test
    func signedMoney_prefixesTheSign() {
        #expect(FinanceFormatting.movementAmount(FinanceFixtures.payment("p", "2026-12-01T05:00:00Z")) == "+ S/ 150.00")
        #expect(FinanceFormatting.movementAmount(FinanceFixtures.expense("e", "2026-12-01T05:00:00Z")) == "- S/ 900.00")
    }

    @Test
    func monthNames_areSpanish() {
        #expect(FinanceFormatting.monthName("2026-12") == "Diciembre")
        #expect(FinanceFormatting.monthName("2026-01") == "Enero")
        #expect(FinanceFormatting.monthName("bad") == "bad")
    }

    @Test
    func delta_comparesWithThePreviousMonth() {
        #expect(
            FinanceFormatting.delta(balance: 3530, previousBalance: 3120, previousMonthKey: "2026-11")
                == "+ S/ 410.00 vs noviembre"
        )
        #expect(
            FinanceFormatting.delta(balance: 100, previousBalance: 1300, previousMonthKey: "2026-10")
                == "- S/ 1,200.00 vs octubre"
        )
    }

    @Test
    func subtitles_followTheRowKind() {
        let withPatient = Movement(
            id: "1", kind: .payment(patientName: "Ana Ruiz", method: .card),
            description: "Consulta", amount: 1, date: FinanceFixtures.date("2026-12-01T05:00:00Z")
        )
        // 04:59 UTC is still the previous day in Lima.
        let withoutPatient = Movement(
            id: "2", kind: .payment(patientName: nil, method: .transfer),
            description: "Venta", amount: 1, date: FinanceFixtures.date("2026-12-02T04:59:00Z")
        )

        #expect(FinanceFormatting.movementTitle(withPatient) == "Ana Ruiz")
        #expect(FinanceFormatting.movementSubtitle(withPatient) == "Consulta · Tarjeta")
        #expect(FinanceFormatting.movementTitle(withoutPatient) == "Venta")
        #expect(FinanceFormatting.movementSubtitle(withoutPatient) == "Transferencia · 1 dic")
        let expense = FinanceFixtures.expense("e", "2026-12-01T05:00:00Z")
        #expect(FinanceFormatting.movementTitle(expense) == "Alquiler")
        #expect(FinanceFormatting.movementSubtitle(expense) == "Gasto · 1 dic")
        #expect(FinanceFormatting.methodLabel(.cash) == "Efectivo")
    }

    @Test
    func parseAmount_acceptsCommaOrDot() {
        #expect(FinanceFormatting.parseAmount("150") == 150)
        #expect(FinanceFormatting.parseAmount(" 150,5 ") == 150.5)
        #expect(FinanceFormatting.parseAmount("150.25") == 150.25)
        #expect(FinanceFormatting.parseAmount("1,234.50") == nil)
        #expect(FinanceFormatting.parseAmount("1.234") == nil)
        #expect(FinanceFormatting.parseAmount("abc") == nil)
        #expect(FinanceFormatting.parseAmount("") == nil)
        #expect(FinanceFormatting.parseAmount(".") == nil)
    }

    @Test
    func rows_stackTheAmountWithLargeText() {
        #expect(!FinanceLayout.stacksAmount(for: .large))
        #expect(FinanceLayout.stacksAmount(for: .xxxLarge))
        #expect(FinanceLayout.stacksAmount(for: .accessibility3))
    }
}
