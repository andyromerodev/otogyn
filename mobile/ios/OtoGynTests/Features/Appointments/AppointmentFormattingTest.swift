import Testing

@testable import OtoGyn

struct AppointmentFormattingTest {
    @Test
    func appointmentDateUsesLimaTime() {
        // 02:30 UTC is still the previous day in Lima (UTC-5).
        #expect(AppointmentFormatting.dateLabel("2026-06-20T02:30:00.000Z") == "19/06/2026")
        #expect(AppointmentFormatting.dateLabel("2026-06-20T04:59:59.000Z") == "19/06/2026")
        #expect(AppointmentFormatting.dateLabel("2026-06-20T05:00:00.000Z") == "20/06/2026")
    }

    @Test
    func priceLabelFormatsTwoDecimals() {
        #expect(AppointmentFormatting.priceLabel(120.0) == "$120.00")
        #expect(AppointmentFormatting.priceLabel(nil) == "No registrado")
    }
}
