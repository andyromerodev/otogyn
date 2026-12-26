package com.tamayoclinic.otogyn.features.patients.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeleton
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeletonVariant
import com.tamayoclinic.otogyn.core.designsystem.PrimaryButton
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.patients.domain.model.Patient
import com.tamayoclinic.otogyn.features.patients.presentation.form.BIRTH_DATE_FORMAT
import com.tamayoclinic.otogyn.core.designsystem.UrgentBadge
import com.tamayoclinic.otogyn.features.patients.presentation.list.PatientListScreen

private const val MISSING = "No registrado"

@OptIn(ExperimentalMaterial3Api::class)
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
        TopAppBar(
            title = {
                Text(
                    text = "Detalle del paciente",
                    modifier = Modifier.semantics { heading() },
                )
            },
            navigationIcon = { TextButton(onClick = onBack) { Text("Volver") } },
        )
        state.error?.let { message ->
            ErrorView(message = message, onRetry = { viewModel.onIntent(PatientDetailIntent.Load) })
        }
        val patient = state.patient
        if (patient != null) {
            Details(patient) { viewModel.onIntent(PatientDetailIntent.EditClicked) }
        } else if (state.showSkeleton) {
            LoadingSkeleton(
                variant = LoadingSkeletonVariant.PatientDetail,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            )
        }
    }
}

@Composable
private fun Details(patient: Patient, onEdit: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SelectionContainer {
            Text(text = patient.fullName, style = MaterialTheme.typography.headlineMedium)
        }
        if (patient.isUrgent || patient.hasUrgentAppointment) UrgentBadge()
        Detail("Teléfono", patient.phone)
        Detail("Email", patient.email)
        Detail("Fecha de nacimiento", patient.birthDate?.format(BIRTH_DATE_FORMAT))
        Detail("Documento", patient.documentId)
        Detail("Notas administrativas", patient.administrativeNotes)
        PrimaryButton(title = "Editar", onClick = onEdit)
    }
}

@Composable
private fun Detail(label: String, value: String?) {
    // Read by a screen reader as one item: the label and its value.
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
