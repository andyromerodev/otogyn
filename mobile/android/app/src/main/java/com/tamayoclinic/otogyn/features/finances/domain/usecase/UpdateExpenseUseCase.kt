package com.tamayoclinic.otogyn.features.finances.domain.usecase

import com.tamayoclinic.otogyn.features.finances.domain.model.ExpenseDraft
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.domain.repository.FinanceRepository

class UpdateExpenseUseCase(private val repository: FinanceRepository) {
    /** An unchanged category is not sent: the server rejects an inactive one. */
    suspend operator fun invoke(original: Movement.Expense, draft: ExpenseDraft) {
        val description = draft.description.trim()
        val notes = cleanNotes(draft.notes)
        reject(
            when {
                description.isEmpty() -> "Ingresa la descripción."
                textTooLong(description) -> "La descripción admite hasta 255 caracteres."
                draft.categoryId == null -> "Selecciona una categoría."
                else -> amountProblem(draft.amount) ?: notesProblem(notes)
            },
        )
        repository.updateExpense(
            id = original.id,
            draft = draft.copy(
                description = description,
                notes = notes,
                categoryId = draft.categoryId.takeIf { it != original.categoryId },
            ),
            includeDate = draft.spentOn != limaDay(original.occurredAt),
        )
    }
}
