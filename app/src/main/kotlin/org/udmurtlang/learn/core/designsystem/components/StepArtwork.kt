package org.udmurtlang.learn.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

/** A strip of illustrated steps generated from the current position and the lesson length. */
@Composable
fun StepArtwork(
    position: Int,
    total: Int,
    fill: Color,
    track: Color,
    modifier: Modifier = Modifier,
) {
    if (total <= 0) return
    val current = position.coerceIn(0, total)
    val count = total.coerceAtMost(18)
    val active = ceil(current.toDouble() * count / total).toInt() - 1
    Canvas(modifier.fillMaxWidth().height(14.dp).progressSemantics(current.toFloat(), 0f..total.toFloat())) {
        val gap = minOf(5.dp.toPx(), size.width / (count * 3))
        val width = (size.width - gap * (count - 1)) / count
        val height = 5.dp.toPx()
        val midY = size.height / 2
        repeat(count) { index ->
            val x = index * (width + gap)
            if (index == active) {
                val center = x + width / 2
                val radius = minOf(width / 2, size.height / 2)
                val marker = Path().apply {
                    moveTo(center, midY - radius)
                    lineTo(center + radius, midY)
                    lineTo(center, midY + radius)
                    lineTo(center - radius, midY)
                    close()
                }
                drawPath(marker, fill)
            } else {
                drawRoundRect(
                    color = if (index < active) fill else track,
                    topLeft = Offset(x, midY - height / 2),
                    size = Size(width, height),
                    cornerRadius = CornerRadius(height / 2),
                )
            }
        }
    }
}
