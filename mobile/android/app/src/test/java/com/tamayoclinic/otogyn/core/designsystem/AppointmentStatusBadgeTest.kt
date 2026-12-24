package com.tamayoclinic.otogyn.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Test

class AppointmentStatusBadgeTest {
    @Test
    fun cancelledCodeUsesErrorTone() {
        assertEquals(AppointmentStatusBadgeTone.Error, appointmentStatusBadgeTone("cancelled"))
    }

    @Test
    fun otherKnownCodesUseNeutralTone() {
        val statuses = listOf(
            "scheduled",
            "confirmed",
            "checked_in",
            "in_progress",
            "completed",
            "no_show",
        )

        statuses.forEach { status ->
            assertEquals(status, AppointmentStatusBadgeTone.Neutral, appointmentStatusBadgeTone(status))
        }
    }

    @Test
    fun unknownNullAndLabelStringsUseNeutralTone() {
        val values = listOf(
            null,
            "",
            "teleported",
            "Cancelada",
            "CANCELLED",
            "cancelled ",
        )

        values.forEach { value ->
            assertEquals(value ?: "null", AppointmentStatusBadgeTone.Neutral, appointmentStatusBadgeTone(value))
        }
    }
}
