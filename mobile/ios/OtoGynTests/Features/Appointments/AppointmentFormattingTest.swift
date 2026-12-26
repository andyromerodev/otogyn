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
    func dateBoxUsesLimaDate() {
        #expect(AppointmentFormatting.dateBox("2026-06-20T02:30:00.000Z") == AppointmentDateBox(day: "19", month: "jun"))
        #expect(AppointmentFormatting.dateBox("2026-12-24T15:00:00.000Z") == AppointmentDateBox(day: "24", month: "dic"))
    }

    @Test
    func listSubtitleShowsServiceAndStartTime() {
        let subtitle = AppointmentFormatting.listSubtitle(
            serviceName: "Consulta ORL",
            timeLabel: "21:30 - 22:00"
        )
        #expect(subtitle == "Consulta ORL · 21:30")
        #expect(
            AppointmentFormatting.listSubtitle(
                serviceName: "Consulta ORL",
                timeLabel: "03:00 p. m. - 03:30 p. m."
            ) == "Consulta ORL · 15:00"
        )
    }

    @Test
    func listTimeShowsStartTimeUnlessCancelled() {
        #expect(AppointmentFormatting.listTime(status: .confirmed, timeLabel: "21:30 - 22:00") == "21:30")
        #expect(AppointmentFormatting.listTime(status: .noShow, timeLabel: "03:00 p. m. - 03:30 p. m.") == "15:00")
        #expect(AppointmentFormatting.listTime(status: .cancelled, timeLabel: "21:30 - 22:00") == nil)
    }

    @Test
    func noShowStatusLabelUsesAccent() {
        #expect(AppointmentFormatting.statusLabel(.noShow) == "No asistió")
    }

    @Test
    func statusTextDerivesFromStatusCode() {
        #expect(AppointmentFormatting.statusText(.noShow, apiStatusLabel: "No asistio") == "No asistió")
        #expect(AppointmentFormatting.statusText(.confirmed, apiStatusLabel: "Texto del servidor") == "Confirmada")
        #expect(AppointmentFormatting.statusText(.unknown, apiStatusLabel: "Estado raro") == "Estado raro")
    }

    @Test
    func priceLabelFormatsTwoDecimals() {
        #expect(AppointmentFormatting.priceLabel(120.0) == "S/ 120.00")
        #expect(AppointmentFormatting.priceLabel(nil) == "No registrado")
    }

    @Test
    func timeRangeLabelUsesTwentyFourHourFormat() {
        #expect(
            AppointmentFormatting.timeRangeLabel("03:00 p. m. - 03:30 p. m.")
                == "15:00 - 15:30"
        )
        #expect(
            AppointmentFormatting.timeRangeLabel("11:45 - 12:05")
                == "11:45 - 12:05"
        )
    }
}
