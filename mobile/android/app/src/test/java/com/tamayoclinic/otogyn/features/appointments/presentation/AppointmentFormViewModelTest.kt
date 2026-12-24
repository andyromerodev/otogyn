package com.tamayoclinic.otogyn.features.appointments.presentation

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.appointments.FakeAppointmentRepository
import com.tamayoclinic.otogyn.features.appointments.SlotCall
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDraft
import com.tamayoclinic.otogyn.features.appointments.domain.model.Slot
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.GetAppointmentUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.GetAvailableSlotsUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListPatientOptionsUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListServicesUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.SaveAppointmentUseCase
import com.tamayoclinic.otogyn.features.appointments.presentation.form.AppointmentFormEffect
import com.tamayoclinic.otogyn.features.appointments.presentation.form.AppointmentFormIntent
import com.tamayoclinic.otogyn.features.appointments.presentation.form.AppointmentFormViewModel
import com.tamayoclinic.otogyn.features.appointments.testAppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.testPatientOption
import com.tamayoclinic.otogyn.features.appointments.testService
import com.tamayoclinic.otogyn.features.appointments.testSlot
import java.util.TimeZone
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

private val PATIENT = testPatientOption()
private val SERVICE = testService()
private val OTHER_SERVICE = testService(id = "s2", name = "Control", defaultDurationMinutes = 45, price = 80.0)
private val INACTIVE_SERVICE = testService(
    id = "s-inactive",
    name = "Servicio inactivo",
    isActive = false,
)
private val SLOT_MORNING = testSlot(startsAt = "2026-06-19T14:00:00.000Z", endsAt = "2026-06-19T14:30:00.000Z")
private val SLOT_NOON = testSlot(startsAt = "2026-06-19T17:00:00.000Z", endsAt = "2026-06-19T17:30:00.000Z")
private val SLOT_LATER_DAY = testSlot(startsAt = "2026-06-20T17:00:00.000Z", endsAt = "2026-06-20T17:30:00.000Z")
private val EDIT_APPOINTMENT = testAppointmentDetail().copy(
    id = "a1",
    patientId = "p1",
    serviceId = "s1",
    professionalId = "d1",
    startAt = "2026-06-19T15:30:00.000Z",
    endAt = "2026-06-19T16:00:00.000Z",
    agreedPrice = 150.5,
    isUrgent = true,
)
private const val OFFLINE = "Sin conexión. Revisa tu internet e inténtalo de nuevo."

@OptIn(ExperimentalCoroutinesApi::class)
class AppointmentFormViewModelTest {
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

    private fun viewModel(appointmentId: String? = null) = AppointmentFormViewModel(
        appointmentId = appointmentId,
        getAppointment = GetAppointmentUseCase(repository),
        saveAppointment = SaveAppointmentUseCase(repository),
        listPatientOptions = ListPatientOptionsUseCase(repository),
        listServices = ListServicesUseCase(repository),
        getAvailableSlots = GetAvailableSlotsUseCase(repository),
        initialDate = "2026-06-19",
    )

    private fun TestScope.send(viewModel: AppointmentFormViewModel, vararg intents: AppointmentFormIntent) {
        intents.forEach {
            viewModel.onIntent(it)
            advanceUntilIdle()
        }
    }

    private fun TestScope.readyForm(): AppointmentFormViewModel {
        repository.onAvailableSlots = { listOf(SLOT_MORNING) }
        val viewModel = viewModel()
        send(
            viewModel,
            AppointmentFormIntent.PatientSelected(PATIENT),
            AppointmentFormIntent.ServiceSelected(SERVICE),
            AppointmentFormIntent.SlotSelected(SLOT_MORNING.startsAt),
        )
        return viewModel
    }

    private suspend fun AppointmentFormViewModel.effect() = withTimeoutOrNull(100) { effects.first() }

