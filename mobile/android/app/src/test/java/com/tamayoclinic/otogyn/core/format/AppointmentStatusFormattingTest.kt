package com.tamayoclinic.otogyn.core.format

import org.junit.Assert.assertEquals
import org.junit.Test

class AppointmentStatusFormattingTest {
    @Test
    fun knownStatusesUseTheAppLabels() {
        val labels = mapOf(
            "scheduled" to "Programada",
            "confirmed" to "Confirmada",
            "checked_in" to "En sala",
            "in_progress" to "En consulta",
            "completed" to "Completada",
            "cancelled" to "Cancelada",
            "no_show" to "No asistió",
        )

        labels.forEach { (status, expected) ->
            assertEquals(expected, appointmentStatusText(status, "Texto del servidor"))
        }
    }

    @Test
    fun unknownStatusKeepsTheServerLabel() {
        assertEquals("Estado raro", appointmentStatusText("teleported", "Estado raro"))
    }
}
