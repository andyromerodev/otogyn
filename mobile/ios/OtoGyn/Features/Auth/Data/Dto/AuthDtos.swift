struct SignInRequestDto: Encodable, Sendable {
    let email: String
    let password: String
    let rememberMe: Bool
}

/// Body of `GET /api/auth/session-context`.
struct SessionContextDto: Decodable, Sendable {
    let userId: String
    let role: String
    let name: String
    let email: String
}
