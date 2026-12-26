package com.tamayoclinic.otogyn.features.forms.presentation.preevaluation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.R
import com.tamayoclinic.otogyn.core.designsystem.AppointmentStatusBadge
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.InitialsAvatar
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeleton
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeletonVariant
import com.tamayoclinic.otogyn.core.designsystem.LoadingView
import com.tamayoclinic.otogyn.core.designsystem.OtoGynColors
import com.tamayoclinic.otogyn.core.designsystem.OtoGynFilterChip
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTypography
import com.tamayoclinic.otogyn.core.designsystem.PrimaryButton
import com.tamayoclinic.otogyn.core.designsystem.SearchField
import com.tamayoclinic.otogyn.core.designsystem.groupedRowCorners
import com.tamayoclinic.otogyn.core.designsystem.groupedRowShape
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.forms.domain.model.FormFilter
import com.tamayoclinic.otogyn.features.forms.domain.model.PreEvaluationForm
import com.tamayoclinic.otogyn.features.forms.presentation.deletePreEvaluationMessage
import com.tamayoclinic.otogyn.features.forms.presentation.filterLabel
import com.tamayoclinic.otogyn.features.forms.presentation.formDate
import com.tamayoclinic.otogyn.features.forms.presentation.preEvaluationStatusLabel

@Composable
fun PreEvaluationListScreen(
    viewModel: PreEvaluationListViewModel,
    onOpenDetail: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) { viewModel.onIntent(PreEvaluationListIntent.Load) }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is PreEvaluationListEffect.OpenDetail -> onOpenDetail(effect.id)
        }
    }

    val list = state.list
    PagedFormList(
        list = list,
        searchLabel = "Nombre, telefono o email...",
        emptyMessage = if (list.allTotal == 0) {
            "Aun no se ha recibido ningun formulario."
        } else {
            "No se encontraron formularios con estos filtros."
        },
        idOf = { it.id },
        onSearchChange = { viewModel.onIntent(PreEvaluationListIntent.SearchChanged(it)) },
        onFilterSelected = { viewModel.onIntent(PreEvaluationListIntent.FilterSelected(it)) },
        onRefresh = { viewModel.onIntent(PreEvaluationListIntent.Refresh) },
        onRetry = { viewModel.onIntent(PreEvaluationListIntent.Load) },
        onLoadMore = { viewModel.onIntent(PreEvaluationListIntent.LoadMore) },
        modifier = modifier,
        header = {
            Text(
                text = "${list.allTotal} formularios recibidos",
                color = OtoGynColors.TextSecondary,
                style = OtoGynTypography.body,
            )
            state.successMessage?.let {
                Text(text = it, color = OtoGynColors.Primary, style = OtoGynTypography.body)
            }
            state.actionError?.let {
                Text(text = it, color = OtoGynColors.Error, style = OtoGynTypography.body)
            }
        },
        row = { form, shape, rowModifier ->
            PreEvaluationRow(
                form = form,
                shape = shape,
                isDeleteEnabled = !state.isDeleting,
                onClick = { viewModel.onIntent(PreEvaluationListIntent.FormClicked(form.id)) },
                onDelete = { viewModel.onIntent(PreEvaluationListIntent.DeleteClicked(form)) },
                modifier = rowModifier,
            )
        },
    )

    state.pendingDelete?.let { form ->
        AlertDialog(
            onDismissRequest = { viewModel.onIntent(PreEvaluationListIntent.DeleteDismissed) },
            title = { Text("¿Eliminar paciente de pre-evaluación?") },
            text = { Text(deletePreEvaluationMessage(form.fullName)) },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.onIntent(PreEvaluationListIntent.DeleteConfirmed) },
                    enabled = !state.isDeleting,
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.onIntent(PreEvaluationListIntent.DeleteDismissed) },
                    enabled = !state.isDeleting,
                ) { Text("Cancelar") }
            },
        )
    }
}

/** Search, filters and the paged rows both form lists show. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> PagedFormList(
    list: PagedList<T>,
    searchLabel: String,
    emptyMessage: String,
    idOf: (T) -> String,
    onSearchChange: (String) -> Unit,
    onFilterSelected: (FormFilter) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit,
    row: @Composable (item: T, shape: RoundedCornerShape, modifier: Modifier) -> Unit,
) {
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current

    Column(modifier = modifier) {
        SearchField(
            label = searchLabel,
            value = list.search,
            onValueChange = {
                listState.requestScrollToItem(0)
                onSearchChange(it)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp),
            // The keyboard must not learn patient names.
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FormFilter.entries.forEach { filter ->
                OtoGynFilterChip(
                    label = filterLabel(filter),
                    selected = list.filter == filter,
                    onClick = {
                        listState.requestScrollToItem(0)
                        onFilterSelected(filter)
                    },
                )
            }
        }
        if (list.error != null && list.items.isNotEmpty()) {
            ErrorView(message = list.error, onRetry = onRefresh)
        }
        if (list.showSkeleton) {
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
                isRefreshing = list.isLoading && list.items.isNotEmpty(),
                onRefresh = onRefresh,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                ) {
                    item {
                        Column(
                            modifier = Modifier.padding(bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) { header() }
                    }
                    itemsIndexed(list.items, key = { _, item -> idOf(item) }) { index, item ->
                        row(
                            item,
                            groupedRowShape(groupedRowCorners(index, list.items.size)),
                            Modifier.padding(bottom = if (index == list.items.lastIndex) 0.dp else 3.dp),
                        )
                    }
                    if (list.items.isEmpty()) {
                        item {
                            when {
                                list.isLoading -> LoadingView()
                                list.error != null -> ErrorView(message = list.error, onRetry = onRetry)
                                else -> Text(
                                    text = emptyMessage,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    color = OtoGynColors.TextSecondary,
                                    style = OtoGynTypography.emptyState,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    } else if (list.isLoadingMore) {
                        item { LoadingView() }
                    } else if (list.canLoadMore && !list.isLoading) {
                        item {
                            if (list.error == null) {
                                // Composed only when the end of the list is reached.
                                LaunchedEffect(Unit) { onLoadMore() }
                            } else {
                                // No automatic retry: it would repeat for as long as it keeps failing.
                                PrimaryButton(title = "Cargar más", onClick = onLoadMore)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreEvaluationRow(
    form: PreEvaluationForm,
    shape: RoundedCornerShape,
    isDeleteEnabled: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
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
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InitialsAvatar(name = form.fullName)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = form.fullName, style = OtoGynTypography.rowTitle)
                Text(
                    text = "${form.phone} · ${formDate(form.createdAt)}",
                    color = OtoGynColors.TextSecondary,
                    style = OtoGynTypography.rowSecondary,
                )
                AppointmentStatusBadge(label = preEvaluationStatusLabel(form.status), status = null)
            }
            IconButton(onClick = onDelete, enabled = isDeleteEnabled) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = "Eliminar paciente",
                    tint = OtoGynColors.Error,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
