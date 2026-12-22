package com.example.avatar

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val inkColor = Color(0xFF231F20).copy(alpha = 0.40f)
private val chromeLight = Color(0xFFF4F7FA)
private val chromeMid = Color(0xFFB0BEC5)
private val glassTint = Color(0xFF81D4FA).copy(alpha = 0.62f)
private val tireRubber = Color(0xFF262A2F)

/**
 * Draws nostalgic Iranian & classic scenic backdrops behind full-body avatars.
 */
internal fun DrawScope.drawAvatarBackdrop(backdrop: AvatarBackdrop, groundY: Float) {
    if (backdrop == AvatarBackdrop.NONE) return
    val w = size.width
    val h = size.height
    when (backdrop) {
        AvatarBackdrop.NONE -> Unit

        AvatarBackdrop.SUNSET_STREET -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF3E2A6E), Color(0xFFC850C0), Color(0xFFFFA726), Color(0xFFFFE082))
                ),
                size = Size(w, groundY)
            )
            // Warm glowing sun
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFF59D), Color(0xFFFF8F00).copy(alpha = 0.0f)),
                    center = Offset(w * 0.50f, groundY * 0.62f),
                    radius = w * 0.34f
                ),
                radius = w * 0.34f,
                center = Offset(w * 0.50f, groundY * 0.62f)
            )
            drawCircle(Color(0xFFFFF59D), w * 0.13f, Offset(w * 0.50f, groundY * 0.62f))
            // Distant mountain silhouette (Damavand-inspired gentle peak)
            val mPath = Path().apply {
                moveTo(0f, groundY)
                lineTo(w * 0.18f, groundY * 0.60f)
                lineTo(w * 0.34f, groundY * 0.72f)
                lineTo(w * 0.52f, groundY * 0.42f)
                lineTo(w * 0.72f, groundY * 0.68f)
                lineTo(w * 0.88f, groundY * 0.56f)
                lineTo(w, groundY * 0.72f)
                lineTo(w, groundY)
                close()
            }
            drawPath(mPath, Color(0xFF4A2559).copy(alpha = 0.55f))
            // Asphalt road
            drawRect(Color(0xFF3B3544), Offset(0f, groundY - h * 0.08f), Size(w, h - groundY + h * 0.08f))
            drawLine(
                color = Color(0xFFFFCA28).copy(alpha = 0.65f),
                start = Offset(w * 0.08f, groundY + h * 0.01f),
                end = Offset(w * 0.92f, groundY + h * 0.01f),
                strokeWidth = h * 0.010f
            )
            // Classic street lamp silhouette
            drawLine(Color(0xFF2B2235), Offset(w * 0.12f, groundY - h * 0.06f), Offset(w * 0.12f, h * 0.24f), w * 0.012f)
            drawCircle(Color(0xFFFFF176).copy(alpha = 0.9f), w * 0.025f, Offset(w * 0.12f, h * 0.23f))
            drawCircle(Color(0xFFFFF176).copy(alpha = 0.25f), w * 0.07f, Offset(w * 0.12f, h * 0.23f))
        }

        AvatarBackdrop.BAZAAR_ARCH -> {
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFE8C8A0), Color(0xFFD7A97C), Color(0xFFC48E5E)))
            )
            // Grand traditional pointed arch
            val archOuter = Path().apply {
                moveTo(w * 0.06f, groundY)
                lineTo(w * 0.06f, h * 0.38f)
                quadraticTo(w * 0.06f, h * 0.10f, w * 0.50f, h * 0.05f)
                quadraticTo(w * 0.94f, h * 0.10f, w * 0.94f, h * 0.38f)
                lineTo(w * 0.94f, groundY)
                close()
            }
            drawPath(archOuter, Color(0xFF00695C))
            val archInner = Path().apply {
                moveTo(w * 0.13f, groundY)
                lineTo(w * 0.13f, h * 0.42f)
                quadraticTo(w * 0.13f, h * 0.16f, w * 0.50f, h * 0.12f)
                quadraticTo(w * 0.87f, h * 0.16f, w * 0.87f, h * 0.42f)
                lineTo(w * 0.87f, groundY)
                close()
            }
            drawPath(
                archInner,
                brush = Brush.verticalGradient(listOf(Color(0xFFFFF3E0), Color(0xFFFFE0B2)))
            )
            // Turquoise decorative border diamonds
            for (i in 0..4) {
                val dx = w * (0.18f + i * 0.16f)
                drawCircle(Color(0xFF26A69A).copy(alpha = 0.45f), w * 0.018f, Offset(dx, h * 0.09f))
            }
            // Brick courtyard ground
            drawRect(Color(0xFFA9744F), Offset(0f, groundY - h * 0.07f), Size(w, h - groundY + h * 0.07f))
        }

        AvatarBackdrop.MOUNTAIN_ROAD -> {
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF1E88E5), Color(0xFF64B5F6), Color(0xFFE3F2FD))),
                size = Size(w, groundY)
            )
            // Soft fluffy clouds
            drawCircle(Color.White.copy(alpha = 0.82f), w * 0.08f, Offset(w * 0.22f, h * 0.20f))
            drawCircle(Color.White.copy(alpha = 0.82f), w * 0.06f, Offset(w * 0.29f, h * 0.21f))
            drawCircle(Color.White.copy(alpha = 0.78f), w * 0.07f, Offset(w * 0.78f, h * 0.16f))
            // Snow-capped majestic peak
            val peak = Path().apply {
                moveTo(-w * 0.05f, groundY)
                lineTo(w * 0.25f, h * 0.36f)
                lineTo(w * 0.50f, h * 0.18f)
                lineTo(w * 0.76f, h * 0.38f)
                lineTo(w * 1.05f, groundY)
                close()
            }
            drawPath(peak, Color(0xFF5C6BC0).copy(alpha = 0.65f))
            val snow = Path().apply {
                moveTo(w * 0.50f, h * 0.18f)
                lineTo(w * 0.40f, h * 0.32f)
                lineTo(w * 0.46f, h * 0.29f)
                lineTo(w * 0.51f, h * 0.34f)
                lineTo(w * 0.56f, h * 0.29f)
                lineTo(w * 0.61f, h * 0.32f)
                close()
            }
            drawPath(snow, Color.White.copy(alpha = 0.92f))
            // Green foothills
            val hills = Path().apply {
                moveTo(0f, groundY)
                quadraticTo(w * 0.28f, h * 0.52f, w * 0.58f, h * 0.66f)
                quadraticTo(w * 0.85f, h * 0.55f, w, h * 0.62f)
                lineTo(w, groundY)
                close()
            }
            drawPath(hills, Color(0xFF43A047).copy(alpha = 0.75f))
            // Highway surface
            drawRect(Color(0xFF455A64), Offset(0f, groundY - h * 0.08f), Size(w, h - groundY + h * 0.08f))
            for (i in 0..4) {
                val lx = w * (0.04f + i * 0.22f)
                drawRoundRect(
                    Color(0xFFFFEE58),
                    Offset(lx, groundY - h * 0.02f),
                    Size(w * 0.12f, h * 0.014f),
                    CornerRadius(4f, 4f)
                )
            }
        }

        AvatarBackdrop.RETRO_TILE -> {
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF004D40), Color(0xFF00796B), Color(0xFF26A69A)))
            )
            // Geometric Persian turquoise tile diamond lattice
            val tileStep = w * 0.20f
            var y = tileStep * 0.5f
            while (y < h) {
                var x = tileStep * 0.5f
                while (x < w + tileStep) {
                    val d = Path().apply {
                        moveTo(x, y - tileStep * 0.38f)
                        lineTo(x + tileStep * 0.38f, y)
                        lineTo(x, y + tileStep * 0.38f)
                        lineTo(x - tileStep * 0.38f, y)
                        close()
                    }
                    drawPath(d, Color(0xFF80CBC4).copy(alpha = 0.18f), style = Stroke(2f))
                    drawCircle(Color(0xFFFFD54F).copy(alpha = 0.22f), tileStep * 0.08f, Offset(x, y))
                    x += tileStep
                }
                y += tileStep
            }
            drawRect(Color(0xFF003D33).copy(alpha = 0.65f), Offset(0f, groundY - h * 0.06f), Size(w, h - groundY + h * 0.06f))
        }

        AvatarBackdrop.NEON_CITY -> {
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF141136), Color(0xFF2B1B60), Color(0xFF7B1FA2))),
                size = Size(w, groundY)
            )
            // Stars
            listOf(0.14f to 0.12f, 0.30f to 0.08f, 0.68f to 0.11f, 0.85f to 0.18f, 0.52f to 0.15f).forEach { (px, py) ->
                drawCircle(Color.White.copy(alpha = 0.78f), w * 0.008f, Offset(w * px, h * py))
            }
            // Retro skyline towers
            val towers = listOf(
                0.00f to 0.44f to 0.16f,
                0.15f to 0.32f to 0.14f,
                0.30f to 0.50f to 0.12f,
                0.62f to 0.42f to 0.13f,
                0.76f to 0.30f to 0.16f,
                0.90f to 0.48f to 0.14f
            )
            towers.forEach { (pos, widthF) ->
                val (xf, topF) = pos
                drawRect(Color(0xFF1A153E), Offset(w * xf, h * topF), Size(w * widthF, groundY - h * topF))
                // Lit windows
                for (wy in 0..3) {
                    val yPos = h * (topF + 0.06f + wy * 0.06f)
                    if (yPos < groundY - h * 0.10f) {
                        drawRect(Color(0xFFFFD54F).copy(alpha = 0.72f), Offset(w * (xf + 0.03f), yPos), Size(w * 0.025f, h * 0.022f))
                        drawRect(Color(0xFF4FC3F7).copy(alpha = 0.65f), Offset(w * (xf + 0.08f), yPos), Size(w * 0.025f, h * 0.022f))
                    }
                }
            }
            // Night boulevard
            drawRect(Color(0xFF1D1A2B), Offset(0f, groundY - h * 0.07f), Size(w, h - groundY + h * 0.07f))
            drawLine(Color(0xFFE040FB).copy(alpha = 0.55f), Offset(0f, groundY - h * 0.07f), Offset(w, groundY - h * 0.07f), 3f)
        }

        AvatarBackdrop.GARDEN_PARK -> {
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFB3E5FC), Color(0xFFE1F5FE), Color(0xFFC8E6C9))),
                size = Size(w, groundY)
            )
            // Soft trees & cypress silhouettes (bagh-style courtyard)
            listOf(0.14f, 0.86f).forEach { tx ->
                drawRect(Color(0xFF6D4C41), Offset(w * tx - w * 0.02f, h * 0.52f), Size(w * 0.04f, groundY - h * 0.52f))
                drawOval(Color(0xFF2E7D32), Offset(w * tx - w * 0.10f, h * 0.20f), Size(w * 0.20f, h * 0.36f))
                drawOval(Color(0xFF43A047), Offset(w * tx - w * 0.07f, h * 0.24f), Size(w * 0.14f, h * 0.26f))
            }
            // Turquoise garden pool strip behind feet
            drawRoundRect(
                color = Color(0xFF00ACC1).copy(alpha = 0.72f),
                topLeft = Offset(w * 0.18f, groundY - h * 0.12f),
                size = Size(w * 0.64f, h * 0.07f),
                cornerRadius = CornerRadius(18f, 18f)
            )
            drawRect(Color(0xFF66BB6A), Offset(0f, groundY - h * 0.06f), Size(w, h - groundY + h * 0.06f))
            // Pink blossom petals
            listOf(0.24f to 0.36f, 0.74f to 0.44f, 0.42f to 0.28f, 0.64f to 0.30f).forEach { (px, py) ->
                drawCircle(Color(0xFFF48FB1).copy(alpha = 0.75f), w * 0.015f, Offset(w * px, h * py))
            }
        }
    }
}

