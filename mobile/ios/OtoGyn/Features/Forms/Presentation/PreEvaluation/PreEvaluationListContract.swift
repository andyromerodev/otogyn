/// State shared by both Formularios lists.
struct FormsListState<Item: Equatable & Sendable>: Equatable {
    var items: [Item] = []
    var search = ""
    var filter: FormsFilter = .all
    var allTotal = 0
    var isLoading = false
    var showSkeleton = false
    var isLoadingMore = false
    var canLoadMore = false
    var error: String? = nil
    /// Delete from the pre-evaluation list.
    var pendingDelete: Item? = nil
    var isDeleting = false
    var actionError: String? = nil
    var notice: String? = nil
    /// "Copiar enlace" on the presurgical list.
    var linkCopied = false
}

typealias PreEvaluationListState = FormsListState<PreEvaluationForm>

enum PreEvaluationListIntent {
    case load
    case refresh
    case searchChanged(String)
    case filterSelected(FormsFilter)
    case loadMore
    case formsChanged
    case formClicked(String)
    case deleteClicked(PreEvaluationForm)
    case deleteDismissed
    case deleteConfirmed
}

enum PreEvaluationListEffect: Equatable {
    case openDetail(String)
}
