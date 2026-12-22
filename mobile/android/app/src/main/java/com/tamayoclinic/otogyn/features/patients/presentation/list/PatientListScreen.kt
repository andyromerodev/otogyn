package com.tamayoclinic.otogyn.features.patients.presentation.list

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.FormField
import com.tamayoclinic.otogyn.core.designsystem.LoadingView
import com.tamayoclinic.otogyn.core.designsystem.PrimaryButton
import com.tamayoclinic.otogyn.features.patients.domain.model.Patient
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PatientListScreen(
    viewModel: PatientListViewModel,
    onOpenDetail: (id: String) -> Unit,
    onOpenCreate: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnOpenDetail by rememberUpdatedState(onOpenDetail)
    val currentOnOpenCreate by rememberUpdatedState(onOpenCreate)

    LaunchedEffect(viewModel) { viewModel.onIntent(PatientListIntent.Load) }

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Immediate dispatch: an effect is never taken from the channel and then dropped.
            withContext(Dispatchers.Main.immediate) {
                viewModel.effects.collect { effect ->
                    when (effect) {
                        is PatientListEffect.OpenDetail -> currentOnOpenDetail(effect.id)
                        PatientListEffect.OpenCreate -> currentOnOpenCreate()
                    }
                }
            }
        }
    }

    PatientListContent(state = state, onIntent = viewModel::onIntent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PatientListContent(state: PatientListState, onIntent: (PatientListIntent) -> Unit) {
    val listState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxSize()) {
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
        )
        Filters(state = state) {
            listState.requestScrollToItem(0)
            onIntent(PatientListIntent.FilterSelected(it))
        }
        if (state.error != null && state.patients.isNotEmpty()) {
            ErrorView(message = state.error, onRetry = { onIntent(PatientListIntent.Refresh) })
        }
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
private fun UrgentBadge() {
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
