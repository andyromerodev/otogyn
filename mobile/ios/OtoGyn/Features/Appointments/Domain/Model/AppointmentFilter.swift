enum AppointmentFilter: CaseIterable, Equatable, Sendable {
    case all
    case today
    case currentWeek
    case lastWeek
    case currentMonth
    case lastMonth
}
