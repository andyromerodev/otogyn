package com.tamayoclinic.otogyn.features.finances.presentation.overview

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.finances.domain.usecase.GetFinanceSummaryUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.GetMonthMovementsUseCase
import com.tamayoclinic.otogyn.features.finances.presentation.financeErrorMessage
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

class FinanceOverviewViewModel(
    private val getSummary: GetFinanceSummaryUseCase,
    private val getMovements: GetMonthMovementsUseCase,
) : MviViewModel<FinanceOverviewState, FinanceOverviewIntent, FinanceOverviewEffect>(FinanceOverviewState()) {
    private var loadJob: Job? = null

    override fun onIntent(intent: FinanceOverviewIntent) {
        when (intent) {
            FinanceOverviewIntent.Load -> loadIfNeeded()
            FinanceOverviewIntent.Refresh -> load(reloadSummary = true, isPull = true)
            FinanceOverviewIntent.MovementsChanged -> reloadAfterChange()
            is FinanceOverviewIntent.MovementClicked ->
                sendEffect(FinanceOverviewEffect.OpenMovement(intent.movement))
            is FinanceOverviewIntent.MonthSelected -> select(intent.monthKey)
            FinanceOverviewIntent.SeeAllClicked -> sendEffect(FinanceOverviewEffect.OpenMovements)
            FinanceOverviewIntent.RegisterPaymentClicked -> sendEffect(FinanceOverviewEffect.OpenPaymentForm)
            FinanceOverviewIntent.RegisterExpenseClicked -> sendEffect(FinanceOverviewEffect.OpenExpenseForm)
        }
    }

    private fun loadIfNeeded() {
        val current = state.value
        if (current.isLoading || (current.showsContent && current.error == null)) return
        load(reloadSummary = true)
    }

    /** The rows on screen are stale: opening one would let a save restore its old values. */
    private fun reloadAfterChange() {
        setState { copy(summary = null, movements = emptyList(), loadedMonthKey = null) }
        load(reloadSummary = true)
    }

    private fun select(monthKey: String) {
        if (monthKey == state.value.selectedMonthKey) return
        setState { copy(selectedMonthKey = monthKey, movements = emptyList(), loadedMonthKey = null) }
        load(reloadSummary = false)
    }

    private fun load(reloadSummary: Boolean, isPull: Boolean = false) {
        loadJob?.cancel()
        setState {
            copy(isLoading = true, isRefreshing = isPull, showSkeleton = !showsContent, error = null)
        }
        loadJob = viewModelScope.launch {
            try {
                val summary = state.value.summary.takeUnless { reloadSummary } ?: getSummary()
                ensureActive()
                val keys = state.value.copy(summary = summary).months.map { it.monthKey }
                val monthKey = state.value.selectedMonthKey?.takeIf { it in keys } ?: keys.firstOrNull()
                val movements = if (monthKey == null) emptyList() else getMovements(monthKey)
                // A replaced load must not show, even if its request could not be cancelled.
                ensureActive()
                setState {
                    copy(
                        summary = summary,
                        selectedMonthKey = monthKey,
                        movements = movements,
                        loadedMonthKey = monthKey,
                        isLoading = false,
                        isRefreshing = false,
                        showSkeleton = false,
                        // An empty series leaves nothing to show.
                        error = if (monthKey == null) financeErrorMessage(IllegalStateException()) else null,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                setState {
                    copy(
                        isLoading = false,
                        isRefreshing = false,
                        showSkeleton = false,
                        error = financeErrorMessage(error),
                    )
                }
            }
        }
    }
}
