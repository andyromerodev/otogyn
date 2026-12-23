package com.tamayoclinic.otogyn.features.calendar.data.dto

import kotlinx.serialization.Serializable

/** Response of `GET /api/calendar/month`. */
@Serializable
data class CalendarMonthDto(
    val monthStart: String,
    val monthEnd: String,
    val selectedDate: String,
    val days: List<CalendarMonthDayDto>,
)

@Serializable
data class CalendarMonthDayDto(
    val date: String,
    val dayOfMonth: Int,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val hasAppointments: Boolean,
    val appointmentsCount: Int,
)

/** Response of `GET /api/calendar/day`. */
@Serializable
data class CalendarDayDto(
    val date: String,
    val weekday: Int,
    val isWorkday: Boolean,
    val availabilityWindows: List<CalendarAvailabilityWindowDto>,
    val appointments: List<CalendarAppointmentDto>,
    val blockedSlots: List<CalendarBlockedSlotDto>,
    val freeSlots: List<CalendarFreeSlotDto>,
)

@Serializable
data class CalendarAvailabilityWindowDto(
    val startTime: String,
    val endTime: String,
)

@Serializable
data class CalendarAppointmentDto(
    val id: String,
    val patientName: String,
    val serviceName: String,
    val startAt: String,
    val endAt: String,
    val durationMinutes: Int,
    val status: String,
    val statusLabel: String,
    val isUrgent: Boolean,
)

@Serializable
data class CalendarBlockedSlotDto(
    val id: String,
    val startsAt: String,
    val endsAt: String,
    val reason: String? = null,
)

@Serializable
data class CalendarFreeSlotDto(
    val startsAt: String,
    val endsAt: String,
    val durationMinutes: Int,
)
