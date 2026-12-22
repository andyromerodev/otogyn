package com.tamayoclinic.otogyn.features.appointments.domain.model

/** An appointment with every field the detail screen shows and the edit form will send. */
data class AppointmentDetail(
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
    val agreedPrice: Double?,
)
