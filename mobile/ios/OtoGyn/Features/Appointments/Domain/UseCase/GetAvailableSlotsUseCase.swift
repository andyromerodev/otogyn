struct GetAvailableSlotsUseCase: Sendable {
    private let repository: AppointmentRepository

    init(repository: AppointmentRepository) {
        self.repository = repository
    }

    func callAsFunction(serviceId: String, date: String, excludeId: String?) async throws -> [Slot] {
        try await repository.availableSlots(serviceId: serviceId, date: date, excludeId: excludeId)
    }
}
