package com.tamayoclinic.otogyn.features.appointments.di

import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.features.appointments.data.remote.AppointmentRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.appointments.data.repository.AppointmentRepositoryImpl
import com.tamayoclinic.otogyn.features.appointments.domain.repository.AppointmentRepository
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.CancelAppointmentUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ChangeAppointmentStatusUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.GetAppointmentUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListAppointmentsUseCase
import com.tamayoclinic.otogyn.features.appointments.presentation.detail.AppointmentDetailViewModel
import com.tamayoclinic.otogyn.features.appointments.presentation.list.AppointmentListViewModel

class AppointmentsContainer(apiClient: ApiClient) {
    private val repository: AppointmentRepository =
        AppointmentRepositoryImpl(AppointmentRemoteDataSourceImpl(apiClient))

    val listAppointments = ListAppointmentsUseCase(repository)
    val getAppointment = GetAppointmentUseCase(repository)
    val changeAppointmentStatus = ChangeAppointmentStatusUseCase(repository)
    val cancelAppointment = CancelAppointmentUseCase(repository)

    fun appointmentListViewModel(): AppointmentListViewModel = AppointmentListViewModel(listAppointments)

    fun appointmentDetailViewModel(id: String): AppointmentDetailViewModel = AppointmentDetailViewModel(
        appointmentId = id,
        getAppointment = getAppointment,
        changeStatus = changeAppointmentStatus,
        cancelAppointment = cancelAppointment,
    )
}
