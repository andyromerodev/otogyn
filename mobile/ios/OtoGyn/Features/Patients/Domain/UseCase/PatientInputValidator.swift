import Foundation

/// The same rules as the API (`patientSchema`), applied before calling it.
enum PatientInputValidator {
    /// The email pattern of zod, so the app and the server accept the same addresses.
    private static let emailPattern =
        #"^(?!\.)(?!.*\.\.)([A-Za-z0-9_'+\-\.]*)[A-Za-z0-9_+-]@([A-Za-z0-9][A-Za-z0-9\-]*\.)+[A-Za-z]{2,}$"#

    /// Returns the input trimmed, with blank optionals as `nil`. Throws `AppError.validation`.
    /// Lengths count UTF-16 units, as the server does.
    static func validate(_ input: PatientInput) throws -> PatientInput {
        let fullName = trimmed(input.fullName)
        let phone = trimmed(input.phone)
        let email = optional(input.email)
        let documentId = optional(input.documentId)
        let notes = optional(input.administrativeNotes)

        guard (3...180).contains(fullName.utf16.count) else {
            throw AppError.validation("El nombre debe tener entre 3 y 180 caracteres.")
        }
        guard (7...40).contains(phone.utf16.count) else {
            throw AppError.validation("El teléfono debe tener entre 7 y 40 caracteres.")
        }
        if let email, email.range(of: emailPattern, options: .regularExpression) == nil {
            throw AppError.validation("El correo no es válido.")
        }
        if let documentId, documentId.utf16.count > 40 {
            throw AppError.validation("El documento admite hasta 40 caracteres.")
        }
        if let notes, notes.utf16.count > 1000 {
            throw AppError.validation("Las notas admiten hasta 1000 caracteres.")
        }

        return PatientInput(
            fullName: fullName, phone: phone, email: email, birthDate: input.birthDate,
            documentId: documentId, administrativeNotes: notes, isUrgent: input.isUrgent
        )
    }

    private static func trimmed(_ value: String) -> String {
        value.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private static func optional(_ value: String?) -> String? {
        value.map(trimmed).flatMap { $0.isEmpty ? nil : $0 }
    }
}
