package com.tamayoclinic.otogyn.features.appointments.presentation.form

import org.junit.Assert.assertEquals
import org.junit.Test

class AppointmentFormLayoutTest {
    @Test
    fun slotGrid_usesFourColumns_normally() {
        assertEquals(4, slotGridColumns(1f))
        assertEquals(4, slotGridColumns(1.3f))
    }

    @Test
    fun slotGrid_reducesColumns_withLargeText() {
        assertEquals(3, slotGridColumns(1.5f))
        assertEquals(2, slotGridColumns(2f))
    }
}
