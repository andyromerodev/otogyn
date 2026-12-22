protocol CalendarRepository: Sendable {
    func month(date: String) async throws -> CalendarMonth
    func day(date: String) async throws -> CalendarDay
}
