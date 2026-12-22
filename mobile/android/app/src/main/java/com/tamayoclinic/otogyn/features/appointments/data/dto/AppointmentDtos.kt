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

/** A row of `GET /api/appointments/patients`. Only the fields the picker needs. */
@Serializable
data class PatientOptionDto(
    val id: String,
    val fullName: String,
)

/** A row of `GET /api/services`. Unknown fields are ignored. */
@Serializable
data class ServiceDto(
    val id: String,
    val name: String,
    val defaultDurationMinutes: Int,
    val price: Double? = null,
    val isActive: Boolean = true,
)

/** An item of `GET /api/appointments/available-slots`. */
@Serializable
data class SlotDto(
    val startsAt: String,
    val endsAt: String,
    val durationMinutes: Int,
)

/**
 * Body of create and update. No defaults and no omissions: the update replaces the whole
 * appointment, so every field travels, as `null` when it has no value.
 */
@Serializable
data class AppointmentRequestDto(
    val patientId: String,
    val serviceId: String,
    val agreedPrice: Double?,
    val professionalId: String?,
    val startAt: String,
    val isUrgent: Boolean,
    val reason: String?,
    val notes: String?,
)
