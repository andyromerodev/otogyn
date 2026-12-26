package com.tamayoclinic.otogyn.features.finances.domain.usecase

import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.domain.repository.FinanceRepository
import java.time.YearMonth
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

class GetMonthMovementsUseCase(private val repository: FinanceRepository) {
    /** Payments and expenses of the Lima month `yyyy-MM`, newest first. */
    suspend operator fun invoke(monthKey: String): List<Movement> = coroutineScope {
        // Lima has no daylight saving: its midnight is always 05:00 UTC.
        val from = "$monthKey-01T05:00:00.000Z"
        val to = "${YearMonth.parse(monthKey).plusMonths(1)}-01T04:59:59.999Z"
        val payments = async { repository.payments(from, to) }
        val expenses = async { repository.expenses(from, to) }
        (payments.await() + expenses.await()).sortedByDescending { it.occurredAt }
    }
}
