package com.tamayoclinic.otogyn.features.appointments.data.mapper

import com.tamayoclinic.otogyn.features.appointments.data.dto.AppointmentDetailDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.AppointmentDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.AppointmentPageDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.AppointmentRequestDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.PatientOptionDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.ServiceDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.SlotDto
import com.tamayoclinic.otogyn.features.appointments.domain.model.Appointment
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDraft
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentPage
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import com.tamayoclinic.otogyn.features.appointments.domain.model.PatientOption
import com.tamayoclinic.otogyn.features.appointments.domain.model.Service
import com.tamayoclinic.otogyn.features.appointments.domain.model.Slot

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

fun PatientOptionDto.toDomain(): PatientOption = PatientOption(id = id, fullName = fullName)

fun ServiceDto.toDomain(): Service = Service(
    id = id,
    name = name,
    defaultDurationMinutes = defaultDurationMinutes,
    price = price,
    isActive = isActive,
)

fun SlotDto.toDomain(): Slot = Slot(
    startsAt = startsAt,
    endsAt = endsAt,
    durationMinutes = durationMinutes,
)

fun AppointmentDraft.toRequest(): AppointmentRequestDto = AppointmentRequestDto(
    patientId = patientId,
    serviceId = serviceId,
    agreedPrice = agreedPrice,
    professionalId = professionalId,
    startAt = startAt,
    isUrgent = isUrgent,
    reason = reason,
    notes = notes,
)
