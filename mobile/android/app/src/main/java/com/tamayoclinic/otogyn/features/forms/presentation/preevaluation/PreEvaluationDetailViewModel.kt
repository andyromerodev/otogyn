package com.tamayoclinic.otogyn.features.forms.presentation.preevaluation

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListPatientOptionsUseCase
import com.tamayoclinic.otogyn.features.forms.domain.model.PreEvaluationForm
import com.tamayoclinic.otogyn.features.forms.domain.usecase.CreatePatientFromPreEvaluationUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.DeletePreEvaluationFormUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.GetFormAttachmentUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.GetPreEvaluationFormUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.LinkPreEvaluationFormUseCase
import com.tamayoclinic.otogyn.features.forms.presentation.formsErrorMessage
import com.tamayoclinic.otogyn.features.patients.domain.usecase.GetPatientDetailUseCase
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

private const val SEARCH_DEBOUNCE_MILLIS = 250L
private const val LOAD_ERROR = "No se pudo cargar el formulario."
private const val LINK_ERROR = "No se pudo vincular el paciente."
private const val CREATE_ERROR = "No se pudo crear el paciente."
private const val DELETE_ERROR = "No se pudo eliminar el formulario de pre-evaluación."
private const val ATTACHMENT_ERROR = "No se pudo abrir el archivo."
private const val ATTACHMENT_MISSING_ERROR = "Archivo adjunto no encontrado."
private const val PICKER_ERROR = "No se pudieron cargar los pacientes."

