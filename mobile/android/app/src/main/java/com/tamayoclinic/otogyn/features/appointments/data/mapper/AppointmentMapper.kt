package com.tamayoclinic.otogyn.features.appointments.data.mapper

import com.tamayoclinic.otogyn.features.appointments.data.dto.AppointmentDetailDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.AppointmentDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.AppointmentPageDto
import com.tamayoclinic.otogyn.features.appointments.domain.model.Appointment
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentPage
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus

fun AppointmentDto.toDomain(): Appointment = Appointment(
    id = id,
    patientId = patientId,
    serviceId = serviceId,
    professionalId = professionalId,
    patientName = patientName,
    serviceName = serviceName,
    startAt = startAt,
    endAt = endAt,
    timeLabel = timeLabel,
    status = AppointmentStatus.fromWire(status),
    statusLabel = statusLabel,
    isUrgent = isUrgent,
    reason = reason,
    notes = notes,
)

fun AppointmentDetailDto.toDomain(): AppointmentDetail = AppointmentDetail(
    id = id,
    patientId = patientId,
    serviceId = serviceId,
    professionalId = professionalId,
    patientName = patientName,
    serviceName = serviceName,
    startAt = startAt,
    endAt = endAt,
    timeLabel = timeLabel,
    status = AppointmentStatus.fromWire(status),
    statusLabel = statusLabel,
    isUrgent = isUrgent,
    reason = reason,
    notes = notes,
    agreedPrice = agreedPrice,
)

fun AppointmentPageDto.toDomain(): AppointmentPage = AppointmentPage(
    items = items.map { it.toDomain() },
    total = total,
    allTotal = allTotal,
    page = page,
    totalPages = totalPages,
)
