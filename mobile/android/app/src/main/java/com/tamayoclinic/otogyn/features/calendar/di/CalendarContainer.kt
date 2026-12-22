package com.tamayoclinic.otogyn.features.calendar.di

import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.features.calendar.data.remote.CalendarRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.calendar.data.repository.CalendarRepositoryImpl
import com.tamayoclinic.otogyn.features.calendar.domain.repository.CalendarRepository
import com.tamayoclinic.otogyn.features.calendar.domain.usecase.GetCalendarDayUseCase
import com.tamayoclinic.otogyn.features.calendar.domain.usecase.GetCalendarMonthUseCase
import com.tamayoclinic.otogyn.features.calendar.presentation.CalendarViewModel

class CalendarContainer(apiClient: ApiClient) {
    private val repository: CalendarRepository =
        CalendarRepositoryImpl(CalendarRemoteDataSourceImpl(apiClient))

    val getCalendarMonth = GetCalendarMonthUseCase(repository)
    val getCalendarDay = GetCalendarDayUseCase(repository)

    fun calendarViewModel(): CalendarViewModel = CalendarViewModel(
        getCalendarMonth = getCalendarMonth,
        getCalendarDay = getCalendarDay,
    )
}
