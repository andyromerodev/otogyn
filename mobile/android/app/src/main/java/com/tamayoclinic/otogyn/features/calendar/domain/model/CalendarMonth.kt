package com.tamayoclinic.otogyn.features.calendar.domain.model

data class CalendarMonth(
    val monthStart: String,
    val monthEnd: String,
    val selectedDate: String,
    val days: List<CalendarMonthDay>,
)

data class CalendarMonthDay(
    val date: String,
    val dayOfMonth: Int,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val hasAppointments: Boolean,
    val appointmentsCount: Int,
)
