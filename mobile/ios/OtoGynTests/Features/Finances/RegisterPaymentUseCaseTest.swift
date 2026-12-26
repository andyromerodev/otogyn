import Testing

@testable import OtoGyn

struct RegisterPaymentUseCaseTest {
    private let repository = FakeFinanceRepository()

    private func draft(
        concept: String = "Consulta", amount: Double = 150, paidOn: String = "2026-12-03",
        patientId: String? = nil, notes: String? = nil
    ) -> PaymentDraft {
        PaymentDraft(
            concept: concept, amount: amount, method: .cash, paidOn: paidOn,
            patientId: patientId, notes: notes
        )
    }

    @Test
    func trimsAndDropsBlankOptionals() async throws {
        try await RegisterPaymentUseCase(repository: repository)(
            draft(concept: "  Consulta  ", patientId: " ", notes: "  \n ")
        )

        #expect(repository.registered == [draft()])
    }

    @Test
    func acceptsTheLimits() async throws {
        let limit = draft(
            concept: String(repeating: "a", count: 255), amount: 99_999_999.99,
            notes: String(repeating: "n", count: 2000)
        )

        try await RegisterPaymentUseCase(repository: repository)(limit)

        #expect(repository.registered == [limit])
    }

    @Test
    func rejectsInvalidValues() async {
        let cases: [(PaymentDraft, String)] = [
            (draft(concept: "  "), "Ingresa el concepto."),
            (draft(concept: String(repeating: "a", count: 256)), "El concepto admite hasta 255 caracteres."),
            (draft(amount: 0), "El monto debe ser mayor a cero."),
            (draft(amount: 100_000_000), "El monto no puede superar 99,999,999.99."),
            (draft(paidOn: ""), "Elige la fecha de pago."),
            (draft(notes: String(repeating: "n", count: 2001)), "Las notas admiten hasta 2000 caracteres."),
        ]
        for (invalid, message) in cases {
            await #expect(throws: AppError.validation(message)) {
                try await RegisterPaymentUseCase(repository: repository)(invalid)
            }
        }
        #expect(repository.registered.isEmpty)
    }
}
