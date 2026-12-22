package com.tamayoclinic.otogyn.features.calendar.presentation

import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarDay
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarMonth

data class CalendarState(
    /** Lima local `yyyy-MM-dd` date shown in the grid and whose agenda is loaded. */
    val selectedDate: String = "",
    val month: CalendarMonth? = null,
    val day: CalendarDay? = null,
    val isLoadingMonth: Boolean = false,
    val isLoadingDay: Boolean = false,
    /** Only a user pull shows the pull-to-refresh indicator. */
    val isRefreshing: Boolean = false,
    val error: String? = null,
) {
    val showMonthSkeleton: Boolean get() = isLoadingMonth && month == null

    val showDaySkeleton: Boolean get() = isLoadingDay && day == null

    /** Empty or non-workday notice for the selected day, or null when there is nothing to say. */
    val emptyDayMessage: String?
        get() {
            val current = day ?: return null
            if (!current.isWorkday) return "No es día laborable."
            if (current.appointments.isEmpty() && current.blockedSlots.isEmpty()) {
                return "No hay citas registradas para este día."
            }
            return null
        }
}

sealed interface CalendarIntent {
    /** First load and retry. */
    data object Load : CalendarIntent

    /** User pull: keeps content and shows the pull-to-refresh indicator. */
    data object Refresh : CalendarIntent

    /** Returning to the Calendario tab: refreshes silently when there is content. */
    data object TabShown : CalendarIntent

    /** The app came back to the foreground: refreshes silently when there is content. */
    data object Foregrounded : CalendarIntent

    data class DaySelected(val date: String) : CalendarIntent

    data object PreviousMonth : CalendarIntent

    data object NextMonth : CalendarIntent

    data class AppointmentClicked(val id: String) : CalendarIntent

    /** An appointment changed elsewhere: refreshes silently, also cancelling a pending load. */
    data object AppointmentChanged : CalendarIntent
}

sealed interface CalendarEffect {
    data class OpenDetail(val id: String) : CalendarEffect
}
