import Foundation
import Testing

@testable import OtoGyn

@MainActor
struct FormsViewModelTest {
    private let repository = FakeFormsRepository()

    private func listViewModel() -> PreEvaluationListViewModel {
        PreEvaluationListViewModel(
            listForms: ListPreEvaluationFormsUseCase(repository: repository),
            deleteForm: DeletePreEvaluationFormUseCase(repository: repository),
            sleep: { _ in }
        )
    }

    private func detailViewModel(
        patientOptions: @escaping @Sendable (String) async throws -> [PatientOption] = { _ in
            [PatientOption(id: "p1", fullName: "Paciente Uno")]
        }
    ) -> PreEvaluationDetailViewModel {
        PreEvaluationDetailViewModel(
            formId: "f1",
            useCases: PreEvaluationDetailViewModel.UseCases(
                get: GetPreEvaluationFormUseCase(repository: repository),
                delete: DeletePreEvaluationFormUseCase(repository: repository),
                link: LinkPreEvaluationFormUseCase(repository: repository),
                createPatient: CreatePatientFromPreEvaluationUseCase(repository: repository),
                attachment: GetFormAttachmentUseCase(repository: repository),
                patientOptions: patientOptions,
                patientName: { _ in "Paciente Uno" }
            ),
            sleep: { _ in }
        )
    }

    private func page(_ ids: [String], page: Int = 1, of total: Int = 1) -> FormsPage<PreEvaluationForm> {
        FormsPage(items: ids.map { .fake(id: $0) }, allTotal: ids.count, page: page, totalPages: total)
    }

    @Test
    func list_loadsAndPagesOn() async {
        repository.preEvaluationPages = [page(["a"], of: 2), page(["b"], page: 2, of: 2)]
        let viewModel = listViewModel()

        viewModel.onIntent(.load)
        #expect(viewModel.state.showSkeleton)
        await viewModel.loadTask?.value
        viewModel.onIntent(.loadMore)
        await viewModel.loadTask?.value

        #expect(viewModel.state.items.map(\.id) == ["a", "b"])
        #expect(!viewModel.state.canLoadMore)
        #expect(!viewModel.state.showSkeleton)
    }

    @Test
    func list_filterAndSearchRestartAtPageOne() async {
        let viewModel = listViewModel()

        viewModel.onIntent(.filterSelected(.reviewed))
        await viewModel.loadTask?.value
        viewModel.onIntent(.searchChanged("ana"))
        await viewModel.loadTask?.value

        #expect(repository.calls == ["listPre::reviewed:1", "listPre:ana:reviewed:1"])
    }

    @Test
    func list_errorShowsTheWebMessageAndRetries() async {
        repository.listError = AppError.server
        let viewModel = listViewModel()

        viewModel.onIntent(.load)
        await viewModel.loadTask?.value
        #expect(viewModel.state.error == "No se pudo cargar la lista de formularios de pre-evaluacion.")

        repository.listError = nil
        repository.preEvaluationPages = [page(["a"])]
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value

        #expect(viewModel.state.items.count == 1)
        #expect(viewModel.state.error == nil)
    }

    @Test
    func list_changeDropsTheRowsAndReloads() async {
        repository.preEvaluationPages = [page(["a"]), page(["b"])]
        let viewModel = listViewModel()
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value

        viewModel.onIntent(.formsChanged)
        #expect(viewModel.state.items.isEmpty)
        #expect(viewModel.state.showSkeleton)
        await viewModel.loadTask?.value

        #expect(viewModel.state.items.map(\.id) == ["b"])
    }

    @Test
    func list_deleteConfirmsOnceAndReloads() async {
        repository.preEvaluationPages = [page(["a"]), page([])]
        let viewModel = listViewModel()
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value

        viewModel.onIntent(.deleteClicked(viewModel.state.items[0]))
        viewModel.onIntent(.deleteConfirmed)
        viewModel.onIntent(.deleteConfirmed)
        await viewModel.deleteTask?.value
        await viewModel.loadTask?.value

        #expect(repository.calls.filter { $0 == "delete:a" }.count == 1)
        #expect(viewModel.state.notice == "Se eliminó el registro de pre-evaluación de Ana Prueba.")
        #expect(viewModel.state.items.isEmpty)
    }

