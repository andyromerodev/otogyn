package com.tamayoclinic.otogyn.features.dashboard.domain.model

data class DashboardData(
    val summary: DashboardSummary,
    val appointments: List<TodayAppointment>,
)
