import Testing

@testable import OtoGyn

struct GetMonthMovementsUseCaseTest {
    private let repository = FakeFinanceRepository()

    @Test
    func asksForTheMonthInLimaTime() async throws {
        _ = try await GetMonthMovementsUseCase(repository: repository)(monthKey: "2026-12")
        _ = try await GetMonthMovementsUseCase(repository: repository)(monthKey: "2026-02")

        #expect(repository.paymentRanges == [
            ["2026-12-01T05:00:00.000Z", "2027-01-01T04:59:59.999Z"],
            ["2026-02-01T05:00:00.000Z", "2026-03-01T04:59:59.999Z"],
        ])
        #expect(repository.expenseRanges == repository.paymentRanges)
    }

    @Test
    func mergesNewestFirst_keepingPaymentsBeforeExpensesOnTies() async throws {
        repository.paymentsResult = .success([
            FinanceFixtures.payment("p2", "2026-12-05T10:00:00Z"),
            FinanceFixtures.payment("p1", "2026-12-01T05:00:00Z"),
        ])
        repository.expensesResult = .success([
            FinanceFixtures.expense("e2", "2026-12-07T05:00:00Z"),
            FinanceFixtures.expense("e1", "2026-12-01T05:00:00Z"),
        ])

        let movements = try await GetMonthMovementsUseCase(repository: repository)(monthKey: "2026-12")

        #expect(movements.map(\.id) == ["e2", "p2", "p1", "e1"])
    }

    @Test
    func failsWhenEitherListFails() async {
        repository.expensesResult = .failure(AppError.network)

        await #expect(throws: AppError.network) {
            _ = try await GetMonthMovementsUseCase(repository: repository)(monthKey: "2026-12")
        }
    }
}
