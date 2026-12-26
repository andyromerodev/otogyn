package com.tamayoclinic.otogyn.features.appointments.presentation.detail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.R
import com.tamayoclinic.otogyn.core.designsystem.AppointmentStatusBadge
import com.tamayoclinic.otogyn.core.designsystem.AppointmentStatusBadgeTone
import com.tamayoclinic.otogyn.core.designsystem.DetailBadge
import com.tamayoclinic.otogyn.core.designsystem.DetailGroup
import com.tamayoclinic.otogyn.core.designsystem.DetailItem
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeleton
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeletonVariant
import com.tamayoclinic.otogyn.core.designsystem.OtoGynColors
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTypography
import com.tamayoclinic.otogyn.core.designsystem.ScreenTopBar
import com.tamayoclinic.otogyn.core.designsystem.SoftStarShape
import com.tamayoclinic.otogyn.core.designsystem.UrgentBadge
import com.tamayoclinic.otogyn.core.designsystem.appointmentStatusBadgeTone
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentDateLabel
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentListSubtitle
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentPriceLabel
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentStatusLabel
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentStatusText
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentTimeRangeLabel

private val STATUS_OPTIONS = listOf(
    AppointmentStatus.Scheduled,
    AppointmentStatus.Confirmed,
    AppointmentStatus.CheckedIn,
    AppointmentStatus.InProgress,
    AppointmentStatus.Completed,
    AppointmentStatus.NoShow,
)

private val HeroShape = RoundedCornerShape(
    topStart = 44.dp,
    topEnd = 44.dp,
    bottomEnd = 44.dp,
    bottomStart = 12.dp,
)

/** Actions stay side by side until very large text would squeeze their labels. */
internal fun detailActionColumns(fontScale: Float): Int = if (fontScale >= 1.5f) 1 else 2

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
        ScreenTopBar(
            title = "Detalle de cita",
            icon = R.drawable.ic_arrow_back,
            iconContentDescription = "Volver",
            onIconClick = onBack,
            isEnabled = state.canNavigateBack,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
        )
        state.error?.let { message ->
            ErrorView(message = message, onRetry = { viewModel.onIntent(AppointmentDetailIntent.Load) })
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val appointment = state.appointment
            if (appointment != null) {
                Details(appointment, state, viewModel::onIntent)
            } else if (state.showSkeleton) {
                LoadingSkeleton(
                    variant = LoadingSkeletonVariant.AppointmentDetail,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                )
            }
        }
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
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppointmentHero(appointment)
        DetailGroup(items = detailItems(appointment))
        if (state.canModify) {
            AppointmentActions(
                appointment = appointment,
                isSaving = state.isSaving,
                onIntent = onIntent,
            )
        }
    }
}

@Composable
private fun AppointmentHero(appointment: AppointmentDetail) {
    val statusText = appointmentStatusText(appointment.status, appointment.statusLabel)
    val subtitle = appointmentListSubtitle(
        serviceName = appointment.serviceName,
        timeLabel = appointment.timeLabel,
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HeroShape)
            .background(OtoGynColors.Primary),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 16.dp, y = (-18).dp)
                .size(130.dp)
                .background(Color.White.copy(alpha = 0.12f), SoftStarShape())
                .clearAndSetSemantics {},
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppointmentStatusBadge(label = statusText, status = appointment.status.wire)
                if (appointment.isUrgent) UrgentBadge()
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SelectionContainer {
                    Text(
                        text = appointment.patientName,
                        color = Color.White,
                        style = OtoGynTypography.detailName,
                    )
                }
                Text(
                    text = subtitle,
                    color = OtoGynColors.PrimarySoft,
                    style = OtoGynTypography.detailSubtitle,
                )
            }
        }
    }
}

private fun detailItems(appointment: AppointmentDetail): List<DetailItem> {
    val statusText = appointmentStatusText(appointment.status, appointment.statusLabel)
    val statusItem = if (appointmentStatusBadgeTone(appointment.status.wire) == AppointmentStatusBadgeTone.Error) {
        DetailItem(
            label = "Estado",
            value = statusText,
            badge = DetailBadge(label = statusText, status = appointment.status.wire),
        )
    } else {
        DetailItem(label = "Estado", value = statusText)
    }
    return listOf(
        DetailItem(label = "Servicio", value = appointment.serviceName),
        DetailItem(label = "Fecha", value = appointmentDateLabel(appointment.startAt)),
        DetailItem(label = "Horario", value = appointmentTimeRangeLabel(appointment.timeLabel)),
        statusItem,
        DetailItem(label = "Motivo breve", value = appointment.reason),
        DetailItem(label = "Notas administrativas", value = appointment.notes),
        DetailItem(
            label = "Precio acordado",
            value = appointment.agreedPrice?.let(::appointmentPriceLabel),
        ),
    )
}

@Composable
private fun AppointmentActions(
    appointment: AppointmentDetail,
    isSaving: Boolean,
    onIntent: (AppointmentDetailIntent) -> Unit,
) {
    val columns = detailActionColumns(LocalDensity.current.fontScale)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (columns == 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EditButton(
                    isEnabled = !isSaving,
                    onClick = { onIntent(AppointmentDetailIntent.EditClicked) },
                    modifier = Modifier.weight(1.1f),
                )
                StatusPickerButton(
                    appointment = appointment,
                    isSaving = isSaving,
                    onSelected = { onIntent(AppointmentDetailIntent.StatusSelected(it)) },
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EditButton(
                    isEnabled = !isSaving,
                    onClick = { onIntent(AppointmentDetailIntent.EditClicked) },
                    modifier = Modifier.fillMaxWidth(),
                )
                StatusPickerButton(
                    appointment = appointment,
                    isSaving = isSaving,
                    onSelected = { onIntent(AppointmentDetailIntent.StatusSelected(it)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        CancelButton(
            isEnabled = !isSaving,
            onClick = { onIntent(AppointmentDetailIntent.CancelClicked) },
        )
    }
}

@Composable
private fun EditButton(
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = isEnabled,
        modifier = modifier.heightIn(min = 56.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(text = "Editar", style = OtoGynTypography.buttonLabel)
    }
}

@Composable
private fun StatusPickerButton(
    appointment: AppointmentDetail,
    isSaving: Boolean,
    onSelected: (AppointmentStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val statusText = appointmentStatusText(appointment.status, appointment.statusLabel)
    Box(modifier = modifier) {
        Button(
            onClick = { expanded = true },
            enabled = !isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .semantics { stateDescription = statusText },
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = OtoGynColors.PrimarySoft,
                contentColor = OtoGynColors.OnPrimaryContainer,
                disabledContainerColor = OtoGynColors.PrimarySoft.copy(alpha = 0.6f),
                disabledContentColor = OtoGynColors.OnPrimaryContainer.copy(alpha = 0.5f),
            ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "Cambiar estado",
                    style = OtoGynTypography.buttonLabel,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_down),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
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

@Composable
private fun CancelButton(
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = isEnabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = OtoGynColors.UrgentSoft,
            contentColor = OtoGynColors.Error,
            disabledContainerColor = OtoGynColors.UrgentSoft.copy(alpha = 0.6f),
            disabledContentColor = OtoGynColors.Error.copy(alpha = 0.5f),
        ),
    ) {
        Text(text = "Cancelar cita", style = OtoGynTypography.buttonLabel)
    }
}
