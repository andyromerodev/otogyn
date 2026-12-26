package com.tamayoclinic.otogyn.core.designsystem

import android.animation.ValueAnimator
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.dp

private const val LOADING_ANNOUNCEMENT = "Cargando"

enum class LoadingSkeletonVariant {
    PatientList,
    PatientDetail,
    PatientForm,
    Dashboard,
    AppointmentList,
    AppointmentDetail,
    AppointmentForm,
    AppointmentSlots,
    Calendar,
    CalendarDay,
    Finances,
}

/** Placeholder shaped like the screen content while its data is loading. */
@Composable
fun LoadingSkeleton(
    variant: LoadingSkeletonVariant,
    modifier: Modifier = Modifier,
) {
    val color = skeletonColor()
    Box(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = LOADING_ANNOUNCEMENT
            liveRegion = LiveRegionMode.Polite
        },
    ) {
        when (variant) {
            LoadingSkeletonVariant.PatientList -> PatientListSkeleton(color)
            LoadingSkeletonVariant.PatientDetail -> PatientDetailSkeleton(color)
            LoadingSkeletonVariant.PatientForm -> PatientFormSkeleton(color)
            LoadingSkeletonVariant.Dashboard -> DashboardSkeleton(color)
            LoadingSkeletonVariant.AppointmentList -> PatientListSkeleton(color, cards = true)
            LoadingSkeletonVariant.AppointmentDetail -> PatientDetailSkeleton(color)
            LoadingSkeletonVariant.AppointmentForm -> AppointmentFormSkeleton(color)
            LoadingSkeletonVariant.AppointmentSlots -> AppointmentSlotsSkeleton(color)
            LoadingSkeletonVariant.Calendar -> CalendarSkeleton(color)
            LoadingSkeletonVariant.CalendarDay -> CalendarDaySkeleton(color)
            LoadingSkeletonVariant.Finances -> FinancesSkeleton(color)
        }
    }
}

/** Balance hero, the two tiles and the movement rows. */
@Composable
private fun FinancesSkeleton(color: Color) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SkeletonBlock(
            color = color,
            modifier = Modifier.fillMaxWidth().height(148.dp),
            shape = RoundedCornerShape(topStart = 44.dp, topEnd = 44.dp, bottomEnd = 44.dp, bottomStart = 12.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            repeat(2) { column ->
                SkeletonBlock(
                    color = color,
                    modifier = Modifier.weight(1f).height(88.dp),
                    shape = dashboardMetricShape(column),
                )
            }
        }
        SkeletonBlock(color = color, modifier = Modifier.width(132.dp).height(24.dp))
        CalendarDaySkeleton(color)
    }
}

@Composable
private fun CalendarSkeleton(color: Color) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SkeletonBlock(
                        color = color,
                        modifier = Modifier.width(48.dp).height(38.dp),
                        shape = RoundedCornerShape(14.dp),
                    )
                    SkeletonBlock(
                        color = color,
                        modifier = Modifier.width(140.dp).height(24.dp),
                        shape = RoundedCornerShape(8.dp),
                    )
                    SkeletonBlock(
                        color = color,
                        modifier = Modifier.width(48.dp).height(38.dp),
                        shape = RoundedCornerShape(14.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    repeat(7) {
                        SkeletonBlock(color = color, modifier = Modifier.weight(1f).height(14.dp))
                    }
                }
                repeat(5) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        repeat(7) {
                            SkeletonBlock(
                                color = color,
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(14.dp),
                            )
                        }
                    }
                }
            }
        }
        SkeletonBlock(color = color, modifier = Modifier.width(180.dp).height(20.dp))
        CalendarDaySkeleton(color)
    }
}

@Composable
private fun CalendarDaySkeleton(color: Color) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        repeat(3) { index ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedRowShape(groupedRowCorners(index, 3)),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SkeletonBlock(
                        color = color,
                        modifier = Modifier.width(56.dp).height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SkeletonBlock(
                            color = color,
                            modifier = Modifier
                                .fillMaxWidth(if (index % 2 == 0) 0.55f else 0.45f)
                                .height(16.dp),
                        )
                        SkeletonBlock(
                            color = color,
                            modifier = Modifier
                                .fillMaxWidth(0.38f)
                                .height(13.dp),
                        )
                    }
                    SkeletonBlock(
                        color = color,
                        modifier = Modifier.width(72.dp).height(22.dp),
                        shape = CircleShape,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppointmentFormSkeleton(color: Color) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(4) { index ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SkeletonBlock(
                    color = color,
                    modifier = Modifier
                        .width(100.dp)
                        .height(13.dp),
                )
                SkeletonBlock(
                    color = color,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(20.dp),
                )
            }
        }
        AppointmentSlotsSkeleton(color)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SkeletonBlock(color = color, modifier = Modifier.width(100.dp).height(13.dp))
            SkeletonBlock(
                color = color,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(20.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SkeletonBlock(color = color, modifier = Modifier.width(130.dp).height(13.dp))
            SkeletonBlock(
                color = color,
                modifier = Modifier.fillMaxWidth().height(88.dp),
                shape = RoundedCornerShape(20.dp),
            )
        }
        SkeletonBlock(
            color = color,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(20.dp),
        )
        SkeletonBlock(
            color = color,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = CircleShape,
        )
    }
}

@Composable
private fun AppointmentSlotsSkeleton(color: Color) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SkeletonBlock(color = color, modifier = Modifier.width(80.dp).height(13.dp))
        repeat(2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(4) {
                    SkeletonBlock(
                        color = color,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = CircleShape,
                    )
                }
            }
        }
    }
}

