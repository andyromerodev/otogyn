package com.tamayoclinic.otogyn.features.forms.presentation

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.appointments.FakeAppointmentRepository
import com.tamayoclinic.otogyn.features.appointments.domain.model.PatientOption
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListPatientOptionsUseCase
import com.tamayoclinic.otogyn.features.forms.FakeFormsRepository
import com.tamayoclinic.otogyn.features.forms.FormListCall
import com.tamayoclinic.otogyn.features.forms.domain.model.FormFilter
import com.tamayoclinic.otogyn.features.forms.domain.usecase.CreatePatientFromPreEvaluationUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.DeletePreEvaluationFormUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.GetFormAttachmentUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.GetPreEvaluationFormUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.LinkPreEvaluationFormUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.ListPreEvaluationFormsUseCase
import com.tamayoclinic.otogyn.features.forms.formPage
import com.tamayoclinic.otogyn.features.forms.preEvaluation
import com.tamayoclinic.otogyn.features.forms.presentation.preevaluation.FormConfirmation
import com.tamayoclinic.otogyn.features.forms.presentation.preevaluation.PreEvaluationDetailEffect
import com.tamayoclinic.otogyn.features.forms.presentation.preevaluation.PreEvaluationDetailIntent
import com.tamayoclinic.otogyn.features.forms.presentation.preevaluation.PreEvaluationDetailViewModel
import com.tamayoclinic.otogyn.features.forms.presentation.preevaluation.PreEvaluationListIntent
import com.tamayoclinic.otogyn.features.forms.presentation.preevaluation.PreEvaluationListViewModel
import com.tamayoclinic.otogyn.features.patients.FakePatientRepository
import com.tamayoclinic.otogyn.features.patients.domain.usecase.GetPatientDetailUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val OFFLINE = "Sin conexión. Revisa tu internet e inténtalo de nuevo."

