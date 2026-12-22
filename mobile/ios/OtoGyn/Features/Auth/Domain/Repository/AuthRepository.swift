protocol AuthRepository: Sendable {
    func signIn(email: String, password: String) async throws -> UserSession
    func signOut() async throws
    /// Whether a token is stored, without calling the server.
    func hasStoredSession() -> Bool
    /// `nil` when there is no stored token.
    func currentSession() async throws -> UserSession?
}
