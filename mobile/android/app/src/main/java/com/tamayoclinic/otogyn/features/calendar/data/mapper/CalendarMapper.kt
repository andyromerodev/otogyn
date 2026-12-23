package com.tamayoclinic.otogyn.features.calendar.data.mapper

import com.tamayoclinic.otogyn.features.calendar.data.dto.CalendarAppointmentDto
import com.tamayoclinic.otogyn.features.calendar.data.dto.CalendarAvailabilityWindowDto
import com.tamayoclinic.otogyn.features.calendar.data.dto.CalendarBlockedSlotDto
import com.tamayoclinic.otogyn.features.calendar.data.dto.CalendarDayDto
import com.tamayoclinic.otogyn.features.calendar.data.dto.CalendarFreeSlotDto
import com.tamayoclinic.otogyn.features.calendar.data.dto.CalendarMonthDayDto
import com.tamayoclinic.otogyn.features.calendar.data.dto.CalendarMonthDto
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarAppointment
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarAvailabilityWindow
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarBlockedSlot
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarDay
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarFreeSlot
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarMonth
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarMonthDay

fun CalendarMonthDto.toDomain(): CalendarMonth = CalendarMonth(
    monthStart = monthStart,
    monthEnd = monthEnd,
    selectedDate = selectedDate,
    days = days.map { it.toDomain() },
)

fun CalendarMonthDayDto.toDomain(): CalendarMonthDay = CalendarMonthDay(
    date = date,
    dayOfMonth = dayOfMonth,
    isCurrentMonth = isCurrentMonth,
    isToday = isToday,
    hasAppointments = hasAppointments,
    appointmentsCount = appointmentsCount,
)

fun CalendarDayDto.toDomain(): CalendarDay = CalendarDay(
    date = date,
    weekday = weekday,
    isWorkday = isWorkday,
    availabilityWindows = availabilityWindows.map { it.toDomain() },
    appointments = appointments.map { it.toDomain() },
    blockedSlots = blockedSlots.map { it.toDomain() },
    freeSlots = freeSlots.map { it.toDomain() },
)

fun CalendarAvailabilityWindowDto.toDomain(): CalendarAvailabilityWindow = CalendarAvailabilityWindow(
    startTime = startTime,
    endTime = endTime,
)

fun CalendarAppointmentDto.toDomain(): CalendarAppointment = CalendarAppointment(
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

fun CalendarBlockedSlotDto.toDomain(): CalendarBlockedSlot = CalendarBlockedSlot(
    id = id,
    startsAt = startsAt,
    endsAt = endsAt,
    reason = reason,
)

fun CalendarFreeSlotDto.toDomain(): CalendarFreeSlot = CalendarFreeSlot(
    startsAt = startsAt,
    endsAt = endsAt,
    durationMinutes = durationMinutes,
)
