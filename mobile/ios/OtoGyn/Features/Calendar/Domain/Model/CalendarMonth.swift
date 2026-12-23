struct CalendarMonth: Equatable, Sendable {
    let monthStart: String
    let monthEnd: String
    let selectedDate: String
    let days: [CalendarMonthDay]
}

struct CalendarMonthDay: Equatable, Sendable {
    let date: String
    let dayOfMonth: Int
    let isCurrentMonth: Bool
    let isToday: Bool
    let hasAppointments: Bool
    let appointmentsCount: Int
}
