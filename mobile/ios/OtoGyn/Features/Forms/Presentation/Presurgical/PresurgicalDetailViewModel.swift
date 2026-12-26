@MainActor
final class PresurgicalDetailViewModel:
    MviViewModel<PresurgicalDetailState, PresurgicalDetailIntent, PresurgicalDetailEffect> {
    private let formId: String
    private let getForm: GetPresurgicalFormUseCase
    private let reviewForm: ReviewPresurgicalFormUseCase
    private(set) var loadTask: Task<Void, Never>?
    private(set) var reviewTask: Task<Void, Never>?

    init(formId: String, getForm: GetPresurgicalFormUseCase, reviewForm: ReviewPresurgicalFormUseCase) {
        self.formId = formId
        self.getForm = getForm
        self.reviewForm = reviewForm
        super.init(initialState: PresurgicalDetailState())
    }

    override func onIntent(_ intent: PresurgicalDetailIntent) {
        switch intent {
        case .load: load()
        case .reviewClicked: review()
        case .patientClicked:
            guard !state.isMarking, let id = state.form?.patientId else { return }
            sendEffect(.openPatient(id))
        }
    }

    private func load() {
        guard !state.isLoading, state.form == nil else { return }
        setState {
            $0.isLoading = true
            $0.error = nil
        }
        loadTask = Task { [weak self, getForm, formId] in
            do {
                let form = try await getForm(id: formId)
                self?.setState {
                    $0.form = form
                    $0.isLoading = false
                }
            } catch {
                self?.setState {
                    $0.isLoading = false
                    $0.error = FormsFormatting.message(for: error, fallback: "No se pudo cargar la ficha.")
                }
            }
        }
    }

    private func review() {
        guard !state.isMarking, state.form?.status == "pending_review" else { return }
        setState {
            $0.isMarking = true
            $0.actionError = nil
        }
        reviewTask = Task { [weak self, getForm, reviewForm, formId] in
            do {
                let form = try await reviewForm(id: formId)
                self?.setState {
                    $0.form = form
                    $0.isMarking = false
                }
                self?.sendEffect(.changed)
            } catch {
                let message = FormsFormatting.message(for: error, fallback: "No se pudo marcar como revisada.")
                // The review may have been saved, so the form and the list are read again.
                let form = try? await getForm(id: formId)
                self?.setState {
                    $0.form = form
                    $0.isMarking = false
                    if form == nil {
                        $0.error = message
                    } else {
                        $0.actionError = message
                    }
                }
                self?.sendEffect(.changed)
            }
        }
    }
}
