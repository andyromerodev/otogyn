package com.tamayoclinic.otogyn.features.appointments.di

import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.features.appointments.data.remote.AppointmentRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.appointments.data.repository.AppointmentRepositoryImpl
import com.tamayoclinic.otogyn.features.appointments.domain.repository.AppointmentRepository
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.CancelAppointmentUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ChangeAppointmentStatusUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.GetAppointmentUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.GetAvailableSlotsUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListAppointmentsUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListPatientOptionsUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListServicesUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.SaveAppointmentUseCase
import com.tamayoclinic.otogyn.features.appointments.presentation.detail.AppointmentDetailViewModel
import com.tamayoclinic.otogyn.features.appointments.presentation.form.AppointmentFormViewModel
import com.tamayoclinic.otogyn.features.appointments.presentation.list.AppointmentListViewModel

class AppointmentsContainer(apiClient: ApiClient) {
    private val repository: AppointmentRepository =
        AppointmentRepositoryImpl(AppointmentRemoteDataSourceImpl(apiClient))

    val listAppointments = ListAppointmentsUseCase(repository)
    val getAppointment = GetAppointmentUseCase(repository)
    val changeAppointmentStatus = ChangeAppointmentStatusUseCase(repository)
    val cancelAppointment = CancelAppointmentUseCase(repository)
    val listPatientOptions = ListPatientOptionsUseCase(repository)
    val listServices = ListServicesUseCase(repository)
    val getAvailableSlots = GetAvailableSlotsUseCase(repository)
    val saveAppointment = SaveAppointmentUseCase(repository)

    fun appointmentListViewModel(): AppointmentListViewModel = AppointmentListViewModel(listAppointments)

    fun appointmentDetailViewModel(id: String): AppointmentDetailViewModel = AppointmentDetailViewModel(
        appointmentId = id,
        getAppointment = getAppointment,
        changeStatus = changeAppointmentStatus,
        cancelAppointment = cancelAppointment,
    )

    /** A null [id] creates an appointment. */
    fun appointmentFormViewModel(id: String?): AppointmentFormViewModel = AppointmentFormViewModel(
        appointmentId = id,
        getAppointment = getAppointment,
        saveAppointment = saveAppointment,
        listPatientOptions = listPatientOptions,
        listServices = listServices,
        getAvailableSlots = getAvailableSlots,
    )
}
