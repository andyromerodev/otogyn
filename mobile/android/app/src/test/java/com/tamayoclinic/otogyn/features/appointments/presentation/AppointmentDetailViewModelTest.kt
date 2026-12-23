package com.tamayoclinic.otogyn.features.appointments.presentation

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.appointments.FakeAppointmentRepository
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.CancelAppointmentUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ChangeAppointmentStatusUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.GetAppointmentUseCase
import com.tamayoclinic.otogyn.features.appointments.presentation.detail.AppointmentDetailEffect
import com.tamayoclinic.otogyn.features.appointments.presentation.detail.AppointmentDetailIntent
import com.tamayoclinic.otogyn.features.appointments.presentation.detail.AppointmentDetailViewModel
import com.tamayoclinic.otogyn.features.appointments.testAppointmentDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val OFFLINE = "Sin conexión. Revisa tu internet e inténtalo de nuevo."

@OptIn(ExperimentalCoroutinesApi::class)
class AppointmentDetailViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeAppointmentRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = AppointmentDetailViewModel(
        appointmentId = "a1",
        getAppointment = GetAppointmentUseCase(repository),
        changeStatus = ChangeAppointmentStatusUseCase(repository),
        cancelAppointment = CancelAppointmentUseCase(repository),
    )

    private fun TestScope.send(viewModel: AppointmentDetailViewModel, intent: AppointmentDetailIntent) {
        viewModel.onIntent(intent)
        advanceUntilIdle()
    }

    @Test
    fun detailLoadShowsAppointment() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onIntent(AppointmentDetailIntent.Load)
        assertTrue(viewModel.state.value.showSkeleton)
        advanceUntilIdle()

        assertEquals(listOf("a1"), repository.detailCalls)
        assertEquals(testAppointmentDetail(), viewModel.state.value.appointment)
        assertFalse(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.showSkeleton)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun statusChangeReloadsDetail() = runTest(dispatcher) {
        var current = testAppointmentDetail()
        repository.onDetail = { current }
        repository.onChangeStatus = { _, status ->
            current = current.copy(status = status, statusLabel = "Confirmada")
        }
        val viewModel = viewModel()
        send(viewModel, AppointmentDetailIntent.Load)

        send(viewModel, AppointmentDetailIntent.StatusSelected(AppointmentStatus.Confirmed))

        assertEquals(listOf("a1" to AppointmentStatus.Confirmed), repository.statusCalls)
        assertEquals(listOf("a1", "a1"), repository.detailCalls)
        assertEquals(AppointmentStatus.Confirmed, viewModel.state.value.appointment?.status)
        assertEquals("Confirmada", viewModel.state.value.appointment?.statusLabel)
        assertFalse(viewModel.state.value.isSaving)
        assertNull(viewModel.state.value.error)
        assertEquals(
            AppointmentDetailEffect.AppointmentChanged,
            withTimeoutOrNull(100) { viewModel.effects.first() },
        )
    }

    @Test
    fun editClickedEmitsOpenEditOnlyForNonCancelled() = runTest(dispatcher) {
        val viewModel = viewModel()
        send(viewModel, AppointmentDetailIntent.Load)

        viewModel.onIntent(AppointmentDetailIntent.EditClicked)
        assertEquals(
            AppointmentDetailEffect.OpenEdit("a1"),
            withTimeoutOrNull(100) { viewModel.effects.first() },
        )

        repository.onDetail = { testAppointmentDetail(status = AppointmentStatus.Cancelled, statusLabel = "Cancelada") }
        val cancelled = viewModel()
        send(cancelled, AppointmentDetailIntent.Load)
        cancelled.onIntent(AppointmentDetailIntent.EditClicked)
        assertNull(withTimeoutOrNull(100) { cancelled.effects.first() })
    }

    @Test
    fun reloadShowsLatestAppointment() = runTest(dispatcher) {
        repository.onDetail = { call ->
            if (repository.detailCalls.size == 1) {
                testAppointmentDetail()
            } else {
                withContext(NonCancellable) { delay(1_000) }
                testAppointmentDetail(notes = "Nota vieja")
            }
        }
        val viewModel = viewModel()
        send(viewModel, AppointmentDetailIntent.Load)

        viewModel.onIntent(AppointmentDetailIntent.Load)
        runCurrent()
        repository.onDetail = { testAppointmentDetail(notes = "Nota nueva") }
        viewModel.onIntent(AppointmentDetailIntent.Load)
        advanceUntilIdle()
        advanceTimeBy(1_001)
        advanceUntilIdle()


        assertEquals("Nota nueva", viewModel.state.value.appointment?.notes)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun cancelAsksForConfirmationFirst() = runTest(dispatcher) {
        var current = testAppointmentDetail()
        repository.onDetail = { current }
        repository.onCancel = {
            current = current.copy(status = AppointmentStatus.Cancelled, statusLabel = "Cancelada")
        }
        val viewModel = viewModel()
        send(viewModel, AppointmentDetailIntent.Load)

        send(viewModel, AppointmentDetailIntent.CancelClicked)
        assertTrue(viewModel.state.value.showCancelConfirmation)
        assertTrue(repository.cancelCalls.isEmpty())
        assertEquals(listOf("a1"), repository.detailCalls)

        send(viewModel, AppointmentDetailIntent.CancelDismissed)
        assertFalse(viewModel.state.value.showCancelConfirmation)
        assertTrue(repository.cancelCalls.isEmpty())

        send(viewModel, AppointmentDetailIntent.CancelClicked)
        send(viewModel, AppointmentDetailIntent.CancelConfirmed)

        assertEquals(listOf("a1"), repository.cancelCalls)
        assertFalse(viewModel.state.value.showCancelConfirmation)
        assertEquals(AppointmentStatus.Cancelled, viewModel.state.value.appointment?.status)
        assertEquals(listOf("a1", "a1"), repository.detailCalls)
        assertFalse(viewModel.state.value.canModify)
        assertEquals(
            AppointmentDetailEffect.AppointmentChanged,
            withTimeoutOrNull(100) { viewModel.effects.first() },
        )
    }

    @Test
    fun secondTapWhileSavingSendsNothing() = runTest(dispatcher) {
        val viewModel = viewModel()
        send(viewModel, AppointmentDetailIntent.Load)

        repository.onChangeStatus = { _, _ -> delay(1_000) }
        viewModel.onIntent(AppointmentDetailIntent.StatusSelected(AppointmentStatus.Confirmed))
        viewModel.onIntent(AppointmentDetailIntent.StatusSelected(AppointmentStatus.InProgress))
        assertTrue(viewModel.state.value.isSaving)
        advanceUntilIdle()
        assertEquals(listOf("a1" to AppointmentStatus.Confirmed), repository.statusCalls)
        assertFalse(viewModel.state.value.isSaving)

        repository.onCancel = { delay(1_000) }
        send(viewModel, AppointmentDetailIntent.CancelClicked)
        viewModel.onIntent(AppointmentDetailIntent.CancelConfirmed)
        viewModel.onIntent(AppointmentDetailIntent.CancelConfirmed)
        assertTrue(viewModel.state.value.isSaving)
        advanceUntilIdle()
        assertEquals(listOf("a1"), repository.cancelCalls)
        assertFalse(viewModel.state.value.isSaving)
    }

    @Test
    fun serverRejectionShowsItsMessage() = runTest(dispatcher) {
        val statusMessage = "Solo admin_doctor puede cambiar el estado de una cita completada."
        repository.onChangeStatus = { _, _ -> throw AppError.Validation(statusMessage) }
        val viewModel = viewModel()
        send(viewModel, AppointmentDetailIntent.Load)

        send(viewModel, AppointmentDetailIntent.StatusSelected(AppointmentStatus.Completed))

        assertEquals(statusMessage, viewModel.state.value.error)
        assertEquals(testAppointmentDetail(), viewModel.state.value.appointment)
        assertFalse(viewModel.state.value.isSaving)

        val cancelMessage = "Solo admin_doctor puede cancelar una cita completada."
        repository.onChangeStatus = { _, _ -> }
        repository.onCancel = { throw AppError.Validation(cancelMessage) }
        send(viewModel, AppointmentDetailIntent.CancelClicked)
        send(viewModel, AppointmentDetailIntent.CancelConfirmed)

        assertEquals(cancelMessage, viewModel.state.value.error)
        assertEquals(listOf("a1"), repository.cancelCalls)
        assertFalse(viewModel.state.value.isSaving)
    }

    @Test
    fun cancelledAppointmentCannotBeModified() = runTest(dispatcher) {
        repository.onDetail = {
            testAppointmentDetail(status = AppointmentStatus.Cancelled, statusLabel = "Cancelada")
        }
        val viewModel = viewModel()
        send(viewModel, AppointmentDetailIntent.Load)
        assertFalse(viewModel.state.value.canModify)

        send(viewModel, AppointmentDetailIntent.StatusSelected(AppointmentStatus.Confirmed))
        send(viewModel, AppointmentDetailIntent.CancelClicked)

        assertTrue(repository.statusCalls.isEmpty())
        assertTrue(repository.cancelCalls.isEmpty())
        assertFalse(viewModel.state.value.showCancelConfirmation)
    }

    @Test
    fun backIsBlockedWhileSaving() = runTest(dispatcher) {
        val viewModel = viewModel()
        send(viewModel, AppointmentDetailIntent.Load)
        assertTrue(viewModel.state.value.canNavigateBack)

        repository.onChangeStatus = { _, _ -> delay(1_000) }
        viewModel.onIntent(AppointmentDetailIntent.StatusSelected(AppointmentStatus.Confirmed))
        assertTrue(viewModel.state.value.isSaving)
        assertFalse(viewModel.state.value.canNavigateBack)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.canNavigateBack)

        repository.onChangeStatus = { _, _ -> throw AppError.Validation("No se puede.") }
        send(viewModel, AppointmentDetailIntent.StatusSelected(AppointmentStatus.InProgress))
        assertTrue(viewModel.state.value.canNavigateBack)

        repository.onCancel = { delay(1_000) }
        send(viewModel, AppointmentDetailIntent.CancelClicked)
        viewModel.onIntent(AppointmentDetailIntent.CancelConfirmed)
        assertTrue(viewModel.state.value.isSaving)
        assertFalse(viewModel.state.value.canNavigateBack)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.canNavigateBack)
    }

    @Test
    fun statusChangeCancelsReloadInFlight() = runTest(dispatcher) {
        var current = testAppointmentDetail()
        repository.onDetail = {
            when (repository.detailCalls.size) {
                1 -> current
                2 -> {
                    withContext(NonCancellable) { delay(1_000) }
                    testAppointmentDetail()
                }
                else -> current
            }
        }
        repository.onChangeStatus = { _, status ->
            current = current.copy(status = status, statusLabel = "Confirmada")
        }
        val viewModel = viewModel()
        send(viewModel, AppointmentDetailIntent.Load)

        viewModel.onIntent(AppointmentDetailIntent.Load)
        runCurrent()
        assertTrue(viewModel.state.value.isLoading)
        assertEquals(2, repository.detailCalls.size)

        viewModel.onIntent(AppointmentDetailIntent.StatusSelected(AppointmentStatus.Confirmed))
        assertFalse(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.isSaving)
        advanceUntilIdle()

        assertEquals(AppointmentStatus.Confirmed, viewModel.state.value.appointment?.status)
        assertEquals("Confirmada", viewModel.state.value.appointment?.statusLabel)
        assertFalse(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isSaving)
        assertEquals(listOf("a1", "a1", "a1"), repository.detailCalls)
    }

    @Test
    fun cancelCancelsReloadInFlight() = runTest(dispatcher) {
        var current = testAppointmentDetail()
        repository.onDetail = {
            when (repository.detailCalls.size) {
                1 -> current
                2 -> {
                    withContext(NonCancellable) { delay(1_000) }
                    testAppointmentDetail()
                }
                else -> current
            }
        }
        repository.onCancel = {
            current = current.copy(status = AppointmentStatus.Cancelled, statusLabel = "Cancelada")
        }
        val viewModel = viewModel()
        send(viewModel, AppointmentDetailIntent.Load)

        viewModel.onIntent(AppointmentDetailIntent.Load)
        runCurrent()
        assertTrue(viewModel.state.value.isLoading)
        send(viewModel, AppointmentDetailIntent.CancelClicked)
        viewModel.onIntent(AppointmentDetailIntent.CancelConfirmed)
        assertFalse(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.isSaving)
        advanceUntilIdle()

        assertEquals(AppointmentStatus.Cancelled, viewModel.state.value.appointment?.status)
        assertEquals("Cancelada", viewModel.state.value.appointment?.statusLabel)
        assertFalse(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isSaving)
        assertEquals(listOf("a1", "a1", "a1"), repository.detailCalls)
    }

    @Test
    fun savingIgnoresLoad() = runTest(dispatcher) {
        val viewModel = viewModel()
        send(viewModel, AppointmentDetailIntent.Load)

        repository.onChangeStatus = { _, _ -> delay(1_000) }
        viewModel.onIntent(AppointmentDetailIntent.StatusSelected(AppointmentStatus.Confirmed))
        assertTrue(viewModel.state.value.isSaving)
        assertFalse(viewModel.state.value.isLoading)
        viewModel.onIntent(AppointmentDetailIntent.Load)
        assertFalse(viewModel.state.value.isLoading)
        assertEquals(listOf("a1"), repository.detailCalls)
        advanceUntilIdle()
        assertEquals(listOf("a1", "a1"), repository.detailCalls)

        repository.onCancel = { delay(1_000) }
        send(viewModel, AppointmentDetailIntent.CancelClicked)
        viewModel.onIntent(AppointmentDetailIntent.CancelConfirmed)
        assertTrue(viewModel.state.value.isSaving)
        assertFalse(viewModel.state.value.isLoading)
        viewModel.onIntent(AppointmentDetailIntent.Load)
        assertFalse(viewModel.state.value.isLoading)
        assertEquals(listOf("a1", "a1"), repository.detailCalls)
        advanceUntilIdle()
        assertEquals(listOf("a1", "a1", "a1"), repository.detailCalls)
    }

    @Test
    fun successfulChangeWithFailedReloadShowsAppliedStatus() = runTest(dispatcher) {
        repository.onDetail = {
            when (repository.detailCalls.size) {
                1 -> testAppointmentDetail()
                2 -> throw AppError.Network
                else -> testAppointmentDetail(
                    status = AppointmentStatus.Confirmed,
                    statusLabel = "Confirmada",
                    notes = "Nota del servidor",
                )
            }
        }
        val viewModel = viewModel()
        send(viewModel, AppointmentDetailIntent.Load)

        send(viewModel, AppointmentDetailIntent.StatusSelected(AppointmentStatus.Confirmed))

        assertEquals(AppointmentStatus.Confirmed, viewModel.state.value.appointment?.status)
        assertEquals("Confirmada", viewModel.state.value.appointment?.statusLabel)
        assertEquals(
            "Estado actualizado, pero no se pudo recargar la cita.",
            viewModel.state.value.error,
        )
        assertFalse(viewModel.state.value.isSaving)
        assertFalse(viewModel.state.value.isLoading)

        send(viewModel, AppointmentDetailIntent.Load)
        assertEquals("Nota del servidor", viewModel.state.value.appointment?.notes)
        assertNull(viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun successfulCancelWithFailedReloadShowsAppliedStatus() = runTest(dispatcher) {
        repository.onDetail = {
            when (repository.detailCalls.size) {
                1 -> testAppointmentDetail()
                2 -> throw AppError.Network
                else -> testAppointmentDetail(
                    status = AppointmentStatus.Cancelled,
                    statusLabel = "Cancelada",
                    notes = "Nota del servidor",
                )
            }
        }
        val viewModel = viewModel()
        send(viewModel, AppointmentDetailIntent.Load)

        send(viewModel, AppointmentDetailIntent.CancelClicked)
        send(viewModel, AppointmentDetailIntent.CancelConfirmed)

        assertEquals(AppointmentStatus.Cancelled, viewModel.state.value.appointment?.status)
        assertEquals("Cancelada", viewModel.state.value.appointment?.statusLabel)
        assertEquals(
            "Cita cancelada, pero no se pudo recargar la cita.",
            viewModel.state.value.error,
        )
        assertFalse(viewModel.state.value.isSaving)
        assertFalse(viewModel.state.value.isLoading)

        send(viewModel, AppointmentDetailIntent.Load)
        assertEquals("Nota del servidor", viewModel.state.value.appointment?.notes)
        assertNull(viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun detailNotFoundShowsMessage() = runTest(dispatcher) {
        repository.onDetail = { throw AppError.NotFound }
        val viewModel = viewModel()

        send(viewModel, AppointmentDetailIntent.Load)

        assertNull(viewModel.state.value.appointment)
        assertEquals("No encontramos esta cita.", viewModel.state.value.error)
        assertFalse(viewModel.state.value.showSkeleton)
    }

    @Test
    fun detailOfflineShowsMessage() = runTest(dispatcher) {
        repository.onDetail = { throw AppError.Network }
        val viewModel = viewModel()

        send(viewModel, AppointmentDetailIntent.Load)

        assertEquals(OFFLINE, viewModel.state.value.error)
    }
}
