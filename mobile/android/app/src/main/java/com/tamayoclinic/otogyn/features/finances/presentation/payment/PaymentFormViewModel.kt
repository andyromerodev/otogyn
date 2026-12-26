package com.tamayoclinic.otogyn.features.finances.presentation.payment

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListPatientOptionsUseCase
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentDraft
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentMethod
import com.tamayoclinic.otogyn.features.finances.domain.usecase.DeletePaymentUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.RegisterPaymentUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.UpdatePaymentUseCase
import com.tamayoclinic.otogyn.features.finances.presentation.amountInput
import com.tamayoclinic.otogyn.features.finances.presentation.financeErrorMessage
import com.tamayoclinic.otogyn.features.finances.presentation.limaPaymentDate
import com.tamayoclinic.otogyn.features.finances.presentation.parsePaymentAmount
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

private const val SEARCH_DEBOUNCE_MILLIS = 300L

/** Registers a new payment, or edits [original] when there is one. */
class PaymentFormViewModel(
    private val registerPayment: RegisterPaymentUseCase,
    private val updatePayment: UpdatePaymentUseCase,
    private val deletePayment: DeletePaymentUseCase,
    private val listPatientOptions: ListPatientOptionsUseCase,
    initialDate: String = limaPaymentDate(),
    private val original: Movement.Payment? = null,
) : MviViewModel<PaymentFormState, PaymentFormIntent, PaymentFormEffect>(openedForm(original, initialDate)) {
    private val opened = openedForm(original, initialDate)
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
            PaymentFormIntent.DeleteClicked -> {
                if (original != null && !state.value.isBusy) setState { copy(isConfirmingDelete = true) }
            }
            PaymentFormIntent.DeleteDismissed -> setState { copy(isConfirmingDelete = false) }
            PaymentFormIntent.DeleteConfirmed -> delete()
        }
    }

    private fun edit(change: PaymentFormState.() -> PaymentFormState) {
        // The saved values must be the ones on screen.
        if (state.value.isBusy) return
        setState {
            val changed = change()
            changed.copy(
                hasChanges = changed.concept != opened.concept ||
                    changed.amount != opened.amount ||
                    changed.notes != opened.notes ||
                    changed.patientId != opened.patientId ||
                    changed.method != opened.method ||
                    changed.date != opened.date,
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
        if (current.isBusy) return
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
            submit { if (original == null) registerPayment(draft) else updatePayment(original, draft) }
        }
    }

    private fun delete() {
        val id = original?.id ?: return
        if (state.value.isBusy) return
        setState { copy(isConfirmingDelete = false, isDeleting = true, error = null) }
        viewModelScope.launch { submit { deletePayment(id) } }
    }

    private suspend fun submit(request: suspend () -> Unit) {
        try {
            request()
            // Stays busy: the screen is leaving and a second tap must not send again.
            sendEffect(PaymentFormEffect.Saved)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            setState { copy(isSaving = false, isDeleting = false, error = financeErrorMessage(error)) }
        }
    }
}

private fun openedForm(original: Movement.Payment?, today: String): PaymentFormState =
    if (original == null) {
        PaymentFormState(date = today)
    } else {
        PaymentFormState(
            concept = original.concept,
            amount = amountInput(original.amount),
            method = original.method ?: PaymentMethod.Cash,
            date = limaPaymentDate(original.occurredAt),
            patientId = original.patientId,
            patientName = original.patientName.orEmpty(),
            notes = original.notes.orEmpty(),
            isEditing = true,
        )
    }
