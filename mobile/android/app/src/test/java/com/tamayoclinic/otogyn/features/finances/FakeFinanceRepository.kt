package com.tamayoclinic.otogyn.features.finances

import com.tamayoclinic.otogyn.features.finances.domain.model.ExpenseCategory
import com.tamayoclinic.otogyn.features.finances.domain.model.ExpenseDraft
import com.tamayoclinic.otogyn.features.finances.domain.model.FinanceSummary
import com.tamayoclinic.otogyn.features.finances.domain.model.MonthSummary
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentDraft
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentMethod
import com.tamayoclinic.otogyn.features.finances.domain.repository.FinanceRepository
import java.time.Instant

fun testMonth(key: String, balance: Double = 100.0) =
    MonthSummary(monthKey = key, income = balance, expenses = 0.0, balance = balance)

fun testSummary() = FinanceSummary(
    months = listOf(
        testMonth("2026-09", 1.0),
        testMonth("2026-10", 2.0),
        testMonth("2026-11", 3120.0),
        testMonth("2026-12", 3530.0),
    ),
)

fun testPayment(
    id: String = "p1",
    at: String = "2026-12-01T05:00:00.000Z",
    patientName: String? = "Paciente Ficticio",
) = Movement.Payment(
    id = id,
    amount = 150.0,
    occurredAt = Instant.parse(at),
    patientName = patientName,
    concept = "Consulta",
    method = PaymentMethod.Cash,
)

fun testExpense(id: String = "e1", at: String = "2026-12-01T05:00:00.000Z") = Movement.Expense(
    id = id,
    amount = 900.0,
    occurredAt = Instant.parse(at),
    description = "Alquiler",
)

class FakeFinanceRepository : FinanceRepository {
    var onSummary: suspend () -> FinanceSummary = { testSummary() }
    var onPayments: suspend (String) -> List<Movement.Payment> = { listOf(testPayment()) }
    var onExpenses: suspend (String) -> List<Movement.Expense> = { emptyList() }
    var onRegister: suspend (PaymentDraft) -> Unit = {}

    var summaryCalls = 0
    val paymentRanges = mutableListOf<Pair<String, String>>()
    val expenseRanges = mutableListOf<Pair<String, String>>()
    val registered = mutableListOf<PaymentDraft>()

    override suspend fun summary(): FinanceSummary {
        summaryCalls++
        return onSummary()
    }

    override suspend fun payments(from: String, to: String): List<Movement.Payment> {
        paymentRanges += from to to
        return onPayments(from)
    }

    override suspend fun expenses(from: String, to: String): List<Movement.Expense> {
        expenseRanges += from to to
        return onExpenses(from)
    }

    override suspend fun registerPayment(draft: PaymentDraft) {
        registered += draft
        onRegister(draft)
    }

    var onRegisterExpense: suspend () -> Unit = {}
    val registeredExpenses = mutableListOf<ExpenseDraft>()

    override suspend fun registerExpense(draft: ExpenseDraft) {
        registeredExpenses += draft
        onRegisterExpense()
    }

    data class Update<T>(val id: String, val draft: T, val includeDate: Boolean)

    var onUpdate: suspend () -> Unit = {}
    var onDelete: suspend () -> Unit = {}
    var onCategories: suspend () -> List<ExpenseCategory> = {
        listOf(ExpenseCategory("c1", "Alquiler", true), ExpenseCategory("c2", "Insumos", true))
    }
    val paymentUpdates = mutableListOf<Update<PaymentDraft>>()
    val expenseUpdates = mutableListOf<Update<ExpenseDraft>>()
    val deletedPayments = mutableListOf<String>()
    val deletedExpenses = mutableListOf<String>()

    override suspend fun updatePayment(id: String, draft: PaymentDraft, includeDate: Boolean) {
        paymentUpdates += Update(id, draft, includeDate)
        onUpdate()
    }

    override suspend fun deletePayment(id: String) {
        deletedPayments += id
        onDelete()
    }

    override suspend fun updateExpense(id: String, draft: ExpenseDraft, includeDate: Boolean) {
        expenseUpdates += Update(id, draft, includeDate)
        onUpdate()
    }

    override suspend fun deleteExpense(id: String) {
        deletedExpenses += id
        onDelete()
    }

    override suspend fun expenseCategories(): List<ExpenseCategory> = onCategories()
}
