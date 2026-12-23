struct CalendarRepositoryImpl: CalendarRepository {
    private let remoteDataSource: CalendarRemoteDataSource

    init(remoteDataSource: CalendarRemoteDataSource) {
        self.remoteDataSource = remoteDataSource
    }

    func month(date: String) async throws -> CalendarMonth {
        CalendarMapper.toDomain(try await remoteDataSource.month(date: date))
    }

    func day(date: String) async throws -> CalendarDay {
        CalendarMapper.toDomain(try await remoteDataSource.day(date: date))
    }
}
