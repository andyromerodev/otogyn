package com.tamayoclinic.otogyn.features.appointments.presentation.detail

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.CancelAppointmentUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ChangeAppointmentStatusUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.GetAppointmentUseCase
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

private const val NOT_FOUND_ERROR = "No encontramos esta cita."
private const val OFFLINE_ERROR = "Sin conexión. Revisa tu internet e inténtalo de nuevo."
private const val SERVER_ERROR = "Ocurrió un error en el servidor. Inténtalo de nuevo."

class AppointmentDetailViewModel(
    private val appointmentId: String,
    private val getAppointment: GetAppointmentUseCase,
    private val changeStatus: ChangeAppointmentStatusUseCase,
    private val cancelAppointment: CancelAppointmentUseCase,
) : MviViewModel<AppointmentDetailState, AppointmentDetailIntent, AppointmentDetailEffect>(
    AppointmentDetailState(),
) {
    private var loadJob: Job? = null
    private var mutationJob: Job? = null

    override fun onIntent(intent: AppointmentDetailIntent) {
        when (intent) {
            AppointmentDetailIntent.Load -> load()
            is AppointmentDetailIntent.StatusSelected -> selectStatus(intent.status)
            AppointmentDetailIntent.CancelClicked -> askCancel()
            AppointmentDetailIntent.CancelDismissed -> setState { copy(showCancelConfirmation = false) }
            AppointmentDetailIntent.CancelConfirmed -> confirmCancel()
        }
    }

    /** Keeps the appointment on screen while reloading, unless it no longer exists. */
    private fun load() {
        loadJob?.cancel()
        setState { copy(isLoading = true, error = null) }
        loadJob = viewModelScope.launch {
            try {
                val appointment = getAppointment(appointmentId)
                ensureActive()
                setState { copy(appointment = appointment, isLoading = false) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                setState {
                    if (error == AppError.NotFound) {
                        copy(appointment = null, isLoading = false, error = NOT_FOUND_ERROR)
                    } else {
                        copy(isLoading = false, error = appointmentDetailErrorMessage(error))
                    }
                }
            }
        }
    }

    private fun selectStatus(status: AppointmentStatus) {
        val current = state.value
        val appointment = current.appointment ?: return
        if (current.isSaving || appointment.status == AppointmentStatus.Cancelled) return
        if (status == appointment.status || status == AppointmentStatus.Cancelled || status == AppointmentStatus.Unknown) {
            return
        }
        setState { copy(isSaving = true, error = null, showCancelConfirmation = false) }
        mutationJob = viewModelScope.launch {
            try {
                changeStatus(appointmentId, status)
                ensureActive()
                sendEffect(AppointmentDetailEffect.AppointmentChanged)
                // The detail endpoint owns the labels and the new state.
                val updated = getAppointment(appointmentId)
                ensureActive()
                finishMutation(updated)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                failMutation(error)
            }
        }
    }

    private fun askCancel() {
        val current = state.value
        val appointment = current.appointment ?: return
        if (current.isSaving || appointment.status == AppointmentStatus.Cancelled) return
        setState { copy(showCancelConfirmation = true) }
    }

    private fun confirmCancel() {
        val current = state.value
        val appointment = current.appointment ?: return
        if (current.isSaving || appointment.status == AppointmentStatus.Cancelled) return
        setState { copy(isSaving = true, showCancelConfirmation = false, error = null) }
        mutationJob = viewModelScope.launch {
            try {
                cancelAppointment(appointmentId)
                ensureActive()
                sendEffect(AppointmentDetailEffect.AppointmentChanged)
                val updated = getAppointment(appointmentId)
                ensureActive()
                finishMutation(updated)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                failMutation(error)
            }
        }
    }

    private fun finishMutation(updated: AppointmentDetail) {
        setState {
            copy(
                appointment = updated,
                isSaving = false,
                showCancelConfirmation = false,
            )
        }
    }

    private fun failMutation(error: Exception) {
        setState {
            copy(
                isSaving = false,
                error = appointmentDetailErrorMessage(error),
            )
        }
    }
}

/** Server rejections (400) keep their message; the rest use the fixed project copy. */
internal fun appointmentDetailErrorMessage(error: Exception): String = when (error) {
    is AppError.Validation -> error.message
    AppError.NotFound -> NOT_FOUND_ERROR
    AppError.Network -> OFFLINE_ERROR
    else -> SERVER_ERROR
}
