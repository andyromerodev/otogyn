@testable import OtoGyn

/// Invented data and recorded calls.
@MainActor
final class FakeCalendarRepository: CalendarRepository {
    private(set) var monthCalls: [String] = []
    private(set) var dayCalls: [String] = []

    var onMonth: (String) async throws -> CalendarMonth = {
        FakeCalendarRepository.month(selectedDate: $0)
    }
    var onDay: (String) async throws -> CalendarDay = {
        FakeCalendarRepository.day(date: $0)
    }

    func month(date: String) async throws -> CalendarMonth {
        monthCalls.append(date)
        return try await onMonth(date)
    }

    func day(date: String) async throws -> CalendarDay {
        dayCalls.append(date)
        return try await onDay(date)
    }

    static func monthDay(
        date: String = "2026-06-19",
        dayOfMonth: Int? = nil,
        isCurrentMonth: Bool = true,
        isToday: Bool = false,
        hasAppointments: Bool = false,
        appointmentsCount: Int = 0
    ) -> CalendarMonthDay {
        CalendarMonthDay(
            date: date,
            dayOfMonth: dayOfMonth ?? Int(date.suffix(2)) ?? 19,
            isCurrentMonth: isCurrentMonth,
            isToday: isToday,
            hasAppointments: hasAppointments,
            appointmentsCount: appointmentsCount
        )
    }

    static func month(
        selectedDate: String = "2026-06-19",
        days: [CalendarMonthDay]? = nil
    ) -> CalendarMonth {
        let monthPrefix = String(selectedDate.prefix(7))
        return CalendarMonth(
            monthStart: "\(monthPrefix)-01",
            monthEnd: "\(monthPrefix)-30",
            selectedDate: selectedDate,
            days: days ?? [monthDay(date: selectedDate, isToday: true)]
        )
    }

    static func appointment(
        id: String = "a1",
        patientName: String = "Paciente Ficticio",
        serviceName: String = "Consulta ORL",
        startAt: String = "2026-06-12T15:30:00.000Z",
        endAt: String = "2026-06-12T16:00:00.000Z",
        durationMinutes: Int = 30,
        status: String = "scheduled",
        statusLabel: String = "Programada",
        isUrgent: Bool = false
    ) -> CalendarAppointment {
        CalendarAppointment(
            id: id,
            patientName: patientName,
            serviceName: serviceName,
            startAt: startAt,
            endAt: endAt,
            durationMinutes: durationMinutes,
            status: status,
            statusLabel: statusLabel,
            isUrgent: isUrgent
        )
    }

    static func blockedSlot(
        id: String = "b1",
        startsAt: String = "2026-06-12T17:00:00.000Z",
        endsAt: String = "2026-06-12T17:30:00.000Z",
        reason: String? = "Reunión inventada"
    ) -> CalendarBlockedSlot {
        CalendarBlockedSlot(id: id, startsAt: startsAt, endsAt: endsAt, reason: reason)
    }

    static func day(
        date: String = "2026-06-19",
        weekday: Int = 5,
        isWorkday: Bool = true,
        availabilityWindows: [CalendarAvailabilityWindow] = [
            CalendarAvailabilityWindow(startTime: "09:00", endTime: "13:00"),
        ],
        appointments: [CalendarAppointment] = [],
        blockedSlots: [CalendarBlockedSlot] = [],
        freeSlots: [CalendarFreeSlot] = []
    ) -> CalendarDay {
        CalendarDay(
            date: date,
            weekday: weekday,
            isWorkday: isWorkday,
            availabilityWindows: availabilityWindows,
            appointments: appointments,
            blockedSlots: blockedSlots,
            freeSlots: freeSlots
        )
    }
}
