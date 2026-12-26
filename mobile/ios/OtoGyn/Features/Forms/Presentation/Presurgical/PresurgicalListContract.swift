typealias PresurgicalListState = FormsListState<PresurgicalForm>

enum PresurgicalListIntent {
    case load
    case refresh
    case searchChanged(String)
    case filterSelected(FormsFilter)
    case loadMore
    case formsChanged
    case formClicked(String)
    case copyLinkClicked
    case shareClicked
}

enum PresurgicalListEffect: Equatable {
    case openDetail(String)
    case copyLink(String)
    case openShare
}
