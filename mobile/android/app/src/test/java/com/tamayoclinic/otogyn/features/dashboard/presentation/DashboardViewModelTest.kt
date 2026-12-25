package com.tamayoclinic.otogyn.features.dashboard.presentation

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.dashboard.FakeDashboardRepository
import com.tamayoclinic.otogyn.features.dashboard.domain.model.DashboardData
import com.tamayoclinic.otogyn.features.dashboard.domain.usecase.GetDashboardUseCase
import com.tamayoclinic.otogyn.features.dashboard.testAppointment
import com.tamayoclinic.otogyn.features.dashboard.testDashboard
import com.tamayoclinic.otogyn.features.dashboard.testSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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
class DashboardViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeDashboardRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = DashboardViewModel(GetDashboardUseCase(repository))

    private fun TestScope.send(viewModel: DashboardViewModel, intent: DashboardIntent) {
        viewModel.onIntent(intent)
        advanceUntilIdle()
    }

    @Test
    fun loadsSummaryAndTodayAppointments() = runTest(dispatcher) {
        val summary = testSummary()
        val appointments = listOf(testAppointment(id = "a1"), testAppointment(id = "a2", isUrgent = true))
        repository.answer = { DashboardData(summary, appointments) }
        val viewModel = viewModel()

        viewModel.onIntent(DashboardIntent.Load)
        assertTrue(viewModel.state.value.isLoading)
        advanceUntilIdle()

        assertEquals(1, repository.calls)
        assertEquals(summary, viewModel.state.value.summary)
        assertEquals(appointments, viewModel.state.value.appointments)
        assertFalse(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isRefreshing)
        assertFalse(viewModel.state.value.showSkeleton)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun showsSkeletonOnFirstLoadOnly() = runTest(dispatcher) {
        repository.answer = {
            delay(1_000)
            testDashboard()
        }
        val viewModel = viewModel()

        viewModel.onIntent(DashboardIntent.Load)
        assertTrue(viewModel.state.value.showSkeleton)
        advanceUntilIdle()
        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals(testSummary(), viewModel.state.value.summary)

        // Load is first load and retry only: it does nothing with content on screen.
        send(viewModel, DashboardIntent.Load)
        assertEquals(1, repository.calls)

        repository.answer = {
            delay(1_000)
            DashboardData(testSummary(totalToday = 0), emptyList())
        }
        viewModel.onIntent(DashboardIntent.Refresh)
        assertTrue(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.isRefreshing)
        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals(testSummary(), viewModel.state.value.summary)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.showSkeleton)
        assertFalse(viewModel.state.value.isRefreshing)
        assertEquals(0, viewModel.state.value.summary?.totalToday)
    }

    @Test
    fun keepsContentWhenRefreshFails() = runTest(dispatcher) {
        val data = testDashboard()
        repository.answer = { data }
        val viewModel = viewModel()
        send(viewModel, DashboardIntent.Load)

        repository.answer = { throw AppError.Network }
        send(viewModel, DashboardIntent.Refresh)

        assertEquals(2, repository.calls)
        assertEquals(data.summary, viewModel.state.value.summary)
        assertEquals(data.appointments, viewModel.state.value.appointments)
        assertEquals(OFFLINE, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isRefreshing)
        assertFalse(viewModel.state.value.showSkeleton)
    }

    @Test
    fun firstLoadFailure_showsErrorAndRetryWorks() = runTest(dispatcher) {
        repository.answer = { throw AppError.Network }
        val viewModel = viewModel()

        send(viewModel, DashboardIntent.Load)
        assertEquals(OFFLINE, viewModel.state.value.error)
        assertNull(viewModel.state.value.summary)
        assertFalse(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.showSkeleton)

        repository.answer = { testDashboard() }
        send(viewModel, DashboardIntent.Load)

        assertEquals(testSummary(), viewModel.state.value.summary)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun returningToTabRefreshesSilently() = runTest(dispatcher) {
        repository.answer = { testDashboard() }
        val viewModel = viewModel()
        send(viewModel, DashboardIntent.Load)
        assertEquals(1, repository.calls)

        repository.answer = {
            delay(1_000)
            DashboardData(testSummary(totalToday = 9), emptyList())
        }
        viewModel.onIntent(DashboardIntent.TabShown)
        assertTrue(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isRefreshing)
        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals(testSummary(), viewModel.state.value.summary)
        advanceUntilIdle()

        assertEquals(2, repository.calls)
        assertEquals(9, viewModel.state.value.summary?.totalToday)
        assertFalse(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isRefreshing)
        assertFalse(viewModel.state.value.showSkeleton)
    }

    @Test
    fun foregroundRefreshesSilently() = runTest(dispatcher) {
        repository.answer = { testDashboard() }
        val viewModel = viewModel()
        send(viewModel, DashboardIntent.Load)
        assertEquals(1, repository.calls)

        repository.answer = {
            delay(1_000)
            DashboardData(testSummary(urgentToday = 5), emptyList())
        }
        viewModel.onIntent(DashboardIntent.Foregrounded)
        assertTrue(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isRefreshing)
        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals(testSummary(), viewModel.state.value.summary)
        advanceUntilIdle()

        assertEquals(2, repository.calls)
        assertEquals(5, viewModel.state.value.summary?.urgentToday)
        assertFalse(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isRefreshing)
        assertFalse(viewModel.state.value.showSkeleton)
    }

    @Test
    fun appointmentChangedRefreshesSilently() = runTest(dispatcher) {
        repository.answer = { testDashboard() }
        val viewModel = viewModel()
        send(viewModel, DashboardIntent.Load)

        repository.answer = {
            delay(1_000)
            DashboardData(
                testSummary(totalToday = 7),
                listOf(testAppointment(id = "a9", statusLabel = "Confirmada")),
            )
        }
        viewModel.onIntent(DashboardIntent.AppointmentChanged)
        assertTrue(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isRefreshing)
        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals(testSummary(), viewModel.state.value.summary)
        advanceUntilIdle()

        assertEquals(2, repository.calls)
        assertEquals(7, viewModel.state.value.summary?.totalToday)
        assertEquals("Confirmada", viewModel.state.value.appointments.single().statusLabel)
        assertFalse(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isRefreshing)
    }

    @Test
    fun appointmentChangedCancelsPendingLoad() = runTest(dispatcher) {
        val old = DashboardData(testSummary(totalToday = 1), emptyList())
        val updated = DashboardData(
            testSummary(totalToday = 8),
            listOf(testAppointment(id = "a9", statusLabel = "Confirmada")),
        )
        repository.answer = {
            when (repository.calls) {
                1 -> testDashboard()
                2 -> {
                    withContext(NonCancellable) { delay(1_000) }
                    old
                }
                else -> updated
            }
        }
        val viewModel = viewModel()
        send(viewModel, DashboardIntent.Load)

        viewModel.onIntent(DashboardIntent.Refresh)
        runCurrent()
        assertTrue(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.isRefreshing)

        viewModel.onIntent(DashboardIntent.AppointmentChanged)
        assertTrue(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isRefreshing)
        assertFalse(viewModel.state.value.showSkeleton)
        advanceUntilIdle()

        assertEquals(3, repository.calls)
        assertEquals(updated.summary, viewModel.state.value.summary)
        assertEquals(updated.appointments, viewModel.state.value.appointments)
        assertFalse(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isRefreshing)
    }

    @Test
    fun pullToRefreshShowsIndicator() = runTest(dispatcher) {
        repository.answer = { testDashboard() }
        val viewModel = viewModel()
        send(viewModel, DashboardIntent.Load)

        repository.answer = {
            delay(1_000)
            testDashboard()
        }
        viewModel.onIntent(DashboardIntent.Refresh)
        assertTrue(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.isRefreshing)
        assertFalse(viewModel.state.value.showSkeleton)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isRefreshing)
    }

    @Test
    fun tappingAppointmentEmitsOpenDetail() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onIntent(DashboardIntent.AppointmentClicked("a7"))

        assertEquals(
            DashboardEffect.OpenDetail("a7"),
            withTimeoutOrNull(100) { viewModel.effects.first() },
        )
    }

    @Test
    fun tappingAllAppointmentsEmitsOpenAppointments() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onIntent(DashboardIntent.AllAppointmentsClicked)

        assertEquals(
            DashboardEffect.OpenAppointments,
            withTimeoutOrNull(100) { viewModel.effects.first() },
        )
    }

    @Test
    fun tappingNewAppointmentEmitsOpenCreate() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onIntent(DashboardIntent.NewAppointmentClicked)

        assertEquals(
            DashboardEffect.OpenCreate,
            withTimeoutOrNull(100) { viewModel.effects.first() },
        )
    }
}
