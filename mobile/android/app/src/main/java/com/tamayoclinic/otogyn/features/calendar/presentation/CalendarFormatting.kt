package com.tamayoclinic.otogyn.features.calendar.presentation

import com.tamayoclinic.otogyn.core.format.toTwentyFourHour
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarMonthDay
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private val LIMA_ZONE: ZoneId = ZoneId.of("America/Lima")
private val DATE_DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US)
private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
private val MONTH_NAMES = listOf(
    "Enero",
    "Febrero",
    "Marzo",
    "Abril",
    "Mayo",
    "Junio",
    "Julio",
    "Agosto",
    "Septiembre",
    "Octubre",
    "Noviembre",
    "Diciembre",
)
private val MONTH_NAMES_LOWER = listOf(
    "enero",
    "febrero",
    "marzo",
    "abril",
    "mayo",
    "junio",
    "julio",
    "agosto",
    "septiembre",
    "octubre",
    "noviembre",
    "diciembre",
)

internal fun calendarToday(): String = LocalDate.now(LIMA_ZONE).toString()

/** The `HH:mm` of an ISO instant in Lima time. */
internal fun calendarTimeLabel(isoInstant: String): String {
    val formatted = parseInstant(isoInstant)?.atZone(LIMA_ZONE)?.format(TIME_FORMAT) ?: isoInstant
    return toTwentyFourHour(formatted)
}

internal fun calendarTimeRangeLabel(startAt: String, endAt: String): String =
    "${calendarTimeLabel(startAt)} – ${calendarTimeLabel(endAt)}"

/** A `yyyy-MM-dd` day shown as `dd/MM/yyyy`, without converting it to another zone. */
internal fun calendarDateDisplay(date: String): String = try {
    LocalDate.parse(date).format(DATE_DISPLAY_FORMAT)
} catch (_: DateTimeParseException) {
    date
}

/** The selected day heading, such as "Jueves, 24 de diciembre". */
internal fun calendarDateHeading(date: String): String = try {
    val parsed = LocalDate.parse(date)
    val weekday = parsed.dayOfWeek?.let {
        when (it) {
            DayOfWeek.MONDAY -> "Lunes"
            DayOfWeek.TUESDAY -> "Martes"
            DayOfWeek.WEDNESDAY -> "Miércoles"
            DayOfWeek.THURSDAY -> "Jueves"
            DayOfWeek.FRIDAY -> "Viernes"
            DayOfWeek.SATURDAY -> "Sábado"
            DayOfWeek.SUNDAY -> "Domingo"
        }
    } ?: "Lunes"
    "$weekday, ${parsed.dayOfMonth} de ${MONTH_NAMES_LOWER[parsed.monthValue - 1]}"
} catch (_: DateTimeParseException) {
    date
}

internal fun calendarMonthTitle(date: String): String = try {
    val parsed = LocalDate.parse(date)
    "${MONTH_NAMES[parsed.monthValue - 1]} ${parsed.year}"
} catch (_: DateTimeParseException) {
    date
}

/** Moves to another month keeping the day number, clamped to the target month length. */
internal fun calendarShiftMonth(date: String, months: Int): String? = try {
    val parsed = LocalDate.parse(date)
    val targetMonth = parsed.withDayOfMonth(1).plusMonths(months.toLong())
    val clampedDay = minOf(parsed.dayOfMonth, targetMonth.lengthOfMonth())
    targetMonth.withDayOfMonth(clampedDay).toString()
} catch (_: DateTimeParseException) {
    null
}

/** What a screen reader announces for a calendar day cell: date and appointment count. */
internal fun calendarDayAccessibilityLabel(day: CalendarMonthDay): String {
    val datePart = try {
        val parsed = LocalDate.parse(day.date)
        "${parsed.dayOfMonth} de ${MONTH_NAMES_LOWER[parsed.monthValue - 1]} de ${parsed.year}"
    } catch (_: DateTimeParseException) {
        day.date
    }
    val countPart = when (day.appointmentsCount) {
        0 -> "sin citas"
        1 -> "1 cita"
        else -> "${day.appointmentsCount} citas"
    }
    val todayPart = if (day.isToday) "Hoy, " else ""
    return "$todayPart$datePart, $countPart"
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
