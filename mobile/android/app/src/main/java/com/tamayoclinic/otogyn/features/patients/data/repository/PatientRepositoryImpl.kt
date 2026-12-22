package com.tamayoclinic.otogyn.features.patients.data.repository

import com.tamayoclinic.otogyn.features.patients.data.mapper.toDomain
import com.tamayoclinic.otogyn.features.patients.data.mapper.toDto
import com.tamayoclinic.otogyn.features.patients.data.remote.PatientRemoteDataSource
import com.tamayoclinic.otogyn.features.patients.domain.model.Patient
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientFilter
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientInput
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientPage
import com.tamayoclinic.otogyn.features.patients.domain.repository.PatientRepository

class PatientRepositoryImpl(private val remote: PatientRemoteDataSource) : PatientRepository {
    override suspend fun list(search: String, filter: PatientFilter, page: Int): PatientPage =
        remote.list(search, filter, page).toDomain()

    override suspend fun detail(id: String): Patient = remote.detail(id).toDomain()

    override suspend fun create(input: PatientInput): Patient = remote.create(input.toDto()).toDomain()

    override suspend fun update(id: String, input: PatientInput): Patient =
        remote.update(id, input.toDto()).toDomain()
}
