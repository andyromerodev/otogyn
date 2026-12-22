package com.tamayoclinic.otogyn.features.patients

import com.tamayoclinic.otogyn.features.patients.domain.model.Patient
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientFilter
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientInput
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientPage
import com.tamayoclinic.otogyn.features.patients.domain.repository.PatientRepository

/** Records the calls of the detail and form screens. */
class FakePatientRepository : PatientRepository {
    val detailCalls = mutableListOf<String>()
    val created = mutableListOf<PatientInput>()
    val updated = mutableListOf<Pair<String, PatientInput>>()

    var onDetail: suspend (String) -> Patient = { testPatient(it) }
    var onSave: suspend (String) -> Patient = { testPatient(it) }

    override suspend fun detail(id: String): Patient {
        detailCalls += id
        return onDetail(id)
    }

    override suspend fun create(input: PatientInput): Patient {
        created += input
        return onSave("new")
    }

    override suspend fun update(id: String, input: PatientInput): Patient {
        updated += id to input
        return onSave(id)
    }

    override suspend fun list(search: String, filter: PatientFilter, page: Int): PatientPage =
        error("Not used")
}
