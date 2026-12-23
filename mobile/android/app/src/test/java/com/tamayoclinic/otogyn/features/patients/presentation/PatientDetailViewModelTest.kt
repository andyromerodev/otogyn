package com.tamayoclinic.otogyn.features.patients.presentation

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.patients.FakePatientRepository
import com.tamayoclinic.otogyn.features.patients.domain.usecase.GetPatientDetailUseCase
import com.tamayoclinic.otogyn.features.patients.presentation.detail.PatientDetailEffect
import com.tamayoclinic.otogyn.features.patients.presentation.detail.PatientDetailIntent
import com.tamayoclinic.otogyn.features.patients.presentation.detail.PatientDetailViewModel
import com.tamayoclinic.otogyn.features.patients.testPatient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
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
class PatientDetailViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakePatientRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(hasUrgentAppointment: Boolean = false) =
        PatientDetailViewModel("7", hasUrgentAppointment, GetPatientDetailUseCase(repository))

    private fun TestScope.load(viewModel: PatientDetailViewModel) {
        viewModel.onIntent(PatientDetailIntent.Load)
        advanceUntilIdle()
    }

    @Test
    fun detail_load_showsPatient() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onIntent(PatientDetailIntent.Load)
        assertTrue(viewModel.state.value.isLoading)
        advanceUntilIdle()

        assertEquals(listOf("7"), repository.detailCalls)
        assertEquals(testPatient("7"), viewModel.state.value.patient)
        assertFalse(viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun detail_failure_showsError() = runTest(dispatcher) {
        repository.onDetail = { throw AppError.Server }
        val viewModel = viewModel()

        load(viewModel)

        assertEquals("Ocurrió un error en el servidor. Inténtalo de nuevo.", viewModel.state.value.error)
        assertNull(viewModel.state.value.patient)
        assertFalse(viewModel.state.value.isLoading)

        repository.onDetail = { testPatient(it) }
        load(viewModel)

        assertEquals(testPatient("7"), viewModel.state.value.patient)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun detail_unknownPatient_showsNotFound() = runTest(dispatcher) {
        repository.onDetail = { throw AppError.NotFound }
        val viewModel = viewModel()

        load(viewModel)

        assertEquals("No encontramos este paciente.", viewModel.state.value.error)
    }

    @Test
    fun detail_offline_showsMessage() = runTest(dispatcher) {
        repository.onDetail = { throw AppError.Network }
        val viewModel = viewModel()

        load(viewModel)

        assertEquals(
            "Sin conexión. Revisa tu internet e inténtalo de nuevo.",
            viewModel.state.value.error,
        )
    }

    @Test
    fun detail_loadAgain_cancelsThePreviousLoad() = runTest(dispatcher) {
        // The first answer would arrive last.
        repository.onDetail = {
            if (repository.detailCalls.size == 1) {
                delay(1_000)
                testPatient(it).copy(phone = "old")
            } else {
                testPatient(it).copy(phone = "new")
            }
        }
        val viewModel = viewModel()

        viewModel.onIntent(PatientDetailIntent.Load)
        runCurrent()
        load(viewModel)

        assertEquals(2, repository.detailCalls.size)
        assertEquals("new", viewModel.state.value.patient?.phone)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun detail_reloadFailure_keepsPatientUnlessNotFound() = runTest(dispatcher) {
        val viewModel = viewModel()
        load(viewModel)

        repository.onDetail = { throw AppError.Network }
        load(viewModel)
        assertEquals(testPatient("7"), viewModel.state.value.patient)

        repository.onDetail = { throw AppError.NotFound }
        load(viewModel)
        assertNull(viewModel.state.value.patient)
        assertEquals("No encontramos este paciente.", viewModel.state.value.error)
    }

    @Test
    fun detail_keepsUrgentAppointmentOfTheList() = runTest(dispatcher) {
        val viewModel = viewModel(hasUrgentAppointment = true)

        load(viewModel)

        assertEquals(true, viewModel.state.value.patient?.hasUrgentAppointment)
    }

    @Test
    fun detail_reload_showsTheNewData() = runTest(dispatcher) {
        val viewModel = viewModel()
        load(viewModel)

        repository.onDetail = { testPatient(it).copy(phone = "999 999 999") }
        load(viewModel)

        assertEquals("999 999 999", viewModel.state.value.patient?.phone)
    }

    @Test
    fun detail_showsSkeletonOnFirstLoad() = runTest(dispatcher) {
        repository.onDetail = {
            delay(1_000)
            testPatient(it)
        }
        val viewModel = viewModel()

        viewModel.onIntent(PatientDetailIntent.Load)
        assertTrue(viewModel.state.value.showSkeleton)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals(testPatient("7"), viewModel.state.value.patient)
    }

    @Test
    fun detail_hidesSkeletonWhileKeepingPatientOnReload() = runTest(dispatcher) {
        val viewModel = viewModel()
        load(viewModel)
        repository.onDetail = {
            delay(1_000)
            testPatient(it).copy(phone = "new")
        }

        viewModel.onIntent(PatientDetailIntent.Load)
        assertTrue(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals(testPatient("7"), viewModel.state.value.patient)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals("new", viewModel.state.value.patient?.phone)
    }

    @Test
    fun detail_hidesSkeletonOnFailure() = runTest(dispatcher) {
        repository.onDetail = { throw AppError.Server }
        val viewModel = viewModel()

        load(viewModel)

        assertFalse(viewModel.state.value.showSkeleton)
        assertNull(viewModel.state.value.patient)
        assertEquals(
            "Ocurrió un error en el servidor. Inténtalo de nuevo.",
            viewModel.state.value.error,
        )
    }

    @Test
    fun detail_editClicked_emitsOpenEditOnlyWithPatient() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onIntent(PatientDetailIntent.EditClicked)
        assertNull(withTimeoutOrNull(100) { viewModel.effects.first() })

        load(viewModel)
        viewModel.onIntent(PatientDetailIntent.EditClicked)

        assertEquals(
            PatientDetailEffect.OpenEdit("7"),
            withTimeoutOrNull(100) { viewModel.effects.first() },
        )
    }
}
