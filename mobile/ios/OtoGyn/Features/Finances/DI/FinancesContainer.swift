@MainActor
struct FinancesContainer {
    let getSummary: GetFinanceSummaryUseCase
    let getMovements: GetMonthMovementsUseCase
    let registerPayment: RegisterPaymentUseCase
    private let listPatientOptions: ListPatientOptionsUseCase

    /// The patient search is the appointments one, handed in by the app container.
    init(apiClient: ApiClient, listPatientOptions: ListPatientOptionsUseCase) {
        let repository = FinanceRepositoryImpl(
            remoteDataSource: FinanceRemoteDataSourceImpl(apiClient: apiClient)
        )
        getSummary = GetFinanceSummaryUseCase(repository: repository)
        getMovements = GetMonthMovementsUseCase(repository: repository)
        registerPayment = RegisterPaymentUseCase(repository: repository)
        self.listPatientOptions = listPatientOptions
    }

    func makeFinanceOverviewViewModel() -> FinanceOverviewViewModel {
        FinanceOverviewViewModel(getSummary: getSummary, getMovements: getMovements)
    }

    func makePaymentFormViewModel() -> PaymentFormViewModel {
        PaymentFormViewModel(registerPayment: registerPayment, listPatientOptions: listPatientOptions)
    }
}
