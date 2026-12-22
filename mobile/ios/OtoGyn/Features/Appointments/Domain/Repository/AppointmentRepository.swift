protocol AppointmentRepository: Sendable {
    func list(query: AppointmentQuery) async throws -> AppointmentPage
    func get(id: String) async throws -> AppointmentDetail
    func changeStatus(id: String, status: AppointmentStatus) async throws
    func cancel(id: String) async throws
    func listPatients(search: String) async throws -> [PatientOption]
    func listServices(search: String) async throws -> [Service]
    func availableSlots(serviceId: String, date: String, excludeId: String?) async throws -> [Slot]
    func create(_ draft: AppointmentDraft) async throws
    func update(id: String, _ draft: AppointmentDraft) async throws
}
