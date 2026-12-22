package com.example.avatar

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

private val detailInk = Color(0xFF231F20).copy(alpha = 0.34f)

internal fun DrawScope.drawHandProp(prop: HandPropStyle, hand: Offset, armW: Float) {
    val u = armW.coerceAtLeast(6f)
    when (prop) {
        HandPropStyle.NONE -> Unit
        HandPropStyle.COFFEE -> {
            drawRoundRect(Color.White, Offset(hand.x - u * 0.7f, hand.y - u * 1.2f), Size(u * 1.4f, u * 1.55f), CornerRadius(6f, 6f))
            drawRoundRect(detailInk, Offset(hand.x - u * 0.7f, hand.y - u * 1.2f), Size(u * 1.4f, u * 1.55f), CornerRadius(6f, 6f), style = Stroke(1.8f))
            drawRect(Color(0xFF5D4037), Offset(hand.x - u * 0.55f, hand.y - u * 1.0f), Size(u * 1.1f, u * 0.4f))
        }
        HandPropStyle.TEA_GLASS -> {
            // Iconic hourglass Persian tea glass (Estekan) + saucer + golden tea
            drawOval(Color.White, Offset(hand.x - u * 1.05f, hand.y + u * 0.15f), Size(u * 2.1f, u * 0.55f))
            drawOval(Color(0xFFE53935).copy(alpha = 0.7f), Offset(hand.x - u * 0.85f, hand.y + u * 0.23f), Size(u * 1.7f, u * 0.35f), style = Stroke(1.8f))
            val glass = Path().apply {
                moveTo(hand.x - u * 0.58f, hand.y - u * 1.55f)
                quadraticTo(hand.x - u * 0.28f, hand.y - u * 0.65f, hand.x - u * 0.60f, hand.y + u * 0.25f)
                lineTo(hand.x + u * 0.60f, hand.y + u * 0.25f)
                quadraticTo(hand.x + u * 0.28f, hand.y - u * 0.65f, hand.x + u * 0.58f, hand.y - u * 1.55f)
                close()
            }
            drawPath(glass, Color(0xFFB71C1C).copy(alpha = 0.88f))
            drawPath(glass, Color.White.copy(alpha = 0.78f), style = Stroke(2.2f))
            drawLine(Color.White.copy(alpha = 0.55f), Offset(hand.x - u * 0.32f, hand.y - u * 1.3f), Offset(hand.x - u * 0.24f, hand.y - u * 0.35f), 2.5f)
            // Soft steam curl
            drawLine(Color.White.copy(alpha = 0.65f), Offset(hand.x, hand.y - u * 1.7f), Offset(hand.x + u * 0.18f, hand.y - u * 2.3f), 2.2f, StrokeCap.Round)
        }
        HandPropStyle.SAMOVAR_POT -> {
            // Shiny golden samovar miniature
            drawOval(Color(0xFFFFCA28), Offset(hand.x - u * 0.9f, hand.y - u * 1.9f), Size(u * 1.8f, u * 2.0f))
            drawOval(Color(0xFFFFF59D).copy(alpha = 0.6f), Offset(hand.x - u * 0.5f, hand.y - u * 1.6f), Size(u * 0.55f, u * 1.2f))
            drawRoundRect(Color(0xFFFFB300), Offset(hand.x - u * 0.55f, hand.y - u * 2.35f), Size(u * 1.1f, u * 0.55f), CornerRadius(5f, 5f))
            drawRoundRect(Color(0xFFE65100), Offset(hand.x - u * 0.45f, hand.y + u * 0.02f), Size(u * 0.9f, u * 0.45f), CornerRadius(4f, 4f))
            drawLine(Color(0xFF5D4037), Offset(hand.x + u * 0.85f, hand.y - u * 0.8f), Offset(hand.x + u * 1.3f, hand.y - u * 0.6f), 4f, StrokeCap.Round)
        }
        HandPropStyle.TAR_SETAR -> {
            // Classic figure-eight body lute (Tar/Setar)
            drawOval(Color(0xFFBC8A5F), Offset(hand.x - u * 0.95f, hand.y - u * 0.95f), Size(u * 1.9f, u * 1.55f))
            drawOval(Color(0xFF8D5524), Offset(hand.x - u * 0.72f, hand.y - u * 1.70f), Size(u * 1.44f, u * 1.05f))
            drawRect(Color(0xFF5D4037), Offset(hand.x - u * 0.22f, hand.y - u * 4.2f), Size(u * 0.44f, u * 2.8f))
            drawLine(Color(0xFFFFF8E1), Offset(hand.x - u * 0.06f, hand.y - u * 4.1f), Offset(hand.x - u * 0.06f, hand.y + u * 0.2f), 1.4f)
            drawLine(Color(0xFFFFF8E1), Offset(hand.x + u * 0.08f, hand.y - u * 4.1f), Offset(hand.x + u * 0.08f, hand.y + u * 0.2f), 1.4f)
            drawCircle(Color(0xFF3E2723), u * 0.14f, Offset(hand.x - u * 0.36f, hand.y - u * 3.85f))
            drawCircle(Color(0xFF3E2723), u * 0.14f, Offset(hand.x + u * 0.36f, hand.y - u * 3.85f))
        }
        HandPropStyle.BOOMBOX -> {
            // Retro silver cassette boombox
            drawRoundRect(Color(0xFF78909C), Offset(hand.x - u * 1.45f, hand.y - u * 1.5f), Size(u * 2.9f, u * 1.85f), CornerRadius(8f, 8f))
            drawRoundRect(detailInk, Offset(hand.x - u * 1.45f, hand.y - u * 1.5f), Size(u * 2.9f, u * 1.85f), CornerRadius(8f, 8f), style = Stroke(2f))
            drawLine(Color(0xFF37474F), Offset(hand.x - u * 0.9f, hand.y - u * 1.9f), Offset(hand.x + u * 0.9f, hand.y - u * 1.9f), 4f, StrokeCap.Round)
            drawCircle(Color(0xFF263238), u * 0.56f, Offset(hand.x - u * 0.78f, hand.y - u * 0.55f))
            drawCircle(Color(0xFF263238), u * 0.56f, Offset(hand.x + u * 0.78f, hand.y - u * 0.55f))
            drawRect(Color(0xFFFFD54F), Offset(hand.x - u * 0.26f, hand.y - u * 0.95f), Size(u * 0.52f, u * 0.42f))
        }
        HandPropStyle.SUNFLOWER_SEEDS -> {
            // Classic striped paper cone of roasted seeds
            val cone = Path().apply {
                moveTo(hand.x, hand.y + u * 0.65f)
                lineTo(hand.x - u * 0.85f, hand.y - u * 1.4f)
                lineTo(hand.x + u * 0.85f, hand.y - u * 1.4f)
                close()
            }
            drawPath(cone, Color(0xFFF5ECE0))
            drawPath(cone, detailInk, style = Stroke(1.8f))
            drawOval(Color(0xFF3E2723), Offset(hand.x - u * 0.7f, hand.y - u * 1.65f), Size(u * 1.4f, u * 0.55f))
            listOf(-0.35f, 0f, 0.3f).forEach { ox ->
                drawCircle(Color.White.copy(alpha = 0.7f), u * 0.14f, Offset(hand.x + ox * u, hand.y - u * 1.42f))
            }
        }
        HandPropStyle.ICE_CREAM_CONE -> {
            // Traditional golden saffron ice cream cone
            val cone = Path().apply {
                moveTo(hand.x, hand.y + u * 0.7f)
                lineTo(hand.x - u * 0.68f, hand.y - u * 0.9f)
                lineTo(hand.x + u * 0.68f, hand.y - u * 0.9f)
                close()
            }
            drawPath(cone, Color(0xFFD4A373))
            drawCircle(Color(0xFFFFCA28), u * 0.72f, Offset(hand.x, hand.y - u * 1.35f))
            drawCircle(Color(0xFF81C784), u * 0.20f, Offset(hand.x - u * 0.25f, hand.y - u * 1.5f))
            drawCircle(Color(0xFFF48FB1), u * 0.18f, Offset(hand.x + u * 0.28f, hand.y - u * 1.3f))
        }
        HandPropStyle.BACKGAMMON -> {
            // Classic walnut wooden backgammon board case
            drawRoundRect(Color(0xFF5D4037), Offset(hand.x - u * 1.15f, hand.y - u * 1.7f), Size(u * 2.3f, u * 2.0f), CornerRadius(6f, 6f))
            drawRoundRect(Color(0xFFD7A86E), Offset(hand.x - u * 0.95f, hand.y - u * 1.5f), Size(u * 1.9f, u * 1.6f), CornerRadius(4f, 4f), style = Stroke(2.2f))
            drawLine(Color(0xFFFFD54F), Offset(hand.x - u * 0.95f, hand.y - u * 0.7f), Offset(hand.x + u * 0.95f, hand.y - u * 0.7f), 2f)
            drawCircle(Color.White, u * 0.22f, Offset(hand.x - u * 0.35f, hand.y - u * 1.1f))
            drawCircle(Color(0xFF212121), u * 0.22f, Offset(hand.x + u * 0.35f, hand.y - u * 0.3f))
        }
        HandPropStyle.BOUQUET -> {
            // Cheerful rose bouquet wrapped in pastel paper
            val wrap = Path().apply {
                moveTo(hand.x, hand.y + u * 0.7f)
                lineTo(hand.x - u * 0.95f, hand.y - u * 1.25f)
                lineTo(hand.x + u * 0.95f, hand.y - u * 1.25f)
                close()
            }
            drawPath(wrap, Color(0xFFFFE0B2))
            drawCircle(Color(0xFF43A047), u * 0.65f, Offset(hand.x, hand.y - u * 1.35f))
            listOf(-0.42f to -1.55f to Color(0xFFE91E63), 0.42f to -1.5f to Color(0xFFFF4081), 0f to -1.9f to Color(0xFFFFCA28)).forEach { (pt, col) ->
                drawCircle(col, u * 0.42f, Offset(hand.x + pt.first * u, hand.y + pt.second * u))
            }
        }
        HandPropStyle.CAMERA_RETRO -> {
            drawRoundRect(Color(0xFF37474F), Offset(hand.x - u * 1.1f, hand.y - u * 1.2f), Size(u * 2.2f, u * 1.4f), CornerRadius(6f, 6f))
            drawRect(Color(0xFFCFD8DC), Offset(hand.x - u * 1.1f, hand.y - u * 1.2f), Size(u * 2.2f, u * 0.42f))
            drawCircle(Color(0xFF263238), u * 0.50f, Offset(hand.x, hand.y - u * 0.45f))
            drawCircle(Color(0xFF81D4FA), u * 0.30f, Offset(hand.x, hand.y - u * 0.45f))
            drawCircle(Color(0xFFE53935), u * 0.14f, Offset(hand.x + u * 0.72f, hand.y - u * 0.98f))
        }
        HandPropStyle.NOTEBOOK_PEN -> {
            drawRoundRect(Color(0xFF26A69A), Offset(hand.x - u * 0.85f, hand.y - u * 1.75f), Size(u * 1.7f, u * 2.1f), CornerRadius(5f, 5f))
            drawRect(Color.White, Offset(hand.x - u * 0.55f, hand.y - u * 1.45f), Size(u * 1.1f, u * 0.65f))
            drawLine(Color(0xFFFFCA28), Offset(hand.x + u * 0.95f, hand.y - u * 2.1f), Offset(hand.x + u * 0.55f, hand.y + u * 0.1f), 4f, StrokeCap.Round)
        }
        HandPropStyle.PIZZA -> {
            val p = Path().apply {
                moveTo(hand.x, hand.y - u * 2.2f)
                lineTo(hand.x + u * 1.4f, hand.y + u * 0.4f)
                lineTo(hand.x - u * 1.2f, hand.y + u * 0.2f)
                close()
            }
            drawPath(p, Color(0xFFFFD54F))
            drawCircle(Color(0xFFD32F2F), u * 0.28f, Offset(hand.x, hand.y - u * 0.7f))
            drawCircle(Color(0xFFD32F2F), u * 0.24f, Offset(hand.x + u * 0.4f, hand.y - u * 0.1f))
        }
        HandPropStyle.CHICKEN -> {
            drawOval(Color(0xFFFFEB3B), Offset(hand.x - u * 0.6f, hand.y - u * 2.6f), Size(u * 1.3f, u * 2.4f))
            drawCircle(Color(0xFFE53935), u * 0.35f, Offset(hand.x + u * 0.1f, hand.y - u * 2.7f))
        }
        HandPropStyle.GUITAR -> {
            drawOval(Color(0xFFE53935), Offset(hand.x - u * 1.1f, hand.y - u * 1.3f), Size(u * 2.2f, u * 1.8f))
            drawRect(Color(0xFF3E2723), Offset(hand.x - u * 0.25f, hand.y - u * 3.6f), Size(u * 0.5f, u * 2.6f))
        }
        HandPropStyle.WAND -> {
            drawLine(Color(0xFF5D4037), Offset(hand.x, hand.y), Offset(hand.x + u * 1.8f, hand.y - u * 2.4f), strokeWidth = 5f)
            drawCircle(Color(0xFFFFEB3B), u * 0.55f, Offset(hand.x + u * 1.9f, hand.y - u * 2.5f))
        }
        HandPropStyle.DUMBBELL -> {
            drawLine(Color(0xFF90A4AE), Offset(hand.x - u * 1.4f, hand.y), Offset(hand.x + u * 1.4f, hand.y), strokeWidth = 6f)
            drawCircle(Color(0xFF37474F), u * 0.65f, Offset(hand.x - u * 1.4f, hand.y))
            drawCircle(Color(0xFF37474F), u * 0.65f, Offset(hand.x + u * 1.4f, hand.y))
        }
        HandPropStyle.PHONE -> {
            drawRoundRect(Color(0xFF263238), Offset(hand.x - u * 0.5f, hand.y - u * 1.7f), Size(u * 1.1f, u * 1.8f), CornerRadius(6f, 6f))
            drawRoundRect(Color(0xFFFCB8DD), Offset(hand.x - u * 0.35f, hand.y - u * 1.5f), Size(u * 0.8f, u * 1.4f), CornerRadius(4f, 4f))
        }
    }
}

