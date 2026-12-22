package com.tamayoclinic.otogyn.features.appointments.data.repository

import com.tamayoclinic.otogyn.features.appointments.data.mapper.toDomain
import com.tamayoclinic.otogyn.features.appointments.data.remote.AppointmentRemoteDataSource
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentPage
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentQuery
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import com.tamayoclinic.otogyn.features.appointments.domain.repository.AppointmentRepository

class AppointmentRepositoryImpl(private val remote: AppointmentRemoteDataSource) : AppointmentRepository {
    override suspend fun list(query: AppointmentQuery): AppointmentPage = remote.list(query).toDomain()

    override suspend fun get(id: String): AppointmentDetail = remote.detail(id).toDomain()

    override suspend fun changeStatus(id: String, status: AppointmentStatus) {
        remote.changeStatus(id, status)
    }

    override suspend fun cancel(id: String) {
        remote.cancel(id)
    }
}
