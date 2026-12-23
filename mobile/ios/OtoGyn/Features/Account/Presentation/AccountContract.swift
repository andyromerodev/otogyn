struct AccountState: Equatable {
    let session: UserSession
    var isSigningOut = false

    var roleName: String {
        switch session.role {
        case .adminDoctor: "Doctora administradora"
        case .assistant: "Asistente"
        }
    }
}

enum AccountIntent {
    case signOut
}

enum AccountEffect: Equatable {
    case signedOut
}
