import Testing

@testable import OtoGyn

@MainActor
struct ExpenseFormViewModelTest {
    private let repository = FakeFinanceRepository()

    private func makeViewModel() -> ExpenseFormViewModel {
        var expense = FinanceFixtures.expense("e1", "2026-12-01T15:00:00Z")
        expense.categoryId = "c1"
        expense.categoryName = "Local"
        return ExpenseFormViewModel(
            expense: expense,
            updateExpense: UpdateExpenseUseCase(repository: repository),
            deleteExpense: DeleteExpenseUseCase(repository: repository),
            listCategories: ListExpenseCategoriesUseCase(repository: repository)
        )
    }

    @Test
    func startsPrefilledAndClean() {
        let viewModel = makeViewModel()

        #expect(viewModel.state == ExpenseFormState(
            description: "Alquiler", categoryId: "c1", categoryName: "Local", amount: "900.00",
            date: "2026-12-01"
        ))
        #expect(!viewModel.hasUnsavedChanges)
        viewModel.onIntent(.descriptionChanged("Luz"))
        #expect(viewModel.hasUnsavedChanges)
    }

    @Test
    func save_omitsTheUntouchedCategoryAndDate() async {
        let viewModel = makeViewModel()
        viewModel.onIntent(.amountChanged("950,5"))

        viewModel.onIntent(.save)
        #expect(viewModel.state.isBusy)
        viewModel.onIntent(.save)
        await viewModel.saveTask?.value

        #expect(repository.updatedExpenses == [FakeFinanceRepository.ExpenseUpdate(
            id: "e1",
            draft: ExpenseDraft(
                description: "Alquiler", categoryId: nil, amount: 950.5, spentOn: "2026-12-01", notes: nil
            ),
            keepsDate: true
        )])
        #expect(viewModel.consumeEffects() == [.saved])
    }

    @Test
    func save_sendsAChangedCategoryAndDate() async {
        let viewModel = makeViewModel()
        viewModel.onIntent(.categorySelected(ExpenseCategory(id: "c2", name: "Servicios")))
        viewModel.onIntent(.dateSelected("2026-12-04"))

        viewModel.onIntent(.save)
        await viewModel.saveTask?.value

        #expect(repository.updatedExpenses.first?.draft.categoryId == "c2")
        #expect(repository.updatedExpenses.first?.keepsDate == false)
    }

    @Test
    func save_withAnUnreadableAmount_doesNotCall() {
        let viewModel = makeViewModel()
        viewModel.onIntent(.amountChanged("abc"))

        viewModel.onIntent(.save)

        #expect(viewModel.state.error == "Ingresa un monto válido.")
        #expect(repository.updatedExpenses.isEmpty)
    }

    @Test
    func categoryPicker_loadsFiltersAndSelects() async {
        repository.categoriesResult = .success([
            ExpenseCategory(id: "c1", name: "Local"), ExpenseCategory(id: "c2", name: "Útiles"),
        ])
        let viewModel = makeViewModel()

        viewModel.onIntent(.categoryPickerOpened)
        await viewModel.categoriesTask?.value
        #expect(viewModel.state.visibleCategories.map(\.id) == ["c1", "c2"])
        viewModel.onIntent(.categorySearchChanged("util"))
        #expect(viewModel.state.visibleCategories.map(\.id) == ["c2"])
        viewModel.onIntent(.categorySelected(ExpenseCategory(id: "c2", name: "Útiles")))

        #expect(!viewModel.state.isCategoryPickerOpen)
        #expect(viewModel.state.categoryName == "Útiles")
    }

    @Test
    func categoryPicker_showsTheError() async {
        repository.categoriesResult = .failure(AppError.network)
        let viewModel = makeViewModel()

        viewModel.onIntent(.categoryPickerOpened)
        await viewModel.categoriesTask?.value

        #expect(viewModel.state.categoriesError == "Sin conexión. Revisa tu internet e inténtalo de nuevo.")
        #expect(!viewModel.state.isLoadingCategories)
    }

    @Test
    func delete_removesAndEmitsDeleted() async {
        let viewModel = makeViewModel()

        viewModel.onIntent(.delete)
        viewModel.onIntent(.delete)
        await viewModel.saveTask?.value

        #expect(repository.deletedExpenses == ["e1"])
        #expect(viewModel.consumeEffects() == [.deleted])
    }

    @Test
    func failure_keepsTheFormWithTheServerMessage() async {
        repository.changeError = AppError.validation("Categoría inactiva")
        let viewModel = makeViewModel()

        viewModel.onIntent(.save)
        await viewModel.saveTask?.value

        #expect(viewModel.state.error == "Categoría inactiva")
        #expect(!viewModel.state.isBusy)
        #expect(viewModel.consumeEffects().isEmpty)
    }
}