    @Test
    func list_deleteFailureReloadsAndKeepsTheError() async {
        repository.preEvaluationPages = [page(["a"]), page(["b"])]
        repository.actionError = AppError.server
        let viewModel = listViewModel()
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value

        viewModel.onIntent(.deleteClicked(viewModel.state.items[0]))
        viewModel.onIntent(.deleteConfirmed)
        await viewModel.deleteTask?.value
        await viewModel.loadTask?.value

        #expect(viewModel.state.items.map(\.id) == ["b"])
        #expect(viewModel.state.actionError == "No se pudo eliminar el formulario de pre-evaluación.")
    }

    @Test
    func detail_linkedFormShowsThePatient() async {
        repository.preEvaluationForm = .fake(patientId: "p1")
        let viewModel = detailViewModel()

        viewModel.onIntent(.load)
        await viewModel.loadTask?.value

        #expect(viewModel.state.patientName == "Paciente Uno")
    }

    @Test
    func detail_linksThePickedPatientOnce() async {
        let viewModel = detailViewModel()
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value

        viewModel.onIntent(.linkClicked)
        await viewModel.patientsTask?.value
        #expect(viewModel.state.patientOptions.map(\.id) == ["p1"])
        viewModel.onIntent(.patientSelected(viewModel.state.patientOptions[0]))
        viewModel.onIntent(.patientSelected(viewModel.state.patientOptions[0]))
        #expect(viewModel.state.isBusy)
        await viewModel.actionTask?.value

        #expect(repository.calls.filter { $0 == "link:f1:p1" }.count == 1)
        #expect(viewModel.state.form?.patientId == "p1")
        #expect(viewModel.state.patientName == "Paciente Uno")
        #expect(viewModel.consumeEffects() == [.changed])
    }

    @Test
    func detail_createsThePatientAfterConfirmation() async {
        let viewModel = detailViewModel()
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value

        viewModel.onIntent(.createPatientClicked)
        #expect(viewModel.state.confirmation == .createPatient)
        #expect(repository.calls == ["getPre:f1"])
        viewModel.onIntent(.confirmed(.createPatient))
        await viewModel.actionTask?.value
        #expect(repository.calls == ["getPre:f1", "getPre:f1", "createPatient:f1"])
        await viewModel.actionTask?.value

        #expect(viewModel.state.patientName == "Paciente Nueva")
        #expect(viewModel.consumeEffects() == [.patientCreated, .changed])
    }

    @Test
    func detail_actionErrorKeepsTheScreenWithTheServerMessage() async {
        repository.actionError = AppError.validation("Ya está vinculado.")
        let viewModel = detailViewModel()
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value

        viewModel.onIntent(.confirmed(.createPatient))
        await viewModel.actionTask?.value

        #expect(viewModel.state.actionError == "Ya está vinculado.")
        #expect(viewModel.state.form != nil)
        #expect(!viewModel.state.isBusy)
        #expect(repository.calls.last == "getPre:f1")
        #expect(viewModel.consumeEffects() == [.patientCreated, .changed])
    }

    @Test
    func detail_createShowsTheLinkWhenTheFormAlreadyHasAPatient() async {
        let viewModel = detailViewModel()
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value
        repository.preEvaluationForm = .fake(patientId: "p1")

        viewModel.onIntent(.confirmed(.createPatient))
        await viewModel.actionTask?.value

        #expect(!repository.calls.contains("createPatient:f1"))
        #expect(viewModel.state.form?.patientId == "p1")
        #expect(viewModel.state.patientName == "Paciente Uno")
        #expect(viewModel.consumeEffects() == [.patientCreated, .changed])
    }

    @Test
    func detail_failedLinkShowsTheReloadedForm() async {
        repository.actionError = AppError.network
        let viewModel = detailViewModel()
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value
        repository.preEvaluationForm = .fake(patientId: "p1")

        viewModel.onIntent(.patientSelected(PatientOption(id: "p1", fullName: "Paciente Uno")))
        await viewModel.actionTask?.value

        #expect(viewModel.state.form?.patientId == "p1")
        #expect(viewModel.state.actionError == FormsFormatting.networkMessage)
        #expect(viewModel.consumeEffects() == [.changed])
    }

    @Test
    func detail_failedDeleteWithoutAReloadDropsTheForm() async {
        repository.actionError = AppError.server
        repository.rereadError = AppError.notFound
        let viewModel = detailViewModel()
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value

        viewModel.onIntent(.confirmed(.delete))
        await viewModel.actionTask?.value

        #expect(viewModel.state.form == nil)
        #expect(viewModel.state.error == "No se pudo eliminar el formulario de pre-evaluación.")
        #expect(!viewModel.state.isBusy)
        #expect(viewModel.consumeEffects() == [.changed])
    }

