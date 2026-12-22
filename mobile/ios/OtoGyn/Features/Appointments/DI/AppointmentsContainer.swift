@MainActor
struct AppointmentsContainer {
    let listAppointments: ListAppointmentsUseCase
    let getAppointment: GetAppointmentUseCase
    let changeAppointmentStatus: ChangeAppointmentStatusUseCase
    let cancelAppointment: CancelAppointmentUseCase

    init(apiClient: ApiClient) {
        let repository = AppointmentRepositoryImpl(
            remoteDataSource: AppointmentRemoteDataSourceImpl(apiClient: apiClient)
        )
        listAppointments = ListAppointmentsUseCase(repository: repository)
        getAppointment = GetAppointmentUseCase(repository: repository)
        changeAppointmentStatus = ChangeAppointmentStatusUseCase(repository: repository)
        cancelAppointment = CancelAppointmentUseCase(repository: repository)
    }

    func makeAppointmentListViewModel() -> AppointmentListViewModel {
        AppointmentListViewModel(listAppointments: listAppointments)
    }

    func makeAppointmentDetailViewModel(appointmentId: String) -> AppointmentDetailViewModel {
        AppointmentDetailViewModel(
            appointmentId: appointmentId,
            getAppointment: getAppointment,
            changeStatus: changeAppointmentStatus,
            cancelAppointment: cancelAppointment
        )
    }
}
