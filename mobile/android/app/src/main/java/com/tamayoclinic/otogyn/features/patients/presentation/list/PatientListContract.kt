package com.tamayoclinic.otogyn.features.patients.presentation.list

import com.tamayoclinic.otogyn.features.patients.domain.model.Patient
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientFilter

data class PatientListState(
    val patients: List<Patient> = emptyList(),
    val search: String = "",
    val filter: PatientFilter = PatientFilter.All,
    val allTotal: Int = 0,
    val isLoading: Boolean = false,
    val showSkeleton: Boolean = false,
    val isLoadingMore: Boolean = false,
    val canLoadMore: Boolean = false,
    val error: String? = null,
)

sealed interface PatientListIntent {
    /** First load and retry: does nothing with patients on screen or a loaded empty list. */
    data object Load : PatientListIntent

    data object Refresh : PatientListIntent

    data class SearchChanged(val value: String) : PatientListIntent

    data class FilterSelected(val filter: PatientFilter) : PatientListIntent

    data object LoadMore : PatientListIntent

    data class PatientClicked(val id: String) : PatientListIntent

    data object CreateClicked : PatientListIntent
}

sealed interface PatientListEffect {
    data class OpenDetail(val id: String) : PatientListEffect

    data object OpenCreate : PatientListEffect
}
