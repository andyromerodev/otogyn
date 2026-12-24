package com.tamayoclinic.otogyn.features.appointments.presentation

import com.tamayoclinic.otogyn.core.format.appointmentStatusLabelFor
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private val LIMA_ZONE: ZoneId = ZoneId.of("America/Lima")
private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US)
private val LIMA_LOCAL_DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm", Locale.US)
private val LIMA_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

/** The date of an ISO instant in Lima time, the only zone the practice uses. */
internal fun appointmentDateLabel(startAt: String): String = try {
    parseInstant(startAt)?.atZone(LIMA_ZONE)?.format(DATE_FORMAT) ?: startAt
} catch (_: DateTimeParseException) {
    startAt
}

/** The second line of a list row: service, date in Lima time and time from the API. */
internal fun appointmentListSubtitle(serviceName: String, startAt: String, timeLabel: String): String =
    "$serviceName · ${appointmentDateLabel(startAt)} · $timeLabel"

internal fun appointmentPriceLabel(agreedPrice: Double?): String =
    agreedPrice?.let { "S/ " + String.format(Locale.US, "%.2f", it) } ?: "No registrado"

internal fun appointmentPriceInput(agreedPrice: Double?): String {
    if (agreedPrice == null) return ""
    return String.format(Locale.US, "%.2f", agreedPrice).trimEnd('0').trimEnd('.')
}

/** The `yyyy-MM-dd'T'HH:mm` Lima local value sent as `startAt`. */
internal fun limaDateTime(isoInstant: String): String? =
    parseInstant(isoInstant)?.atZone(LIMA_ZONE)?.format(LIMA_LOCAL_DATE_TIME_FORMAT)

/** The `HH:mm` of an ISO instant in Lima time. */
internal fun limaTimeLabel(isoInstant: String): String =
    parseInstant(isoInstant)?.atZone(LIMA_ZONE)?.format(LIMA_TIME_FORMAT) ?: isoInstant

internal fun limaToday(): String = LocalDate.now(LIMA_ZONE).toString()

/** A `yyyy-MM-dd` day shown as `dd/MM/yyyy`, without converting it to another zone. */
internal fun appointmentDateDisplay(date: String): String = try {
    LocalDate.parse(date).format(DATE_FORMAT)
} catch (_: DateTimeParseException) {
    date
}

/**
 * The appointment time currently saved while editing, in Lima time. The date is included
 * when it differs from the selected date.
 */
internal fun appointmentCurrentTimeLabel(isoStartAt: String, selectedDate: String): String? {
    val local = limaDateTime(isoStartAt) ?: return null
    val localDate = local.take(10)
    val time = local.substring(11, 16)
    return if (localDate == selectedDate) {
        "Horario actual: $time"
    } else {
        "Horario actual: ${appointmentDateDisplay(localDate)} $time"
    }
}

private fun parseInstant(value: String): Instant? = try {
    Instant.parse(value)
} catch (_: DateTimeParseException) {
    try {
        OffsetDateTime.parse(value).toInstant()
    } catch (_: DateTimeParseException) {
        null
    }
}

/** The app's label for a known status, also used when a change succeeded but its reload failed. */
internal fun appointmentStatusLabel(status: AppointmentStatus): String =
    status.wire?.let(::appointmentStatusLabelFor) ?: "Desconocido"

/** The app's label for the status code; server text is kept only for unknown statuses. */
internal fun appointmentStatusText(status: AppointmentStatus, apiStatusLabel: String): String =
    status.wire?.let(::appointmentStatusLabelFor) ?: apiStatusLabel
