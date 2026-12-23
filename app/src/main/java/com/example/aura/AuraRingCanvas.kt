package com.example.aura

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun DrawScope.drawFourPointStar(
    center: Offset,
    outerRadius: Float,
    color: Color
) {
    val inner = outerRadius * 0.34f
    val path = Path().apply {
        moveTo(center.x, center.y - outerRadius)
        quadraticTo(center.x + inner * 0.45f, center.y - inner * 0.45f, center.x + outerRadius, center.y)
        quadraticTo(center.x + inner * 0.45f, center.y + inner * 0.45f, center.x, center.y + outerRadius)
        quadraticTo(center.x - inner * 0.45f, center.y + inner * 0.45f, center.x - outerRadius, center.y)
        quadraticTo(center.x - inner * 0.45f, center.y - inner * 0.45f, center.x, center.y - outerRadius)
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawCrownDiamond(
    center: Offset,
    radius: Float,
    outerColor: Color,
    innerColor: Color
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius * 1.18f)
        lineTo(center.x + radius * 0.92f, center.y)
        lineTo(center.x, center.y + radius * 0.95f)
        lineTo(center.x - radius * 0.92f, center.y)
        close()
    }
    drawPath(path = path, color = Color(0x66000000))
    drawPath(path = path, color = outerColor)
    val inner = Path().apply {
        moveTo(center.x, center.y - radius * 0.65f)
        lineTo(center.x + radius * 0.48f, center.y)
        lineTo(center.x, center.y + radius * 0.48f)
        lineTo(center.x - radius * 0.48f, center.y)
        close()
    }
    drawPath(path = inner, color = innerColor)
}

