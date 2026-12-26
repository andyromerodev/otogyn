struct AccountState: Equatable {
    let session: UserSession
    var isSigningOut = false

    /// The finances API answers 403 to anyone else.
    var showsFinances: Bool {
        session.role == .adminDoctor
    }

    var roleName: String {
        switch session.role {
        case .adminDoctor: "Doctora administradora"
        case .assistant: "Asistente"
        }
    }
}

enum AccountIntent {
    case signOut
    case openFinances
}

enum AccountEffect: Equatable {
    case signedOut
    case openFinances
}
