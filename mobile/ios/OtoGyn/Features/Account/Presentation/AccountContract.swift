struct AccountState: Equatable {
    let session: UserSession
    var isSigningOut = false

    /// The finances API answers 403 to anyone else.
    var showsFinances: Bool {
        session.role == .adminDoctor
    }

    /// Both roles may read the forms.
    var showsForms: Bool {
        switch session.role {
        case .adminDoctor, .assistant: true
        }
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
    case openForms
}

enum AccountEffect: Equatable {
    case signedOut
    case openFinances
    case openForms
}
