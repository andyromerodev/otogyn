package com.tamayoclinic.otogyn.features.patients.data

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.patients.data.dto.PatientDto
import com.tamayoclinic.otogyn.features.patients.data.dto.PatientPageDto
import com.tamayoclinic.otogyn.features.patients.data.mapper.toDomain
import com.tamayoclinic.otogyn.features.patients.data.mapper.toDto
import com.tamayoclinic.otogyn.features.patients.domain.model.Patient
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientInput
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientPage
import java.time.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class PatientMapperTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun decode(body: String) = json.decodeFromString<PatientDto>(body)

    private fun patientWith(birthDate: String) = decode(
        """{"id":"p1","fullName":"Paciente Ficticio","phone":"000000000",
            "birthDate":"$birthDate","isUrgent":false}""",
    )

    @Test
    fun mapper_handlesNulls() {
        // Explicit nulls, missing keys and no `hasUrgentAppointment`, as in the detail response.
        listOf(
            """{"id":"p1","fullName":"Paciente Ficticio","phone":"000000000","email":null,"birthDate":null,
                "documentId":null,"administrativeNotes":null,"isUrgent":true}""",
            """{"id":"p1","fullName":"Paciente Ficticio","phone":"000000000","isUrgent":true}""",
        ).forEach { body ->
            assertEquals(
                Patient("p1", "Paciente Ficticio", "000000000", null, null, null, null, true, false),
                decode(body).toDomain(),
            )
        }
    }

    @Test
    fun mapper_mapsPage() {
        val body = """{"items":[{"id":"p1","organizationId":"o1","fullName":"Paciente Ficticio",
            "phone":"000000000","email":"paciente@otogyn.test","birthDate":"2000-02-29",
            "documentId":"DOC-TEST","administrativeNotes":"Nota de prueba","isUrgent":false,
            "createdAt":"2026-01-01T00:00:00.000Z","deletedAt":null,"hasUrgentAppointment":true}],
            "total":21,"allTotal":30,"page":2,"pageSize":20,"totalPages":2}"""

        val page = json.decodeFromString<PatientPageDto>(body).toDomain()

        val patient = Patient(
            "p1", "Paciente Ficticio", "000000000", "paciente@otogyn.test", LocalDate.of(2000, 2, 29),
            "DOC-TEST", "Nota de prueba", false, true,
        )
        assertEquals(PatientPage(listOf(patient), 21, 30, 2, 2), page)
    }

    @Test
    fun birthDate_roundTrips() {
        val patient = patientWith("1990-03-01").toDomain()

        assertEquals(LocalDate.of(1990, 3, 1), patient.birthDate)
        val request = PatientInput(
            patient.fullName, patient.phone, null, patient.birthDate, null, null, false,
        ).toDto()
        assertEquals("1990-03-01", request.birthDate)
    }

    @Test
    fun birthDate_invalid_throwsServer() {
        listOf(
            "", "1990-3-1", "1990-13-01", "1990-02-30", "1900-02-29", "1990-03-01T00:00:00Z", "ayer",
            "+990-03-01", "+10000-01-01", "-0001-01-01",
        ).forEach { value ->
            val dto = patientWith(value)

            assertEquals(value, AppError.Server, runCatching { dto.toDomain() }.exceptionOrNull())
        }
    }
}
