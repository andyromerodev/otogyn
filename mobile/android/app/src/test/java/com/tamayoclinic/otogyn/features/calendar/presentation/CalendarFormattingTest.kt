package com.tamayoclinic.otogyn.features.calendar.presentation

import com.tamayoclinic.otogyn.features.calendar.testCalendarMonthDay
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarFormattingTest {
    @Test
    fun timesUseLimaTime() {
        val previous = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))

            assertEquals("21:30", calendarTimeLabel("2026-06-20T02:30:00.000Z"))
            assertEquals(
                "21:30 – 22:00",
                calendarTimeRangeLabel("2026-06-20T02:30:00.000Z", "2026-06-20T03:00:00.000Z"),
            )
        } finally {
            TimeZone.setDefault(previous)
        }
    }

    @Test
    fun dayAccessibilityLabelIncludesDateAndCount() {
        assertEquals(
            "Hoy, 19 de junio de 2026, 2 citas",
            calendarDayAccessibilityLabel(
                testCalendarMonthDay(
                    date = "2026-06-19",
                    isToday = true,
                    hasAppointments = true,
                    appointmentsCount = 2,
                ),
            ),
        )
        assertEquals(
            "20 de junio de 2026, 1 cita",
            calendarDayAccessibilityLabel(
                testCalendarMonthDay(
                    date = "2026-06-20",
                    hasAppointments = true,
                    appointmentsCount = 1,
                ),
            ),
        )
        assertEquals(
            "21 de junio de 2026, sin citas",
            calendarDayAccessibilityLabel(testCalendarMonthDay(date = "2026-06-21")),
        )
    }

    @Test
    fun dateHeadingUsesSpanishWeekdayAndMonth() {
        assertEquals("Jueves, 24 de diciembre", calendarDateHeading("2026-12-24"))
        assertEquals("not-a-date", calendarDateHeading("not-a-date"))
    }

    @Test
    fun monthTitleAndShiftClampDay() {
        assertEquals("Junio 2026", calendarMonthTitle("2026-06-12"))
        assertEquals("2026-02-28", calendarShiftMonth("2026-01-31", 1))
        assertEquals("2025-12-31", calendarShiftMonth("2026-01-31", -1))
        assertNull(calendarShiftMonth("not-a-date", 1))
    }
}
