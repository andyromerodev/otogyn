package com.tamayoclinic.otogyn.features.forms.presentation.presurgical

import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalForm

data class PresurgicalDetailState(
    val form: PresurgicalForm? = null,
    val isLoading: Boolean = false,
    val loadError: String? = null,
    val isMarking: Boolean = false,
    val actionError: String? = null,
)

sealed interface PresurgicalDetailIntent {
    data object Load : PresurgicalDetailIntent

    data object Retry : PresurgicalDetailIntent

    data object MarkReviewed : PresurgicalDetailIntent
}

sealed interface PresurgicalDetailEffect {
    /** The list is stale: the form was reviewed, or may have been. */
    data object Changed : PresurgicalDetailEffect
}