@Composable
private fun skeletonColor(): Color {
    val base = MaterialTheme.colorScheme.surfaceVariant
    // With animators off (Remove animations) the skeleton stays still.
    if (!ValueAnimator.areAnimatorsEnabled()) return base
    val transition = rememberInfiniteTransition(label = "loadingSkeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "loadingSkeletonAlpha",
    )
    return base.copy(alpha = alpha)
}

@Composable
private fun SkeletonBlock(
    color: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(4.dp),
) {
    Box(modifier = modifier.background(color = color, shape = shape))
}

@Composable
private fun PatientListSkeleton(color: Color, cards: Boolean = false) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (cards) 10.dp else 3.dp),
    ) {
        repeat(6) { index ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = if (cards) RoundedCornerShape(16.dp) else groupedRowShape(groupedRowCorners(index, 6)),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SkeletonBlock(
                        color = color,
                        modifier = Modifier.width(56.dp).height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SkeletonBlock(
                            color = color,
                            modifier = Modifier
                                .fillMaxWidth(if (index % 2 == 0) 0.64f else 0.5f)
                                .height(16.dp),
                        )
                        SkeletonBlock(
                            color = color,
                            modifier = Modifier
                                .fillMaxWidth(0.36f)
                                .height(13.dp),
                        )
                    }
                    if (index == 0) {
                        SkeletonBlock(
                            color = color,
                            modifier = Modifier.width(72.dp).height(22.dp),
                            shape = CircleShape,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PatientDetailSkeleton(color: Color) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SkeletonBlock(
            color = color,
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp),
            shape = RoundedCornerShape(
                topStart = 44.dp,
                topEnd = 44.dp,
                bottomEnd = 44.dp,
                bottomStart = 12.dp,
            ),
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(5) { index ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = groupedRowShape(groupedRowCorners(index, 5)),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SkeletonBlock(
                            color = color,
                            modifier = Modifier.width(110.dp).height(12.dp),
                        )
                        SkeletonBlock(
                            color = color,
                            modifier = Modifier
                                .fillMaxWidth(
                                    when (index) {
                                        0 -> 0.5f
                                        1 -> 0.45f
                                        2 -> 0.55f
                                        3 -> 0.4f
                                        else -> 0.78f
                                    },
                                )
                                .height(16.dp),
                        )
                    }
                }
            }
        }
        SkeletonBlock(
            color = color,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = CircleShape,
        )
    }
}

@Composable
private fun PatientFormSkeleton(color: Color) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(6) { index ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SkeletonBlock(
                    color = color,
                    modifier = Modifier
                        .width(100.dp)
                        .height(13.dp),
                )
                SkeletonBlock(
                    color = color,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (index == 5) 88.dp else 56.dp),
                    shape = RoundedCornerShape(20.dp),
                )
            }
        }
        SkeletonBlock(
            color = color,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(20.dp),
        )
        SkeletonBlock(
            color = color,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = CircleShape,
        )
    }
}

@Composable
private fun DashboardSkeleton(color: Color) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SkeletonBlock(
            color = color,
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
            shape = RoundedCornerShape(
                topStart = 44.dp,
                topEnd = 44.dp,
                bottomEnd = 44.dp,
                bottomStart = 12.dp,
            ),
        )
        repeat(2) { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(2) { column ->
                    SkeletonBlock(
                        color = color,
                        modifier = Modifier
                            .weight(1f)
                            .height(88.dp),
                        shape = dashboardMetricShape(row * 2 + column),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SkeletonBlock(color = color, modifier = Modifier.width(132.dp).height(24.dp))
            SkeletonBlock(color = color, modifier = Modifier.width(72.dp).height(16.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(3) { index ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = dashboardRowShape(index, total = 3),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SkeletonBlock(
                            color = color,
                            modifier = Modifier.width(56.dp).height(48.dp),
                            shape = RoundedCornerShape(16.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SkeletonBlock(
                                color = color,
                                modifier = Modifier
                                    .fillMaxWidth(if (index % 2 == 0) 0.62f else 0.5f)
                                    .height(16.dp),
                            )
                            SkeletonBlock(
                                color = color,
                                modifier = Modifier
                                    .fillMaxWidth(0.42f)
                                    .height(13.dp),
                            )
                        }
                        SkeletonBlock(
                            color = color,
                            modifier = Modifier.width(72.dp).height(22.dp),
                            shape = CircleShape,
                        )
                    }
                }
            }
        }
    }
}

private fun dashboardMetricShape(index: Int): Shape {
    val inner = 10.dp
    val outer = 28.dp
    return when (index) {
        0 -> RoundedCornerShape(topStart = outer, topEnd = inner, bottomEnd = inner, bottomStart = inner)
        1 -> RoundedCornerShape(topStart = inner, topEnd = outer, bottomEnd = inner, bottomStart = inner)
        2 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomEnd = inner, bottomStart = outer)
        else -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomEnd = outer, bottomStart = inner)
    }
}

private fun dashboardRowShape(index: Int, total: Int): Shape = RoundedCornerShape(
    topStart = if (index == 0) 24.dp else 6.dp,
    topEnd = if (index == 0) 24.dp else 6.dp,
    bottomEnd = if (index == total - 1) 24.dp else 6.dp,
    bottomStart = if (index == total - 1) 24.dp else 6.dp,
)
