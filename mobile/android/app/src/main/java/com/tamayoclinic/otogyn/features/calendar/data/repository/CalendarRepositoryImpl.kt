package com.tamayoclinic.otogyn.features.calendar.data.repository

import com.tamayoclinic.otogyn.features.calendar.data.mapper.toDomain
import com.tamayoclinic.otogyn.features.calendar.data.remote.CalendarRemoteDataSource
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarDay
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarMonth
import com.tamayoclinic.otogyn.features.calendar.domain.repository.CalendarRepository

class CalendarRepositoryImpl(private val remote: CalendarRemoteDataSource) : CalendarRepository {
    override suspend fun month(date: String): CalendarMonth = remote.month(date).toDomain()

    override suspend fun day(date: String): CalendarDay = remote.day(date).toDomain()
}
