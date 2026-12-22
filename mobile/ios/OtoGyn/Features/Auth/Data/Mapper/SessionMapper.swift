enum SessionMapper {
    /// An unknown role is a broken contract: it throws instead of guessing permissions.
    static func toDomain(_ dto: SessionContextDto) throws -> UserSession {
        let role: UserRole
        switch dto.role {
        case "admin_doctor": role = .adminDoctor
        case "assistant": role = .assistant
        default: throw AppError.server
        }
        return UserSession(userId: dto.userId, name: dto.name, email: dto.email, role: role)
    }
}
