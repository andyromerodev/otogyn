struct PatientListState: Equatable {
    var patients: [Patient] = []
    var search = ""
    var filter: PatientFilter = .all
    var allTotal = 0
    var isLoading = false
    var showSkeleton = false
    var isLoadingMore = false
    var canLoadMore = false
    var error: String? = nil
}

enum PatientListIntent {
    case load
    case refresh
    case searchChanged(String)
    case filterSelected(PatientFilter)
    case loadMore
    case patientClicked(String)
    case createClicked
}

enum PatientListEffect: Equatable {
    case openDetail(String)
    case openCreate
}
