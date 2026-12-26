package com.tamayoclinic.otogyn.features.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.R
import com.tamayoclinic.otogyn.core.designsystem.AppointmentStatusBadge
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeleton
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeletonVariant
import com.tamayoclinic.otogyn.core.designsystem.LoadingView
import com.tamayoclinic.otogyn.core.designsystem.OtoGynColors
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTypography
import com.tamayoclinic.otogyn.core.designsystem.ScheduleBox
import com.tamayoclinic.otogyn.core.designsystem.UrgentBadge
import com.tamayoclinic.otogyn.core.designsystem.groupedRowCorners
import com.tamayoclinic.otogyn.core.designsystem.groupedRowShape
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
                    MonthCard(
                        selectedDate = state.selectedDate,
                        days = state.month.days,
                        onPrevious = { onIntent(CalendarIntent.PreviousMonth) },
                        onNext = { onIntent(CalendarIntent.NextMonth) },
                        onDaySelected = { onIntent(CalendarIntent.DaySelected(it)) },
                    )
                    DaySection(state = state, onIntent = onIntent)
                }
            }
        }
    }
}

@Composable
private fun MonthCard(
    selectedDate: String,
    days: List<CalendarMonthDay>,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDaySelected: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = OtoGynColors.Card,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MonthHeader(
                selectedDate = selectedDate,
                onPrevious = onPrevious,
                onNext = onNext,
            )
            MonthGrid(
                days = days,
                selectedDate = selectedDate,
                onDaySelected = onDaySelected,
            )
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
        MonthNavButton(
            icon = R.drawable.ic_chevron_left,
            contentDescription = "Anterior",
            onClick = onPrevious,
        )
        Text(
            text = calendarMonthTitle(selectedDate),
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            color = OtoGynColors.Text,
            style = OtoGynTypography.sectionTitle,
            textAlign = TextAlign.Center,
        )
        MonthNavButton(
            icon = R.drawable.ic_chevron_right,
            contentDescription = "Siguiente",
            onClick = onNext,
        )
    }
}

@Composable
private fun MonthNavButton(
    icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 38.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(OtoGynColors.TonalSurface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = OtoGynColors.Primary,
                modifier = Modifier.size(22.dp),
            )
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
                    color = OtoGynColors.TextSecondary,
                    style = OtoGynTypography.weekday,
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
    val shape = RoundedCornerShape(14.dp)
    val background = if (isSelected) OtoGynColors.Primary else Color.Transparent
    val contentColor = when {
        isSelected -> Color.White
        !day.isCurrentMonth -> OtoGynColors.TextSecondary
        else -> OtoGynColors.Text
    }
    val label = calendarDayAccessibilityLabel(day)
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(background)
            .then(
                if (day.isToday && !isSelected) {
                    Modifier.border(1.dp, OtoGynColors.Primary, shape)
                } else {
                    Modifier
                },
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                selected = isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                color = contentColor,
                style = if (isSelected) {
                    OtoGynTypography.dayNumberSelected
                } else {
                    OtoGynTypography.dayNumber
                },
            )
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            day.appointmentsCount == 0 -> Color.Transparent
                            isSelected -> Color.White
                            else -> OtoGynColors.Primary
                        },
                    ),
            )
        }
    }
}

@Composable
private fun DaySection(state: CalendarState, onIntent: (CalendarIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = calendarDateHeading(state.selectedDate),
            modifier = Modifier.semantics { heading() },
            color = OtoGynColors.Text,
            style = OtoGynTypography.dayHeading,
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
                color = OtoGynColors.TextSecondary,
                style = OtoGynTypography.emptyState,
            )
        }
        if (day.appointments.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                day.appointments.forEachIndexed { index, appointment ->
                    AppointmentCard(
                        appointment = appointment,
                        shape = groupedRowShape(groupedRowCorners(index, day.appointments.size)),
                        onClick = { onAppointmentClick(appointment.id) },
                    )
                }
            }
        }
        if (day.blockedSlots.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Horarios bloqueados",
                    modifier = Modifier.semantics { heading() },
                    color = OtoGynColors.Text,
                    style = OtoGynTypography.dayHeading,
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    day.blockedSlots.forEach { slot -> BlockedSlotRow(slot) }
                }
            }
        }
    }
}

@Composable
private fun AppointmentCard(
    appointment: CalendarAppointment,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {},
        shape = shape,
        color = OtoGynColors.Card,
        contentColor = OtoGynColors.Text,
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScheduleBox {
                Text(
                    text = calendarTimeLabel(appointment.startAt),
                    color = OtoGynColors.Primary,
                    style = OtoGynTypography.timeBox,
                    maxLines = 1,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = appointment.patientName,
                    color = OtoGynColors.Text,
                    style = OtoGynTypography.rowTitle,
                )
                Text(
                    text = "${appointment.serviceName} · ${appointment.durationMinutes} min",
                    color = OtoGynColors.TextSecondary,
                    style = OtoGynTypography.rowSecondary,
                )
            }
            if (appointment.isUrgent) {
                UrgentBadge()
            } else {
                AppointmentStatusBadge(
                    label = appointmentStatusText(appointment.status, appointment.statusLabel),
                    status = appointment.status,
                )
            }
        }
    }
}

@Composable
private fun BlockedSlotRow(slot: CalendarBlockedSlot) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(16.dp),
        color = OtoGynColors.PendingSoft,
        contentColor = OtoGynColors.OnPendingSoft,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_block),
                contentDescription = null,
                tint = OtoGynColors.OnPendingSoft,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = calendarTimeRangeLabel(slot.startsAt, slot.endsAt),
                color = OtoGynColors.OnPendingSoft,
                style = OtoGynTypography.timeBox,
                maxLines = 1,
            )
            Text(
                text = slot.reason ?: "Bloqueado",
                modifier = Modifier.weight(1f),
                color = OtoGynColors.OnPendingSoft,
                style = OtoGynTypography.body,
            )
        }
    }
}
