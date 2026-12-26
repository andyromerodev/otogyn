package com.tamayoclinic.otogyn.features.finances.domain.repository

import com.tamayoclinic.otogyn.features.finances.domain.model.ExpenseCategory
import com.tamayoclinic.otogyn.features.finances.domain.model.ExpenseDraft
import com.tamayoclinic.otogyn.features.finances.domain.model.FinanceSummary
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentDraft

interface FinanceRepository {
    suspend fun summary(): FinanceSummary

    /** Every payment between the two ISO instants, both included. */
    suspend fun payments(from: String, to: String): List<Movement.Payment>

    /** Every expense between the two ISO instants, both included. */
    suspend fun expenses(from: String, to: String): List<Movement.Expense>

    suspend fun registerPayment(draft: PaymentDraft)

    /** The stored date is kept unless [includeDate]; a null patient or notes clears it. */
    suspend fun updatePayment(id: String, draft: PaymentDraft, includeDate: Boolean)

    suspend fun deletePayment(id: String)

    suspend fun registerExpense(draft: ExpenseDraft)

    /** The stored date is kept unless [includeDate]; a null category keeps the stored one. */
    suspend fun updateExpense(id: String, draft: ExpenseDraft, includeDate: Boolean)

    suspend fun deleteExpense(id: String)

    /** The active categories. */
    suspend fun expenseCategories(): List<ExpenseCategory>
}
