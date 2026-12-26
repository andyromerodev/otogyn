package com.tamayoclinic.otogyn.features.forms.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tamayoclinic.otogyn.R
import com.tamayoclinic.otogyn.core.designsystem.OtoGynColors
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTypography
import com.tamayoclinic.otogyn.core.designsystem.ScreenTopBar
import com.tamayoclinic.otogyn.features.forms.presentation.preevaluation.PreEvaluationListScreen
import com.tamayoclinic.otogyn.features.forms.presentation.preevaluation.PreEvaluationListViewModel
import com.tamayoclinic.otogyn.features.forms.presentation.presurgical.PresurgicalListScreen
import com.tamayoclinic.otogyn.features.forms.presentation.presurgical.PresurgicalListViewModel

private val TABS = listOf("Pre-evaluaciones", "Prequirúrgicas")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormsScreen(
    preEvaluationViewModel: PreEvaluationListViewModel,
    presurgicalViewModel: PresurgicalListViewModel,
    onOpenPreEvaluation: (id: String) -> Unit,
    onOpenPresurgical: (id: String) -> Unit,
    onBack: () -> Unit,
) {
    // Only the tab number is saved: no form content is written to the device.
    var selected by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        ScreenTopBar(
            title = "Formularios",
            icon = R.drawable.ic_arrow_back,
            iconContentDescription = "Volver",
            onIconClick = onBack,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        PrimaryTabRow(selectedTabIndex = selected, containerColor = OtoGynColors.Background) {
            TABS.forEachIndexed { index, title ->
                Tab(
                    selected = selected == index,
                    onClick = { selected = index },
                    text = { Text(title, style = OtoGynTypography.chip) },
                    selectedContentColor = OtoGynColors.Primary,
                    unselectedContentColor = OtoGynColors.TextSecondary,
                )
            }
        }
        val content = Modifier
            .weight(1f)
            .fillMaxWidth()
        if (selected == 0) {
            PreEvaluationListScreen(preEvaluationViewModel, onOpenPreEvaluation, content)
        } else {
            PresurgicalListScreen(presurgicalViewModel, onOpenPresurgical, content)
        }
    }
}
