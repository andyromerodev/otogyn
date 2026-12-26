@MainActor
final class ExpenseFormViewModel: MviViewModel<ExpenseFormState, ExpenseFormIntent, ExpenseFormEffect> {
    /// The stored expense being changed; without it the form registers a new one.
    struct Editing {
        let expense: Movement
        let update: UpdateExpenseUseCase
        let delete: DeleteExpenseUseCase
    }

    private let registerExpense: RegisterExpenseUseCase
    private let listCategories: ListExpenseCategoriesUseCase
    private let original: ExpenseFormState
    private let editing: Editing?

    private(set) var saveTask: Task<Void, Never>?
    private(set) var categoriesTask: Task<Void, Never>?

    init(
        registerExpense: RegisterExpenseUseCase,
        listCategories: ListExpenseCategoriesUseCase,
        initialDate: String = AppointmentFormatting.todayInLima(),
        editing: Editing? = nil
    ) {
        self.registerExpense = registerExpense
        self.listCategories = listCategories
        self.editing = editing
        let initial = editing.map { Self.prefilled($0.expense) } ?? ExpenseFormState(date: initialDate)
        original = initial
        super.init(initialState: initial)
    }

    var isEditing: Bool {
        editing != nil
    }

    private static func prefilled(_ expense: Movement) -> ExpenseFormState {
        ExpenseFormState(
            description: expense.description,
            categoryId: expense.categoryId,
            categoryName: expense.categoryName ?? "",
            amount: FinanceFormatting.amountText(expense.amount),
            date: FinanceFormatting.limaDay(expense.date),
            notes: expense.notes ?? ""
        )
    }

    var hasUnsavedChanges: Bool {
        state.description != original.description || state.categoryId != original.categoryId
            || state.amount != original.amount || state.date != original.date
            || state.notes != original.notes
    }

    override func onIntent(_ intent: ExpenseFormIntent) {
        // What is being saved is what stays on screen.
        if state.isBusy { return }
        switch intent {
        case let .descriptionChanged(value):
            setState { $0.description = value }
        case let .amountChanged(value):
            setState { $0.amount = value }
        case let .dateSelected(value):
            setState { $0.date = value }
        case let .notesChanged(value):
            setState { $0.notes = value }
        case .categoryPickerOpened:
            loadCategories()
        case .categoryPickerClosed:
            closeCategoryPicker()
        case let .categorySearchChanged(value):
            setState { $0.categorySearch = value }
        case let .categorySelected(category):
            setState {
                $0.categoryId = category.id
                $0.categoryName = category.name
            }
            closeCategoryPicker()
        case .save:
            save()
        case .delete:
            delete()
        }
    }

    private func loadCategories() {
        categoriesTask?.cancel()
        setState {
            $0.isCategoryPickerOpen = true
            $0.categorySearch = ""
            $0.isLoadingCategories = true
            $0.categoriesError = nil
        }
        categoriesTask = Task { [weak self, listCategories] in
            do {
                let categories = try await listCategories()
                guard !Task.isCancelled else { return }
                self?.setState {
                    $0.categories = categories
                    $0.isLoadingCategories = false
                }
            } catch {
                guard !Task.isCancelled else { return }
                self?.setState {
                    $0.categories = []
                    $0.isLoadingCategories = false
                    $0.categoriesError = FinanceErrorMessage.of(error)
                }
            }
        }
    }

    private func closeCategoryPicker() {
        categoriesTask?.cancel()
        setState {
            $0.isCategoryPickerOpen = false
            $0.categorySearch = ""
            $0.categories = []
            $0.isLoadingCategories = false
            $0.categoriesError = nil
        }
    }

    private func save() {
        guard let amount = FinanceFormatting.parseAmount(state.amount) else {
            setState { $0.error = "Ingresa un monto válido." }
            return
        }
        let draft = ExpenseDraft(
            description: state.description,
            // The server rejects an inactive category, so an untouched one is not sent.
            categoryId: editing != nil && state.categoryId == original.categoryId ? nil : state.categoryId,
            amount: amount,
            spentOn: state.date,
            notes: state.notes
        )
        let keepsDate = state.date == original.date
        setState {
            $0.isSaving = true
            $0.error = nil
        }
        saveTask = Task { [weak self, registerExpense, editing] in
            do {
                if let editing {
                    try await editing.update(id: editing.expense.id, draft: draft, keepsDate: keepsDate)
                } else {
                    try await registerExpense(draft)
                }
                guard !Task.isCancelled else { return }
                self?.finish(.saved)
            } catch {
                guard !Task.isCancelled else { return }
                self?.fail(error)
            }
        }
    }

    private func delete() {
        guard let editing else { return }
        setState {
            $0.isDeleting = true
            $0.error = nil
        }
        saveTask = Task { [weak self] in
            do {
                try await editing.delete(id: editing.expense.id)
                guard !Task.isCancelled else { return }
                self?.finish(.deleted)
            } catch {
                guard !Task.isCancelled else { return }
                self?.fail(error)
            }
        }
    }

    private func finish(_ effect: ExpenseFormEffect) {
        setState {
            $0.isSaving = false
            $0.isDeleting = false
        }
        sendEffect(effect)
    }

    private func fail(_ error: Error) {
        setState {
            $0.isSaving = false
            $0.isDeleting = false
            $0.error = FinanceErrorMessage.of(error)
        }
    }
}
