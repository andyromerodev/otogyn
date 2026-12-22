package com.tamayoclinic.otogyn.features.dashboard.data.mapper

import com.tamayoclinic.otogyn.features.dashboard.data.dto.DashboardSummaryDto
import com.tamayoclinic.otogyn.features.dashboard.data.dto.TodayAppointmentDto
import com.tamayoclinic.otogyn.features.dashboard.domain.model.DashboardSummary
import com.tamayoclinic.otogyn.features.dashboard.domain.model.TodayAppointment

fun DashboardSummaryDto.toDomain(): DashboardSummary = DashboardSummary(
    totalToday = totalToday,
    completedToday = completedToday,
    pendingToday = pendingToday,
    urgentToday = urgentToday,
    activeConsultationLabel = activeConsultationLabel,
)

fun TodayAppointmentDto.toDomain(): TodayAppointment = TodayAppointment(
    id = id,
    patientName = patientName,
    serviceName = serviceName,
    timeLabel = timeLabel,
    status = status,
    statusLabel = statusLabel,
    isUrgent = isUrgent,
)
