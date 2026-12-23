package com.tamayoclinic.otogyn.features.appointments.domain

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.appointments.FakeAppointmentRepository
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDraft
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.SaveAppointmentUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun draft(
    patientId: String = "p1",
    serviceId: String = "s1",
    agreedPrice: Double? = 120.0,
    professionalId: String? = "d1",
    startAt: String = "2026-06-19T09:00",
    isUrgent: Boolean = false,
    reason: String? = "Motivo inventado",
    notes: String? = "Nota inventada",
) = AppointmentDraft(
    patientId = patientId,
    serviceId = serviceId,
    agreedPrice = agreedPrice,
    professionalId = professionalId,
    startAt = startAt,
    isUrgent = isUrgent,
    reason = reason,
    notes = notes,
)

class SaveAppointmentUseCaseTest {
    private val repository = FakeAppointmentRepository()
    private val saveAppointment = SaveAppointmentUseCase(repository)

    @Test
    fun createCallsRepositoryWithTheWholeDraft() = runBlocking {
        val input = draft(reason = "  Motivo inventado  ", notes = "  ")

        saveAppointment(null, input)

        assertEquals(
            listOf(input.copy(reason = "Motivo inventado", notes = null)),
            repository.created,
        )
        assertTrue(repository.updated.isEmpty())
    }

    @Test
    fun updateCallsRepositoryWithTheId() = runBlocking {
        val input = draft()

        saveAppointment("a1", input)

        assertEquals(listOf("a1" to input), repository.updated)
        assertTrue(repository.created.isEmpty())
    }

    @Test
    fun blankReasonAndNotesBecomeNull() = runBlocking {
        saveAppointment(null, draft(reason = "   ", notes = "\n"))

        val saved = repository.created.single()
        assertNull(saved.reason)
        assertNull(saved.notes)
    }

    @Test
    fun requiresPatientServiceAndStart() = runBlocking {
        val cases = listOf(
            draft(patientId = "  ") to "Debes elegir un paciente.",
            draft(serviceId = "") to "Debes elegir un servicio.",
            draft(startAt = "") to "Debes elegir una fecha y un horario disponible.",
            draft(startAt = "2026-06-19") to "Debes elegir una fecha y un horario disponible.",
            draft(startAt = "2026-06-19T25:00") to "Debes elegir una fecha y un horario disponible.",
        )

        cases.forEach { (input, message) ->
            val error = runCatching { saveAppointment(null, input) }.exceptionOrNull()
            assertEquals(AppError.Validation(message), error)
        }
        assertTrue(repository.created.isEmpty())
        assertTrue(repository.updated.isEmpty())
    }

    @Test
    fun priceMustBePositive() = runBlocking {
        listOf(0.0, -1.0, Double.NaN, 100000000.0).forEach { price ->
            val error = runCatching { saveAppointment(null, draft(agreedPrice = price)) }.exceptionOrNull()
            assertTrue(error is AppError.Validation)
        }
        assertTrue(repository.created.isEmpty())

        saveAppointment(null, draft(agreedPrice = null))
        assertEquals(null, repository.created.single().agreedPrice)
    }

    @Test
    fun rejectsTooLongReasonAndNotes() = runBlocking {
        val reason = "a".repeat(256)
        val notes = "a".repeat(2001)

        assertEquals(
            AppError.Validation("El motivo breve admite hasta 255 caracteres."),
            runCatching { saveAppointment(null, draft(reason = reason)) }.exceptionOrNull(),
        )
        assertEquals(
            AppError.Validation("Las notas administrativas admiten hasta 2000 caracteres."),
            runCatching { saveAppointment(null, draft(notes = notes)) }.exceptionOrNull(),
        )
        assertTrue(repository.created.isEmpty())
        assertEquals(255, "a".repeat(255).length)
    }
}
