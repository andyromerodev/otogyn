package com.tamayoclinic.otogyn.features.dashboard.data.dto

import kotlinx.serialization.Serializable

/** Response of `GET /api/dashboard/summary`. */
@Serializable
data class DashboardSummaryDto(
    val totalToday: Int,
    val completedToday: Int,
    val pendingToday: Int,
    val urgentToday: Int,
    val activeConsultationLabel: String? = null,
)

/** Items of `GET /api/appointments/today`. The endpoint sends more fields. */
@Serializable
data class TodayAppointmentDto(
    val id: String,
    val patientName: String,
    val serviceName: String,
    val timeLabel: String,
    val status: String,
    val statusLabel: String,
    val isUrgent: Boolean,
)
