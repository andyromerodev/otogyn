package com.tamayoclinic.otogyn.features.dashboard.domain.model

data class DashboardSummary(
    val totalToday: Int,
    val completedToday: Int,
    val pendingToday: Int,
    val urgentToday: Int,
    val activeConsultationLabel: String?,
)
