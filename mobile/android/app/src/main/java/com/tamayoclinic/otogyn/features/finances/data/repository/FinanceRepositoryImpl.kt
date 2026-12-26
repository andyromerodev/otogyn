package com.tamayoclinic.otogyn.features.finances.data.repository

import com.tamayoclinic.otogyn.features.finances.data.mapper.toDomain
import com.tamayoclinic.otogyn.features.finances.data.mapper.toRequest
import com.tamayoclinic.otogyn.features.finances.data.mapper.toUpdate
import com.tamayoclinic.otogyn.features.finances.data.remote.FinanceRemoteDataSource
import com.tamayoclinic.otogyn.features.finances.domain.model.ExpenseCategory
import com.tamayoclinic.otogyn.features.finances.domain.model.ExpenseDraft
import com.tamayoclinic.otogyn.features.finances.domain.model.FinanceSummary
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentDraft
import com.tamayoclinic.otogyn.features.finances.domain.repository.FinanceRepository

class FinanceRepositoryImpl(private val remote: FinanceRemoteDataSource) : FinanceRepository {
    override suspend fun summary(): FinanceSummary = remote.summary().toDomain()

    override suspend fun payments(from: String, to: String): List<Movement.Payment> = allPages { page ->
        val result = remote.payments(from, to, page)
        result.items.map { it.toDomain() } to result.totalPages
    }

    override suspend fun expenses(from: String, to: String): List<Movement.Expense> = allPages { page ->
        val result = remote.expenses(from, to, page)
        result.items.map { it.toDomain() } to result.totalPages
    }

    override suspend fun registerPayment(draft: PaymentDraft) {
        remote.createPayment(draft.toRequest())
    }

    override suspend fun updatePayment(id: String, draft: PaymentDraft, includeDate: Boolean) {
        remote.updatePayment(id, draft.toUpdate(includeDate))
    }

    override suspend fun deletePayment(id: String) {
        remote.deletePayment(id)
    }

    override suspend fun registerExpense(draft: ExpenseDraft) {
        remote.createExpense(draft.toRequest())
    }

    override suspend fun updateExpense(id: String, draft: ExpenseDraft, includeDate: Boolean) {
        remote.updateExpense(id, draft.toUpdate(includeDate))
    }

    override suspend fun deleteExpense(id: String) {
        remote.deleteExpense(id)
    }

    override suspend fun expenseCategories(): List<ExpenseCategory> =
        remote.expenseCategories().map { it.toDomain() }

    /** [fetch] returns the items of a 1-based page and the number of pages. */
    private suspend fun <T : Movement> allPages(fetch: suspend (Int) -> Pair<List<T>, Int>): List<T> {
        val items = mutableListOf<T>()
        var page = 1
        do {
            val (pageItems, totalPages) = fetch(page)
            items += pageItems
            page++
        } while (page <= totalPages)
        // A row added between two requests can shift one into the next page.
        return items.distinctBy { it.id }
    }
}