    @Test
    fun requiresPatientServiceAndStart() = runTest(dispatcher) {
        val viewModel = viewModel()

        send(viewModel, AppointmentFormIntent.Save)
        assertEquals("Debes elegir un paciente.", viewModel.state.value.error)
        assertTrue(repository.created.isEmpty())

        send(viewModel, AppointmentFormIntent.PatientSelected(PATIENT), AppointmentFormIntent.Save)
        assertEquals("Debes elegir un servicio.", viewModel.state.value.error)
        assertTrue(repository.created.isEmpty())

        send(viewModel, AppointmentFormIntent.ServiceSelected(SERVICE), AppointmentFormIntent.Save)
        assertEquals(
            "Debes elegir una fecha y un horario disponible.",
            viewModel.state.value.error,
        )
        assertTrue(repository.created.isEmpty())

        send(viewModel, AppointmentFormIntent.SlotSelected(SLOT_MORNING.startsAt), AppointmentFormIntent.Save)
        assertEquals(1, repository.created.size)
        assertEquals(AppointmentFormEffect.Saved, viewModel.effect())
    }

    @Test
    fun changingServiceOrDateReloadsSlotsAndClearsSelection() = runTest(dispatcher) {
        repository.onAvailableSlots = { call ->
            if (call.date == "2026-06-19") listOf(SLOT_MORNING, SLOT_NOON) else listOf(SLOT_LATER_DAY)
        }
        val viewModel = viewModel()
        send(viewModel, AppointmentFormIntent.ServiceSelected(SERVICE))

        assertEquals(listOf(SlotCall("s1", "2026-06-19", null)), repository.slotCalls)
        assertEquals(listOf(SLOT_MORNING, SLOT_NOON), viewModel.state.value.slots)

        send(viewModel, AppointmentFormIntent.SlotSelected(SLOT_MORNING.startsAt))
        assertEquals(SLOT_MORNING.startsAt, viewModel.state.value.selectedSlotStartsAt)

        send(viewModel, AppointmentFormIntent.DateSelected("2026-06-20"))
        assertNull(viewModel.state.value.selectedSlotStartsAt)
        assertEquals(SlotCall("s1", "2026-06-20", null), repository.slotCalls.last())
        assertEquals(listOf(SLOT_LATER_DAY), viewModel.state.value.slots)

        send(viewModel, AppointmentFormIntent.SlotSelected(SLOT_LATER_DAY.startsAt))
        send(viewModel, AppointmentFormIntent.ServiceSelected(OTHER_SERVICE))
        assertNull(viewModel.state.value.selectedSlotStartsAt)
        assertEquals(SlotCall("s2", "2026-06-20", null), repository.slotCalls.last())
        assertEquals(3, repository.slotCalls.size)
    }

    @Test
    fun editKeepsPriceAndProfessional() = runTest(dispatcher) {
        repository.onDetail = { EDIT_APPOINTMENT }
        val viewModel = viewModel("a1")

        send(viewModel, AppointmentFormIntent.Load)
        assertEquals("150.5", viewModel.state.value.agreedPrice)
        assertEquals("2026-06-19", viewModel.state.value.date)

        send(viewModel, AppointmentFormIntent.NotesChanged("Nota editada"), AppointmentFormIntent.Save)

        assertEquals(
            AppointmentDraft(
                patientId = "p1",
                serviceId = "s1",
                agreedPrice = 150.5,
                professionalId = "d1",
                startAt = "2026-06-19T10:30",
                isUrgent = true,
                reason = "Motivo inventado",
                notes = "Nota editada",
            ),
            repository.updated.single().second,
        )
        assertEquals("a1", repository.updated.single().first)
        assertEquals(AppointmentFormEffect.Saved, viewModel.effect())
    }

    @Test
    fun editShowsCurrentTimeWhenItIsNotInTheSlots() = runTest(dispatcher) {
        repository.onDetail = { EDIT_APPOINTMENT }
        repository.onAvailableSlots = { listOf(SLOT_NOON) }
        val viewModel = viewModel("a1")

        send(viewModel, AppointmentFormIntent.Load)

        val state = viewModel.state.value
        assertEquals(EDIT_APPOINTMENT.startAt, state.selectedSlotStartsAt)
        assertEquals("Horario actual: 10:30", state.currentTimeLabel)
        assertTrue(state.keepsCurrentTime)
        assertFalse(state.slots.any { it.startsAt == EDIT_APPOINTMENT.startAt })
    }

