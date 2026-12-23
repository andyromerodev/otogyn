enum AppRootState: Equatable {
    case loading
    case signedOut(message: String?)
    case signedIn(UserSession)
    case failed(message: String)
}

enum AppRootIntent {
    case start
    case retry
    case signedIn(UserSession)
    case signedOut
}
