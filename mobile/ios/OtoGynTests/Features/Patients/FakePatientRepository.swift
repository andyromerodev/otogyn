@testable import OtoGyn

/// Answers with the preset results and records what it was asked to save.
@MainActor
final class FakePatientRepository: PatientRepository {
    struct Update: Equatable {
        let id: String
        let input: PatientInput
    }

    var detailResult: Result<Patient, Error> = .failure(AppError.server)
    var saveResult: Result<Patient, Error> = .success(FakePatientRepository.patient())
    /// Keeps the detail request open until `release()`.
    var holdsDetail = false

    private(set) var detailIds: [String] = []
    private(set) var created: [PatientInput] = []
    private(set) var updated: [Update] = []
    private var held: CheckedContinuation<Void, Never>?

    var isHolding: Bool { held != nil }

    func release() {
        held?.resume()
        held = nil
    }

    func list(search: String, filter: PatientFilter, page: Int) async throws -> PatientPage {
        throw AppError.server
    }

    func detail(id: String) async throws -> Patient {
        detailIds.append(id)
        if holdsDetail {
            await withCheckedContinuation { held = $0 }
        }
        return try detailResult.get()
    }

    func create(_ input: PatientInput) async throws -> Patient {
        created.append(input)
        return try saveResult.get()
    }

    func update(id: String, _ input: PatientInput) async throws -> Patient {
        updated.append(Update(id: id, input: input))
        return try saveResult.get()
    }

    /// Invented data.
    static func patient(
        id: String = "p1",
        isUrgent: Bool = false,
        hasUrgentAppointment: Bool = false
    ) -> Patient {
        Patient(
            id: id, fullName: "Paciente Ficticio", phone: "900000000", email: "ficticio@example.com",
            birthDate: BirthDate(year: 1990, month: 3, day: 1), documentId: "00000000",
            administrativeNotes: "Nota inventada", isUrgent: isUrgent,
            hasUrgentAppointment: hasUrgentAppointment
        )
    }
}
