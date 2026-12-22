import SwiftUI

@main
struct OtoGynApp: App {
    private let auth: AuthContainer
    @State private var session: UserSession?

    init() {
        let tokenStorage = KeychainTokenStorage()
        let apiClient = ApiClient(
            baseUrl: Bundle.main.object(forInfoDictionaryKey: "API_BASE_URL") as? String ?? "",
            tokenStorage: tokenStorage,
            onSessionExpired: {}
        )
        auth = AuthContainer(apiClient: apiClient, tokenStorage: tokenStorage)
    }

    var body: some Scene {
        WindowGroup {
            // Placeholder: startup, navigation and session expiry belong to task 6.
            Group {
                if let session {
                    Text("Sesión iniciada: \(session.name)")
                } else {
                    LoginScreen(viewModel: auth.makeLoginViewModel()) { session = $0 }
                }
            }
            .otoGynTheme()
        }
    }
}
