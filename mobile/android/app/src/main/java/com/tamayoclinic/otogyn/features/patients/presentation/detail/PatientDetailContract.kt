package com.tamayoclinic.otogyn.features.patients.presentation.detail

import com.tamayoclinic.otogyn.features.patients.domain.model.Patient

data class PatientDetailState(
    val patient: Patient? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
) {
    val showSkeleton: Boolean get() = isLoading && patient == null
}

sealed interface PatientDetailIntent {
    /** First load, retry and reload after an edit. */
    data object Load : PatientDetailIntent

    data object EditClicked : PatientDetailIntent
}

sealed interface PatientDetailEffect {
    data class OpenEdit(val id: String) : PatientDetailEffect
}
