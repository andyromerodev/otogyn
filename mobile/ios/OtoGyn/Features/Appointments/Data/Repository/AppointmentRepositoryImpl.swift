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
}
