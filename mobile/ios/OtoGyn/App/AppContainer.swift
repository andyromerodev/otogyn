import Foundation

/// Composition root: the only place that builds the shared instances.
@MainActor
final class AppContainer {
    let sessionManager = SessionManager()
    let auth: AuthContainer
    let account: AccountContainer
    let dashboard: DashboardContainer
    let appointments: AppointmentsContainer
    let calendar: CalendarContainer
    let patients: PatientsContainer
    let finances: FinancesContainer
    let forms: FormsContainer

    init(
        baseUrl: String,
        tokenStorage: TokenStorage,
        defaults: UserDefaults,
        configuration: URLSessionConfiguration = ApiClient.defaultConfiguration()
    ) {
        // Before anything reads the token.
        FirstLaunchTokenCleanup.run(defaults: defaults, tokenStorage: tokenStorage)
        let sessionManager = sessionManager
        let apiClient = ApiClient(
            baseUrl: baseUrl,
            tokenStorage: tokenStorage,
            onSessionExpired: { sessionManager.notifyExpired() },
            configuration: configuration
        )
        auth = AuthContainer(apiClient: apiClient, tokenStorage: tokenStorage)
        account = AccountContainer(signOut: auth.signOut)
        dashboard = DashboardContainer(apiClient: apiClient)
        appointments = AppointmentsContainer(apiClient: apiClient)
        calendar = CalendarContainer(apiClient: apiClient)
        patients = PatientsContainer(apiClient: apiClient)
        finances = FinancesContainer(apiClient: apiClient, listPatientOptions: appointments.listPatientOptions)
        forms = FormsContainer(
            apiClient: apiClient,
            listPatientOptions: appointments.listPatientOptions,
            getPatientDetail: patients.getPatientDetail
        )
    }

    func makeAppRootViewModel() -> AppRootViewModel {
        AppRootViewModel(
            getCurrentSession: auth.getCurrentSession,
            signOut: auth.signOut,
            hasStoredSession: auth.hasStoredSession,
            sessionManager: sessionManager
        )
    }
}
