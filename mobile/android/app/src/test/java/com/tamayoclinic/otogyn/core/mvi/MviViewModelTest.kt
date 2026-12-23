package com.tamayoclinic.otogyn.core.mvi

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MviViewModelTest {
    private sealed interface CounterIntent {
        data object Increment : CounterIntent
        data object EmitEffect : CounterIntent
    }

    private sealed interface CounterEffect {
        data object Ping : CounterEffect
    }

    private class CounterViewModel : MviViewModel<Int, CounterIntent, CounterEffect>(0) {
        override fun onIntent(intent: CounterIntent) {
            when (intent) {
                CounterIntent.Increment -> setState { this + 1 }
                CounterIntent.EmitEffect -> sendEffect(CounterEffect.Ping)
            }
        }
    }

    @Test
    fun onIntent_updatesState() = runTest {
        val viewModel = CounterViewModel()

        viewModel.onIntent(CounterIntent.Increment)

        assertEquals(1, viewModel.state.value)
    }

    @Test
    fun effect_isDeliveredOnce() = runTest {
        val viewModel = CounterViewModel()
        val received = mutableListOf<CounterEffect>()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { received += it }
        }

        viewModel.onIntent(CounterIntent.EmitEffect)
        runCurrent()
        collector.cancel()

        assertEquals(listOf(CounterEffect.Ping), received)
        assertNull(withTimeoutOrNull(100) { viewModel.effects.first() })
    }

    @Test
    fun effect_sentBeforeObserving_isNotLost() = runTest {
        val viewModel = CounterViewModel()

        viewModel.onIntent(CounterIntent.EmitEffect)

        assertEquals(CounterEffect.Ping, viewModel.effects.first())
    }
}
