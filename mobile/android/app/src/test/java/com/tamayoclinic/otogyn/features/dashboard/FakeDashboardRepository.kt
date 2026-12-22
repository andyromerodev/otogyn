package com.tamayoclinic.otogyn.features.dashboard

import com.tamayoclinic.otogyn.features.dashboard.domain.model.DashboardData
import com.tamayoclinic.otogyn.features.dashboard.domain.model.DashboardSummary
import com.tamayoclinic.otogyn.features.dashboard.domain.model.TodayAppointment
import com.tamayoclinic.otogyn.features.dashboard.domain.repository.DashboardRepository

/** Invented data. */
fun testSummary(
    totalToday: Int = 4,
    completedToday: Int = 1,
    pendingToday: Int = 2,
    urgentToday: Int = 1,
    activeConsultationLabel: String? = "10:30",
) = DashboardSummary(
    totalToday = totalToday,
    completedToday = completedToday,
    pendingToday = pendingToday,
    urgentToday = urgentToday,
    activeConsultationLabel = activeConsultationLabel,
)

fun testAppointment(
    id: String = "a1",
    patientName: String = "Paciente Ficticio",
    serviceName: String = "Consulta ORL",
    timeLabel: String = "09:00 - 09:30",
    status: String = "scheduled",
    statusLabel: String = "Programada",
    isUrgent: Boolean = false,
) = TodayAppointment(
    id = id,
    patientName = patientName,
    serviceName = serviceName,
    timeLabel = timeLabel,
    status = status,
    statusLabel = statusLabel,
    isUrgent = isUrgent,
)

fun testDashboard() = DashboardData(testSummary(), listOf(testAppointment()))

class FakeDashboardRepository : DashboardRepository {
    var calls = 0
    var answer: suspend () -> DashboardData = { testDashboard() }

    override suspend fun load(): DashboardData {
        calls++
        return answer()
    }
}
