struct CalendarDay: Equatable, Sendable {
    let date: String
    let weekday: Int
    let isWorkday: Bool
    let availabilityWindows: [CalendarAvailabilityWindow]
    let appointments: [CalendarAppointment]
    let blockedSlots: [CalendarBlockedSlot]
    let freeSlots: [CalendarFreeSlot]
}

struct CalendarAvailabilityWindow: Equatable, Sendable {
    let startTime: String
    let endTime: String
}

/// `status` travels as the API sends it; the UI shows `statusLabel`.
struct CalendarAppointment: Equatable, Identifiable, Sendable {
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

struct CalendarBlockedSlot: Equatable, Identifiable, Sendable {
    let id: String
    let startsAt: String
    let endsAt: String
    let reason: String?
}

struct CalendarFreeSlot: Equatable, Sendable {
    let startsAt: String
    let endsAt: String
    let durationMinutes: Int
}
