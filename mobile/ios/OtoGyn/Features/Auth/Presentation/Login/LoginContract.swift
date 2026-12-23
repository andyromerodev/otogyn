struct LoginState: Equatable {
    var email: String = ""
    var password: String = ""
    var isLoading: Bool = false
    var error: String? = nil

    var canSubmit: Bool {
        !isLoading && !password.isEmpty && !email.allSatisfy(\.isWhitespace)
    }
}

enum LoginIntent {
    case emailChanged(String)
    case passwordChanged(String)
    case submit
}

enum LoginEffect: Equatable {
    case signedIn(UserSession)
}
