package com.tamayoclinic.otogyn.features.finances.presentation

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.appointments.FakeAppointmentRepository
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListPatientOptionsUseCase
import com.tamayoclinic.otogyn.features.appointments.testPatientOption
import com.tamayoclinic.otogyn.features.finances.FakeFinanceRepository
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentDraft
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentMethod
import com.tamayoclinic.otogyn.features.finances.domain.usecase.RegisterPaymentUseCase
import com.tamayoclinic.otogyn.features.finances.presentation.payment.PaymentFormEffect
import com.tamayoclinic.otogyn.features.finances.presentation.payment.PaymentFormIntent
import com.tamayoclinic.otogyn.features.finances.presentation.payment.PaymentFormViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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

@OptIn(ExperimentalCoroutinesApi::class)
class PaymentFormViewModelTest {
    private val repository = FakeFinanceRepository()
    private val appointments = FakeAppointmentRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = PaymentFormViewModel(
        registerPayment = RegisterPaymentUseCase(repository),
        listPatientOptions = ListPatientOptionsUseCase(appointments),
        initialDate = "2026-12-26",
    )

    private fun PaymentFormViewModel.fill() {
        onIntent(PaymentFormIntent.ConceptChanged("Consulta"))
        onIntent(PaymentFormIntent.AmountChanged("150,50"))
    }

    @Test
    fun startsWithCashAndToday() {
        val state = viewModel().state.value

        assertEquals(PaymentMethod.Cash, state.method)
        assertEquals("2026-12-26", state.date)
        assertFalse(state.hasChanges)
    }

    @Test
    fun save_sendsTheFormAndEmitsSaved() = runTest {
        val viewModel = viewModel()
        viewModel.fill()
        viewModel.onIntent(PaymentFormIntent.MethodSelected(PaymentMethod.Card))
        viewModel.onIntent(PaymentFormIntent.DateSelected("2026-12-01"))
        viewModel.onIntent(PaymentFormIntent.PatientSelected(testPatientOption()))
        viewModel.onIntent(PaymentFormIntent.NotesChanged("Nota"))

        assertTrue(viewModel.state.value.hasChanges)
        viewModel.onIntent(PaymentFormIntent.Save)

        assertEquals(
            listOf(PaymentDraft("Consulta", 150.5, PaymentMethod.Card, "2026-12-01", "p1", "Nota")),
            repository.registered,
        )
        assertEquals(PaymentFormEffect.Saved, withTimeoutOrNull(100) { viewModel.effects.first() })
    }

    @Test
    fun patientCanBeRemoved() {
        val viewModel = viewModel()
        viewModel.onIntent(PaymentFormIntent.PatientSelected(testPatientOption()))

        viewModel.onIntent(PaymentFormIntent.PatientCleared)

        assertNull(viewModel.state.value.patientId)
        assertEquals("", viewModel.state.value.patientName)
        assertFalse(viewModel.state.value.hasChanges)
    }

    @Test
    fun patientPickerLoadsOptions() {
        val viewModel = viewModel()

        viewModel.onIntent(PaymentFormIntent.PatientPickerOpened)

        assertTrue(viewModel.state.value.isPatientPickerOpen)
        assertEquals(1, viewModel.state.value.patientOptions.size)
        viewModel.onIntent(PaymentFormIntent.PatientPickerClosed)
        assertFalse(viewModel.state.value.isPatientPickerOpen)
    }

    @Test
    fun save_showsValidationAndServerMessages() {
        val viewModel = viewModel()

        viewModel.onIntent(PaymentFormIntent.Save)
        assertEquals("Ingresa el concepto.", viewModel.state.value.error)

        viewModel.fill()
        repository.onRegister = { throw AppError.Validation("El paciente no existe.") }
        viewModel.onIntent(PaymentFormIntent.Save)

        assertEquals("El paciente no existe.", viewModel.state.value.error)
        assertFalse(viewModel.state.value.isSaving)
    }

    @Test
    fun save_ignoresASecondTapWhileSaving() {
        val gate = CompletableDeferred<Unit>()
        repository.onRegister = { gate.await() }
        val viewModel = viewModel()
        viewModel.fill()

        viewModel.onIntent(PaymentFormIntent.Save)
        viewModel.onIntent(PaymentFormIntent.Save)

        assertTrue(viewModel.state.value.isSaving)
        assertEquals(1, repository.registered.size)
        gate.complete(Unit)
    }
}
