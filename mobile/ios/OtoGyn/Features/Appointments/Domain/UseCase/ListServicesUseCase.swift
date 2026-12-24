import Foundation

struct ListServicesUseCase: Sendable {
    /// The server counts UTF-16 units and answers 400 to a longer search.
    private static let maxSearchLength = 120

    private let repository: AppointmentRepository

    init(repository: AppointmentRepository) {
        self.repository = repository
    }

    /// Only active services can be scheduled, so inactive ones are not offered by default.
    /// Pass `includeInactive: true` to read inactive prices (e.g. for an appointment's current service).
    func callAsFunction(search: String, includeInactive: Bool = false) async throws -> [Service] {
        let services = try await repository.listServices(search: normalized(search))
        return includeInactive ? services : services.filter(\.isActive)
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
