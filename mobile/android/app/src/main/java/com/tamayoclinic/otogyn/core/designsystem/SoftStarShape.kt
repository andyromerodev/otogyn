package com.tamayoclinic.otogyn.core.designsystem

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A nine-point soft star used as the hero decoration. */
class SoftStarShape(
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