    @Test
    fun editDoesNotShowEmptySlotsMessageWhileKeepingCurrentTime() = runTest(dispatcher) {
        repository.onDetail = { EDIT_APPOINTMENT }
        repository.onAvailableSlots = { emptyList() }
        val viewModel = viewModel("a1")

        send(viewModel, AppointmentFormIntent.Load)

        val state = viewModel.state.value
        assertTrue(state.slots.isEmpty())
        assertEquals("Horario actual: 10:30", state.currentTimeLabel)
        assertTrue(state.keepsCurrentTime)
        assertNull(state.emptySlotsMessage)
    }

    @Test
    fun currentTimeLabelIncludesTheDateWhenSelectedDateDiffers() = runTest(dispatcher) {
        repository.onDetail = { EDIT_APPOINTMENT }
        repository.onAvailableSlots = { emptyList() }
        val viewModel = viewModel("a1")
        send(viewModel, AppointmentFormIntent.Load)

        send(viewModel, AppointmentFormIntent.DateSelected("2026-06-20"))

        val state = viewModel.state.value
        assertNull(state.selectedSlotStartsAt)
        assertFalse(state.keepsCurrentTime)
        assertEquals("Horario actual: 19/06/2026 10:30", state.currentTimeLabel)
        assertEquals(
            "No hay horarios disponibles para la fecha seleccionada.",
            state.emptySlotsMessage,
        )
    }

    @Test
    fun editExcludesItselfFromSlots() = runTest(dispatcher) {
        repository.onDetail = { EDIT_APPOINTMENT }
        val viewModel = viewModel("a1")

        send(viewModel, AppointmentFormIntent.Load)
        assertEquals(listOf(SlotCall("s1", "2026-06-19", "a1")), repository.slotCalls)

        send(viewModel, AppointmentFormIntent.DateSelected("2026-06-20"))
        assertEquals(SlotCall("s1", "2026-06-20", "a1"), repository.slotCalls.last())
    }

    @Test
    fun priceMustBePositive() = runTest(dispatcher) {
        val viewModel = readyForm()

        send(viewModel, AppointmentFormIntent.PriceChanged("0"), AppointmentFormIntent.Save)
        assertEquals("El precio debe ser mayor a cero.", viewModel.state.value.error)
        assertTrue(repository.created.isEmpty())

        send(viewModel, AppointmentFormIntent.PriceChanged("-5"), AppointmentFormIntent.Save)
        assertEquals("El precio debe ser mayor a cero.", viewModel.state.value.error)
        assertTrue(repository.created.isEmpty())

        send(viewModel, AppointmentFormIntent.PriceChanged("150.5"), AppointmentFormIntent.Save)
        assertEquals(150.5, repository.created.single().agreedPrice)
    }

    @Test
    fun conflictKeepsFormAndShowsMessage() = runTest(dispatcher) {
        val message = "No puede existir una cita que choque con otra cita activa."
        repository.onCreate = { throw AppError.Validation(message) }
        val viewModel = readyForm()
        send(
            viewModel,
            AppointmentFormIntent.ReasonChanged("Motivo inventado"),
            AppointmentFormIntent.NotesChanged("Nota inventada"),
            AppointmentFormIntent.Save,
        )

        val state = viewModel.state.value
        assertEquals(message, state.error)
        assertEquals("p1", state.patientId)
        assertEquals("s1", state.serviceId)
        assertEquals(SLOT_MORNING.startsAt, state.selectedSlotStartsAt)
        assertEquals("Motivo inventado", state.reason)
        assertEquals("Nota inventada", state.notes)
        assertFalse(state.isSaving)
        assertTrue(state.hasChanges)
        assertNull(viewModel.effect())
        assertEquals(2, repository.slotCalls.size)
        assertEquals(SlotCall("s1", "2026-06-19", null), repository.slotCalls.last())

        repository.onCreate = { }
        send(viewModel, AppointmentFormIntent.Save)
        assertEquals(2, repository.created.size)
        assertEquals(AppointmentFormEffect.Saved, viewModel.effect())
    }

