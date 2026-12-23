import Foundation
import Testing

@testable import OtoGyn

struct CreatePatientUseCaseTest {
    private let repository = SpyPatientRepository()

    @Test
    func create_trimsAndConvertsBlankToNull() async throws {
        let create = CreatePatientUseCase(repository: repository)

        _ = try await create(
            input(
                fullName: "  Paciente Ficticio \n", phone: " 000000000 ", email: "   ",
                documentId: "", administrativeNotes: " \n\t"
            )
        )
        _ = try await create(
            input(email: " paciente@otogyn.test ", documentId: " DOC-TEST ", administrativeNotes: " Nota ")
        )

        #expect(
            repository.inputs == [
                input(email: nil, documentId: nil, administrativeNotes: nil),
                input(email: "paciente@otogyn.test", documentId: "DOC-TEST", administrativeNotes: "Nota"),
            ]
        )
    }

    @Test
    func create_rejectsInvalidInput() async {
        let create = CreatePatientUseCase(repository: repository)

        for (input, message) in invalidInputs {
            await #expect(throws: AppError.validation(message)) { _ = try await create(input) }
        }

        #expect(repository.inputs.isEmpty)
    }

    @Test
    func create_acceptsTheLimits() async throws {
        let create = CreatePatientUseCase(repository: repository)

        _ = try await create(input(fullName: "abc", phone: "1234567"))
        _ = try await create(
            input(
                fullName: String(repeating: "a", count: 180),
                phone: String(repeating: "1", count: 40),
                email: "a.b+c_d'e@sub.otogyn.test",
                documentId: String(repeating: "d", count: 40),
                administrativeNotes: String(repeating: "n", count: 1000)
            )
        )

        #expect(repository.inputs.count == 2)
    }

    @Test
    func update_appliesTheSameRules() async throws {
        let update = UpdatePatientUseCase(repository: repository)

        for (input, message) in invalidInputs {
            await #expect(throws: AppError.validation(message)) { _ = try await update(id: "p1", input) }
        }
        #expect(repository.inputs.isEmpty)

        _ = try await update(id: "p1", input(fullName: " Paciente Ficticio ", email: " "))

        #expect(repository.inputs == [input(email: nil)])
        #expect(repository.updatedIds == ["p1"])
    }

    private var invalidInputs: [(PatientInput, String)] {
        let name = "El nombre debe tener entre 3 y 180 caracteres."
        let phone = "El teléfono debe tener entre 7 y 40 caracteres."
        let email = "El correo no es válido."
        let document = "El documento admite hasta 40 caracteres."
        let notes = "Las notas admiten hasta 1000 caracteres."
        return [
            (input(fullName: "  ab  "), name),
            (input(fullName: String(repeating: "a", count: 181)), name),
            (input(phone: " 123456 "), phone),
            (input(phone: String(repeating: "1", count: 41)), phone),
            (input(email: "sin-arroba"), email),
            (input(email: "a@otogyn"), email),
            (input(email: "a..b@otogyn.test"), email),
            (input(email: ".a@otogyn.test"), email),
            (input(email: "a b@otogyn.test"), email),
            (input(email: "josé@otogyn.test"), email),
            (input(documentId: String(repeating: "d", count: 41)), document),
            (input(administrativeNotes: String(repeating: "n", count: 1001)), notes),
            // The server counts UTF-16 units: 21 emojis are 42.
            (input(documentId: String(repeating: "🩺", count: 21)), document),
        ]
    }

    private func input(
        fullName: String = "Paciente Ficticio",
        phone: String = "000000000",
        email: String? = nil,
        documentId: String? = nil,
        administrativeNotes: String? = nil
    ) -> PatientInput {
        PatientInput(
            fullName: fullName, phone: phone, email: email, birthDate: BirthDate(year: 1990, month: 3, day: 1),
            documentId: documentId, administrativeNotes: administrativeNotes, isUrgent: true
        )
    }
}

private final class SpyPatientRepository: PatientRepository, @unchecked Sendable {
    private(set) var inputs: [PatientInput] = []
    private(set) var updatedIds: [String] = []

    func list(search: String, filter: PatientFilter, page: Int) async throws -> PatientPage {
        throw AppError.server
    }

    func detail(id: String) async throws -> Patient { throw AppError.server }

    func create(_ input: PatientInput) async throws -> Patient {
        inputs.append(input)
        return patient(input)
    }

    func update(id: String, _ input: PatientInput) async throws -> Patient {
        inputs.append(input)
        updatedIds.append(id)
        return patient(input)
    }

    private func patient(_ input: PatientInput) -> Patient {
        Patient(
            id: "p1", fullName: input.fullName, phone: input.phone, email: input.email,
            birthDate: input.birthDate, documentId: input.documentId,
            administrativeNotes: input.administrativeNotes, isUrgent: input.isUrgent,
            hasUrgentAppointment: false
        )
    }
}
