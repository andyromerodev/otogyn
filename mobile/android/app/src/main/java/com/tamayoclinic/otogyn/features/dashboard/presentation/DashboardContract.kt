package com.tamayoclinic.otogyn.features.dashboard.presentation

import com.tamayoclinic.otogyn.features.dashboard.domain.model.DashboardSummary
import com.tamayoclinic.otogyn.features.dashboard.domain.model.TodayAppointment

data class DashboardState(
    val summary: DashboardSummary? = null,
    val appointments: List<TodayAppointment> = emptyList(),
    val isLoading: Boolean = false,
    /** Only a user pull shows the pull-to-refresh indicator. */
    val isRefreshing: Boolean = false,
    val showSkeleton: Boolean = false,
    val error: String? = null,
)

sealed interface DashboardIntent {
    /** First load and retry: does nothing while loading or with content on screen. */
    data object Load : DashboardIntent

    /** User pull: keeps content and shows the pull-to-refresh indicator. */
    data object Refresh : DashboardIntent

    /** Returning to the Inicio tab: refreshes silently when there is content. */
    data object TabShown : DashboardIntent

    /** The app came back to the foreground: refreshes silently when there is content. */
    data object Foregrounded : DashboardIntent

    /** An appointment changed elsewhere: refreshes silently when there is content. */
    data object AppointmentChanged : DashboardIntent

    data class AppointmentClicked(val id: String) : DashboardIntent

    data object AllAppointmentsClicked : DashboardIntent

    data object NewAppointmentClicked : DashboardIntent
}

sealed interface DashboardEffect {
    data class OpenDetail(val id: String) : DashboardEffect

    data object OpenAppointments : DashboardEffect

    data object OpenCreate : DashboardEffect
}
