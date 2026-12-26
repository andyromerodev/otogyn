package com.tamayoclinic.otogyn.features.forms.presentation.presurgical

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.forms.domain.usecase.GetPresurgicalFormUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.ReviewPresurgicalFormUseCase
import com.tamayoclinic.otogyn.features.forms.presentation.formsErrorMessage
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

private const val LOAD_ERROR = "No se pudo cargar la ficha."
private const val REVIEW_ERROR = "No se pudo marcar como revisada."

class PresurgicalDetailViewModel(
    private val formId: String,
    private val getForm: GetPresurgicalFormUseCase,
    private val reviewForm: ReviewPresurgicalFormUseCase,
) : MviViewModel<PresurgicalDetailState, PresurgicalDetailIntent, PresurgicalDetailEffect>(PresurgicalDetailState()) {
    override fun onIntent(intent: PresurgicalDetailIntent) {
        when (intent) {
            PresurgicalDetailIntent.Load, PresurgicalDetailIntent.Retry -> load()
            PresurgicalDetailIntent.MarkReviewed -> markReviewed()
        }
    }

    private fun load() {
        if (state.value.isLoading || state.value.form != null) return
        setState { copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            try {
                val form = getForm(formId)
                setState { copy(form = form, isLoading = false) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                setState { copy(isLoading = false, loadError = formsErrorMessage(error, LOAD_ERROR)) }
            }
        }
    }

    private fun markReviewed() {
        if (state.value.isMarking || state.value.form?.status != "pending_review") return
        setState { copy(isMarking = true, actionError = null) }
        viewModelScope.launch {
            try {
                val form = reviewForm(formId)
                setState { copy(form = form, isMarking = false) }
                sendEffect(PresurgicalDetailEffect.Changed)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                reloadAfterFailure(formsErrorMessage(error, REVIEW_ERROR))
                sendEffect(PresurgicalDetailEffect.Changed)
            }
        }
    }

    /** A failed review may still have reached the server: without a fresh copy the form is dropped. */
    private suspend fun reloadAfterFailure(message: String) {
        try {
            val form = getForm(formId)
            setState { copy(form = form, isMarking = false, actionError = message) }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            setState { copy(form = null, isMarking = false, loadError = message) }
        }
    }
}
