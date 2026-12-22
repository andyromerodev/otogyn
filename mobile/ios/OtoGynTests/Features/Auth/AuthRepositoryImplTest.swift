import Foundation
import Testing

@testable import OtoGyn

struct AuthRepositoryImplTest {
    private let remote = FakeAuthRemoteDataSource()
    private let tokenStorage = FakeTokenStorage()

    private var repository: AuthRepositoryImpl {
        AuthRepositoryImpl(remoteDataSource: remote, tokenStorage: tokenStorage)
    }

    @Test
    func signIn_savesTokenAndReturnsSession() async throws {
        remote.token = "abc.def%3D"
        let tokenStorage = tokenStorage
        remote.onSessionContext = { #expect(tokenStorage.read() == "abc.def%3D") }

        let session = try await repository.signIn(email: "ana@otogyn.test", password: "secret")

        #expect(tokenStorage.read() == "abc.def%3D")
        #expect(session == UserSession(userId: "u1", name: "Ana", email: "ana@otogyn.test", role: .assistant))
        #expect(remote.signInRequests.map(\.email) == ["ana@otogyn.test"])
        #expect(remote.signInRequests.map(\.password) == ["secret"])
        #expect(remote.signInRequests.map(\.rememberMe) == [true])
        #expect(remote.sessionContextCalls == 1)
    }

    @Test
    func signIn_withoutTokenHeader_throwsServer() async {
        for token in [nil, ""] {
            remote.token = token

            await #expect(throws: AppError.server) {
                _ = try await repository.signIn(email: "ana@otogyn.test", password: "secret")
            }
        }

        #expect(tokenStorage.read() == nil)
        #expect(remote.sessionContextCalls == 0)
    }

    @Test
    func signIn_whenSessionContextFails_clearsToken() async {
        remote.sessionContextResult = .failure(AppError.forbidden)

        await #expect(throws: AppError.forbidden) {
            _ = try await repository.signIn(email: "ana@otogyn.test", password: "secret")
        }

        #expect(tokenStorage.read() == nil)
        #expect(tokenStorage.savedTokens == ["t1"])
    }

    @Test
    func signIn_whenCancelledAfterToken_clearsToken() async {
        remote.sessionContextResult = .failure(CancellationError())

        await #expect(throws: CancellationError.self) {
            _ = try await repository.signIn(email: "ana@otogyn.test", password: "secret")
        }

        #expect(tokenStorage.read() == nil)
        #expect(tokenStorage.savedTokens == ["t1"])
    }

    @Test
    func signIn_whenTokenCannotBeSaved_throwsServer() async {
        tokenStorage.saveError = TokenStorageError.saveFailed(-34018)

        await #expect(throws: AppError.server) {
            _ = try await repository.signIn(email: "ana@otogyn.test", password: "secret")
        }

        #expect(remote.sessionContextCalls == 0)
    }

    @Test
    func signOut_clearsToken_evenWhenServerFails() async {
        tokenStorage.stored = "t1"
        remote.signOutError = AppError.server

        await #expect(throws: Never.self) { try await repository.signOut() }

        #expect(remote.signOutCalls == 1)
        #expect(tokenStorage.read() == nil)
    }

    @Test
    func currentSession_withoutToken_returnsNull_withoutCallingServer() async throws {
        let session = try await repository.currentSession()

        #expect(session == nil)
        #expect(remote.sessionContextCalls == 0)
    }

    @Test
    func hasStoredSession_followsTheToken_withoutCallingServer() {
        #expect(!repository.hasStoredSession())
        tokenStorage.stored = "t1"

        #expect(repository.hasStoredSession())
        #expect(remote.sessionContextCalls == 0)
    }

    @Test
    func currentSession_withToken_mapsRole() async throws {
        tokenStorage.stored = "t1"
        remote.sessionContextResult = .success(
            SessionContextDto(userId: "u2", role: "admin_doctor", name: "Eva", email: "eva@otogyn.test")
        )

        let session = try await repository.currentSession()

        #expect(session == UserSession(userId: "u2", name: "Eva", email: "eva@otogyn.test", role: .adminDoctor))
    }

    @Test
    func currentSession_unknownRole_throwsServer() async {
        tokenStorage.stored = "t1"
        remote.sessionContextResult = .success(
            SessionContextDto(userId: "u2", role: "owner", name: "Ana", email: "ana@otogyn.test")
        )

        await #expect(throws: AppError.server) { _ = try await repository.currentSession() }
    }
}

private final class FakeAuthRemoteDataSource: AuthRemoteDataSource, @unchecked Sendable {
    var token: String? = "t1"
    var signOutError: Error?
    var sessionContextResult: Result<SessionContextDto, Error> = .success(
        SessionContextDto(userId: "u1", role: "assistant", name: "Ana", email: "ana@otogyn.test")
    )
    var onSessionContext: () -> Void = {}
    private(set) var signInRequests: [SignInRequestDto] = []
    private(set) var signOutCalls = 0
    private(set) var sessionContextCalls = 0

    func signIn(_ request: SignInRequestDto) async throws -> String? {
        signInRequests.append(request)
        return token
    }

    func signOut() async throws {
        signOutCalls += 1
        if let signOutError { throw signOutError }
    }

    func sessionContext() async throws -> SessionContextDto {
        sessionContextCalls += 1
        onSessionContext()
        return try sessionContextResult.get()
    }
}

private final class FakeTokenStorage: TokenStorage, @unchecked Sendable {
    var stored: String?
    var saveError: Error?
    private(set) var savedTokens: [String] = []

    func read() -> String? { stored }

    func save(_ token: String) throws {
        if let saveError { throw saveError }
        savedTokens.append(token)
        stored = token
    }

    func clear() { stored = nil }

    func clear(ifEquals token: String) -> Bool {
        guard stored == token else { return false }
        stored = nil
        return true
    }
}
