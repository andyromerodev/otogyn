struct CancelAppointmentUseCase: Sendable {
    private let repository: AppointmentRepository

    init(repository: AppointmentRepository) {
        self.repository = repository
    }

    func callAsFunction(id: String) async throws {
        try await repository.cancel(id: id)
    }
}
