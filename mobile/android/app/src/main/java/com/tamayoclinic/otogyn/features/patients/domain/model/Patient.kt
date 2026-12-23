package com.tamayoclinic.otogyn.features.patients.domain.model

import java.time.LocalDate

data class Patient(
    val id: String,
    val fullName: String,
    val phone: String,
    val email: String?,
    val birthDate: LocalDate?,
    val documentId: String?,
    val administrativeNotes: String?,
    val isUrgent: Boolean,
    val hasUrgentAppointment: Boolean,
)
