/// Search, filter and paging shared by both Formularios lists. Subclasses map their intents to these.
@MainActor
class FormsListViewModel<Item: Equatable & Sendable & Identifiable, Intent, Effect>:
    MviViewModel<FormsListState<Item>, Intent, Effect> where Item.ID == String {
    typealias Sleep = @Sendable (Duration) async throws -> Void
    typealias Load = @Sendable (String, FormsFilter, Int) async throws -> FormsPage<Item>

    /// What the list on screen answers.
    private struct LoadedList {
        let search: String
        let filter: FormsFilter
        let page: Int
        let totalPages: Int
    }

    private let loadPage: Load
    private let loadErrorMessage: String
    let sleep: Sleep
    private var loaded: LoadedList?
    private(set) var loadTask: Task<Void, Never>?

    init(loadErrorMessage: String, sleep: @escaping Sleep, loadPage: @escaping Load) {
        self.loadErrorMessage = loadErrorMessage
        self.sleep = sleep
        self.loadPage = loadPage
        super.init(initialState: FormsListState())
    }

    private var isBusy: Bool {
        state.isLoading || state.isLoadingMore
    }

    /// First load and retry only: with forms on screen it does nothing.
    func load() {
        guard !isBusy, state.items.isEmpty, loaded == nil || state.error != nil else { return }
        loadFirstPage()
    }

    func refresh() {
        loadFirstPage(showSkeleton: false)
    }

    /// After a change the old rows are stale, so they go away before the reload.
    func reload() {
        loaded = nil
        setState {
            $0.items = []
            $0.canLoadMore = false
        }
        loadFirstPage()
    }

    func search(_ search: String) {
        guard search != state.search else { return }
        setState {
            $0.search = search
            $0.canLoadMore = false
        }
        loadFirstPage(after: .milliseconds(300))
    }

    func select(_ filter: FormsFilter) {
        guard filter != state.filter else { return }
        setState {
            $0.filter = filter
            $0.canLoadMore = false
        }
        loadFirstPage()
    }

    func loadMore() {
        guard state.canLoadMore, !isBusy, let loaded else { return }
        setState {
            $0.isLoadingMore = true
            $0.error = nil
        }
        fetch(page: loaded.page + 1)
    }

    private func loadFirstPage(after delay: Duration? = nil, showSkeleton: Bool = true) {
        setState {
            $0.isLoading = true
            $0.isLoadingMore = false
            $0.showSkeleton = showSkeleton
            $0.error = nil
        }
        fetch(page: 1, after: delay)
    }

    /// Cancels the previous load. The view model is not retained while waiting.
    private func fetch(page: Int, after delay: Duration? = nil) {
        loadTask?.cancel()
        let search = state.search
        let filter = state.filter
        loadTask = Task { [weak self, loadPage, sleep] in
            do {
                if let delay {
                    try await sleep(delay)
                }
                let result = try await loadPage(search, filter, page)
                // A newer load owns the state now.
                guard !Task.isCancelled else { return }
                self?.show(result, for: LoadedList(
                    search: search, filter: filter, page: page, totalPages: result.totalPages
                ))
            } catch {
                guard !Task.isCancelled else { return }
                self?.fail(error, search: search, filter: filter)
            }
        }
    }

    private func show(_ result: FormsPage<Item>, for list: LoadedList) {
        loaded = list
        let kept = list.page == 1 ? [] : state.items
        var ids = Set(kept.map(\.id))
        let added = result.items.filter { ids.insert($0.id).inserted }
        setState {
            $0.items = kept + added
            $0.allTotal = result.allTotal
        }
        // A page with nothing new would leave the spinner on screen with nobody to ask for the next one.
        if list.page > 1, added.isEmpty, list.page < list.totalPages {
            fetch(page: list.page + 1)
            return
        }
        setState {
            $0.canLoadMore = list.page < list.totalPages
            $0.isLoading = false
            $0.isLoadingMore = false
            $0.showSkeleton = false
        }
    }

    /// The list stays only if it answers the same search and filter that just failed.
    private func fail(_ error: Error, search: String, filter: FormsFilter) {
        let kept = loaded.flatMap { $0.search == search && $0.filter == filter ? $0 : nil }
        loaded = kept
        let message = FormsFormatting.message(for: error, fallback: loadErrorMessage)
        setState {
            if let kept {
                $0.canLoadMore = kept.page < kept.totalPages
            } else {
                $0.items = []
                $0.canLoadMore = false
            }
            $0.isLoading = false
            $0.isLoadingMore = false
            $0.showSkeleton = false
            $0.error = message
        }
    }
}

@MainActor
final class PreEvaluationListViewModel:
    FormsListViewModel<PreEvaluationForm, PreEvaluationListIntent, PreEvaluationListEffect> {
    private let deleteForm: DeletePreEvaluationFormUseCase
    private(set) var deleteTask: Task<Void, Never>?

    init(
        listForms: ListPreEvaluationFormsUseCase,
        deleteForm: DeletePreEvaluationFormUseCase,
        sleep: @escaping Sleep = { try await Task.sleep(for: $0) }
    ) {
        self.deleteForm = deleteForm
        super.init(
            loadErrorMessage: "No se pudo cargar la lista de formularios de pre-evaluacion.",
            sleep: sleep
        ) { search, filter, page in
            try await listForms(search: search, filter: filter, page: page)
        }
    }

    override func onIntent(_ intent: PreEvaluationListIntent) {
        switch intent {
        case .load: load()
        case .refresh: refresh()
        case let .searchChanged(value): search(value)
        case let .filterSelected(filter): select(filter)
        case .loadMore: loadMore()
        case .formsChanged: reload()
        case let .formClicked(id):
            guard !state.isDeleting else { return }
            sendEffect(.openDetail(id))
        case let .deleteClicked(form):
            guard !state.isDeleting else { return }
            setState {
                $0.pendingDelete = form
                $0.actionError = nil
                $0.notice = nil
            }
        case .deleteDismissed:
            guard !state.isDeleting else { return }
            setState { $0.pendingDelete = nil }
        case .deleteConfirmed:
            confirmDelete()
        }
    }

    private func confirmDelete() {
        guard let form = state.pendingDelete, !state.isDeleting else { return }
        setState {
            $0.isDeleting = true
            $0.actionError = nil
            $0.notice = nil
        }
        deleteTask = Task { [weak self, deleteForm] in
            do {
                try await deleteForm(id: form.id)
                self?.deleted(form)
            } catch {
                self?.deleteFailed(error)
            }
        }
    }

    private func deleted(_ form: PreEvaluationForm) {
        setState {
            $0.isDeleting = false
            $0.pendingDelete = nil
            $0.notice = "Se eliminó el registro de pre-evaluación de \(form.fullName)."
        }
        reload()
    }

    private func deleteFailed(_ error: Error) {
        let message = FormsFormatting.message(
            for: error, fallback: "No se pudo eliminar el formulario de pre-evaluación."
        )
        setState {
            $0.isDeleting = false
            $0.pendingDelete = nil
            $0.actionError = message
        }
        // It may have been deleted anyway (a timeout), so the rows are read again.
        reload()
    }
}
