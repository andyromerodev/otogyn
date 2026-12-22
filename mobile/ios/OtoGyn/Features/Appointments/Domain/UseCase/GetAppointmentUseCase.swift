struct GetAppointmentUseCase: Sendable {
    private let repository: AppointmentRepository

    init(repository: AppointmentRepository) {
        self.repository = repository
    }

    func callAsFunction(id: String) async throws -> AppointmentDetail {
        try await repository.get(id: id)
    }
}
