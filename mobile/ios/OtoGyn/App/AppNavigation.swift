import SwiftUI

/// Root of the UI. Leaving `signedIn` removes the tabs, and with them every navigation stack and view model.
struct AppNavigation: View {
    let viewModel: AppRootViewModel
    let makeLoginViewModel: (String?) -> LoginViewModel
    let makeAccountViewModel: (UserSession) -> AccountViewModel
    let makeDashboardViewModel: () -> DashboardViewModel
    let makeAppointmentListViewModel: () -> AppointmentListViewModel
    let makeAppointmentDetailViewModel: (String) -> AppointmentDetailViewModel
    let makeAppointmentFormViewModel: (String?) -> AppointmentFormViewModel
    let makeCalendarViewModel: () -> CalendarViewModel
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
                SignedInTabs(
                    session: session,
                    makeAccountViewModel: makeAccountViewModel,
                    makeDashboardViewModel: makeDashboardViewModel,
                    makeAppointmentListViewModel: makeAppointmentListViewModel,
                    makeAppointmentDetailViewModel: makeAppointmentDetailViewModel,
                    makeAppointmentFormViewModel: makeAppointmentFormViewModel,
                    makeCalendarViewModel: makeCalendarViewModel,
                    makePatientListViewModel: makePatientListViewModel,
                    makePatientDetailViewModel: makePatientDetailViewModel,
                    makePatientFormViewModel: makePatientFormViewModel,
                    onSignedOut: { viewModel.onIntent(.signedOut) }
                )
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
}

private enum AppTab: Hashable {
    case dashboard
    case appointments
    case calendar
    case patients
    case account
}

/// Routes pushed from Inicio stay owned by app navigation, so dashboard never imports appointments.
private enum AppAppointmentRoute: Hashable {
    case detail(id: String)
}

private struct SignedInTabs: View {
    @Environment(\.scenePhase) private var scenePhase
    let session: UserSession
    let makeAccountViewModel: (UserSession) -> AccountViewModel
    let makeAppointmentDetailViewModel: (String) -> AppointmentDetailViewModel
    let makeAppointmentFormViewModel: (String?) -> AppointmentFormViewModel
    let makePatientListViewModel: () -> PatientListViewModel
    let makePatientDetailViewModel: (String, Bool) -> PatientDetailViewModel
    let makePatientFormViewModel: (String?) -> PatientFormViewModel
    let onSignedOut: () -> Void

    @State private var selectedTab: AppTab = .dashboard
    @State private var dashboardViewModel: DashboardViewModel
    @State private var appointmentListViewModel: AppointmentListViewModel
    @State private var calendarViewModel: CalendarViewModel
    @State private var dashboardPath: [AppAppointmentRoute] = []
    @State private var calendarPath: [AppAppointmentRoute] = []

    init(
        session: UserSession,
        makeAccountViewModel: @escaping (UserSession) -> AccountViewModel,
        makeDashboardViewModel: @escaping () -> DashboardViewModel,
        makeAppointmentListViewModel: @escaping () -> AppointmentListViewModel,
        makeAppointmentDetailViewModel: @escaping (String) -> AppointmentDetailViewModel,
        makeAppointmentFormViewModel: @escaping (String?) -> AppointmentFormViewModel,
        makeCalendarViewModel: @escaping () -> CalendarViewModel,
        makePatientListViewModel: @escaping () -> PatientListViewModel,
        makePatientDetailViewModel: @escaping (String, Bool) -> PatientDetailViewModel,
        makePatientFormViewModel: @escaping (String?) -> PatientFormViewModel,
        onSignedOut: @escaping () -> Void
    ) {
        self.session = session
        self.makeAccountViewModel = makeAccountViewModel
        self.makeAppointmentDetailViewModel = makeAppointmentDetailViewModel
        self.makeAppointmentFormViewModel = makeAppointmentFormViewModel
        self.makePatientListViewModel = makePatientListViewModel
        self.makePatientDetailViewModel = makePatientDetailViewModel
        self.makePatientFormViewModel = makePatientFormViewModel
        self.onSignedOut = onSignedOut
        _dashboardViewModel = State(initialValue: makeDashboardViewModel())
        _appointmentListViewModel = State(initialValue: makeAppointmentListViewModel())
        _calendarViewModel = State(initialValue: makeCalendarViewModel())
    }

    var body: some View {
        TabView(selection: $selectedTab) {
            NavigationStack(path: $dashboardPath) {
                DashboardScreen(viewModel: dashboardViewModel) { id in
                    // A second quick tap does not stack another detail.
                    guard dashboardPath.isEmpty else { return }
                    dashboardPath.append(.detail(id: id))
                }
                .navigationDestination(for: AppAppointmentRoute.self) { route in
                    switch route {
                    case let .detail(id):
                        AppointmentDetailScreen(
                            viewModel: makeAppointmentDetailViewModel(id),
                            makeFormViewModel: { makeAppointmentFormViewModel(id) },
                            onAppointmentChanged: appointmentChanged
                        )
                    }
                }
            }
            .tabItem { Label("Inicio", systemImage: "house") }
            .tag(AppTab.dashboard)

            AppointmentListScreen(
                viewModel: appointmentListViewModel,
                makeDetailViewModel: makeAppointmentDetailViewModel,
                makeFormViewModel: makeAppointmentFormViewModel,
                onAppointmentChanged: appointmentChanged
            )
            .tabItem { Label("Citas", systemImage: "list.bullet") }
            .tag(AppTab.appointments)

            NavigationStack(path: $calendarPath) {
                CalendarScreen(viewModel: calendarViewModel) { id in
                    // A second quick tap does not stack another detail.
                    guard calendarPath.isEmpty else { return }
                    calendarPath.append(.detail(id: id))
                }
                .navigationDestination(for: AppAppointmentRoute.self) { route in
                    switch route {
                    case let .detail(id):
                        AppointmentDetailScreen(
                            viewModel: makeAppointmentDetailViewModel(id),
                            makeFormViewModel: { makeAppointmentFormViewModel(id) },
                            onAppointmentChanged: appointmentChanged
                        )
                    }
                }
            }
            .tabItem { Label("Calendario", systemImage: "calendar") }
            .tag(AppTab.calendar)

            PatientListScreen(
                viewModel: makePatientListViewModel(),
                makeDetailViewModel: makePatientDetailViewModel,
                makeFormViewModel: makePatientFormViewModel
            )
            .tabItem { Label("Pacientes", systemImage: "person.2") }
            .tag(AppTab.patients)

            AccountScreen(viewModel: makeAccountViewModel(session)) {
                onSignedOut()
            }
            .tabItem { Label("Cuenta", systemImage: "person.crop.circle") }
            .tag(AppTab.account)
        }
        .onChange(of: selectedTab) { _, tab in
            switch tab {
            case .dashboard:
                dashboardViewModel.onIntent(.tabShown)
            case .calendar:
                calendarViewModel.onIntent(.tabShown)
            case .appointments, .patients, .account:
                break
            }
        }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active {
                dashboardViewModel.onIntent(.foregrounded)
                calendarViewModel.onIntent(.foregrounded)
            }
        }
    }

    /// One signal feeds every screen that shows appointments, without any feature importing another.
    private func appointmentChanged() {
        dashboardViewModel.onIntent(.appointmentChanged)
        appointmentListViewModel.onIntent(.appointmentChanged)
        calendarViewModel.onIntent(.appointmentChanged)
    }
}
