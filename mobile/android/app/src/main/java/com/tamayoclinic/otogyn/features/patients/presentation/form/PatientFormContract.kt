package com.tamayoclinic.otogyn.features.patients.presentation.form

import java.time.LocalDate

data class PatientFormState(
    val patientId: String? = null,
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val birthDate: LocalDate? = null,
    val documentId: String = "",
    val administrativeNotes: String = "",
    val isUrgent: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isReady: Boolean = false,
    val error: String? = null,
    /** True when a field differs from what was loaded, so leaving must be confirmed. */
    val hasChanges: Boolean = false,
) {
    /** Only while an existing patient is being fetched for editing. */
    val showSkeleton: Boolean get() = isLoading && !isReady
}

sealed interface PatientFormIntent {
    /** First load and retry: never overwrites a form that is already ready. */
    data object Load : PatientFormIntent

    data class FullNameChanged(val value: String) : PatientFormIntent

    data class PhoneChanged(val value: String) : PatientFormIntent

    data class EmailChanged(val value: String) : PatientFormIntent

    data class BirthDateChanged(val value: LocalDate?) : PatientFormIntent

    data class DocumentIdChanged(val value: String) : PatientFormIntent

    data class NotesChanged(val value: String) : PatientFormIntent

    data class UrgentChanged(val value: Boolean) : PatientFormIntent

    data object Save : PatientFormIntent
}

sealed interface PatientFormEffect {
    data class Saved(val id: String) : PatientFormEffect
}
