package com.tamayoclinic.otogyn.features.appointments.domain.usecase

import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import com.tamayoclinic.otogyn.features.appointments.domain.repository.AppointmentRepository

class ChangeAppointmentStatusUseCase(private val repository: AppointmentRepository) {
    suspend operator fun invoke(id: String, status: AppointmentStatus) {
        repository.changeStatus(id, status)
    }
}
