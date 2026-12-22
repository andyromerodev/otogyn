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
import kotlinx.coroutines.delay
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
