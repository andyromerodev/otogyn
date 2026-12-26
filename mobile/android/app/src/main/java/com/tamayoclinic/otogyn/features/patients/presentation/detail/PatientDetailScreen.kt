package com.tamayoclinic.otogyn.features.patients.presentation.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.R
import com.tamayoclinic.otogyn.core.designsystem.DetailGroup
import com.tamayoclinic.otogyn.core.designsystem.DetailItem
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeleton
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeletonVariant
import com.tamayoclinic.otogyn.core.designsystem.OtoGynColors
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTypography
import com.tamayoclinic.otogyn.core.designsystem.PrimaryButton
import com.tamayoclinic.otogyn.core.designsystem.ScreenTopBar
import com.tamayoclinic.otogyn.core.designsystem.SoftStarShape
import com.tamayoclinic.otogyn.core.designsystem.UrgentBadge
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.patients.domain.model.Patient
import com.tamayoclinic.otogyn.features.patients.presentation.form.BIRTH_DATE_FORMAT

private val HeroShape = RoundedCornerShape(
    topStart = 44.dp,
    topEnd = 44.dp,
    bottomEnd = 44.dp,
    bottomStart = 12.dp,
)

@Composable
fun PatientDetailScreen(
    viewModel: PatientDetailViewModel,
    onOpenEdit: (id: String) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Also runs on the way back from the edit form.
    LaunchedEffect(viewModel) { viewModel.onIntent(PatientDetailIntent.Load) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is PatientDetailEffect.OpenEdit -> onOpenEdit(effect.id)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = "Detalle del paciente",
            icon = R.drawable.ic_arrow_back,
            iconContentDescription = "Volver",
            onIconClick = onBack,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
        )
        state.error?.let { message ->
            ErrorView(message = message, onRetry = { viewModel.onIntent(PatientDetailIntent.Load) })
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val patient = state.patient
            if (patient != null) {
                Details(patient) { viewModel.onIntent(PatientDetailIntent.EditClicked) }
            } else if (state.showSkeleton) {
                LoadingSkeleton(
                    variant = LoadingSkeletonVariant.PatientDetail,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                )
            }
        }
    }
}

@Composable
private fun Details(patient: Patient, onEdit: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PatientHero(patient)
        DetailGroup(
            items = listOf(
                DetailItem(label = "Teléfono", value = patient.phone),
                DetailItem(label = "Email", value = patient.email),
                DetailItem(
                    label = "Fecha de nacimiento",
                    value = patient.birthDate?.format(BIRTH_DATE_FORMAT),
                ),
                DetailItem(label = "Documento", value = patient.documentId),
                DetailItem(label = "Notas administrativas", value = patient.administrativeNotes),
            ),
        )
        PrimaryButton(title = "Editar", onClick = onEdit)
    }
}

@Composable
private fun PatientHero(patient: Patient) {
    val isUrgent = patient.isUrgent || patient.hasUrgentAppointment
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
            if (isUrgent) {
                Row {
                    UrgentBadge()
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SelectionContainer {
                    Text(
                        text = patient.fullName,
                        color = Color.White,
                        style = OtoGynTypography.detailName,
                    )
                }
                Text(
                    text = patient.phone,
                    color = OtoGynColors.PrimarySoft,
                    style = OtoGynTypography.detailSubtitle,
                )
            }
        }
    }
}
