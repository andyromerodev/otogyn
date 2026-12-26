package com.tamayoclinic.otogyn.features.finances.domain

import com.tamayoclinic.otogyn.features.finances.FakeFinanceRepository
import com.tamayoclinic.otogyn.features.finances.domain.usecase.GetMonthMovementsUseCase
import com.tamayoclinic.otogyn.features.finances.testExpense
import com.tamayoclinic.otogyn.features.finances.testPayment
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class GetMonthMovementsUseCaseTest {
    private val repository = FakeFinanceRepository()
    private val getMovements = GetMonthMovementsUseCase(repository)

    @Test
    fun asksForTheLimaMonth() = runBlocking {
        getMovements("2026-02")

        val expected = listOf("2026-02-01T05:00:00.000Z" to "2026-03-01T04:59:59.999Z")
        assertEquals(expected, repository.paymentRanges)
        assertEquals(expected, repository.expenseRanges)
    }

    @Test
    fun decemberEndsInTheNextYear() = runBlocking {
        getMovements("2026-12")

        assertEquals(
            "2026-12-01T05:00:00.000Z" to "2027-01-01T04:59:59.999Z",
            repository.paymentRanges.single(),
        )
    }

    @Test
    fun mergesPaymentsAndExpensesNewestFirst() = runBlocking {
        repository.onPayments = {
            listOf(
                testPayment("old", "2026-12-02T05:00:00.000Z"),
                testPayment("new", "2026-12-20T15:00:00.000Z"),
            )
        }
        repository.onExpenses = { listOf(testExpense("middle", "2026-12-10T05:00:00.000Z")) }

        assertEquals(listOf("new", "middle", "old"), getMovements("2026-12").map { it.id })
    }
}
