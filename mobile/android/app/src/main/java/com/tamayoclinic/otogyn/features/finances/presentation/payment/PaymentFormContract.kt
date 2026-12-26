package com.tamayoclinic.otogyn.features.finances.presentation.payment

import com.tamayoclinic.otogyn.features.appointments.domain.model.PatientOption
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentMethod

data class PaymentFormState(
    val concept: String = "",
    val amount: String = "",
    val method: PaymentMethod = PaymentMethod.Cash,
    /** Lima `yyyy-MM-dd` day of the payment. */
    val date: String = "",
    val patientId: String? = null,
    val patientName: String = "",
    val notes: String = "",
    /** True when the form holds a stored payment. */
    val isEditing: Boolean = false,
    val isPatientPickerOpen: Boolean = false,
    val patientSearch: String = "",
    val patientOptions: List<PatientOption> = emptyList(),
    val isLoadingPatients: Boolean = false,
    val patientsError: String? = null,
    val isSaving: Boolean = false,
    val isConfirmingDelete: Boolean = false,
    val isDeleting: Boolean = false,
    val error: String? = null,
    /** True when a field differs from the form as opened, so leaving must be confirmed. */
    val hasChanges: Boolean = false,
) {
    val isBusy: Boolean get() = isSaving || isDeleting
}

sealed interface PaymentFormIntent {
    data class ConceptChanged(val value: String) : PaymentFormIntent

    data class AmountChanged(val value: String) : PaymentFormIntent

    data class MethodSelected(val method: PaymentMethod) : PaymentFormIntent

    data class DateSelected(val value: String) : PaymentFormIntent

    data class NotesChanged(val value: String) : PaymentFormIntent

    data object PatientPickerOpened : PaymentFormIntent

    data object PatientPickerClosed : PaymentFormIntent

    data class PatientSearchChanged(val value: String) : PaymentFormIntent

    data class PatientSelected(val patient: PatientOption) : PaymentFormIntent

    data object PatientCleared : PaymentFormIntent

    data object Save : PaymentFormIntent

    data object DeleteClicked : PaymentFormIntent

    data object DeleteDismissed : PaymentFormIntent

    data object DeleteConfirmed : PaymentFormIntent
}

sealed interface PaymentFormEffect {
    /** The payment was saved or deleted. */
    data object Saved : PaymentFormEffect
}
