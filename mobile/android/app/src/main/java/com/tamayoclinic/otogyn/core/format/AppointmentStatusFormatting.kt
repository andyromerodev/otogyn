package com.tamayoclinic.otogyn.core.format

/** Spanish label for a known appointment status wire code, or null for one this version does not know. */
internal fun appointmentStatusLabelFor(status: String): String? = when (status) {
    "scheduled" -> "Programada"
    "confirmed" -> "Confirmada"
    "checked_in" -> "En sala"
    "in_progress" -> "En consulta"
    "completed" -> "Completada"
    "cancelled" -> "Cancelada"
    "no_show" -> "No asistió"
    else -> null
}

/** The app's label for the status code; server text is kept only for unknown statuses. */
internal fun appointmentStatusText(status: String, apiStatusLabel: String): String =
    appointmentStatusLabelFor(status) ?: apiStatusLabel
