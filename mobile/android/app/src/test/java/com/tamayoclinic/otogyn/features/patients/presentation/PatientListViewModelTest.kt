package com.tamayoclinic.otogyn.features.patients.presentation

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.patients.FakePatientListRepository
import com.tamayoclinic.otogyn.features.patients.ListCall
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientFilter
import com.tamayoclinic.otogyn.features.patients.domain.usecase.ListPatientsUseCase
import com.tamayoclinic.otogyn.features.patients.presentation.list.PatientListEffect
import com.tamayoclinic.otogyn.features.patients.presentation.list.PatientListIntent
import com.tamayoclinic.otogyn.features.patients.presentation.list.PatientListViewModel
import com.tamayoclinic.otogyn.features.patients.testPage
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
class PatientListViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakePatientListRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = PatientListViewModel(ListPatientsUseCase(repository))

    private val PatientListViewModel.ids get() = state.value.patients.map { it.id }

    private fun TestScope.send(viewModel: PatientListViewModel, intent: PatientListIntent) {
        viewModel.onIntent(intent)
        advanceUntilIdle()
    }

    @Test
    fun load_showsFirstPage() = runTest(dispatcher) {
        repository.answer = { testPage("1", "2", totalPages = 2, allTotal = 25) }
        val viewModel = viewModel()

        viewModel.onIntent(PatientListIntent.Load)
        assertTrue(viewModel.state.value.isLoading)
        advanceUntilIdle()

        assertEquals(listOf(ListCall("", PatientFilter.All, 1)), repository.calls)
        assertEquals(listOf("1", "2"), viewModel.ids)
        assertEquals(25, viewModel.state.value.allTotal)
        assertTrue(viewModel.state.value.canLoadMore)
        assertFalse(viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun load_again_afterSuccess_doesNothing() = runTest(dispatcher) {
        repository.answer = { testPage("1") }
        val viewModel = viewModel()

        send(viewModel, PatientListIntent.Load)
        send(viewModel, PatientListIntent.Load)

        assertEquals(1, repository.calls.size)
    }

    @Test
    fun load_failure_showsErrorAndRetryWorks() = runTest(dispatcher) {
        repository.answer = { throw AppError.Network }
        val viewModel = viewModel()

        send(viewModel, PatientListIntent.Load)
        assertEquals(OFFLINE, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)

        repository.answer = { testPage("1") }
        send(viewModel, PatientListIntent.Load)

        assertEquals(listOf("1"), viewModel.ids)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun load_withPatientsAndError_doesNothing() = runTest(dispatcher) {
        repository.answer = { testPage("1") }
        val viewModel = viewModel()
        send(viewModel, PatientListIntent.Load)
        repository.answer = { throw AppError.Network }
        send(viewModel, PatientListIntent.Refresh)

        send(viewModel, PatientListIntent.Load)

        assertEquals(2, repository.calls.size)
        assertEquals(listOf("1"), viewModel.ids)
        assertEquals(OFFLINE, viewModel.state.value.error)
    }

    @Test
    fun load_emptyListWithError_reloads() = runTest(dispatcher) {
        val viewModel = viewModel()
        send(viewModel, PatientListIntent.Load)
        repository.answer = { throw AppError.Network }
        send(viewModel, PatientListIntent.Refresh)

        repository.answer = { testPage("1") }
        send(viewModel, PatientListIntent.Load)

        assertEquals(listOf("1"), viewModel.ids)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun search_waits300ms_andSendsOnlyLastQuery() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onIntent(PatientListIntent.SearchChanged("a"))
        advanceTimeBy(200)
        viewModel.onIntent(PatientListIntent.SearchChanged("an"))
        advanceTimeBy(299)
        runCurrent()
        assertEquals(emptyList<ListCall>(), repository.calls)
        assertEquals("an", viewModel.state.value.search)

        advanceTimeBy(1)
        runCurrent()

        assertEquals(listOf(ListCall("an", PatientFilter.All, 1)), repository.calls)
    }

    @Test
    fun search_ignoresStaleResponse() = runTest(dispatcher) {
        // "an" keeps running after being cancelled and answers last.
        repository.answer = { call ->
            if (call.search == "an") {
                withContext(NonCancellable) { delay(1_000) }
                testPage("old")
            } else {
                testPage("new")
            }
        }
        val viewModel = viewModel()

        viewModel.onIntent(PatientListIntent.SearchChanged("an"))
        advanceTimeBy(301)
        send(viewModel, PatientListIntent.SearchChanged("ana"))

        assertEquals(2, repository.calls.size)
        assertEquals(listOf("new"), viewModel.ids)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun search_failure_dropsListOfPreviousQuery() = runTest(dispatcher) {
        repository.answer = { testPage("1", totalPages = 2) }
        val viewModel = viewModel()
        send(viewModel, PatientListIntent.Load)

        repository.answer = { throw AppError.Server }
        send(viewModel, PatientListIntent.SearchChanged("zz"))

        assertEquals(emptyList<String>(), viewModel.ids)
        assertFalse(viewModel.state.value.canLoadMore)
        assertEquals(
            "Ocurrió un error en el servidor. Inténtalo de nuevo.",
            viewModel.state.value.error,
        )
    }

    @Test
    fun filterSelected_resetsToFirstPage() = runTest(dispatcher) {
        repository.answer = { testPage("${it.page}", page = it.page, totalPages = 3) }
        val viewModel = viewModel()
        send(viewModel, PatientListIntent.Load)
        send(viewModel, PatientListIntent.LoadMore)

        send(viewModel, PatientListIntent.FilterSelected(PatientFilter.Urgent))

        assertEquals(ListCall("", PatientFilter.Urgent, 1), repository.calls.last())
        assertEquals(PatientFilter.Urgent, viewModel.state.value.filter)
        assertEquals(listOf("1"), viewModel.ids)
    }

    @Test
    fun loadMore_appendsWithoutDuplicates() = runTest(dispatcher) {
        repository.answer = {
            if (it.page == 1) {
                testPage("1", "2", totalPages = 2)
            } else {
                testPage("2", "3", page = 2, totalPages = 2)
            }
        }
        val viewModel = viewModel()
        send(viewModel, PatientListIntent.Load)

        viewModel.onIntent(PatientListIntent.LoadMore)
        viewModel.onIntent(PatientListIntent.LoadMore)
        assertTrue(viewModel.state.value.isLoadingMore)
        advanceUntilIdle()

        assertEquals(listOf(1, 2), repository.calls.map { it.page })
        assertEquals(listOf("1", "2", "3"), viewModel.ids)
        assertFalse(viewModel.state.value.isLoadingMore)
        assertFalse(viewModel.state.value.canLoadMore)
    }

    @Test
    fun loadMore_atLastPage_doesNothing() = runTest(dispatcher) {
        repository.answer = { testPage("1") }
        val viewModel = viewModel()
        send(viewModel, PatientListIntent.Load)

        send(viewModel, PatientListIntent.LoadMore)

        assertEquals(1, repository.calls.size)
    }

    @Test
    fun loadMore_failure_keepsListAndCanRetry() = runTest(dispatcher) {
        repository.answer = { testPage("1", totalPages = 2) }
        val viewModel = viewModel()
        send(viewModel, PatientListIntent.Load)

        repository.answer = { throw AppError.Network }
        send(viewModel, PatientListIntent.LoadMore)

        assertEquals(listOf("1"), viewModel.ids)
        assertEquals(OFFLINE, viewModel.state.value.error)
        assertTrue(viewModel.state.value.canLoadMore)

        repository.answer = { testPage("2", page = 2, totalPages = 2) }
        send(viewModel, PatientListIntent.LoadMore)

        assertEquals(listOf("1", "2"), viewModel.ids)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun refresh_failure_keepsCurrentList() = runTest(dispatcher) {
        repository.answer = { testPage("1", "2") }
        val viewModel = viewModel()
        send(viewModel, PatientListIntent.Load)

        repository.answer = { throw AppError.Network }
        send(viewModel, PatientListIntent.Refresh)

        assertEquals(2, repository.calls.size)
        assertEquals(listOf("1", "2"), viewModel.ids)
        assertEquals(OFFLINE, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun list_showsSkeletonOnFirstLoad() = runTest(dispatcher) {
        repository.answer = {
            delay(1_000)
            testPage("1")
        }
        val viewModel = viewModel()

        viewModel.onIntent(PatientListIntent.Load)
        assertTrue(viewModel.state.value.showSkeleton)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals(listOf("1"), viewModel.ids)
    }

    @Test
    fun list_showsSkeletonWhenSearchChanges() = runTest(dispatcher) {
        repository.answer = { testPage("1") }
        val viewModel = viewModel()
        send(viewModel, PatientListIntent.Load)
        repository.answer = {
            delay(1_000)
            testPage("2")
        }

        viewModel.onIntent(PatientListIntent.SearchChanged("ana"))
        assertTrue(viewModel.state.value.showSkeleton)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals("ana", viewModel.state.value.search)
        assertEquals(listOf("2"), viewModel.ids)
    }

    @Test
    fun list_showsSkeletonWhenFilterChanges() = runTest(dispatcher) {
        repository.answer = { testPage("1") }
        val viewModel = viewModel()
        send(viewModel, PatientListIntent.Load)
        repository.answer = {
            delay(1_000)
            testPage("9")
        }

        viewModel.onIntent(PatientListIntent.FilterSelected(PatientFilter.Urgent))
        assertTrue(viewModel.state.value.showSkeleton)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals(PatientFilter.Urgent, viewModel.state.value.filter)
        assertEquals(listOf("9"), viewModel.ids)
    }

    @Test
    fun list_hidesSkeletonWhenRefreshStarts() = runTest(dispatcher) {
        repository.answer = { testPage("1", "2") }
        val viewModel = viewModel()
        send(viewModel, PatientListIntent.Load)
        repository.answer = {
            delay(1_000)
            testPage("1", "2", "3")
        }

        viewModel.onIntent(PatientListIntent.Refresh)
        assertTrue(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals(listOf("1", "2"), viewModel.ids)
        advanceUntilIdle()

        assertEquals(listOf("1", "2", "3"), viewModel.ids)
        assertFalse(viewModel.state.value.showSkeleton)
    }

    @Test
    fun list_hidesSkeletonWhenLoadMoreStarts() = runTest(dispatcher) {
        repository.answer = {
            if (it.page == 1) {
                testPage("1", totalPages = 2)
            } else {
                delay(1_000)
                testPage("2", page = 2, totalPages = 2)
            }
        }
        val viewModel = viewModel()
        send(viewModel, PatientListIntent.Load)

        viewModel.onIntent(PatientListIntent.LoadMore)
        assertTrue(viewModel.state.value.isLoadingMore)
        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals(listOf("1"), viewModel.ids)
        advanceUntilIdle()

        assertEquals(listOf("1", "2"), viewModel.ids)
        assertFalse(viewModel.state.value.showSkeleton)
    }

    @Test
    fun list_hidesSkeletonOnSearchFailure() = runTest(dispatcher) {
        repository.answer = { testPage("1") }
        val viewModel = viewModel()
        send(viewModel, PatientListIntent.Load)
        repository.answer = {
            delay(1_000)
            throw AppError.Server
        }

        viewModel.onIntent(PatientListIntent.SearchChanged("zz"))
        assertTrue(viewModel.state.value.showSkeleton)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals(emptyList<String>(), viewModel.ids)
        assertEquals(
            "Ocurrió un error en el servidor. Inténtalo de nuevo.",
            viewModel.state.value.error,
        )
    }

    @Test
    fun list_hidesSkeletonOnRefreshFailure() = runTest(dispatcher) {
        repository.answer = { testPage("1", "2") }
        val viewModel = viewModel()
        send(viewModel, PatientListIntent.Load)
        repository.answer = { throw AppError.Network }

        send(viewModel, PatientListIntent.Refresh)

        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals(listOf("1", "2"), viewModel.ids)
        assertEquals(OFFLINE, viewModel.state.value.error)
    }

    @Test
    fun clicks_emitNavigationEffects() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onIntent(PatientListIntent.PatientClicked("7"))
        assertEquals(
            PatientListEffect.OpenDetail("7"),
            withTimeoutOrNull(100) { viewModel.effects.first() },
        )
        viewModel.onIntent(PatientListIntent.CreateClicked)
        assertEquals(
            PatientListEffect.OpenCreate,
            withTimeoutOrNull(100) { viewModel.effects.first() },
        )
    }
}
