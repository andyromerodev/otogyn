package com.tamayoclinic.otogyn.features.appointments.presentation.list

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.FormField
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeleton
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeletonVariant
import com.tamayoclinic.otogyn.core.designsystem.LoadingView
import com.tamayoclinic.otogyn.core.designsystem.PrimaryButton
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.appointments.domain.model.Appointment
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentFilter
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentListSubtitle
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        Text(
            text = "Citas",
            modifier = Modifier
                .padding(start = 16.dp, top = 16.dp, end = 16.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        FormField(
            label = "Buscar por paciente, servicio, motivo o notas",
            value = state.search,
            onValueChange = {
                listState.requestScrollToItem(0)
                onIntent(AppointmentListIntent.SearchChanged(it))
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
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
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.appointments, key = { it.id }) { appointment ->
                        AppointmentRow(appointment) {
                            onIntent(AppointmentListIntent.AppointmentClicked(appointment.id))
                        }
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
        PrimaryButton(
            title = "Nueva cita",
            onClick = { onIntent(AppointmentListIntent.CreateClicked) },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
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
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        else -> Text(
            text = "No se encontraron citas con estos filtros.",
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            style = MaterialTheme.typography.bodyLarge,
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
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppointmentFilter.entries.forEach { filter ->
            FilterChip(
                selected = state.filter == filter,
                onClick = { onSelected(filter) },
                label = { Text(filter.label(state.allTotal)) },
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
private fun AppointmentRow(appointment: Appointment, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = appointment.patientName, style = MaterialTheme.typography.titleMedium)
            Text(
                text = appointmentListSubtitle(
                    serviceName = appointment.serviceName,
                    startAt = appointment.startAt,
                    timeLabel = appointment.timeLabel,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (appointment.isUrgent) UrgentBadge()
            StatusBadge(appointmentStatusText(appointment.status, appointment.statusLabel))
        }
    }
}

@Composable
private fun StatusBadge(label: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun UrgentBadge() {
    Surface(
        color = MaterialTheme.colorScheme.error,
        contentColor = MaterialTheme.colorScheme.onError,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text = "Urgente",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
