package com.tamayoclinic.otogyn.features.patients.data.mapper

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.patients.data.dto.PatientDto
import com.tamayoclinic.otogyn.features.patients.data.dto.PatientPageDto
import com.tamayoclinic.otogyn.features.patients.data.dto.PatientRequestDto
import com.tamayoclinic.otogyn.features.patients.domain.model.Patient
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientInput
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientPage
import java.time.LocalDate
import java.time.format.DateTimeParseException

fun PatientDto.toDomain(): Patient = Patient(
    id = id,
    fullName = fullName,
    phone = phone,
    email = email,
    birthDate = birthDate?.let(::parseDate),
    documentId = documentId,
    administrativeNotes = administrativeNotes,
    isUrgent = isUrgent,
    hasUrgentAppointment = hasUrgentAppointment,
)

fun PatientPageDto.toDomain(): PatientPage = PatientPage(
    items = items.map { it.toDomain() },
    total = total,
    allTotal = allTotal,
    page = page,
    totalPages = totalPages,
)

fun PatientInput.toDto(): PatientRequestDto = PatientRequestDto(
    fullName = fullName,
    phone = phone,
    email = email,
    // ISO `yyyy-MM-dd`, with no time zone involved.
    birthDate = birthDate?.toString(),
    documentId = documentId,
    administrativeNotes = administrativeNotes,
    isUrgent = isUrgent,
)

// LocalDate.parse alone also takes signed and longer years.
private val ISO_DAY = Regex("""\d{4}-\d{2}-\d{2}""")

private fun parseDate(value: String): LocalDate {
    if (!ISO_DAY.matches(value)) throw AppError.Server
    return try {
        LocalDate.parse(value)
    } catch (_: DateTimeParseException) {
        throw AppError.Server
    }
}
