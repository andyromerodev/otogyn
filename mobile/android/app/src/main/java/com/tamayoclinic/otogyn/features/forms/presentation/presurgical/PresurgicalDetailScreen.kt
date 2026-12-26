package com.tamayoclinic.otogyn.features.forms.presentation.presurgical

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalForm
import com.tamayoclinic.otogyn.features.forms.presentation.FormSection
import com.tamayoclinic.otogyn.features.forms.presentation.formDateTimeLong
import com.tamayoclinic.otogyn.features.forms.presentation.presurgicalSections
import com.tamayoclinic.otogyn.features.forms.presentation.presurgicalStatusLabel

@Composable
fun PresurgicalDetailScreen(
    viewModel: PresurgicalDetailViewModel,
    onChanged: () -> Unit,
    onOpenPatient: (patientId: String) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) { viewModel.onIntent(PresurgicalDetailIntent.Load) }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            PresurgicalDetailEffect.Changed -> onChanged()
        }
    }

    // Leaving would cancel the change and the list would not hear about it.
    BackHandler(enabled = state.isMarking) {}

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTopBar(
            title = "Fichas prequirúrgicas",
            icon = R.drawable.ic_arrow_back,
            iconContentDescription = "Volver",
            onIconClick = onBack,
            isEnabled = !state.isMarking,
        )
        val form = state.form
        val loadError = state.loadError
        when {
            loadError != null -> ErrorView(
                message = loadError,
                onRetry = { viewModel.onIntent(PresurgicalDetailIntent.Retry) },
            )
            form == null -> LoadingSkeleton(variant = LoadingSkeletonVariant.PatientDetail)
            else -> {
                Header(form, onOpenPatient)
                if (form.status == "pending_review") {
                    PrimaryButton(
                        title = if (state.isMarking) "Guardando..." else "Marcar como revisada",
                        onClick = { viewModel.onIntent(PresurgicalDetailIntent.MarkReviewed) },
                        isEnabled = !state.isMarking,
                    )
                }
                state.actionError?.let {
                    Text(text = it, color = OtoGynColors.Error, style = OtoGynTypography.body)
                }
                presurgicalSections(form).forEach { Section(it) }
            }
        }
    }
}

@Composable
private fun Header(form: PresurgicalForm, onOpenPatient: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = form.fullName,
            modifier = Modifier.semantics { heading() },
            color = OtoGynColors.Text,
            style = OtoGynTypography.sectionTitle,
        )
        Text(
            text = "${form.proposedProcedure} · recibida ${formDateTimeLong(form.createdAt)}",
            color = OtoGynColors.TextSecondary,
            style = OtoGynTypography.body,
        )
        val patientId = form.patientId
        val status = presurgicalStatusLabel(form.status)
        Text(
            text = if (patientId == null) "$status · Sin paciente vinculado" else status,
            color = OtoGynColors.TextSecondary,
            style = OtoGynTypography.body,
        )
        if (patientId != null) {
            TextButton(onClick = { onOpenPatient(patientId) }) { Text("Ver paciente vinculado") }
        }
    }
}

@Composable
private fun Section(section: FormSection) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = section.title,
            modifier = Modifier.semantics { heading() },
            color = OtoGynColors.Text,
            style = OtoGynTypography.dayHeading,
        )
        DetailGroup(items = section.rows.map { DetailItem(it.label, it.value, isAlert = it.isAlert) })
        if (section.items.isNotEmpty()) {
            DetailGroup(items = section.items.map { DetailItem(it.title, it.lines.joinToString("\n")) })
        }
    }
}
