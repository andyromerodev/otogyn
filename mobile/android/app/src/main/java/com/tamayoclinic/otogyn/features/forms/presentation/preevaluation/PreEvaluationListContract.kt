package com.tamayoclinic.otogyn.features.forms.presentation.preevaluation

import com.tamayoclinic.otogyn.features.forms.domain.model.FormFilter
import com.tamayoclinic.otogyn.features.forms.domain.model.PreEvaluationForm

/** A searched, filtered and paged list, as both form lists keep it. */
data class PagedList<T>(
    val items: List<T> = emptyList(),
    val search: String = "",
    val filter: FormFilter = FormFilter.All,
    val allTotal: Int = 0,
    val isLoading: Boolean = false,
    val showSkeleton: Boolean = false,
    val isLoadingMore: Boolean = false,
    val canLoadMore: Boolean = false,
    val error: String? = null,
)

data class PreEvaluationListState(
    val list: PagedList<PreEvaluationForm> = PagedList(),
    /** The form whose deletion waits for confirmation. */
    val pendingDelete: PreEvaluationForm? = null,
    val isDeleting: Boolean = false,
    val successMessage: String? = null,
    val actionError: String? = null,
)

sealed interface PreEvaluationListIntent {
    data object Load : PreEvaluationListIntent

    data object Refresh : PreEvaluationListIntent

    data class SearchChanged(val value: String) : PreEvaluationListIntent

    data class FilterSelected(val filter: FormFilter) : PreEvaluationListIntent

    data object LoadMore : PreEvaluationListIntent

    data class FormClicked(val id: String) : PreEvaluationListIntent

    data class DeleteClicked(val form: PreEvaluationForm) : PreEvaluationListIntent

    data object DeleteConfirmed : PreEvaluationListIntent

    data object DeleteDismissed : PreEvaluationListIntent

    /** A form was changed elsewhere: the rows on screen are stale. */
    data object FormsChanged : PreEvaluationListIntent
}

sealed interface PreEvaluationListEffect {
    data class OpenDetail(val id: String) : PreEvaluationListEffect
}
