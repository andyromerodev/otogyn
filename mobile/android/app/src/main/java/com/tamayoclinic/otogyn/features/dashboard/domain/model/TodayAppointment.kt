package com.tamayoclinic.otogyn.features.dashboard.domain.model

/** `status` travels as the API sends it; the UI shows `statusLabel`. */
data class TodayAppointment(
    val id: String,
    val patientName: String,
    val serviceName: String,
    val timeLabel: String,
    val status: String,
    val statusLabel: String,
    val isUrgent: Boolean,
)