@Composable
fun AuraAvatarRing(
    belt: AuraBelt,
    avatarSize: Dp,
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    strokeScale: Float = 1f,
    content: @Composable () -> Unit
) {
    if (belt == AuraBelt.NONE) {
        Box(modifier = modifier.size(avatarSize), contentAlignment = Alignment.Center) {
            content()
        }
        return
    }

    val ringStrokeDp = (when {
        avatarSize >= 84.dp -> 5.0f
        avatarSize >= 56.dp -> 3.6f
        avatarSize >= 40.dp -> 2.8f
        else -> 2.2f
    } * strokeScale).dp
    val ringGapDp = (when {
        avatarSize >= 84.dp -> 3.8f
        avatarSize >= 56.dp -> 2.6f
        avatarSize >= 40.dp -> 1.9f
        else -> 1.4f
    } * strokeScale).dp
    val extraPad = if (belt == AuraBelt.GOLDEN_GRANDMASTER || belt == AuraBelt.COSMIC_PRISM) {
        if (avatarSize >= 84.dp) 10.dp else 4.dp
    } else {
        0.dp
    }
    val outerSize = avatarSize + (ringStrokeDp + ringGapDp) * 2 + extraPad

    val shouldAnimate = animated && belt.isAnimated
    val angle: Float
    val pulse: Float
    if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "aura_ring_anim")
        val rot by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (belt) {
                        AuraBelt.COSMIC_PRISM -> 3800
                        AuraBelt.GOLDEN_GRANDMASTER -> 4600
                        else -> 6200
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "aura_rotation"
        )
        val p by transition.animateFloat(
            initialValue = 0.62f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "aura_pulse"
        )
        angle = rot
        pulse = p
    } else {
        angle = 0f
        pulse = 1f
    }

    Box(
        modifier = modifier
            .size(outerSize)
            .semantics {
                contentDescription = belt.labelEn
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = ringStrokeDp.toPx()
            val inset = strokePx / 2f + extraPad.toPx() / 2f + 1.5f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = arcSize.width / 2f

            val primary = Color(belt.primaryHex)
            val secondary = Color(belt.secondaryHex)
            val accent = Color(belt.accentHex)

            when (belt) {
                AuraBelt.NONE -> Unit

                AuraBelt.WHITE,
                AuraBelt.YELLOW,
                AuraBelt.GREEN,
                AuraBelt.BLUE -> {
                    // Subtle separation edge so light belts pop on bright surfaces
                    drawCircle(
                        color = Color.Black.copy(alpha = if (belt == AuraBelt.WHITE) 0.16f else 0.12f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = strokePx + 2.2f)
                    )
                    // Glossy woven belt sweep
                    val brush = Brush.sweepGradient(
                        colors = listOf(primary, secondary, accent, primary, secondary, primary),
                        center = center
                    )
                    drawArc(
                        brush = brush,
                        startAngle = -65f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    // Diagonal specular sheen highlight
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (belt == AuraBelt.WHITE) 0.9f else 0.55f),
                                Color.Transparent
                            ),
                            center = center
                        ),
                        startAngle = -145f,
                        sweepAngle = 82f,
                        useCenter = false,
                        topLeft = Offset(inset - strokePx * 0.18f, inset - strokePx * 0.18f),
                        size = Size(arcSize.width + strokePx * 0.36f, arcSize.height + strokePx * 0.36f),
                        style = Stroke(width = (strokePx * 0.28f).coerceAtLeast(1.1f), cap = StrokeCap.Round)
                    )
                }

                AuraBelt.RED -> {
                    // Warm crimson ambient outer hairline
                    drawCircle(
                        color = secondary.copy(alpha = 0.25f),
                        radius = radius + strokePx * 0.42f,
                        center = center,
                        style = Stroke(width = strokePx * 0.32f)
                    )
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.16f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = strokePx + 2.0f)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(primary, secondary, Color(0xFFFF8F6E), primary, secondary, primary),
                            center = center
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    // Crisp inner gold-coral trim
                    drawCircle(
                        color = Color(0xFFFFD180).copy(alpha = 0.65f),
                        radius = radius - strokePx * 0.38f,
                        center = center,
                        style = Stroke(width = (strokePx * 0.18f).coerceAtLeast(1f))
                    )
                }

                AuraBelt.BLACK_DAN_1,
                AuraBelt.BLACK_DAN_3,
                AuraBelt.BLACK_DAN_5 -> {
                    // Dark silk shadow backing
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.42f),
                        radius = radius + strokePx * 0.14f,
                        center = center,
                        style = Stroke(width = strokePx + 2.2f)
                    )
                    // Obsidian woven ring
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF424756), primary, secondary, Color(0xFF333846)),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height)
                        ),
                        radius = radius,
                        center = center,
                        style = Stroke(width = strokePx)
                    )
                    // Brushed gold inner rim
                    drawCircle(
                        color = accent.copy(alpha = if (belt == AuraBelt.BLACK_DAN_5) 0.9f else 0.58f),
                        radius = radius - strokePx * 0.35f,
                        center = center,
                        style = Stroke(width = (strokePx * 0.22f).coerceAtLeast(1.1f))
                    )
                    // Subtle champagne glint arc rotating on 5th Dan
                    if (belt == AuraBelt.BLACK_DAN_5) {
                        rotate(degrees = angle, pivot = center) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        accent.copy(alpha = 0.95f),
                                        Color.White,
                                        accent.copy(alpha = 0.8f),
                                        Color.Transparent
                                    ),
                                    center = center
                                ),
                                startAngle = 0f,
                                sweepAngle = 115f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx * 0.52f, cap = StrokeCap.Round)
                            )
                        }
                    }
                    // Authentic embroidered gold Dan bars along the bottom arc
                    val pips = belt.danPips
                    if (pips > 0 && avatarSize >= 34.dp) {
                        val stepDeg = if (avatarSize >= 64.dp) 11.5f else 13.5f
                        val startDeg = 90f - ((pips - 1) * stepDeg) / 2f
                        val barW = (strokePx * 0.44f).coerceAtLeast(2.6f)
                        val barH = (strokePx * 1.18f).coerceAtLeast(5.4f)
                        for (i in 0 until pips) {
                            val deg = startDeg + i * stepDeg
                            val rad = deg * PI / 180.0
                            val px = center.x + (radius * cos(rad)).toFloat()
                            val py = center.y + (radius * sin(rad)).toFloat()
                            rotate(degrees = deg - 90f, pivot = Offset(px, py)) {
                                drawRoundRect(
                                    color = Color(0xFF0A0B0F),
                                    topLeft = Offset(px - barW * 0.68f, py - barH * 0.58f),
                                    size = Size(barW * 1.36f, barH * 1.16f),
                                    cornerRadius = CornerRadius(2f, 2f)
                                )
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        listOf(Color(0xFFFFF59D), accent, Color(0xFFD98200))
                                    ),
                                    topLeft = Offset(px - barW * 0.5f, py - barH * 0.48f),
                                    size = Size(barW, barH * 0.96f),
                                    cornerRadius = CornerRadius(1.5f, 1.5f)
                                )
                            }
                        }
                    }
                }

                AuraBelt.GOLDEN_GRANDMASTER -> {
                    // Radiant molten-gold ambient halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFE082).copy(alpha = 0.44f * pulse),
                                Color(0xFFFF9800).copy(alpha = 0.18f * pulse),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension * 0.52f
                        ),
                        radius = size.minDimension * 0.50f,
                        center = center
                    )
                    // Delicate counter-rotating filigree dashed halo
                    if (avatarSize >= 56.dp) {
                        rotate(degrees = -angle * 0.45f, pivot = center) {
                            drawCircle(
                                color = Color(0xFFFFE57F).copy(alpha = 0.48f * pulse),
                                radius = radius + strokePx * 0.62f,
                                center = center,
                                style = Stroke(
                                    width = 1.6f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 9f), 0f)
                                )
                            )
                        }
                    }
                    // Rotating liquid-gold sweep ring
                    rotate(degrees = angle, pivot = center) {
                        val goldSweep = Brush.sweepGradient(
                            colors = listOf(
                                Color(0xFFB86B00),
                                Color(0xFFFFCA28),
                                Color(0xFFFFF8E1),
                                Color(0xFFFFFFFF),
                                Color(0xFFFFC107),
                                Color(0xFF9C5200),
                                Color(0xFFFFE57F),
                                Color(0xFFB86B00)
                            ),
                            center = center
                        )
                        drawArc(
                            brush = goldSweep,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx * 1.18f, cap = StrokeCap.Round)
                        )
                    }
                    // Crisp inner ivory highlight hairline
                    drawCircle(
                        color = Color(0xFFFFFDE7).copy(alpha = 0.65f),
                        radius = radius - strokePx * 0.56f,
                        center = center,
                        style = Stroke(width = 1.2f)
                    )
                    // Orbiting 4-point star sparkles
                    val sparkCount = if (avatarSize >= 56.dp) 4 else 2
                    for (i in 0 until sparkCount) {
                        val rad = ((angle * 0.72f) + i * (360f / sparkCount)) * PI / 180.0
                        val sx = center.x + (radius * cos(rad)).toFloat()
                        val sy = center.y + (radius * sin(rad)).toFloat()
                        drawFourPointStar(
                            center = Offset(sx, sy),
                            outerRadius = (strokePx * 0.92f).coerceAtLeast(3.8f) * (0.75f + 0.25f * pulse),
                            color = Color.White.copy(alpha = 0.95f * pulse)
                        )
                    }
                    // Sculpted crown diamond at 12 o'clock on larger avatars
                    if (avatarSize >= 56.dp) {
                        drawCrownDiamond(
                            center = Offset(center.x, center.y - radius),
                            radius = strokePx * 0.95f,
                            outerColor = Color(0xFFFFB300),
                            innerColor = Color(0xFFFFFDE7)
                        )
                    }
                }

                AuraBelt.COSMIC_PRISM -> {
                    // Breathing iridescent aurora nebula bloom
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF9C7AFF).copy(alpha = 0.44f * pulse),
                                Color(0xFF00E5FF).copy(alpha = 0.22f * pulse),
                                Color(0xFFFF4081).copy(alpha = 0.08f * pulse),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension * 0.54f
                        ),
                        radius = size.minDimension * 0.52f,
                        center = center
                    )
                    // Counter-rotating starlight dashed ring
                    if (avatarSize >= 56.dp) {
                        rotate(degrees = -angle * 0.55f, pivot = center) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        Color(0xFF00E5FF),
                                        Color(0xFFFF66C4),
                                        Color(0xFF7C4DFF),
                                        Color(0xFF00E5FF)
                                    ),
                                    center = center
                                ),
                                radius = radius + strokePx * 0.66f,
                                center = center,
                                style = Stroke(
                                    width = 1.8f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                                )
                            )
                        }
                    }
                    // Primary prismatic sweep halo
                    rotate(degrees = angle, pivot = center) {
                        val prismSweep = Brush.sweepGradient(
                            colors = listOf(
                                Color(0xFF7C4DFF),
                                Color(0xFF00E5FF),
                                Color(0xFF69F0AE),
                                Color(0xFFFFEA00),
                                Color(0xFFFF4081),
                                Color(0xFFFFFFFF),
                                Color(0xFF7C4DFF)
                            ),
                            center = center
                        )
                        drawArc(
                            brush = prismSweep,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx * 1.24f, cap = StrokeCap.Round)
                        )
                    }
                    // Counter-glint inner starlight arc
                    rotate(degrees = -angle * 0.9f, pivot = center) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.85f), Color.Transparent),
                                center = center
                            ),
                            startAngle = 0f,
                            sweepAngle = 90f,
                            useCenter = false,
                            topLeft = Offset(inset + strokePx * 0.45f, inset + strokePx * 0.45f),
                            size = Size(arcSize.width - strokePx * 0.9f, arcSize.height - strokePx * 0.9f),
                            style = Stroke(width = 1.5f, cap = StrokeCap.Round)
                        )
                    }
                    val sparks = if (avatarSize >= 56.dp) 5 else 3
                    for (i in 0 until sparks) {
                        val rad = ((-angle * 0.9f) + i * (360f / sparks)) * PI / 180.0
                        val sx = center.x + (radius * cos(rad)).toFloat()
                        val sy = center.y + (radius * sin(rad)).toFloat()
                        drawFourPointStar(
                            center = Offset(sx, sy),
                            outerRadius = (strokePx * 0.9f).coerceAtLeast(3.6f) * (0.72f + 0.28f * pulse),
                            color = Color.White.copy(alpha = 0.96f * pulse)
                        )
                    }
                    if (avatarSize >= 56.dp) {
                        drawCrownDiamond(
                            center = Offset(center.x, center.y - radius),
                            radius = strokePx * 0.98f,
                            outerColor = Color(0xFF00E5FF),
                            innerColor = Color.White
                        )
                    }
                }
            }
        }
        content()
    }
}

