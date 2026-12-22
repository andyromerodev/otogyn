package com.tamayoclinic.otogyn.features.appointments.domain.usecase

import com.tamayoclinic.otogyn.features.appointments.domain.model.Slot
import com.tamayoclinic.otogyn.features.appointments.domain.repository.AppointmentRepository

class GetAvailableSlotsUseCase(private val repository: AppointmentRepository) {
    suspend operator fun invoke(serviceId: String, date: String, excludeId: String?): List<Slot> =
        repository.availableSlots(serviceId, date, excludeId)
}
