import Foundation

struct ListPatientsUseCase: Sendable {
    /// The server counts UTF-16 units and answers 400 to a longer search.
    private static let maxSearchLength = 120

    private let repository: PatientRepository

    init(repository: PatientRepository) {
        self.repository = repository
    }

    func callAsFunction(search: String, filter: PatientFilter, page: Int) async throws -> PatientPage {
        try await repository.list(search: normalized(search), filter: filter, page: page)
    }

    /// Trims, then caps by whole scalars so a surrogate pair is never split.
    private func normalized(_ search: String) -> String {
        var capped = String.UnicodeScalarView()
        var length = 0
        for scalar in search.trimmingCharacters(in: .whitespacesAndNewlines).unicodeScalars {
            length += scalar.utf16.count
            if length > Self.maxSearchLength { break }
            capped.append(scalar)
        }
        return String(capped)
    }
}
