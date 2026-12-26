package com.tamayoclinic.otogyn.features.finances.presentation.payment

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListPatientOptionsUseCase
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentDraft
import com.tamayoclinic.otogyn.features.finances.domain.usecase.RegisterPaymentUseCase
import com.tamayoclinic.otogyn.features.finances.presentation.financeErrorMessage
import com.tamayoclinic.otogyn.features.finances.presentation.limaPaymentDate
import com.tamayoclinic.otogyn.features.finances.presentation.parsePaymentAmount
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

private const val SEARCH_DEBOUNCE_MILLIS = 300L

class PaymentFormViewModel(
    private val registerPayment: RegisterPaymentUseCase,
    private val listPatientOptions: ListPatientOptionsUseCase,
    private val initialDate: String = limaPaymentDate(),
) : MviViewModel<PaymentFormState, PaymentFormIntent, PaymentFormEffect>(PaymentFormState(date = initialDate)) {
    private var patientsJob: Job? = null

    override fun onIntent(intent: PaymentFormIntent) {
        when (intent) {
            is PaymentFormIntent.ConceptChanged -> edit { copy(concept = intent.value) }
            is PaymentFormIntent.AmountChanged -> edit { copy(amount = intent.value) }
            is PaymentFormIntent.MethodSelected -> edit { copy(method = intent.method) }
            is PaymentFormIntent.DateSelected -> edit { copy(date = intent.value) }
            is PaymentFormIntent.NotesChanged -> edit { copy(notes = intent.value) }
            PaymentFormIntent.PatientPickerOpened -> openPatientPicker()
            PaymentFormIntent.PatientPickerClosed -> closePatientPicker()
            is PaymentFormIntent.PatientSearchChanged -> searchPatients(intent.value)
            is PaymentFormIntent.PatientSelected -> {
                closePatientPicker()
                edit { copy(patientId = intent.patient.id, patientName = intent.patient.fullName) }
            }
            PaymentFormIntent.PatientCleared -> edit { copy(patientId = null, patientName = "") }
            PaymentFormIntent.Save -> save()
        }
    }

    private fun edit(change: PaymentFormState.() -> PaymentFormState) {
        // The saved values must be the ones on screen.
        if (state.value.isSaving) return
        setState {
            val changed = change()
            changed.copy(
                hasChanges = changed.concept.isNotEmpty() ||
                    changed.amount.isNotEmpty() ||
                    changed.notes.isNotEmpty() ||
                    changed.patientId != null ||
                    changed.method != PaymentFormState().method ||
                    changed.date != initialDate,
            )
        }
    }

    private fun openPatientPicker() {
        setState {
            copy(
                isPatientPickerOpen = true,
                patientSearch = "",
                patientOptions = emptyList(),
                patientsError = null,
            )
        }
        loadPatients("")
    }

    private fun closePatientPicker() {
        patientsJob?.cancel()
        setState {
            copy(
                isPatientPickerOpen = false,
                patientSearch = "",
                patientOptions = emptyList(),
                isLoadingPatients = false,
                patientsError = null,
            )
        }
    }

    private fun searchPatients(value: String) {
        if (value == state.value.patientSearch) return
        setState { copy(patientSearch = value, patientsError = null) }
        loadPatients(value, SEARCH_DEBOUNCE_MILLIS)
    }

    private fun loadPatients(query: String, delayMillis: Long = 0) {
        patientsJob?.cancel()
        setState { copy(isLoadingPatients = true) }
        patientsJob = viewModelScope.launch {
            delay(delayMillis)
            try {
                val result = listPatientOptions(query)
                ensureActive()
                setState { copy(patientOptions = result, isLoadingPatients = false) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                setState {
                    copy(
                        patientOptions = emptyList(),
                        isLoadingPatients = false,
                        patientsError = financeErrorMessage(error),
                    )
                }
            }
        }
    }

    private fun save() {
        val current = state.value
        if (current.isSaving) return
        setState { copy(isSaving = true, error = null) }
        val draft = PaymentDraft(
            concept = current.concept,
            amount = parsePaymentAmount(current.amount),
            method = current.method,
            paidOn = current.date,
            patientId = current.patientId,
            notes = current.notes,
        )
        viewModelScope.launch {
            try {
                registerPayment(draft)
                // Stays saving: the screen is leaving and a second tap must not send again.
                sendEffect(PaymentFormEffect.Saved)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                setState { copy(isSaving = false, error = financeErrorMessage(error)) }
            }
        }
    }
}
