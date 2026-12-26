package com.tamayoclinic.otogyn.features.finances.presentation

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.finances.FakeFinanceRepository
import com.tamayoclinic.otogyn.features.finances.domain.usecase.GetFinanceSummaryUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.GetMonthMovementsUseCase
import com.tamayoclinic.otogyn.features.finances.presentation.overview.FinanceOverviewEffect
import com.tamayoclinic.otogyn.features.finances.presentation.overview.FinanceOverviewIntent
import com.tamayoclinic.otogyn.features.finances.presentation.overview.FinanceOverviewViewModel
import com.tamayoclinic.otogyn.features.finances.testExpense
import com.tamayoclinic.otogyn.features.finances.testPayment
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
class FinanceOverviewViewModelTest {
    private val repository = FakeFinanceRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = FinanceOverviewViewModel(
        GetFinanceSummaryUseCase(repository),
        GetMonthMovementsUseCase(repository),
    )

    private fun loaded() = viewModel().also { it.onIntent(FinanceOverviewIntent.Load) }

    @Test
    fun load_selectsTheCurrentMonthAmongTheLastThree() {
        val state = loaded().state.value

        assertEquals(listOf("2026-12", "2026-11", "2026-10"), state.months.map { it.monthKey })
        assertEquals("2026-12", state.selected?.monthKey)
        assertEquals("2026-11", state.previous?.monthKey)
        assertEquals(1, state.movements.size)
        assertTrue(state.showsContent)
        assertFalse(state.showSkeleton)
    }

    @Test
    fun latest_keepsTheFourNewest() {
        repository.onPayments = { (1..6).map { testPayment("p$it", "2026-12-0${it}T05:00:00.000Z") } }

        val state = loaded().state.value

        assertEquals(listOf("p6", "p5", "p4", "p3"), state.latest.map { it.id })
        assertEquals(6, state.movements.size)
    }

    @Test
    fun load_doesNothingOnceLoaded() {
        val viewModel = loaded()

        viewModel.onIntent(FinanceOverviewIntent.Load)

        assertEquals(1, repository.summaryCalls)
    }

    @Test
    fun monthSelected_showsTheSkeletonWhileItsMovementsLoad() {
        val viewModel = loaded()
        val gate = CompletableDeferred<Unit>()
        repository.onPayments = {
            gate.await()
            listOf(testPayment("nov"))
        }

        viewModel.onIntent(FinanceOverviewIntent.MonthSelected("2026-11"))

        assertTrue(viewModel.state.value.showSkeleton)
        assertEquals("2026-11", viewModel.state.value.selectedMonthKey)
        gate.complete(Unit)
        assertFalse(viewModel.state.value.showSkeleton)
        assertEquals("2026-10", viewModel.state.value.previous?.monthKey)
        assertEquals(listOf("nov"), viewModel.state.value.movements.map { it.id })
    }

    @Test
    fun replacedMonthNeverShows() {
        val viewModel = loaded()
        val gate = CompletableDeferred<Unit>()
        repository.onPayments = { from ->
            if (from.startsWith("2026-11")) {
                gate.await()
                listOf(testPayment("nov"))
            } else {
                listOf(testPayment("oct"))
            }
        }

        viewModel.onIntent(FinanceOverviewIntent.MonthSelected("2026-11"))
        viewModel.onIntent(FinanceOverviewIntent.MonthSelected("2026-10"))
        gate.complete(Unit)

        assertEquals(listOf("oct"), viewModel.state.value.movements.map { it.id })
    }

    @Test
    fun loadError_canBeRetried() {
        repository.onSummary = { throw AppError.Network }
        val viewModel = loaded()

        assertEquals(FINANCE_OFFLINE_ERROR, viewModel.state.value.error)
        assertNull(viewModel.state.value.selected)

        repository.onSummary = { com.tamayoclinic.otogyn.features.finances.testSummary() }
        viewModel.onIntent(FinanceOverviewIntent.Load)

        assertNull(viewModel.state.value.error)
        assertTrue(viewModel.state.value.showsContent)
    }

    @Test
    fun monthError_hidesTheOtherMonthsMovements() {
        val viewModel = loaded()
        repository.onPayments = { throw AppError.Validation("Sin permiso") }

        viewModel.onIntent(FinanceOverviewIntent.MonthSelected("2026-11"))

        assertEquals("Sin permiso", viewModel.state.value.error)
        assertFalse(viewModel.state.value.showsContent)
        assertTrue(viewModel.state.value.movements.isEmpty())
    }

    @Test
    fun refresh_keepsTheSelectionAndContentOnFailure() {
        val viewModel = loaded()
        viewModel.onIntent(FinanceOverviewIntent.MonthSelected("2026-11"))
        repository.onSummary = { throw AppError.Server }

        viewModel.onIntent(FinanceOverviewIntent.Refresh)

        assertEquals("2026-11", viewModel.state.value.selectedMonthKey)
        assertTrue(viewModel.state.value.showsContent)
        assertFalse(viewModel.state.value.isRefreshing)
        assertEquals(FINANCE_SERVER_ERROR, viewModel.state.value.error)
    }

    @Test
    fun movementClicked_opensIt() = runTest {
        val viewModel = loaded()
        val movement = testExpense()

        viewModel.onIntent(FinanceOverviewIntent.MovementClicked(movement))

        assertEquals(
            FinanceOverviewEffect.OpenMovement(movement),
            withTimeoutOrNull(100) { viewModel.effects.first() },
        )
    }

    @Test
    fun movementsChanged_reloadsEverything() {
        val viewModel = loaded()
        repository.onPayments = { listOf(testPayment("new")) }

        viewModel.onIntent(FinanceOverviewIntent.MovementsChanged)

        assertEquals(2, repository.summaryCalls)
        assertEquals(listOf("new"), viewModel.state.value.movements.map { it.id })
        assertFalse(viewModel.state.value.isRefreshing)
    }

    @Test
    fun movementsChanged_neverKeepsTheOldRowsWhenTheReloadFails() {
        val viewModel = loaded()
        repository.onPayments = { throw IllegalStateException() }

        viewModel.onIntent(FinanceOverviewIntent.MovementsChanged)

        assertTrue(viewModel.state.value.movements.isEmpty())
        assertFalse(viewModel.state.value.showsContent)
    }

    @Test
    fun buttons_emitEffects() = runTest {
        val viewModel = loaded()

        viewModel.onIntent(FinanceOverviewIntent.SeeAllClicked)
        assertEquals(FinanceOverviewEffect.OpenMovements, withTimeoutOrNull(100) { viewModel.effects.first() })
        viewModel.onIntent(FinanceOverviewIntent.RegisterPaymentClicked)
        assertEquals(FinanceOverviewEffect.OpenPaymentForm, withTimeoutOrNull(100) { viewModel.effects.first() })
        viewModel.onIntent(FinanceOverviewIntent.RegisterExpenseClicked)
        assertEquals(FinanceOverviewEffect.OpenExpenseForm, withTimeoutOrNull(100) { viewModel.effects.first() })
    }
}
