package com.tamayoclinic.otogyn.features.patients.domain.model

data class PatientPage(
    val items: List<Patient>,
    val total: Int,
    val allTotal: Int,
    val page: Int,
    val totalPages: Int,
)
