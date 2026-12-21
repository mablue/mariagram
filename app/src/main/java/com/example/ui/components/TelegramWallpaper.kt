package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTelegramColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws Mariagram's gradient + subtle origami flamingo wing & encryption doodle pattern behind chat messages.
 */
@Composable
fun TelegramChatWallpaper(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tg = LocalTelegramColors.current
    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    colors = tg.wallpaperColors,
                    start = Offset.Zero,
                    end = Offset(1200f, 2400f)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Soft multi-orb aurora mesh glow for premium visual depth
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tg.auroraOrbPrimary, Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.14f),
                    radius = size.maxDimension * 0.50f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.14f),
                radius = size.maxDimension * 0.50f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tg.auroraOrbSecondary, Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.48f),
                    radius = size.maxDimension * 0.48f
                ),
                center = Offset(size.width * 0.12f, size.height * 0.48f),
                radius = size.maxDimension * 0.48f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tg.auroraOrbTertiary, Color.Transparent),
                    center = Offset(size.width * 0.72f, size.height * 0.86f),
                    radius = size.maxDimension * 0.42f
                ),
                center = Offset(size.width * 0.72f, size.height * 0.86f),
                radius = size.maxDimension * 0.42f
            )

            val tint = tg.wallpaperPatternTint
            val step = 116.dp.toPx()
            val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            val cols = (size.width / step).toInt() + 2
            val rows = (size.height / step).toInt() + 2
            for (r in 0..rows) {
                for (c in 0..cols) {
                    val jitterX = (((r * 17 + c * 31) % 19) - 9).dp.toPx()
                    val jitterY = (((r * 13 + c * 23) % 15) - 7).dp.toPx()
                    val cx = c * step + (if (r % 2 == 1) step * 0.5f else 0f) + jitterX
                    val cy = r * step + jitterY
                    when ((r * 5 + c) % 4) {
                        0 -> drawFlamingoWing(cx, cy, 13.dp.toPx(), tint, stroke)
                        1 -> drawLockDoodle(cx, cy, 10.dp.toPx(), tint, stroke)
                        2 -> drawSparkle(cx, cy, 9.5.dp.toPx(), tint, stroke)
                        else -> drawChatBubbleDoodle(cx, cy, 11.dp.toPx(), tint, stroke)
                    }
                }
            }
        }
        content()
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFlamingoWing(
    cx: Float,
    cy: Float,
    r: Float,
    color: Color,
    stroke: Stroke
) {
    val wing = Path().apply {
        moveTo(cx - r, cy + r * 0.12f)
        lineTo(cx + r * 0.48f, cy - r * 0.48f)
        lineTo(cx + r * 0.15f, cy + r * 0.48f)
        close()
    }
    val neck = Path().apply {
        moveTo(cx + r * 0.48f, cy - r * 0.48f)
        lineTo(cx + r * 0.85f, cy - r * 0.72f)
        lineTo(cx + r, cy - r * 0.35f)
    }
    drawPath(wing, color = color, style = stroke)
    drawPath(neck, color = color, style = stroke)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLockDoodle(
    cx: Float,
    cy: Float,
    r: Float,
    color: Color,
    stroke: Stroke
) {
    drawCircle(color = color, radius = r * 0.45f, center = Offset(cx, cy - r * 0.35f), style = stroke)
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - r * 0.65f, cy - r * 0.1f),
        size = androidx.compose.ui.geometry.Size(r * 1.3f, r * 1.0f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f),
        style = stroke
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSparkle(
    cx: Float,
    cy: Float,
    r: Float,
    color: Color,
    stroke: Stroke
) {
    for (i in 0 until 6) {
        val angle = (i * 60.0) * Math.PI / 180.0
        val dx = (cos(angle) * r * 0.7f).toFloat()
        val dy = (sin(angle) * r * 0.7f).toFloat()
        drawLine(color = color, start = Offset(cx, cy), end = Offset(cx + dx, cy + dy), strokeWidth = stroke.width)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawChatBubbleDoodle(
    cx: Float,
    cy: Float,
    r: Float,
    color: Color,
    stroke: Stroke
) {
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - r * 0.8f, cy - r * 0.55f),
        size = androidx.compose.ui.geometry.Size(r * 1.6f, r * 1.1f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(r * 0.45f, r * 0.45f),
        style = stroke
    )
}
