@testable import OtoGyn

struct AppointmentStatusChange: Equatable {
    let id: String
    let status: AppointmentStatus
}

struct SlotCall: Equatable {
    let serviceId: String
    let date: String
    let excludeId: String?
}

struct AppointmentUpdate: Equatable {
    let id: String
    let draft: AppointmentDraft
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
    private(set) var patientSearches: [String] = []
    private(set) var serviceSearches: [String] = []
    private(set) var slotCalls: [SlotCall] = []
    private(set) var created: [AppointmentDraft] = []
    private(set) var updated: [AppointmentUpdate] = []

    var onList: (ListCall) async throws -> AppointmentPage = { _ in FakeAppointmentRepository.page([]) }
    var onDetail: (String) async throws -> AppointmentDetail = { FakeAppointmentRepository.detail(id: $0) }
    var onChangeStatus: (String, AppointmentStatus) async throws -> Void = { _, _ in }
    var onCancel: (String) async throws -> Void = { _ in }
    var onListPatients: (String) async throws -> [PatientOption] = { _ in [FakeAppointmentRepository.patientOption()] }
    var onListServices: (String) async throws -> [Service] = { _ in [FakeAppointmentRepository.service()] }
    var onAvailableSlots: (SlotCall) async throws -> [Slot] = { _ in [FakeAppointmentRepository.slot()] }
    var onCreate: (AppointmentDraft) async throws -> Void = { _ in }
    var onUpdate: (String, AppointmentDraft) async throws -> Void = { _, _ in }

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

    func listPatients(search: String) async throws -> [PatientOption] {
        patientSearches.append(search)
        return try await onListPatients(search)
    }

    func listServices(search: String) async throws -> [Service] {
        serviceSearches.append(search)
        return try await onListServices(search)
    }

    func availableSlots(serviceId: String, date: String, excludeId: String?) async throws -> [Slot] {
        let call = SlotCall(serviceId: serviceId, date: date, excludeId: excludeId)
        slotCalls.append(call)
        return try await onAvailableSlots(call)
    }

    func create(_ draft: AppointmentDraft) async throws {
        created.append(draft)
        try await onCreate(draft)
    }

    func update(id: String, _ draft: AppointmentDraft) async throws {
        updated.append(AppointmentUpdate(id: id, draft: draft))
        try await onUpdate(id, draft)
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
        notes: String? = "Nota inventada",
        professionalId: String? = nil,
        startAt: String = "2026-06-19T14:00:00.000Z",
        serviceId: String = "s1"
    ) -> AppointmentDetail {
        AppointmentDetail(
            id: id,
            patientId: "p1",
            serviceId: serviceId,
            professionalId: professionalId,
            patientName: patientName,
            serviceName: serviceName,
            startAt: startAt,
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

    static func patientOption(
        id: String = "p1",
        fullName: String = "Paciente Ficticio"
    ) -> PatientOption {
        PatientOption(id: id, fullName: fullName)
    }

    static func service(
        id: String = "s1",
        name: String = "Consulta ORL",
        defaultDurationMinutes: Int = 30,
        price: Double? = 120.0,
        isActive: Bool = true
    ) -> Service {
        Service(
            id: id,
            name: name,
            defaultDurationMinutes: defaultDurationMinutes,
            price: price,
            isActive: isActive
        )
    }

    static func slot(
        startsAt: String = "2026-06-19T14:00:00.000Z",
        endsAt: String = "2026-06-19T14:30:00.000Z",
        durationMinutes: Int = 30
    ) -> Slot {
        Slot(startsAt: startsAt, endsAt: endsAt, durationMinutes: durationMinutes)
    }
}
