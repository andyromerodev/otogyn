package com.tamayoclinic.otogyn.features.patients.presentation

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.patients.FakePatientRepository
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientInput
import com.tamayoclinic.otogyn.features.patients.domain.usecase.CreatePatientUseCase
import com.tamayoclinic.otogyn.features.patients.domain.usecase.GetPatientDetailUseCase
import com.tamayoclinic.otogyn.features.patients.domain.usecase.UpdatePatientUseCase
import com.tamayoclinic.otogyn.features.patients.presentation.form.PatientFormEffect
import com.tamayoclinic.otogyn.features.patients.presentation.form.PatientFormIntent
import com.tamayoclinic.otogyn.features.patients.presentation.form.PatientFormViewModel
import com.tamayoclinic.otogyn.features.patients.presentation.form.birthDateFromPickerMillis
import com.tamayoclinic.otogyn.features.patients.presentation.form.pickerMillisFromBirthDate
import com.tamayoclinic.otogyn.features.patients.testPatient
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.TimeZone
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

private val STORED = testPatient("7").copy(
    fullName = "Paciente Ficticio",
    phone = "000 000 000",
    email = "ficticio@example.test",
    birthDate = LocalDate.of(1990, 3, 1),
    documentId = "00000000",
    administrativeNotes = "Nota inventada",
    isUrgent = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
class PatientFormViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakePatientRepository().apply { onDetail = { STORED } }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(patientId: String? = null) = PatientFormViewModel(
        patientId,
        GetPatientDetailUseCase(repository),
        CreatePatientUseCase(repository),
        UpdatePatientUseCase(repository),
    )

    private fun TestScope.send(viewModel: PatientFormViewModel, vararg intents: PatientFormIntent) {
        // Each intent waits for the previous one, as a user would for the form to load.
        intents.forEach {
            viewModel.onIntent(it)
            advanceUntilIdle()
        }
    }

    private fun TestScope.filled(): PatientFormViewModel = viewModel().also {
        send(
            it,
            PatientFormIntent.Load,
            PatientFormIntent.FullNameChanged("Paciente Ficticio"),
            PatientFormIntent.PhoneChanged("000 000 000"),
        )
    }

    private suspend fun PatientFormViewModel.effect() = withTimeoutOrNull(100) { effects.first() }

    @Test
    fun form_create_callsCreate_andEmitsSaved() = runTest(dispatcher) {
        val viewModel = filled()

        send(viewModel, PatientFormIntent.Save)

        assertEquals(
            listOf(PatientInput("Paciente Ficticio", "000 000 000", null, null, null, null, false)),
            repository.created,
        )
        assertTrue(repository.updated.isEmpty())
        assertTrue(repository.detailCalls.isEmpty())
        assertEquals(PatientFormEffect.Saved("new"), viewModel.effect())
    }

    @Test
    fun form_create_isReadyFromTheStart() {
        assertTrue(viewModel().state.value.isReady)
        assertFalse(viewModel("7").state.value.isReady)
    }

    @Test
    fun form_edit_callsUpdate_andEmitsSaved() = runTest(dispatcher) {
        val viewModel = viewModel("7")

        send(viewModel, PatientFormIntent.Load, PatientFormIntent.Save)

        assertEquals("7", repository.updated.single().first)
        assertTrue(repository.created.isEmpty())
        assertEquals(PatientFormEffect.Saved("7"), viewModel.effect())
    }

    @Test
    fun form_edit_changingPhone_keepsOtherFields() = runTest(dispatcher) {
        val viewModel = viewModel("7")

        send(
            viewModel,
            PatientFormIntent.Load,
            PatientFormIntent.PhoneChanged("111 111 111"),
            PatientFormIntent.Save,
        )

        assertEquals(
            PatientInput(
                fullName = "Paciente Ficticio",
                phone = "111 111 111",
                email = "ficticio@example.test",
                birthDate = LocalDate.of(1990, 3, 1),
                documentId = "00000000",
                administrativeNotes = "Nota inventada",
                isUrgent = true,
            ),
            repository.updated.single().second,
        )
    }

    @Test
    fun form_edit_loadFailure_blocksSave() = runTest(dispatcher) {
        repository.onDetail = { throw AppError.NotFound }
        val viewModel = viewModel("7")

        send(viewModel, PatientFormIntent.Load, PatientFormIntent.Save)

        assertFalse(viewModel.state.value.isReady)
        assertEquals("No encontramos este paciente.", viewModel.state.value.error)
        assertTrue(repository.updated.isEmpty())
        assertTrue(repository.created.isEmpty())

        repository.onDetail = { STORED }
        send(viewModel, PatientFormIntent.Load)

        assertTrue(viewModel.state.value.isReady)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun form_edit_loadAgain_keepsTypedValues() = runTest(dispatcher) {
        val viewModel = viewModel("7")

        send(
            viewModel,
            PatientFormIntent.Load,
            PatientFormIntent.PhoneChanged("111 111 111"),
            PatientFormIntent.Load,
        )

        assertEquals("111 111 111", viewModel.state.value.phone)
        assertEquals(1, repository.detailCalls.size)
    }

    @Test
    fun form_save_twice_savesOnce() = runTest(dispatcher) {
        repository.onSave = {
            delay(100)
            testPatient(it)
        }
        val viewModel = filled()

        viewModel.onIntent(PatientFormIntent.Save)
        assertTrue(viewModel.state.value.isSaving)
        send(viewModel, PatientFormIntent.Save)
        // Also between the save and the navigation away.
        send(viewModel, PatientFormIntent.Save)

        assertEquals(1, repository.created.size)
        assertTrue(viewModel.state.value.isSaving)
    }

    @Test
    fun form_save_failure_keepsTypedValues() = runTest(dispatcher) {
        repository.onSave = { throw AppError.Network }
        val viewModel = filled()

        send(viewModel, PatientFormIntent.Save)

        val state = viewModel.state.value
        assertEquals("Paciente Ficticio", state.fullName)
        assertEquals("000 000 000", state.phone)
        assertFalse(state.isSaving)
        assertTrue(state.hasChanges)
        assertEquals("Sin conexión. Revisa tu internet e inténtalo de nuevo.", state.error)
        assertNull(viewModel.effect())
    }

    @Test
    fun form_save_invalidInput_showsValidationMessage() = runTest(dispatcher) {
        val viewModel = viewModel()

        send(viewModel, PatientFormIntent.Load, PatientFormIntent.Save)

        assertEquals("El nombre debe tener entre 3 y 180 caracteres.", viewModel.state.value.error)
        assertFalse(viewModel.state.value.isSaving)
        assertTrue(repository.created.isEmpty())
    }

    @Test
    fun form_hasChanges_onlyWhenAFieldDiffers() = runTest(dispatcher) {
        val viewModel = viewModel("7")
        send(viewModel, PatientFormIntent.Load)
        assertFalse(viewModel.state.value.hasChanges)

        send(viewModel, PatientFormIntent.UrgentChanged(false))
        assertTrue(viewModel.state.value.hasChanges)

        send(viewModel, PatientFormIntent.UrgentChanged(true))
        assertFalse(viewModel.state.value.hasChanges)

        send(viewModel, PatientFormIntent.BirthDateChanged(null))
        assertTrue(viewModel.state.value.hasChanges)
    }

    @Test
    fun form_showsSkeletonWhileLoadingPatientToEdit() = runTest(dispatcher) {
        repository.onDetail = {
            delay(1_000)
            STORED
        }
        val viewModel = viewModel("7")

        viewModel.onIntent(PatientFormIntent.Load)
        assertTrue(viewModel.state.value.showSkeleton)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.showSkeleton)
        assertTrue(viewModel.state.value.isReady)
    }

    @Test
    fun form_hidesSkeletonForNewPatient() = runTest(dispatcher) {
        val viewModel = viewModel()

        send(viewModel, PatientFormIntent.Load)

        assertFalse(viewModel.state.value.showSkeleton)
        assertTrue(viewModel.state.value.isReady)
    }

    @Test
    fun form_hidesSkeletonOnLoadFailure() = runTest(dispatcher) {
        repository.onDetail = { throw AppError.Network }
        val viewModel = viewModel("7")

        send(viewModel, PatientFormIntent.Load)

        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals(
            "Sin conexión. Revisa tu internet e inténtalo de nuevo.",
            viewModel.state.value.error,
        )
    }

    @Test
    fun form_birthDate_inLima_doesNotShift() = runTest(dispatcher) {
        val previous = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/Lima"))
        try {
            // What the Material picker reports for 1 March 1990.
            val millis = LocalDate.of(1990, 3, 1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            val viewModel = filled()

            send(
                viewModel,
                PatientFormIntent.BirthDateChanged(birthDateFromPickerMillis(millis)),
                PatientFormIntent.Save,
            )

            assertEquals("1990-03-01", repository.created.single().birthDate.toString())
            assertEquals(millis, pickerMillisFromBirthDate(LocalDate.of(1990, 3, 1)))
        } finally {
            TimeZone.setDefault(previous)
        }
    }
}
