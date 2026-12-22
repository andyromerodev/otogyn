@testable import OtoGyn

struct AppointmentStatusChange: Equatable {
    let id: String
    let status: AppointmentStatus
}

/// Invented data and recorded calls.
@MainActor
final class FakeAppointmentRepository: AppointmentRepository {
    struct ListCall: Equatable {
        let search: String
        let filter: AppointmentFilter
        let page: Int
    }

    private(set) var listCalls: [ListCall] = []
    private(set) var detailIds: [String] = []
    private(set) var statusChanges: [AppointmentStatusChange] = []
    private(set) var cancelIds: [String] = []

    var onList: (ListCall) async throws -> AppointmentPage = { _ in FakeAppointmentRepository.page([]) }
    var onDetail: (String) async throws -> AppointmentDetail = { FakeAppointmentRepository.detail(id: $0) }
    var onChangeStatus: (String, AppointmentStatus) async throws -> Void = { _, _ in }
    var onCancel: (String) async throws -> Void = { _ in }

    func list(query: AppointmentQuery) async throws -> AppointmentPage {
        let call = ListCall(search: query.search, filter: query.filter, page: query.page)
        listCalls.append(call)
        return try await onList(call)
    }

    func get(id: String) async throws -> AppointmentDetail {
        detailIds.append(id)
        return try await onDetail(id)
    }

    func changeStatus(id: String, status: AppointmentStatus) async throws {
        statusChanges.append(AppointmentStatusChange(id: id, status: status))
        try await onChangeStatus(id, status)
    }

    func cancel(id: String) async throws {
        cancelIds.append(id)
        try await onCancel(id)
    }

    static func appointment(
        id: String = "a1",
        patientName: String = "Paciente Ficticio",
        serviceName: String = "Consulta ORL",
        timeLabel: String = "09:00 - 09:30",
        status: AppointmentStatus = .scheduled,
        statusLabel: String = "Programada",
        isUrgent: Bool = false
    ) -> Appointment {
        Appointment(
            id: id,
            patientId: "p1",
            serviceId: "s1",
            professionalId: nil,
            patientName: patientName,
            serviceName: serviceName,
            startAt: "2026-06-19T14:00:00.000Z",
            endAt: "2026-06-19T14:30:00.000Z",
            timeLabel: timeLabel,
            status: status,
            statusLabel: statusLabel,
            isUrgent: isUrgent,
            reason: nil,
            notes: nil
        )
    }

    static func detail(
        id: String = "a1",
        patientName: String = "Paciente Ficticio",
        serviceName: String = "Consulta ORL",
        timeLabel: String = "09:00 - 09:30",
        status: AppointmentStatus = .scheduled,
        statusLabel: String = "Programada",
        isUrgent: Bool = false,
        agreedPrice: Double? = 120.0,
        reason: String? = "Motivo inventado",
        notes: String? = "Nota inventada"
    ) -> AppointmentDetail {
        AppointmentDetail(
            id: id,
            patientId: "p1",
            serviceId: "s1",
            professionalId: nil,
            patientName: patientName,
            serviceName: serviceName,
            startAt: "2026-06-19T14:00:00.000Z",
            endAt: "2026-06-19T14:30:00.000Z",
            timeLabel: timeLabel,
            status: status,
            statusLabel: statusLabel,
            isUrgent: isUrgent,
            reason: reason,
            notes: notes,
            agreedPrice: agreedPrice
        )
    }

    static func page(
        _ ids: [String],
        page: Int = 1,
        totalPages: Int = 1,
        allTotal: Int? = nil
    ) -> AppointmentPage {
        AppointmentPage(
            items: ids.map { appointment(id: $0) },
            total: ids.count,
            allTotal: allTotal ?? ids.count,
            page: page,
            totalPages: totalPages
        )
    }
}
