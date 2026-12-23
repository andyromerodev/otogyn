package com.tamayoclinic.otogyn.features.appointments.domain.model

/**
 * Every field the API requires on create and update. `startAt` is a Lima local
 * `yyyy-MM-dd'T'HH:mm` value, and the hidden fields (`agreedPrice`, `professionalId`)
 * travel even when the form did not change them.
 */
data class AppointmentDraft(
    val patientId: String,
    val serviceId: String,
    val agreedPrice: Double?,
    val professionalId: String?,
    val startAt: String,
    val isUrgent: Boolean,
    val reason: String?,
    val notes: String?,
)
