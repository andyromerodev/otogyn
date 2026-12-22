package com.tamayoclinic.otogyn.features.calendar.domain.model

data class CalendarDay(
    val date: String,
    val weekday: Int,
    val isWorkday: Boolean,
    val availabilityWindows: List<CalendarAvailabilityWindow>,
    val appointments: List<CalendarAppointment>,
    val blockedSlots: List<CalendarBlockedSlot>,
    val freeSlots: List<CalendarFreeSlot>,
)

data class CalendarAvailabilityWindow(
    val startTime: String,
    val endTime: String,
)

/** `status` travels as the API sends it; the UI shows `statusLabel`. */
data class CalendarAppointment(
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

data class CalendarBlockedSlot(
    val id: String,
    val startsAt: String,
    val endsAt: String,
    val reason: String?,
)

data class CalendarFreeSlot(
    val startsAt: String,
    val endsAt: String,
    val durationMinutes: Int,
)
