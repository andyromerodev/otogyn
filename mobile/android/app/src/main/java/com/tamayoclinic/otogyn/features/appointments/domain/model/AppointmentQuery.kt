package com.tamayoclinic.otogyn.features.appointments.domain.model

data class AppointmentQuery(
    val search: String = "",
    val filter: AppointmentFilter = AppointmentFilter.All,
    val page: Int = 1,
)
