package com.tamayoclinic.otogyn.features.finances.domain.usecase

import com.tamayoclinic.otogyn.features.finances.domain.model.ExpenseDraft
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.domain.repository.FinanceRepository

class UpdateExpenseUseCase(private val repository: FinanceRepository) {
    /** An unchanged category is not sent: the server rejects an inactive one. */
    suspend operator fun invoke(original: Movement.Expense, draft: ExpenseDraft) {
        val valid = draft.validated()
        repository.updateExpense(
            id = original.id,
            draft = valid.copy(categoryId = valid.categoryId.takeIf { it != original.categoryId }),
            includeDate = draft.spentOn != limaDay(original.occurredAt),
        )
    }
}
