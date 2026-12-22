package com.tamayoclinic.otogyn.features.appointments.domain.usecase

import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.domain.repository.AppointmentRepository

class GetAppointmentUseCase(private val repository: AppointmentRepository) {
    suspend operator fun invoke(id: String): AppointmentDetail = repository.get(id)
}
