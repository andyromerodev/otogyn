package com.tamayoclinic.otogyn.features.appointments.presentation.detail

import org.junit.Assert.assertEquals
import org.junit.Test

class AppointmentDetailLayoutTest {
    @Test
    fun actions_stack_onlyWithLargeText() {
        assertEquals(2, detailActionColumns(1f))
        assertEquals(2, detailActionColumns(1.3f))
        assertEquals(1, detailActionColumns(1.5f))
        assertEquals(1, detailActionColumns(2f))
    }
}
