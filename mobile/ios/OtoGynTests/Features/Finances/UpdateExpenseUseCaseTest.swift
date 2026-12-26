import Testing

@testable import OtoGyn

struct UpdateExpenseUseCaseTest {
    private let repository = FakeFinanceRepository()

    private func draft(description: String = "Luz", amount: Double = 1, notes: String? = nil) -> ExpenseDraft {
        ExpenseDraft(
            description: description, categoryId: nil, amount: amount, spentOn: "2026-12-03", notes: notes
        )
    }

    @Test
    func trimsAndDropsEmptyNotes() async throws {
        try await UpdateExpenseUseCase(repository: repository)(
            id: "e1", draft: draft(description: " Luz ", notes: "  "), keepsDate: true
        )

        #expect(repository.updatedExpenses.first?.draft == draft())
    }

    @Test
    func rejectsInvalidValues() async {
        let update = UpdateExpenseUseCase(repository: repository)
        let cases: [(ExpenseDraft, String)] = [
            (draft(description: " "), "Ingresa la descripción."),
            (draft(description: String(repeating: "a", count: 256)), "La descripción admite hasta 255 caracteres."),
            (draft(amount: 0), "El monto debe ser mayor a cero."),
            (draft(amount: 100_000_000), "El monto no puede superar 99,999,999.99."),
            (draft(notes: String(repeating: "a", count: 2001)), "Las notas admiten hasta 2000 caracteres."),
        ]

        for (value, message) in cases {
            await #expect(throws: AppError.validation(message)) {
                try await update(id: "e1", draft: value, keepsDate: true)
            }
        }
        #expect(repository.updatedExpenses.isEmpty)
    }
}