    @Test
    func detail_failedPatientSearchShowsTheErrorAndRetries() async {
        let search = FailingSearch()
        let viewModel = detailViewModel(patientOptions: { try await search($0) })
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value

        viewModel.onIntent(.linkClicked)
        await viewModel.patientsTask?.value
        #expect(viewModel.state.patientsError == "No se pudieron cargar los pacientes.")

        search.fails = false
        viewModel.onIntent(.patientSearchRetried)
        await viewModel.patientsTask?.value

        #expect(viewModel.state.patientsError == nil)
        #expect(viewModel.state.patientOptions.map(\.id) == ["p1"])
    }

    @Test
    func detail_deleteEmitsDeleted() async {
        let viewModel = detailViewModel()
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value

        viewModel.onIntent(.deleteClicked)
        viewModel.onIntent(.confirmed(.delete))
        await viewModel.actionTask?.value

        #expect(repository.calls.last == "delete:f1")
        #expect(viewModel.consumeEffects() == [.deleted])
    }

    @Test
    func detail_attachmentIsDroppedWhenClosed() async {
        let viewModel = detailViewModel()
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value

        viewModel.onIntent(.attachmentClicked("a.pdf"))
        await viewModel.attachmentTask?.value
        #expect(viewModel.state.attachment != nil)
        viewModel.onIntent(.attachmentClosed)

        #expect(viewModel.state.attachment == nil)
    }

    @Test
    func detail_unsupportedAttachmentIsAnError() async {
        repository.attachmentResult = FormAttachment(data: Data(), contentType: "text/html")
        let viewModel = detailViewModel()
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value

        viewModel.onIntent(.attachmentClicked("a.pdf"))
        await viewModel.attachmentTask?.value

        #expect(viewModel.state.attachment == nil)
        #expect(viewModel.state.actionError == "No se pudo abrir el archivo.")
    }

    @Test
    func presurgicalList_loadsAndCopiesTheLink() async {
        repository.presurgicalPages = [FormsPage(items: [.fake()], allTotal: 1, page: 1, totalPages: 1)]
        let viewModel = PresurgicalListViewModel(
            listForms: ListPresurgicalFormsUseCase(repository: repository), sleep: { _ in }
        )

        viewModel.onIntent(.load)
        await viewModel.loadTask?.value
        viewModel.onIntent(.copyLinkClicked)

        #expect(viewModel.state.items.count == 1)
        #expect(viewModel.consumeEffects() == [.copyLink(FormsFormatting.presurgicalPublicURL)])
        #expect(viewModel.state.linkCopied)
        await viewModel.copyTask?.value
        #expect(!viewModel.state.linkCopied)
    }

    @Test
    func presurgicalDetail_marksReviewed() async {
        let viewModel = PresurgicalDetailViewModel(
            formId: "s1",
            getForm: GetPresurgicalFormUseCase(repository: repository),
            reviewForm: ReviewPresurgicalFormUseCase(repository: repository)
        )
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value

        viewModel.onIntent(.reviewClicked)
        viewModel.onIntent(.reviewClicked)
        #expect(viewModel.state.isMarking)
        await viewModel.reviewTask?.value

        #expect(repository.calls.filter { $0 == "review:s1" }.count == 1)
        #expect(viewModel.state.form?.status == "reviewed")
        #expect(viewModel.consumeEffects() == [.changed])
    }

    @Test
    func presurgicalDetail_errorsUseTheWebCopy() async {
        repository.actionError = AppError.server
        let viewModel = PresurgicalDetailViewModel(
            formId: "s1",
            getForm: GetPresurgicalFormUseCase(repository: repository),
            reviewForm: ReviewPresurgicalFormUseCase(repository: repository)
        )
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value

        viewModel.onIntent(.reviewClicked)
        await viewModel.reviewTask?.value

        #expect(viewModel.state.actionError == "No se pudo marcar como revisada.")
        #expect(viewModel.state.form != nil)
        #expect(repository.calls.last == "getPresurgical:s1")
    }
}

private final class FailingSearch: @unchecked Sendable {
    var fails = true

    func callAsFunction(_ search: String) async throws -> [PatientOption] {
        if fails { throw AppError.server }
        return [PatientOption(id: "p1", fullName: "Paciente Uno")]
    }
}
