import SwiftUI

/// Root of the UI. Leaving `signedIn` removes the tabs, and with them every navigation stack and view model.
struct AppNavigation: View {
    let viewModel: AppRootViewModel
    let makeLoginViewModel: (String?) -> LoginViewModel
    let makeAccountViewModel: (UserSession) -> AccountViewModel
    let formsContainer: FormsContainer
    let makeFinanceOverviewViewModel: () -> FinanceOverviewViewModel
    let makePaymentFormViewModel: (Movement?) -> PaymentFormViewModel
    let makeExpenseFormViewModel: (Movement?) -> ExpenseFormViewModel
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
                    formsContainer: formsContainer,
                    makeFinanceOverviewViewModel: makeFinanceOverviewViewModel,
                    makePaymentFormViewModel: makePaymentFormViewModel,
                    makeExpenseFormViewModel: makeExpenseFormViewModel,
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

private enum AppTab: Hashable, CaseIterable {
    case dashboard
    case appointments
    case calendar
    case patients
    case account

    var title: String {
        switch self {
        case .dashboard: "Inicio"
        case .appointments: "Citas"
        case .calendar: "Calendario"
        case .patients: "Pacientes"
        case .account: "Cuenta"
        }
    }

    var icon: String {
        switch self {
        case .dashboard: "house"
        case .appointments: "list.bullet"
        case .calendar: "calendar"
        case .patients: "person.2"
        case .account: "person.crop.circle"
        }
    }

    var selectedIcon: String {
        switch self {
        case .dashboard: "house.fill"
        case .appointments: "list.bullet"
        case .calendar: "calendar"
        case .patients: "person.2.fill"
        case .account: "person.crop.circle.fill"
        }
    }
}

/// Routes pushed from Inicio stay owned by app navigation, so dashboard never imports appointments.
private enum AppAppointmentRoute: Hashable {
    case detail(id: String)
}

private enum AppAccountRoute: Hashable {
    case finances
    case forms
}

private struct SignedInTabs: View {
    @Environment(\.scenePhase) private var scenePhase
    let session: UserSession
    let makeAccountViewModel: (UserSession) -> AccountViewModel
    let formsContainer: FormsContainer
    let makeFinanceOverviewViewModel: () -> FinanceOverviewViewModel
    let makePaymentFormViewModel: (Movement?) -> PaymentFormViewModel
    let makeExpenseFormViewModel: (Movement?) -> ExpenseFormViewModel
    let makeAppointmentDetailViewModel: (String) -> AppointmentDetailViewModel
    let makeAppointmentFormViewModel: (String?) -> AppointmentFormViewModel
    let makePatientListViewModel: () -> PatientListViewModel
    let makePatientDetailViewModel: (String, Bool) -> PatientDetailViewModel
    let makePatientFormViewModel: (String?) -> PatientFormViewModel
    let onSignedOut: () -> Void

    @State private var selectedTab: AppTab = .dashboard
    @State private var dashboardViewModel: DashboardViewModel
    @State private var appointmentListViewModel: AppointmentListViewModel
    @State private var patientListViewModel: PatientListViewModel
    @State private var calendarViewModel: CalendarViewModel
    @State private var dashboardPath: [AppAppointmentRoute] = []
    @State private var calendarPath: [AppAppointmentRoute] = []
    @State private var accountPath: [AppAccountRoute] = []
    @State private var isCreatingAppointment = false
    @State private var isKeyboardShown = false

    init(
        session: UserSession,
        makeAccountViewModel: @escaping (UserSession) -> AccountViewModel,
        formsContainer: FormsContainer,
        makeFinanceOverviewViewModel: @escaping () -> FinanceOverviewViewModel,
        makePaymentFormViewModel: @escaping (Movement?) -> PaymentFormViewModel,
        makeExpenseFormViewModel: @escaping (Movement?) -> ExpenseFormViewModel,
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
        self.formsContainer = formsContainer
        self.makeFinanceOverviewViewModel = makeFinanceOverviewViewModel
        self.makePaymentFormViewModel = makePaymentFormViewModel
        self.makeExpenseFormViewModel = makeExpenseFormViewModel
        self.makeAppointmentDetailViewModel = makeAppointmentDetailViewModel
        self.makeAppointmentFormViewModel = makeAppointmentFormViewModel
        self.makePatientListViewModel = makePatientListViewModel
        self.makePatientDetailViewModel = makePatientDetailViewModel
        self.makePatientFormViewModel = makePatientFormViewModel
        self.onSignedOut = onSignedOut
        _dashboardViewModel = State(initialValue: makeDashboardViewModel())
        _appointmentListViewModel = State(initialValue: makeAppointmentListViewModel())
        _patientListViewModel = State(initialValue: makePatientListViewModel())
        _calendarViewModel = State(initialValue: makeCalendarViewModel())
    }

