package com.tamayoclinic.otogyn.features.finances.presentation.movements

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.R
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeleton
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeletonVariant
import com.tamayoclinic.otogyn.core.designsystem.OtoGynColors
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTypography
import com.tamayoclinic.otogyn.core.designsystem.ScreenTopBar
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.presentation.overview.FinanceOverviewEffect
import com.tamayoclinic.otogyn.features.finances.presentation.overview.FinanceOverviewIntent
import com.tamayoclinic.otogyn.features.finances.presentation.overview.FinanceOverviewViewModel

internal const val NO_MOVEMENTS_MESSAGE = "No hay movimientos en este mes."

/** Every movement of the month the overview has loaded. */
@Composable
fun MovementListScreen(
    viewModel: FinanceOverviewViewModel,
    onOpenMovement: (Movement) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val movements = state.movements

    CollectEffects(viewModel.effects) { effect ->
        if (effect is FinanceOverviewEffect.OpenMovement) onOpenMovement(effect.movement)
    }

    // Only loads after the process was restored straight onto this screen.
    LaunchedEffect(viewModel) { viewModel.onIntent(FinanceOverviewIntent.Load) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = "Movimientos",
            icon = R.drawable.ic_arrow_back,
            iconContentDescription = "Volver",
            onIconClick = onBack,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        ) {
            if (!state.showsContent) {
                item {
                    val error = state.error
                    if (error != null) {
                        ErrorView(message = error, onRetry = { viewModel.onIntent(FinanceOverviewIntent.Load) })
                    } else {
                        LoadingSkeleton(
                            variant = LoadingSkeletonVariant.Finances,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else if (movements.isEmpty()) {
                item {
                    Text(
                        text = NO_MOVEMENTS_MESSAGE,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        color = OtoGynColors.TextSecondary,
                        style = OtoGynTypography.emptyState,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                itemsIndexed(movements, key = { _, movement -> "${movement.javaClass.simpleName}-${movement.id}" }) {
                        index, movement ->
                    MovementRow(
                        movement = movement,
                        index = index,
                        count = movements.size,
                        onClick = { viewModel.onIntent(FinanceOverviewIntent.MovementClicked(movement)) },
                    )
                }
            }
        }
    }
}
