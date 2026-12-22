package com.tamayoclinic.otogyn.features.appointments.presentation

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private val LIMA_ZONE: ZoneId = ZoneId.of("America/Lima")
private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US)

/** The date of an ISO instant in Lima time, the only zone the practice uses. */
internal fun appointmentDateLabel(startAt: String): String = try {
    Instant.parse(startAt).atZone(LIMA_ZONE).format(DATE_FORMAT)
} catch (_: DateTimeParseException) {
    startAt
}

internal fun appointmentPriceLabel(agreedPrice: Double?): String =
    agreedPrice?.let { "\$" + String.format(Locale.US, "%.2f", it) } ?: "No registrado"
