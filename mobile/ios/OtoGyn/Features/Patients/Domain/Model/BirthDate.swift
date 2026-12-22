/// A calendar day without time or time zone, so it never shifts between devices.
struct BirthDate: Equatable, Sendable {
    let year: Int
    let month: Int
    let day: Int
}
