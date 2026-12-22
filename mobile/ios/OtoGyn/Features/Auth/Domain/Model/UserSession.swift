struct UserSession: Equatable, Sendable {
    let userId: String
    let name: String
    let email: String
    let role: UserRole
}
