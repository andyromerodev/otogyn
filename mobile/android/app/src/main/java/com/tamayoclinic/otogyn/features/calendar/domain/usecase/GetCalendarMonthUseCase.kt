package com.tamayoclinic.otogyn.features.calendar.domain.usecase

import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarMonth
import com.tamayoclinic.otogyn.features.calendar.domain.repository.CalendarRepository

class GetCalendarMonthUseCase(private val repository: CalendarRepository) {
    suspend operator fun invoke(date: String): CalendarMonth = repository.month(date)
}
