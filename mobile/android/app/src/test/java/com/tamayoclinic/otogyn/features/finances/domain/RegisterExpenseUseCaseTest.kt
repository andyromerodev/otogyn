package com.tamayoclinic.otogyn.features.finances.domain

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.finances.FakeFinanceRepository
import com.tamayoclinic.otogyn.features.finances.domain.model.ExpenseDraft
import com.tamayoclinic.otogyn.features.finances.domain.usecase.RegisterExpenseUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RegisterExpenseUseCaseTest {
    private val repository = FakeFinanceRepository()
    private val registerExpense = RegisterExpenseUseCase(repository)
    private val valid = ExpenseDraft("Luz", 90.5, "c1", "2026-12-02", "Nota")

    private fun problemOf(draft: ExpenseDraft): String? = runBlocking {
        try {
            registerExpense(draft)
            null
        } catch (error: AppError.Validation) {
            error.message
        }
    }

    @Test
    fun registersTheTrimmedDraft() = runBlocking {
        registerExpense(valid.copy(description = "  Luz ", notes = "   "))

        assertEquals(listOf(valid.copy(notes = null)), repository.registeredExpenses)
    }

    @Test
    fun rejectsInvalidFieldsWithoutCallingTheServer() {
        assertEquals("Ingresa la descripción.", problemOf(valid.copy(description = " ")))
        assertEquals("La descripción admite hasta 255 caracteres.", problemOf(valid.copy(description = "a".repeat(256))))
        assertEquals("Selecciona una categoría.", problemOf(valid.copy(categoryId = null)))
        assertEquals("Ingresa un monto válido.", problemOf(valid.copy(amount = null)))
        assertEquals("El monto debe ser mayor a cero.", problemOf(valid.copy(amount = 0.0)))
        assertEquals("Las notas admiten hasta 2000 caracteres.", problemOf(valid.copy(notes = "a".repeat(2001))))
        assertTrue(repository.registeredExpenses.isEmpty())
    }
}
