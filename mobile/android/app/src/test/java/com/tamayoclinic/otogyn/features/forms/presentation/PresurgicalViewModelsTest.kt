package com.tamayoclinic.otogyn.features.forms.presentation

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.forms.FakeFormsRepository
import com.tamayoclinic.otogyn.features.forms.domain.usecase.GetPresurgicalFormUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.ListPresurgicalFormsUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.ReviewPresurgicalFormUseCase
import com.tamayoclinic.otogyn.features.forms.presentation.presurgical.CopyStatus
import com.tamayoclinic.otogyn.features.forms.presentation.presurgical.PresurgicalDetailEffect
import com.tamayoclinic.otogyn.features.forms.presentation.presurgical.PresurgicalDetailIntent
import com.tamayoclinic.otogyn.features.forms.presentation.presurgical.PresurgicalDetailViewModel
import com.tamayoclinic.otogyn.features.forms.presentation.presurgical.PresurgicalListEffect
import com.tamayoclinic.otogyn.features.forms.presentation.presurgical.PresurgicalListIntent
import com.tamayoclinic.otogyn.features.forms.presentation.presurgical.PresurgicalListViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PresurgicalViewModelsTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeFormsRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun list() = PresurgicalListViewModel(ListPresurgicalFormsUseCase(repository))

    private fun detail() = PresurgicalDetailViewModel(
        "p1",
        GetPresurgicalFormUseCase(repository),
        ReviewPresurgicalFormUseCase(repository),
    )

    @Test
    fun list_loadsAndShowsTheWebError() = runTest(dispatcher) {
        repository.presurgicals = { throw AppError.Server }
        val viewModel = list()

        viewModel.onIntent(PresurgicalListIntent.Load)
        advanceUntilIdle()

        assertEquals("No se pudieron cargar las fichas.", viewModel.state.value.list.error)
    }

    @Test
    fun list_copiesAndSharesThePublicLink() = runTest(dispatcher) {
        val viewModel = list()

        viewModel.onIntent(PresurgicalListIntent.CopyLinkClicked)
        assertEquals(PresurgicalListEffect.CopyLink(PRESURGICAL_FORM_PUBLIC_URL), viewModel.effects.first())
        viewModel.onIntent(PresurgicalListIntent.LinkCopied(success = true))
        runCurrent()
        assertEquals(CopyStatus.Copied, viewModel.state.value.copyStatus)
        advanceTimeBy(2501)
        assertEquals(CopyStatus.Idle, viewModel.state.value.copyStatus)

        viewModel.onIntent(PresurgicalListIntent.ShareClicked)
        assertEquals(PresurgicalListEffect.Share(presurgicalShareUrl()), viewModel.effects.first())
    }

    @Test
    fun detail_marksReviewedOnce() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        repository.actionAnswer = { gate.await() }
        val viewModel = detail()
        viewModel.onIntent(PresurgicalDetailIntent.Load)
        advanceUntilIdle()

        viewModel.onIntent(PresurgicalDetailIntent.MarkReviewed)
        viewModel.onIntent(PresurgicalDetailIntent.MarkReviewed)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.isMarking)
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("review p1"), repository.actions)
        assertEquals("reviewed", viewModel.state.value.form?.status)
        assertFalse(viewModel.state.value.isMarking)
        assertEquals(PresurgicalDetailEffect.Changed, viewModel.effects.first())
    }

    @Test
    fun detail_failuresShowTheWebCopy() = runTest(dispatcher) {
        repository.presurgicalAnswer = { throw AppError.Server }
        val viewModel = detail()
        viewModel.onIntent(PresurgicalDetailIntent.Load)
        advanceUntilIdle()
        assertEquals("No se pudo cargar la ficha.", viewModel.state.value.loadError)

        repository.presurgicalAnswer = { com.tamayoclinic.otogyn.features.forms.presurgical() }
        repository.actionAnswer = { throw AppError.Server }
        viewModel.onIntent(PresurgicalDetailIntent.Retry)
        advanceUntilIdle()
        viewModel.onIntent(PresurgicalDetailIntent.MarkReviewed)
        advanceUntilIdle()

        assertEquals("No se pudo marcar como revisada.", viewModel.state.value.actionError)
        assertEquals("pending_review", viewModel.state.value.form?.status)
    }

    @Test
    fun detail_failedReviewReloadsAndKeepsTheMessage() = runTest(dispatcher) {
        val viewModel = detail()
        viewModel.onIntent(PresurgicalDetailIntent.Load)
        advanceUntilIdle()
        repository.actionAnswer = {
            repository.presurgicalAnswer = {
                com.tamayoclinic.otogyn.features.forms.presurgical(status = "reviewed")
            }
            throw AppError.Network
        }

        viewModel.onIntent(PresurgicalDetailIntent.MarkReviewed)
        advanceUntilIdle()

        assertEquals("reviewed", viewModel.state.value.form?.status)
        assertEquals("Sin conexión. Revisa tu internet e inténtalo de nuevo.", viewModel.state.value.actionError)
        assertEquals(PresurgicalDetailEffect.Changed, viewModel.effects.first())
    }

}
