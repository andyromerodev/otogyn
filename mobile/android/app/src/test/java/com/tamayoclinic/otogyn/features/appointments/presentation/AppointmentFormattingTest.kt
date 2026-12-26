package com.tamayoclinic.otogyn.features.appointments.presentation

import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class AppointmentFormattingTest {
    @Test
    fun appointmentDateUsesLimaTime() {
        val previous = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))

            // 02:30 UTC is still the previous day in Lima (UTC-5).
            assertEquals("19/06/2026", appointmentDateLabel("2026-06-20T02:30:00.000Z"))
            assertEquals("19/06/2026", appointmentDateLabel("2026-06-20T04:59:59.000Z"))
            assertEquals("20/06/2026", appointmentDateLabel("2026-06-20T05:00:00.000Z"))
        } finally {
            TimeZone.setDefault(previous)
        }
    }

    @Test
    fun dateBoxUsesLimaDate() {
        val previous = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))

            // 02:30 UTC is still the previous day in Lima (UTC-5).
            assertEquals(
                AppointmentDateBox(day = "19", month = "jun"),
                appointmentDateBox("2026-06-20T02:30:00.000Z"),
            )
            assertEquals(
                AppointmentDateBox(day = "24", month = "dic"),
                appointmentDateBox("2026-12-24T15:00:00.000Z"),
            )
        } finally {
            TimeZone.setDefault(previous)
        }
    }

    @Test
    fun listSubtitleShowsServiceAndStartTime() {
        val previous = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))

            assertEquals(
                "Consulta ORL · 21:30",
                appointmentListSubtitle(serviceName = "Consulta ORL", timeLabel = "21:30 - 22:00"),
            )
            assertEquals(
                "Consulta ORL · 15:00",
                appointmentListSubtitle(serviceName = "Consulta ORL", timeLabel = "03:00 p. m. - 03:30 p. m."),
            )
        } finally {
            TimeZone.setDefault(previous)
        }
    }

    @Test
    fun listTimeShowsStartTimeUnlessCancelled() {
        assertEquals("21:30", appointmentListTime(AppointmentStatus.Confirmed, "21:30 - 22:00"))
        assertEquals("15:00", appointmentListTime(AppointmentStatus.NoShow, "03:00 p. m. - 03:30 p. m."))
        assertEquals(null, appointmentListTime(AppointmentStatus.Cancelled, "21:30 - 22:00"))
    }

    @Test
    fun noShowStatusLabelUsesAccent() {
        assertEquals("No asistió", appointmentStatusLabel(AppointmentStatus.NoShow))
    }

    @Test
    fun statusTextDerivesFromStatusCode() {
        assertEquals("No asistió", appointmentStatusText(AppointmentStatus.NoShow, "No asistio"))
        assertEquals("Confirmada", appointmentStatusText(AppointmentStatus.Confirmed, "Texto del servidor"))
        assertEquals("Estado raro", appointmentStatusText(AppointmentStatus.Unknown, "Estado raro"))
    }

    @Test
    fun priceLabelFormatsTwoDecimals() {
        assertEquals("S/ 120.00", appointmentPriceLabel(120.0))
        assertEquals("No registrado", appointmentPriceLabel(null))
    }

    @Test
    fun timeRangeLabelUsesTwentyFourHourFormat() {
        assertEquals("15:00 - 15:30", appointmentTimeRangeLabel("03:00 p. m. - 03:30 p. m."))
        assertEquals("11:45 - 12:05", appointmentTimeRangeLabel("11:45 - 12:05"))
    }
}
