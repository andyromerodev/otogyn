package com.tamayoclinic.otogyn.features.dashboard.presentation

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.dashboard.domain.usecase.GetDashboardUseCase
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

private const val OFFLINE_ERROR = "Sin conexión. Revisa tu internet e inténtalo de nuevo."
private const val SERVER_ERROR = "Ocurrió un error en el servidor. Inténtalo de nuevo."

class DashboardViewModel(private val getDashboard: GetDashboardUseCase) :
    MviViewModel<DashboardState, DashboardIntent, DashboardEffect>(DashboardState()) {
    private var loadJob: Job? = null

    override fun onIntent(intent: DashboardIntent) {
        when (intent) {
            DashboardIntent.Load -> load()
            DashboardIntent.Refresh -> loadDashboard(showSkeleton = false, showRefreshIndicator = true)
            DashboardIntent.TabShown -> refreshInBackground()
            DashboardIntent.Foregrounded -> refreshInBackground()
            // A change must also cancel an in-flight load, whose answer would be stale.
            DashboardIntent.AppointmentChanged -> loadDashboard(showSkeleton = false, showRefreshIndicator = false)
            is DashboardIntent.AppointmentClicked -> sendEffect(DashboardEffect.OpenDetail(intent.id))
            DashboardIntent.AllAppointmentsClicked -> sendEffect(DashboardEffect.OpenAppointments)
            DashboardIntent.NewAppointmentClicked -> sendEffect(DashboardEffect.OpenCreate)
        }
    }

    private fun load() {
        val current = state.value
        if (current.isLoading || current.summary != null) return
        loadDashboard(showSkeleton = true)
    }

    /** Silent refresh when content is on screen; a coalesced load never repeats a running one. */
    private fun refreshInBackground() {
        val current = state.value
        if (current.isLoading) return
        if (current.summary != null) {
            loadDashboard(showSkeleton = false, showRefreshIndicator = false)
        } else {
            load()
        }
    }

    private fun loadDashboard(showSkeleton: Boolean, showRefreshIndicator: Boolean = false) {
        loadJob?.cancel()
        setState {
            copy(
                isLoading = true,
                isRefreshing = showRefreshIndicator,
                showSkeleton = showSkeleton,
                error = null,
            )
        }
        loadJob = viewModelScope.launch {
            try {
                val data = getDashboard()
                // A replaced load must not show, even if its request could not be cancelled.
                ensureActive()
                setState {
                    copy(
                        summary = data.summary,
                        appointments = data.appointments,
                        isLoading = false,
                        isRefreshing = false,
                        showSkeleton = false,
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
                        error = dashboardErrorMessage(error),
                    )
                }
            }
        }
    }
}

/** What the dashboard says about a failure that needs no screen specific message. */
internal fun dashboardErrorMessage(error: Exception): String = when (error) {
    is AppError.Validation -> error.message
    AppError.Network -> OFFLINE_ERROR
    else -> SERVER_ERROR
}