    var body: some View {
        // The bar sits below the tabs: a safeAreaInset on a TabView does not reach their content.
        VStack(spacing: 0) {
            tabs
            // The keyboard takes the bar's place, instead of pushing the bar above itself.
            if !isKeyboardShown {
                AppTabBar(selection: $selectedTab)
            }
        }
        .onReceive(NotificationCenter.default.publisher(for: UIResponder.keyboardWillShowNotification)) { _ in
            isKeyboardShown = true
        }
        .onReceive(NotificationCenter.default.publisher(for: UIResponder.keyboardWillHideNotification)) { _ in
            isKeyboardShown = false
        }
        .fullScreenCover(isPresented: $isCreatingAppointment) {
            AppointmentFormScreen(viewModel: makeAppointmentFormViewModel(nil)) {
                appointmentChanged()
            }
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

    private var tabs: some View {
        TabView(selection: $selectedTab) {
            NavigationStack(path: $dashboardPath) {
                DashboardScreen(
                    viewModel: dashboardViewModel,
                    onOpenDetail: { id in
                        // A second quick tap does not stack another detail.
                        guard dashboardPath.isEmpty else { return }
                        dashboardPath.append(.detail(id: id))
                    },
                    onOpenAll: { selectedTab = .appointments },
                    onOpenCreate: { isCreatingAppointment = true }
                )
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
            .toolbar(.hidden, for: .tabBar)
            .tabItem { Label("Inicio", systemImage: "house") }
            .tag(AppTab.dashboard)

            AppointmentListScreen(
                viewModel: appointmentListViewModel,
                makeDetailViewModel: makeAppointmentDetailViewModel,
                makeFormViewModel: makeAppointmentFormViewModel,
                onAppointmentChanged: appointmentChanged
            )
            .toolbar(.hidden, for: .tabBar)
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
            .toolbar(.hidden, for: .tabBar)
            .tabItem { Label("Calendario", systemImage: "calendar") }
            .tag(AppTab.calendar)

            PatientListScreen(
                viewModel: patientListViewModel,
                makeDetailViewModel: makePatientDetailViewModel,
                makeFormViewModel: makePatientFormViewModel
            )
            .toolbar(.hidden, for: .tabBar)
            .tabItem { Label("Pacientes", systemImage: "person.2") }
            .tag(AppTab.patients)

            NavigationStack(path: $accountPath) {
                AccountScreen(
                    viewModel: makeAccountViewModel(session),
                    onOpenFinances: {
                        // A second quick tap does not stack another screen.
                        guard accountPath.isEmpty else { return }
                        accountPath.append(.finances)
                    },
                    onOpenForms: {
                        guard accountPath.isEmpty else { return }
                        accountPath.append(.forms)
                    },
                    onSignedOut: onSignedOut
                )
                .navigationDestination(for: AppAccountRoute.self) { route in
                    switch route {
                    case .finances:
                        FinanceOverviewScreen(
                            viewModel: makeFinanceOverviewViewModel(),
                            makePaymentFormViewModel: makePaymentFormViewModel,
                            makeExpenseFormViewModel: makeExpenseFormViewModel
                        )
                    case .forms:
                        FormsScreen(
                            container: formsContainer,
                            patientDestination: patientDetail,
                            onPatientCreated: { patientListViewModel.onIntent(.refresh) }
                        )
                    }
                }
            }
            .toolbar(.hidden, for: .tabBar)
            .tabItem { Label("Cuenta", systemImage: "person.crop.circle") }
            .tag(AppTab.account)
        }
    }

    /// Forms link to patients without importing that feature.
    private func patientDetail(id: String) -> AnyView {
        AnyView(
            PatientDetailScreen(
                viewModel: makePatientDetailViewModel(id, false),
                makeFormViewModel: { makePatientFormViewModel(id) },
                onSaved: {}
            )
        )
    }

    /// One signal feeds every screen that shows appointments, without any feature importing another.
    private func appointmentChanged() {
        dashboardViewModel.onIntent(.appointmentChanged)
        appointmentListViewModel.onIntent(.appointmentChanged)
        calendarViewModel.onIntent(.appointmentChanged)
    }
}

private struct AppTabBar: View {
    @Binding var selection: AppTab

    var body: some View {
        HStack(spacing: 0) {
            ForEach(AppTab.allCases, id: \.self) { tab in
                let isSelected = selection == tab
                Button {
                    selection = tab
                } label: {
                    VStack(spacing: 4) {
                        ZStack {
                            if isSelected {
                                Capsule()
                                    .fill(OtoGynTheme.primary)
                                    .frame(width: 60, height: 32)
                            }
                            Image(systemName: isSelected ? tab.selectedIcon : tab.icon)
                                .font(.system(size: 18, weight: .semibold))
                                .foregroundStyle(isSelected ? Color.white : OtoGynTheme.textSecondary)
                                .frame(width: 60, height: 32)
                        }
                        Text(tab.title)
                            .font(.caption.weight(isSelected ? .bold : .medium))
                            .foregroundStyle(isSelected ? OtoGynTheme.primary : OtoGynTheme.textSecondary)
                            .lineLimit(1)
                            .minimumScaleFactor(0.75)
                    }
                    .frame(maxWidth: .infinity, minHeight: 50)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(tab.title)
                .accessibilityAddTraits(isSelected ? [.isButton, .isSelected] : .isButton)
            }
        }
        .dynamicTypeSize(.xSmall ... .large)
        .padding(.top, 6)
        .padding(.bottom, 2)
        .background(OtoGynTheme.tonalSurface.ignoresSafeArea(edges: .bottom))
    }
}
