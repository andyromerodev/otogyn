package com.tamayoclinic.otogyn.features.patients.presentation.list

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientFilter
import com.tamayoclinic.otogyn.features.patients.domain.usecase.ListPatientsUseCase
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

private const val SEARCH_DEBOUNCE_MILLIS = 300L
private const val OFFLINE_ERROR = "Sin conexión. Revisa tu internet e inténtalo de nuevo."
private const val SERVER_ERROR = "Ocurrió un error en el servidor. Inténtalo de nuevo."

class PatientListViewModel(private val listPatients: ListPatientsUseCase) :
    MviViewModel<PatientListState, PatientListIntent, PatientListEffect>(PatientListState()) {
    private data class Query(val search: String, val filter: PatientFilter)

    private var loadJob: Job? = null

    /** The query and last page of the list on screen; null while there is no list. */
    private var shownQuery: Query? = null
    private var shownPage = 0

    override fun onIntent(intent: PatientListIntent) {
        when (intent) {
            PatientListIntent.Load -> load()
            PatientListIntent.Refresh -> loadFirstPage(showSkeleton = false)
            is PatientListIntent.SearchChanged -> search(intent.value)
            is PatientListIntent.FilterSelected -> select(intent.filter)
            PatientListIntent.LoadMore -> loadMore()
            is PatientListIntent.PatientClicked -> sendEffect(PatientListEffect.OpenDetail(intent.id))
            PatientListIntent.CreateClicked -> sendEffect(PatientListEffect.OpenCreate)
        }
    }

    private fun load() {
        val current = state.value
        if (current.isLoading || current.patients.isNotEmpty()) return
        // An empty list that loaded fine is a result, not a reason to ask again.
        if (shownQuery != null && current.error == null) return
        loadFirstPage()
    }

    private fun search(value: String) {
        if (value == state.value.search) return
        setState { copy(search = value) }
        loadFirstPage(SEARCH_DEBOUNCE_MILLIS)
    }

    private fun select(filter: PatientFilter) {
        if (filter == state.value.filter) return
        setState { copy(filter = filter) }
        loadFirstPage()
    }

    private fun loadFirstPage(delayMillis: Long = 0, showSkeleton: Boolean = true) {
        loadJob?.cancel()
        setState {
            copy(
                isLoading = true,
                isLoadingMore = false,
                showSkeleton = showSkeleton,
                error = null,
            )
        }
        loadJob = viewModelScope.launch {
            delay(delayMillis)
            val query = Query(state.value.search, state.value.filter)
            try {
                val result = listPatients(query.search, query.filter, 1)
                // A replaced load must not show, even if its request could not be cancelled.
                ensureActive()
                shownQuery = query
                shownPage = result.page
                setState {
                    copy(
                        patients = result.items.distinctBy { it.id },
                        allTotal = result.allTotal,
                        canLoadMore = result.page < result.totalPages,
                        isLoading = false,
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
                    setState { copy(patients = emptyList(), canLoadMore = false) }
                }
                setState { copy(isLoading = false, showSkeleton = false, error = patientErrorMessage(error)) }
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
                val result = listPatients(query.search, query.filter, shownPage + 1)
                ensureActive()
                shownPage = result.page
                setState {
                    copy(
                        patients = (patients + result.items).distinctBy { it.id },
                        allTotal = result.allTotal,
                        canLoadMore = result.page < result.totalPages,
                        isLoadingMore = false,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                setState { copy(isLoadingMore = false, error = patientErrorMessage(error)) }
            }
        }
    }
}

/** What the patient screens say about a failure that needs no screen specific message. */
internal fun patientErrorMessage(error: Exception): String =
    if (error == AppError.Network) OFFLINE_ERROR else SERVER_ERROR
