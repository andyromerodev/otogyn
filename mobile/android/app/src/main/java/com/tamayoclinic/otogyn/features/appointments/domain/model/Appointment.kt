package com.tamayoclinic.otogyn.features.appointments.domain.model

/** A list row. `timeLabel` and `statusLabel` come from the API. */
data class Appointment(
    val id: String,
    val patientId: String,
    val serviceId: String,
    val professionalId: String?,
    val patientName: String,
    val serviceName: String,
    val startAt: String,
    val endAt: String,
    val timeLabel: String,
    val status: AppointmentStatus,
    val statusLabel: String,
    val isUrgent: Boolean,
    val reason: String?,
    val notes: String?,
)
