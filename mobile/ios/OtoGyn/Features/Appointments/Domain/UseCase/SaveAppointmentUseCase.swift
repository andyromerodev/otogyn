import Foundation

struct SaveAppointmentUseCase: Sendable {
    private static let maxPrice = 99999999.99
    private static let maxReason = 255
    private static let maxNotes = 2000

    private let repository: AppointmentRepository

    init(repository: AppointmentRepository) {
        self.repository = repository
    }

    /// Creates when `id` is nil, edits that appointment otherwise, with the API limits checked.
    func callAsFunction(id: String?, draft: AppointmentDraft) async throws {
        let valid = try validated(draft)
        if let id {
            try await repository.update(id: id, valid)
        } else {
            try await repository.create(valid)
        }
    }

    /// Returns the draft as it must be sent, or throws `AppError.validation`.
    func validated(_ draft: AppointmentDraft) throws -> AppointmentDraft {
        let patientId = draft.patientId.trimmingCharacters(in: .whitespacesAndNewlines)
        let serviceId = draft.serviceId.trimmingCharacters(in: .whitespacesAndNewlines)
        let startAt = draft.startAt.trimmingCharacters(in: .whitespacesAndNewlines)
        let reason = optional(draft.reason)
        let notes = optional(draft.notes)

        guard !patientId.isEmpty else {
            throw AppError.validation("Debes elegir un paciente.")
        }
        guard !serviceId.isEmpty else {
            throw AppError.validation("Debes elegir un servicio.")
        }
        guard Self.isLimaLocalDateTime(startAt) else {
            throw AppError.validation("Debes elegir una fecha y un horario disponible.")
        }
        if let price = draft.agreedPrice {
            guard price.isFinite, price > 0 else {
                throw AppError.validation("El precio debe ser mayor a cero.")
            }
            guard price <= Self.maxPrice else {
                throw AppError.validation("El precio no puede superar 99999999.99.")
            }
        }
        if let reason, reason.utf16.count > Self.maxReason {
            throw AppError.validation("El motivo breve admite hasta 255 caracteres.")
        }
        if let notes, notes.utf16.count > Self.maxNotes {
            throw AppError.validation("Las notas administrativas admiten hasta 2000 caracteres.")
        }
        return AppointmentDraft(
            patientId: patientId,
            serviceId: serviceId,
            agreedPrice: draft.agreedPrice,
            professionalId: draft.professionalId,
            startAt: startAt,
            isUrgent: draft.isUrgent,
            reason: reason,
            notes: notes
        )
    }

    /// `yyyy-MM-dd'T'HH:mm` with real date and time components.
    private static func isLimaLocalDateTime(_ value: String) -> Bool {
        let parts = value.split(separator: "T", omittingEmptySubsequences: false)
        guard parts.count == 2 else { return false }
        let dateParts = parts[0].split(separator: "-", omittingEmptySubsequences: false)
        let timeParts = parts[1].split(separator: ":", omittingEmptySubsequences: false)
        guard dateParts.map(\.count) == [4, 2, 2],
              timeParts.map(\.count) == [2, 2],
              (dateParts + timeParts).allSatisfy({ $0.allSatisfy(isDigit) }),
              let year = Int(dateParts[0]), let month = Int(dateParts[1]), let day = Int(dateParts[2]),
              let hour = Int(timeParts[0]), let minute = Int(timeParts[1]),
              (1...12).contains(month),
              (1...days(in: month, of: year)).contains(day),
              (0...23).contains(hour),
              (0...59).contains(minute)
        else { return false }
        return true
    }

    private static func isDigit(_ character: Character) -> Bool {
        ("0"..."9").contains(character)
    }

    private static func days(in month: Int, of year: Int) -> Int {
        switch month {
        case 2: year % 4 == 0 && (year % 100 != 0 || year % 400 == 0) ? 29 : 28
        case 4, 6, 9, 11: 30
        default: 31
        }
    }

    private func optional(_ value: String?) -> String? {
        value.map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .flatMap { $0.isEmpty ? nil : $0 }
    }
}
