struct AuthRepositoryImpl: AuthRepository {
    private let remoteDataSource: AuthRemoteDataSource
    private let tokenStorage: TokenStorage

    init(remoteDataSource: AuthRemoteDataSource, tokenStorage: TokenStorage) {
        self.remoteDataSource = remoteDataSource
        self.tokenStorage = tokenStorage
    }

    func signIn(email: String, password: String) async throws -> UserSession {
        let request = SignInRequestDto(email: email, password: password, rememberMe: true)
        guard let token = try await remoteDataSource.signIn(request), !token.isEmpty else {
            throw AppError.server
        }
        do {
            try tokenStorage.save(token)
        } catch {
            throw AppError.server
        }
        do {
            return try await session()
        } catch {
            _ = tokenStorage.clear(ifEquals: token)
            throw error
        }
    }

    func signOut() async throws {
        defer { tokenStorage.clear() }
        do {
            try await remoteDataSource.signOut()
        } catch is AppError {
            // Signing out on this device does not depend on the server.
        }
    }

    func hasStoredSession() -> Bool {
        tokenStorage.read() != nil
    }

    func currentSession() async throws -> UserSession? {
        guard hasStoredSession() else { return nil }
        return try await session()
    }

    private func session() async throws -> UserSession {
        try SessionMapper.toDomain(try await remoteDataSource.sessionContext())
    }
}
