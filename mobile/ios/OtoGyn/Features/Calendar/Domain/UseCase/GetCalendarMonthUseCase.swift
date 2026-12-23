struct GetCalendarMonthUseCase: Sendable {
    private let repository: CalendarRepository

    init(repository: CalendarRepository) {
        self.repository = repository
    }

    func callAsFunction(date: String) async throws -> CalendarMonth {
        try await repository.month(date: date)
    }
}
