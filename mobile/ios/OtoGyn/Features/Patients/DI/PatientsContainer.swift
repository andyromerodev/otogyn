@MainActor
struct PatientsContainer {
    let listPatients: ListPatientsUseCase
    let getPatientDetail: GetPatientDetailUseCase
    let createPatient: CreatePatientUseCase
    let updatePatient: UpdatePatientUseCase

    init(apiClient: ApiClient) {
        let repository = PatientRepositoryImpl(
            remoteDataSource: PatientRemoteDataSourceImpl(apiClient: apiClient)
        )
        listPatients = ListPatientsUseCase(repository: repository)
        getPatientDetail = GetPatientDetailUseCase(repository: repository)
        createPatient = CreatePatientUseCase(repository: repository)
        updatePatient = UpdatePatientUseCase(repository: repository)
    }

    func makePatientListViewModel() -> PatientListViewModel {
        PatientListViewModel(listPatients: listPatients)
    }

    func makePatientDetailViewModel(patientId: String, hasUrgentAppointment: Bool) -> PatientDetailViewModel {
        PatientDetailViewModel(
            patientId: patientId,
            hasUrgentAppointment: hasUrgentAppointment,
            getPatientDetail: getPatientDetail
        )
    }

    func makePatientFormViewModel(patientId: String?) -> PatientFormViewModel {
        PatientFormViewModel(
            patientId: patientId,
            getPatientDetail: getPatientDetail,
            createPatient: createPatient,
            updatePatient: updatePatient
        )
    }
}
