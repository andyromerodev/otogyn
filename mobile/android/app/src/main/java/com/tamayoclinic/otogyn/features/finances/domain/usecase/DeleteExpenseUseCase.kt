package com.tamayoclinic.otogyn.features.finances.domain.usecase

import com.tamayoclinic.otogyn.features.finances.domain.repository.FinanceRepository

class DeleteExpenseUseCase(private val repository: FinanceRepository) {
    suspend operator fun invoke(id: String) = repository.deleteExpense(id)
}
