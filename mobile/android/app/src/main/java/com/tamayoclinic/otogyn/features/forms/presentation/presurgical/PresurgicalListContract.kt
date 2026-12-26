package com.tamayoclinic.otogyn.features.forms.presentation.presurgical

import com.tamayoclinic.otogyn.features.forms.domain.model.FormFilter
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalForm
import com.tamayoclinic.otogyn.features.forms.presentation.preevaluation.PagedList

enum class CopyStatus { Idle, Copied, Failed }

data class PresurgicalListState(
    val list: PagedList<PresurgicalForm> = PagedList(),
    val copyStatus: CopyStatus = CopyStatus.Idle,
)

sealed interface PresurgicalListIntent {
    data object Load : PresurgicalListIntent

    data object Refresh : PresurgicalListIntent

    data class SearchChanged(val value: String) : PresurgicalListIntent

    data class FilterSelected(val filter: FormFilter) : PresurgicalListIntent

    data object LoadMore : PresurgicalListIntent

    data class FormClicked(val id: String) : PresurgicalListIntent

    data object FormsChanged : PresurgicalListIntent

    data object CopyLinkClicked : PresurgicalListIntent

    /** What happened on the clipboard. */
    data class LinkCopied(val success: Boolean) : PresurgicalListIntent

    data object ShareClicked : PresurgicalListIntent
}

sealed interface PresurgicalListEffect {
    data class OpenDetail(val id: String) : PresurgicalListEffect

    data class CopyLink(val url: String) : PresurgicalListEffect

    data class Share(val url: String) : PresurgicalListEffect
}
