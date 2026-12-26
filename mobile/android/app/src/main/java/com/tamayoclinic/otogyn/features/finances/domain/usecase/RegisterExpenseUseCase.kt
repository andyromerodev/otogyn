package com.tamayoclinic.otogyn.features.finances.domain.usecase

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.finances.domain.model.ExpenseDraft
import com.tamayoclinic.otogyn.features.finances.domain.repository.FinanceRepository

class RegisterExpenseUseCase(private val repository: FinanceRepository) {
    /** Throws [AppError.Validation] without calling the server when a field is invalid. */
    suspend operator fun invoke(draft: ExpenseDraft) {
        repository.registerExpense(draft.validated())
    }
}

/** The draft with its texts trimmed, or [AppError.Validation] for the first invalid field. */
internal fun ExpenseDraft.validated(): ExpenseDraft {
    val description = description.trim()
    val notes = cleanNotes(notes)
    reject(
        when {
            description.isEmpty() -> "Ingresa la descripción."
            textTooLong(description) -> "La descripción admite hasta 255 caracteres."
            categoryId == null -> "Selecciona una categoría."
            else -> amountProblem(amount) ?: notesProblem(notes)
        },
    )
    return copy(description = description, notes = notes)
}
