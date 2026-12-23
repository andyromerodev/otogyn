package com.tamayoclinic.otogyn.features.appointments.presentation

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.appointments.AppointmentListCall
import com.tamayoclinic.otogyn.features.appointments.FakeAppointmentRepository
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentFilter
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListAppointmentsUseCase
import com.tamayoclinic.otogyn.features.appointments.presentation.list.AppointmentListEffect
import com.tamayoclinic.otogyn.features.appointments.presentation.list.AppointmentListIntent
import com.tamayoclinic.otogyn.features.appointments.presentation.list.AppointmentListViewModel
import com.tamayoclinic.otogyn.features.appointments.testAppointmentPage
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
class AppointmentListViewModelTest {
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

    private fun viewModel() = AppointmentListViewModel(ListAppointmentsUseCase(repository))

    private val AppointmentListViewModel.ids get() = state.value.appointments.map { it.id }

    private fun TestScope.send(viewModel: AppointmentListViewModel, intent: AppointmentListIntent) {
        viewModel.onIntent(intent)
        advanceUntilIdle()
    }

    @Test
    fun createClickedEmitsOpenCreate() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onIntent(AppointmentListIntent.CreateClicked)

        assertEquals(
            AppointmentListEffect.OpenCreate,
            withTimeoutOrNull(100) { viewModel.effects.first() },
        )
    }

    @Test
    fun loadShowsFirstPage() = runTest(dispatcher) {
        repository.onList = { testAppointmentPage("a1", "a2", totalPages = 2, allTotal = 25) }
        val viewModel = viewModel()

        viewModel.onIntent(AppointmentListIntent.Load)
        assertTrue(viewModel.state.value.isLoading)
        advanceUntilIdle()

        assertEquals(listOf(AppointmentListCall("", AppointmentFilter.All, 1)), repository.listCalls)
        assertEquals(listOf("a1", "a2"), viewModel.ids)
        assertEquals(25, viewModel.state.value.allTotal)
        assertTrue(viewModel.state.value.canLoadMore)
        assertFalse(viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun filterChangeRestartsAtPageOne() = runTest(dispatcher) {
        repository.onList = { call ->
            if (call.filter == AppointmentFilter.All) {
                if (call.page == 1) {
                    testAppointmentPage("a1", totalPages = 3)
                } else {
                    testAppointmentPage("a2", page = 2, totalPages = 3)
                }
            } else {
                testAppointmentPage("b1", totalPages = 2)
            }
        }
        val viewModel = viewModel()
        send(viewModel, AppointmentListIntent.Load)
        send(viewModel, AppointmentListIntent.LoadMore)
        assertEquals(2, repository.listCalls.size)

        send(viewModel, AppointmentListIntent.FilterSelected(AppointmentFilter.LastMonth))

        assertEquals(AppointmentListCall("", AppointmentFilter.LastMonth, 1), repository.listCalls.last())
        assertEquals(AppointmentFilter.LastMonth, viewModel.state.value.filter)
        assertEquals(listOf("b1"), viewModel.ids)
        assertTrue(viewModel.state.value.canLoadMore)
        assertFalse(viewModel.state.value.showSkeleton)
    }

    @Test
    fun loadsNextPage() = runTest(dispatcher) {
        repository.onList = { call ->
            if (call.page == 1) {
                testAppointmentPage("a1", "a2", totalPages = 2)
            } else {
                testAppointmentPage("a2", "a3", page = 2, totalPages = 2)
            }
        }
        val viewModel = viewModel()
        send(viewModel, AppointmentListIntent.Load)

        viewModel.onIntent(AppointmentListIntent.LoadMore)
        viewModel.onIntent(AppointmentListIntent.LoadMore)
        assertTrue(viewModel.state.value.isLoadingMore)
        advanceUntilIdle()

        assertEquals(listOf(1, 2), repository.listCalls.map { it.page })
        assertEquals(listOf("a1", "a2", "a3"), viewModel.ids)
        assertFalse(viewModel.state.value.isLoadingMore)
        assertFalse(viewModel.state.value.canLoadMore)
    }

    @Test
    fun staleSearchResultIsIgnored() = runTest(dispatcher) {
        // "an" keeps running after being cancelled and answers last.
        repository.onList = { call ->
            if (call.search == "an") {
                withContext(NonCancellable) { delay(1_000) }
                testAppointmentPage("old")
            } else {
                testAppointmentPage("new")
            }
        }
        val viewModel = viewModel()

        viewModel.onIntent(AppointmentListIntent.SearchChanged("an"))
        advanceTimeBy(301)
        send(viewModel, AppointmentListIntent.SearchChanged("ana"))

        assertEquals(2, repository.listCalls.size)
        assertEquals(listOf("new"), viewModel.ids)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun searchWaits300msAndSendsOnlyLastQuery() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onIntent(AppointmentListIntent.SearchChanged("a"))
        advanceTimeBy(200)
        viewModel.onIntent(AppointmentListIntent.SearchChanged("an"))
        advanceTimeBy(100)
        runCurrent()
        assertEquals(emptyList<AppointmentListCall>(), repository.listCalls)
        assertEquals("an", viewModel.state.value.search)

        advanceTimeBy(300)
        runCurrent()

        assertEquals(listOf(AppointmentListCall("an", AppointmentFilter.All, 1)), repository.listCalls)
    }

    @Test
    fun refreshFailureKeepsCurrentList() = runTest(dispatcher) {
        repository.onList = { testAppointmentPage("a1", "a2") }
        val viewModel = viewModel()
        send(viewModel, AppointmentListIntent.Load)

        repository.onList = { throw AppError.Network }
        send(viewModel, AppointmentListIntent.Refresh)

        assertEquals(2, repository.listCalls.size)
        assertEquals(listOf("a1", "a2"), viewModel.ids)
        assertEquals(OFFLINE, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isRefreshing)
    }

    @Test
    fun appointmentChangedRefreshesLoadedListSilently() = runTest(dispatcher) {
        val viewModel = viewModel()
        send(viewModel, AppointmentListIntent.AppointmentChanged)
        assertTrue(repository.listCalls.isEmpty())

        repository.onList = { testAppointmentPage("old") }
        send(viewModel, AppointmentListIntent.Load)
        repository.onList = {
            delay(1_000)
            testAppointmentPage("new")
        }

        viewModel.onIntent(AppointmentListIntent.AppointmentChanged)
        assertTrue(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.showSkeleton)
        assertFalse(viewModel.state.value.isRefreshing)
        assertEquals(listOf("old"), viewModel.ids)
        advanceUntilIdle()

        assertEquals(2, repository.listCalls.size)
        assertEquals(listOf("new"), viewModel.ids)
        assertFalse(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isRefreshing)
    }

    @Test
    fun appointmentChangedCancelsPendingLoad() = runTest(dispatcher) {
        repository.onList = { call ->
            when {
                repository.listCalls.size == 1 -> testAppointmentPage("oldAll", totalPages = 2)
                repository.listCalls.size == 2 -> testAppointmentPage("oldMonth", totalPages = 2)
                call.page == 2 -> {
                    withContext(NonCancellable) { delay(1_000) }
                    testAppointmentPage("staleMore", page = 2, totalPages = 2)
                }
                else -> testAppointmentPage("newMonth", totalPages = 2)
            }
        }
        val viewModel = viewModel()
        send(viewModel, AppointmentListIntent.Load)
        send(viewModel, AppointmentListIntent.FilterSelected(AppointmentFilter.LastMonth))
        assertEquals(listOf("oldMonth"), viewModel.ids)

        viewModel.onIntent(AppointmentListIntent.LoadMore)
        runCurrent()
        assertTrue(viewModel.state.value.isLoadingMore)
        assertEquals(3, repository.listCalls.size)

        viewModel.onIntent(AppointmentListIntent.AppointmentChanged)
        assertTrue(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isLoadingMore)
        assertFalse(viewModel.state.value.showSkeleton)
        assertFalse(viewModel.state.value.isRefreshing)
        advanceUntilIdle()

        assertEquals(4, repository.listCalls.size)
        assertEquals(
            AppointmentListCall("", AppointmentFilter.LastMonth, 1),
            repository.listCalls.last(),
        )
        assertEquals(listOf("newMonth"), viewModel.ids)
        assertEquals(AppointmentFilter.LastMonth, viewModel.state.value.filter)
        assertFalse(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isLoadingMore)
        assertFalse(viewModel.state.value.showSkeleton)
        assertFalse(viewModel.state.value.isRefreshing)
    }

    @Test
    fun pullToRefreshShowsIndicator() = runTest(dispatcher) {
        repository.onList = { testAppointmentPage("a1") }
        val viewModel = viewModel()
        send(viewModel, AppointmentListIntent.Load)
        repository.onList = {
            delay(1_000)
            testAppointmentPage("a2")
        }

        viewModel.onIntent(AppointmentListIntent.Refresh)
        assertTrue(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.isRefreshing)
        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals(listOf("a1"), viewModel.ids)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isRefreshing)
        assertEquals(listOf("a2"), viewModel.ids)
    }

    @Test
    fun listShowsSkeletonOnFirstLoad() = runTest(dispatcher) {
        repository.onList = {
            delay(1_000)
            testAppointmentPage("a1")
        }
        val viewModel = viewModel()

        viewModel.onIntent(AppointmentListIntent.Load)
        assertTrue(viewModel.state.value.showSkeleton)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals(listOf("a1"), viewModel.ids)
    }

    @Test
    fun appointmentClickEmitsOpenDetail() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onIntent(AppointmentListIntent.AppointmentClicked("a7"))

        assertEquals(
            AppointmentListEffect.OpenDetail("a7"),
            withTimeoutOrNull(100) { viewModel.effects.first() },
        )
    }
}
