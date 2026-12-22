struct PatientRepositoryImpl: PatientRepository {
    private let remoteDataSource: PatientRemoteDataSource

    init(remoteDataSource: PatientRemoteDataSource) {
        self.remoteDataSource = remoteDataSource
    }

    func list(search: String, filter: PatientFilter, page: Int) async throws -> PatientPage {
        try PatientMapper.toDomain(
            try await remoteDataSource.list(search: search, filter: filter, page: page)
        )
    }

    func detail(id: String) async throws -> Patient {
        try PatientMapper.toDomain(try await remoteDataSource.detail(id: id))
    }

    func create(_ input: PatientInput) async throws -> Patient {
        try PatientMapper.toDomain(
            try await remoteDataSource.create(PatientMapper.toRequest(input))
        )
    }

    func update(id: String, _ input: PatientInput) async throws -> Patient {
        try PatientMapper.toDomain(
            try await remoteDataSource.update(id: id, PatientMapper.toRequest(input))
        )
    }
}
