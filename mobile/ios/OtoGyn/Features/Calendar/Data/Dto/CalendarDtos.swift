/// Response of `GET /api/calendar/month`.
struct CalendarMonthDto: Decodable, Sendable {
    let monthStart: String
    let monthEnd: String
    let selectedDate: String
    let days: [CalendarMonthDayDto]
}

struct CalendarMonthDayDto: Decodable, Sendable {
    let date: String
    let dayOfMonth: Int
    let isCurrentMonth: Bool
    let isToday: Bool
    let hasAppointments: Bool
    let appointmentsCount: Int
}

/// Response of `GET /api/calendar/day`.
struct CalendarDayDto: Decodable, Sendable {
    let date: String
    let weekday: Int
    let isWorkday: Bool
    let availabilityWindows: [CalendarAvailabilityWindowDto]
    let appointments: [CalendarAppointmentDto]
    let blockedSlots: [CalendarBlockedSlotDto]
    let freeSlots: [CalendarFreeSlotDto]
}

struct CalendarAvailabilityWindowDto: Decodable, Sendable {
    let startTime: String
    let endTime: String
}

struct CalendarAppointmentDto: Decodable, Sendable {
    let id: String
    let patientName: String
    let serviceName: String
    let startAt: String
    let endAt: String
    let durationMinutes: Int
    let status: String
    let statusLabel: String
    let isUrgent: Bool
}

struct CalendarBlockedSlotDto: Decodable, Sendable {
    let id: String
    let startsAt: String
    let endsAt: String
    let reason: String?
}

struct CalendarFreeSlotDto: Decodable, Sendable {
    let startsAt: String
    let endsAt: String
    let durationMinutes: Int
}
