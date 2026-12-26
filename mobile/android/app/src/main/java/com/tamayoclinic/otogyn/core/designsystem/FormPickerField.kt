package com.tamayoclinic.otogyn.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** A labelled, tappable field that opens a picker or a date dialog. */
@Composable
fun FormPickerField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: Int? = null,
    isPlaceholder: Boolean = false,
    isEnabled: Boolean = true,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = OtoGynColors.Text,
            style = OtoGynTypography.fieldLabel,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(shape)
                .background(OtoGynColors.Card)
                .border(1.5.dp, OtoGynColors.FieldBorder, shape)
                .clickable(
                    enabled = isEnabled,
                    role = Role.Button,
                    onClick = onClick,
                )
                .alpha(if (isEnabled) 1f else 0.5f)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = value,
                modifier = Modifier.weight(1f),
                color = if (isPlaceholder) OtoGynColors.TextSecondary else OtoGynColors.Text,
                style = OtoGynTypography.formValue,
            )
            if (trailingIcon != null) {
                Icon(
                    painter = painterResource(trailingIcon),
                    contentDescription = null,
                    tint = OtoGynColors.Primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
