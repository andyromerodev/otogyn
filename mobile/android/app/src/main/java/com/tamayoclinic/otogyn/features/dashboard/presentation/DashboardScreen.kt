package com.tamayoclinic.otogyn.features.dashboard.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeleton
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeletonVariant
import com.tamayoclinic.otogyn.core.designsystem.LoadingView
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.dashboard.domain.model.DashboardSummary
import com.tamayoclinic.otogyn.features.dashboard.domain.model.TodayAppointment

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenDetail: (id: String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) { viewModel.onIntent(DashboardIntent.Load) }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is DashboardEffect.OpenDetail -> onOpenDetail(effect.id)
        }
    }

    DashboardContent(state = state, onIntent = viewModel::onIntent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardContent(state: DashboardState, onIntent: (DashboardIntent) -> Unit) {
    val summary = state.summary
    val error = state.error

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Inicio",
            modifier = Modifier
                .padding(start = 16.dp, top = 16.dp, end = 16.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        if (state.showSkeleton) {
            LoadingSkeleton(
                variant = LoadingSkeletonVariant.Dashboard,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        } else {
            PullToRefreshBox(
                isRefreshing = state.isLoading && summary != null,
                onRefresh = { onIntent(DashboardIntent.Refresh) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (summary == null) {
                        item {
                            when {
                                state.isLoading -> LoadingView()
                                error != null -> ErrorView(
                                    message = error,
                                    onRetry = { onIntent(DashboardIntent.Load) },
                                )
                            }
                        }
                    } else {
                        if (error != null) {
                            item {
                                ErrorView(
                                    message = error,
                                    onRetry = { onIntent(DashboardIntent.Refresh) },
                                )
                            }
                        }
                        item { Metrics(summary = summary) }
                        summary.activeConsultationLabel?.let { label ->
                            item { ActiveConsultation(label = label) }
                        }
                        item {
                            Text(
                                text = "Agenda de hoy",
                                modifier = Modifier.semantics { heading() },
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                        if (state.appointments.isEmpty()) {
                            item {
                                Text(
                                    text = "No hay citas para hoy",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        } else {
                            items(state.appointments, key = { it.id }) { appointment ->
                                AppointmentRow(appointment) {
                                    onIntent(DashboardIntent.AppointmentClicked(appointment.id))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Metrics(summary: DashboardSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard(label = "Hoy", value = summary.totalToday, modifier = Modifier.weight(1f))
            MetricCard(label = "Completadas", value = summary.completedToday, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard(label = "Pendientes", value = summary.pendingToday, modifier = Modifier.weight(1f))
            MetricCard(label = "Urgentes", value = summary.urgentToday, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun MetricCard(label: String, value: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(text = value.toString(), style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun ActiveConsultation(label: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = "Consulta activa", style = MaterialTheme.typography.labelLarge)
            Text(text = label, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun AppointmentRow(appointment: TodayAppointment, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            // No ripple or chevron: detail navigation arrives in Task 14.
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(text = appointment.patientName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${appointment.serviceName} · ${appointment.timeLabel}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (appointment.isUrgent) UrgentBadge()
            StatusBadge(appointment.statusLabel)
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