internal fun DrawScope.drawBackHair(style: HairStyle, hairColor: Color, cx: Float, cy: Float, headW: Float, headH: Float) {
    when (style) {
        HairStyle.AFRO, HairStyle.DISCO_AFRO -> {
            val r = if (style == HairStyle.DISCO_AFRO) headW * 0.94f else headW * 0.84f
            drawCircle(hairColor, radius = r, center = Offset(cx, cy - headH * 0.14f))
            drawCircle(Color.White.copy(alpha = 0.12f), radius = r * 0.35f, center = Offset(cx - r * 0.28f, cy - headH * 0.38f))
        }
        HairStyle.LONG, HairStyle.LAYERED_LONG -> {
            drawRoundRect(
                color = hairColor,
                topLeft = Offset(cx - headW * 0.65f, cy - headH * 0.44f),
                size = Size(headW * 1.30f, headH * 1.32f),
                cornerRadius = CornerRadius(headW * 0.45f, headW * 0.45f)
            )
            if (style == HairStyle.LAYERED_LONG) {
                drawRoundRect(hairColor, Offset(cx - headW * 0.72f, cy + headH * 0.08f), Size(headW * 1.44f, headH * 0.56f), CornerRadius(headW * 0.3f, headW * 0.3f))
            }
        }
        HairStyle.CURLY_WAVY -> {
            listOf(-0.56f to -0.05f, 0.56f to -0.05f, -0.58f to 0.24f, 0.58f to 0.24f, -0.48f to 0.52f, 0.48f to 0.52f).forEach { (ox, oy) ->
                drawCircle(hairColor, headW * 0.24f, Offset(cx + ox * headW, cy + oy * headH))
            }
            drawRoundRect(hairColor, Offset(cx - headW * 0.58f, cy - headH * 0.44f), Size(headW * 1.16f, headH * 1.0f), CornerRadius(headW * 0.4f, headW * 0.4f))
        }
        HairStyle.HIGH_BUN -> {
            drawCircle(hairColor, radius = headW * 0.32f, center = Offset(cx, cy - headH * 0.68f))
            drawCircle(Color.White.copy(alpha = 0.16f), radius = headW * 0.12f, center = Offset(cx - headW * 0.09f, cy - headH * 0.76f))
        }
        HairStyle.PONYTAIL -> {
            val tail = Path().apply {
                moveTo(cx + headW * 0.36f, cy - headH * 0.42f)
                quadraticTo(cx + headW * 0.88f, cy - headH * 0.22f, cx + headW * 0.72f, cy + headH * 0.48f)
                quadraticTo(cx + headW * 0.46f, cy + headH * 0.18f, cx + headW * 0.36f, cy - headH * 0.20f)
                close()
            }
            drawPath(tail, hairColor)
        }
        HairStyle.BRAIDS -> {
            for (side in listOf(-1f, 1f)) {
                for (i in 0..3) {
                    val bx = cx + side * headW * 0.54f
                    val by = cy + headH * (0.08f + i * 0.22f)
                    drawCircle(hairColor, headW * 0.15f, Offset(bx, by))
                }
                // Cute colored hair ribbon at tip
                drawCircle(Color(0xFFFF4081), headW * 0.09f, Offset(cx + side * headW * 0.54f, cy + headH * 0.90f))
            }
        }
        HairStyle.PIGTAILS -> {
            drawCircle(hairColor, radius = headW * 0.28f, center = Offset(cx - headW * 0.66f, cy - headH * 0.10f))
            drawCircle(hairColor, radius = headW * 0.28f, center = Offset(cx + headW * 0.66f, cy - headH * 0.10f))
        }
        HairStyle.MULLET, HairStyle.SHAGGY_70S -> {
            drawRoundRect(
                color = hairColor,
                topLeft = Offset(cx - headW * 0.60f, cy + headH * 0.02f),
                size = Size(headW * 1.20f, headH * 0.68f),
                cornerRadius = CornerRadius(18f, 18f)
            )
        }
        else -> Unit
    }
}

