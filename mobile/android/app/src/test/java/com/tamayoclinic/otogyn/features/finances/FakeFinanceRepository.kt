package com.tamayoclinic.otogyn.features.finances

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
}
