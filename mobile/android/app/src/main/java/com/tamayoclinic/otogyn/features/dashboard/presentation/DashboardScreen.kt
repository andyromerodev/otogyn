package com.tamayoclinic.otogyn.features.dashboard.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.R
import com.tamayoclinic.otogyn.core.designsystem.AppointmentStatusBadge
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeleton
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeletonVariant
import com.tamayoclinic.otogyn.core.designsystem.LoadingView
import com.tamayoclinic.otogyn.core.designsystem.OtoGynColors
import com.tamayoclinic.otogyn.core.format.appointmentStatusText
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.dashboard.domain.model.DashboardSummary
import com.tamayoclinic.otogyn.features.dashboard.domain.model.TodayAppointment
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenDetail: (id: String) -> Unit,
    onOpenAll: () -> Unit = {},
    onOpenCreate: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // First entry loads with a skeleton; returning to the tab refreshes silently.
    LaunchedEffect(viewModel) { viewModel.onIntent(DashboardIntent.TabShown) }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is DashboardEffect.OpenDetail -> onOpenDetail(effect.id)
            DashboardEffect.OpenAppointments -> onOpenAll()
            DashboardEffect.OpenCreate -> onOpenCreate()
        }
    }

    DashboardContent(state = state, onIntent = viewModel::onIntent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardContent(state: DashboardState, onIntent: (DashboardIntent) -> Unit) {
    val summary = state.summary
    val error = state.error

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (state.showSkeleton) {
                LoadingSkeleton(
                    variant = LoadingSkeletonVariant.Dashboard,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            } else {
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { onIntent(DashboardIntent.Refresh) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 96.dp,
                        ),
                    ) {
                        if (summary == null) {
                            item {
                                when {
                                    state.isLoading -> LoadingView()
                                    error != null -> ErrorView(
                                        message = error,
                                        onRetry = { onIntent(DashboardIntent.Load) },
                                    )
                                }
                            }
                        } else {
                            if (error != null) {
                                item {
                                    ErrorView(
                                        message = error,
                                        onRetry = { onIntent(DashboardIntent.Refresh) },
                                        modifier = Modifier.padding(bottom = 8.dp),
                                    )
                                }
                            }
                            val active = activeConsultation(summary, state.appointments)
                            if (active != null) {
                                item(key = "active") {
                                    ActiveConsultationHero(
                                        consultation = active,
                                        onViewAppointment = { id ->
                                            onIntent(DashboardIntent.AppointmentClicked(id))
                                        },
                                        modifier = Modifier.padding(bottom = 8.dp),
                                    )
                                }
                            }
                            item(key = "metrics") {
                                Metrics(
                                    summary = summary,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }
                            item(key = "agenda-header") {
                                AgendaHeader(
                                    onViewAll = { onIntent(DashboardIntent.AllAppointmentsClicked) },
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }
                            if (state.appointments.isEmpty()) {
                                item(key = "agenda-empty") {
                                    Text(
                                        text = "No hay citas para hoy",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 24.dp),
                                        color = OtoGynColors.TextSecondary,
                                        style = MaterialTheme.typography.bodyLarge,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            } else {
                                itemsIndexed(
                                    state.appointments,
                                    key = { _, appointment -> appointment.id },
                                ) { index, appointment ->
                                    val corners = agendaRowCorners(index, state.appointments.size)
                                    AppointmentRow(
                                        appointment = appointment,
                                        shape = RoundedCornerShape(
                                            topStart = corners.top.dp,
                                            topEnd = corners.top.dp,
                                            bottomEnd = corners.bottom.dp,
                                            bottomStart = corners.bottom.dp,
                                        ),
                                        onClick = {
                                            onIntent(DashboardIntent.AppointmentClicked(appointment.id))
                                        },
                                        modifier = Modifier.padding(
                                            bottom = if (index == state.appointments.lastIndex) 0.dp else 3.dp,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { onIntent(DashboardIntent.NewAppointmentClicked) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            containerColor = OtoGynColors.Primary,
            contentColor = Color.White,
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Nueva cita",
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
            )
        }
    }
}

/** Two cards side by side cut long words such as "Completadas" with very large text. */
internal fun metricColumns(fontScale: Float): Int = if (fontScale >= 1.5f) 1 else 2

private enum class MetricOuterCorner {
    TopStart,
    TopEnd,
    BottomStart,
    BottomEnd,
}

private data class MetricUi(
    val label: String,
    val value: Int,
    val containerColor: Color,
    val contentColor: Color,
    val shape: RoundedCornerShape,
)

private fun metricTileShape(corner: MetricOuterCorner): RoundedCornerShape {
    val inner = 10.dp
    val outer = 28.dp
    return when (corner) {
        MetricOuterCorner.TopStart -> RoundedCornerShape(
            topStart = outer,
            topEnd = inner,
            bottomEnd = inner,
            bottomStart = inner,
        )
        MetricOuterCorner.TopEnd -> RoundedCornerShape(
            topStart = inner,
            topEnd = outer,
            bottomEnd = inner,
            bottomStart = inner,
        )
        MetricOuterCorner.BottomStart -> RoundedCornerShape(
            topStart = inner,
            topEnd = inner,
            bottomEnd = inner,
            bottomStart = outer,
        )
        MetricOuterCorner.BottomEnd -> RoundedCornerShape(
            topStart = inner,
            topEnd = inner,
            bottomEnd = outer,
            bottomStart = inner,
        )
    }
}

@Composable
private fun Metrics(summary: DashboardSummary, modifier: Modifier = Modifier) {
    val metrics = listOf(
        MetricUi(
            label = "Hoy",
            value = summary.totalToday,
            containerColor = OtoGynColors.PrimarySoft,
            contentColor = OtoGynColors.OnPrimaryContainer,
            shape = metricTileShape(MetricOuterCorner.TopStart),
        ),
        MetricUi(
            label = "Completadas",
            value = summary.completedToday,
            containerColor = OtoGynColors.Completed,
            contentColor = OtoGynColors.Text,
            shape = metricTileShape(MetricOuterCorner.TopEnd),
        ),
        MetricUi(
            label = "Pendientes",
            value = summary.pendingToday,
            containerColor = OtoGynColors.PendingSoft,
            contentColor = OtoGynColors.OnPendingSoft,
            shape = metricTileShape(MetricOuterCorner.BottomStart),
        ),
        MetricUi(
            label = "Urgentes",
            value = summary.urgentToday,
            containerColor = OtoGynColors.UrgentSoft,
            contentColor = OtoGynColors.OnUrgentSoft,
            shape = metricTileShape(MetricOuterCorner.BottomEnd),
        ),
    )
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        metrics.chunked(metricColumns(LocalDensity.current.fontScale)).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { metric ->
                    MetricCard(metric = metric, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MetricCard(metric: MetricUi, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = metric.shape,
        color = metric.containerColor,
        contentColor = metric.contentColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 16.dp)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = metric.value.toString(),
                color = metric.contentColor,
                style = MetricNumberStyle,
            )
            Text(
                text = metric.label,
                color = metric.contentColor,
                style = MetricLabelStyle,
            )
        }
    }
}

@Composable
private fun AgendaHeader(onViewAll: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Agenda de hoy",
            modifier = Modifier.semantics { heading() },
            color = OtoGynColors.Text,
            style = AgendaTitleStyle,
        )
        TextButton(
            onClick = onViewAll,
            modifier = Modifier.heightIn(min = 44.dp),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = OtoGynColors.Primary),
        ) {
            Text(text = "Ver todas", style = SeeAllStyle)
        }
    }
}

@Composable
private fun ActiveConsultationHero(
    consultation: ActiveConsultation,
    onViewAppointment: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(HeroShape)
            .background(OtoGynColors.Primary),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 16.dp, y = (-18).dp)
                .size(130.dp)
                .background(Color.White.copy(alpha = 0.12f), SoftStarShape())
                .clearAndSetSemantics {},
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp, horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ActiveChip()
            Text(
                text = consultation.title,
                color = Color.White,
                style = HeroNameStyle,
            )
            consultation.subtitle?.let { subtitle ->
                Text(
                    text = subtitle,
                    color = OtoGynColors.PrimarySoft,
                    style = HeroSubtitleStyle,
                )
            }
            consultation.appointmentId?.let { id ->
                Button(
                    onClick = { onViewAppointment(id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OtoGynColors.Card,
                        contentColor = OtoGynColors.Primary,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(text = "Ver cita", style = HeroButtonStyle)
                }
            }
        }
    }
}

@Composable
private fun ActiveChip() {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(OtoGynColors.PrimarySoft)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(OtoGynColors.Primary),
        )
        Text(
            text = "Consulta activa",
            color = OtoGynColors.OnPrimaryContainer,
            style = ChipStyle,
        )
    }
}

@Composable
private fun AppointmentRow(
    appointment: TodayAppointment,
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
            TimeBox(timeLabel = appointment.timeLabel)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = appointment.patientName,
                    color = OtoGynColors.Text,
                    style = RowNameStyle,
                )
                Text(
                    text = appointment.serviceName,
                    color = OtoGynColors.TextSecondary,
                    style = RowServiceStyle,
                )
            }
            if (appointment.isUrgent) {
                UrgentBadge()
            } else {
                AppointmentStatusBadge(
                    label = appointmentStatusText(appointment.status, appointment.statusLabel),
                    status = appointment.status,
                )
            }
        }
    }
}

