import SwiftUI

@main
struct OtoGynApp: App {
    private let container: AppContainer
    @State private var viewModel: AppRootViewModel

    init() {
        let container = AppContainer(
            baseUrl: Bundle.main.object(forInfoDictionaryKey: "API_BASE_URL") as? String ?? "",
            tokenStorage: KeychainTokenStorage(),
            defaults: .standard
        )
        self.container = container
        _viewModel = State(initialValue: container.makeAppRootViewModel())
    }

    var body: some Scene {
        WindowGroup {
            AppNavigation(
                viewModel: viewModel,
                makeLoginViewModel: { container.auth.makeLoginViewModel(message: $0) },
                makeAccountViewModel: { container.account.makeAccountViewModel(session: $0) },
                formsContainer: container.forms,
                makeFinanceOverviewViewModel: { container.finances.makeFinanceOverviewViewModel() },
                makePaymentFormViewModel: { container.finances.makePaymentFormViewModel(payment: $0) },
                makeExpenseFormViewModel: { container.finances.makeExpenseFormViewModel(expense: $0) },
                makeDashboardViewModel: { container.dashboard.makeDashboardViewModel() },
                makeAppointmentListViewModel: { container.appointments.makeAppointmentListViewModel() },
                makeAppointmentDetailViewModel: {
                    container.appointments.makeAppointmentDetailViewModel(appointmentId: $0)
                },
                makeAppointmentFormViewModel: {
                    container.appointments.makeAppointmentFormViewModel(appointmentId: $0)
                },
                makeCalendarViewModel: { container.calendar.makeCalendarViewModel() },
                makePatientListViewModel: { container.patients.makePatientListViewModel() },
                makePatientDetailViewModel: {
                    container.patients.makePatientDetailViewModel(patientId: $0, hasUrgentAppointment: $1)
                },
                makePatientFormViewModel: { container.patients.makePatientFormViewModel(patientId: $0) }
            )
        }
    }
}
