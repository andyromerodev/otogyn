package com.tamayoclinic.otogyn.features.calendar.domain.usecase

import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarDay
import com.tamayoclinic.otogyn.features.calendar.domain.repository.CalendarRepository

class GetCalendarDayUseCase(private val repository: CalendarRepository) {
    suspend operator fun invoke(date: String): CalendarDay = repository.day(date)
}