/**
 * Woven mini Taekwondo belt bar with embroidered gold Dan bars for Black Belts,
 * shimmering gradient for Golden Grandmaster and Cosmic Prism.
 */
@Composable
fun AuraMiniBeltBar(
    belt: AuraBelt,
    modifier: Modifier = Modifier,
    width: Dp = 44.dp,
    height: Dp = 10.dp
) {
    if (belt == AuraBelt.NONE) {
        Box(
            modifier = modifier
                .size(width = width, height = height)
                .clip(RoundedCornerShape(50))
                .border(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(50))
        )
        return
    }
    Canvas(
        modifier = modifier
            .size(width = width, height = height)
            .clip(RoundedCornerShape(50))
    ) {
        val brush = when (belt) {
            AuraBelt.COSMIC_PRISM -> Brush.horizontalGradient(
                listOf(Color(0xFF7C4DFF), Color(0xFF00E5FF), Color(0xFFFF66C4), Color(0xFFFFEA00))
            )
            AuraBelt.GOLDEN_GRANDMASTER -> Brush.horizontalGradient(
                listOf(Color(0xFFB86B00), Color(0xFFFFE57F), Color(0xFFFFFFFF), Color(0xFFFFC107), Color(0xFFB86B00))
            )
            else -> Brush.horizontalGradient(
                listOf(Color(belt.primaryHex), Color(belt.secondaryHex), Color(belt.primaryHex))
            )
        }
        drawRoundRect(brush = brush, cornerRadius = CornerRadius(size.height / 2f, size.height / 2f))
        // Subtle woven top highlight
        drawLine(
            color = Color.White.copy(alpha = if (belt.danPips > 0) 0.16f else 0.42f),
            start = Offset(size.height * 0.5f, size.height * 0.25f),
            end = Offset(size.width - size.height * 0.5f, size.height * 0.25f),
            strokeWidth = (size.height * 0.16f).coerceAtLeast(1f),
            cap = StrokeCap.Round
        )
        // Outer crisp seam for white belt visibility
        if (belt == AuraBelt.WHITE) {
            drawRoundRect(
                color = Color(0x6678899E),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                style = Stroke(width = 1.4f)
            )
        }
        // Embroidered gold Dan stripes for Black Belts
        if (belt == AuraBelt.BLACK_DAN_1 || belt == AuraBelt.BLACK_DAN_3 || belt == AuraBelt.BLACK_DAN_5) {
            val stripeCount = belt.danPips
            val stripeW = (size.height * 0.34f).coerceAtLeast(2.2f)
            val gap = (size.height * 0.22f).coerceAtLeast(1.8f)
            var x = size.width - size.height * 0.72f - stripeW
            for (i in 0 until stripeCount) {
                drawRect(
                    color = Color(belt.accentHex),
                    topLeft = Offset(x, 0f),
                    size = Size(stripeW, size.height)
                )
                x -= (stripeW + gap)
            }
        }
    }
}

