package com.tamayoclinic.otogyn.features.patients.presentation.list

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
import com.tamayoclinic.otogyn.features.patients.domain.model.Patient
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientFilter

@Composable
fun PatientListScreen(
    viewModel: PatientListViewModel,
    onOpenDetail: (id: String) -> Unit,
    onOpenCreate: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) { viewModel.onIntent(PatientListIntent.Load) }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is PatientListEffect.OpenDetail -> onOpenDetail(effect.id)
            PatientListEffect.OpenCreate -> onOpenCreate()
        }
    }

    PatientListContent(state = state, onIntent = viewModel::onIntent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PatientListContent(state: PatientListState, onIntent: (PatientListIntent) -> Unit) {
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        Text(
            text = "Pacientes",
            modifier = Modifier
                .padding(start = 16.dp, top = 16.dp, end = 16.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        FormField(
            label = "Nombre o seguimiento...",
            value = state.search,
            onValueChange = {
                listState.requestScrollToItem(0)
                onIntent(PatientListIntent.SearchChanged(it))
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            // The keyboard must not learn patient names.
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                imeAction = ImeAction.Search,
            ),
            // The search already runs while typing; the key only closes the keyboard.
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        )
        Filters(state = state) {
            listState.requestScrollToItem(0)
            onIntent(PatientListIntent.FilterSelected(it))
        }
        if (state.error != null && state.patients.isNotEmpty()) {
            ErrorView(message = state.error, onRetry = { onIntent(PatientListIntent.Refresh) })
        }
        if (state.showSkeleton) {
            LoadingSkeleton(
                variant = LoadingSkeletonVariant.PatientList,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        } else {
            PullToRefreshBox(
                isRefreshing = state.isLoading && state.patients.isNotEmpty(),
                onRefresh = { onIntent(PatientListIntent.Refresh) },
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
                    items(state.patients, key = { it.id }) { patient ->
                        PatientRow(patient) { onIntent(PatientListIntent.PatientClicked(patient.id)) }
                    }
                    if (state.patients.isEmpty()) {
                        item { Placeholder(state = state, onIntent = onIntent) }
                    } else if (state.isLoadingMore) {
                        item { LoadingView() }
                    } else if (state.canLoadMore && !state.isLoading) {
                        item {
                            if (state.error == null) {
                                // Composed only when the end of the list is reached.
                                LaunchedEffect(Unit) { onIntent(PatientListIntent.LoadMore) }
                            } else {
                                // No automatic retry: it would repeat for as long as it keeps failing.
                                PrimaryButton(
                                    title = "Cargar más",
                                    onClick = { onIntent(PatientListIntent.LoadMore) },
                                )
                            }
                        }
                    }
                }
            }
        }
        PrimaryButton(
            title = "Registrar paciente",
            onClick = { onIntent(PatientListIntent.CreateClicked) },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

/** What the list shows while it has no patients. */
@Composable
private fun Placeholder(state: PatientListState, onIntent: (PatientListIntent) -> Unit) {
    when {
        state.isLoading -> LoadingView()
        state.error != null ->
            ErrorView(message = state.error, onRetry = { onIntent(PatientListIntent.Load) })
        else -> Text(
            text = "No hay pacientes para mostrar.",
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Filters(state: PatientListState, onSelected: (PatientFilter) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PatientFilter.entries.forEach { filter ->
            FilterChip(
                selected = state.filter == filter,
                onClick = { onSelected(filter) },
                label = { Text(filter.label(state.allTotal)) },
            )
        }
    }
}

private fun PatientFilter.label(allTotal: Int): String = when (this) {
    PatientFilter.All -> "Todos ($allTotal)"
    PatientFilter.Today -> "Hoy"
    PatientFilter.Urgent -> "Urgentes"
    PatientFilter.FollowUp -> "Seguimiento"
}

@Composable
private fun PatientRow(patient: Patient, onClick: () -> Unit) {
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
            Text(text = patient.fullName, style = MaterialTheme.typography.titleMedium)
            Text(text = patient.phone, style = MaterialTheme.typography.bodyMedium)
            if (patient.isUrgent || patient.hasUrgentAppointment) UrgentBadge()
        }
    }
}

@Composable
internal fun UrgentBadge() {
    Surface(
        color = MaterialTheme.colorScheme.error,
        contentColor = MaterialTheme.colorScheme.onError,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text = "Urgente",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