class PreEvaluationDetailViewModel(
    private val formId: String,
    private val getForm: GetPreEvaluationFormUseCase,
    private val getPatientDetail: GetPatientDetailUseCase,
    private val listPatientOptions: ListPatientOptionsUseCase,
    private val linkForm: LinkPreEvaluationFormUseCase,
    private val createPatient: CreatePatientFromPreEvaluationUseCase,
    private val deleteForm: DeletePreEvaluationFormUseCase,
    private val getAttachment: GetFormAttachmentUseCase,
) : MviViewModel<PreEvaluationDetailState, PreEvaluationDetailIntent, PreEvaluationDetailEffect>(
    PreEvaluationDetailState(),
) {
    private var searchJob: Job? = null
    private var attachmentJob: Job? = null

    override fun onIntent(intent: PreEvaluationDetailIntent) {
        when (intent) {
            PreEvaluationDetailIntent.Load, PreEvaluationDetailIntent.Retry -> load()
            PreEvaluationDetailIntent.OpenPicker -> if (canAssignPatient()) {
                setState { copy(picker = PatientPickerState(), actionError = null) }
                search()
            }
            is PreEvaluationDetailIntent.PickerSearchChanged -> if (state.value.picker != null) {
                setState { copy(picker = picker?.copy(search = intent.value)) }
                search(SEARCH_DEBOUNCE_MILLIS)
            }
            PreEvaluationDetailIntent.PickerRetry -> search()
            PreEvaluationDetailIntent.PickerDismissed -> closePicker()
            is PreEvaluationDetailIntent.PatientSelected -> link(intent.patient.id, intent.patient.fullName)
            PreEvaluationDetailIntent.CreatePatientClicked -> if (canAssignPatient()) {
                setState { copy(confirmation = FormConfirmation.CreatePatient, actionError = null) }
            }
            PreEvaluationDetailIntent.DeleteClicked -> if (state.value.form != null && !state.value.isBusy) {
                setState { copy(confirmation = FormConfirmation.Delete, actionError = null) }
            }
            PreEvaluationDetailIntent.Confirmed -> confirm()
            PreEvaluationDetailIntent.ConfirmationDismissed -> setState { copy(confirmation = null) }
            is PreEvaluationDetailIntent.AttachmentClicked -> openAttachment(intent.key)
            PreEvaluationDetailIntent.AttachmentClosed -> {
                attachmentJob?.cancel()
                setState { copy(attachment = null, loadingAttachmentKey = null) }
            }
        }
    }

    /** A form that already has a patient is never linked or turned into a patient again. */
    private fun canAssignPatient(): Boolean = state.value.let {
        it.form != null && it.form.patientId == null && !it.isBusy
    }

    private fun load() {
        if (state.value.isLoading || state.value.form != null) return
        setState { copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            try {
                val form = getForm(formId)
                val patientName = form.patientId?.let { patientName(it) }
                setState { copy(form = form, linkedPatientName = patientName, isLoading = false) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                setState { copy(isLoading = false, loadError = formsErrorMessage(error, LOAD_ERROR)) }
            }
        }
    }

    /** The name is secondary: the form is still shown when it cannot be read. */
    private suspend fun patientName(id: String): String? = try {
        getPatientDetail(id).fullName
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }

    private fun search(delayMillis: Long = 0) {
        searchJob?.cancel()
        setState { copy(picker = picker?.copy(isLoading = true, error = null)) }
        searchJob = viewModelScope.launch {
            delay(delayMillis)
            val search = state.value.picker?.search ?: return@launch
            try {
                val options = listPatientOptions(search)
                ensureActive()
                setState { copy(picker = picker?.copy(options = options, isLoading = false)) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                setState {
                    copy(
                        picker = picker?.copy(
                            options = emptyList(),
                            isLoading = false,
                            error = formsErrorMessage(error, PICKER_ERROR),
                        ),
                    )
                }
            }
        }
    }

    private fun closePicker() {
        searchJob?.cancel()
        setState { copy(picker = null) }
    }

    private fun link(patientId: String, patientName: String) {
        if (!canAssignPatient()) return
        closePicker()
        change(LINK_ERROR) {
            val form = linkForm(formId, patientId)
            showAssigned(form, patientName)
            sendEffect(PreEvaluationDetailEffect.FormChanged(patientCreated = false))
        }
    }

    private fun confirm() {
        val confirmation = state.value.confirmation ?: return
        setState { copy(confirmation = null) }
        when (confirmation) {
            FormConfirmation.CreatePatient -> if (canAssignPatient()) {
                change(CREATE_ERROR, mayCreatePatient = true) { create() }
            }
            FormConfirmation.Delete -> change(DELETE_ERROR) {
                deleteForm(formId)
                // Stays busy: the screen is about to close.
                sendEffect(PreEvaluationDetailEffect.Deleted)
            }
        }
    }

    /** Looks at the form again first: an earlier attempt may have created the patient. */
    private suspend fun create() {
        val current = getForm(formId)
        val patientId = current.patientId
        if (patientId == null) {
            val created = createPatient(formId)
            showAssigned(created.form, created.patientName)
        } else {
            showAssigned(current, patientName(patientId))
        }
        sendEffect(PreEvaluationDetailEffect.FormChanged(patientCreated = true))
    }

    private fun showAssigned(form: PreEvaluationForm, patientName: String?) {
        setState { copy(form = form, linkedPatientName = patientName, isBusy = false) }
    }

    private fun change(fallback: String, mayCreatePatient: Boolean = false, action: suspend () -> Unit) {
        if (state.value.isBusy) return
        setState { copy(isBusy = true, actionError = null) }
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                reloadAfterFailure(formsErrorMessage(error, fallback))
                sendEffect(PreEvaluationDetailEffect.FormChanged(patientCreated = mayCreatePatient))
            }
        }
    }

    /**
     * A failed change may still have reached the server, so nothing is retried on what was on screen.
     * Without a fresh copy the form is dropped until it can be loaded again.
     */
    private suspend fun reloadAfterFailure(message: String) {
        try {
            val form = getForm(formId)
            val patientName = form.patientId?.let { patientName(it) }
            setState {
                copy(form = form, linkedPatientName = patientName, isBusy = false, actionError = message)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            setState { copy(form = null, linkedPatientName = null, isBusy = false, loadError = message) }
        }
    }

    private fun openAttachment(key: String) {
        if (state.value.loadingAttachmentKey != null || state.value.attachment != null) return
        setState { copy(loadingAttachmentKey = key, actionError = null) }
        attachmentJob = viewModelScope.launch {
            try {
                val attachment = getAttachment(formId, key)
                ensureActive()
                setState { copy(attachment = attachment, loadingAttachmentKey = null) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                // The client drops the body of a 404, so the server's message is repeated here.
                val message = if (error == AppError.NotFound) {
                    ATTACHMENT_MISSING_ERROR
                } else {
                    formsErrorMessage(error, ATTACHMENT_ERROR)
                }
                setState { copy(loadingAttachmentKey = null, actionError = message) }
            }
        }
    }
}
