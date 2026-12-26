import Testing

@testable import OtoGyn

struct RegisterExpenseUseCaseTest {
    private let repository = FakeFinanceRepository()

    private func draft(
        description: String = "Luz", categoryId: String? = "c1", amount: Double = 1, notes: String? = nil
    ) -> ExpenseDraft {
        ExpenseDraft(
            description: description, categoryId: categoryId, amount: amount, spentOn: "2026-12-03", notes: notes
        )
    }

    @Test
    func trimsAndDropsEmptyNotes() async throws {
        try await RegisterExpenseUseCase(repository: repository)(draft(description: " Luz ", notes: "  "))

        #expect(repository.createdExpenses == [draft()])
    }

    @Test
    func rejectsInvalidValues() async {
        let register = RegisterExpenseUseCase(repository: repository)
        let cases: [(ExpenseDraft, String)] = [
            (draft(description: " ", categoryId: nil), "Ingresa la descripción."),
            (draft(categoryId: nil, amount: 0), "Selecciona una categoría."),
            (draft(categoryId: " "), "Selecciona una categoría."),
            (draft(amount: 0), "El monto debe ser mayor a cero."),
            (draft(amount: 100_000_000), "El monto no puede superar 99,999,999.99."),
            (draft(notes: String(repeating: "a", count: 2001)), "Las notas admiten hasta 2000 caracteres."),
        ]

        for (value, message) in cases {
            await #expect(throws: AppError.validation(message)) {
                try await register(value)
            }
        }
        #expect(repository.createdExpenses.isEmpty)
    }
}
