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
    fun listSubtitleShowsLimaDate() {
        val previous = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))

            // 02:30 UTC is still the previous day in Lima (UTC-5).
            assertEquals(
                "Consulta ORL · 19/06/2026 · 21:30 - 22:00",
                appointmentListSubtitle(
                    serviceName = "Consulta ORL",
                    startAt = "2026-06-20T02:30:00.000Z",
                    timeLabel = "21:30 - 22:00",
                ),
            )
        } finally {
            TimeZone.setDefault(previous)
        }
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
}
