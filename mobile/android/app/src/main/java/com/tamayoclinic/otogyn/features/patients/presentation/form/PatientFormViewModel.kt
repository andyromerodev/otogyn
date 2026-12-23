package com.tamayoclinic.otogyn.features.patients.presentation.form

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.patients.domain.model.Patient
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientInput
import com.tamayoclinic.otogyn.features.patients.domain.usecase.CreatePatientUseCase
import com.tamayoclinic.otogyn.features.patients.domain.usecase.GetPatientDetailUseCase
import com.tamayoclinic.otogyn.features.patients.domain.usecase.UpdatePatientUseCase
import com.tamayoclinic.otogyn.features.patients.presentation.list.patientErrorMessage
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

private const val NOT_FOUND_ERROR = "No encontramos este paciente."

/** Creates a patient when [patientId] is null and edits that patient otherwise. */
class PatientFormViewModel(
    private val patientId: String?,
    private val getPatientDetail: GetPatientDetailUseCase,
    private val createPatient: CreatePatientUseCase,
    private val updatePatient: UpdatePatientUseCase,
) : MviViewModel<PatientFormState, PatientFormIntent, PatientFormEffect>(
    // A new patient has nothing to load.
    PatientFormState(patientId = patientId, isReady = patientId == null),
) {
    /** The fields as loaded, or blank for a new patient. */
    private var original = state.value.toInput()

    override fun onIntent(intent: PatientFormIntent) {
        when (intent) {
            PatientFormIntent.Load -> load()
            is PatientFormIntent.FullNameChanged -> edit { copy(fullName = intent.value) }
            is PatientFormIntent.PhoneChanged -> edit { copy(phone = intent.value) }
            is PatientFormIntent.EmailChanged -> edit { copy(email = intent.value) }
            is PatientFormIntent.BirthDateChanged -> edit { copy(birthDate = intent.value) }
            is PatientFormIntent.DocumentIdChanged -> edit { copy(documentId = intent.value) }
            is PatientFormIntent.NotesChanged -> edit { copy(administrativeNotes = intent.value) }
            is PatientFormIntent.UrgentChanged -> edit { copy(isUrgent = intent.value) }
            PatientFormIntent.Save -> save()
        }
    }

    private fun load() {
        val current = state.value
        val id = patientId ?: return
        if (current.isReady || current.isLoading) return
        setState { copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val loaded = getPatientDetail(id)
                setState { filledWith(loaded) }
                original = state.value.toInput()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                setState { copy(isLoading = false, error = messageFor(error)) }
            }
        }
    }

    private fun edit(change: PatientFormState.() -> PatientFormState) {
        // A change during a save would be lost without the user noticing.
        if (state.value.isSaving) return
        setState {
            val changed = change()
            changed.copy(hasChanges = changed.toInput() != original)
        }
    }

    private fun save() {
        val current = state.value
        // Without the loaded patient, saving would erase its data.
        if (!current.isReady || current.isSaving) return
        setState { copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                val input = current.toInput()
                val saved = if (patientId == null) {
                    createPatient(input)
                } else {
                    updatePatient(patientId, input)
                }
                // Stays saving until the screen is left, so it cannot be saved twice.
                setState { copy(hasChanges = false) }
                sendEffect(PatientFormEffect.Saved(saved.id))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                setState { copy(isSaving = false, error = messageFor(error)) }
            }
        }
    }

    private fun messageFor(error: Exception): String = when (error) {
        is AppError.Validation -> error.message
        AppError.NotFound -> NOT_FOUND_ERROR
        else -> patientErrorMessage(error)
    }

    private fun PatientFormState.filledWith(patient: Patient) = copy(
        fullName = patient.fullName,
        phone = patient.phone,
        email = patient.email.orEmpty(),
        birthDate = patient.birthDate,
        documentId = patient.documentId.orEmpty(),
        administrativeNotes = patient.administrativeNotes.orEmpty(),
        isUrgent = patient.isUrgent,
        isLoading = false,
        isReady = true,
    )

    /** The fields as typed; the use case trims them and turns blanks into null. */
    private fun PatientFormState.toInput() = PatientInput(
        fullName = fullName,
        phone = phone,
        email = email,
        birthDate = birthDate,
        documentId = documentId,
        administrativeNotes = administrativeNotes,
        isUrgent = isUrgent,
    )
}
