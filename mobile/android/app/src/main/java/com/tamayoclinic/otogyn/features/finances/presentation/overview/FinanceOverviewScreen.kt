package com.tamayoclinic.otogyn.features.finances.presentation.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.R
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeleton
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeletonVariant
import com.tamayoclinic.otogyn.core.designsystem.OtoGynColors
import com.tamayoclinic.otogyn.core.designsystem.OtoGynFilterChip
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTypography
import com.tamayoclinic.otogyn.core.designsystem.PrimaryExtendedFab
import com.tamayoclinic.otogyn.core.designsystem.ScreenTopBar
import com.tamayoclinic.otogyn.core.designsystem.SecondaryExtendedFab
import com.tamayoclinic.otogyn.core.designsystem.SoftStarShape
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.finances.domain.model.MonthSummary
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.presentation.balanceDelta
import com.tamayoclinic.otogyn.features.finances.presentation.formatMoney
import com.tamayoclinic.otogyn.features.finances.presentation.monthName
import com.tamayoclinic.otogyn.features.finances.presentation.movements.MovementRow
import com.tamayoclinic.otogyn.features.finances.presentation.movements.NO_MOVEMENTS_MESSAGE

@Composable
fun FinanceOverviewScreen(
    viewModel: FinanceOverviewViewModel,
    onOpenMovements: () -> Unit,
    onOpenPaymentForm: () -> Unit,
    onOpenExpenseForm: () -> Unit,
    onOpenMovement: (Movement) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) { viewModel.onIntent(FinanceOverviewIntent.Load) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            FinanceOverviewEffect.OpenMovements -> onOpenMovements()
            FinanceOverviewEffect.OpenPaymentForm -> onOpenPaymentForm()
            FinanceOverviewEffect.OpenExpenseForm -> onOpenExpenseForm()
            is FinanceOverviewEffect.OpenMovement -> onOpenMovement(effect.movement)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = "Finanzas",
                icon = R.drawable.ic_arrow_back,
                iconContentDescription = "Volver",
                onIconClick = onBack,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
            )
            OverviewContent(
                state = state,
                onIntent = viewModel::onIntent,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.End,
        ) {
            SecondaryExtendedFab(
                title = "Registrar gasto",
                onClick = { viewModel.onIntent(FinanceOverviewIntent.RegisterExpenseClicked) },
            )
            PrimaryExtendedFab(
                title = "Registrar pago",
                onClick = { viewModel.onIntent(FinanceOverviewIntent.RegisterPaymentClicked) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OverviewContent(
    state: FinanceOverviewState,
    onIntent: (FinanceOverviewIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { onIntent(FinanceOverviewIntent.Refresh) },
        modifier = modifier,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 172.dp),
        ) {
            if (state.months.isNotEmpty()) {
                item(key = "months") { MonthChips(state = state, onIntent = onIntent) }
            }
            val error = state.error
            if (error != null) {
                item(key = "error") {
                    ErrorView(
                        message = error,
                        // A failed refresh keeps the content, so only a new refresh asks again.
                        onRetry = {
                            onIntent(
                                if (state.showsContent) {
                                    FinanceOverviewIntent.Refresh
                                } else {
                                    FinanceOverviewIntent.Load
                                },
                            )
                        },
                    )
                }
            }
            val selected = state.selected
            if (state.showSkeleton) {
                item(key = "skeleton") {
                    LoadingSkeleton(
                        variant = LoadingSkeletonVariant.Finances,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else if (selected != null && state.showsContent) {
                item(key = "hero") {
                    BalanceHero(
                        month = selected,
                        previous = state.previous,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                item(key = "tiles") {
                    Tiles(month = selected, modifier = Modifier.padding(bottom = 8.dp))
                }
                item(key = "movements-header") {
                    MovementsHeader(onSeeAll = { onIntent(FinanceOverviewIntent.SeeAllClicked) })
                }
                val latest = state.latest
                if (latest.isEmpty()) {
                    item(key = "movements-empty") {
                        Text(
                            text = NO_MOVEMENTS_MESSAGE,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            color = OtoGynColors.TextSecondary,
                            style = OtoGynTypography.emptyState,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    itemsIndexed(latest, key = { _, movement -> "${movement.javaClass.simpleName}-${movement.id}" }) {
                            index, movement ->
                        MovementRow(
                            movement = movement,
                            index = index,
                            count = latest.size,
                            onClick = { onIntent(FinanceOverviewIntent.MovementClicked(movement)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthChips(state: FinanceOverviewState, onIntent: (FinanceOverviewIntent) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.months.forEach { month ->
            OtoGynFilterChip(
                label = monthName(month.monthKey),
                selected = month.monthKey == state.selectedMonthKey,
                onClick = { onIntent(FinanceOverviewIntent.MonthSelected(month.monthKey)) },
            )
        }
    }
}

@Composable
private fun BalanceHero(month: MonthSummary, previous: MonthSummary?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 44.dp, topEnd = 44.dp, bottomEnd = 44.dp, bottomStart = 12.dp))
            .background(OtoGynColors.Primary),
    ) {
        // matchParentSize keeps the decorative star from making the card taller than its text.
        Box(modifier = Modifier.matchParentSize()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 24.dp, y = (-28).dp)
                    .wrapContentSize(Alignment.TopEnd, unbounded = true)
                    .size(170.dp)
                    .background(Color.White.copy(alpha = 0.12f), SoftStarShape())
                    .clearAndSetSemantics {},
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(text = "Balance del mes", color = OtoGynColors.PrimarySoft, style = OtoGynTypography.heroEmail)
            Text(text = formatMoney(month.balance), color = Color.White, style = OtoGynTypography.detailName)
            if (previous != null) {
                Text(
                    text = balanceDelta(month.balance, previous.balance, previous.monthKey),
                    color = OtoGynColors.PrimarySoft,
                    style = OtoGynTypography.heroEmail,
                )
            }
        }
    }
}

@Composable
private fun Tiles(month: MonthSummary, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Tile(
            label = "Ingresos",
            amount = month.income,
            containerColor = OtoGynColors.PrimarySoft,
            contentColor = OtoGynColors.OnPrimaryContainer,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 10.dp, bottomEnd = 10.dp, bottomStart = 28.dp),
            modifier = Modifier.weight(1f),
        )
        Tile(
            label = "Gastos",
            amount = month.expenses,
            containerColor = OtoGynColors.UrgentSoft,
            contentColor = OtoGynColors.OnUrgentSoft,
            shape = RoundedCornerShape(topStart = 10.dp, topEnd = 28.dp, bottomEnd = 28.dp, bottomStart = 10.dp),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun Tile(
    label: String,
    amount: Double,
    containerColor: Color,
    contentColor: Color,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier, shape = shape, color = containerColor, contentColor = contentColor) {
        Column(
            modifier = Modifier
                .padding(vertical = 14.dp, horizontal = 16.dp)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = formatMoney(amount), style = TileAmountStyle)
            Text(text = label, style = OtoGynTypography.chip)
        }
    }
}

@Composable
private fun MovementsHeader(onSeeAll: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Movimientos",
            modifier = Modifier.semantics { heading() },
            color = OtoGynColors.Text,
            style = OtoGynTypography.sectionTitle,
        )
        TextButton(onClick = onSeeAll, modifier = Modifier.heightIn(min = 44.dp)) {
            Text(text = "Ver todos", style = OtoGynTypography.chip.copy(fontWeight = FontWeight.Bold))
        }
    }
}

private val TileAmountStyle = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold)
