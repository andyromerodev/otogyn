package com.tamayoclinic.otogyn.features.dashboard.presentation

import com.tamayoclinic.otogyn.features.dashboard.domain.model.DashboardSummary
import com.tamayoclinic.otogyn.features.dashboard.domain.model.TodayAppointment

/** What the active consultation hero shows, derived only from data already in state. */
internal data class ActiveConsultation(
    val appointmentId: String?,
    val title: String,
    val subtitle: String?,
)

private val TwelveHourTime = Regex(
    """(\d{1,2}):(\d{2})[\s\u00A0\u202F]*([ap])\.?[\s\u00A0\u202F]*m\.?""",
    RegexOption.IGNORE_CASE,
)

/** Rewrites every "03:00 p. m." inside a label as "15:00", which leaves more room for text. */
internal fun toTwentyFourHour(label: String): String = TwelveHourTime.replace(label) { match ->
    val (hour, minute, period) = match.destructured
    val offset = if (period.equals("p", ignoreCase = true)) 12 else 0
    "${(hour.toInt() % 12 + offset).toString().padStart(2, '0')}:$minute"
}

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

internal data class AgendaRowCorners(val top: Int, val bottom: Int)

/** Group corners: 24 on the outer edges of the group and 6 between rows. */
internal fun agendaRowCorners(index: Int, count: Int): AgendaRowCorners = AgendaRowCorners(
    top = if (index == 0) 24 else 6,
    bottom = if (index == count - 1) 24 else 6,
)

private const val IN_PROGRESS_STATUS = "in_progress"
