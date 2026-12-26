import Foundation

struct RegisterPaymentUseCase: Sendable {
    private static let maxAmount = 99999999.99
    private static let maxConcept = 255
    private static let maxNotes = 2000

    private let repository: FinanceRepository

    init(repository: FinanceRepository) {
        self.repository = repository
    }

    func callAsFunction(_ draft: PaymentDraft) async throws {
        try await repository.register(try validated(draft))
    }

    /// Returns the draft as it must be sent, or throws `AppError.validation`.
    private func validated(_ draft: PaymentDraft) throws -> PaymentDraft {
        let concept = draft.concept.trimmingCharacters(in: .whitespacesAndNewlines)
        let notes = optional(draft.notes)

        guard !concept.isEmpty else {
            throw AppError.validation("Ingresa el concepto.")
        }
        // The server counts UTF-16 units.
        guard concept.utf16.count <= Self.maxConcept else {
            throw AppError.validation("El concepto admite hasta 255 caracteres.")
        }
        guard draft.amount.isFinite, draft.amount > 0 else {
            throw AppError.validation("El monto debe ser mayor a cero.")
        }
        guard draft.amount <= Self.maxAmount else {
            throw AppError.validation("El monto no puede superar 99999999.99.")
        }
        guard !draft.paidOn.isEmpty else {
            throw AppError.validation("Elige la fecha de pago.")
        }
        if let notes, notes.utf16.count > Self.maxNotes {
            throw AppError.validation("Las notas admiten hasta 2000 caracteres.")
        }
        return PaymentDraft(
            concept: concept,
            amount: draft.amount,
            method: draft.method,
            paidOn: draft.paidOn,
            patientId: optional(draft.patientId),
            notes: notes
        )
    }

    private func optional(_ value: String?) -> String? {
        value.map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .flatMap { $0.isEmpty ? nil : $0 }
    }
}
