package com.tamayoclinic.otogyn.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

data class GroupedRowCorners(val top: Int, val bottom: Int)

/** Group corners: 24 on the outer edges of the group and 6 between rows. */
fun groupedRowCorners(index: Int, count: Int): GroupedRowCorners = GroupedRowCorners(
    top = if (index == 0) 24 else 6,
    bottom = if (index == count - 1) 24 else 6,
)

fun groupedRowShape(corners: GroupedRowCorners): RoundedCornerShape = RoundedCornerShape(
    topStart = corners.top.dp,
    topEnd = corners.top.dp,
    bottomEnd = corners.bottom.dp,
    bottomStart = corners.bottom.dp,
)
