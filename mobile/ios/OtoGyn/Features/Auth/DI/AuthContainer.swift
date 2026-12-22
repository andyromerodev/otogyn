@MainActor
struct AuthContainer {
    let signIn: SignInUseCase
    let signOut: SignOutUseCase
    let getCurrentSession: GetCurrentSessionUseCase

    init(apiClient: ApiClient, tokenStorage: TokenStorage) {
        let repository = AuthRepositoryImpl(
            remoteDataSource: AuthRemoteDataSourceImpl(apiClient: apiClient),
            tokenStorage: tokenStorage
        )
        signIn = SignInUseCase(repository: repository)
        signOut = SignOutUseCase(repository: repository)
        getCurrentSession = GetCurrentSessionUseCase(repository: repository)
    }

    func makeLoginViewModel() -> LoginViewModel {
        LoginViewModel(signIn: signIn)
    }
}