@OptIn(ExperimentalCoroutinesApi::class)
class PreEvaluationViewModelsTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeFormsRepository()
    private val patients = FakePatientRepository()
    private val options = FakeAppointmentRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun list() = PreEvaluationListViewModel(
        ListPreEvaluationFormsUseCase(repository),
        DeletePreEvaluationFormUseCase(repository),
    )

    private fun detail() = PreEvaluationDetailViewModel(
        formId = "f1",
        getForm = GetPreEvaluationFormUseCase(repository),
        getPatientDetail = GetPatientDetailUseCase(patients),
        listPatientOptions = ListPatientOptionsUseCase(options),
        linkForm = LinkPreEvaluationFormUseCase(repository),
        createPatient = CreatePatientFromPreEvaluationUseCase(repository),
        deleteForm = DeletePreEvaluationFormUseCase(repository),
        getAttachment = GetFormAttachmentUseCase(repository),
    )

    private fun TestScope.send(viewModel: PreEvaluationListViewModel, intent: PreEvaluationListIntent) {
        viewModel.onIntent(intent)
        advanceUntilIdle()
    }

    private fun TestScope.send(viewModel: PreEvaluationDetailViewModel, intent: PreEvaluationDetailIntent) {
        viewModel.onIntent(intent)
        advanceUntilIdle()
    }

    private fun TestScope.loadedDetail() = detail().also { send(it, PreEvaluationDetailIntent.Load) }

    private suspend fun PreEvaluationDetailViewModel.nextEffect() = withTimeoutOrNull(100) { effects.first() }

    private val PreEvaluationListViewModel.ids get() = state.value.list.items.map { it.id }

    @Test
    fun list_loadsFiltersAndPages() = runTest(dispatcher) {
        repository.preEvaluations = {
            formPage(preEvaluation("${it.page}"), page = it.page, totalPages = 2, allTotal = 4)
        }
        val viewModel = list()

        viewModel.onIntent(PreEvaluationListIntent.Load)
        assertTrue(viewModel.state.value.list.showSkeleton)
        advanceUntilIdle()
        send(viewModel, PreEvaluationListIntent.LoadMore)

        assertEquals(listOf("1", "2"), viewModel.ids)
        assertFalse(viewModel.state.value.list.canLoadMore)
        send(viewModel, PreEvaluationListIntent.FilterSelected(FormFilter.Reviewed))
        send(viewModel, PreEvaluationListIntent.SearchChanged("ana"))
        assertEquals(FormListCall("ana", FormFilter.Reviewed, 1), repository.preEvaluationCalls.last())
        assertEquals(4, viewModel.state.value.list.allTotal)
    }

    @Test
    fun list_failureKeepsNoRowsOfAnotherQuery() = runTest(dispatcher) {
        val viewModel = list()
        send(viewModel, PreEvaluationListIntent.Load)
        repository.preEvaluations = { throw AppError.Network }

        send(viewModel, PreEvaluationListIntent.Refresh)
        assertEquals(listOf("f1"), viewModel.ids)
        assertEquals(OFFLINE, viewModel.state.value.list.error)

        send(viewModel, PreEvaluationListIntent.FilterSelected(FormFilter.Pending))
        assertEquals(emptyList<String>(), viewModel.ids)
    }

    @Test
    fun list_reloadsWithoutStaleRowsAfterAChange() = runTest(dispatcher) {
        val viewModel = list()
        send(viewModel, PreEvaluationListIntent.Load)
        repository.preEvaluations = { throw AppError.Server }

        send(viewModel, PreEvaluationListIntent.FormsChanged)

        assertEquals(emptyList<String>(), viewModel.ids)
        assertEquals("No se pudo cargar la lista de formularios de pre-evaluacion.", viewModel.state.value.list.error)
    }

    @Test
    fun list_deletesOnceAfterConfirmationAndReloads() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        repository.actionAnswer = { gate.await() }
        val viewModel = list()
        send(viewModel, PreEvaluationListIntent.Load)

        send(viewModel, PreEvaluationListIntent.DeleteClicked(preEvaluation()))
        assertNotNull(viewModel.state.value.pendingDelete)
        assertTrue(repository.actions.isEmpty())
        send(viewModel, PreEvaluationListIntent.DeleteConfirmed)
        send(viewModel, PreEvaluationListIntent.DeleteConfirmed)
        assertTrue(viewModel.state.value.isDeleting)
        repository.preEvaluations = { formPage() }
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("delete f1"), repository.actions)
        assertNull(viewModel.state.value.pendingDelete)
        assertEquals(emptyList<String>(), viewModel.ids)
        assertEquals("Se eliminó el registro de pre-evaluación de Paciente Demo.", viewModel.state.value.successMessage)
    }

    @Test
    fun list_deleteFailureReloadsAndKeepsTheServerMessage() = runTest(dispatcher) {
        repository.actionAnswer = { throw AppError.Validation("No permitido.") }
        val viewModel = list()
        send(viewModel, PreEvaluationListIntent.Load)
        send(viewModel, PreEvaluationListIntent.DeleteClicked(preEvaluation()))
        // The server may have deleted it before the answer was lost.
        repository.preEvaluations = { formPage() }

        send(viewModel, PreEvaluationListIntent.DeleteConfirmed)

        assertEquals("No permitido.", viewModel.state.value.actionError)
        assertEquals(emptyList<String>(), viewModel.ids)
        assertFalse(viewModel.state.value.isDeleting)
    }

    @Test
    fun detail_loadsAndRetries() = runTest(dispatcher) {
        repository.preEvaluationAnswer = { throw AppError.Server }
        val viewModel = loadedDetail()
        assertEquals("No se pudo cargar el formulario.", viewModel.state.value.loadError)

        repository.preEvaluationAnswer = { preEvaluation() }
        send(viewModel, PreEvaluationDetailIntent.Retry)

        assertEquals("f1", viewModel.state.value.form?.id)
        assertNull(viewModel.state.value.loadError)
    }

    @Test
    fun detail_showsTheLinkedPatientName() = runTest(dispatcher) {
        repository.preEvaluationAnswer = { preEvaluation(patientId = "u1") }

        val viewModel = loadedDetail()

        assertEquals("Paciente u1", viewModel.state.value.linkedPatientName)
    }

    @Test
    fun detail_picksAndLinksAPatient() = runTest(dispatcher) {
        options.onListPatients = { listOf(PatientOption("u1", "Otra Persona")) }
        val viewModel = loadedDetail()

        send(viewModel, PreEvaluationDetailIntent.OpenPicker)
        assertEquals("Otra Persona", viewModel.state.value.picker?.options?.single()?.fullName)
        send(viewModel, PreEvaluationDetailIntent.PatientSelected(PatientOption("u1", "Otra Persona")))

        assertEquals(listOf("link f1 u1"), repository.actions)
        assertNull(viewModel.state.value.picker)
        assertEquals("reviewed", viewModel.state.value.form?.status)
        assertEquals("Otra Persona", viewModel.state.value.linkedPatientName)
        assertEquals(PreEvaluationDetailEffect.FormChanged(patientCreated = false), viewModel.nextEffect())
    }

    @Test
    fun detail_createsThePatientOnlyAfterConfirmingAndOnlyOnce() = runTest(dispatcher) {
        val viewModel = loadedDetail()

        send(viewModel, PreEvaluationDetailIntent.CreatePatientClicked)
        assertEquals(FormConfirmation.CreatePatient, viewModel.state.value.confirmation)
        assertTrue(repository.actions.isEmpty())
        viewModel.onIntent(PreEvaluationDetailIntent.Confirmed)
        send(viewModel, PreEvaluationDetailIntent.Confirmed)

        assertEquals(listOf("create f1"), repository.actions)
        assertEquals("Paciente Demo", viewModel.state.value.linkedPatientName)
        assertEquals(PreEvaluationDetailEffect.FormChanged(patientCreated = true), viewModel.nextEffect())
    }

    @Test
    fun detail_deletesAndLeaves() = runTest(dispatcher) {
        val viewModel = loadedDetail()
        send(viewModel, PreEvaluationDetailIntent.DeleteClicked)

        send(viewModel, PreEvaluationDetailIntent.Confirmed)

        assertEquals(listOf("delete f1"), repository.actions)
        assertEquals(PreEvaluationDetailEffect.Deleted, viewModel.nextEffect())
        // Stays busy while the screen closes.
        assertTrue(viewModel.state.value.isBusy)
    }

    @Test
    fun detail_failedDeleteReloadsAndKeepsTheMessage() = runTest(dispatcher) {
        repository.actionAnswer = { throw AppError.Validation("No permitido.") }
        val viewModel = loadedDetail()
        send(viewModel, PreEvaluationDetailIntent.DeleteClicked)
        repository.preEvaluationAnswer = { preEvaluation(status = "reviewed") }

        send(viewModel, PreEvaluationDetailIntent.Confirmed)

        assertEquals("No permitido.", viewModel.state.value.actionError)
        assertEquals("reviewed", viewModel.state.value.form?.status)
        assertFalse(viewModel.state.value.isBusy)
        assertEquals(PreEvaluationDetailEffect.FormChanged(patientCreated = false), viewModel.nextEffect())
    }

    @Test
    fun detail_createThatTimedOutAfterSucceedingShowsTheLinkAndCannotRepeat() = runTest(dispatcher) {
        val viewModel = loadedDetail()
        repository.actionAnswer = {
            repository.preEvaluationAnswer = { preEvaluation(patientId = "u1") }
            throw AppError.Network
        }
        send(viewModel, PreEvaluationDetailIntent.CreatePatientClicked)

        send(viewModel, PreEvaluationDetailIntent.Confirmed)
        send(viewModel, PreEvaluationDetailIntent.CreatePatientClicked)

        assertEquals(listOf("create f1"), repository.actions)
        assertEquals("Paciente u1", viewModel.state.value.linkedPatientName)
        assertEquals(OFFLINE, viewModel.state.value.actionError)
        assertNull(viewModel.state.value.confirmation)
        assertEquals(PreEvaluationDetailEffect.FormChanged(patientCreated = true), viewModel.nextEffect())
    }

    @Test
    fun detail_createChecksTheFormFirst() = runTest(dispatcher) {
        val viewModel = loadedDetail()
        send(viewModel, PreEvaluationDetailIntent.CreatePatientClicked)
        repository.preEvaluationAnswer = { preEvaluation(patientId = "u1") }

        send(viewModel, PreEvaluationDetailIntent.Confirmed)

        assertTrue(repository.actions.isEmpty())
        assertEquals("u1", viewModel.state.value.form?.patientId)
        assertFalse(viewModel.state.value.isBusy)
    }

    @Test
    fun detail_failedLinkWithoutAReloadOffersNothingStale() = runTest(dispatcher) {
        val viewModel = loadedDetail()
        repository.actionAnswer = {
            repository.preEvaluationAnswer = { throw AppError.Network }
            throw AppError.Validation("Paciente no encontrado.")
        }

        send(viewModel, PreEvaluationDetailIntent.PatientSelected(PatientOption("u1", "Otra Persona")))

        assertNull(viewModel.state.value.form)
        assertEquals("Paciente no encontrado.", viewModel.state.value.loadError)
        assertFalse(viewModel.state.value.isBusy)
        repository.preEvaluationAnswer = { preEvaluation() }
        send(viewModel, PreEvaluationDetailIntent.Retry)
        assertEquals("f1", viewModel.state.value.form?.id)
        assertNull(viewModel.state.value.loadError)
    }

    @Test
    fun detail_opensAnAttachmentAndDropsItWhenClosed() = runTest(dispatcher) {
        val viewModel = loadedDetail()

        send(viewModel, PreEvaluationDetailIntent.AttachmentClicked("a.png"))
        assertEquals("image/png", viewModel.state.value.attachment?.contentType)
        send(viewModel, PreEvaluationDetailIntent.AttachmentClosed)

        assertNull(viewModel.state.value.attachment)
        assertEquals(listOf("attachment f1 a.png"), repository.actions)
    }

    @Test
    fun detail_attachmentFailureShowsAMessage() = runTest(dispatcher) {
        repository.attachmentAnswer = { throw AppError.NotFound }
        val viewModel = loadedDetail()

        send(viewModel, PreEvaluationDetailIntent.AttachmentClicked("a.png"))

        assertEquals("Archivo adjunto no encontrado.", viewModel.state.value.actionError)
        assertNull(viewModel.state.value.loadingAttachmentKey)
    }
}
