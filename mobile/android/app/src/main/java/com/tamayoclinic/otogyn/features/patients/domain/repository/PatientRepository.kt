package com.tamayoclinic.otogyn.features.patients.domain.repository

import com.tamayoclinic.otogyn.features.patients.domain.model.Patient
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientFilter
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientInput
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientPage

interface PatientRepository {
    suspend fun list(search: String, filter: PatientFilter, page: Int): PatientPage

    suspend fun detail(id: String): Patient

    suspend fun create(input: PatientInput): Patient

    suspend fun update(id: String, input: PatientInput): Patient
}
