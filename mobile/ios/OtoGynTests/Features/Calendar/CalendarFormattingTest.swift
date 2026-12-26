import Foundation
import Testing

@testable import OtoGyn

@MainActor
struct CalendarFormattingTest {
    @Test
    func timesUseLimaTime() {
        let previous = NSTimeZone.default
        NSTimeZone.default = TimeZone(identifier: "Asia/Tokyo")!
        defer { NSTimeZone.default = previous }

        #expect(CalendarFormatting.timeLabel("2026-06-20T02:30:00.000Z") == "21:30")
        #expect(
            CalendarFormatting.timeRangeLabel(
                "2026-06-20T02:30:00.000Z",
                "2026-06-20T03:00:00.000Z"
            ) == "21:30 – 22:00"
        )
    }

    @Test
    func dayAccessibilityLabelIncludesDateAndCount() {
        #expect(
            CalendarFormatting.dayAccessibilityLabel(
                FakeCalendarRepository.monthDay(
                    date: "2026-06-19",
                    isToday: true,
                    hasAppointments: true,
                    appointmentsCount: 2
                )
            ) == "Hoy, 19 de junio de 2026, 2 citas"
        )
        #expect(
            CalendarFormatting.dayAccessibilityLabel(
                FakeCalendarRepository.monthDay(
                    date: "2026-06-20",
                    hasAppointments: true,
                    appointmentsCount: 1
                )
            ) == "20 de junio de 2026, 1 cita"
        )
        #expect(
            CalendarFormatting.dayAccessibilityLabel(
                FakeCalendarRepository.monthDay(date: "2026-06-21")
            ) == "21 de junio de 2026, sin citas"
        )
    }

    @Test
    func dateHeadingUsesSpanishWeekdayAndMonth() {
        #expect(CalendarFormatting.dateHeading("2026-12-24") == "Jueves, 24 de diciembre")
        #expect(CalendarFormatting.dateHeading("not-a-date") == "not-a-date")
    }

    @Test
    func monthTitleAndShiftClampDay() {
        #expect(CalendarFormatting.monthTitle("2026-06-12") == "Junio 2026")
        #expect(CalendarFormatting.shiftMonth("2026-01-31", by: 1) == "2026-02-28")
        #expect(CalendarFormatting.shiftMonth("2026-01-31", by: -1) == "2025-12-31")
        #expect(CalendarFormatting.shiftMonth("not-a-date", by: 1) == nil)
    }
}
