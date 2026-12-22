package com.tamayoclinic.otogyn.features.appointments.domain.model

data class AppointmentPage(
    val items: List<Appointment>,
    val total: Int,
    val allTotal: Int,
    val page: Int,
    val totalPages: Int,
)
