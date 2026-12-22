package com.tamayoclinic.otogyn.features.appointments.domain.repository

import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentPage
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentQuery
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus

interface AppointmentRepository {
    suspend fun list(query: AppointmentQuery): AppointmentPage

    suspend fun get(id: String): AppointmentDetail

    suspend fun changeStatus(id: String, status: AppointmentStatus)

    suspend fun cancel(id: String)
}