    @Test
    fun conflictReloadsSlotsAndClearsSelectionWhenItIsGone() = runTest(dispatcher) {
        val currentSlot = testSlot(
            startsAt = EDIT_APPOINTMENT.startAt,
            endsAt = EDIT_APPOINTMENT.endAt,
        )
        val message = "La franja seleccionada no esta disponible."
        repository.onDetail = { EDIT_APPOINTMENT }
        repository.onAvailableSlots = { listOf(currentSlot, SLOT_NOON) }
        val viewModel = viewModel("a1")
        send(
            viewModel,
            AppointmentFormIntent.Load,
            AppointmentFormIntent.SlotSelected(SLOT_NOON.startsAt),
            AppointmentFormIntent.NotesChanged("Nota editada"),
        )
        assertEquals(1, repository.slotCalls.size)

        repository.onAvailableSlots = { listOf(currentSlot) }
        repository.onUpdate = { _, _ -> throw AppError.Validation(message) }
        send(viewModel, AppointmentFormIntent.Save)

        val state = viewModel.state.value
        assertEquals(
            listOf(
                SlotCall("s1", "2026-06-19", "a1"),
                SlotCall("s1", "2026-06-19", "a1"),
            ),
            repository.slotCalls,
        )
        assertEquals(message, state.error)
        assertEquals(listOf(currentSlot), state.slots)
        assertNull(state.selectedSlotStartsAt)
        assertEquals("p1", state.patientId)
        assertEquals("s1", state.serviceId)
        assertEquals("150.5", state.agreedPrice)
        assertEquals("Nota editada", state.notes)
        assertFalse(state.isSaving)
        assertTrue(state.hasChanges)
        assertNull(viewModel.effect())
    }

    @Test
    fun rejectedSaveKeepsCurrentTimeSelected() = runTest(dispatcher) {
        val currentSlot = testSlot(
            startsAt = EDIT_APPOINTMENT.startAt,
            endsAt = EDIT_APPOINTMENT.endAt,
        )
        val message = "La franja seleccionada no esta disponible."
        repository.onDetail = { EDIT_APPOINTMENT }
        repository.onAvailableSlots = { listOf(currentSlot) }
        val viewModel = viewModel("a1")
        send(viewModel, AppointmentFormIntent.Load, AppointmentFormIntent.NotesChanged("Nota editada"))

        repository.onAvailableSlots = { listOf(SLOT_NOON) }
        repository.onUpdate = { _, _ -> throw AppError.Validation(message) }
        send(viewModel, AppointmentFormIntent.Save)

        val state = viewModel.state.value
        assertEquals(message, state.error)
        assertEquals(listOf(SLOT_NOON), state.slots)
        assertEquals(EDIT_APPOINTMENT.startAt, state.selectedSlotStartsAt)
        assertTrue(state.keepsCurrentTime)
        assertEquals("Nota editada", state.notes)
    }

    @Test
    fun tappingCurrentTimeSelectsItAgain() = runTest(dispatcher) {
        repository.onDetail = { EDIT_APPOINTMENT }
        repository.onAvailableSlots = { listOf(SLOT_NOON) }
        val viewModel = viewModel("a1")
        send(viewModel, AppointmentFormIntent.Load)
        send(viewModel, AppointmentFormIntent.SlotSelected(SLOT_NOON.startsAt))
        assertEquals(SLOT_NOON.startsAt, viewModel.state.value.selectedSlotStartsAt)
        assertFalse(viewModel.state.value.keepsCurrentTime)

        send(viewModel, AppointmentFormIntent.CurrentTimeSelected)
        assertEquals(EDIT_APPOINTMENT.startAt, viewModel.state.value.selectedSlotStartsAt)
        assertTrue(viewModel.state.value.keepsCurrentTime)

        send(viewModel, AppointmentFormIntent.DateSelected("2026-06-20"))
        assertNull(viewModel.state.value.selectedSlotStartsAt)
        send(viewModel, AppointmentFormIntent.CurrentTimeSelected)
        assertEquals("2026-06-19", viewModel.state.value.date)
        assertEquals(EDIT_APPOINTMENT.startAt, viewModel.state.value.selectedSlotStartsAt)
        assertTrue(viewModel.state.value.keepsCurrentTime)
        assertEquals(SlotCall("s1", "2026-06-19", "a1"), repository.slotCalls.last())
    }