@Composable
private fun TimeBox(timeLabel: String) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(OtoGynColors.TonalSurface)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = appointmentStartTime(timeLabel),
            color = OtoGynColors.Primary,
            style = TimeStyle,
            maxLines = 1,
        )
    }
}

@Composable
private fun UrgentBadge() {
    Surface(
        color = OtoGynColors.UrgentBadge,
        contentColor = Color.White,
        shape = CircleShape,
    ) {
        Text(
            text = "Urgente",
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        )
    }
}

private val HeroShape = RoundedCornerShape(
    topStart = 44.dp,
    topEnd = 44.dp,
    bottomEnd = 44.dp,
    bottomStart = 12.dp,
)

private val HeroNameStyle = TextStyle(
    fontSize = 32.sp,
    lineHeight = 38.sp,
    fontWeight = FontWeight.ExtraBold,
)
private val HeroSubtitleStyle = TextStyle(
    fontSize = 16.sp,
    lineHeight = 22.sp,
    fontWeight = FontWeight.Normal,
)
private val HeroButtonStyle = TextStyle(
    fontSize = 16.sp,
    fontWeight = FontWeight.Bold,
)
private val ChipStyle = TextStyle(
    fontSize = 13.sp,
    lineHeight = 18.sp,
    fontWeight = FontWeight.Bold,
)
private val MetricNumberStyle = TextStyle(
    fontSize = 36.sp,
    lineHeight = 40.sp,
    fontWeight = FontWeight.ExtraBold,
)
private val MetricLabelStyle = TextStyle(
    fontSize = 13.sp,
    lineHeight = 18.sp,
    fontWeight = FontWeight.Medium,
)
private val AgendaTitleStyle = TextStyle(
    fontSize = 22.sp,
    lineHeight = 28.sp,
    fontWeight = FontWeight.Bold,
)
private val SeeAllStyle = TextStyle(
    fontSize = 15.sp,
    fontWeight = FontWeight.Bold,
)
private val RowNameStyle = TextStyle(
    fontSize = 16.sp,
    lineHeight = 21.sp,
    fontWeight = FontWeight.Medium,
)
private val RowServiceStyle = TextStyle(
    fontSize = 13.sp,
    lineHeight = 18.sp,
    fontWeight = FontWeight.Normal,
)
private val TimeStyle = TextStyle(
    fontSize = 16.sp,
    lineHeight = 20.sp,
    fontWeight = FontWeight.Bold,
)

/** A nine-point soft star used as the hero decoration. */
private class SoftStarShape(
    private val points: Int = 9,
    private val innerRatio: Float = 0.72f,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path()
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val outerRadius = minOf(size.width, size.height) / 2f
        val innerRadius = outerRadius * innerRatio
        val count = points * 2
        val vertices = Array(count) { index ->
            val radius = if (index % 2 == 0) outerRadius else innerRadius
            val angle = -PI / 2 + index * PI / points
            Offset(
                centerX + (radius * cos(angle)).toFloat(),
                centerY + (radius * sin(angle)).toFloat(),
            )
        }
        val midpoints = Array(count) { index ->
            val current = vertices[index]
            val next = vertices[(index + 1) % count]
            Offset((current.x + next.x) / 2f, (current.y + next.y) / 2f)
        }
        path.moveTo(midpoints[count - 1].x, midpoints[count - 1].y)
        for (index in 0 until count) {
            val vertex = vertices[index]
            val midpoint = midpoints[index]
            path.quadraticTo(vertex.x, vertex.y, midpoint.x, midpoint.y)
        }
        path.close()
        return Outline.Generic(path)
    }
}
