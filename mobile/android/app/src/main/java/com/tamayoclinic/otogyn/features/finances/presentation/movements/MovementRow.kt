package com.tamayoclinic.otogyn.features.finances.presentation.movements

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tamayoclinic.otogyn.R
import com.tamayoclinic.otogyn.core.designsystem.OtoGynColors
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTypography
import com.tamayoclinic.otogyn.core.designsystem.groupedRowCorners
import com.tamayoclinic.otogyn.core.designsystem.groupedRowShape
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.presentation.movementAmount
import com.tamayoclinic.otogyn.features.finances.presentation.movementSubtitle
import com.tamayoclinic.otogyn.features.finances.presentation.movementTitle

/** One row of a grouped movement list; [index] and [count] give it its corners and spacing. */
@Composable
fun MovementRow(movement: Movement, index: Int, count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val isPayment = movement is Movement.Payment
    Surface(
        onClick = onClick,
        modifier = modifier
            .padding(bottom = if (index == count - 1) 0.dp else 3.dp)
            .fillMaxWidth(),
        shape = groupedRowShape(groupedRowCorners(index, count)),
        color = OtoGynColors.Card,
        contentColor = OtoGynColors.Text,
    ) {
        Row(
            modifier = Modifier
                .padding(vertical = 12.dp, horizontal = 14.dp)
                .semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isPayment) OtoGynColors.PrimarySoft else OtoGynColors.UrgentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(if (isPayment) R.drawable.ic_arrow_down else R.drawable.ic_arrow_up),
                    contentDescription = null,
                    tint = if (isPayment) OtoGynColors.Primary else OtoGynColors.Error,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(text = movementTitle(movement), style = OtoGynTypography.rowTitle)
                Text(
                    text = movementSubtitle(movement),
                    color = OtoGynColors.TextSecondary,
                    style = OtoGynTypography.rowSecondary,
                )
            }
            Text(
                text = movementAmount(movement),
                color = if (isPayment) OtoGynColors.Primary else OtoGynColors.Error,
                style = OtoGynTypography.rowTime,
            )
        }
    }
}