internal fun DrawScope.drawFrontHair(style: HairStyle, color: Color, cx: Float, cy: Float, headW: Float, headH: Float) {
    when (style) {
        HairStyle.BALD -> {
            drawOval(Color.White.copy(alpha = 0.45f), Offset(cx - headW * 0.22f, cy - headH * 0.42f), Size(headW * 0.20f, headH * 0.08f))
        }
        HairStyle.SPIKY -> {
            val p = Path().apply {
                moveTo(cx - headW * 0.46f, cy - headH * 0.25f)
                lineTo(cx - headW * 0.32f, cy - headH * 0.65f)
                lineTo(cx - headW * 0.10f, cy - headH * 0.48f)
                lineTo(cx + headW * 0.05f, cy - headH * 0.72f)
                lineTo(cx + headW * 0.22f, cy - headH * 0.48f)
                lineTo(cx + headW * 0.44f, cy - headH * 0.60f)
                lineTo(cx + headW * 0.46f, cy - headH * 0.25f)
                close()
            }
            drawPath(p, color)
        }
        HairStyle.MOHAWK -> {
            drawRoundRect(color, Offset(cx - headW * 0.13f, cy - headH * 0.78f), Size(headW * 0.26f, headH * 0.45f), CornerRadius(14f, 14f))
        }
        HairStyle.POMPADOUR -> {
            drawOval(color, Offset(cx - headW * 0.44f, cy - headH * 0.68f), Size(headW * 0.98f, headH * 0.44f))
            drawArc(Color.White.copy(alpha = 0.20f), 200f, 95f, false, Offset(cx - headW * 0.32f, cy - headH * 0.60f), Size(headW * 0.66f, headH * 0.22f), style = Stroke(3.5f, cap = StrokeCap.Round))
        }
        HairStyle.CLASSIC_PART -> {
            drawArc(color, 180f, 180f, true, Offset(cx - headW * 0.52f, cy - headH * 0.56f), Size(headW * 1.04f, headH * 0.54f))
            drawLine(Color.White.copy(alpha = 0.25f), Offset(cx - headW * 0.16f, cy - headH * 0.46f), Offset(cx - headW * 0.08f, cy - headH * 0.30f), 2.5f)
        }
        HairStyle.SIDE_SWEEP -> {
            drawArc(color, 180f, 180f, true, Offset(cx - headW * 0.54f, cy - headH * 0.56f), Size(headW * 1.08f, headH * 0.52f))
            val sweep = Path().apply {
                moveTo(cx - headW * 0.48f, cy - headH * 0.36f)
                quadraticTo(cx + headW * 0.10f, cy - headH * 0.12f, cx + headW * 0.48f, cy - headH * 0.30f)
                lineTo(cx + headW * 0.44f, cy - headH * 0.46f)
                close()
            }
            drawPath(sweep, color)
        }
        HairStyle.CURLY_BANGS -> {
            drawArc(color, 180f, 180f, true, Offset(cx - headW * 0.52f, cy - headH * 0.56f), Size(headW * 1.04f, headH * 0.48f))
            listOf(-0.34f, -0.14f, 0.06f, 0.26f, 0.40f).forEach { ox ->
                drawCircle(color, headW * 0.12f, Offset(cx + ox * headW, cy - headH * 0.31f))
            }
        }
        HairStyle.BOB, HairStyle.LONG, HairStyle.LAYERED_LONG, HairStyle.PIGTAILS,
        HairStyle.MULLET, HairStyle.CURLY_WAVY, HairStyle.HIGH_BUN, HairStyle.BRAIDS,
        HairStyle.PONYTAIL, HairStyle.SHAGGY_70S -> {
            drawArc(color, 180f, 180f, true, Offset(cx - headW * 0.52f, cy - headH * 0.56f), Size(headW * 1.04f, headH * 0.54f))
            drawArc(Color.White.copy(alpha = 0.16f), 205f, 70f, false, Offset(cx - headW * 0.38f, cy - headH * 0.50f), Size(headW * 0.76f, headH * 0.30f), style = Stroke(3.2f, cap = StrokeCap.Round))
        }
        HairStyle.AFRO, HairStyle.DISCO_AFRO -> Unit
    }
}

