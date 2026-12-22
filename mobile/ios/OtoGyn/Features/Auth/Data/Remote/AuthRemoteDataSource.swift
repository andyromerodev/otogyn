import Foundation

protocol AuthRemoteDataSource: Sendable {
    /// Returns the token of the `set-auth-token` header, or `nil` when the server sent none.
    func signIn(_ request: SignInRequestDto) async throws -> String?
    func signOut() async throws
    func sessionContext() async throws -> SessionContextDto
}

struct AuthRemoteDataSourceImpl: AuthRemoteDataSource {
    private let apiClient: ApiClient

    init(apiClient: ApiClient) {
        self.apiClient = apiClient
    }

    func signIn(_ request: SignInRequestDto) async throws -> String? {
        // Without auth, a wrong password (401) is not treated as an expired session.
        let response = try await apiClient.send(
            ApiRequest(
                method: .post,
                path: "/api/auth/sign-in/email",
                body: try JSONEncoder().encode(request),
                requiresAuth: false
            )
        )
        return response.headers["set-auth-token"]
    }

    func signOut() async throws {
        _ = try await apiClient.send(
            ApiRequest(method: .post, path: "/api/auth/sign-out", body: Data("{}".utf8))
        )
    }

    func sessionContext() async throws -> SessionContextDto {
        let response = try await apiClient.send(ApiRequest(method: .get, path: "/api/auth/session-context"))
        do {
            return try JSONDecoder().decode(SessionContextDto.self, from: response.body)
        } catch {
            throw AppError.server
        }
    }
}
