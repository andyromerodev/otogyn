package com.tamayoclinic.otogyn.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private const val MISSING_VALUE = "No registrado"

/** One grouped row's content; a status badge replaces the plain text when present. */
data class DetailBadge(val label: String, val status: String?)

data class DetailItem(
    val label: String,
    val value: String?,
    val badge: DetailBadge? = null,
    /** An answer the team has to look at first. */
    val isAlert: Boolean = false,
)

/** Grouped detail rows shared by the appointment and patient detail screens. */
@Composable
fun DetailGroup(
    items: List<DetailItem>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        items.forEachIndexed { index, item ->
            DetailRow(
                item = item,
                index = index,
                count = items.size,
            )
        }
    }
}

@Composable
private fun DetailRow(item: DetailItem, index: Int, count: Int) {
    val shape = groupedRowShape(groupedRowCorners(index, count))
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = shape,
        color = OtoGynColors.Card,
        contentColor = OtoGynColors.Text,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.label,
                color = OtoGynColors.Primary,
                style = OtoGynTypography.detailLabel,
            )
            val badge = item.badge
            if (badge != null) {
                AppointmentStatusBadge(label = badge.label, status = badge.status)
            } else {
                val missing = item.value == null
                SelectionContainer {
                    Text(
                        text = item.value ?: MISSING_VALUE,
                        color = when {
                            item.isAlert -> OtoGynColors.Error
                            missing -> OtoGynColors.TextSecondary
                            else -> OtoGynColors.Text
                        },
                        style = OtoGynTypography.detailValue,
                    )
                }
            }
        }
    }
}
