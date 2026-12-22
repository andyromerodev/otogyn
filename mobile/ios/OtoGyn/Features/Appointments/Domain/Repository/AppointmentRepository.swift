protocol AppointmentRepository: Sendable {
    func list(query: AppointmentQuery) async throws -> AppointmentPage
    func get(id: String) async throws -> AppointmentDetail
    func changeStatus(id: String, status: AppointmentStatus) async throws
    func cancel(id: String) async throws
}
