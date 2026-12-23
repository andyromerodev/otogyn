package com.tamayoclinic.otogyn.features.calendar.presentation

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.calendar.FakeCalendarRepository
import com.tamayoclinic.otogyn.features.calendar.domain.usecase.GetCalendarDayUseCase
import com.tamayoclinic.otogyn.features.calendar.domain.usecase.GetCalendarMonthUseCase
import com.tamayoclinic.otogyn.features.calendar.testCalendarAppointment
import com.tamayoclinic.otogyn.features.calendar.testCalendarDay
import com.tamayoclinic.otogyn.features.calendar.testCalendarMonth
import com.tamayoclinic.otogyn.features.calendar.testCalendarMonthDay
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
class CalendarViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeCalendarRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(initialDate: String = "2026-06-19") = CalendarViewModel(
        getCalendarMonth = GetCalendarMonthUseCase(repository),
        getCalendarDay = GetCalendarDayUseCase(repository),
        initialDate = initialDate,
    )

    private fun TestScope.send(viewModel: CalendarViewModel, vararg intents: CalendarIntent) {
        intents.forEach {
            viewModel.onIntent(it)
            advanceUntilIdle()
        }
    }

    @Test
    fun opensOnToday() = runTest(dispatcher) {
        val month = testCalendarMonth(selectedDate = "2026-06-19")
        val day = testCalendarDay(date = "2026-06-19")
        repository.onMonth = { month }
        repository.onDay = { day }
        val viewModel = viewModel()

        viewModel.onIntent(CalendarIntent.Load)
        assertTrue(viewModel.state.value.showMonthSkeleton)
        assertTrue(viewModel.state.value.showDaySkeleton)
        advanceUntilIdle()

        assertEquals("2026-06-19", viewModel.state.value.selectedDate)
        assertEquals(listOf("2026-06-19"), repository.monthCalls)
        assertEquals(listOf("2026-06-19"), repository.dayCalls)
        assertEquals(month, viewModel.state.value.month)
        assertEquals(day, viewModel.state.value.day)
        assertFalse(viewModel.state.value.showMonthSkeleton)
        assertFalse(viewModel.state.value.showDaySkeleton)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun selectingDayLoadsItsAgenda() = runTest(dispatcher) {
        val viewModel = viewModel()
        send(viewModel, CalendarIntent.Load)
        val nextDay = testCalendarDay(
            date = "2026-06-20",
            appointments = listOf(testCalendarAppointment(id = "a9")),
        )
        repository.onDay = { nextDay }

        viewModel.onIntent(CalendarIntent.DaySelected("2026-06-20"))
        assertTrue(viewModel.state.value.showDaySkeleton)
        assertEquals("2026-06-20", viewModel.state.value.selectedDate)
        advanceUntilIdle()

        assertEquals(listOf("2026-06-19"), repository.monthCalls)
        assertEquals(listOf("2026-06-19", "2026-06-20"), repository.dayCalls)
        assertEquals(nextDay, viewModel.state.value.day)
        assertFalse(viewModel.state.value.showDaySkeleton)
        assertFalse(viewModel.state.value.isLoadingDay)
    }

    @Test
    fun changingMonthKeepsDaySelectionValid() = runTest(dispatcher) {
        val viewModel = viewModel(initialDate = "2026-01-31")
        send(viewModel, CalendarIntent.Load)

        send(viewModel, CalendarIntent.NextMonth)

        assertEquals("2026-02-28", viewModel.state.value.selectedDate)
        assertEquals(listOf("2026-01-31", "2026-02-28"), repository.monthCalls)
        assertEquals(listOf("2026-01-31", "2026-02-28"), repository.dayCalls)
        assertEquals("2026-02-28", viewModel.state.value.month?.selectedDate)
        assertEquals("2026-02-28", viewModel.state.value.day?.date)
        assertFalse(viewModel.state.value.showMonthSkeleton)
        assertFalse(viewModel.state.value.showDaySkeleton)
    }

    @Test
    fun staleDayResponseIsIgnored() = runTest(dispatcher) {
        val viewModel = viewModel()
        send(viewModel, CalendarIntent.Load)
        val staleDay = testCalendarDay(
            date = "2026-06-20",
            appointments = listOf(testCalendarAppointment(id = "stale")),
        )
        val freshDay = testCalendarDay(
            date = "2026-06-21",
            appointments = listOf(testCalendarAppointment(id = "fresh")),
        )
        repository.onDay = { date ->
            if (date == "2026-06-20") {
                withContext(NonCancellable) { delay(1_000) }
                staleDay
            } else {
                freshDay
            }
        }

        viewModel.onIntent(CalendarIntent.DaySelected("2026-06-20"))
        runCurrent()
        assertTrue(viewModel.state.value.isLoadingDay)
        viewModel.onIntent(CalendarIntent.DaySelected("2026-06-21"))
        runCurrent()
        assertEquals(listOf("2026-06-19", "2026-06-20", "2026-06-21"), repository.dayCalls)
        assertEquals("2026-06-21", viewModel.state.value.day?.date)

        advanceTimeBy(1_001)
        advanceUntilIdle()

        assertEquals("2026-06-21", viewModel.state.value.day?.date)
        assertEquals("2026-06-21", viewModel.state.value.selectedDate)
        assertFalse(viewModel.state.value.isLoadingDay)
    }

    @Test
    fun nonWorkdayShowsItsMessage() = runTest(dispatcher) {
        repository.onDay = { testCalendarDay(date = it, isWorkday = false) }
        val viewModel = viewModel()

        send(viewModel, CalendarIntent.Load)

        val state = viewModel.state.value
        assertFalse(state.day!!.isWorkday)
        assertEquals("No es día laborable.", state.emptyDayMessage)
    }

    @Test
    fun tabShownLoadsWhenEmpty() = runTest(dispatcher) {
        val month = testCalendarMonth(selectedDate = "2026-06-19")
        val day = testCalendarDay(date = "2026-06-19")
        repository.onMonth = {
            delay(1_000)
            month
        }
        repository.onDay = {
            delay(1_000)
            day
        }
        val viewModel = viewModel()

        viewModel.onIntent(CalendarIntent.TabShown)
        assertTrue(viewModel.state.value.showMonthSkeleton)
        assertTrue(viewModel.state.value.showDaySkeleton)
        advanceUntilIdle()

        assertEquals(listOf("2026-06-19"), repository.monthCalls)
        assertEquals(listOf("2026-06-19"), repository.dayCalls)
        assertEquals(month, viewModel.state.value.month)
        assertEquals(day, viewModel.state.value.day)
        assertFalse(viewModel.state.value.showMonthSkeleton)
        assertFalse(viewModel.state.value.showDaySkeleton)
    }

    @Test
    fun tabShownRefreshesSilently() = runTest(dispatcher) {
        val initialMonth = testCalendarMonth(selectedDate = "2026-06-19")
        val initialDay = testCalendarDay(date = "2026-06-19")
        val updatedMonth = testCalendarMonth(
            selectedDate = "2026-06-19",
            days = listOf(
                testCalendarMonthDay(
                    date = "2026-06-19",
                    isToday = true,
                    hasAppointments = true,
                    appointmentsCount = 3,
                ),
            ),
        )
        val updatedDay = testCalendarDay(
            date = "2026-06-19",
            appointments = listOf(testCalendarAppointment(id = "a9", statusLabel = "Confirmada")),
        )
        repository.onMonth = { initialMonth }
        repository.onDay = { initialDay }
        val viewModel = viewModel()
        send(viewModel, CalendarIntent.Load)

        repository.onMonth = {
            delay(1_000)
            updatedMonth
        }
        repository.onDay = {
            delay(1_000)
            updatedDay
        }
        viewModel.onIntent(CalendarIntent.TabShown)
        assertTrue(viewModel.state.value.isLoadingMonth)
        assertTrue(viewModel.state.value.isLoadingDay)
        assertEquals(initialMonth, viewModel.state.value.month)
        assertEquals(initialDay, viewModel.state.value.day)
        assertFalse(viewModel.state.value.showMonthSkeleton)
        assertFalse(viewModel.state.value.showDaySkeleton)
        advanceUntilIdle()

        assertEquals(2, repository.monthCalls.size)
        assertEquals(2, repository.dayCalls.size)
        assertEquals(updatedMonth, viewModel.state.value.month)
        assertEquals(updatedDay, viewModel.state.value.day)
        assertFalse(viewModel.state.value.isLoadingMonth)
        assertFalse(viewModel.state.value.isLoadingDay)
    }

    @Test
    fun foregroundRefreshesSilently() = runTest(dispatcher) {
        val initialMonth = testCalendarMonth(selectedDate = "2026-06-19")
        val initialDay = testCalendarDay(date = "2026-06-19")
        val updatedMonth = testCalendarMonth(
            selectedDate = "2026-06-19",
            days = listOf(
                testCalendarMonthDay(
                    date = "2026-06-19",
                    isToday = true,
                    hasAppointments = true,
                    appointmentsCount = 2,
                ),
            ),
        )
        val updatedDay = testCalendarDay(
            date = "2026-06-19",
            appointments = listOf(testCalendarAppointment(id = "a8", statusLabel = "Completada")),
        )
        repository.onMonth = { initialMonth }
        repository.onDay = { initialDay }
        val viewModel = viewModel()
        send(viewModel, CalendarIntent.Load)

        repository.onMonth = {
            delay(1_000)
            updatedMonth
        }
        repository.onDay = {
            delay(1_000)
            updatedDay
        }
        viewModel.onIntent(CalendarIntent.Foregrounded)
        assertTrue(viewModel.state.value.isLoadingMonth)
        assertTrue(viewModel.state.value.isLoadingDay)
        assertEquals(initialMonth, viewModel.state.value.month)
        assertEquals(initialDay, viewModel.state.value.day)
        assertFalse(viewModel.state.value.showMonthSkeleton)
        assertFalse(viewModel.state.value.showDaySkeleton)
        advanceUntilIdle()

        assertEquals(2, repository.monthCalls.size)
        assertEquals(2, repository.dayCalls.size)
        assertEquals(updatedMonth, viewModel.state.value.month)
        assertEquals(updatedDay, viewModel.state.value.day)
        assertFalse(viewModel.state.value.isLoadingMonth)
        assertFalse(viewModel.state.value.isLoadingDay)
    }

    @Test
    fun pullToRefreshShowsIndicatorAndReloads() = runTest(dispatcher) {
        val initialMonth = testCalendarMonth(selectedDate = "2026-06-19")
        val initialDay = testCalendarDay(date = "2026-06-19")
        val updatedMonth = testCalendarMonth(
            selectedDate = "2026-06-19",
            days = listOf(
                testCalendarMonthDay(
                    date = "2026-06-19",
                    isToday = true,
                    hasAppointments = true,
                    appointmentsCount = 4,
                ),
            ),
        )
        val updatedDay = testCalendarDay(
            date = "2026-06-19",
            appointments = listOf(testCalendarAppointment(id = "a7", statusLabel = "En sala")),
        )
        repository.onMonth = { initialMonth }
        repository.onDay = { initialDay }
        val viewModel = viewModel()
        send(viewModel, CalendarIntent.Load)

        repository.onMonth = {
            delay(1_000)
            updatedMonth
        }
        repository.onDay = {
            delay(1_000)
            updatedDay
        }
        viewModel.onIntent(CalendarIntent.Refresh)
        assertTrue(viewModel.state.value.isRefreshing)
        assertTrue(viewModel.state.value.isLoadingMonth)
        assertTrue(viewModel.state.value.isLoadingDay)
        assertEquals(initialMonth, viewModel.state.value.month)
        assertEquals(initialDay, viewModel.state.value.day)
        assertFalse(viewModel.state.value.showMonthSkeleton)
        assertFalse(viewModel.state.value.showDaySkeleton)
        advanceUntilIdle()

        assertEquals(2, repository.monthCalls.size)
        assertEquals(2, repository.dayCalls.size)
        assertEquals(updatedMonth, viewModel.state.value.month)
        assertEquals(updatedDay, viewModel.state.value.day)
        assertFalse(viewModel.state.value.isRefreshing)
        assertFalse(viewModel.state.value.isLoadingMonth)
        assertFalse(viewModel.state.value.isLoadingDay)
    }

    @Test
    fun tappingAppointmentEmitsOpenDetail() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onIntent(CalendarIntent.AppointmentClicked("a7"))

        assertEquals(
            CalendarEffect.OpenDetail("a7"),
            withTimeoutOrNull(100) { viewModel.effects.first() },
        )
    }

    @Test
    fun initialLoadFailureShowsErrorAndRetryWorks() = runTest(dispatcher) {
        repository.onMonth = { throw AppError.Network }
        val viewModel = viewModel()

        send(viewModel, CalendarIntent.Load)

        assertEquals(OFFLINE, viewModel.state.value.error)
        assertNull(viewModel.state.value.month)
        assertFalse(viewModel.state.value.showMonthSkeleton)
        assertFalse(viewModel.state.value.isLoadingMonth)
        assertFalse(viewModel.state.value.isLoadingDay)

        repository.onMonth = { testCalendarMonth(selectedDate = it) }
        send(viewModel, CalendarIntent.Load)

        assertEquals(testCalendarMonth(selectedDate = "2026-06-19"), viewModel.state.value.month)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun appointmentChangedRefreshesSilently() = runTest(dispatcher) {
        val initial = testCalendarDay(
            date = "2026-06-19",
            appointments = listOf(testCalendarAppointment(id = "a1")),
        )
        val updated = testCalendarDay(
            date = "2026-06-19",
            appointments = listOf(testCalendarAppointment(id = "a9", statusLabel = "Confirmada")),
        )
        repository.onDay = { initial }
        val viewModel = viewModel()
        send(viewModel, CalendarIntent.Load)

        repository.onDay = {
            delay(1_000)
            updated
        }
        viewModel.onIntent(CalendarIntent.AppointmentChanged)
        assertTrue(viewModel.state.value.isLoadingMonth)
        assertTrue(viewModel.state.value.isLoadingDay)
        assertEquals(initial, viewModel.state.value.day)
        assertFalse(viewModel.state.value.showMonthSkeleton)
        assertFalse(viewModel.state.value.showDaySkeleton)
        advanceUntilIdle()

        assertEquals(2, repository.monthCalls.size)
        assertEquals(2, repository.dayCalls.size)
        assertEquals(updated, viewModel.state.value.day)
        assertFalse(viewModel.state.value.isLoadingMonth)
        assertFalse(viewModel.state.value.isLoadingDay)
    }

    @Test
    fun selectingDayWhileMonthLoadsReloadsBothAndHidesPreviousAgenda() = runTest(dispatcher) {
        val initialMonth = testCalendarMonth(selectedDate = "2026-06-19")
        val initialDay = testCalendarDay(
            date = "2026-06-19",
            appointments = listOf(testCalendarAppointment(id = "old")),
        )
        val refreshedMonth = testCalendarMonth(selectedDate = "2026-06-20")
        val freshDay = testCalendarDay(
            date = "2026-06-20",
            appointments = listOf(testCalendarAppointment(id = "fresh")),
        )
        repository.onMonth = { initialMonth }
        repository.onDay = { initialDay }
        val viewModel = viewModel()
        send(viewModel, CalendarIntent.Load)

        repository.onMonth = {
            withContext(NonCancellable) { delay(1_000) }
            initialMonth
        }
        repository.onDay = {
            withContext(NonCancellable) { delay(1_000) }
            initialDay
        }
        viewModel.onIntent(CalendarIntent.AppointmentChanged)
        runCurrent()
        assertTrue(viewModel.state.value.isLoadingMonth)
        assertEquals(initialDay, viewModel.state.value.day)

        repository.onMonth = { refreshedMonth }
        repository.onDay = { freshDay }
        viewModel.onIntent(CalendarIntent.DaySelected("2026-06-20"))
        assertNull(viewModel.state.value.day)
        assertTrue(viewModel.state.value.showDaySkeleton)
        assertFalse(viewModel.state.value.showMonthSkeleton)
        assertEquals("2026-06-20", viewModel.state.value.selectedDate)
        advanceUntilIdle()

        assertEquals(
            listOf("2026-06-19", "2026-06-19", "2026-06-20"),
            repository.monthCalls,
        )
        assertEquals(
            listOf("2026-06-19", "2026-06-19", "2026-06-20"),
            repository.dayCalls,
        )
        assertEquals(refreshedMonth, viewModel.state.value.month)
        assertEquals(freshDay, viewModel.state.value.day)
        assertFalse(viewModel.state.value.isLoadingMonth)
        assertFalse(viewModel.state.value.isLoadingDay)
    }

    @Test
    fun appointmentChangedCancelsPendingLoad() = runTest(dispatcher) {
        val initial = testCalendarDay(date = "2026-06-19")
        val stale = testCalendarDay(
            date = "2026-06-20",
            appointments = listOf(testCalendarAppointment(id = "stale")),
        )
        val updated = testCalendarDay(
            date = "2026-06-20",
            appointments = listOf(testCalendarAppointment(id = "a9", statusLabel = "Confirmada")),
        )
        repository.onDay = { initial }
        val viewModel = viewModel()
        send(viewModel, CalendarIntent.Load)

        repository.onDay = {
            if (repository.dayCalls.size == 2) {
                withContext(NonCancellable) { delay(1_000) }
                stale
            } else {
                updated
            }
        }
        viewModel.onIntent(CalendarIntent.DaySelected("2026-06-20"))
        runCurrent()
        assertEquals(2, repository.dayCalls.size)

        viewModel.onIntent(CalendarIntent.AppointmentChanged)
        assertTrue(viewModel.state.value.isLoadingMonth)
        assertTrue(viewModel.state.value.isLoadingDay)
        advanceUntilIdle()

        assertEquals(2, repository.monthCalls.size)
        assertEquals(3, repository.dayCalls.size)
        assertEquals(updated, viewModel.state.value.day)
        assertEquals("2026-06-20", viewModel.state.value.selectedDate)
        assertFalse(viewModel.state.value.isLoadingMonth)
        assertFalse(viewModel.state.value.isLoadingDay)
    }
}
