@MainActor
struct AppointmentsContainer {
    let listAppointments: ListAppointmentsUseCase
    let getAppointment: GetAppointmentUseCase
    let changeAppointmentStatus: ChangeAppointmentStatusUseCase
    let cancelAppointment: CancelAppointmentUseCase
    let listPatientOptions: ListPatientOptionsUseCase
    let listServices: ListServicesUseCase
    let getAvailableSlots: GetAvailableSlotsUseCase
    let saveAppointment: SaveAppointmentUseCase

    init(apiClient: ApiClient) {
        let repository = AppointmentRepositoryImpl(
            remoteDataSource: AppointmentRemoteDataSourceImpl(apiClient: apiClient)
        )
        listAppointments = ListAppointmentsUseCase(repository: repository)
        getAppointment = GetAppointmentUseCase(repository: repository)
        changeAppointmentStatus = ChangeAppointmentStatusUseCase(repository: repository)
        cancelAppointment = CancelAppointmentUseCase(repository: repository)
        listPatientOptions = ListPatientOptionsUseCase(repository: repository)
        listServices = ListServicesUseCase(repository: repository)
        getAvailableSlots = GetAvailableSlotsUseCase(repository: repository)
        saveAppointment = SaveAppointmentUseCase(repository: repository)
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

    /// A nil `appointmentId` creates an appointment.
    func makeAppointmentFormViewModel(appointmentId: String?) -> AppointmentFormViewModel {
        AppointmentFormViewModel(
            appointmentId: appointmentId,
            getAppointment: getAppointment,
            saveAppointment: saveAppointment,
            listPatientOptions: listPatientOptions,
            listServices: listServices,
            getAvailableSlots: getAvailableSlots
        )
    }
}
