package com.tamayoclinic.otogyn.features.finances.domain.usecase

import com.tamayoclinic.otogyn.features.finances.domain.model.ExpenseCategory
import com.tamayoclinic.otogyn.features.finances.domain.repository.FinanceRepository

class ListExpenseCategoriesUseCase(private val repository: FinanceRepository) {
    suspend operator fun invoke(): List<ExpenseCategory> = repository.expenseCategories()
}
