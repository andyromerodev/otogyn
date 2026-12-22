package com.tamayoclinic.otogyn.features.appointments.data.repository

import com.tamayoclinic.otogyn.features.appointments.data.mapper.toDomain
import com.tamayoclinic.otogyn.features.appointments.data.mapper.toRequest
import com.tamayoclinic.otogyn.features.appointments.data.remote.AppointmentRemoteDataSource
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDraft
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentPage
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentQuery
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import com.tamayoclinic.otogyn.features.appointments.domain.model.PatientOption
import com.tamayoclinic.otogyn.features.appointments.domain.model.Service
import com.tamayoclinic.otogyn.features.appointments.domain.model.Slot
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

    override suspend fun listPatients(search: String): List<PatientOption> =
        remote.listPatients(search).map { it.toDomain() }

    override suspend fun listServices(search: String): List<Service> =
        remote.listServices(search).map { it.toDomain() }

    override suspend fun availableSlots(serviceId: String, date: String, excludeId: String?): List<Slot> =
        remote.availableSlots(serviceId, date, excludeId).map { it.toDomain() }

    override suspend fun create(draft: AppointmentDraft) {
        remote.create(draft.toRequest())
    }

    override suspend fun update(id: String, draft: AppointmentDraft) {
        remote.update(id, draft.toRequest())
    }
}
