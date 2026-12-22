package com.tamayoclinic.otogyn.features.appointments.data.dto

import kotlinx.serialization.Serializable

/** A row of `GET /api/appointments`. The endpoint sends more fields. */
@Serializable
data class AppointmentDto(
    val id: String,
    val patientId: String,
    val serviceId: String,
    val professionalId: String? = null,
    val patientName: String,
    val serviceName: String,
    val startAt: String,
    val endAt: String,
    val timeLabel: String,
    val status: String,
    val statusLabel: String,
    val isUrgent: Boolean,
    val reason: String? = null,
    val notes: String? = null,
)

/** Response of `GET /api/appointments/:id`. */
@Serializable
data class AppointmentDetailDto(
    val id: String,
    val patientId: String,
    val serviceId: String,
    val professionalId: String? = null,
    val patientName: String,
    val serviceName: String,
    val startAt: String,
    val endAt: String,
    val timeLabel: String,
    val status: String,
    val statusLabel: String,
    val isUrgent: Boolean,
    val reason: String? = null,
    val notes: String? = null,
    val agreedPrice: Double? = null,
)

/** Response of `GET /api/appointments`. */
@Serializable
data class AppointmentPageDto(
    val items: List<AppointmentDto>,
    val total: Int,
    val allTotal: Int,
    val page: Int,
    val pageSize: Int,
    val totalPages: Int,
)

/** Body of `POST /api/appointments/:id/status`. */
@Serializable
data class ChangeStatusRequestDto(val status: String)
