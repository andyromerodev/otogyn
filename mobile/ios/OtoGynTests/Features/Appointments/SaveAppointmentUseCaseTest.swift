import Foundation
import Testing

@testable import OtoGyn

@MainActor
struct SaveAppointmentUseCaseTest {
    private let repository = FakeAppointmentRepository()

    private func saveAppointment() -> SaveAppointmentUseCase {
        SaveAppointmentUseCase(repository: repository)
    }

    private func draft(
        patientId: String = "p1",
        serviceId: String = "s1",
        agreedPrice: Double? = 120.0,
        professionalId: String? = "d1",
        startAt: String = "2026-06-19T09:00",
        isUrgent: Bool = false,
        reason: String? = "Motivo inventado",
        notes: String? = "Nota inventada"
    ) -> AppointmentDraft {
        AppointmentDraft(
            patientId: patientId,
            serviceId: serviceId,
            agreedPrice: agreedPrice,
            professionalId: professionalId,
            startAt: startAt,
            isUrgent: isUrgent,
            reason: reason,
            notes: notes
        )
    }

    private func validationMessage(for draft: AppointmentDraft) async -> String? {
        do {
            try await saveAppointment().callAsFunction(id: nil, draft: draft)
            return nil
        } catch let error as AppError {
            if case let .validation(message) = error {
                return message
            }
            return "unexpected: \(error)"
        } catch {
            return "unexpected: \(error)"
        }
    }

    @Test
    func createCallsRepositoryWithTheWholeDraft() async throws {
        let input = draft(reason: "  Motivo inventado  ", notes: "  ")

        try await saveAppointment().callAsFunction(id: nil, draft: input)

        #expect(repository.created == [
            AppointmentDraft(
                patientId: "p1",
                serviceId: "s1",
                agreedPrice: 120.0,
                professionalId: "d1",
                startAt: "2026-06-19T09:00",
                isUrgent: false,
                reason: "Motivo inventado",
                notes: nil
            ),
        ])
        #expect(repository.updated.isEmpty)
    }

    @Test
    func updateCallsRepositoryWithTheId() async throws {
        let input = draft()

        try await saveAppointment().callAsFunction(id: "a1", draft: input)

        #expect(repository.updated == [AppointmentUpdate(id: "a1", draft: input)])
        #expect(repository.created.isEmpty)
    }

    @Test
    func blankReasonAndNotesBecomeNull() async throws {
        try await saveAppointment().callAsFunction(id: nil, draft: draft(reason: "   ", notes: "\n"))

        let saved = try #require(repository.created.first)
        #expect(saved.reason == nil)
        #expect(saved.notes == nil)
    }

    @Test
    func requiresPatientServiceAndStart() async {
        let cases: [(AppointmentDraft, String)] = [
            (draft(patientId: "  "), "Debes elegir un paciente."),
            (draft(serviceId: ""), "Debes elegir un servicio."),
            (draft(startAt: ""), "Debes elegir una fecha y un horario disponible."),
            (draft(startAt: "2026-06-19"), "Debes elegir una fecha y un horario disponible."),
            (draft(startAt: "2026-06-19T25:00"), "Debes elegir una fecha y un horario disponible."),
        ]

        for (input, message) in cases {
            #expect(await validationMessage(for: input) == message)
        }
        #expect(repository.created.isEmpty)
        #expect(repository.updated.isEmpty)
    }

    @Test
    func priceMustBePositive() async throws {
        #expect(await validationMessage(for: draft(agreedPrice: 0)) == "El precio debe ser mayor a cero.")
        #expect(await validationMessage(for: draft(agreedPrice: -1)) == "El precio debe ser mayor a cero.")
        #expect(await validationMessage(for: draft(agreedPrice: .nan)) == "El precio debe ser mayor a cero.")
        #expect(
            await validationMessage(for: draft(agreedPrice: 100_000_000))
                == "El precio no puede superar 99999999.99."
        )
        #expect(repository.created.isEmpty)

        try await saveAppointment().callAsFunction(id: nil, draft: draft(agreedPrice: nil))
        #expect(repository.created.first?.agreedPrice == nil)
    }

    @Test
    func rejectsTooLongReasonAndNotes() async {
        let reason = String(repeating: "a", count: 256)
        let notes = String(repeating: "a", count: 2001)

        #expect(
            await validationMessage(for: draft(reason: reason))
                == "El motivo breve admite hasta 255 caracteres."
        )
        #expect(
            await validationMessage(for: draft(notes: notes))
                == "Las notas administrativas admiten hasta 2000 caracteres."
        )
        #expect(repository.created.isEmpty)
    }
}