internal fun DrawScope.drawFacialHair(style: FacialHairStyle, color: Color, cx: Float, cy: Float, headW: Float, headH: Float) {
    when (style) {
        FacialHairStyle.NONE -> Unit
        FacialHairStyle.HANDLEBAR -> {
            drawOval(color, Offset(cx - headW * 0.28f, cy + headH * 0.12f), Size(headW * 0.28f, headH * 0.09f))
            drawOval(color, Offset(cx, cy + headH * 0.12f), Size(headW * 0.28f, headH * 0.09f))
        }
        FacialHairStyle.CHAHO_CURL -> {
            // Iconic grand curled handlebar mustache with dramatic upturned tips
            val path = Path().apply {
                moveTo(cx, cy + headH * 0.13f)
                quadraticTo(cx - headW * 0.22f, cy + headH * 0.08f, cx - headW * 0.36f, cy + headH * 0.20f)
                quadraticTo(cx - headW * 0.44f, cy + headH * 0.18f, cx - headW * 0.40f, cy + headH * 0.08f)
                quadraticTo(cx - headW * 0.22f, cy + headH * 0.25f, cx, cy + headH * 0.19f)
                quadraticTo(cx + headW * 0.22f, cy + headH * 0.25f, cx + headW * 0.40f, cy + headH * 0.08f)
                quadraticTo(cx + headW * 0.44f, cy + headH * 0.18f, cx + headW * 0.36f, cy + headH * 0.20f)
                quadraticTo(cx + headW * 0.22f, cy + headH * 0.08f, cx, cy + headH * 0.13f)
                close()
            }
            drawPath(path, color)
        }
        FacialHairStyle.GHABLI_THICK -> {
            // Bold, lovable thick hero mustache (Pahlevan style)
            drawRoundRect(color, Offset(cx - headW * 0.32f, cy + headH * 0.10f), Size(headW * 0.64f, headH * 0.13f), CornerRadius(14f, 14f))
            drawArc(Color.White.copy(alpha = 0.14f), 200f, 140f, false, Offset(cx - headW * 0.26f, cy + headH * 0.12f), Size(headW * 0.52f, headH * 0.08f), style = Stroke(2.2f))
        }
        FacialHairStyle.TEHRAN_HANDLEBAR -> {
            // Classic long downward-drooping mustache framing the smile
            val left = Path().apply {
                moveTo(cx, cy + headH * 0.11f)
                quadraticTo(cx - headW * 0.26f, cy + headH * 0.10f, cx - headW * 0.34f, cy + headH * 0.36f)
                lineTo(cx - headW * 0.22f, cy + headH * 0.38f)
                quadraticTo(cx - headW * 0.16f, cy + headH * 0.20f, cx, cy + headH * 0.18f)
                close()
            }
            val right = Path().apply {
                moveTo(cx, cy + headH * 0.11f)
                quadraticTo(cx + headW * 0.26f, cy + headH * 0.10f, cx + headW * 0.34f, cy + headH * 0.36f)
                lineTo(cx + headW * 0.22f, cy + headH * 0.38f)
                quadraticTo(cx + headW * 0.16f, cy + headH * 0.20f, cx, cy + headH * 0.18f)
                close()
            }
            drawPath(left, color)
            drawPath(right, color)
        }
        FacialHairStyle.PENCIL_CLASSIC -> {
            // Vintage thin cinema-actor mustache
            drawLine(color, Offset(cx - headW * 0.24f, cy + headH * 0.16f), Offset(cx - headW * 0.03f, cy + headH * 0.13f), headH * 0.036f, StrokeCap.Round)
            drawLine(color, Offset(cx + headW * 0.03f, cy + headH * 0.13f), Offset(cx + headW * 0.24f, cy + headH * 0.16f), headH * 0.036f, StrokeCap.Round)
        }
        FacialHairStyle.SHERVIN_FANCY -> {
            // Classic chevron mustache
            val p = Path().apply {
                moveTo(cx, cy + headH * 0.10f)
                lineTo(cx + headW * 0.28f, cy + headH * 0.21f)
                lineTo(cx + headW * 0.20f, cy + headH * 0.23f)
                lineTo(cx, cy + headH * 0.16f)
                lineTo(cx - headW * 0.20f, cy + headH * 0.23f)
                lineTo(cx - headW * 0.28f, cy + headH * 0.21f)
                close()
            }
            drawPath(p, color)
        }
        FacialHairStyle.DAEI_BUSHY -> {
            // Huge funny bushy uncle mustache
            listOf(-0.22f, -0.10f, 0.0f, 0.10f, 0.22f).forEach { ox ->
                drawCircle(color, headW * 0.115f, Offset(cx + ox * headW, cy + headH * 0.15f))
            }
        }
        FacialHairStyle.BABA_BEARD -> {
            // Full warm grandpa beard
            drawArc(color, 0f, 180f, true, Offset(cx - headW * 0.44f, cy + headH * 0.06f), Size(headW * 0.88f, headH * 0.56f))
            drawRoundRect(color, Offset(cx - headW * 0.28f, cy + headH * 0.11f), Size(headW * 0.56f, headH * 0.10f), CornerRadius(10f, 10f))
        }
        FacialHairStyle.CHOP_SIDEBURNS -> {
            // Wide retro 1970s sideburns!
            drawRoundRect(color, Offset(cx - headW * 0.49f, cy - headH * 0.08f), Size(headW * 0.16f, headH * 0.36f), CornerRadius(8f, 8f))
            drawRoundRect(color, Offset(cx + headW * 0.33f, cy - headH * 0.08f), Size(headW * 0.16f, headH * 0.36f), CornerRadius(8f, 8f))
        }
        FacialHairStyle.WIZARD_BEARD -> {
            val p = Path().apply {
                moveTo(cx - headW * 0.40f, cy + headH * 0.12f)
                lineTo(cx + headW * 0.40f, cy + headH * 0.12f)
                lineTo(cx, cy + headH * 0.92f)
                close()
            }
            drawPath(p, color)
        }
        FacialHairStyle.GOATEE -> {
            drawOval(color, Offset(cx - headW * 0.16f, cy + headH * 0.28f), Size(headW * 0.32f, headH * 0.22f))
        }
        FacialHairStyle.STUBBLE -> {
            drawArc(color.copy(alpha = 0.28f), 10f, 160f, true, Offset(cx - headW * 0.42f, cy + headH * 0.08f), Size(headW * 0.84f, headH * 0.40f))
        }
    }
}

