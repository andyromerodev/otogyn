import SwiftUI

/// Root of the UI. Leaving `signedIn` removes the tabs, and with them every navigation stack and view model.
struct AppNavigation: View {
    let viewModel: AppRootViewModel
    let makeLoginViewModel: (String?) -> LoginViewModel
    let makeAccountViewModel: (UserSession) -> AccountViewModel

    var body: some View {
        Group {
            switch viewModel.state {
            case .loading:
                LoadingView()
            case let .signedOut(message):
                LoginScreen(viewModel: makeLoginViewModel(message)) {
                    viewModel.onIntent(.signedIn($0))
                }
            case let .signedIn(session):
                tabs(for: session)
                    .id(session.userId)
            case let .failed(message):
                ErrorView(message: message) {
                    viewModel.onIntent(.retry)
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .otoGynTheme()
        .task {
            viewModel.onIntent(.start)
        }
    }

    private func tabs(for session: UserSession) -> some View {
        TabView {
            // Placeholder until tasks 8 and 9.
            NavigationStack {
                Text("Próximamente")
                    .navigationTitle("Pacientes")
            }
            .tabItem { Label("Pacientes", systemImage: "person.2") }

            AccountScreen(viewModel: makeAccountViewModel(session)) {
                viewModel.onIntent(.signedOut)
            }
            .tabItem { Label("Cuenta", systemImage: "person.crop.circle") }
        }
    }
}
