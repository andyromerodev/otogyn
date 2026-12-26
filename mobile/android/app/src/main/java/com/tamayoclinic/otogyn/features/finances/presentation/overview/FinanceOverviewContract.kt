package com.tamayoclinic.otogyn.features.finances.presentation.overview

import com.tamayoclinic.otogyn.features.finances.domain.model.FinanceSummary
import com.tamayoclinic.otogyn.features.finances.domain.model.MonthSummary
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement

private const val MONTH_CHIPS = 3
private const val LATEST_MOVEMENTS = 4

data class FinanceOverviewState(
    val summary: FinanceSummary? = null,
    val selectedMonthKey: String? = null,
    /** Every movement of [loadedMonthKey], newest first. */
    val movements: List<Movement> = emptyList(),
    val loadedMonthKey: String? = null,
    val isLoading: Boolean = false,
    /** Only a user pull shows the pull-to-refresh indicator. */
    val isRefreshing: Boolean = false,
    val showSkeleton: Boolean = false,
    val error: String? = null,
) {
    /** The month chips: the current month first. */
    val months: List<MonthSummary> get() = summary?.months?.takeLast(MONTH_CHIPS)?.reversed().orEmpty()

    val selected: MonthSummary? get() = months.firstOrNull { it.monthKey == selectedMonthKey }

    val previous: MonthSummary?
        get() {
            val all = summary?.months.orEmpty()
            return all.getOrNull(all.indexOfFirst { it.monthKey == selectedMonthKey } - 1)
        }

    val latest: List<Movement> get() = movements.take(LATEST_MOVEMENTS)

    /** False while the movements of the selected month are not the ones held. */
    val showsContent: Boolean get() = selected != null && loadedMonthKey == selectedMonthKey
}

sealed interface FinanceOverviewIntent {
    /** First load and retry: does nothing once the selected month is on screen without errors. */
    data object Load : FinanceOverviewIntent

    data object Refresh : FinanceOverviewIntent

    data class MonthSelected(val monthKey: String) : FinanceOverviewIntent

    /** A movement was saved or deleted: drop what is on screen and reload. */
    data object MovementsChanged : FinanceOverviewIntent

    data class MovementClicked(val movement: Movement) : FinanceOverviewIntent

    data object SeeAllClicked : FinanceOverviewIntent

    data object RegisterPaymentClicked : FinanceOverviewIntent

    data object RegisterExpenseClicked : FinanceOverviewIntent
}

sealed interface FinanceOverviewEffect {
    data object OpenMovements : FinanceOverviewEffect

    data object OpenPaymentForm : FinanceOverviewEffect

    data object OpenExpenseForm : FinanceOverviewEffect

    data class OpenMovement(val movement: Movement) : FinanceOverviewEffect
}
