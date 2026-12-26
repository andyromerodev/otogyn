package com.tamayoclinic.otogyn.features.appointments.presentation.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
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
import com.tamayoclinic.otogyn.core.designsystem.OtoGynFilterChip
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTypography
import com.tamayoclinic.otogyn.core.designsystem.PrimaryButton
import com.tamayoclinic.otogyn.core.designsystem.PrimaryExtendedFab
import com.tamayoclinic.otogyn.core.designsystem.ScheduleBox
import com.tamayoclinic.otogyn.core.designsystem.SearchField
import com.tamayoclinic.otogyn.core.designsystem.UrgentBadge
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.appointments.domain.model.Appointment
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentFilter
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentDateBox
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentListTime
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentStatusText

@Composable
fun AppointmentListScreen(
    viewModel: AppointmentListViewModel,
    onOpenDetail: (id: String) -> Unit,
    onOpenCreate: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) { viewModel.onIntent(AppointmentListIntent.Load) }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is AppointmentListEffect.OpenDetail -> onOpenDetail(effect.id)
            AppointmentListEffect.OpenCreate -> onOpenCreate()
        }
    }

    AppointmentListContent(state = state, onIntent = viewModel::onIntent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppointmentListContent(state: AppointmentListState, onIntent: (AppointmentListIntent) -> Unit) {
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SearchField(
                label = "Buscar por paciente, servicio, motivo o notas",
                value = state.search,
                onValueChange = {
                    listState.requestScrollToItem(0)
                    onIntent(AppointmentListIntent.SearchChanged(it))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp),
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Search,
                ),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            )
            Filters(state = state) {
                listState.requestScrollToItem(0)
                onIntent(AppointmentListIntent.FilterSelected(it))
            }
            if (state.error != null && state.appointments.isNotEmpty()) {
                ErrorView(message = state.error, onRetry = { onIntent(AppointmentListIntent.Refresh) })
            }
            if (state.showSkeleton) {
                LoadingSkeleton(
                    variant = LoadingSkeletonVariant.AppointmentList,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            } else {
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { onIntent(AppointmentListIntent.Refresh) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 104.dp,
                        ),
                    ) {
                        itemsIndexed(
                            state.appointments,
                            key = { _, appointment -> appointment.id },
                        ) { index, appointment ->
                            AppointmentRow(
                                appointment = appointment,
                                onClick = {
                                    onIntent(AppointmentListIntent.AppointmentClicked(appointment.id))
                                },
                                modifier = Modifier.padding(
                                    bottom = if (index == state.appointments.lastIndex) 0.dp else 10.dp,
                                ),
                            )
                        }
                        if (state.appointments.isEmpty()) {
                            item { Placeholder(state = state, onIntent = onIntent) }
                        } else if (state.isLoadingMore) {
                            item { LoadingView() }
                        } else if (state.canLoadMore && !state.isLoading) {
                            item {
                                if (state.error == null) {
                                    LaunchedEffect(Unit) { onIntent(AppointmentListIntent.LoadMore) }
                                } else {
                                    PrimaryButton(
                                        title = "Cargar más",
                                        onClick = { onIntent(AppointmentListIntent.LoadMore) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        PrimaryExtendedFab(
            title = "Nueva cita",
            onClick = { onIntent(AppointmentListIntent.CreateClicked) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        )
    }
}

@Composable
private fun Placeholder(state: AppointmentListState, onIntent: (AppointmentListIntent) -> Unit) {
    when {
        state.isLoading -> LoadingView()
        state.error != null ->
            ErrorView(message = state.error, onRetry = { onIntent(AppointmentListIntent.Load) })
        state.allTotal == 0 -> Text(
            text = "Aún no hay citas registradas.",
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            color = OtoGynColors.TextSecondary,
            style = OtoGynTypography.emptyState,
            textAlign = TextAlign.Center,
        )
        else -> Text(
            text = "No se encontraron citas con estos filtros.",
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            color = OtoGynColors.TextSecondary,
            style = OtoGynTypography.emptyState,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Filters(state: AppointmentListState, onSelected: (AppointmentFilter) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppointmentFilter.entries.forEach { filter ->
            OtoGynFilterChip(
                label = filter.label(state.allTotal),
                selected = state.filter == filter,
                onClick = { onSelected(filter) },
            )
        }
    }
}

private fun AppointmentFilter.label(allTotal: Int): String = when (this) {
    AppointmentFilter.All -> "Todas ($allTotal)"
    AppointmentFilter.Today -> "Hoy"
    AppointmentFilter.CurrentWeek -> "Esta semana"
    AppointmentFilter.LastWeek -> "Semana pasada"
    AppointmentFilter.CurrentMonth -> "Este mes"
    AppointmentFilter.LastMonth -> "Mes pasado"
}

@Composable
private fun AppointmentRow(
    appointment: Appointment,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = OtoGynColors.Card,
        contentColor = OtoGynColors.Text,
        border = BorderStroke(1.dp, OtoGynColors.TonalSurface),
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val date = appointmentDateBox(appointment.startAt)
            ScheduleBox {
                Text(
                    text = date.day,
                    color = OtoGynColors.Primary,
                    style = OtoGynTypography.dateDay,
                    maxLines = 1,
                )
                if (date.month.isNotEmpty()) {
                    Text(
                        text = date.month,
                        color = OtoGynColors.Primary,
                        style = OtoGynTypography.dateMonth,
                        maxLines = 1,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = appointment.patientName,
                    color = OtoGynColors.Text,
                    style = OtoGynTypography.rowTitle,
                )
                Text(
                    text = appointment.serviceName,
                    color = OtoGynColors.TextSecondary,
                    style = OtoGynTypography.rowSecondary,
                )
            }
            TimeAndStatus(appointment)
        }
    }
}

/** The right column of a card: start time above the status chip, both centered. */
@Composable
private fun TimeAndStatus(appointment: Appointment) {
    // Grows with the font scale so the status chip stays on one line.
    val columnWidth = (96 * LocalDensity.current.fontScale).coerceIn(96f, 150f).dp
    Column(
        modifier = Modifier.width(columnWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val time = appointmentListTime(appointment.status, appointment.timeLabel)
        if (time != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_schedule),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = OtoGynColors.Primary,
                )
                Text(text = time, color = OtoGynColors.Text, style = OtoGynTypography.rowTime)
            }
        }
        val chip = Modifier.fillMaxWidth()
        if (appointment.isUrgent && appointment.status != AppointmentStatus.Cancelled) {
            UrgentBadge(chip)
        } else {
            AppointmentStatusBadge(
                label = appointmentStatusText(appointment.status, appointment.statusLabel),
                status = appointment.status.wire,
                modifier = chip,
            )
        }
    }
}
