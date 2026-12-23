package com.tamayoclinic.otogyn.features.patients.data.dto

import kotlinx.serialization.Serializable

/** A list item or a single patient. Only the list sends `hasUrgentAppointment`. */
@Serializable
data class PatientDto(
    val id: String,
    val fullName: String,
    val phone: String,
    val email: String? = null,
    val birthDate: String? = null,
    val documentId: String? = null,
    val administrativeNotes: String? = null,
    val isUrgent: Boolean,
    val hasUrgentAppointment: Boolean = false,
)

/** Response of `GET /api/patients`. */
@Serializable
data class PatientPageDto(
    val items: List<PatientDto>,
    val total: Int,
    val allTotal: Int,
    val page: Int,
    val totalPages: Int,
)

/** Body of create and update. No defaults, so every field is always sent, nulls included. */
@Serializable
data class PatientRequestDto(
    val fullName: String,
    val phone: String,
    val email: String?,
    val birthDate: String?,
    val documentId: String?,
    val administrativeNotes: String?,
    val isUrgent: Boolean,
)
