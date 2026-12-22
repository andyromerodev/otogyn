package com.tamayoclinic.otogyn.features.appointments.presentation.list

import com.tamayoclinic.otogyn.features.appointments.domain.model.Appointment
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentFilter

data class AppointmentListState(
    val appointments: List<Appointment> = emptyList(),
    val search: String = "",
    val filter: AppointmentFilter = AppointmentFilter.All,
    val allTotal: Int = 0,
    val isLoading: Boolean = false,
    /** Only a user pull shows the pull-to-refresh indicator. */
    val isRefreshing: Boolean = false,
    val showSkeleton: Boolean = false,
    val isLoadingMore: Boolean = false,
    val canLoadMore: Boolean = false,
    val error: String? = null,
)

sealed interface AppointmentListIntent {
    /** First load and retry: does nothing with appointments on screen or a loaded empty list. */
    data object Load : AppointmentListIntent

    /** User pull: keeps content and shows the pull-to-refresh indicator. */
    data object Refresh : AppointmentListIntent

    /** An appointment changed elsewhere: silent refresh when the list was already loaded. */
    data object AppointmentChanged : AppointmentListIntent

    data class SearchChanged(val value: String) : AppointmentListIntent

    data class FilterSelected(val filter: AppointmentFilter) : AppointmentListIntent

    data object LoadMore : AppointmentListIntent

    data class AppointmentClicked(val id: String) : AppointmentListIntent

    data object CreateClicked : AppointmentListIntent
}

sealed interface AppointmentListEffect {
    data class OpenDetail(val id: String) : AppointmentListEffect

    data object OpenCreate : AppointmentListEffect
}
