package com.tamayoclinic.otogyn.features.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeleton
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeletonVariant
import com.tamayoclinic.otogyn.core.designsystem.LoadingView
import com.tamayoclinic.otogyn.core.format.appointmentStatusText
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarAppointment
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarBlockedSlot
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarDay
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarMonthDay

private val WEEK_DAYS = listOf("L", "M", "X", "J", "V", "S", "D")

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onOpenDetail: (id: String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // First entry loads with a skeleton; returning to the tab refreshes silently.
    LaunchedEffect(viewModel) { viewModel.onIntent(CalendarIntent.TabShown) }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is CalendarEffect.OpenDetail -> onOpenDetail(effect.id)
        }
    }

    CalendarContent(state = state, onIntent = viewModel::onIntent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarContent(state: CalendarState, onIntent: (CalendarIntent) -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Calendario",
            modifier = Modifier
                .padding(start = 16.dp, top = 16.dp, end = 16.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        when {
            state.showMonthSkeleton -> LoadingSkeleton(
                variant = LoadingSkeletonVariant.Calendar,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            state.month == null && state.error != null -> ErrorView(
                message = state.error,
                onRetry = { onIntent(CalendarIntent.Load) },
                modifier = Modifier.weight(1f),
            )
            state.month == null -> LoadingView(modifier = Modifier.weight(1f))
            else -> PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { onIntent(CalendarIntent.Refresh) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MonthHeader(
                        selectedDate = state.selectedDate,
                        onPrevious = { onIntent(CalendarIntent.PreviousMonth) },
                        onNext = { onIntent(CalendarIntent.NextMonth) },
                    )
                    MonthGrid(
                        days = state.month.days,
                        selectedDate = state.selectedDate,
                        onDaySelected = { onIntent(CalendarIntent.DaySelected(it)) },
                    )
                    DaySection(state = state, onIntent = onIntent)
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(
    selectedDate: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = onPrevious,
            modifier = Modifier.heightIn(min = 44.dp),
        ) {
            Text("Anterior")
        }
        Text(
            text = calendarMonthTitle(selectedDate),
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        TextButton(
            onClick = onNext,
            modifier = Modifier.heightIn(min = 44.dp),
        ) {
            Text("Siguiente")
        }
    }
}

@Composable
private fun MonthGrid(
    days: List<CalendarMonthDay>,
    selectedDate: String,
    onDaySelected: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            WEEK_DAYS.forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
        days.chunked(7).forEach { rowDays ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                rowDays.forEach { day ->
                    DayCell(
                        day = day,
                        isSelected = day.date == selectedDate,
                        onClick = { onDaySelected(day.date) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(7 - rowDays.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: CalendarMonthDay,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    val background = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
    val contentColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        !day.isCurrentMonth -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }
    val label = calendarDayAccessibilityLabel(day)
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(background)
            .then(
                if (day.isToday && !isSelected) {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.primary, shape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                selected = isSelected
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = day.dayOfMonth.toString(),
            color = contentColor,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (day.appointmentsCount > 0) {
            Text(
                text = day.appointmentsCount.toString(),
                color = contentColor,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun DaySection(state: CalendarState, onIntent: (CalendarIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = calendarDateDisplay(state.selectedDate),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        if (state.error != null) {
            ErrorView(
                message = state.error,
                onRetry = { onIntent(CalendarIntent.Load) },
            )
        }
        when {
            state.showDaySkeleton -> LoadingSkeleton(
                variant = LoadingSkeletonVariant.CalendarDay,
                modifier = Modifier.fillMaxWidth(),
            )
            state.day != null -> DayAgenda(
                day = state.day,
                emptyMessage = state.emptyDayMessage,
                onAppointmentClick = { onIntent(CalendarIntent.AppointmentClicked(it)) },
            )
        }
    }
}

@Composable
private fun DayAgenda(
    day: CalendarDay,
    emptyMessage: String?,
    onAppointmentClick: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        emptyMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        if (day.appointments.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                day.appointments.forEach { appointment ->
                    AppointmentCard(appointment) { onAppointmentClick(appointment.id) }
                }
            }
        }
        if (day.blockedSlots.isNotEmpty()) {
            Text(
                text = "Horarios bloqueados",
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                day.blockedSlots.forEach { slot -> BlockedSlotRow(slot) }
            }
        }
    }
}

@Composable
private fun AppointmentCard(appointment: CalendarAppointment, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = calendarTimeRangeLabel(appointment.startAt, appointment.endAt),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                )
                if (appointment.isUrgent) {
                    CalendarBadge(
                        text = "Urgente",
                        container = MaterialTheme.colorScheme.error,
                        content = MaterialTheme.colorScheme.onError,
                    )
                }
                CalendarBadge(
                    text = appointmentStatusText(appointment.status, appointment.statusLabel),
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(text = appointment.patientName, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${appointment.serviceName} · ${appointment.durationMinutes} min",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun BlockedSlotRow(slot: CalendarBlockedSlot) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = calendarTimeRangeLabel(slot.startsAt, slot.endsAt),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = slot.reason ?: "Bloqueado",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun CalendarBadge(
    text: String,
    container: Color,
    content: Color,
) {
    Surface(
        color = container,
        contentColor = content,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
