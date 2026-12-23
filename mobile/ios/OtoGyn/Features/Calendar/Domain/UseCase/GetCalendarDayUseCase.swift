struct GetCalendarDayUseCase: Sendable {
    private let repository: CalendarRepository

    init(repository: CalendarRepository) {
        self.repository = repository
    }

    func callAsFunction(date: String) async throws -> CalendarDay {
        try await repository.day(date: date)
    }
}
