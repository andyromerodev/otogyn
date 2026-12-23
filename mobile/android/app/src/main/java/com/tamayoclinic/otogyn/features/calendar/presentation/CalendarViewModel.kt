package com.tamayoclinic.otogyn.features.calendar.presentation

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.calendar.domain.usecase.GetCalendarDayUseCase
import com.tamayoclinic.otogyn.features.calendar.domain.usecase.GetCalendarMonthUseCase
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

private const val OFFLINE_ERROR = "Sin conexión. Revisa tu internet e inténtalo de nuevo."
private const val SERVER_ERROR = "Ocurrió un error en el servidor. Inténtalo de nuevo."

class CalendarViewModel(
    private val getCalendarMonth: GetCalendarMonthUseCase,
    private val getCalendarDay: GetCalendarDayUseCase,
    initialDate: String = calendarToday(),
) : MviViewModel<CalendarState, CalendarIntent, CalendarEffect>(
    CalendarState(selectedDate = initialDate),
) {
    private var loadJob: Job? = null
    private var dayJob: Job? = null

    override fun onIntent(intent: CalendarIntent) {
        when (intent) {
            CalendarIntent.Load -> load()
            CalendarIntent.Refresh -> refresh()
            CalendarIntent.TabShown -> refreshInBackground()
            CalendarIntent.Foregrounded -> refreshInBackground()
            is CalendarIntent.DaySelected -> selectDay(intent.date)
            CalendarIntent.PreviousMonth -> moveMonth(-1)
            CalendarIntent.NextMonth -> moveMonth(1)
            is CalendarIntent.AppointmentClicked -> sendEffect(CalendarEffect.OpenDetail(intent.id))
            CalendarIntent.AppointmentChanged -> refreshAfterChange()
        }
    }

    private fun load() {
        val current = state.value
        if (current.isLoadingMonth || current.isLoadingDay) return
        if (current.month != null && current.day != null && current.error == null) return
        loadMonthAndDay(current.selectedDate, showSkeleton = current.month == null)
    }

    /** User pull: keeps content and shows the pull-to-refresh indicator. */
    private fun refresh() {
        loadMonthAndDay(
            state.value.selectedDate,
            showSkeleton = false,
            showRefreshIndicator = true,
        )
    }

    /** Silent refresh when content is on screen; a coalesced load never repeats a running one. */
    private fun refreshInBackground() {
        val current = state.value
        if (current.isLoadingMonth || current.isLoadingDay) return
        if (current.month != null) {
            loadMonthAndDay(current.selectedDate, showSkeleton = false)
        } else {
            load()
        }
    }

    private fun selectDay(date: String) {
        if (date.isBlank()) return
        val current = state.value
        if (date == current.selectedDate && (current.day != null || current.isLoadingDay)) return
        val monthChanged = current.month == null || date.take(7) != current.selectedDate.take(7)
        // A pending month refresh must not be cancelled, or the grid would keep stale counts.
        if (monthChanged || current.isLoadingMonth) {
            loadMonthAndDay(date, showSkeleton = monthChanged, clearDay = true)
        } else {
            loadDay(date)
        }
    }

    private fun moveMonth(months: Int) {
        val target = calendarShiftMonth(state.value.selectedDate, months) ?: return
        loadMonthAndDay(target, showSkeleton = true)
    }

    /** Loads the month grid and the selected day together. */
    private fun loadMonthAndDay(
        date: String,
        showSkeleton: Boolean,
        showRefreshIndicator: Boolean = false,
        clearDay: Boolean = false,
    ) {
        loadJob?.cancel()
        dayJob?.cancel()
        setState {
            copy(
                selectedDate = date,
                month = if (showSkeleton) null else month,
                day = if (showSkeleton || clearDay) null else day,
                isLoadingMonth = true,
                isLoadingDay = true,
                isRefreshing = showRefreshIndicator,
                error = null,
            )
        }
        loadJob = viewModelScope.launch {
            try {
                val (month, day) = coroutineScope {
                    val monthResult = async { getCalendarMonth(date) }
                    val dayResult = async { getCalendarDay(date) }
                    monthResult.await() to dayResult.await()
                }
                // A replaced load must not show, even if its request could not be cancelled.
                ensureActive()
                if (state.value.selectedDate != date) return@launch
                setState {
                    copy(
                        month = month,
                        day = day,
                        isLoadingMonth = false,
                        isLoadingDay = false,
                        isRefreshing = false,
                        error = null,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                if (state.value.selectedDate != date) return@launch
                setState {
                    copy(
                        isLoadingMonth = false,
                        isLoadingDay = false,
                        isRefreshing = false,
                        error = calendarErrorMessage(error),
                    )
                }
            }
        }
    }

    /** Loads only the agenda of a day that belongs to the month already on screen. */
    private fun loadDay(date: String) {
        loadJob?.cancel()
        dayJob?.cancel()
        setState {
            copy(
                selectedDate = date,
                day = null,
                isLoadingMonth = false,
                isLoadingDay = true,
                isRefreshing = false,
                error = null,
            )
        }
        dayJob = viewModelScope.launch {
            try {
                val day = getCalendarDay(date)
                ensureActive()
                if (state.value.selectedDate != date) return@launch
                setState {
                    copy(day = day, isLoadingDay = false, isRefreshing = false, error = null)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                if (state.value.selectedDate != date) return@launch
                setState {
                    copy(
                        isLoadingDay = false,
                        isRefreshing = false,
                        error = calendarErrorMessage(error),
                    )
                }
            }
        }
    }

    /** Loaded or in flight: cancels the pending load and reloads silently for the selected date. */
    private fun refreshAfterChange() {
        val current = state.value
        if (
            current.month == null &&
            current.day == null &&
            !current.isLoadingMonth &&
            !current.isLoadingDay
        ) {
            return
        }
        loadMonthAndDay(current.selectedDate, showSkeleton = false)
    }
}

/** Server rejections (400) keep their message; the rest use the fixed project copy. */
internal fun calendarErrorMessage(error: Exception): String = when (error) {
    is AppError.Validation -> error.message
    AppError.Network -> OFFLINE_ERROR
    else -> SERVER_ERROR
}
