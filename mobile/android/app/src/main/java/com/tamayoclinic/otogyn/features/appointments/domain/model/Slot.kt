package com.tamayoclinic.otogyn.features.appointments.domain.model

/** An available start time returned by the API. */
data class Slot(
    val startsAt: String,
    val endsAt: String,
    val durationMinutes: Int,
)
