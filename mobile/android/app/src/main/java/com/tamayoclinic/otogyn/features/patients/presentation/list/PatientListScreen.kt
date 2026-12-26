package com.tamayoclinic.otogyn.features.patients.presentation.list

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.InitialsAvatar
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeleton
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeletonVariant
import com.tamayoclinic.otogyn.core.designsystem.LoadingView
import com.tamayoclinic.otogyn.core.designsystem.OtoGynColors
import com.tamayoclinic.otogyn.core.designsystem.OtoGynFilterChip
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTypography
import com.tamayoclinic.otogyn.core.designsystem.PrimaryButton
import com.tamayoclinic.otogyn.core.designsystem.PrimaryExtendedFab
import com.tamayoclinic.otogyn.core.designsystem.SearchField
import com.tamayoclinic.otogyn.core.designsystem.UrgentBadge
import com.tamayoclinic.otogyn.core.designsystem.groupedRowCorners
import com.tamayoclinic.otogyn.core.designsystem.groupedRowShape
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SearchField(
                label = "Nombre o seguimiento...",
                value = state.search,
                onValueChange = {
                    listState.requestScrollToItem(0)
                    onIntent(PatientListIntent.SearchChanged(it))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp),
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
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 104.dp,
                        ),
                    ) {
                        itemsIndexed(
                            state.patients,
                            key = { _, patient -> patient.id },
                        ) { index, patient ->
                            val corners = groupedRowCorners(index, state.patients.size)
                            PatientRow(
                                patient = patient,
                                shape = groupedRowShape(corners),
                                onClick = { onIntent(PatientListIntent.PatientClicked(patient.id)) },
                                modifier = Modifier.padding(
                                    bottom = if (index == state.patients.lastIndex) 0.dp else 3.dp,
                                ),
                            )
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
        }
        PrimaryExtendedFab(
            title = "Registrar paciente",
            onClick = { onIntent(PatientListIntent.CreateClicked) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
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
            color = OtoGynColors.TextSecondary,
            style = OtoGynTypography.emptyState,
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
            .padding(horizontal = 16.dp)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PatientFilter.entries.forEach { filter ->
            OtoGynFilterChip(
                label = filter.label(state.allTotal),
                selected = state.filter == filter,
                onClick = { onSelected(filter) },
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
private fun PatientRow(
    patient: Patient,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = OtoGynColors.Card,
        contentColor = OtoGynColors.Text,
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InitialsAvatar(name = patient.fullName)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = patient.fullName,
                    color = OtoGynColors.Text,
                    style = OtoGynTypography.rowTitle,
                )
                Text(
                    text = patient.phone,
                    color = OtoGynColors.TextSecondary,
                    style = OtoGynTypography.rowSecondary,
                )
            }
            if (patient.isUrgent || patient.hasUrgentAppointment) UrgentBadge()
        }
    }
}
