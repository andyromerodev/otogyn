import Foundation
import Testing

@testable import OtoGyn

struct AppointmentMapperTest {
    @Test
    func unknownStatusDoesNotCrash() throws {
        let dto = try decodeItem(status: "teleported", statusLabel: "Estado raro")

        let appointment = AppointmentMapper.toDomain(dto)

        #expect(appointment.status == .unknown)
        #expect(appointment.statusLabel == "Estado raro")
    }

    @Test
    func mapsEveryKnownStatus() throws {
        let statuses: [(String, AppointmentStatus)] = [
            ("scheduled", .scheduled),
            ("confirmed", .confirmed),
            ("checked_in", .checkedIn),
            ("in_progress", .inProgress),
            ("completed", .completed),
            ("cancelled", .cancelled),
            ("no_show", .noShow),
        ]

        for (wire, expected) in statuses {
            let dto = try decodeItem(status: wire)
            #expect(AppointmentMapper.toDomain(dto).status == expected, "\(wire)")
        }
    }

    @Test
    func mapsPage() throws {
        let json = """
        {"items":[\(itemJson(id: "a1")),\(itemJson(id: "a2", isUrgent: true))],
        "total":21,"allTotal":30,"page":2,"pageSize":20,"totalPages":2}
        """
        let dto = try JSONDecoder().decode(AppointmentPageDto.self, from: Data(json.utf8))

        let page = AppointmentMapper.toDomain(dto)

        #expect(
            page == AppointmentPage(
                items: [
                    mappedAppointment(id: "a1"),
                    mappedAppointment(id: "a2", isUrgent: true),
                ],
                total: 21,
                allTotal: 30,
                page: 2,
                totalPages: 2
            )
        )
    }

    @Test
    func mapsDetail() throws {
        let json = """
        {"id":"a1","patientId":"p1","serviceId":"s1","professionalId":"d1",
        "patientName":"Paciente Ficticio","serviceName":"Consulta ORL",
        "startAt":"2026-06-19T15:30:00.000Z","endAt":"2026-06-19T16:00:00.000Z",
        "timeLabel":"10:30 - 11:00","status":"confirmed","statusLabel":"Confirmada",
        "isUrgent":true,"reason":"Motivo inventado","notes":"Nota inventada",
        "agreedPrice":150.5,"linkedPayment":null}
        """
        let dto = try JSONDecoder().decode(AppointmentDetailDto.self, from: Data(json.utf8))

        let detail = AppointmentMapper.toDomain(dto)

        #expect(
            detail == AppointmentDetail(
                id: "a1",
                patientId: "p1",
                serviceId: "s1",
                professionalId: "d1",
                patientName: "Paciente Ficticio",
                serviceName: "Consulta ORL",
                startAt: "2026-06-19T15:30:00.000Z",
                endAt: "2026-06-19T16:00:00.000Z",
                timeLabel: "10:30 - 11:00",
                status: .confirmed,
                statusLabel: "Confirmada",
                isUrgent: true,
                reason: "Motivo inventado",
                notes: "Nota inventada",
                agreedPrice: 150.5
            )
        )
    }

    @Test
    func mapsDetailWithNullPriceAndUnknownStatus() throws {
        let json = """
        {"id":"a1","patientId":"p1","serviceId":"s1","professionalId":null,
        "patientName":"Paciente Ficticio","serviceName":"Consulta ORL",
        "startAt":"2026-06-19T15:30:00.000Z","endAt":"2026-06-19T16:00:00.000Z",
        "timeLabel":"10:30 - 11:00","status":"new_status","statusLabel":"Nuevo",
        "isUrgent":false,"reason":null,"notes":null,"agreedPrice":null,"linkedPayment":null}
        """
        let dto = try JSONDecoder().decode(AppointmentDetailDto.self, from: Data(json.utf8))

        let detail = AppointmentMapper.toDomain(dto)

        #expect(detail.status == .unknown)
        #expect(detail.statusLabel == "Nuevo")
        #expect(detail.agreedPrice == nil)
        #expect(detail.professionalId == nil)
    }

    @Test
    func mapsPatientOptions() throws {
        let json = #"[{"id":"p1","fullName":"Paciente Ficticio","phone":"900000000"}]"#
        let options = try JSONDecoder().decode([PatientOptionDto].self, from: Data(json.utf8))
            .map(AppointmentMapper.toDomain)

        #expect(options == [PatientOption(id: "p1", fullName: "Paciente Ficticio")])
    }

    @Test
    func mapsServices() throws {
        let json = """
        [{"id":"s1","name":"Consulta ORL","defaultDurationMinutes":30,"price":120.5,"isActive":true},
        {"id":"s2","name":"Control","defaultDurationMinutes":45,"price":null,"isActive":false}]
        """
        let services = try JSONDecoder().decode([ServiceDto].self, from: Data(json.utf8))
            .map(AppointmentMapper.toDomain)

        #expect(services == [
            Service(
                id: "s1", name: "Consulta ORL", defaultDurationMinutes: 30,
                price: 120.5, isActive: true
            ),
            Service(
                id: "s2", name: "Control", defaultDurationMinutes: 45,
                price: nil, isActive: false
            ),
        ])
    }

    @Test
    func mapsSlots() throws {
        let json = """
        [{"startsAt":"2026-06-19T15:30:00.000Z","endsAt":"2026-06-19T16:00:00.000Z","durationMinutes":30}]
        """
        let slots = try JSONDecoder().decode([SlotDto].self, from: Data(json.utf8))
            .map(AppointmentMapper.toDomain)

        #expect(slots == [
            Slot(
                startsAt: "2026-06-19T15:30:00.000Z",
                endsAt: "2026-06-19T16:00:00.000Z",
                durationMinutes: 30
            ),
        ])
    }

    @Test
    func mapsDraftToRequest() {
        let request = AppointmentMapper.toRequest(
            AppointmentDraft(
                patientId: "p1",
                serviceId: "s1",
                agreedPrice: nil,
                professionalId: "d1",
                startAt: "2026-06-19T09:00",
                isUrgent: true,
                reason: nil,
                notes: "Nota inventada"
            )
        )

        #expect(
            request == AppointmentRequestDto(
                patientId: "p1",
                serviceId: "s1",
                agreedPrice: nil,
                professionalId: "d1",
                startAt: "2026-06-19T09:00",
                isUrgent: true,
                reason: nil,
                notes: "Nota inventada"
            )
        )
    }

    private func mappedAppointment(id: String, isUrgent: Bool = false) -> Appointment {
        Appointment(
            id: id,
            patientId: "p1",
            serviceId: "s1",
            professionalId: nil,
            patientName: "Paciente Ficticio",
            serviceName: "Consulta ORL",
            startAt: "2026-06-19T15:30:00.000Z",
            endAt: "2026-06-19T16:00:00.000Z",
            timeLabel: "10:30 - 11:00",
            status: .scheduled,
            statusLabel: "Programada",
            isUrgent: isUrgent,
            reason: nil,
            notes: nil
        )
    }

    private func decodeItem(
        status: String = "scheduled",
        statusLabel: String = "Programada"
    ) throws -> AppointmentDto {
        try JSONDecoder().decode(
            AppointmentDto.self,
            from: Data(itemJson(status: status, statusLabel: statusLabel).utf8)
        )
    }

    private func itemJson(
        id: String = "a1",
        status: String = "scheduled",
        statusLabel: String = "Programada",
        isUrgent: Bool = false
    ) -> String {
        """
        {"id":"\(id)","patientId":"p1","serviceId":"s1","professionalId":null,
        "patientName":"Paciente Ficticio","serviceName":"Consulta ORL",
        "startAt":"2026-06-19T15:30:00.000Z","endAt":"2026-06-19T16:00:00.000Z",
        "timeLabel":"10:30 - 11:00","status":"\(status)","statusLabel":"\(statusLabel)",
        "isUrgent":\(isUrgent),"reason":null,"notes":null,"paymentStatus":"pending","linkedPayment":null}
        """
    }
}
