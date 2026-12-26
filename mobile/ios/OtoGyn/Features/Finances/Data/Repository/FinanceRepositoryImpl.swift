struct FinanceRepositoryImpl: FinanceRepository {
    private let remoteDataSource: FinanceRemoteDataSource

    init(remoteDataSource: FinanceRemoteDataSource) {
        self.remoteDataSource = remoteDataSource
    }

    func summary() async throws -> FinanceSummary {
        FinanceMapper.toDomain(try await remoteDataSource.summary())
    }

    func payments(from: String, to: String) async throws -> [Movement] {
        try await everyPage { page in
            let result = try await remoteDataSource.payments(from: from, to: to, page: page)
            return (try result.items.map(FinanceMapper.toDomain), result.totalPages)
        }
    }

    func expenses(from: String, to: String) async throws -> [Movement] {
        try await everyPage { page in
            let result = try await remoteDataSource.expenses(from: from, to: to, page: page)
            return (try result.items.map(FinanceMapper.toDomain), result.totalPages)
        }
    }

    func register(_ draft: PaymentDraft) async throws {
        try await remoteDataSource.createPayment(FinanceMapper.toRequest(draft))
    }

    private func everyPage(
        _ load: (Int) async throws -> (items: [Movement], totalPages: Int)
    ) async throws -> [Movement] {
        var movements: [Movement] = []
        var page = 1
        while true {
            let result = try await load(page)
            movements += result.items
            // An empty page ends it too, so a wrong total cannot loop forever.
            if page >= result.totalPages || result.items.isEmpty { return movements }
            page += 1
        }
    }
}
