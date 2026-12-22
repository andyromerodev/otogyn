protocol AuthRepository: Sendable {
    func signIn(email: String, password: String) async throws -> UserSession
    func signOut() async throws
    /// `nil` when there is no stored token.
    func currentSession() async throws -> UserSession?
}
