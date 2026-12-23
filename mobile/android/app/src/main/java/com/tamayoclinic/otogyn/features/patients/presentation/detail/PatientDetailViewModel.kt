package com.tamayoclinic.otogyn.features.patients.presentation.detail

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.patients.domain.usecase.GetPatientDetailUseCase
import com.tamayoclinic.otogyn.features.patients.presentation.list.patientErrorMessage
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

private const val NOT_FOUND_ERROR = "No encontramos este paciente."

class PatientDetailViewModel(
    private val patientId: String,
    /** Only the list knows it: the detail response does not include it. */
    private val hasUrgentAppointment: Boolean,
    private val getPatientDetail: GetPatientDetailUseCase,
) : MviViewModel<PatientDetailState, PatientDetailIntent, PatientDetailEffect>(PatientDetailState()) {
    private var loadJob: Job? = null

    override fun onIntent(intent: PatientDetailIntent) {
        when (intent) {
            PatientDetailIntent.Load -> load()
            PatientDetailIntent.EditClicked ->
                state.value.patient?.let { sendEffect(PatientDetailEffect.OpenEdit(it.id)) }
        }
    }

    /** Keeps the patient on screen while reloading, unless it no longer exists. */
    private fun load() {
        loadJob?.cancel()
        setState { copy(isLoading = true, error = null) }
        loadJob = viewModelScope.launch {
            try {
                val patient = getPatientDetail(patientId)
                // A replaced load must not show.
                ensureActive()
                setState {
                    copy(
                        patient = patient.copy(
                            hasUrgentAppointment =
                                patient.hasUrgentAppointment || this@PatientDetailViewModel.hasUrgentAppointment,
                        ),
                        isLoading = false,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                setState {
                    if (error == AppError.NotFound) {
                        copy(patient = null, isLoading = false, error = NOT_FOUND_ERROR)
                    } else {
                        copy(isLoading = false, error = patientErrorMessage(error))
                    }
                }
            }
        }
    }
}
