@MainActor
struct CalendarContainer {
    let getCalendarMonth: GetCalendarMonthUseCase
    let getCalendarDay: GetCalendarDayUseCase

    init(apiClient: ApiClient) {
        let repository = CalendarRepositoryImpl(
            remoteDataSource: CalendarRemoteDataSourceImpl(apiClient: apiClient)
        )
        getCalendarMonth = GetCalendarMonthUseCase(repository: repository)
        getCalendarDay = GetCalendarDayUseCase(repository: repository)
    }

    func makeCalendarViewModel() -> CalendarViewModel {
        CalendarViewModel(
            getCalendarMonth: getCalendarMonth,
            getCalendarDay: getCalendarDay
        )
    }
}
