package com.tamayoclinic.otogyn.features.patients.domain

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.patients.domain.model.Patient
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientFilter
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientInput
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientPage
import com.tamayoclinic.otogyn.features.patients.domain.repository.PatientRepository
import com.tamayoclinic.otogyn.features.patients.domain.usecase.CreatePatientUseCase
import com.tamayoclinic.otogyn.features.patients.domain.usecase.UpdatePatientUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class CreatePatientUseCaseTest {
    private class FakePatientRepository : PatientRepository {
        val sent = mutableListOf<PatientInput>()

        override suspend fun list(search: String, filter: PatientFilter, page: Int): PatientPage = error("unused")
        override suspend fun detail(id: String): Patient = error("unused")
        override suspend fun create(input: PatientInput): Patient = save(input)
        override suspend fun update(id: String, input: PatientInput): Patient = save(input)

        private fun save(input: PatientInput): Patient {
            sent += input
            return Patient(
                "p1", input.fullName, input.phone, input.email, input.birthDate,
                input.documentId, input.administrativeNotes, input.isUrgent, false,
            )
        }
    }

    private val repository = FakePatientRepository()
    private val create = CreatePatientUseCase(repository)
    private val update = UpdatePatientUseCase(repository)

    private val valid = PatientInput("Ana", "1234567", null, null, null, null, false)

    private fun failureOf(input: PatientInput): Throwable? =
        runCatching { runBlocking { create(input) } }.exceptionOrNull()

    @Test
    fun create_trimsAndConvertsBlankToNull(): Unit = runBlocking {
        create(PatientInput("  Ana Ficticia ", " 900000000 ", "  ", null, "", " \n ", true))
        create(valid.copy(email = " a@example.test ", documentId = " D1 ", administrativeNotes = " nota "))

        assertEquals(PatientInput("Ana Ficticia", "900000000", null, null, null, null, true), repository.sent[0])
        assertEquals(
            valid.copy(email = "a@example.test", documentId = "D1", administrativeNotes = "nota"),
            repository.sent[1],
        )
    }

    private fun invalidInputs(): List<Pair<PatientInput, String>> {
        val name = "El nombre debe tener entre 3 y 180 caracteres."
        val phone = "El teléfono debe tener entre 7 y 40 caracteres."
        val email = "El correo no es válido."
        val document = "El documento admite hasta 40 caracteres."
        return listOf(
            valid.copy(fullName = "  An  ") to name,
            valid.copy(fullName = "a".repeat(181)) to name,
            valid.copy(phone = " 123456 ") to phone,
            valid.copy(phone = "1".repeat(41)) to phone,
            valid.copy(email = "ana") to email,
            valid.copy(email = "ana@example") to email,
            valid.copy(email = "a..b@example.test") to email,
            valid.copy(email = ".a@example.test") to email,
            valid.copy(email = "ana @example.test") to email,
            valid.copy(email = "añ@example.test") to email,
            valid.copy(documentId = "d".repeat(41)) to document,
            valid.copy(administrativeNotes = "n".repeat(1001)) to "Las notas admiten hasta 1000 caracteres.",
            // The server counts UTF-16 units: 21 emojis are 42.
            valid.copy(documentId = "🩺".repeat(21)) to document,
        )
    }

    @Test
    fun create_rejectsInvalidInput() {
        invalidInputs().forEach { (input, message) ->
            assertEquals(input.toString(), AppError.Validation(message), failureOf(input))
        }
        assertEquals(emptyList<PatientInput>(), repository.sent)
    }

    @Test
    fun create_acceptsTheLimits(): Unit = runBlocking {
        create(valid.copy(fullName = "abc", documentId = "d".repeat(40), administrativeNotes = "n".repeat(1000)))
        create(valid.copy(fullName = "a".repeat(180), phone = "1".repeat(40), email = "a.b+c_d'e@sub.example.test"))

        assertEquals(2, repository.sent.size)
    }

    @Test
    fun update_appliesTheSameRules(): Unit = runBlocking {
        invalidInputs().forEach { (input, message) ->
            val error = runCatching { update("p1", input) }.exceptionOrNull()
            assertEquals(input.toString(), AppError.Validation(message), error)
        }
        assertEquals(emptyList<PatientInput>(), repository.sent)

        update("p1", valid.copy(fullName = " Ana ", email = " "))

        assertEquals(listOf(valid), repository.sent)
    }
}
