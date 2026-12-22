package com.tamayoclinic.otogyn.features.appointments.presentation.detail

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.CancelAppointmentUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ChangeAppointmentStatusUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.GetAppointmentUseCase
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentStatusLabel
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

private const val NOT_FOUND_ERROR = "No encontramos esta cita."
private const val OFFLINE_ERROR = "Sin conexión. Revisa tu internet e inténtalo de nuevo."
private const val SERVER_ERROR = "Ocurrió un error en el servidor. Inténtalo de nuevo."
private const val STATUS_SAVED_RELOAD_FAILED = "Estado actualizado, pero no se pudo recargar la cita."
private const val CANCEL_SAVED_RELOAD_FAILED = "Cita cancelada, pero no se pudo recargar la cita."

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
            AppointmentDetailIntent.EditClicked -> openEdit()
        }
    }

    private fun openEdit() {
        val current = state.value
        val appointment = current.appointment ?: return
        if (current.isSaving || appointment.status == AppointmentStatus.Cancelled) return
        sendEffect(AppointmentDetailEffect.OpenEdit(appointment.id))
    }

    /** Keeps the appointment on screen while reloading, unless it no longer exists. */
    private fun load() {
        if (state.value.isSaving) return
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
        val applied = appointment.copy(status = status, statusLabel = appointmentStatusLabel(status))
        beginMutation()
        mutationJob = viewModelScope.launch {
            try {
                changeStatus(appointmentId, status)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                failMutation(error)
                return@launch
            }
            ensureActive()
            sendEffect(AppointmentDetailEffect.AppointmentChanged)
            // The detail endpoint owns the labels; if it fails, the applied status stays visible.
            reloadAfterMutation(applied, STATUS_SAVED_RELOAD_FAILED)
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
        val applied = appointment.copy(
            status = AppointmentStatus.Cancelled,
            statusLabel = appointmentStatusLabel(AppointmentStatus.Cancelled),
        )
        beginMutation()
        mutationJob = viewModelScope.launch {
            try {
                cancelAppointment(appointmentId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                failMutation(error)
                return@launch
            }
            ensureActive()
            sendEffect(AppointmentDetailEffect.AppointmentChanged)
            reloadAfterMutation(applied, CANCEL_SAVED_RELOAD_FAILED)
        }
    }

    /** A reload in flight when saving starts must not overwrite the change later. */
    private fun beginMutation() {
        loadJob?.cancel()
        setState {
            copy(
                isLoading = false,
                isSaving = true,
                showCancelConfirmation = false,
                error = null,
            )
        }
    }

    private suspend fun reloadAfterMutation(applied: AppointmentDetail, savedReloadFailedMessage: String) {
        try {
            val updated = getAppointment(appointmentId)
            currentCoroutineContext().ensureActive()
            finishMutation(updated)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
            setState {
                copy(
                    appointment = applied,
                    isSaving = false,
                    isLoading = false,
                    showCancelConfirmation = false,
                    error = savedReloadFailedMessage,
                )
            }
        }
    }

    private fun finishMutation(updated: AppointmentDetail) {
        setState {
            copy(
                appointment = updated,
                isSaving = false,
                isLoading = false,
                showCancelConfirmation = false,
                error = null,
            )
        }
    }

    private fun failMutation(error: Exception) {
        setState {
            copy(
                isSaving = false,
                isLoading = false,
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
