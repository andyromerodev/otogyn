import Testing

@testable import OtoGyn

@MainActor
struct ListAppointmentsUseCaseTest {
    private let repository = FakeAppointmentRepository()

    private func sent(_ search: String) async throws -> String {
        let useCase = ListAppointmentsUseCase(repository: repository)
        _ = try await useCase(AppointmentQuery(search: search, filter: .lastMonth, page: 3))
        let call = try #require(repository.listCalls.last)
        #expect(call.filter == .lastMonth)
        #expect(call.page == 3)
        return call.search
    }

    @Test
    func searchIsTrimmedAndCapped() async throws {
        let filler = String(repeating: "a", count: 119)

        #expect(try await sent("  ana \n") == "ana")
        #expect(try await sent("   ") == "")
        #expect(try await sent(filler + "bc") == filler + "b")
        // Trimmed before capping, so leading spaces do not eat the limit.
        #expect(try await sent("   " + filler + "b") == filler + "b")
        // "😀" is two UTF-16 units: it does not fit in the last one, so it goes whole.
        #expect(try await sent(filler + "😀z") == filler)
        #expect(try await sent(String(repeating: "a", count: 118) + "😀z").utf16.count == 120)
    }
}
