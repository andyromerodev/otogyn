@MainActor
struct FinancesContainer {
    let getSummary: GetFinanceSummaryUseCase
    let getMovements: GetMonthMovementsUseCase
    let registerPayment: RegisterPaymentUseCase
    let updatePayment: UpdatePaymentUseCase
    let deletePayment: DeletePaymentUseCase
    let registerExpense: RegisterExpenseUseCase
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
        registerExpense = RegisterExpenseUseCase(repository: repository)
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

    /// Without an expense the form registers a new one.
    func makeExpenseFormViewModel(expense: Movement? = nil) -> ExpenseFormViewModel {
        ExpenseFormViewModel(
            registerExpense: registerExpense,
            listCategories: listExpenseCategories,
            editing: expense.map {
                ExpenseFormViewModel.Editing(expense: $0, update: updateExpense, delete: deleteExpense)
            }
        )
    }
}
