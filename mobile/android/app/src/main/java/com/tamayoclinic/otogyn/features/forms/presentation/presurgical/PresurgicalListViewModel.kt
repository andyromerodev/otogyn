package com.tamayoclinic.otogyn.features.forms.presentation.presurgical

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalForm
import com.tamayoclinic.otogyn.features.forms.domain.usecase.ListPresurgicalFormsUseCase
import com.tamayoclinic.otogyn.features.forms.presentation.PRESURGICAL_FORM_PUBLIC_URL
import com.tamayoclinic.otogyn.features.forms.presentation.formsErrorMessage
import com.tamayoclinic.otogyn.features.forms.presentation.preevaluation.FormsPager
import com.tamayoclinic.otogyn.features.forms.presentation.presurgicalShareUrl
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val COPY_MESSAGE_MILLIS = 2500L
private const val LOAD_ERROR = "No se pudieron cargar las fichas."

class PresurgicalListViewModel(listForms: ListPresurgicalFormsUseCase) :
    MviViewModel<PresurgicalListState, PresurgicalListIntent, PresurgicalListEffect>(PresurgicalListState()) {
    private var copyJob: Job? = null

    private val pager = FormsPager<PresurgicalForm>(
        scope = viewModelScope,
        current = { state.value.list },
        update = { change -> setState { copy(list = list.change()) } },
        fetch = { search, filter, page -> listForms(search, filter, page) },
        idOf = { it.id },
        errorMessage = { formsErrorMessage(it, LOAD_ERROR) },
    )

    override fun onIntent(intent: PresurgicalListIntent) {
        when (intent) {
            PresurgicalListIntent.Load -> pager.load()
            PresurgicalListIntent.Refresh -> pager.refresh()
            is PresurgicalListIntent.SearchChanged -> pager.search(intent.value)
            is PresurgicalListIntent.FilterSelected -> pager.select(intent.filter)
            PresurgicalListIntent.LoadMore -> pager.loadMore()
            is PresurgicalListIntent.FormClicked -> sendEffect(PresurgicalListEffect.OpenDetail(intent.id))
            PresurgicalListIntent.FormsChanged -> pager.reload()
            PresurgicalListIntent.CopyLinkClicked ->
                sendEffect(PresurgicalListEffect.CopyLink(PRESURGICAL_FORM_PUBLIC_URL))
            is PresurgicalListIntent.LinkCopied -> showCopyStatus(intent.success)
            PresurgicalListIntent.ShareClicked -> sendEffect(PresurgicalListEffect.Share(presurgicalShareUrl()))
        }
    }

    private fun showCopyStatus(success: Boolean) {
        copyJob?.cancel()
        setState { copy(copyStatus = if (success) CopyStatus.Copied else CopyStatus.Failed) }
        copyJob = viewModelScope.launch {
            delay(COPY_MESSAGE_MILLIS)
            setState { copy(copyStatus = CopyStatus.Idle) }
        }
    }
}
