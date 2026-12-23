package com.tamayoclinic.otogyn.features.appointments.domain.repository

import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDraft
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentPage
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentQuery
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import com.tamayoclinic.otogyn.features.appointments.domain.model.PatientOption
import com.tamayoclinic.otogyn.features.appointments.domain.model.Service
import com.tamayoclinic.otogyn.features.appointments.domain.model.Slot

interface AppointmentRepository {
    suspend fun list(query: AppointmentQuery): AppointmentPage

    suspend fun get(id: String): AppointmentDetail

    suspend fun changeStatus(id: String, status: AppointmentStatus)

    suspend fun cancel(id: String)

    suspend fun listPatients(search: String): List<PatientOption>

    suspend fun listServices(search: String): List<Service>

    suspend fun availableSlots(serviceId: String, date: String, excludeId: String?): List<Slot>

    suspend fun create(draft: AppointmentDraft)

    suspend fun update(id: String, draft: AppointmentDraft)
}
