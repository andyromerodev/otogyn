package com.tamayoclinic.otogyn.features.appointments.domain.model

/** A service available to schedule. */
data class Service(
    val id: String,
    val name: String,
    val defaultDurationMinutes: Int,
    val price: Double?,
    val isActive: Boolean,
)
