import Foundation

struct ListAppointmentsUseCase: Sendable {
    /// The server counts UTF-16 units and answers 400 to a longer search.
    private static let maxSearchLength = 120

    private let repository: AppointmentRepository

    init(repository: AppointmentRepository) {
        self.repository = repository
    }

    func callAsFunction(_ query: AppointmentQuery) async throws -> AppointmentPage {
        try await repository.list(
            query: AppointmentQuery(
                search: normalized(query.search),
                filter: query.filter,
                page: query.page
            )
        )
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
