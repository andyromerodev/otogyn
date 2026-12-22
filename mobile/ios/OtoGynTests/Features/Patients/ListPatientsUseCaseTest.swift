import Testing

@testable import OtoGyn

@MainActor
struct ListPatientsUseCaseTest {
    private let repository = SearchRecordingRepository()

    private func sentSearch(for search: String) async throws -> String? {
        _ = try await ListPatientsUseCase(repository: repository)(search: search, filter: .all, page: 1)
        return repository.searches.last
    }

    @Test
    func search_isTrimmedAndCapped() async throws {
        let filler = String(repeating: "a", count: 119)

        #expect(try await sentSearch(for: "  ana \n") == "ana")
        #expect(try await sentSearch(for: "   ") == "")
        #expect(try await sentSearch(for: filler + "bc") == filler + "b")
        // Trimmed before capping, so leading spaces do not eat the limit.
        #expect(try await sentSearch(for: "   " + filler + "b") == filler + "b")
        // "😀" is two UTF-16 units: it does not fit in the last one, so it goes whole.
        #expect(try await sentSearch(for: filler + "😀z") == filler)
        #expect(try await sentSearch(for: String(repeating: "a", count: 118) + "😀z")?.utf16.count == 120)
    }
}

@MainActor
private final class SearchRecordingRepository: PatientRepository {
    private(set) var searches: [String] = []

    func list(search: String, filter: PatientFilter, page: Int) async throws -> PatientPage {
        searches.append(search)
        return PatientPage(items: [], total: 0, allTotal: 0, page: 1, totalPages: 1)
    }

    func detail(id: String) async throws -> Patient { throw AppError.server }
    func create(_ input: PatientInput) async throws -> Patient { throw AppError.server }
    func update(id: String, _ input: PatientInput) async throws -> Patient { throw AppError.server }
}
