package com.tamayoclinic.otogyn.features.appointments.domain.model

/** Values the server sends. Anything else maps to [Unknown] so it never crashes the app. */
enum class AppointmentStatus {
    Scheduled,
    Confirmed,
    CheckedIn,
    InProgress,
    Completed,
    Cancelled,
    NoShow,
    Unknown;

    /** The wire code the server sends. [Unknown] has none. */
    val wire: String?
        get() = when (this) {
            Scheduled -> "scheduled"
            Confirmed -> "confirmed"
            CheckedIn -> "checked_in"
            InProgress -> "in_progress"
            Completed -> "completed"
            Cancelled -> "cancelled"
            NoShow -> "no_show"
            Unknown -> null
        }

    companion object {
        fun fromWire(value: String): AppointmentStatus = when (value) {
            "scheduled" -> Scheduled
            "confirmed" -> Confirmed
            "checked_in" -> CheckedIn
            "in_progress" -> InProgress
            "completed" -> Completed
            "cancelled" -> Cancelled
            "no_show" -> NoShow
            else -> Unknown
        }
    }
}
