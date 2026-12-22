package com.tamayoclinic.otogyn.features.dashboard.data.repository

import com.tamayoclinic.otogyn.features.dashboard.data.mapper.toDomain
import com.tamayoclinic.otogyn.features.dashboard.data.remote.DashboardRemoteDataSource
import com.tamayoclinic.otogyn.features.dashboard.domain.model.DashboardData
import com.tamayoclinic.otogyn.features.dashboard.domain.repository.DashboardRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

class DashboardRepositoryImpl(private val remote: DashboardRemoteDataSource) : DashboardRepository {
    override suspend fun load(): DashboardData = coroutineScope {
        val summary = async { remote.summary().toDomain() }
        val appointments = async { remote.todayAppointments().map { it.toDomain() } }
        DashboardData(summary = summary.await(), appointments = appointments.await())
    }
}
