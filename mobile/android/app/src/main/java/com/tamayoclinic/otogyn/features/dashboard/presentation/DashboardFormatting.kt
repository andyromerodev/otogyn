package com.tamayoclinic.otogyn.features.dashboard.presentation

import com.tamayoclinic.otogyn.core.format.toTwentyFourHour
import com.tamayoclinic.otogyn.features.dashboard.domain.model.DashboardSummary
import com.tamayoclinic.otogyn.features.dashboard.domain.model.TodayAppointment

/** What the active consultation hero shows, derived only from data already in state. */
internal data class ActiveConsultation(
    val appointmentId: String?,
    val title: String,
    val subtitle: String?,
)

/** The start time shown in an agenda row for a range such as "11:00 - 11:30". */
internal fun appointmentStartTime(timeLabel: String): String {
    val start = timeLabel.substringBefore(" - ").trim()
    return toTwentyFourHour(start.ifEmpty { timeLabel.trim() })
}

/**
 * The active consultation is the in-progress appointment of today's list. When the summary
 * reports one but the list does not include it, its time label is kept without inventing data.
 */
internal fun activeConsultation(
    summary: DashboardSummary,
    appointments: List<TodayAppointment>,
): ActiveConsultation? {
    val label = summary.activeConsultationLabel?.let(::toTwentyFourHour) ?: return null
    val appointment = appointments.firstOrNull { it.status == IN_PROGRESS_STATUS }
    return if (appointment != null) {
        ActiveConsultation(
            appointmentId = appointment.id,
            title = appointment.patientName,
            subtitle = "${appointment.serviceName} · $label",
        )
    } else {
        ActiveConsultation(appointmentId = null, title = label, subtitle = null)
    }
}

private const val IN_PROGRESS_STATUS = "in_progress"
