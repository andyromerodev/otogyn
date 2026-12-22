import Foundation
import Testing

@testable import OtoGyn

struct PatientMapperTest {
    @Test
    func mapper_handlesNulls() throws {
        // Explicit nulls, missing keys and no `hasUrgentAppointment`, as in the detail response.
        for json in [
            #"{"id":"p1","fullName":"Paciente Ficticio","phone":"000000000","email":null,"birthDate":null,"documentId":null,"administrativeNotes":null,"isUrgent":true}"#,
            #"{"id":"p1","fullName":"Paciente Ficticio","phone":"000000000","isUrgent":true}"#,
        ] {
            let patient = try PatientMapper.toDomain(try decode(json))

            #expect(
                patient == Patient(
                    id: "p1", fullName: "Paciente Ficticio", phone: "000000000", email: nil,
                    birthDate: nil, documentId: nil, administrativeNotes: nil,
                    isUrgent: true, hasUrgentAppointment: false
                )
            )
        }
    }

    @Test
    func mapper_mapsPage() throws {
        let json = """
        {"items":[{"id":"p1","organizationId":"o1","fullName":"Paciente Ficticio","phone":"000000000",
        "email":"paciente@otogyn.test","birthDate":"2000-02-29","documentId":"DOC-TEST",
        "administrativeNotes":"Nota de prueba","isUrgent":false,"createdAt":"2026-01-01T00:00:00.000Z",
        "updatedAt":"2026-01-01T00:00:00.000Z","deletedAt":null,"hasUrgentAppointment":true}],
        "total":21,"allTotal":30,"page":2,"pageSize":20,"totalPages":2}
        """

        let page = try PatientMapper.toDomain(
            try JSONDecoder().decode(PatientPageDto.self, from: Data(json.utf8))
        )

        #expect(
            page == PatientPage(
                items: [
                    Patient(
                        id: "p1", fullName: "Paciente Ficticio", phone: "000000000",
                        email: "paciente@otogyn.test", birthDate: BirthDate(year: 2000, month: 2, day: 29),
                        documentId: "DOC-TEST", administrativeNotes: "Nota de prueba",
                        isUrgent: false, hasUrgentAppointment: true
                    )
                ],
                total: 21, allTotal: 30, page: 2, totalPages: 2
            )
        )
    }

    @Test
    func birthDate_roundTrips() throws {
        let patient = try PatientMapper.toDomain(try decode(json(birthDate: "1990-03-01")))

        #expect(patient.birthDate == BirthDate(year: 1990, month: 3, day: 1))
        let request = PatientMapper.toRequest(
            PatientInput(
                fullName: patient.fullName, phone: patient.phone, email: nil, birthDate: patient.birthDate,
                documentId: nil, administrativeNotes: nil, isUrgent: false
            )
        )
        #expect(request.birthDate == "1990-03-01")
    }

    @Test
    func birthDate_invalid_throwsServer() throws {
        for value in ["", "1990-3-1", "1990-13-01", "1990-02-30", "1900-02-29", "1990-03-01T00:00:00Z", "ayer", "+990-03-01"] {
            let dto = try decode(json(birthDate: value))

            #expect(throws: AppError.server, "\(value)") { _ = try PatientMapper.toDomain(dto) }
        }
    }

    private func json(birthDate: String) -> String {
        #"{"id":"p1","fullName":"Paciente Ficticio","phone":"000000000","birthDate":"\#(birthDate)","isUrgent":false}"#
    }

    private func decode(_ json: String) throws -> PatientDto {
        try JSONDecoder().decode(PatientDto.self, from: Data(json.utf8))
    }
}
