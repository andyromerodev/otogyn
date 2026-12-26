package com.tamayoclinic.otogyn.features.forms.presentation.preevaluation

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.forms.domain.model.FormFilter
import com.tamayoclinic.otogyn.features.forms.domain.model.FormPage
import com.tamayoclinic.otogyn.features.forms.domain.model.PreEvaluationForm
import com.tamayoclinic.otogyn.features.forms.domain.usecase.DeletePreEvaluationFormUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.ListPreEvaluationFormsUseCase
import com.tamayoclinic.otogyn.features.forms.presentation.formsErrorMessage
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

private const val SEARCH_DEBOUNCE_MILLIS = 300L
private const val LOAD_ERROR = "No se pudo cargar la lista de formularios de pre-evaluacion."
private const val DELETE_ERROR = "No se pudo eliminar el formulario de pre-evaluación."

/** The paging rules both form lists share. */
internal class FormsPager<T>(
    private val scope: CoroutineScope,
    private val current: () -> PagedList<T>,
    private val update: (PagedList<T>.() -> PagedList<T>) -> Unit,
    private val fetch: suspend (search: String, filter: FormFilter, page: Int) -> FormPage<T>,
    private val idOf: (T) -> String,
    private val errorMessage: (Exception) -> String,
) {
    private data class Query(val search: String, val filter: FormFilter)

    private var loadJob: Job? = null

    /** The query and last page of the rows on screen; null while there is no list. */
    private var shownQuery: Query? = null
    private var shownPage = 0

    /** First load and retry: does nothing with rows on screen or a loaded empty list. */
    fun load() {
        val list = current()
        if (list.isLoading || list.items.isNotEmpty()) return
        if (shownQuery != null && list.error == null) return
        loadFirstPage()
    }

    fun refresh() = loadFirstPage(showSkeleton = false)

    /** Drops the rows before asking again, so that none of them is shown after a change. */
    fun reload() {
        shownQuery = null
        update { copy(items = emptyList(), canLoadMore = false) }
        loadFirstPage()
    }

    fun search(value: String) {
        if (value == current().search) return
        update { copy(search = value) }
        loadFirstPage(SEARCH_DEBOUNCE_MILLIS)
    }

    fun select(filter: FormFilter) {
        if (filter == current().filter) return
        update { copy(filter = filter) }
        loadFirstPage()
    }

    fun loadMore() {
        val list = current()
        if (!list.canLoadMore || list.isLoading || list.isLoadingMore) return
        val query = shownQuery ?: return
        update { copy(isLoadingMore = true, error = null) }
        loadJob = scope.launch {
            try {
                val result = fetch(query.search, query.filter, shownPage + 1)
                ensureActive()
                shownPage = result.page
                update {
                    copy(
                        items = (items + result.items).distinctBy(idOf),
                        allTotal = result.allTotal,
                        canLoadMore = result.page < result.totalPages,
                        isLoadingMore = false,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                update { copy(isLoadingMore = false, error = errorMessage(error)) }
            }
        }
    }

    private fun loadFirstPage(delayMillis: Long = 0, showSkeleton: Boolean = true) {
        loadJob?.cancel()
        update { copy(isLoading = true, isLoadingMore = false, showSkeleton = showSkeleton, error = null) }
        loadJob = scope.launch {
            delay(delayMillis)
            val query = Query(current().search, current().filter)
            try {
                val result = fetch(query.search, query.filter, 1)
                // A replaced load must not show, even if its request could not be cancelled.
                ensureActive()
                shownQuery = query
                shownPage = result.page
                update {
                    copy(
                        items = result.items.distinctBy(idOf),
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
                // Rows that answer another query would be misleading.
                if (query != shownQuery) {
                    shownQuery = null
                    update { copy(items = emptyList(), canLoadMore = false) }
                }
                update { copy(isLoading = false, showSkeleton = false, error = errorMessage(error)) }
            }
        }
    }
}

class PreEvaluationListViewModel(
    listForms: ListPreEvaluationFormsUseCase,
    private val deleteForm: DeletePreEvaluationFormUseCase,
) : MviViewModel<PreEvaluationListState, PreEvaluationListIntent, PreEvaluationListEffect>(PreEvaluationListState()) {
    private val pager = FormsPager<PreEvaluationForm>(
        scope = viewModelScope,
        current = { state.value.list },
        update = { change -> setState { copy(list = list.change()) } },
        fetch = { search, filter, page -> listForms(search, filter, page) },
        idOf = { it.id },
        errorMessage = { formsErrorMessage(it, LOAD_ERROR) },
    )

    override fun onIntent(intent: PreEvaluationListIntent) {
        when (intent) {
            PreEvaluationListIntent.Load -> pager.load()
            PreEvaluationListIntent.Refresh -> pager.refresh()
            is PreEvaluationListIntent.SearchChanged -> pager.search(intent.value)
            is PreEvaluationListIntent.FilterSelected -> pager.select(intent.filter)
            PreEvaluationListIntent.LoadMore -> pager.loadMore()
            is PreEvaluationListIntent.FormClicked -> sendEffect(PreEvaluationListEffect.OpenDetail(intent.id))
            is PreEvaluationListIntent.DeleteClicked -> if (!state.value.isDeleting) {
                setState { copy(pendingDelete = intent.form, successMessage = null, actionError = null) }
            }
            PreEvaluationListIntent.DeleteConfirmed -> delete()
            PreEvaluationListIntent.DeleteDismissed ->
                if (!state.value.isDeleting) setState { copy(pendingDelete = null) }
            PreEvaluationListIntent.FormsChanged -> {
                setState { copy(successMessage = null, actionError = null) }
                pager.reload()
            }
        }
    }

    private fun delete() {
        val form = state.value.pendingDelete ?: return
        if (state.value.isDeleting) return
        setState { copy(isDeleting = true, successMessage = null, actionError = null) }
        viewModelScope.launch {
            try {
                deleteForm(form.id)
                setState {
                    copy(
                        pendingDelete = null,
                        isDeleting = false,
                        successMessage = "Se eliminó el registro de pre-evaluación de ${form.fullName}.",
                    )
                }
                pager.reload()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                setState {
                    copy(pendingDelete = null, isDeleting = false, actionError = formsErrorMessage(error, DELETE_ERROR))
                }
                // A lost answer may hide a deletion the server did make.
                pager.reload()
            }
        }
    }
}
