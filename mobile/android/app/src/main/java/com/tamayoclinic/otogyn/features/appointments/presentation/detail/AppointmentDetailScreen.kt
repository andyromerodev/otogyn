package com.tamayoclinic.otogyn.features.appointments.presentation.detail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.core.designsystem.AppointmentStatusBadge
import com.tamayoclinic.otogyn.core.designsystem.AppointmentStatusBadgeTone
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeleton
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeletonVariant
import com.tamayoclinic.otogyn.core.designsystem.PrimaryButton
import com.tamayoclinic.otogyn.core.designsystem.appointmentStatusBadgeTone
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentDateLabel
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentPriceLabel
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentStatusLabel
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentStatusText

private const val MISSING = "No registrado"

private val STATUS_OPTIONS = listOf(
    AppointmentStatus.Scheduled,
    AppointmentStatus.Confirmed,
    AppointmentStatus.CheckedIn,
    AppointmentStatus.InProgress,
    AppointmentStatus.Completed,
    AppointmentStatus.NoShow,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentDetailScreen(
    viewModel: AppointmentDetailViewModel,
    onChanged: () -> Unit,
    onOpenEdit: (id: String) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Also runs on the way back from the edit form.
    LaunchedEffect(viewModel) { viewModel.onIntent(AppointmentDetailIntent.Load) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            AppointmentDetailEffect.AppointmentChanged -> onChanged()
            is AppointmentDetailEffect.OpenEdit -> onOpenEdit(effect.id)
        }
    }
    BackHandler(enabled = !state.canNavigateBack) { }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = "Detalle de cita",
                    modifier = Modifier.semantics { heading() },
                )
            },
            navigationIcon = {
                TextButton(
                    onClick = onBack,
                    enabled = state.canNavigateBack,
                ) { Text("Volver") }
            },
        )
        state.error?.let { message ->
            ErrorView(message = message, onRetry = { viewModel.onIntent(AppointmentDetailIntent.Load) })
        }
        val appointment = state.appointment
        if (appointment != null) {
            Details(appointment, state, viewModel::onIntent)
        } else if (state.showSkeleton) {
            LoadingSkeleton(
                variant = LoadingSkeletonVariant.AppointmentDetail,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            )
        }
        if (state.showCancelConfirmation) {
            AlertDialog(
                onDismissRequest = { viewModel.onIntent(AppointmentDetailIntent.CancelDismissed) },
                title = { Text("¿Cancelar la cita?") },
                text = { Text("La cita se marcará como cancelada.") },
                confirmButton = {
                    TextButton(onClick = { viewModel.onIntent(AppointmentDetailIntent.CancelConfirmed) }) {
                        Text("Sí, cancelar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.onIntent(AppointmentDetailIntent.CancelDismissed) }) {
                        Text("Volver")
                    }
                },
            )
        }
    }
}

@Composable
private fun Details(
    appointment: AppointmentDetail,
    state: AppointmentDetailState,
    onIntent: (AppointmentDetailIntent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SelectionContainer {
            Text(text = appointment.patientName, style = MaterialTheme.typography.headlineMedium)
        }
        if (appointment.isUrgent) UrgentBadge()
        val statusText = appointmentStatusText(appointment.status, appointment.statusLabel)
        Detail("Servicio", appointment.serviceName)
        Detail("Fecha", appointmentDateLabel(appointment.startAt))
        Detail("Horario", appointment.timeLabel)
        if (appointmentStatusBadgeTone(appointment.status.wire) == AppointmentStatusBadgeTone.Error) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Estado",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                )
                AppointmentStatusBadge(
                    label = statusText,
                    status = appointment.status.wire,
                )
            }
        } else {
            Detail("Estado", statusText)
        }
        Detail("Motivo breve", appointment.reason)
        Detail("Notas administrativas", appointment.notes)
        Detail("Precio acordado", appointmentPriceLabel(appointment.agreedPrice))
        if (state.canModify) {
            PrimaryButton(
                title = "Editar",
                onClick = { onIntent(AppointmentDetailIntent.EditClicked) },
                isEnabled = !state.isSaving,
            )
            StatusPicker(
                appointment = appointment,
                statusText = statusText,
                isSaving = state.isSaving,
                onSelected = { onIntent(AppointmentDetailIntent.StatusSelected(it)) },
            )
            Button(
                onClick = { onIntent(AppointmentDetailIntent.CancelClicked) },
                enabled = !state.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) {
                Text("Cancelar cita")
            }
        }
    }
}

@Composable
private fun StatusPicker(
    appointment: AppointmentDetail,
    statusText: String,
    isSaving: Boolean,
    onSelected: (AppointmentStatus) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Cambiar estado",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(text = statusText)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                STATUS_OPTIONS.forEach { status ->
                    DropdownMenuItem(
                        text = { Text(appointmentStatusLabel(status)) },
                        enabled = status != appointment.status && !isSaving,
                        onClick = {
                            expanded = false
                            onSelected(status)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Detail(label: String, value: String?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
        SelectionContainer {
            Text(text = value ?: MISSING, style = MaterialTheme.typography.bodyLarge)
        }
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
