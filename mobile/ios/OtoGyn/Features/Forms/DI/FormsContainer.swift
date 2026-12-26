@MainActor
struct FormsContainer {
    private let listPreEvaluations: ListPreEvaluationFormsUseCase
    private let listPresurgical: ListPresurgicalFormsUseCase
    private let getPresurgical: GetPresurgicalFormUseCase
    private let reviewPresurgical: ReviewPresurgicalFormUseCase
    private let deletePreEvaluation: DeletePreEvaluationFormUseCase
    private let detailUseCases: PreEvaluationDetailViewModel.UseCases

    /// Patient search and detail are the appointments and patients ones, handed in by the app container.
    init(
        apiClient: ApiClient,
        listPatientOptions: ListPatientOptionsUseCase,
        getPatientDetail: GetPatientDetailUseCase
    ) {
        let repository = FormsRepositoryImpl(
            remoteDataSource: FormsRemoteDataSourceImpl(apiClient: apiClient)
        )
        listPreEvaluations = ListPreEvaluationFormsUseCase(repository: repository)
        listPresurgical = ListPresurgicalFormsUseCase(repository: repository)
        getPresurgical = GetPresurgicalFormUseCase(repository: repository)
        reviewPresurgical = ReviewPresurgicalFormUseCase(repository: repository)
        deletePreEvaluation = DeletePreEvaluationFormUseCase(repository: repository)
        detailUseCases = PreEvaluationDetailViewModel.UseCases(
            get: GetPreEvaluationFormUseCase(repository: repository),
            delete: deletePreEvaluation,
            link: LinkPreEvaluationFormUseCase(repository: repository),
            createPatient: CreatePatientFromPreEvaluationUseCase(repository: repository),
            attachment: GetFormAttachmentUseCase(repository: repository),
            patientOptions: { try await listPatientOptions(search: $0) },
            patientName: { try await getPatientDetail(id: $0).fullName }
        )
    }

    func makePreEvaluationListViewModel() -> PreEvaluationListViewModel {
        PreEvaluationListViewModel(listForms: listPreEvaluations, deleteForm: deletePreEvaluation)
    }

    func makePreEvaluationDetailViewModel(formId: String) -> PreEvaluationDetailViewModel {
        PreEvaluationDetailViewModel(formId: formId, useCases: detailUseCases)
    }

    func makePresurgicalListViewModel() -> PresurgicalListViewModel {
        PresurgicalListViewModel(listForms: listPresurgical)
    }

    func makePresurgicalDetailViewModel(formId: String) -> PresurgicalDetailViewModel {
        PresurgicalDetailViewModel(formId: formId, getForm: getPresurgical, reviewForm: reviewPresurgical)
    }
}
