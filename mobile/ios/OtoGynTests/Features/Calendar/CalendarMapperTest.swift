import Foundation
import Testing

@testable import OtoGyn

struct CalendarMapperTest {
    @Test
    func mapsMonth() throws {
        let json = """
        {"monthStart":"2026-06-01","monthEnd":"2026-06-30","selectedDate":"2026-06-12",
        "days":[{"date":"2026-06-01","dayOfMonth":1,"isCurrentMonth":true,"isToday":false,
        "hasAppointments":false,"appointmentsCount":0},
        {"date":"2026-06-12","dayOfMonth":12,"isCurrentMonth":true,"isToday":true,
        "hasAppointments":true,"appointmentsCount":2}]}
        """
        let dto = try JSONDecoder().decode(CalendarMonthDto.self, from: Data(json.utf8))

        let month = CalendarMapper.toDomain(dto)

        #expect(
            month == CalendarMonth(
                monthStart: "2026-06-01",
                monthEnd: "2026-06-30",
                selectedDate: "2026-06-12",
                days: [
                    CalendarMonthDay(
                        date: "2026-06-01",
                        dayOfMonth: 1,
                        isCurrentMonth: true,
                        isToday: false,
                        hasAppointments: false,
                        appointmentsCount: 0
                    ),
                    CalendarMonthDay(
                        date: "2026-06-12",
                        dayOfMonth: 12,
                        isCurrentMonth: true,
                        isToday: true,
                        hasAppointments: true,
                        appointmentsCount: 2
                    ),
                ]
            )
        )
    }

    @Test
    func mapsDay() throws {
        let json = """
        {"date":"2026-06-12","weekday":5,"isWorkday":true,
        "availabilityWindows":[{"startTime":"09:00","endTime":"13:00"}],
        "appointments":[{"id":"a1","patientName":"Paciente Ficticio",
        "serviceName":"Consulta ORL","startAt":"2026-06-12T15:30:00.000Z",
        "endAt":"2026-06-12T16:00:00.000Z","durationMinutes":30,
        "status":"confirmed","statusLabel":"Confirmada","isUrgent":true}],
        "blockedSlots":[{"id":"b1","startsAt":"2026-06-12T17:00:00.000Z",
        "endsAt":"2026-06-12T17:30:00.000Z","reason":"Reunión inventada"}],
        "freeSlots":[{"startsAt":"2026-06-12T18:00:00.000Z",
        "endsAt":"2026-06-12T18:30:00.000Z","durationMinutes":30}]}
        """
        let dto = try JSONDecoder().decode(CalendarDayDto.self, from: Data(json.utf8))

        let day = CalendarMapper.toDomain(dto)

        #expect(
            day == CalendarDay(
                date: "2026-06-12",
                weekday: 5,
                isWorkday: true,
                availabilityWindows: [CalendarAvailabilityWindow(startTime: "09:00", endTime: "13:00")],
                appointments: [
                    CalendarAppointment(
                        id: "a1",
                        patientName: "Paciente Ficticio",
                        serviceName: "Consulta ORL",
                        startAt: "2026-06-12T15:30:00.000Z",
                        endAt: "2026-06-12T16:00:00.000Z",
                        durationMinutes: 30,
                        status: "confirmed",
                        statusLabel: "Confirmada",
                        isUrgent: true
                    ),
                ],
                blockedSlots: [
                    CalendarBlockedSlot(
                        id: "b1",
                        startsAt: "2026-06-12T17:00:00.000Z",
                        endsAt: "2026-06-12T17:30:00.000Z",
                        reason: "Reunión inventada"
                    ),
                ],
                freeSlots: [
                    CalendarFreeSlot(
                        startsAt: "2026-06-12T18:00:00.000Z",
                        endsAt: "2026-06-12T18:30:00.000Z",
                        durationMinutes: 30
                    ),
                ]
            )
        )
    }

    @Test
    func mapsDayWithNullBlockedReason() throws {
        let json = """
        {"date":"2026-06-12","weekday":5,"isWorkday":false,
        "availabilityWindows":[],"appointments":[],
        "blockedSlots":[{"id":"b1","startsAt":"2026-06-12T17:00:00.000Z",
        "endsAt":"2026-06-12T17:30:00.000Z","reason":null}],
        "freeSlots":[]}
        """
        let dto = try JSONDecoder().decode(CalendarDayDto.self, from: Data(json.utf8))

        let day = CalendarMapper.toDomain(dto)

        #expect(day.isWorkday == false)
        #expect(day.blockedSlots.first?.reason == nil)
    }
}
