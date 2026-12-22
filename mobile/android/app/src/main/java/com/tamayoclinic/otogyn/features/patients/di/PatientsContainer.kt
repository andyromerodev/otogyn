package com.tamayoclinic.otogyn.features.patients.di

import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.features.patients.data.remote.PatientRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.patients.data.repository.PatientRepositoryImpl
import com.tamayoclinic.otogyn.features.patients.domain.repository.PatientRepository
import com.tamayoclinic.otogyn.features.patients.domain.usecase.CreatePatientUseCase
import com.tamayoclinic.otogyn.features.patients.domain.usecase.GetPatientDetailUseCase
import com.tamayoclinic.otogyn.features.patients.domain.usecase.ListPatientsUseCase
import com.tamayoclinic.otogyn.features.patients.domain.usecase.UpdatePatientUseCase
import com.tamayoclinic.otogyn.features.patients.presentation.list.PatientListViewModel

class PatientsContainer(apiClient: ApiClient) {
    private val repository: PatientRepository =
        PatientRepositoryImpl(PatientRemoteDataSourceImpl(apiClient))

    val listPatients = ListPatientsUseCase(repository)
    val getPatientDetail = GetPatientDetailUseCase(repository)
    val createPatient = CreatePatientUseCase(repository)
    val updatePatient = UpdatePatientUseCase(repository)

    fun patientListViewModel(): PatientListViewModel = PatientListViewModel(listPatients)
}
