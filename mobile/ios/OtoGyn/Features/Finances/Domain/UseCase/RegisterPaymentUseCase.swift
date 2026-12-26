import Foundation

struct RegisterPaymentUseCase: Sendable {
    private let repository: FinanceRepository

    init(repository: FinanceRepository) {
        self.repository = repository
    }

    func callAsFunction(_ draft: PaymentDraft) async throws {
        try await repository.register(try FinanceValidation.validated(draft))
    }
}

/// The rules shared by every use case that saves money. They return the draft as it must be sent,
/// or throw `AppError.validation`.
enum FinanceValidation {
    private static let maxAmount = 99999999.99
    private static let maxText = 255
    private static let maxNotes = 2000

    static func validated(_ draft: PaymentDraft) throws -> PaymentDraft {
        let concept = try text(draft.concept, empty: "Ingresa el concepto.",
                               tooLong: "El concepto admite hasta 255 caracteres.")
        try check(amount: draft.amount)
        guard !draft.paidOn.isEmpty else {
            throw AppError.validation("Elige la fecha de pago.")
        }
        return PaymentDraft(
            concept: concept,
            amount: draft.amount,
            method: draft.method,
            paidOn: draft.paidOn,
            patientId: optional(draft.patientId),
            notes: try notes(draft.notes)
        )
    }

    /// Only a new expense requires a category: an edit without one keeps the stored one.
    static func validated(_ draft: ExpenseDraft, requiresCategory: Bool = false) throws -> ExpenseDraft {
        let description = try text(draft.description, empty: "Ingresa la descripción.",
                                   tooLong: "La descripción admite hasta 255 caracteres.")
        let categoryId = optional(draft.categoryId)
        if requiresCategory, categoryId == nil {
            throw AppError.validation("Selecciona una categoría.")
        }
        try check(amount: draft.amount)
        guard !draft.spentOn.isEmpty else {
            throw AppError.validation("Elige la fecha del gasto.")
        }
        return ExpenseDraft(
            description: description,
            categoryId: categoryId,
            amount: draft.amount,
            spentOn: draft.spentOn,
            notes: try notes(draft.notes)
        )
    }

    private static func text(_ value: String, empty: String, tooLong: String) throws -> String {
        let text = value.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !text.isEmpty else { throw AppError.validation(empty) }
        // The server counts UTF-16 units.
        guard text.utf16.count <= maxText else { throw AppError.validation(tooLong) }
        return text
    }

    private static func check(amount: Double) throws {
        guard amount.isFinite, amount > 0 else {
            throw AppError.validation("El monto debe ser mayor a cero.")
        }
        guard amount <= maxAmount else {
            throw AppError.validation("El monto no puede superar 99,999,999.99.")
        }
    }

    private static func notes(_ value: String?) throws -> String? {
        let notes = optional(value)
        if let notes, notes.utf16.count > maxNotes {
            throw AppError.validation("Las notas admiten hasta 2000 caracteres.")
        }
        return notes
    }

    private static func optional(_ value: String?) -> String? {
        value.map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .flatMap { $0.isEmpty ? nil : $0 }
    }
}
