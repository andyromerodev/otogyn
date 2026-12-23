/// A service available to schedule.
struct Service: Equatable, Sendable {
    let id: String
    let name: String
    let defaultDurationMinutes: Int
    let price: Double?
    let isActive: Bool
}
