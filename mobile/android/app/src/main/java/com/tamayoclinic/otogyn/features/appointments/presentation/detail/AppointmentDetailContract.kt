package com.tamayoclinic.otogyn.features.appointments.presentation.detail

import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus

data class AppointmentDetailState(
    val appointment: AppointmentDetail? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val showCancelConfirmation: Boolean = false,
    val error: String? = null,
) {
    val showSkeleton: Boolean get() = isLoading && appointment == null

    /** Cancelled appointments hide the status picker and the cancel button. */
    val canModify: Boolean
        get() = appointment != null && appointment.status != AppointmentStatus.Cancelled

    /** Leaving while a change is saving would lose its notice; back waits until it ends. */
    val canNavigateBack: Boolean get() = !isSaving
}

sealed interface AppointmentDetailIntent {
    /** First load and retry. */
    data object Load : AppointmentDetailIntent

    data class StatusSelected(val status: AppointmentStatus) : AppointmentDetailIntent

    data object CancelClicked : AppointmentDetailIntent

    data object CancelDismissed : AppointmentDetailIntent

    data object CancelConfirmed : AppointmentDetailIntent

    data object EditClicked : AppointmentDetailIntent
}

sealed interface AppointmentDetailEffect {
    data object AppointmentChanged : AppointmentDetailEffect

    data class OpenEdit(val id: String) : AppointmentDetailEffect
}