@Composable
fun AuraBeltPill(
    belt: AuraBelt,
    totalXp: Int,
    appLanguage: String,
    modifier: Modifier = Modifier,
    streakDays: Int = 0,
    isPreview: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val bgColor = when (belt) {
        AuraBelt.NONE -> MaterialTheme.colorScheme.surfaceVariant
        AuraBelt.GOLDEN_GRANDMASTER -> Color(0xFF3B2900)
        AuraBelt.COSMIC_PRISM -> Color(0xFF1F1644)
        AuraBelt.BLACK_DAN_1, AuraBelt.BLACK_DAN_3, AuraBelt.BLACK_DAN_5 -> Color(0xFF1B1E26)
        else -> Color(belt.secondaryHex).copy(alpha = 0.14f)
    }
    val fgColor = when (belt) {
        AuraBelt.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
        AuraBelt.GOLDEN_GRANDMASTER -> Color(0xFFFFE57F)
        AuraBelt.COSMIC_PRISM -> Color(0xFFA6F8FF)
        AuraBelt.BLACK_DAN_1, AuraBelt.BLACK_DAN_3, AuraBelt.BLACK_DAN_5 -> Color(0xFFFFD54F)
        AuraBelt.WHITE -> MaterialTheme.colorScheme.onSurface
        else -> Color(belt.secondaryHex)
    }
    val borderBrush = when (belt) {
        AuraBelt.COSMIC_PRISM -> Brush.horizontalGradient(listOf(Color(0xFF7C4DFF), Color(0xFF00E5FF), Color(0xFFFF66C4)))
        AuraBelt.GOLDEN_GRANDMASTER -> Brush.horizontalGradient(listOf(Color(0xFFFF8F00), Color(0xFFFFE57F), Color(0xFFFFC107)))
        AuraBelt.NONE -> Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.outlineVariant))
        else -> Brush.horizontalGradient(listOf(Color(belt.primaryHex).copy(alpha = 0.9f), Color(belt.secondaryHex).copy(alpha = 0.7f)))
    }
    val clickableMod = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    } else {
        Modifier
    }

    Surface(
        modifier = modifier
            .then(clickableMod)
            .clip(RoundedCornerShape(50))
            .border(1.1.dp, borderBrush, RoundedCornerShape(50)),
        color = bgColor,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (belt.isAnimated) Icons.Filled.AutoAwesome else Icons.Filled.MilitaryTech,
                contentDescription = belt.label(appLanguage),
                tint = fgColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isPreview) belt.label(appLanguage) else "${belt.label(appLanguage)} · $totalXp XP",
                color = fgColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!isPreview && streakDays > 0) {
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = "Streak",
                    tint = Color(0xFFFF8A3D),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = streakDays.toString(),
                    color = fgColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun AuraBeltDotBadge(
    belt: AuraBelt,
    modifier: Modifier = Modifier
) {
    if (belt == AuraBelt.NONE) return
    Box(
        modifier = modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(belt.primaryHex), Color(belt.secondaryHex))
                )
            )
            .border(
                width = 1.dp,
                color = if (belt.danPips > 0) Color(belt.accentHex) else Color.White.copy(alpha = 0.75f),
                shape = CircleShape
            )
    )
}
