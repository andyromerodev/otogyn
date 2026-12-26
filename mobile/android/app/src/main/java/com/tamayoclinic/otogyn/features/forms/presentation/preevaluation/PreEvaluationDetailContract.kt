package com.tamayoclinic.otogyn.features.forms.presentation.preevaluation

import com.tamayoclinic.otogyn.features.appointments.domain.model.PatientOption
import com.tamayoclinic.otogyn.features.forms.domain.model.FormAttachment
import com.tamayoclinic.otogyn.features.forms.domain.model.PreEvaluationForm

data class PatientPickerState(
    val search: String = "",
    val options: List<PatientOption> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
)

enum class FormConfirmation { CreatePatient, Delete }

data class PreEvaluationDetailState(
    val form: PreEvaluationForm? = null,
    val isLoading: Boolean = false,
    val loadError: String? = null,
    val linkedPatientName: String? = null,
    /** A change is running: no other one may start. */
    val isBusy: Boolean = false,
    val actionError: String? = null,
    val picker: PatientPickerState? = null,
    val confirmation: FormConfirmation? = null,
    val loadingAttachmentKey: String? = null,
    val attachment: FormAttachment? = null,
)

sealed interface PreEvaluationDetailIntent {
    data object Load : PreEvaluationDetailIntent

    data object Retry : PreEvaluationDetailIntent

    data object OpenPicker : PreEvaluationDetailIntent

    data class PickerSearchChanged(val value: String) : PreEvaluationDetailIntent

    data object PickerRetry : PreEvaluationDetailIntent

    data object PickerDismissed : PreEvaluationDetailIntent

    data class PatientSelected(val patient: PatientOption) : PreEvaluationDetailIntent

    data object CreatePatientClicked : PreEvaluationDetailIntent

    data object DeleteClicked : PreEvaluationDetailIntent

    data object Confirmed : PreEvaluationDetailIntent

    data object ConfirmationDismissed : PreEvaluationDetailIntent

    data class AttachmentClicked(val key: String) : PreEvaluationDetailIntent

    data object AttachmentClosed : PreEvaluationDetailIntent
}

sealed interface PreEvaluationDetailEffect {
    data class FormChanged(val patientCreated: Boolean) : PreEvaluationDetailEffect

    data object Deleted : PreEvaluationDetailEffect
}
