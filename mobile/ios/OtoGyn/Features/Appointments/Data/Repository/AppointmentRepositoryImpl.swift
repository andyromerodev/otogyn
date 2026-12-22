struct AppointmentRepositoryImpl: AppointmentRepository {
    private let remoteDataSource: AppointmentRemoteDataSource

    init(remoteDataSource: AppointmentRemoteDataSource) {
        self.remoteDataSource = remoteDataSource
    }

    func list(query: AppointmentQuery) async throws -> AppointmentPage {
        AppointmentMapper.toDomain(try await remoteDataSource.list(query: query))
    }

    func get(id: String) async throws -> AppointmentDetail {
        AppointmentMapper.toDomain(try await remoteDataSource.detail(id: id))
    }

    func changeStatus(id: String, status: AppointmentStatus) async throws {
        try await remoteDataSource.changeStatus(id: id, status: status)
    }

    func cancel(id: String) async throws {
        try await remoteDataSource.cancel(id: id)
    }

    func listPatients(search: String) async throws -> [PatientOption] {
        try await remoteDataSource.listPatients(search: search).map(AppointmentMapper.toDomain)
    }

    func listServices(search: String) async throws -> [Service] {
        try await remoteDataSource.listServices(search: search).map(AppointmentMapper.toDomain)
    }

    func availableSlots(serviceId: String, date: String, excludeId: String?) async throws -> [Slot] {
        try await remoteDataSource.availableSlots(serviceId: serviceId, date: date, excludeId: excludeId)
            .map(AppointmentMapper.toDomain)
    }

    func create(_ draft: AppointmentDraft) async throws {
        try await remoteDataSource.create(AppointmentMapper.toRequest(draft))
    }

    func update(id: String, _ draft: AppointmentDraft) async throws {
        try await remoteDataSource.update(id: id, AppointmentMapper.toRequest(draft))
    }
}
