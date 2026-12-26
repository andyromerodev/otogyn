struct FormsRepositoryImpl: FormsRepository {
    private let remoteDataSource: FormsRemoteDataSource

    init(remoteDataSource: FormsRemoteDataSource) {
        self.remoteDataSource = remoteDataSource
    }

    func preEvaluations(search: String, filter: FormsFilter, page: Int) async throws -> FormsPage<PreEvaluationForm> {
        try FormsMapper.toDomain(
            try await remoteDataSource.preEvaluations(search: search, filter: FormsMapper.wire(filter), page: page),
            FormsMapper.toDomain
        )
    }

    func preEvaluation(id: String) async throws -> PreEvaluationForm {
        try FormsMapper.toDomain(try await remoteDataSource.preEvaluation(id: id))
    }

    func deletePreEvaluation(id: String) async throws {
        try await remoteDataSource.deletePreEvaluation(id: id)
    }

    func linkPreEvaluation(id: String, patientId: String) async throws -> PreEvaluationForm {
        try FormsMapper.toDomain(
            try await remoteDataSource.linkPreEvaluation(id: id, LinkPreEvaluationRequestDto(patientId: patientId))
        )
    }

    func createPatient(fromPreEvaluation id: String) async throws -> PreEvaluationPatientCreation {
        try FormsMapper.toDomain(try await remoteDataSource.createPatient(fromPreEvaluation: id))
    }

    func attachment(formId: String, key: String) async throws -> FormAttachment {
        FormsMapper.toDomain(try await remoteDataSource.attachment(formId: formId, key: key))
    }

    func presurgicalForms(search: String, filter: FormsFilter, page: Int) async throws -> FormsPage<PresurgicalForm> {
        try FormsMapper.toDomain(
            try await remoteDataSource.presurgicalForms(search: search, filter: FormsMapper.wire(filter), page: page),
            FormsMapper.toDomain
        )
    }

    func presurgicalForm(id: String) async throws -> PresurgicalForm {
        try FormsMapper.toDomain(try await remoteDataSource.presurgicalForm(id: id))
    }

    func reviewPresurgicalForm(id: String) async throws {
        try await remoteDataSource.reviewPresurgicalForm(id: id)
    }
}