    @Test
    fun startIsSentInLimaTime() = runTest(dispatcher) {
        val previous = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
        try {
            val limaSlot = SLOT_MORNING.copy(startsAt = "2026-06-19T15:30:00.000Z")
            repository.onAvailableSlots = { listOf(limaSlot) }
            val viewModel = viewModel()
            send(
                viewModel,
                AppointmentFormIntent.PatientSelected(PATIENT),
                AppointmentFormIntent.ServiceSelected(SERVICE),
                AppointmentFormIntent.SlotSelected(limaSlot.startsAt),
                AppointmentFormIntent.Save,
            )
            assertEquals("2026-06-19T10:30", repository.created.single().startAt)

            repository.onDetail = { EDIT_APPOINTMENT }
            repository.onAvailableSlots = { listOf(testSlot(startsAt = "2026-06-19T15:30:00.000Z")) }
            val edit = viewModel("a1")
            send(edit, AppointmentFormIntent.Load, AppointmentFormIntent.Save)
            assertEquals("2026-06-19", edit.state.value.date)
            assertEquals("2026-06-19T10:30", repository.updated.single().second.startAt)
        } finally {
            TimeZone.setDefault(previous)
        }
    }

    @Test
    fun showsSkeletonWhileLoadingAppointmentToEdit() = runTest(dispatcher) {
        repository.onDetail = {
            delay(1_000)
            EDIT_APPOINTMENT
        }
        val viewModel = viewModel("a1")

        viewModel.onIntent(AppointmentFormIntent.Load)
        assertTrue(viewModel.state.value.showSkeleton)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.showSkeleton)
        assertTrue(viewModel.state.value.isReady)
    }

    @Test
    fun hidesSkeletonForNewAppointment() = runTest(dispatcher) {
        val viewModel = viewModel()

        send(viewModel, AppointmentFormIntent.Load)

        assertFalse(viewModel.state.value.showSkeleton)
        assertTrue(viewModel.state.value.isReady)
    }

    @Test
    fun loadFailureBlocksSaveAndAllowsRetry() = runTest(dispatcher) {
        repository.onDetail = { throw AppError.Network }
        val viewModel = viewModel("a1")

        send(viewModel, AppointmentFormIntent.Load, AppointmentFormIntent.Save)

        assertFalse(viewModel.state.value.isReady)
        assertEquals(OFFLINE, viewModel.state.value.error)
        assertTrue(repository.updated.isEmpty())
        assertTrue(repository.created.isEmpty())

        repository.onDetail = { EDIT_APPOINTMENT }
        send(viewModel, AppointmentFormIntent.Load)

        assertTrue(viewModel.state.value.isReady)
        assertNull(viewModel.state.value.error)
        assertFalse(viewModel.state.value.showSkeleton)
    }

    @Test
    fun slotsShowLoadingWhileLoading() = runTest(dispatcher) {
        repository.onAvailableSlots = {
            delay(1_000)
            listOf(SLOT_MORNING)
        }
        val viewModel = viewModel()

        viewModel.onIntent(AppointmentFormIntent.ServiceSelected(SERVICE))
        runCurrent()
        assertTrue(viewModel.state.value.isLoadingSlots)
        assertTrue(viewModel.state.value.slots.isEmpty())

        advanceUntilIdle()
        assertFalse(viewModel.state.value.isLoadingSlots)
        assertEquals(listOf(SLOT_MORNING), viewModel.state.value.slots)
    }

    @Test
    fun staleSlotsResponseIsIgnored() = runTest(dispatcher) {
        repository.onAvailableSlots = { call ->
            if (call.date == "2026-06-19") {
                withContext(NonCancellable) { delay(1_000) }
                listOf(SLOT_MORNING)
            } else {
                listOf(SLOT_NOON)
            }
        }
        val viewModel = viewModel()

        viewModel.onIntent(AppointmentFormIntent.ServiceSelected(SERVICE))
        runCurrent()
        assertEquals(1, repository.slotCalls.size)

        viewModel.onIntent(AppointmentFormIntent.DateSelected("2026-06-20"))
        runCurrent()
        assertEquals(2, repository.slotCalls.size)
        assertEquals(SlotCall("s1", "2026-06-20", null), repository.slotCalls.last())
        assertEquals(listOf(SLOT_NOON), viewModel.state.value.slots)

        advanceTimeBy(1_001)
        advanceUntilIdle()
        assertEquals(listOf(SLOT_NOON), viewModel.state.value.slots)
        assertEquals("2026-06-20", viewModel.state.value.date)
        assertFalse(viewModel.state.value.isLoadingSlots)
    }

    @Test
    fun selectingServiceDefaultsPrice() = runTest(dispatcher) {
        repository.onListServices = { listOf(SERVICE, OTHER_SERVICE) }
        val viewModel = viewModel()

        send(
            viewModel,
            AppointmentFormIntent.ServicePickerOpened,
            AppointmentFormIntent.ServiceSelected(SERVICE),
        )
        assertEquals("120", viewModel.state.value.agreedPrice)

        send(viewModel, AppointmentFormIntent.ServiceSelected(OTHER_SERVICE))
        assertEquals("80", viewModel.state.value.agreedPrice)

        send(
            viewModel,
            AppointmentFormIntent.PriceChanged("90"),
            AppointmentFormIntent.ServiceSelected(SERVICE),
        )
        assertEquals("90", viewModel.state.value.agreedPrice)
    }

    @Test
    fun hasChangesOnlyWhenAFieldDiffers() = runTest(dispatcher) {
        val newForm = viewModel()
        assertFalse(newForm.state.value.hasChanges)
        send(newForm, AppointmentFormIntent.UrgentChanged(true))
        assertTrue(newForm.state.value.hasChanges)
        send(newForm, AppointmentFormIntent.UrgentChanged(false))
        assertFalse(newForm.state.value.hasChanges)

        repository.onDetail = { EDIT_APPOINTMENT }
        val edit = viewModel("a1")
        send(edit, AppointmentFormIntent.Load)
        assertFalse(edit.state.value.hasChanges)
        send(edit, AppointmentFormIntent.NotesChanged("Otra nota"))
        assertTrue(edit.state.value.hasChanges)
        send(edit, AppointmentFormIntent.NotesChanged("Nota inventada"))
        assertFalse(edit.state.value.hasChanges)
    }

    @Test
    fun saveTwiceSavesOnce() = runTest(dispatcher) {
        repository.onCreate = { delay(1_000) }
        val viewModel = readyForm()

        viewModel.onIntent(AppointmentFormIntent.Save)
        assertTrue(viewModel.state.value.isSaving)
        send(viewModel, AppointmentFormIntent.Save)
        send(viewModel, AppointmentFormIntent.Save)

        assertEquals(1, repository.created.size)
        assertTrue(viewModel.state.value.isSaving)
        assertEquals(AppointmentFormEffect.Saved, viewModel.effect())
    }

    @Test
    fun fieldChangesWhileSavingIgnored() = runTest(dispatcher) {
        repository.onCreate = { delay(1_000) }
        val viewModel = readyForm()
        viewModel.onIntent(AppointmentFormIntent.Save)
        val saving = viewModel.state.value

        viewModel.onIntent(AppointmentFormIntent.PatientSelected(testPatientOption(id = "p2")))
        viewModel.onIntent(AppointmentFormIntent.ServiceSelected(OTHER_SERVICE))
        viewModel.onIntent(AppointmentFormIntent.PriceChanged("999"))
        viewModel.onIntent(AppointmentFormIntent.DateSelected("2026-06-20"))
        viewModel.onIntent(AppointmentFormIntent.SlotSelected(SLOT_NOON.startsAt))
        viewModel.onIntent(AppointmentFormIntent.UrgentChanged(true))
        viewModel.onIntent(AppointmentFormIntent.ReasonChanged("Otro"))
        viewModel.onIntent(AppointmentFormIntent.NotesChanged("Otra nota"))

        assertEquals(saving, viewModel.state.value)
        advanceUntilIdle()
    }

    @Test
    fun inactiveServicesAreNotOffered() = runTest(dispatcher) {
        repository.onListServices = { listOf(SERVICE, INACTIVE_SERVICE) }
        val viewModel = viewModel()

        send(viewModel, AppointmentFormIntent.ServicePickerOpened)

        val state = viewModel.state.value
        assertTrue(state.isServicePickerOpen)
        assertEquals(listOf(SERVICE), state.serviceOptions)
    }

    @Test
    fun editKeepsInactiveCurrentServiceVisible() = runTest(dispatcher) {
        repository.onDetail = {
            EDIT_APPOINTMENT.copy(serviceId = "s-inactive", serviceName = "Servicio inactivo")
        }
        repository.onListServices = { listOf(INACTIVE_SERVICE, SERVICE) }
        val viewModel = viewModel("a1")
        send(viewModel, AppointmentFormIntent.Load)
        assertEquals("s-inactive", viewModel.state.value.serviceId)
        assertEquals("Servicio inactivo", viewModel.state.value.serviceName)

        send(viewModel, AppointmentFormIntent.ServicePickerOpened)

        assertEquals(listOf(SERVICE), viewModel.state.value.serviceOptions)
        assertEquals("s-inactive", viewModel.state.value.serviceId)
        assertEquals("Servicio inactivo", viewModel.state.value.serviceName)
    }

    @Test
    fun editWithInactiveServiceUpdatesDefaultPriceWhenSwitchingService() = runTest(dispatcher) {
        repository.onDetail = {
            EDIT_APPOINTMENT.copy(
                serviceId = "s-inactive",
                serviceName = "Servicio inactivo",
                agreedPrice = 120.0,
            )
        }
        repository.onListServices = { listOf(INACTIVE_SERVICE, SERVICE, OTHER_SERVICE) }
        val viewModel = viewModel("a1")
        send(viewModel, AppointmentFormIntent.Load)
        send(viewModel, AppointmentFormIntent.ServicePickerOpened)
        assertEquals(listOf(SERVICE, OTHER_SERVICE), viewModel.state.value.serviceOptions)

        send(viewModel, AppointmentFormIntent.ServiceSelected(OTHER_SERVICE))

        assertEquals("s2", viewModel.state.value.serviceId)
        assertEquals("80", viewModel.state.value.agreedPrice)
    }

    @Test
    fun editWithInactiveServiceKeepsCustomPriceWhenSwitchingService() = runTest(dispatcher) {
        repository.onDetail = {
            EDIT_APPOINTMENT.copy(
                serviceId = "s-inactive",
                serviceName = "Servicio inactivo",
                agreedPrice = 150.5,
            )
        }
        repository.onListServices = { listOf(INACTIVE_SERVICE, SERVICE, OTHER_SERVICE) }
        val viewModel = viewModel("a1")
        send(viewModel, AppointmentFormIntent.Load)
        send(viewModel, AppointmentFormIntent.ServicePickerOpened)

        send(viewModel, AppointmentFormIntent.ServiceSelected(OTHER_SERVICE))

        assertEquals("s2", viewModel.state.value.serviceId)
        assertEquals("150.5", viewModel.state.value.agreedPrice)
    }

    @Test
    fun searchingBeforeTheFirstServiceLoadStillUpdatesTheDefaultPrice() = runTest(dispatcher) {
        repository.onDetail = { EDIT_APPOINTMENT.copy(agreedPrice = 120.0) }
        repository.onListServices = { search ->
            listOf(SERVICE, OTHER_SERVICE).filter { it.name.contains(search) }
        }
        val viewModel = viewModel("a1")
        send(viewModel, AppointmentFormIntent.Load)

        viewModel.onIntent(AppointmentFormIntent.ServicePickerOpened)
        send(viewModel, AppointmentFormIntent.ServiceSearchChanged("Control"))
        send(viewModel, AppointmentFormIntent.ServiceSelected(OTHER_SERVICE))

        assertEquals("80", viewModel.state.value.agreedPrice)
    }

    @Test
    fun patientPickerSearchesByDebouncedQuery() = runTest(dispatcher) {
        repository.onListPatients = { search ->
            listOf(testPatientOption(id = "p-${search.ifEmpty { "all" }}"))
        }
        val viewModel = viewModel()

        viewModel.onIntent(AppointmentFormIntent.PatientPickerOpened)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.isPatientPickerOpen)
        assertEquals(listOf(""), repository.patientSearches)

        viewModel.onIntent(AppointmentFormIntent.PatientSearchChanged("an"))
        advanceTimeBy(299)
        runCurrent()
        assertEquals(1, repository.patientSearches.size)

        advanceTimeBy(2)
        advanceUntilIdle()
        assertEquals(listOf("", "an"), repository.patientSearches)
        assertEquals(listOf("p-an"), viewModel.state.value.patientOptions.map { it.id })

        viewModel.onIntent(AppointmentFormIntent.PatientSelected(PATIENT))
        assertFalse(viewModel.state.value.isPatientPickerOpen)
        assertEquals("p1", viewModel.state.value.patientId)
        assertEquals("Paciente Ficticio", viewModel.state.value.patientName)
    }
}
