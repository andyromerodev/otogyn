package com.tamayoclinic.otogyn.features.calendar.domain.repository

import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarDay
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarMonth

interface CalendarRepository {
    suspend fun month(date: String): CalendarMonth

    suspend fun day(date: String): CalendarDay
}
