@MainActor
final class PresurgicalListViewModel:
    FormsListViewModel<PresurgicalForm, PresurgicalListIntent, PresurgicalListEffect> {
    private(set) var copyTask: Task<Void, Never>?

    init(
        listForms: ListPresurgicalFormsUseCase,
        sleep: @escaping Sleep = { try await Task.sleep(for: $0) }
    ) {
        super.init(loadErrorMessage: "No se pudieron cargar las fichas.", sleep: sleep) { search, filter, page in
            try await listForms(search: search, filter: filter, page: page)
        }
    }

    override func onIntent(_ intent: PresurgicalListIntent) {
        switch intent {
        case .load: load()
        case .refresh: refresh()
        case let .searchChanged(value): search(value)
        case let .filterSelected(filter): select(filter)
        case .loadMore: loadMore()
        case .formsChanged: reload()
        case let .formClicked(id): sendEffect(.openDetail(id))
        case .shareClicked: sendEffect(.openShare)
        case .copyLinkClicked: copyLink()
        }
    }

    private func copyLink() {
        sendEffect(.copyLink(FormsFormatting.presurgicalPublicURL))
        setState { $0.linkCopied = true }
        copyTask?.cancel()
        copyTask = Task { [weak self, sleep] in
            try? await sleep(.milliseconds(2500))
            guard !Task.isCancelled else { return }
            self?.setState { $0.linkCopied = false }
        }
    }
}
