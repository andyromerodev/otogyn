@MainActor
struct AuthContainer {
    let signIn: SignInUseCase
    let signOut: SignOutUseCase
    let getCurrentSession: GetCurrentSessionUseCase
    let hasStoredSession: HasStoredSessionUseCase

    init(apiClient: ApiClient, tokenStorage: TokenStorage) {
        let repository = AuthRepositoryImpl(
            remoteDataSource: AuthRemoteDataSourceImpl(apiClient: apiClient),
            tokenStorage: tokenStorage
        )
        signIn = SignInUseCase(repository: repository)
        signOut = SignOutUseCase(repository: repository)
        getCurrentSession = GetCurrentSessionUseCase(repository: repository)
        hasStoredSession = HasStoredSessionUseCase(repository: repository)
    }

    func makeLoginViewModel(message: String? = nil) -> LoginViewModel {
        LoginViewModel(signIn: signIn, message: message)
    }
}