internal fun DrawScope.drawEyewear(style: EyewearStyle, cx: Float, ey: Float, headW: Float, headH: Float) {
    val sep = headW * 0.21f
    val lw = headW * 0.28f
    val lh = headH * 0.16f
    when (style) {
        EyewearStyle.NONE -> Unit
        EyewearStyle.THUG_SHADES -> {
            drawRect(Color(0xFF111111), Offset(cx - sep - lw * 0.55f, ey - lh * 0.5f), Size(lw * 1.1f, lh))
            drawRect(Color(0xFF111111), Offset(cx + sep - lw * 0.55f, ey - lh * 0.5f), Size(lw * 1.1f, lh))
            drawRect(Color(0xFF111111), Offset(cx - sep, ey - lh * 0.5f), Size(sep * 2f, lh * 0.35f))
            drawLine(Color.White, Offset(cx - sep - lw * 0.2f, ey - lh * 0.2f), Offset(cx - sep + lw * 0.1f, ey + lh * 0.2f), 2.5f)
            drawLine(Color.White, Offset(cx + sep - lw * 0.2f, ey - lh * 0.2f), Offset(cx + sep + lw * 0.1f, ey + lh * 0.2f), 2.5f)
        }
        EyewearStyle.AVIATOR_CLASSIC -> {
            // Iconic gold-rimmed teardrop aviator shades
            for (side in listOf(-1f, 1f)) {
                val lx = cx + side * sep
                drawOval(Color(0xFF263238).copy(alpha = 0.82f), Offset(lx - lw * 0.56f, ey - lh * 0.48f), Size(lw * 1.12f, lh * 1.25f))
                drawOval(Color(0xFFFFD54F), Offset(lx - lw * 0.56f, ey - lh * 0.48f), Size(lw * 1.12f, lh * 1.25f), style = Stroke(3.0f))
                drawLine(Color.White.copy(alpha = 0.45f), Offset(lx - lw * 0.25f, ey - lh * 0.2f), Offset(lx + lw * 0.12f, ey + lh * 0.32f), 2.2f)
            }
            drawLine(Color(0xFFFFD54F), Offset(cx - sep + lw * 0.3f, ey - lh * 0.40f), Offset(cx + sep - lw * 0.3f, ey - lh * 0.40f), 2.8f)
        }
        EyewearStyle.CAT_EYE_RETRO -> {
            for (side in listOf(-1f, 1f)) {
                val lx = cx + side * sep
                drawOval(Color(0xFF880E4F).copy(alpha = 0.82f), Offset(lx - lw * 0.54f, ey - lh * 0.48f), Size(lw * 1.08f, lh * 0.96f))
                val wing = Path().apply {
                    moveTo(lx + side * lw * 0.30f, ey - lh * 0.35f)
                    lineTo(lx + side * lw * 0.78f, ey - lh * 0.68f)
                    lineTo(lx + side * lw * 0.48f, ey - lh * 0.05f)
                    close()
                }
                drawPath(wing, Color(0xFFE91E63))
            }
            drawLine(Color(0xFFE91E63), Offset(cx - sep + lw * 0.4f, ey - lh * 0.15f), Offset(cx + sep - lw * 0.4f, ey - lh * 0.15f), 3f)
        }
        EyewearStyle.OVERSIZED_GLAM -> {
            for (side in listOf(-1f, 1f)) {
                val lx = cx + side * sep
                drawRoundRect(Color(0xFF3E2723).copy(alpha = 0.80f), Offset(lx - lw * 0.65f, ey - lh * 0.62f), Size(lw * 1.30f, lh * 1.36f), CornerRadius(14f, 14f))
                drawRoundRect(Color(0xFFFFAB91), Offset(lx - lw * 0.65f, ey - lh * 0.62f), Size(lw * 1.30f, lh * 1.36f), CornerRadius(14f, 14f), style = Stroke(3.0f))
            }
        }
        EyewearStyle.HALF_RIM_PROF -> {
            val r = headW * 0.15f
            drawArc(Color(0xFF3E2723), 180f, 180f, false, Offset(cx - sep - r, ey - r), Size(r * 2, r * 2), style = Stroke(4.5f))
            drawArc(Color(0xFF3E2723), 180f, 180f, false, Offset(cx + sep - r, ey - r), Size(r * 2, r * 2), style = Stroke(4.5f))
            drawCircle(Color(0xFF8D6E63), r, Offset(cx - sep, ey), style = Stroke(1.6f))
            drawCircle(Color(0xFF8D6E63), r, Offset(cx + sep, ey), style = Stroke(1.6f))
            drawLine(Color(0xFF3E2723), Offset(cx - sep + r, ey - r * 0.2f), Offset(cx + sep - r, ey - r * 0.2f), 2.8f)
        }
        EyewearStyle.SHUTTER_SHADES -> {
            drawRoundRect(Color(0xFFE040FB), Offset(cx - headW * 0.44f, ey - lh * 0.50f), Size(headW * 0.88f, lh), CornerRadius(10f, 10f))
            for (i in 0..2) {
                val ly = ey - lh * 0.30f + i * lh * 0.28f
                drawLine(Color.White, Offset(cx - headW * 0.40f, ly), Offset(cx + headW * 0.40f, ly), 2.4f)
            }
        }
        EyewearStyle.ROUND_GLASSES -> {
            val r = headW * 0.15f
            drawCircle(Color(0xFF212121), r, Offset(cx - sep, ey), style = Stroke(3.5f))
            drawCircle(Color(0xFF212121), r, Offset(cx + sep, ey), style = Stroke(3.5f))
            drawLine(Color(0xFF212121), Offset(cx - sep + r, ey), Offset(cx + sep - r, ey), 3f)
        }
        EyewearStyle.HEART_SHADES -> {
            val r = headW * 0.15f
            drawCircle(Color(0xFFE91E63), r, Offset(cx - sep, ey))
            drawCircle(Color(0xFFE91E63), r, Offset(cx + sep, ey))
            drawLine(Color(0xFFE91E63), Offset(cx - sep, ey), Offset(cx + sep, ey), 3.5f)
        }
        EyewearStyle.MONOCLE -> {
            val r = headW * 0.16f
            drawCircle(Color(0xFFFFD54F), r, Offset(cx + sep, ey), style = Stroke(3.5f))
            drawLine(Color(0xFFFFD54F), Offset(cx + sep + r, ey), Offset(cx + sep + r, ey + headH * 0.35f), 2.5f)
        }
        EyewearStyle.VR_HEADSET -> {
            drawRoundRect(Color(0xFF263238), Offset(cx - headW * 0.46f, ey - lh * 0.65f), Size(headW * 0.92f, lh * 1.4f), CornerRadius(12f, 12f))
            drawRoundRect(Color(0xFF00E5FF).copy(alpha = 0.7f), Offset(cx - headW * 0.36f, ey - lh * 0.35f), Size(headW * 0.72f, lh * 0.75f), CornerRadius(8f, 8f))
        }
        EyewearStyle.GLASSES_3D -> {
            drawRect(Color.White, Offset(cx - headW * 0.42f, ey - lh * 0.55f), Size(headW * 0.84f, lh * 1.1f), style = Stroke(3f))
            drawRect(Color(0xFFE53935).copy(alpha = 0.75f), Offset(cx - sep - lw * 0.45f, ey - lh * 0.45f), Size(lw * 0.9f, lh * 0.9f))
            drawRect(Color(0xFF29B6F6).copy(alpha = 0.75f), Offset(cx + sep - lw * 0.45f, ey - lh * 0.45f), Size(lw * 0.9f, lh * 0.9f))
        }
    }
}

