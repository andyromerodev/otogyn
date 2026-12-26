@MainActor
struct FinancesContainer {
    let getSummary: GetFinanceSummaryUseCase
    let getMovements: GetMonthMovementsUseCase
    let registerPayment: RegisterPaymentUseCase
    let updatePayment: UpdatePaymentUseCase
    let deletePayment: DeletePaymentUseCase
    let updateExpense: UpdateExpenseUseCase
    let deleteExpense: DeleteExpenseUseCase
    let listExpenseCategories: ListExpenseCategoriesUseCase
    private let listPatientOptions: ListPatientOptionsUseCase

    /// The patient search is the appointments one, handed in by the app container.
    init(apiClient: ApiClient, listPatientOptions: ListPatientOptionsUseCase) {
        let repository = FinanceRepositoryImpl(
            remoteDataSource: FinanceRemoteDataSourceImpl(apiClient: apiClient)
        )
        getSummary = GetFinanceSummaryUseCase(repository: repository)
        getMovements = GetMonthMovementsUseCase(repository: repository)
        registerPayment = RegisterPaymentUseCase(repository: repository)
        updatePayment = UpdatePaymentUseCase(repository: repository)
        deletePayment = DeletePaymentUseCase(repository: repository)
        updateExpense = UpdateExpenseUseCase(repository: repository)
        deleteExpense = DeleteExpenseUseCase(repository: repository)
        listExpenseCategories = ListExpenseCategoriesUseCase(repository: repository)
        self.listPatientOptions = listPatientOptions
    }

    func makeFinanceOverviewViewModel() -> FinanceOverviewViewModel {
        FinanceOverviewViewModel(getSummary: getSummary, getMovements: getMovements)
    }

    /// Without a payment the form registers a new one.
    func makePaymentFormViewModel(payment: Movement? = nil) -> PaymentFormViewModel {
        PaymentFormViewModel(
            registerPayment: registerPayment,
            listPatientOptions: listPatientOptions,
            editing: payment.map {
                PaymentFormViewModel.Editing(payment: $0, update: updatePayment, delete: deletePayment)
            }
        )
    }

    func makeExpenseFormViewModel(expense: Movement) -> ExpenseFormViewModel {
        ExpenseFormViewModel(
            expense: expense,
            updateExpense: updateExpense,
            deleteExpense: deleteExpense,
            listCategories: listExpenseCategories
        )
    }
}
