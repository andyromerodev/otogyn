/// An available start time returned by the API.
struct Slot: Equatable, Sendable {
    let startsAt: String
    let endsAt: String
    let durationMinutes: Int
}
