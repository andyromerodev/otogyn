import SwiftUI

/// Root of the UI. Leaving `signedIn` removes the tabs, and with them every navigation stack and view model.
struct AppNavigation: View {
    let viewModel: AppRootViewModel
    let makeLoginViewModel: (String?) -> LoginViewModel
    let makeAccountViewModel: (UserSession) -> AccountViewModel
    let makeDashboardViewModel: () -> DashboardViewModel
    let makePatientListViewModel: () -> PatientListViewModel
    let makePatientDetailViewModel: (String, Bool) -> PatientDetailViewModel
    let makePatientFormViewModel: (String?) -> PatientFormViewModel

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
            DashboardScreen(viewModel: makeDashboardViewModel()) { _ in
                // Appointment detail arrives in Task 14.
            }
            .tabItem { Label("Inicio", systemImage: "house") }

            PatientListScreen(
                viewModel: makePatientListViewModel(),
                makeDetailViewModel: makePatientDetailViewModel,
                makeFormViewModel: makePatientFormViewModel
            )
                .tabItem { Label("Pacientes", systemImage: "person.2") }

            AccountScreen(viewModel: makeAccountViewModel(session)) {
                viewModel.onIntent(.signedOut)
            }
            .tabItem { Label("Cuenta", systemImage: "person.crop.circle") }
        }
    }
}
