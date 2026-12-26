package com.tamayoclinic.otogyn.features.finances.domain

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.finances.FakeFinanceRepository
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentDraft
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentMethod
import com.tamayoclinic.otogyn.features.finances.domain.usecase.RegisterPaymentUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val DRAFT = PaymentDraft(
    concept = "Consulta",
    amount = 150.0,
    method = PaymentMethod.Cash,
    paidOn = "2026-12-01",
    patientId = null,
    notes = null,
)

class RegisterPaymentUseCaseTest {
    private val repository = FakeFinanceRepository()
    private val register = RegisterPaymentUseCase(repository)

    private fun errorFor(draft: PaymentDraft): String? = runBlocking {
        try {
            register(draft)
            null
        } catch (error: AppError.Validation) {
            error.message
        }
    }

    @Test
    fun sendsTrimmedValues() = runBlocking {
        register(DRAFT.copy(concept = "  Consulta  ", notes = "  "))

        assertEquals(listOf(DRAFT), repository.registered)
    }

    @Test
    fun rejectsEachInvalidFieldWithoutCallingTheServer() {
        assertEquals("Ingresa el concepto.", errorFor(DRAFT.copy(concept = "  ")))
        assertEquals("El concepto no puede superar 255 caracteres.", errorFor(DRAFT.copy(concept = "a".repeat(256))))
        assertEquals("Ingresa un monto mayor a 0.", errorFor(DRAFT.copy(amount = null)))
        assertEquals("Ingresa un monto mayor a 0.", errorFor(DRAFT.copy(amount = 0.0)))
        assertEquals("El monto no puede superar 99,999,999.99.", errorFor(DRAFT.copy(amount = 100_000_000.0)))
        assertEquals("Las notas no pueden superar 2000 caracteres.", errorFor(DRAFT.copy(notes = "a".repeat(2001))))
        assertTrue(repository.registered.isEmpty())
    }

    @Test
    fun acceptsTheLimits() {
        val draft = DRAFT.copy(concept = "a".repeat(255), amount = 99_999_999.99, notes = "a".repeat(2000))

        assertEquals(null, errorFor(draft))
        assertEquals(listOf(draft), repository.registered)
    }
}
