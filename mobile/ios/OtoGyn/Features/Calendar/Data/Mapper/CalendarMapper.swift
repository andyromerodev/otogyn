enum CalendarMapper {
    static func toDomain(_ dto: CalendarMonthDto) -> CalendarMonth {
        CalendarMonth(
            monthStart: dto.monthStart,
            monthEnd: dto.monthEnd,
            selectedDate: dto.selectedDate,
            days: dto.days.map(toDomain)
        )
    }

    static func toDomain(_ dto: CalendarMonthDayDto) -> CalendarMonthDay {
        CalendarMonthDay(
            date: dto.date,
            dayOfMonth: dto.dayOfMonth,
            isCurrentMonth: dto.isCurrentMonth,
            isToday: dto.isToday,
            hasAppointments: dto.hasAppointments,
            appointmentsCount: dto.appointmentsCount
        )
    }

    static func toDomain(_ dto: CalendarDayDto) -> CalendarDay {
        CalendarDay(
            date: dto.date,
            weekday: dto.weekday,
            isWorkday: dto.isWorkday,
            availabilityWindows: dto.availabilityWindows.map(toDomain),
            appointments: dto.appointments.map(toDomain),
            blockedSlots: dto.blockedSlots.map(toDomain),
            freeSlots: dto.freeSlots.map(toDomain)
        )
    }

    static func toDomain(_ dto: CalendarAvailabilityWindowDto) -> CalendarAvailabilityWindow {
        CalendarAvailabilityWindow(startTime: dto.startTime, endTime: dto.endTime)
    }

    static func toDomain(_ dto: CalendarAppointmentDto) -> CalendarAppointment {
        CalendarAppointment(
            id: dto.id,
            patientName: dto.patientName,
            serviceName: dto.serviceName,
            startAt: dto.startAt,
            endAt: dto.endAt,
            durationMinutes: dto.durationMinutes,
            status: dto.status,
            statusLabel: dto.statusLabel,
            isUrgent: dto.isUrgent
        )
    }

    static func toDomain(_ dto: CalendarBlockedSlotDto) -> CalendarBlockedSlot {
        CalendarBlockedSlot(
            id: dto.id,
            startsAt: dto.startsAt,
            endsAt: dto.endsAt,
            reason: dto.reason
        )
    }

    static func toDomain(_ dto: CalendarFreeSlotDto) -> CalendarFreeSlot {
        CalendarFreeSlot(
            startsAt: dto.startsAt,
            endsAt: dto.endsAt,
            durationMinutes: dto.durationMinutes
        )
    }
}
