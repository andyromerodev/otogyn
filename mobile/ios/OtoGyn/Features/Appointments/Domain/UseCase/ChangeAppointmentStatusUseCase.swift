struct ChangeAppointmentStatusUseCase: Sendable {
    private let repository: AppointmentRepository

    init(repository: AppointmentRepository) {
        self.repository = repository
    }

    func callAsFunction(id: String, status: AppointmentStatus) async throws {
        try await repository.changeStatus(id: id, status: status)
    }
}
