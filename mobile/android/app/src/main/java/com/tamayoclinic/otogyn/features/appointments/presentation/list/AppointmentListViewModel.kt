package com.tamayoclinic.otogyn.features.appointments.presentation.list

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentFilter
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentQuery
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListAppointmentsUseCase
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

private const val SEARCH_DEBOUNCE_MILLIS = 300L
private const val OFFLINE_ERROR = "Sin conexión. Revisa tu internet e inténtalo de nuevo."
private const val SERVER_ERROR = "Ocurrió un error en el servidor. Inténtalo de nuevo."

class AppointmentListViewModel(private val listAppointments: ListAppointmentsUseCase) :
    MviViewModel<AppointmentListState, AppointmentListIntent, AppointmentListEffect>(AppointmentListState()) {
    private data class Query(val search: String, val filter: AppointmentFilter)

    private var loadJob: Job? = null

    /** The query and last page of the list on screen; null while there is no list. */
    private var shownQuery: Query? = null
    private var shownPage = 0

    override fun onIntent(intent: AppointmentListIntent) {
        when (intent) {
            AppointmentListIntent.Load -> load()
            AppointmentListIntent.Refresh -> loadFirstPage(showSkeleton = false, showRefreshIndicator = true)
            AppointmentListIntent.AppointmentChanged -> refreshAfterChange()
            is AppointmentListIntent.SearchChanged -> search(intent.value)
            is AppointmentListIntent.FilterSelected -> select(intent.filter)
            AppointmentListIntent.LoadMore -> loadMore()
            is AppointmentListIntent.AppointmentClicked -> sendEffect(AppointmentListEffect.OpenDetail(intent.id))
            AppointmentListIntent.CreateClicked -> sendEffect(AppointmentListEffect.OpenCreate)
        }
    }

    private fun load() {
        val current = state.value
        if (current.isLoading || current.appointments.isNotEmpty()) return
        // An empty list that loaded fine is a result, not a reason to ask again.
        if (shownQuery != null && current.error == null) return
        loadFirstPage()
    }

    /** Loaded or in flight: cancel the pending load and reload the current query silently. */
    private fun refreshAfterChange() {
        val current = state.value
        if (shownQuery == null && !current.isLoading && !current.isLoadingMore) return
        loadFirstPage(showSkeleton = false, showRefreshIndicator = false)
    }

    private fun search(value: String) {
        if (value == state.value.search) return
        setState { copy(search = value) }
        loadFirstPage(SEARCH_DEBOUNCE_MILLIS)
    }

    private fun select(filter: AppointmentFilter) {
        if (filter == state.value.filter) return
        setState { copy(filter = filter) }
        loadFirstPage()
    }

    private fun loadFirstPage(
        delayMillis: Long = 0,
        showSkeleton: Boolean = true,
        showRefreshIndicator: Boolean = false,
    ) {
        loadJob?.cancel()
        setState {
            copy(
                isLoading = true,
                isRefreshing = showRefreshIndicator,
                isLoadingMore = false,
                showSkeleton = showSkeleton,
                error = null,
            )
        }
        loadJob = viewModelScope.launch {
            delay(delayMillis)
            val query = Query(state.value.search, state.value.filter)
            try {
                val result = listAppointments(
                    AppointmentQuery(
                        search = query.search,
                        filter = query.filter,
                        page = 1,
                    ),
                )
                // A replaced load must not show, even if its request could not be cancelled.
                ensureActive()
                shownQuery = query
                shownPage = result.page
                setState {
                    copy(
                        appointments = result.items.distinctBy { it.id },
                        allTotal = result.allTotal,
                        canLoadMore = result.page < result.totalPages,
                        isLoading = false,
                        isRefreshing = false,
                        showSkeleton = false,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                // A list that answers another query would be misleading.
                if (query != shownQuery) {
                    shownQuery = null
                    setState { copy(appointments = emptyList(), canLoadMore = false) }
                }
                setState {
                    copy(
                        isLoading = false,
                        isRefreshing = false,
                        showSkeleton = false,
                        error = appointmentListErrorMessage(error),
                    )
                }
            }
        }
    }

    private fun loadMore() {
        val current = state.value
        if (!current.canLoadMore || current.isLoading || current.isLoadingMore) return
        val query = shownQuery ?: return
        setState { copy(isLoadingMore = true, error = null) }
        loadJob = viewModelScope.launch {
            try {
                val result = listAppointments(
                    AppointmentQuery(
                        search = query.search,
                        filter = query.filter,
                        page = shownPage + 1,
                    ),
                )
                ensureActive()
                shownPage = result.page
                setState {
                    copy(
                        appointments = (appointments + result.items).distinctBy { it.id },
                        allTotal = result.allTotal,
                        canLoadMore = result.page < result.totalPages,
                        isLoadingMore = false,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                setState { copy(isLoadingMore = false, error = appointmentListErrorMessage(error)) }
            }
        }
    }
}

internal fun appointmentListErrorMessage(error: Exception): String = when (error) {
    is AppError.Validation -> error.message
    AppError.Network -> OFFLINE_ERROR
    else -> SERVER_ERROR
}