internal fun DrawScope.drawHat(style: HatStyle, accent: Color, cx: Float, hy: Float, headW: Float, headH: Float) {
    when (style) {
        HatStyle.NONE -> Unit
        HatStyle.SHAWL_COLORFUL -> {
            // Loose stylish colorful shawl draped smoothly over crown and shoulders
            val drape = Path().apply {
                moveTo(cx - headW * 0.56f, hy + headH * 0.24f)
                quadraticTo(cx, hy - headH * 0.24f, cx + headW * 0.56f, hy + headH * 0.24f)
                lineTo(cx + headW * 0.62f, hy + headH * 0.92f)
                lineTo(cx + headW * 0.44f, hy + headH * 0.92f)
                lineTo(cx + headW * 0.40f, hy + headH * 0.16f)
                quadraticTo(cx, hy - headH * 0.04f, cx - headW * 0.40f, hy + headH * 0.16f)
                lineTo(cx - headW * 0.44f, hy + headH * 0.92f)
                lineTo(cx - headW * 0.62f, hy + headH * 0.92f)
                close()
            }
            drawPath(drape, accent)
            drawPath(drape, detailInk, style = Stroke(1.8f, join = StrokeJoin.Round))
            // Bright edge stripe
            drawLine(Color(0xFFFFF59D).copy(alpha = 0.75f), Offset(cx - headW * 0.42f, hy + headH * 0.12f), Offset(cx + headW * 0.42f, hy + headH * 0.12f), 2.5f)
        }
        HatStyle.SILK_SCARF -> {
            val scarf = Path().apply {
                moveTo(cx - headW * 0.54f, hy + headH * 0.22f)
                quadraticTo(cx, hy - headH * 0.26f, cx + headW * 0.54f, hy + headH * 0.22f)
                lineTo(cx + headW * 0.56f, hy + headH * 0.66f)
                quadraticTo(cx, hy + headH * 0.88f, cx - headW * 0.56f, hy + headH * 0.66f)
                close()
            }
            drawPath(scarf, accent.copy(alpha = 0.94f))
            // Cheerful floral polka dots
            listOf(-0.34f to 0.08f, 0.34f to 0.08f, 0f to -0.04f, -0.44f to 0.42f, 0.44f to 0.42f).forEach { (ox, oy) ->
                drawCircle(Color.White.copy(alpha = 0.75f), headW * 0.045f, Offset(cx + ox * headW, hy + oy * headH))
            }
        }
        HatStyle.HEADBAND_BOW -> {
            drawArc(accent, 185f, 170f, false, Offset(cx - headW * 0.48f, hy - headH * 0.06f), Size(headW * 0.96f, headH * 0.42f), style = Stroke(headW * 0.085f, cap = StrokeCap.Round))
            val bx = cx + headW * 0.24f
            val by = hy - headH * 0.06f
            drawCircle(accent, headW * 0.11f, Offset(bx - headW * 0.10f, by))
            drawCircle(accent, headW * 0.11f, Offset(bx + headW * 0.10f, by))
            drawCircle(Color.White, headW * 0.055f, Offset(bx, by))
        }
        HatStyle.FLAT_CAP -> {
            // Classic nostalgic Uncle flat cap
            drawOval(Color(0xFF5D4037), Offset(cx - headW * 0.54f, hy - headH * 0.18f), Size(headW * 1.16f, headH * 0.26f))
            drawRoundRect(Color(0xFF4E342E), Offset(cx - headW * 0.56f, hy + headH * 0.02f), Size(headW * 1.06f, headH * 0.09f), CornerRadius(8f, 8f))
            drawCircle(Color(0xFF3E2723), headW * 0.05f, Offset(cx, hy - headH * 0.18f))
        }
        HatStyle.KOLA_NAMADI -> {
            // Traditional dome felt cap (Kola Namadi)
            drawArc(Color(0xFF8D6E63), 180f, 180f, true, Offset(cx - headW * 0.46f, hy - headH * 0.26f), Size(headW * 0.92f, headH * 0.56f))
            drawArc(detailInk, 180f, 180f, false, Offset(cx - headW * 0.46f, hy - headH * 0.26f), Size(headW * 0.92f, headH * 0.56f), style = Stroke(2f))
        }
        HatStyle.FEDORA_CLASSIC -> {
            drawOval(Color(0xFF263238), Offset(cx - headW * 0.72f, hy - headH * 0.04f), Size(headW * 1.44f, headH * 0.16f))
            drawRoundRect(Color(0xFF37474F), Offset(cx - headW * 0.38f, hy - headH * 0.36f), Size(headW * 0.76f, headH * 0.34f), CornerRadius(12f, 12f))
            drawRect(accent, Offset(cx - headW * 0.38f, hy - headH * 0.10f), Size(headW * 0.76f, headH * 0.07f))
        }
        HatStyle.BEANIE_KNIT -> {
            drawArc(accent, 180f, 180f, true, Offset(cx - headW * 0.49f, hy - headH * 0.28f), Size(headW * 0.98f, headH * 0.58f))
            drawRoundRect(accent.copy(alpha = 0.85f), Offset(cx - headW * 0.50f, hy - headH * 0.04f), Size(headW * 1.0f, headH * 0.12f), CornerRadius(8f, 8f))
            drawCircle(Color.White.copy(alpha = 0.9f), headW * 0.12f, Offset(cx, hy - headH * 0.31f))
        }
        HatStyle.STRAW_HAT -> {
            drawOval(Color(0xFFE6C27A), Offset(cx - headW * 0.76f, hy - headH * 0.04f), Size(headW * 1.52f, headH * 0.18f))
            drawRoundRect(Color(0xFFD7AE5E), Offset(cx - headW * 0.38f, hy - headH * 0.30f), Size(headW * 0.76f, headH * 0.28f), CornerRadius(12f, 12f))
            drawRect(accent, Offset(cx - headW * 0.38f, hy - headH * 0.09f), Size(headW * 0.76f, headH * 0.06f))
        }
        HatStyle.FLOWER_CROWN -> {
            val cols = listOf(Color(0xFFFF4081), Color(0xFFFFCA28), Color(0xFF4FC3F7), Color(0xFFEC407A), Color(0xFF66BB6A))
            cols.forEachIndexed { idx, col ->
                val fx = cx + (idx - 2) * headW * 0.19f
                val fy = hy - headH * 0.04f + kotlin.math.abs(idx - 2) * headH * 0.025f
                drawCircle(col, headW * 0.10f, Offset(fx, fy))
                drawCircle(Color.White, headW * 0.036f, Offset(fx, fy))
            }
        }
        HatStyle.PROPELLER -> {
            drawArc(Color(0xFF1E88E5), 180f, 180f, true, Offset(cx - headW * 0.48f, hy - headH * 0.25f), Size(headW * 0.96f, headH * 0.52f))
            drawArc(Color(0xFFE53935), 240f, 60f, true, Offset(cx - headW * 0.48f, hy - headH * 0.25f), Size(headW * 0.96f, headH * 0.52f))
            drawLine(Color(0xFFFFD54F), Offset(cx - headW * 0.28f, hy - headH * 0.28f), Offset(cx + headW * 0.28f, hy - headH * 0.28f), 5f, StrokeCap.Round)
            drawCircle(Color(0xFFFFD54F), headW * 0.06f, Offset(cx, hy - headH * 0.28f))
        }
        HatStyle.CROWN -> {
            val p = Path().apply {
                moveTo(cx - headW * 0.36f, hy + 4f)
                lineTo(cx - headW * 0.38f, hy - headH * 0.28f)
                lineTo(cx - headW * 0.16f, hy - headH * 0.10f)
                lineTo(cx, hy - headH * 0.36f)
                lineTo(cx + headW * 0.16f, hy - headH * 0.10f)
                lineTo(cx + headW * 0.38f, hy - headH * 0.28f)
                lineTo(cx + headW * 0.36f, hy + 4f)
                close()
            }
            drawPath(p, Color(0xFFFFD54F))
            drawCircle(Color(0xFFE53935), headW * 0.05f, Offset(cx, hy - headH * 0.10f))
        }
        HatStyle.COWBOY -> {
            drawOval(Color(0xFF795548), Offset(cx - headW * 0.72f, hy - headH * 0.06f), Size(headW * 1.44f, headH * 0.18f))
            drawRoundRect(Color(0xFF5D4037), Offset(cx - headW * 0.38f, hy - headH * 0.36f), Size(headW * 0.76f, headH * 0.34f), CornerRadius(14f, 14f))
        }
        HatStyle.CAT_EARS -> {
            val l = Path().apply {
                moveTo(cx - headW * 0.42f, hy + 4f)
                lineTo(cx - headW * 0.36f, hy - headH * 0.30f)
                lineTo(cx - headW * 0.12f, hy - 2f)
                close()
            }
            val r = Path().apply {
                moveTo(cx + headW * 0.42f, hy + 4f)
                lineTo(cx + headW * 0.36f, hy - headH * 0.30f)
                lineTo(cx + headW * 0.12f, hy - 2f)
                close()
            }
            drawPath(l, accent)
            drawPath(r, accent)
        }
        HatStyle.VIKING -> {
            drawArc(Color(0xFF78909C), 180f, 180f, true, Offset(cx - headW * 0.48f, hy - headH * 0.24f), Size(headW * 0.96f, headH * 0.50f))
            drawArc(Color(0xFFFFF8E1), 110f, 120f, false, Offset(cx - headW * 0.76f, hy - headH * 0.38f), Size(headW * 0.44f, headH * 0.36f), style = Stroke(8f, cap = StrokeCap.Round))
            drawArc(Color(0xFFFFF8E1), -50f, 120f, false, Offset(cx + headW * 0.32f, hy - headH * 0.38f), Size(headW * 0.44f, headH * 0.36f), style = Stroke(8f, cap = StrokeCap.Round))
        }
        HatStyle.CHEF -> {
            drawCircle(Color.White, headW * 0.34f, Offset(cx - headW * 0.16f, hy - headH * 0.24f))
            drawCircle(Color.White, headW * 0.34f, Offset(cx + headW * 0.16f, hy - headH * 0.24f))
            drawRect(Color.White, Offset(cx - headW * 0.38f, hy - headH * 0.16f), Size(headW * 0.76f, headH * 0.22f))
        }
        HatStyle.CAP -> {
            drawArc(accent, 180f, 180f, true, Offset(cx - headW * 0.48f, hy - headH * 0.24f), Size(headW * 0.96f, headH * 0.50f))
            drawRoundRect(accent, Offset(cx + headW * 0.12f, hy - headH * 0.04f), Size(headW * 0.56f, headH * 0.12f), CornerRadius(8f, 8f))
        }
        HatStyle.TINFOIL -> {
            val p = Path().apply {
                moveTo(cx - headW * 0.44f, hy + 4f)
                lineTo(cx, hy - headH * 0.48f)
                lineTo(cx + headW * 0.44f, hy + 4f)
                close()
            }
            drawPath(p, Color(0xFFB0BEC5))
        }
    }
}
