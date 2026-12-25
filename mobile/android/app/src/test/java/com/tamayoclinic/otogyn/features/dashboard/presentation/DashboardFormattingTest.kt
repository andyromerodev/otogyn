package com.tamayoclinic.otogyn.features.dashboard.presentation

import com.tamayoclinic.otogyn.features.dashboard.domain.model.DashboardSummary
import com.tamayoclinic.otogyn.features.dashboard.domain.model.TodayAppointment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DashboardFormattingTest {
    private fun summary(activeConsultationLabel: String? = "10:30") = DashboardSummary(
        totalToday = 4,
        completedToday = 1,
        pendingToday = 2,
        urgentToday = 1,
        activeConsultationLabel = activeConsultationLabel,
    )

    private fun appointment(
        id: String = "a1",
        patientName: String = "Paciente Ficticio",
        serviceName: String = "Consulta ORL",
        timeLabel: String = "09:00 - 09:30",
        status: String = "scheduled",
    ) = TodayAppointment(
        id = id,
        patientName = patientName,
        serviceName = serviceName,
        timeLabel = timeLabel,
        status = status,
        statusLabel = "Programada",
        isUrgent = false,
    )

    @Test
    fun startTimeUsesTheBeginningOfARange() {
        assertEquals("11:00", appointmentStartTime("11:00 - 11:30"))
    }

    @Test
    fun startTimeIsShownInTwentyFourHourFormat() {
        assertEquals("09:00", appointmentStartTime("09:00 a.\u00A0m."))
        assertEquals("15:00", appointmentStartTime("03:00 p. m. - 03:30 p. m."))
        assertEquals("12:00", appointmentStartTime("12:00 p.\u202Fm."))
        assertEquals("00:15", appointmentStartTime("12:15 a. m."))
        assertEquals("09:05", appointmentStartTime("9:05 a. m."))
    }

    @Test
    fun timesInsideAnyLabelUseTwentyFourHourFormat() {
        assertEquals("Desde 16:30", toTwentyFourHour("Desde 4:30 p. m."))
    }

    @Test
    fun startTimeKeepsASingleTime() {
        assertEquals("10:30", appointmentStartTime("10:30"))
    }

    @Test
    fun activeConsultationUsesTheInProgressAppointment() {
        val result = activeConsultation(
            summary = summary(),
            appointments = listOf(
                appointment(id = "a1", timeLabel = "09:00 - 09:30"),
                appointment(
                    id = "a2",
                    patientName = "Paciente en consulta",
                    serviceName = "Control de audición",
                    timeLabel = "10:30 - 11:00",
                    status = "in_progress",
                ),
            ),
        )

        assertEquals(
            ActiveConsultation(
                appointmentId = "a2",
                title = "Paciente en consulta",
                subtitle = "Control de audición · 10:30",
            ),
            result,
        )
    }

    @Test
    fun activeConsultationIsNullWithoutSummaryLabel() {
        val result = activeConsultation(
            summary = summary(activeConsultationLabel = null),
            appointments = listOf(appointment(status = "in_progress")),
        )

        assertNull(result)
    }

    @Test
    fun activeConsultationKeepsTheLabelWhenTheAppointmentIsMissing() {
        val result = activeConsultation(
            summary = summary(),
            appointments = listOf(appointment(status = "scheduled")),
        )

        assertEquals(
            ActiveConsultation(
                appointmentId = null,
                title = "10:30",
                subtitle = null,
            ),
            result,
        )
    }

    @Test
    fun agendaCornersRoundTheOuterEdgesOfTheGroup() {
        assertEquals(AgendaRowCorners(top = 24, bottom = 24), agendaRowCorners(0, 1))
        assertEquals(AgendaRowCorners(top = 24, bottom = 6), agendaRowCorners(0, 3))
        assertEquals(AgendaRowCorners(top = 6, bottom = 6), agendaRowCorners(1, 3))
        assertEquals(AgendaRowCorners(top = 6, bottom = 24), agendaRowCorners(2, 3))
    }
}
