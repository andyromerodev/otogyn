package com.tamayoclinic.otogyn.features.forms.data

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.forms.data.dto.PreEvaluationFormDto
import com.tamayoclinic.otogyn.features.forms.data.mapper.toDomain
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class FormsMapperTest {
    private val dto = PreEvaluationFormDto(
        id = "f1",
        fullName = "Paciente Demo",
        phone = "900000000",
        status = "pending_review",
        createdAt = "2026-12-26T05:07:00.000Z",
    )

    @Test
    fun missingOptionalValues_stayEmpty() {
        val form = dto.toDomain()

        assertNull(form.patientId)
        assertNull(form.age)
        assertEquals(emptyList<String>(), form.attachmentKeys)
        assertEquals(Instant.parse("2026-12-26T05:07:00Z"), form.createdAt)
    }

    /** The web warns only when the patient said no. */
    @Test
    fun unansweredVirtualConditions_countAsUnderstood() {
        assertTrue(dto.toDomain().understandsVirtualConditions)
    }

    @Test
    fun unreadableDate_isAServerError() {
        assertThrows(AppError.Server::class.java) { dto.copy(createdAt = "ayer").toDomain() }
    }
}
