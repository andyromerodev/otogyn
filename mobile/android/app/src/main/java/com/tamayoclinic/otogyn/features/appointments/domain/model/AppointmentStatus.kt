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