/**
 * Draws iconic nostalgic vehicles behind/beside the full-body character.
 * Positioned along the right/back area so both the character and vehicle shine.
 */
internal fun DrawScope.drawAvatarVehicle(
    style: VehicleStyle,
    bodyColor: Color,
    groundY: Float,
    bounceY: Float = 0f,
    wheelSpinRad: Float = 0f,
    showExhaustPuff: Boolean = false
) {
    if (style == VehicleStyle.NONE) return
    val w = size.width
    val h = size.height
    val baseY = groundY - h * 0.01f

    // Vehicle anchor box (shifted slightly right so character stands proudly in front-left/center)
    val vx = w * 0.18f
    val vw = w * 0.78f

    // Soft ground shadow underneath vehicle
    drawOval(
        color = Color.Black.copy(alpha = 0.24f),
        topLeft = Offset(vx - w * 0.02f, baseY - h * 0.025f),
        size = Size(vw + w * 0.04f, h * 0.055f)
    )

    // Animated 3-puff curling retro exhaust trail behind tailpipe
    if (showExhaustPuff && style != VehicleStyle.BICYCLE_RETRO) {
        val baseT = ((wheelSpinRad / (2f * PI.toFloat())) % 1f + 1f) % 1f
        for (i in 0..2) {
            val t = (baseT + i * 0.33f) % 1f
            val puffX = vx - w * (0.005f + t * 0.14f)
            val puffY = baseY - h * (0.055f + t * 0.095f) + sin(t * 6f) * h * 0.012f
            val puffR = w * (0.018f + t * 0.036f)
            drawCircle(
                color = Color.White.copy(alpha = (0.52f * (1f - t)).coerceIn(0f, 0.55f)),
                radius = puffR,
                center = Offset(puffX, puffY)
            )
        }
    }

    // Subtle animated asphalt speed lines under wheels when moving
    if (wheelSpinRad != 0f) {
        val dashT = ((wheelSpinRad / (2f * PI.toFloat())) % 1f + 1f) % 1f
        for (i in 0..2) {
            val dt = (dashT + i * 0.33f) % 1f
            val lx = vx + vw * (1.05f - dt * 1.15f)
            val ly = baseY + h * 0.018f
            drawLine(
                color = Color.White.copy(alpha = (0.38f * sin(dt * PI.toFloat())).coerceIn(0f, 0.4f)),
                start = Offset(lx, ly),
                end = Offset(lx + w * 0.08f, ly),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
        }
    }

    val suspendedY = baseY + bounceY
    // Compute exact draw parameters for each vehicle so spinning spokes track pixel-perfectly
    val drawX: Float
    val drawVw: Float
    val drawVh: Float
    val wheelFx1: Float
    val wheelFx2: Float
    val wheelR: Float
    val wheelCenterY: Float

    when (style) {
        VehicleStyle.NONE -> return
        VehicleStyle.PEYKAN_CLASSIC -> {
            drawX = vx; drawVw = vw; drawVh = h * 0.42f
            drawPeykanClassic(drawX, suspendedY, drawVw, drawVh, bodyColor)
            wheelFx1 = 0.22f; wheelFx2 = 0.78f; wheelR = drawVh * 0.20f; wheelCenterY = suspendedY - wheelR * 0.92f
        }
        VehicleStyle.NISSAN_ZAMYAD -> {
            drawX = vx; drawVw = vw; drawVh = h * 0.46f
            drawNissanZamyad(drawX, suspendedY, drawVw, drawVh, bodyColor)
            wheelFx1 = 0.21f; wheelFx2 = 0.82f; wheelR = drawVh * 0.21f; wheelCenterY = suspendedY - wheelR * 0.90f
        }
        VehicleStyle.CLASSIC_MINIBUS -> {
            drawX = vx - w * 0.04f; drawVw = vw * 1.06f; drawVh = h * 0.56f
            drawClassicMinibus(drawX, suspendedY, drawVw, drawVh, bodyColor)
            wheelFx1 = 0.22f; wheelFx2 = 0.79f; wheelR = drawVh * 0.16f; wheelCenterY = suspendedY - wheelR * 0.88f
        }
        VehicleStyle.BENZ_CLASSIC -> {
            drawX = vx - w * 0.02f; drawVw = vw * 1.04f; drawVh = h * 0.42f
            drawBenzClassic(drawX, suspendedY, drawVw, drawVh, bodyColor)
            wheelFx1 = 0.21f; wheelFx2 = 0.79f; wheelR = drawVh * 0.20f; wheelCenterY = suspendedY - wheelR * 0.92f
        }
        VehicleStyle.PRIDE_RETRO -> {
            drawX = vx + w * 0.02f; drawVw = vw * 0.94f; drawVh = h * 0.40f
            drawPrideRetro(drawX, suspendedY, drawVw, drawVh, bodyColor)
            wheelFx1 = 0.20f; wheelFx2 = 0.80f; wheelR = drawVh * 0.19f; wheelCenterY = suspendedY - wheelR * 0.90f
        }
        VehicleStyle.MOTORCYCLE_CLASSIC -> {
            drawX = vx + w * 0.08f; drawVw = vw * 0.80f; drawVh = h * 0.42f
            drawMotorcycleClassic(drawX, suspendedY, drawVw, drawVh, bodyColor)
            wheelFx1 = 0.18f; wheelFx2 = 0.82f; wheelR = drawVh * 0.25f; wheelCenterY = suspendedY - wheelR
        }
        VehicleStyle.VESPA_SCOOTER -> {
            drawX = vx + w * 0.10f; drawVw = vw * 0.76f; drawVh = h * 0.40f
            drawVespaScooter(drawX, suspendedY, drawVw, drawVh, bodyColor)
            wheelFx1 = 0.22f; wheelFx2 = 0.78f; wheelR = drawVh * 0.20f; wheelCenterY = suspendedY - wheelR
        }
        VehicleStyle.BICYCLE_RETRO -> {
            drawX = vx + w * 0.08f; drawVw = vw * 0.78f; drawVh = h * 0.42f
            drawBicycleRetro(drawX, suspendedY, drawVw, drawVh, bodyColor)
            wheelFx1 = 0.20f; wheelFx2 = 0.80f; wheelR = drawVh * 0.27f; wheelCenterY = suspendedY - wheelR
        }
    }

    // Soft glowing warm headlight cone when driving
    if (wheelSpinRad != 0f && style != VehicleStyle.BICYCLE_RETRO) {
        val beamX = drawX + drawVw * 0.96f
        val beamY = suspendedY - drawVh * 0.40f
        val beam = Path().apply {
            moveTo(beamX, beamY - drawVh * 0.06f)
            lineTo(beamX + w * 0.16f, beamY - drawVh * 0.24f)
            lineTo(beamX + w * 0.16f, beamY + drawVh * 0.22f)
            lineTo(beamX, beamY + drawVh * 0.06f)
            close()
        }
        drawPath(
            path = beam,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFFFF59D).copy(alpha = 0.34f), Color.Transparent),
                startX = beamX,
                endX = beamX + w * 0.16f
            )
        )
    }

    // Pixel-exact spinning hubcap/spoke sheen directly centered on each wheel
    if (wheelSpinRad != 0f) {
        val spokeR = wheelR * 0.48f
        for (fx in listOf(wheelFx1, wheelFx2)) {
            val wc = Offset(drawX + drawVw * fx, wheelCenterY)
            for (k in 0..1) {
                val a = wheelSpinRad + k * (PI.toFloat() / 2f)
                drawLine(
                    color = Color.White.copy(alpha = 0.65f),
                    start = Offset(wc.x - cos(a) * spokeR, wc.y - sin(a) * spokeR),
                    end = Offset(wc.x + cos(a) * spokeR, wc.y + sin(a) * spokeR),
                    strokeWidth = 2.0f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun DrawScope.drawClassicWheel(center: Offset, radius: Float, whitewall: Boolean = false, spoked: Boolean = false) {
    drawCircle(tireRubber, radius, center)
    if (whitewall) {
        drawCircle(Color(0xFFF5F5F0), radius * 0.74f, center)
        drawCircle(tireRubber, radius * 0.56f, center)
    }
    if (spoked) {
        drawCircle(Color(0xFFCFD8DC), radius * 0.72f, center, style = Stroke(radius * 0.11f))
        for (i in 0 until 8) {
            val a = i * (PI.toFloat() / 4f)
            drawLine(
                color = chromeMid,
                start = center,
                end = Offset(center.x + cos(a) * radius * 0.68f, center.y + sin(a) * radius * 0.68f),
                strokeWidth = 2f
            )
        }
        drawCircle(chromeLight, radius * 0.22f, center)
    } else {
        drawCircle(chromeMid, radius * 0.50f, center)
        drawCircle(chromeLight, radius * 0.34f, center)
        drawCircle(Color(0xFF78909C), radius * 0.12f, center)
    }
}

private fun DrawScope.drawPlate(x: Float, y: Float, pw: Float, ph: Float) {
    drawRoundRect(Color.White, Offset(x, y), Size(pw, ph), CornerRadius(3f, 3f))
    drawRoundRect(Color(0xFF1565C0), Offset(x, y), Size(pw * 0.18f, ph), CornerRadius(2f, 2f))
    drawRoundRect(Color(0xFF263238), Offset(x, y), Size(pw, ph), CornerRadius(3f, 3f), style = Stroke(1.5f))
}

private fun DrawScope.drawPeykanClassic(x: Float, baseY: Float, vw: Float, vh: Float, color: Color) {
    val wheelR = vh * 0.20f
    val bodyBottom = baseY - wheelR * 0.72f
    val bodyH = vh * 0.44f
    val bodyTop = bodyBottom - bodyH

    // Cabin / greenhouse (classic boxy 70s Peykan roofline)
    val cabin = Path().apply {
        moveTo(x + vw * 0.14f, bodyTop + 4f)
        lineTo(x + vw * 0.24f, bodyTop - vh * 0.36f)
        lineTo(x + vw * 0.72f, bodyTop - vh * 0.36f)
        lineTo(x + vw * 0.86f, bodyTop + 4f)
        close()
    }
    drawPath(cabin, color)
    drawPath(cabin, inkColor, style = Stroke(2.2f, join = StrokeJoin.Round))

    // Chrome roof drip rail & windows
    val wTop = bodyTop - vh * 0.30f
    val wBottom = bodyTop - vh * 0.02f
    drawPath(
        Path().apply {
            moveTo(x + vw * 0.21f, wBottom)
            lineTo(x + vw * 0.28f, wTop)
            lineTo(x + vw * 0.49f, wTop)
            lineTo(x + vw * 0.49f, wBottom)
            close()
        },
        glassTint
    )
    drawPath(
        Path().apply {
            moveTo(x + vw * 0.52f, wBottom)
            lineTo(x + vw * 0.52f, wTop)
            lineTo(x + vw * 0.69f, wTop)
            lineTo(x + vw * 0.79f, wBottom)
            close()
        },
        glassTint
    )
    // Iconic small triangle vent window line
    drawLine(chromeLight, Offset(x + vw * 0.68f, wTop), Offset(x + vw * 0.71f, wBottom), 2.5f)
    // Roof luggage rack
    drawLine(chromeMid, Offset(x + vw * 0.28f, bodyTop - vh * 0.40f), Offset(x + vw * 0.66f, bodyTop - vh * 0.40f), 3f)
    drawLine(chromeMid, Offset(x + vw * 0.32f, bodyTop - vh * 0.36f), Offset(x + vw * 0.32f, bodyTop - vh * 0.40f), 2.5f)
    drawLine(chromeMid, Offset(x + vw * 0.62f, bodyTop - vh * 0.36f), Offset(x + vw * 0.62f, bodyTop - vh * 0.40f), 2.5f)

    // Lower sedan body (sharp horizontal crease & long boot/hood)
    drawRoundRect(color, Offset(x, bodyTop), Size(vw, bodyH), CornerRadius(10f, 10f))
    drawRoundRect(inkColor, Offset(x, bodyTop), Size(vw, bodyH), CornerRadius(10f, 10f), style = Stroke(2.2f))
    // Iconic chrome side trim stripe
    drawLine(chromeLight, Offset(x + vw * 0.03f, bodyTop + bodyH * 0.42f), Offset(x + vw * 0.97f, bodyTop + bodyH * 0.42f), 3.2f)
    // Upper subtle shine
    drawLine(Color.White.copy(alpha = 0.38f), Offset(x + vw * 0.05f, bodyTop + 5f), Offset(x + vw * 0.95f, bodyTop + 5f), 3f)
    // Door split
    drawLine(inkColor, Offset(x + vw * 0.50f, bodyTop + 2f), Offset(x + vw * 0.50f, bodyBottom - 2f), 1.8f)
    // Door handles
    drawRect(chromeLight, Offset(x + vw * 0.41f, bodyTop + bodyH * 0.26f), Size(vw * 0.055f, 4f))
    drawRect(chromeLight, Offset(x + vw * 0.60f, bodyTop + bodyH * 0.26f), Size(vw * 0.055f, 4f))

    // Chrome front & rear bumpers
    drawRoundRect(chromeLight, Offset(x - vw * 0.025f, bodyBottom - vh * 0.10f), Size(vw * 0.10f, vh * 0.10f), CornerRadius(5f, 5f))
    drawRoundRect(chromeLight, Offset(x + vw * 0.92f, bodyBottom - vh * 0.10f), Size(vw * 0.105f, vh * 0.10f), CornerRadius(5f, 5f))

    // Rear red taillight
    drawRoundRect(Color(0xFFE53935), Offset(x + vw * 0.01f, bodyTop + bodyH * 0.20f), Size(vw * 0.045f, bodyH * 0.36f), CornerRadius(4f, 4f))
    // Classic round front headlight & chrome bezel
    val hlCenter = Offset(x + vw * 0.96f, bodyTop + bodyH * 0.34f)
    drawCircle(chromeLight, vh * 0.10f, hlCenter)
    drawCircle(Color(0xFFFFF59D), vh * 0.075f, hlCenter)
    // Turn signal orange
    drawCircle(Color(0xFFFF9800), vh * 0.042f, Offset(x + vw * 0.95f, bodyTop + bodyH * 0.66f))
    drawPlate(x + vw * 0.78f, bodyBottom - vh * 0.12f, vw * 0.12f, vh * 0.09f)

    // Classic whitewall wheels
    drawClassicWheel(Offset(x + vw * 0.22f, baseY - wheelR * 0.92f), wheelR, whitewall = true)
    drawClassicWheel(Offset(x + vw * 0.78f, baseY - wheelR * 0.92f), wheelR, whitewall = true)
}

private fun DrawScope.drawNissanZamyad(x: Float, baseY: Float, vw: Float, vh: Float, color: Color) {
    val bodyCol = if (color == AvatarPalettes.vehicleColors[0]) Color(0xFF1565C0) else color
    val wheelR = vh * 0.21f
    val bodyBottom = baseY - wheelR * 0.72f
    val bedTop = bodyBottom - vh * 0.38f

    // Tall rear cargo bed rails (classic pickup style)
    drawRect(
        color = Color(0xFF0D47A1).copy(alpha = 0.75f),
        topLeft = Offset(x + vw * 0.02f, bedTop - vh * 0.22f),
        size = Size(vw * 0.44f, vh * 0.22f)
    )
    // Metal slats on cargo cage
    for (i in 0..4) {
        val sx = x + vw * (0.04f + i * 0.095f)
        drawLine(Color(0xFFCFD8DC), Offset(sx, bedTop - vh * 0.22f), Offset(sx, bedTop), 3f)
    }
    drawLine(Color(0xFFECEFF1), Offset(x + vw * 0.02f, bedTop - vh * 0.22f), Offset(x + vw * 0.46f, bedTop - vh * 0.22f), 4f)
    drawLine(Color(0xFFECEFF1), Offset(x + vw * 0.02f, bedTop - vh * 0.11f), Offset(x + vw * 0.46f, bedTop - vh * 0.11f), 3f)

    // Cargo bed lower body
    drawRoundRect(bodyCol, Offset(x, bedTop), Size(vw * 0.48f, vh * 0.38f), CornerRadius(6f, 6f))
    drawRoundRect(inkColor, Offset(x, bedTop), Size(vw * 0.48f, vh * 0.38f), CornerRadius(6f, 6f), style = Stroke(2.2f))

    // Tall boxy front cab
    val cab = Path().apply {
        moveTo(x + vw * 0.47f, bodyBottom)
        lineTo(x + vw * 0.47f, bedTop - vh * 0.36f)
        lineTo(x + vw * 0.72f, bedTop - vh * 0.36f)
        lineTo(x + vw * 0.80f, bedTop)
        lineTo(x + vw * 0.99f, bedTop + vh * 0.04f)
        lineTo(x + vw * 0.99f, bodyBottom)
        close()
    }
    drawPath(cab, bodyCol)
    drawPath(cab, inkColor, style = Stroke(2.2f, join = StrokeJoin.Round))

    // Windshield & side window
    val cabWin = Path().apply {
        moveTo(x + vw * 0.51f, bedTop - vh * 0.03f)
        lineTo(x + vw * 0.51f, bedTop - vh * 0.30f)
        lineTo(x + vw * 0.70f, bedTop - vh * 0.30f)
        lineTo(x + vw * 0.76f, bedTop - vh * 0.03f)
        close()
    }
    drawPath(cabWin, glassTint)
    drawRoundRect(Color.White.copy(alpha = 0.25f), Offset(x + vw * 0.49f, bedTop + vh * 0.05f), Size(vw * 0.48f, vh * 0.06f), CornerRadius(4f, 4f))

    // Chrome trim stripe & iconic Zamyad headlight + grille
    drawLine(Color.White.copy(alpha = 0.8f), Offset(x + vw * 0.02f, bedTop + vh * 0.16f), Offset(x + vw * 0.98f, bedTop + vh * 0.16f), 3.5f)
    drawRoundRect(Color(0xFFECEFF1), Offset(x + vw * 0.93f, bedTop + vh * 0.08f), Size(vw * 0.065f, vh * 0.16f), CornerRadius(4f, 4f))
    drawCircle(Color(0xFFFFF59D), vh * 0.062f, Offset(x + vw * 0.96f, bedTop + vh * 0.13f))
    drawCircle(Color(0xFFFF9800), vh * 0.032f, Offset(x + vw * 0.96f, bedTop + vh * 0.25f))
    // Heavy steel bumper
    drawRoundRect(chromeMid, Offset(x + vw * 0.92f, bodyBottom - vh * 0.09f), Size(vw * 0.11f, vh * 0.10f), CornerRadius(4f, 4f))
    drawPlate(x + vw * 0.62f, bodyBottom - vh * 0.11f, vw * 0.13f, vh * 0.085f)

    // Rugged wheels
    drawClassicWheel(Offset(x + vw * 0.21f, baseY - wheelR * 0.90f), wheelR)
    drawClassicWheel(Offset(x + vw * 0.82f, baseY - wheelR * 0.90f), wheelR)
}

private fun DrawScope.drawClassicMinibus(x: Float, baseY: Float, vw: Float, vh: Float, color: Color) {
    val wheelR = vh * 0.16f
    val bodyBottom = baseY - wheelR * 0.72f
    val busTop = bodyBottom - vh * 0.74f
    val lowerColor = color
    val upperCream = Color(0xFFFFF6E5)

    // Rounded iconic 1970s minibus shell (cream top, rich orange/colored bottom)
    drawRoundRect(upperCream, Offset(x, busTop), Size(vw, vh * 0.74f), CornerRadius(vw * 0.08f, vw * 0.08f))
    drawRoundRect(lowerColor, Offset(x, busTop + vh * 0.36f), Size(vw, vh * 0.38f), CornerRadius(vw * 0.04f, vw * 0.04f))
    drawRoundRect(inkColor, Offset(x, busTop), Size(vw, vh * 0.74f), CornerRadius(vw * 0.08f, vw * 0.08f), style = Stroke(2.4f))

    // Chrome waist trim line
    drawLine(chromeLight, Offset(x + 2f, busTop + vh * 0.36f), Offset(x + vw - 2f, busTop + vh * 0.36f), 4f)

    // Panoramic side windows (4 crisp windows)
    val winTop = busTop + vh * 0.10f
    val winH = vh * 0.22f
    for (i in 0..3) {
        val wx = x + vw * (0.06f + i * 0.225f)
        val ww = vw * (if (i == 3) 0.19f else 0.18f)
        drawRoundRect(glassTint, Offset(wx, winTop), Size(ww, winH), CornerRadius(7f, 7f))
        drawLine(Color.White.copy(alpha = 0.5f), Offset(wx + 4f, winTop + 4f), Offset(wx + ww * 0.35f, winTop + winH - 4f), 2.5f)
    }

    // Classic roof rack with tiny luggage silhouettes
    drawLine(chromeMid, Offset(x + vw * 0.12f, busTop - vh * 0.055f), Offset(x + vw * 0.78f, busTop - vh * 0.055f), 3.5f)
    drawRoundRect(Color(0xFF8D6E63), Offset(x + vw * 0.18f, busTop - vh * 0.13f), Size(vw * 0.17f, vh * 0.11f), CornerRadius(4f, 4f))
    drawRoundRect(Color(0xFF00897B), Offset(x + vw * 0.38f, busTop - vh * 0.11f), Size(vw * 0.14f, vh * 0.09f), CornerRadius(4f, 4f))

    // Front face round headlights & bumper
    drawCircle(chromeLight, vh * 0.068f, Offset(x + vw * 0.96f, busTop + vh * 0.50f))
    drawCircle(Color(0xFFFFF59D), vh * 0.050f, Offset(x + vw * 0.96f, busTop + vh * 0.50f))
    drawRoundRect(chromeLight, Offset(x + vw * 0.93f, bodyBottom - vh * 0.085f), Size(vw * 0.095f, vh * 0.085f), CornerRadius(4f, 4f))
    drawRoundRect(chromeLight, Offset(x - vw * 0.02f, bodyBottom - vh * 0.085f), Size(vw * 0.075f, vh * 0.085f), CornerRadius(4f, 4f))

    drawClassicWheel(Offset(x + vw * 0.22f, baseY - wheelR * 0.88f), wheelR, whitewall = true)
    drawClassicWheel(Offset(x + vw * 0.79f, baseY - wheelR * 0.88f), wheelR, whitewall = true)
}

private fun DrawScope.drawBenzClassic(x: Float, baseY: Float, vw: Float, vh: Float, color: Color) {
    val wheelR = vh * 0.20f
    val bodyBottom = baseY - wheelR * 0.70f
    val bodyH = vh * 0.43f
    val bodyTop = bodyBottom - bodyH

    // Stately vintage sedan cabin
    val cabin = Path().apply {
        moveTo(x + vw * 0.18f, bodyTop + 2f)
        lineTo(x + vw * 0.28f, bodyTop - vh * 0.35f)
        lineTo(x + vw * 0.66f, bodyTop - vh * 0.35f)
        lineTo(x + vw * 0.78f, bodyTop + 2f)
        close()
    }
    drawPath(cabin, color)
    drawPath(cabin, inkColor, style = Stroke(2.2f))

    // Rear and front windows with chrome frame
    drawRoundRect(glassTint, Offset(x + vw * 0.26f, bodyTop - vh * 0.29f), Size(vw * 0.21f, vh * 0.27f), CornerRadius(6f, 6f))
    drawRoundRect(glassTint, Offset(x + vw * 0.50f, bodyTop - vh * 0.29f), Size(vw * 0.22f, vh * 0.27f), CornerRadius(6f, 6f))

    // Long sculpted classic hood & trunk
    drawRoundRect(color, Offset(x, bodyTop), Size(vw, bodyH), CornerRadius(12f, 12f))
    drawRoundRect(inkColor, Offset(x, bodyTop), Size(vw, bodyH), CornerRadius(12f, 12f), style = Stroke(2.2f))
    drawLine(chromeLight, Offset(x + vw * 0.04f, bodyTop + bodyH * 0.48f), Offset(x + vw * 0.96f, bodyTop + bodyH * 0.48f), 3f)

    // Iconic tall vertical chrome grille + star hood ornament
    drawRoundRect(chromeLight, Offset(x + vw * 0.95f, bodyTop - vh * 0.04f), Size(vw * 0.055f, bodyH * 0.85f), CornerRadius(4f, 4f))
    drawLine(Color(0xFF455A64), Offset(x + vw * 0.978f, bodyTop), Offset(x + vw * 0.978f, bodyTop + bodyH * 0.72f), 1.8f)
    // Hood ornament circle
    val starCenter = Offset(x + vw * 0.965f, bodyTop - vh * 0.12f)
    drawLine(chromeLight, Offset(starCenter.x, bodyTop), starCenter, 2.2f)
    drawCircle(chromeLight, vh * 0.055f, starCenter, style = Stroke(2.2f))
    drawLine(chromeLight, Offset(starCenter.x, starCenter.y - vh * 0.05f), starCenter, 1.8f)

    // Twin stacked vintage lamps
    drawCircle(Color(0xFFFFF59D), vh * 0.062f, Offset(x + vw * 0.94f, bodyTop + bodyH * 0.28f))
    drawCircle(Color(0xFFFFB74D), vh * 0.040f, Offset(x + vw * 0.94f, bodyTop + bodyH * 0.62f))
    drawRoundRect(chromeLight, Offset(x - vw * 0.025f, bodyBottom - vh * 0.09f), Size(vw * 0.10f, vh * 0.09f), CornerRadius(5f, 5f))
    drawRoundRect(chromeLight, Offset(x + vw * 0.92f, bodyBottom - vh * 0.09f), Size(vw * 0.105f, vh * 0.09f), CornerRadius(5f, 5f))

    drawClassicWheel(Offset(x + vw * 0.21f, baseY - wheelR * 0.92f), wheelR, whitewall = true)
    drawClassicWheel(Offset(x + vw * 0.79f, baseY - wheelR * 0.92f), wheelR, whitewall = true)
}

private fun DrawScope.drawPrideRetro(x: Float, baseY: Float, vw: Float, vh: Float, color: Color) {
    val wheelR = vh * 0.19f
    val bodyBottom = baseY - wheelR * 0.72f
    val bodyH = vh * 0.42f
    val bodyTop = bodyBottom - bodyH

    // Compact boxy city hatchback/sedan silhouette
    val cabin = Path().apply {
        moveTo(x + vw * 0.08f, bodyTop + 2f)
        lineTo(x + vw * 0.18f, bodyTop - vh * 0.36f)
        lineTo(x + vw * 0.66f, bodyTop - vh * 0.36f)
        lineTo(x + vw * 0.80f, bodyTop + 2f)
        close()
    }
    drawPath(cabin, color)
    drawPath(cabin, inkColor, style = Stroke(2f))
    drawRoundRect(glassTint, Offset(x + vw * 0.19f, bodyTop - vh * 0.30f), Size(vw * 0.23f, vh * 0.26f), CornerRadius(6f, 6f))
    drawRoundRect(glassTint, Offset(x + vw * 0.46f, bodyTop - vh * 0.30f), Size(vw * 0.25f, vh * 0.26f), CornerRadius(6f, 6f))

    drawRoundRect(color, Offset(x, bodyTop), Size(vw, bodyH), CornerRadius(10f, 10f))
    drawRoundRect(inkColor, Offset(x, bodyTop), Size(vw, bodyH), CornerRadius(10f, 10f), style = Stroke(2f))
    // Black plastic bumper trim
    drawRoundRect(Color(0xFF263238), Offset(x - vw * 0.015f, bodyBottom - vh * 0.10f), Size(vw * 0.12f, vh * 0.10f), CornerRadius(4f, 4f))
    drawRoundRect(Color(0xFF263238), Offset(x + vw * 0.89f, bodyBottom - vh * 0.10f), Size(vw * 0.12f, vh * 0.10f), CornerRadius(4f, 4f))
    drawRoundRect(Color(0xFFE53935), Offset(x + vw * 0.01f, bodyTop + bodyH * 0.22f), Size(vw * 0.055f, bodyH * 0.34f), CornerRadius(3f, 3f))
    drawRoundRect(Color(0xFFFFF59D), Offset(x + vw * 0.93f, bodyTop + bodyH * 0.20f), Size(vw * 0.065f, bodyH * 0.32f), CornerRadius(3f, 3f))

    drawClassicWheel(Offset(x + vw * 0.20f, baseY - wheelR * 0.90f), wheelR)
    drawClassicWheel(Offset(x + vw * 0.80f, baseY - wheelR * 0.90f), wheelR)
}

private fun DrawScope.drawMotorcycleClassic(x: Float, baseY: Float, vw: Float, vh: Float, color: Color) {
    val wheelR = vh * 0.25f
    val rearWheel = Offset(x + vw * 0.18f, baseY - wheelR)
    val frontWheel = Offset(x + vw * 0.82f, baseY - wheelR)

    drawClassicWheel(rearWheel, wheelR, spoked = true)
    drawClassicWheel(frontWheel, wheelR, spoked = true)

    // Chrome exhaust pipe
    drawLine(chromeLight, Offset(x + vw * 0.42f, baseY - wheelR * 0.85f), Offset(x + vw * 0.08f, baseY - wheelR * 0.72f), vh * 0.065f, StrokeCap.Round)
    // Engine block
    drawRoundRect(Color(0xFF78909C), Offset(x + vw * 0.36f, baseY - wheelR * 1.38f), Size(vw * 0.24f, wheelR * 0.78f), CornerRadius(8f, 8f))
    // Fork
    drawLine(chromeLight, frontWheel, Offset(x + vw * 0.69f, baseY - vh * 0.78f), vh * 0.045f, StrokeCap.Round)
    // Frame & rear rack
    drawLine(Color(0xFF263238), rearWheel, Offset(x + vw * 0.66f, baseY - vh * 0.56f), vh * 0.04f, StrokeCap.Round)
    // Long padded bench seat
    drawRoundRect(Color(0xFF212121), Offset(x + vw * 0.14f, baseY - vh * 0.64f), Size(vw * 0.36f, vh * 0.13f), CornerRadius(10f, 10f))
    // Teardrop glossy fuel tank
    drawOval(color, Offset(x + vw * 0.46f, baseY - vh * 0.72f), Size(vw * 0.28f, vh * 0.20f))
    drawOval(Color.White.copy(alpha = 0.35f), Offset(x + vw * 0.52f, baseY - vh * 0.69f), Size(vw * 0.14f, vh * 0.06f))
    // Handlebar & round mirror + headlight
    drawLine(chromeLight, Offset(x + vw * 0.66f, baseY - vh * 0.78f), Offset(x + vw * 0.58f, baseY - vh * 0.90f), vh * 0.04f, StrokeCap.Round)
    drawCircle(chromeLight, vh * 0.055f, Offset(x + vw * 0.56f, baseY - vh * 0.96f), style = Stroke(2.5f))
    drawCircle(chromeLight, vh * 0.085f, Offset(x + vw * 0.75f, baseY - vh * 0.74f))
    drawCircle(Color(0xFFFFF59D), vh * 0.062f, Offset(x + vw * 0.77f, baseY - vh * 0.74f))
}

private fun DrawScope.drawVespaScooter(x: Float, baseY: Float, vw: Float, vh: Float, color: Color) {
    val wheelR = vh * 0.20f
    val rear = Offset(x + vw * 0.22f, baseY - wheelR)
    val front = Offset(x + vw * 0.78f, baseY - wheelR)

    drawClassicWheel(rear, wheelR, whitewall = true)
    drawClassicWheel(front, wheelR, whitewall = true)

    // Iconic curved Vespa rear fender & front apron
    val body = Path().apply {
        moveTo(x + vw * 0.08f, baseY - wheelR * 0.9f)
        quadraticTo(x + vw * 0.08f, baseY - vh * 0.62f, x + vw * 0.36f, baseY - vh * 0.56f)
        lineTo(x + vw * 0.58f, baseY - vh * 0.24f)
        quadraticTo(x + vw * 0.70f, baseY - vh * 0.66f, x + vw * 0.76f, baseY - vh * 0.80f)
        lineTo(x + vw * 0.84f, baseY - wheelR * 0.9f)
        lineTo(x + vw * 0.62f, baseY - wheelR * 0.6f)
        lineTo(x + vw * 0.34f, baseY - wheelR * 0.6f)
        close()
    }
    drawPath(body, color)
    drawPath(body, inkColor, style = Stroke(2.2f, join = StrokeJoin.Round))
    // Leather retro seat
    drawRoundRect(Color(0xFF795548), Offset(x + vw * 0.20f, baseY - vh * 0.64f), Size(vw * 0.28f, vh * 0.12f), CornerRadius(12f, 12f))
    // Chrome handle & round lamp
    drawLine(chromeLight, Offset(x + vw * 0.74f, baseY - vh * 0.80f), Offset(x + vw * 0.66f, baseY - vh * 0.92f), 4f, StrokeCap.Round)
    drawCircle(chromeLight, vh * 0.07f, Offset(x + vw * 0.79f, baseY - vh * 0.80f))
    drawCircle(Color(0xFFFFF59D), vh * 0.05f, Offset(x + vw * 0.80f, baseY - vh * 0.80f))
}

private fun DrawScope.drawBicycleRetro(x: Float, baseY: Float, vw: Float, vh: Float, color: Color) {
    val wheelR = vh * 0.27f
    val rear = Offset(x + vw * 0.20f, baseY - wheelR)
    val front = Offset(x + vw * 0.80f, baseY - wheelR)
    val crank = Offset(x + vw * 0.45f, baseY - wheelR * 0.85f)
    val seatTop = Offset(x + vw * 0.35f, baseY - vh * 0.70f)
    val headTop = Offset(x + vw * 0.70f, baseY - vh * 0.72f)

    drawClassicWheel(rear, wheelR, spoked = true)
    drawClassicWheel(front, wheelR, spoked = true)

    val fw = (vh * 0.036f).coerceAtLeast(3f)
    drawLine(color, rear, crank, fw, StrokeCap.Round)
    drawLine(color, rear, seatTop, fw, StrokeCap.Round)
    drawLine(color, crank, seatTop, fw, StrokeCap.Round)
    drawLine(color, seatTop, headTop, fw, StrokeCap.Round)
    drawLine(color, crank, headTop, fw, StrokeCap.Round)
    drawLine(color, headTop, front, fw, StrokeCap.Round)

    // Rear luggage rack
    drawLine(chromeMid, Offset(x + vw * 0.09f, baseY - vh * 0.58f), Offset(x + vw * 0.33f, baseY - vh * 0.58f), 3.5f)
    // Retro saddle & swept handlebar
    drawRoundRect(Color(0xFF5D4037), Offset(seatTop.x - vw * 0.08f, seatTop.y - vh * 0.08f), Size(vw * 0.16f, vh * 0.075f), CornerRadius(10f, 10f))
    drawLine(chromeLight, headTop, Offset(headTop.x - vw * 0.06f, headTop.y - vh * 0.14f), 4f, StrokeCap.Round)
    // Front wicker basket
    drawRoundRect(Color(0xFFD7A86E), Offset(headTop.x + vw * 0.04f, headTop.y - vh * 0.09f), Size(vw * 0.16f, vh * 0.22f), CornerRadius(5f, 5f))
    drawLine(Color(0xFFA16B3A), Offset(headTop.x + vw * 0.04f, headTop.y), Offset(headTop.x + vw * 0.20f, headTop.y), 2f)
    drawLine(Color(0xFFA16B3A), Offset(headTop.x + vw * 0.04f, headTop.y + vh * 0.07f), Offset(headTop.x + vw * 0.20f, headTop.y + vh * 0.07f), 2f)
}
