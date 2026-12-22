package com.tamayoclinic.otogyn.features.patients

import com.tamayoclinic.otogyn.features.patients.domain.model.Patient
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientFilter
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientInput
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientPage
import com.tamayoclinic.otogyn.features.patients.domain.repository.PatientRepository

data class ListCall(val search: String, val filter: PatientFilter, val page: Int)

fun testPatient(id: String) = Patient(
    id = id,
    fullName = "Paciente $id",
    phone = "000 000 000",
    email = null,
    birthDate = null,
    documentId = null,
    administrativeNotes = null,
    isUrgent = false,
    hasUrgentAppointment = false,
)

fun testPage(vararg ids: String, page: Int = 1, totalPages: Int = 1, allTotal: Int = ids.size) =
    PatientPage(ids.map(::testPatient), ids.size, allTotal, page, totalPages)

class FakePatientListRepository : PatientRepository {
    val calls = mutableListOf<ListCall>()
    var answer: suspend (ListCall) -> PatientPage = { testPage() }

    override suspend fun list(search: String, filter: PatientFilter, page: Int): PatientPage {
        val call = ListCall(search, filter, page)
        calls += call
        return answer(call)
    }

    override suspend fun detail(id: String): Patient = error("Not used")

    override suspend fun create(input: PatientInput): Patient = error("Not used")

    override suspend fun update(id: String, input: PatientInput): Patient = error("Not used")
}
