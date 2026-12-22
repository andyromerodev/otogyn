package com.tamayoclinic.otogyn.features.calendar

import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarAppointment
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarAvailabilityWindow
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarBlockedSlot
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarDay
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarFreeSlot
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarMonth
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarMonthDay
import com.tamayoclinic.otogyn.features.calendar.domain.repository.CalendarRepository

/** Invented data. */
fun testCalendarMonthDay(
    date: String = "2026-06-19",
    dayOfMonth: Int = date.takeLast(2).toIntOrNull() ?: 19,
    isCurrentMonth: Boolean = true,
    isToday: Boolean = false,
    hasAppointments: Boolean = false,
    appointmentsCount: Int = 0,
) = CalendarMonthDay(
    date = date,
    dayOfMonth = dayOfMonth,
    isCurrentMonth = isCurrentMonth,
    isToday = isToday,
    hasAppointments = hasAppointments,
    appointmentsCount = appointmentsCount,
)

fun testCalendarMonth(
    selectedDate: String = "2026-06-19",
    days: List<CalendarMonthDay> = listOf(
        testCalendarMonthDay(date = selectedDate, isToday = true),
    ),
) = CalendarMonth(
    monthStart = "${selectedDate.take(7)}-01",
    monthEnd = "${selectedDate.take(7)}-30",
    selectedDate = selectedDate,
    days = days,
)

fun testCalendarAppointment(
    id: String = "a1",
    patientName: String = "Paciente Ficticio",
    serviceName: String = "Consulta ORL",
    startAt: String = "2026-06-12T15:30:00.000Z",
    endAt: String = "2026-06-12T16:00:00.000Z",
    durationMinutes: Int = 30,
    status: String = "scheduled",
    statusLabel: String = "Programada",
    isUrgent: Boolean = false,
) = CalendarAppointment(
    id = id,
    patientName = patientName,
    serviceName = serviceName,
    startAt = startAt,
    endAt = endAt,
    durationMinutes = durationMinutes,
    status = status,
    statusLabel = statusLabel,
    isUrgent = isUrgent,
)

fun testCalendarBlockedSlot(
    id: String = "b1",
    startsAt: String = "2026-06-12T17:00:00.000Z",
    endsAt: String = "2026-06-12T17:30:00.000Z",
    reason: String? = "Reunión inventada",
) = CalendarBlockedSlot(
    id = id,
    startsAt = startsAt,
    endsAt = endsAt,
    reason = reason,
)

fun testCalendarDay(
    date: String = "2026-06-19",
    weekday: Int = 5,
    isWorkday: Boolean = true,
    availabilityWindows: List<CalendarAvailabilityWindow> = listOf(
        CalendarAvailabilityWindow(startTime = "09:00", endTime = "13:00"),
    ),
    appointments: List<CalendarAppointment> = emptyList(),
    blockedSlots: List<CalendarBlockedSlot> = emptyList(),
    freeSlots: List<CalendarFreeSlot> = emptyList(),
) = CalendarDay(
    date = date,
    weekday = weekday,
    isWorkday = isWorkday,
    availabilityWindows = availabilityWindows,
    appointments = appointments,
    blockedSlots = blockedSlots,
    freeSlots = freeSlots,
)

class FakeCalendarRepository : CalendarRepository {
    val monthCalls = mutableListOf<String>()
    val dayCalls = mutableListOf<String>()

    var onMonth: suspend (String) -> CalendarMonth = { testCalendarMonth(selectedDate = it) }
    var onDay: suspend (String) -> CalendarDay = { testCalendarDay(date = it) }

    override suspend fun month(date: String): CalendarMonth {
        monthCalls += date
        return onMonth(date)
    }

    override suspend fun day(date: String): CalendarDay {
        dayCalls += date
        return onDay(date)
    }
}
