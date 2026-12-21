package com.example.avatar

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform

/**
 * Full-body & headshot expressive funny avatar renderer using Jetpack Compose Canvas.
 * Dynamically adapts proportions for heightScale, weightScale, sex/species, outfits,
 * face objects, hats, eyewear, and held props.
 */
@Composable
fun FunnyAvatarCanvas(
    config: AvatarConfig,
    modifier: Modifier = Modifier,
    headOnly: Boolean = false,
    poseOverride: AvatarPose? = null
) {
    val activeConfig = if (poseOverride != null) config.copy(pose = poseOverride) else config
    Canvas(modifier = modifier) {
        if (headOnly) {
            drawHeadOnly(activeConfig)
        } else {
            drawFullBody(activeConfig)
        }
    }
}

private fun skinColorAt(idx: Int): Color =
    AvatarPalettes.skinTones[idx.coerceIn(0, AvatarPalettes.skinTones.lastIndex)]

private fun hairColorAt(idx: Int): Color =
    AvatarPalettes.hairColors[idx.coerceIn(0, AvatarPalettes.hairColors.lastIndex)]

private fun outfitColorAt(idx: Int): Color =
    AvatarPalettes.outfitColors[idx.coerceIn(0, AvatarPalettes.outfitColors.lastIndex)]

internal fun DrawScope.drawAvatarTwinBust(
    cfg: AvatarConfig,
    skinTint: Color? = null,
    skinTintAlpha: Float = 0f,
    blushBoost: Float = 0f,
    headTiltDeg: Float = 0f,
    hideEyewearForEyes: Boolean = false
) {
    val s = minOf(size.width, size.height)
    val cx = size.width / 2f
    val headW = s * 0.56f * (0.88f + cfg.weightScale.coerceIn(0.74f, 1.38f) * 0.12f)
    val headH = s * 0.58f
    val headCy = size.height * 0.54f
    val primary = outfitColorAt(cfg.outfitPrimaryIndex)
    drawOval(
        color = primary,
        topLeft = Offset(cx - headW * 0.80f, headCy + headH * 0.42f),
        size = Size(headW * 1.6f, headH * 0.85f)
    )
    withTransform({
        if (headTiltDeg != 0f) rotate(headTiltDeg, pivot = Offset(cx, headCy))
    }) {
        drawHead(
            cfg = cfg,
            cx = cx,
            cy = headCy,
            headW = headW,
            headH = headH,
            skinTint = skinTint,
            skinTintAlpha = skinTintAlpha,
            blushBoost = blushBoost,
            hideEyewearForEyes = hideEyewearForEyes
        )
    }
}

private fun DrawScope.drawHeadOnly(cfg: AvatarConfig) {
    val s = minOf(size.width, size.height)
    val cx = size.width / 2f
    val headW = s * 0.54f * (0.86f + cfg.weightScale.coerceIn(0.74f, 1.38f) * 0.14f)
    val headH = s * 0.58f
    val headCy = size.height * 0.56f
    // Shoulders peek at bottom
    val primary = outfitColorAt(cfg.outfitPrimaryIndex)
    drawOval(
        color = primary,
        topLeft = Offset(cx - headW * 0.85f, headCy + headH * 0.42f),
        size = Size(headW * 1.7f, headH * 0.9f)
    )
    drawHead(cfg, cx, headCy, headW, headH)
}

private fun DrawScope.drawFullBody(cfg: AvatarConfig) {
    val w = size.width
    val h = size.height
    val cx = w / 2f

    // Proportions driven by heightScale and weightScale
    val hScale = cfg.heightScale.coerceIn(0.75f, 1.3f)
    val wScale = cfg.weightScale.coerceIn(0.74f, 1.38f)

    val skin = skinColorAt(cfg.skinIndex)
    val primary = outfitColorAt(cfg.outfitPrimaryIndex)
    val accent = outfitColorAt(cfg.outfitAccentIndex)

    val groundY = h * 0.94f
    val totalHeight = h * 0.80f * (0.76f + 0.24f * hScale)
    val topY = groundY - totalHeight

    // Soft shadow on floor
    drawOval(
        color = Color.Black.copy(alpha = 0.20f),
        topLeft = Offset(cx - w * 0.24f * wScale, groundY - h * 0.025f),
        size = Size(w * 0.48f * wScale, h * 0.05f)
    )

    val headH = totalHeight * 0.27f
    val headW = headH * (0.92f * (0.85f + wScale * 0.15f))
    val headCy = topY + headH * 0.58f

    val shoulderW = when (cfg.sex) {
        AvatarSex.MALE -> w * 0.27f * wScale
        AvatarSex.FEMALE -> w * 0.22f * wScale
        AvatarSex.ROBOT -> w * 0.29f * wScale
        AvatarSex.ALIEN -> w * 0.20f * wScale
    }
    val waistW = when (cfg.sex) {
        AvatarSex.FEMALE -> shoulderW * (0.72f + (wScale - 1f).coerceAtLeast(0f) * 0.4f)
        else -> shoulderW * (0.88f + (wScale - 1f).coerceAtLeast(0f) * 0.35f)
    }

    val neckTop = headCy + headH * 0.44f
    val torsoTop = neckTop + totalHeight * 0.03f
    val torsoH = totalHeight * 0.33f
    val torsoBottom = torsoTop + torsoH
    val legH = (groundY - torsoBottom) * 0.86f
    val legW = (waistW * 0.38f).coerceAtLeast(w * 0.055f)

    // Superhero cape or wizard cloak behind torso
    if (cfg.topStyle == TopStyle.SUPERHERO || cfg.topStyle == TopStyle.WIZARD_ROBE) {
        val capeColor = if (cfg.topStyle == TopStyle.SUPERHERO) Color(0xFFD32F2F) else accent
        val capePath = Path().apply {
            moveTo(cx - shoulderW * 0.85f, torsoTop)
            lineTo(cx + shoulderW * 0.85f, torsoTop)
            lineTo(cx + shoulderW * 1.35f, groundY - totalHeight * 0.08f)
            lineTo(cx - shoulderW * 1.35f, groundY - totalHeight * 0.08f)
            close()
        }
        drawPath(capePath, color = capeColor)
    }

    // Neck
    drawRect(
        color = skin.copy(alpha = 0.92f),
        topLeft = Offset(cx - headW * 0.16f, neckTop - 4f),
        size = Size(headW * 0.32f, totalHeight * 0.06f)
    )

    // Legs & Bottoms
    val legGap = waistW * 0.28f
    val leftLegX = cx - legGap - legW / 2f
    val rightLegX = cx + legGap - legW / 2f
    val pantsColor = when (cfg.bottomStyle) {
        BottomStyle.JEANS -> Color(0xFF28558A)
        BottomStyle.SPACE_LEGS -> Color(0xFFE0E7EF)
        BottomStyle.CARGO -> Color(0xFF5D6D47)
        else -> accent.copy(alpha = 0.9f)
    }

    if (cfg.bottomStyle == BottomStyle.SKIRT) {
        // Bare legs
        drawRoundRect(skin, Offset(leftLegX, torsoBottom), Size(legW * 0.85f, legH), CornerRadius(10f, 10f))
        drawRoundRect(skin, Offset(rightLegX, torsoBottom), Size(legW * 0.85f, legH), CornerRadius(10f, 10f))
        val skirtPath = Path().apply {
            moveTo(cx - waistW * 0.9f, torsoBottom - 4f)
            lineTo(cx + waistW * 0.9f, torsoBottom - 4f)
            lineTo(cx + waistW * 1.35f, torsoBottom + legH * 0.56f)
            lineTo(cx - waistW * 1.35f, torsoBottom + legH * 0.56f)
            close()
        }
        drawPath(skirtPath, color = pantsColor)
    } else {
        val shortsFactor = if (cfg.bottomStyle == BottomStyle.SHORTS) 0.48f else 1f
        if (shortsFactor < 1f) {
            drawRoundRect(skin, Offset(leftLegX, torsoBottom), Size(legW * 0.9f, legH), CornerRadius(10f, 10f))
            drawRoundRect(skin, Offset(rightLegX, torsoBottom), Size(legW * 0.9f, legH), CornerRadius(10f, 10f))
        }
        drawRoundRect(pantsColor, Offset(leftLegX, torsoBottom - 4f), Size(legW, legH * shortsFactor), CornerRadius(12f, 12f))
        drawRoundRect(pantsColor, Offset(rightLegX, torsoBottom - 4f), Size(legW, legH * shortsFactor), CornerRadius(12f, 12f))
    }

    // Shoes
    val shoeTop = torsoBottom + legH * 0.85f
    val shoeH = groundY - shoeTop
    drawShoes(cfg.shoeStyle, accent, leftLegX, rightLegX, legW, shoeTop, shoeH)

    // Arms & Pose
    val armW = (shoulderW * 0.28f).coerceAtLeast(w * 0.042f)
    val armLen = torsoH * 0.92f
    val sleeveColor = if (cfg.topStyle == TopStyle.CROP_TOP || cfg.topStyle == TopStyle.TSHIRT) skin else primary

    // Left arm
    val leftArmAngle = when (cfg.pose) {
        AvatarPose.WAVE -> 132f
        AvatarPose.PARTY -> 145f
        AvatarPose.FLEX -> 95f
        AvatarPose.COOL -> -28f
        AvatarPose.CHILL -> 16f
    }
    withTransform({
        rotate(leftArmAngle, pivot = Offset(cx - shoulderW, torsoTop + armW * 0.5f))
    }) {
        drawRoundRect(
            color = sleeveColor,
            topLeft = Offset(cx - shoulderW - armW * 0.8f, torsoTop),
            size = Size(armW, armLen),
            cornerRadius = CornerRadius(armW, armW)
        )
        drawCircle(
            color = skin,
            radius = armW * 0.55f,
            center = Offset(cx - shoulderW - armW * 0.3f, torsoTop + armLen)
        )
    }

    // Right arm
    val rightArmAngle = when (cfg.pose) {
        AvatarPose.PARTY -> -145f
        AvatarPose.FLEX -> -95f
        AvatarPose.COOL -> 28f
        else -> -18f
    }
    val rightHandPos: Offset
    withTransform({
        rotate(rightArmAngle, pivot = Offset(cx + shoulderW, torsoTop + armW * 0.5f))
    }) {
        drawRoundRect(
            color = sleeveColor,
            topLeft = Offset(cx + shoulderW - armW * 0.2f, torsoTop),
            size = Size(armW, armLen),
            cornerRadius = CornerRadius(armW, armW)
        )
        val handCenter = Offset(cx + shoulderW + armW * 0.3f, torsoTop + armLen)
        drawCircle(color = skin, radius = armW * 0.55f, center = handCenter)
        drawHandProp(cfg.handProp, handCenter, armW)
    }
    rightHandPos = Offset(cx + shoulderW + armW * 0.3f, torsoTop + armLen)
    if (cfg.handProp != HandPropStyle.NONE && cfg.pose == AvatarPose.CHILL) {
        // Keep prop upright in chill pose already handled in transform above
        rightHandPos
    }

    // Torso & Clothing Top
    drawTorsoOutfit(cfg, cx, torsoTop, torsoH, shoulderW, waistW, skin, primary, accent)

    // Head + Hair + Face + Hats + Eyewear
    drawHead(cfg, cx, headCy, headW, headH)
}

private fun DrawScope.drawShoes(
    style: ShoeStyle,
    accent: Color,
    leftLegX: Float,
    rightLegX: Float,
    legW: Float,
    shoeTop: Float,
    shoeH: Float
) {
    val shoeW = when (style) {
        ShoeStyle.CLOWN -> legW * 1.65f
        else -> legW * 1.25f
    }
    val shoeColor = when (style) {
        ShoeStyle.CLOWN -> Color(0xFFE53935)
        ShoeStyle.BOOTS -> Color(0xFF4E342E)
        ShoeStyle.FLIP_FLOPS -> Color(0xFF26C6DA)
        ShoeStyle.ROLLER_SKATES -> accent
        ShoeStyle.SNEAKERS -> Color(0xFFF5F7FA)
    }
    drawRoundRect(shoeColor, Offset(leftLegX - (shoeW - legW) * 0.6f, shoeTop), Size(shoeW, shoeH), CornerRadius(14f, 14f))
    drawRoundRect(shoeColor, Offset(rightLegX - (shoeW - legW) * 0.2f, shoeTop), Size(shoeW, shoeH), CornerRadius(14f, 14f))

    if (style == ShoeStyle.ROLLER_SKATES) {
        val wheelR = shoeH * 0.36f
        val wheelY = shoeTop + shoeH
        drawCircle(Color(0xFF212121), wheelR, Offset(leftLegX, wheelY))
        drawCircle(Color(0xFF212121), wheelR, Offset(leftLegX + legW * 0.8f, wheelY))
        drawCircle(Color(0xFF212121), wheelR, Offset(rightLegX + 2f, wheelY))
        drawCircle(Color(0xFF212121), wheelR, Offset(rightLegX + legW * 0.85f, wheelY))
    }
}

private fun DrawScope.drawTorsoOutfit(
    cfg: AvatarConfig,
    cx: Float,
    torsoTop: Float,
    torsoH: Float,
    shoulderW: Float,
    waistW: Float,
    skin: Color,
    primary: Color,
    accent: Color
) {
    val effectiveTorsoH = if (cfg.topStyle == TopStyle.CROP_TOP) torsoH * 0.72f else torsoH
    if (cfg.topStyle == TopStyle.CROP_TOP) {
        // Show midriff
        drawRoundRect(
            color = skin,
            topLeft = Offset(cx - waistW * 0.88f, torsoTop + effectiveTorsoH - 8f),
            size = Size(waistW * 1.76f, torsoH * 0.36f),
            cornerRadius = CornerRadius(14f, 14f)
        )
    }

    val topColor = when (cfg.topStyle) {
        TopStyle.TUXEDO -> Color(0xFF1B2430)
        TopStyle.ASTRONAUT -> Color(0xFFECEFF1)
        else -> primary
    }

    val bodyPath = Path().apply {
        moveTo(cx - shoulderW, torsoTop)
        lineTo(cx + shoulderW, torsoTop)
        lineTo(cx + waistW, torsoTop + effectiveTorsoH)
        lineTo(cx - waistW, torsoTop + effectiveTorsoH)
        close()
    }
    drawPath(bodyPath, color = topColor)

    // Chubby belly highlight if weightScale > 1.08
    if (cfg.weightScale > 1.08f) {
        drawOval(
            color = topColor,
            topLeft = Offset(cx - waistW * 1.08f, torsoTop + effectiveTorsoH * 0.25f),
            size = Size(waistW * 2.16f, effectiveTorsoH * 0.78f)
        )
    }

    // Outfit details
    when (cfg.topStyle) {
        TopStyle.HOODIE -> {
            // Kangaroo pocket + drawstrings
            drawRoundRect(
                color = accent.copy(alpha = 0.85f),
                topLeft = Offset(cx - waistW * 0.55f, torsoTop + effectiveTorsoH * 0.58f),
                size = Size(waistW * 1.1f, effectiveTorsoH * 0.30f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawLine(Color.White, Offset(cx - shoulderW * 0.16f, torsoTop + 6f), Offset(cx - shoulderW * 0.16f, torsoTop + effectiveTorsoH * 0.36f), 3f)
            drawLine(Color.White, Offset(cx + shoulderW * 0.16f, torsoTop + 6f), Offset(cx + shoulderW * 0.16f, torsoTop + effectiveTorsoH * 0.36f), 3f)
        }
        TopStyle.TUXEDO -> {
            // White shirt V + Bowtie
            val vPath = Path().apply {
                moveTo(cx - shoulderW * 0.3f, torsoTop)
                lineTo(cx + shoulderW * 0.3f, torsoTop)
                lineTo(cx, torsoTop + effectiveTorsoH * 0.55f)
                close()
            }
            drawPath(vPath, color = Color.White)
            drawCircle(accent, radius = shoulderW * 0.11f, center = Offset(cx, torsoTop + 14f))
        }
        TopStyle.HAWAIIAN -> {
            // Cheerful tropical flowers
            listOf(
                Offset(cx - waistW * 0.4f, torsoTop + effectiveTorsoH * 0.32f),
                Offset(cx + waistW * 0.35f, torsoTop + effectiveTorsoH * 0.65f),
                Offset(cx - waistW * 0.15f, torsoTop + effectiveTorsoH * 0.78f)
            ).forEach { center ->
                drawCircle(accent, radius = shoulderW * 0.16f, center = center)
                drawCircle(Color.Yellow, radius = shoulderW * 0.06f, center = center)
            }
        }
        TopStyle.SUPERHERO -> {
            // Hero chest emblem
            drawCircle(accent, radius = shoulderW * 0.28f, center = Offset(cx, torsoTop + effectiveTorsoH * 0.36f))
            drawCircle(Color.Yellow, radius = shoulderW * 0.14f, center = Offset(cx, torsoTop + effectiveTorsoH * 0.36f))
        }
        TopStyle.TRACKSUIT -> {
            drawLine(Color.White, Offset(cx, torsoTop), Offset(cx, torsoTop + effectiveTorsoH), 4f)
        }
        TopStyle.ASTRONAUT -> {
            drawRect(accent, Offset(cx - shoulderW * 0.4f, torsoTop + effectiveTorsoH * 0.24f), Size(shoulderW * 0.8f, effectiveTorsoH * 0.28f))
            drawCircle(Color(0xFF4CAF50), shoulderW * 0.08f, Offset(cx - shoulderW * 0.2f, torsoTop + effectiveTorsoH * 0.38f))
            drawCircle(Color(0xFFE53935), shoulderW * 0.08f, Offset(cx + shoulderW * 0.2f, torsoTop + effectiveTorsoH * 0.38f))
        }
        else -> {}
    }
}

private fun DrawScope.drawHandProp(prop: HandPropStyle, hand: Offset, armW: Float) {
    when (prop) {
        HandPropStyle.NONE -> {}
        HandPropStyle.COFFEE -> {
            drawRoundRect(Color.White, Offset(hand.x - armW * 0.7f, hand.y - armW * 1.1f), Size(armW * 1.4f, armW * 1.5f), CornerRadius(6f, 6f))
            drawRect(Color(0xFF5D4037), Offset(hand.x - armW * 0.55f, hand.y - armW * 0.9f), Size(armW * 1.1f, armW * 0.4f))
        }
        HandPropStyle.PIZZA -> {
            val p = Path().apply {
                moveTo(hand.x, hand.y - armW * 2.2f)
                lineTo(hand.x + armW * 1.4f, hand.y + armW * 0.4f)
                lineTo(hand.x - armW * 1.2f, hand.y + armW * 0.2f)
                close()
            }
            drawPath(p, Color(0xFFFFD54F))
            drawCircle(Color(0xFFD32F2F), armW * 0.28f, Offset(hand.x, hand.y - armW * 0.7f))
            drawCircle(Color(0xFFD32F2F), armW * 0.24f, Offset(hand.x + armW * 0.4f, hand.y - armW * 0.1f))
        }
        HandPropStyle.CHICKEN -> {
            drawOval(Color(0xFFFFEB3B), Offset(hand.x - armW * 0.6f, hand.y - armW * 2.6f), Size(armW * 1.3f, armW * 2.4f))
            drawCircle(Color(0xFFE53935), armW * 0.35f, Offset(hand.x + armW * 0.1f, hand.y - armW * 2.7f))
        }
        HandPropStyle.GUITAR -> {
            drawOval(Color(0xFFE53935), Offset(hand.x - armW * 1.1f, hand.y - armW * 1.3f), Size(armW * 2.2f, armW * 1.8f))
            drawRect(Color(0xFF3E2723), Offset(hand.x - armW * 0.25f, hand.y - armW * 3.6f), Size(armW * 0.5f, armW * 2.6f))
        }
        HandPropStyle.WAND -> {
            drawLine(Color(0xFF5D4037), Offset(hand.x, hand.y), Offset(hand.x + armW * 1.8f, hand.y - armW * 2.4f), strokeWidth = 5f)
            drawCircle(Color(0xFFFFEB3B), armW * 0.55f, Offset(hand.x + armW * 1.9f, hand.y - armW * 2.5f))
        }
        HandPropStyle.DUMBBELL -> {
            drawLine(Color(0xFF90A4AE), Offset(hand.x - armW * 1.4f, hand.y), Offset(hand.x + armW * 1.4f, hand.y), strokeWidth = 6f)
            drawCircle(Color(0xFF37474F), armW * 0.65f, Offset(hand.x - armW * 1.4f, hand.y))
            drawCircle(Color(0xFF37474F), armW * 0.65f, Offset(hand.x + armW * 1.4f, hand.y))
        }
        HandPropStyle.PHONE -> {
            drawRoundRect(Color(0xFF263238), Offset(hand.x - armW * 0.5f, hand.y - armW * 1.7f), Size(armW * 1.1f, armW * 1.8f), CornerRadius(6f, 6f))
            drawRoundRect(Color(0xFFFCB8DD), Offset(hand.x - armW * 0.35f, hand.y - armW * 1.5f), Size(armW * 0.8f, armW * 1.4f), CornerRadius(4f, 4f))
        }
    }
}

private fun DrawScope.drawHead(
    cfg: AvatarConfig,
    cx: Float,
    cy: Float,
    headW: Float,
    headH: Float,
    skinTint: Color? = null,
    skinTintAlpha: Float = 0f,
    blushBoost: Float = 0f,
    hideEyewearForEyes: Boolean = false
) {
    val skin = skinColorAt(cfg.skinIndex)
    val hairColor = hairColorAt(cfg.hairColorIndex)

    // Back hair layer (Afro, Long, Pigtails, Mullet)
    when (cfg.hairStyle) {
        HairStyle.AFRO -> {
            drawCircle(hairColor, radius = headW * 0.84f, center = Offset(cx, cy - headH * 0.14f))
        }
        HairStyle.LONG -> {
            drawRoundRect(
                color = hairColor,
                topLeft = Offset(cx - headW * 0.62f, cy - headH * 0.44f),
                size = Size(headW * 1.24f, headH * 1.22f),
                cornerRadius = CornerRadius(headW * 0.45f, headW * 0.45f)
            )
        }
        HairStyle.PIGTAILS -> {
            drawCircle(hairColor, radius = headW * 0.28f, center = Offset(cx - headW * 0.66f, cy - headH * 0.10f))
            drawCircle(hairColor, radius = headW * 0.28f, center = Offset(cx + headW * 0.66f, cy - headH * 0.10f))
        }
        HairStyle.MULLET -> {
            drawRoundRect(
                color = hairColor,
                topLeft = Offset(cx - headW * 0.56f, cy + headH * 0.05f),
                size = Size(headW * 1.12f, headH * 0.65f),
                cornerRadius = CornerRadius(14f, 14f)
            )
        }
        else -> {}
    }

    // Ears (or Alien antennae)
    if (cfg.sex == AvatarSex.ALIEN) {
        drawLine(skin, Offset(cx - headW * 0.25f, cy - headH * 0.45f), Offset(cx - headW * 0.42f, cy - headH * 0.72f), 4f)
        drawLine(skin, Offset(cx + headW * 0.25f, cy - headH * 0.45f), Offset(cx + headW * 0.42f, cy - headH * 0.72f), 4f)
        drawCircle(Color(0xFF00E676), headW * 0.09f, Offset(cx - headW * 0.42f, cy - headH * 0.72f))
        drawCircle(Color(0xFF00E676), headW * 0.09f, Offset(cx + headW * 0.42f, cy - headH * 0.72f))
    } else {
        drawCircle(skin, headW * 0.13f, Offset(cx - headW * 0.49f, cy + headH * 0.04f))
        drawCircle(skin, headW * 0.13f, Offset(cx + headW * 0.49f, cy + headH * 0.04f))
    }

    // Head shape (Robot is boxy, Alien is almond-tall, Male/Female rounded)
    if (cfg.sex == AvatarSex.ROBOT) {
        drawRoundRect(
            color = skin,
            topLeft = Offset(cx - headW * 0.5f, cy - headH * 0.5f),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(headW * 0.18f, headW * 0.18f)
        )
    } else {
        drawOval(
            color = skin,
            topLeft = Offset(cx - headW * 0.5f, cy - headH * 0.5f),
            size = Size(headW, headH)
        )
    }

    // Mood skin tint overlay (e.g. cold blue, flushed red, dizzy green)
    if (skinTint != null && skinTintAlpha > 0f) {
        if (cfg.sex == AvatarSex.ROBOT) {
            drawRoundRect(
                color = skinTint.copy(alpha = skinTintAlpha.coerceIn(0f, 0.55f)),
                topLeft = Offset(cx - headW * 0.5f, cy - headH * 0.5f),
                size = Size(headW, headH),
                cornerRadius = CornerRadius(headW * 0.18f, headW * 0.18f)
            )
        } else {
            drawOval(
                color = skinTint.copy(alpha = skinTintAlpha.coerceIn(0f, 0.55f)),
                topLeft = Offset(cx - headW * 0.5f, cy - headH * 0.5f),
                size = Size(headW, headH)
            )
        }
    }

    // Rosy cheeks for extra charm (boosted on blush/love/shy twins)
    val baseBlush = if (cfg.sex == AvatarSex.FEMALE || cfg.weightScale > 1.15f) 0.28f else 0f
    val totalBlush = (baseBlush + blushBoost).coerceIn(0f, 0.65f)
    if (totalBlush > 0f) {
        val cheekR = headW * (0.11f + blushBoost * 0.06f)
        drawCircle(Color(0xFFFF4F79).copy(alpha = totalBlush), cheekR, Offset(cx - headW * 0.28f, cy + headH * 0.11f))
        drawCircle(Color(0xFFFF4F79).copy(alpha = totalBlush), cheekR, Offset(cx + headW * 0.28f, cy + headH * 0.11f))
    }

    // Facial hair (under mouth/eyes)
    drawFacialHair(cfg.facialHair, hairColor, cx, cy, headW, headH)

    // Eyes
    drawEyes(cfg.eyeStyle, cx, cy - headH * 0.08f, headW, headH)

    // Eyebrows
    drawEyebrows(cfg.eyebrowStyle, hairColor, cx, cy - headH * 0.22f, headW, headH)

    // Nose
    drawNose(cfg.noseStyle, skin, cx, cy + headH * 0.06f, headW, headH)

    // Mouth
    drawMouth(cfg.mouthStyle, cx, cy + headH * 0.24f, headW, headH)

    // Front hair layer
    drawFrontHair(cfg.hairStyle, hairColor, cx, cy, headW, headH)

    // Eyewear (over eyes & hair — optionally translucent when strong eye emotion like hearts/tears is shown)
    if (!hideEyewearForEyes) {
        drawEyewear(cfg.eyewear, cx, cy - headH * 0.08f, headW, headH)
    }

    // Hat (top of head)
    drawHat(cfg.hat, outfitColorAt(cfg.outfitAccentIndex), cx, cy - headH * 0.44f, headW, headH)
}

private fun DrawScope.drawEyes(style: EyeStyle, cx: Float, ey: Float, headW: Float, headH: Float) {
    val sep = headW * 0.20f
    val r = headW * 0.095f
    when (style) {
        EyeStyle.CYCLOPS -> {
            drawCircle(Color.White, r * 1.9f, Offset(cx, ey))
            drawCircle(Color(0xFF1F242D), r * 0.95f, Offset(cx, ey))
            drawCircle(Color.White, r * 0.3f, Offset(cx - r * 0.3f, ey - r * 0.3f))
        }
        EyeStyle.GOOGLY -> {
            drawCircle(Color.White, r * 1.35f, Offset(cx - sep, ey))
            drawCircle(Color.White, r * 1.35f, Offset(cx + sep, ey))
            drawCircle(Color.Black, r * 0.6f, Offset(cx - sep - r * 0.35f, ey - r * 0.25f))
            drawCircle(Color.Black, r * 0.6f, Offset(cx + sep + r * 0.35f, ey + r * 0.25f))
        }
        EyeStyle.WINK -> {
            drawCircle(Color.White, r, Offset(cx - sep, ey))
            drawCircle(Color(0xFF1F242D), r * 0.55f, Offset(cx - sep, ey))
            drawArc(Color(0xFF1F242D), 180f, 180f, false, Offset(cx + sep - r, ey - r * 0.3f), Size(r * 2, r), style = Stroke(3.5f))
        }
        EyeStyle.HEART -> {
            drawCircle(Color(0xFFE91E63), r * 1.15f, Offset(cx - sep, ey))
            drawCircle(Color(0xFFE91E63), r * 1.15f, Offset(cx + sep, ey))
            drawCircle(Color.White, r * 0.3f, Offset(cx - sep - r * 0.3f, ey - r * 0.3f))
            drawCircle(Color.White, r * 0.3f, Offset(cx + sep - r * 0.3f, ey - r * 0.3f))
        }
        EyeStyle.MONEY -> {
            drawCircle(Color(0xFF2ECC71), r * 1.25f, Offset(cx - sep, ey))
            drawCircle(Color(0xFF2ECC71), r * 1.25f, Offset(cx + sep, ey))
            drawLine(Color(0xFF004D40), Offset(cx - sep, ey - r * 0.8f), Offset(cx - sep, ey + r * 0.8f), 3.5f)
            drawLine(Color(0xFF004D40), Offset(cx + sep, ey - r * 0.8f), Offset(cx + sep, ey + r * 0.8f), 3.5f)
        }
        EyeStyle.LASER -> {
            drawCircle(Color(0xFFFF1744).copy(alpha = 0.45f), r * 1.7f, Offset(cx - sep, ey))
            drawCircle(Color(0xFFFF1744).copy(alpha = 0.45f), r * 1.7f, Offset(cx + sep, ey))
            drawCircle(Color(0xFFFF5252), r * 0.9f, Offset(cx - sep, ey))
            drawCircle(Color(0xFFFF5252), r * 0.9f, Offset(cx + sep, ey))
        }
        EyeStyle.SLEEPY -> {
            drawLine(Color(0xFF1F242D), Offset(cx - sep - r, ey), Offset(cx - sep + r, ey), 4f)
            drawLine(Color(0xFF1F242D), Offset(cx + sep - r, ey), Offset(cx + sep + r, ey), 4f)
        }
        EyeStyle.NORMAL -> {
            drawCircle(Color.White, r, Offset(cx - sep, ey))
            drawCircle(Color.White, r, Offset(cx + sep, ey))
            drawCircle(Color(0xFF1F242D), r * 0.56f, Offset(cx - sep, ey))
            drawCircle(Color(0xFF1F242D), r * 0.56f, Offset(cx + sep, ey))
            drawCircle(Color.White, r * 0.2f, Offset(cx - sep - r * 0.25f, ey - r * 0.25f))
            drawCircle(Color.White, r * 0.2f, Offset(cx + sep - r * 0.25f, ey - r * 0.25f))
        }
    }
}

private fun DrawScope.drawEyebrows(style: EyebrowStyle, color: Color, cx: Float, by: Float, headW: Float, headH: Float) {
    val sep = headW * 0.20f
    val bw = headW * 0.14f
    val stroke = (headW * 0.045f).coerceAtLeast(2.5f)
    when (style) {
        EyebrowStyle.UNIBROW -> {
            drawLine(color, Offset(cx - sep - bw, by), Offset(cx + sep + bw, by), stroke * 1.25f, StrokeCap.Round)
        }
        EyebrowStyle.ANGRY -> {
            drawLine(color, Offset(cx - sep - bw, by - 4f), Offset(cx - sep + bw * 0.7f, by + 5f), stroke, StrokeCap.Round)
            drawLine(color, Offset(cx + sep - bw * 0.7f, by + 5f), Offset(cx + sep + bw, by - 4f), stroke, StrokeCap.Round)
        }
        EyebrowStyle.SHOCKED -> {
            drawLine(color, Offset(cx - sep - bw, by - 6f), Offset(cx - sep + bw, by - 9f), stroke, StrokeCap.Round)
            drawLine(color, Offset(cx + sep - bw, by - 9f), Offset(cx + sep + bw, by - 6f), stroke, StrokeCap.Round)
        }
        EyebrowStyle.FANCY -> {
            drawArc(color, 190f, 160f, false, Offset(cx - sep - bw, by - 4f), Size(bw * 2, bw), style = Stroke(stroke))
            drawArc(color, 190f, 160f, false, Offset(cx + sep - bw, by - 4f), Size(bw * 2, bw), style = Stroke(stroke))
        }
        EyebrowStyle.NORMAL -> {
            drawLine(color, Offset(cx - sep - bw, by), Offset(cx - sep + bw, by), stroke, StrokeCap.Round)
            drawLine(color, Offset(cx + sep - bw, by), Offset(cx + sep + bw, by), stroke, StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawNose(style: NoseStyle, skin: Color, cx: Float, ny: Float, headW: Float, headH: Float) {
    when (style) {
        NoseStyle.CLOWN -> drawCircle(Color(0xFFE53935), headW * 0.11f, Offset(cx, ny))
        NoseStyle.PINOCCHIO -> {
            val p = Path().apply {
                moveTo(cx, ny - headH * 0.04f)
                lineTo(cx + headW * 0.34f, ny + headH * 0.02f)
                lineTo(cx, ny + headH * 0.06f)
                close()
            }
            drawPath(p, skin.copy(alpha = 0.85f))
            drawLine(Color.Black.copy(alpha = 0.25f), Offset(cx, ny + headH * 0.05f), Offset(cx + headW * 0.34f, ny + headH * 0.02f), 2f)
        }
        NoseStyle.PIGGY -> {
            drawOval(Color(0xFFFF8A80), Offset(cx - headW * 0.11f, ny - headH * 0.05f), Size(headW * 0.22f, headH * 0.11f))
            drawCircle(Color(0xFF880E4F), headW * 0.028f, Offset(cx - headW * 0.04f, ny))
            drawCircle(Color(0xFF880E4F), headW * 0.028f, Offset(cx + headW * 0.04f, ny))
        }
        NoseStyle.CLASSIC -> {
            drawLine(Color.Black.copy(alpha = 0.32f), Offset(cx, ny - headH * 0.05f), Offset(cx + headW * 0.04f, ny + headH * 0.04f), 3f, StrokeCap.Round)
        }
        NoseStyle.BUTTON -> {
            drawCircle(Color.Black.copy(alpha = 0.22f), headW * 0.045f, Offset(cx, ny))
        }
    }
}

private fun DrawScope.drawMouth(style: MouthStyle, cx: Float, my: Float, headW: Float, headH: Float) {
    val mw = headW * 0.28f
    when (style) {
        MouthStyle.SHOCKED -> {
            drawOval(Color(0xFF4A141C), Offset(cx - mw * 0.4f, my - headH * 0.06f), Size(mw * 0.8f, headH * 0.13f))
        }
        MouthStyle.TONGUE -> {
            drawArc(Color(0xFF4A141C), 0f, 180f, true, Offset(cx - mw, my - headH * 0.05f), Size(mw * 2f, headH * 0.14f))
            drawOval(Color(0xFFFF5277), Offset(cx - mw * 0.35f, my + headH * 0.02f), Size(mw * 0.7f, headH * 0.12f))
        }
        MouthStyle.BUCK_TEETH -> {
            drawArc(Color(0xFF4A141C), 0f, 180f, true, Offset(cx - mw, my - headH * 0.04f), Size(mw * 2f, headH * 0.12f))
            drawRect(Color.White, Offset(cx - mw * 0.28f, my), Size(mw * 0.26f, headH * 0.07f))
            drawRect(Color.White, Offset(cx + mw * 0.02f, my), Size(mw * 0.26f, headH * 0.07f))
        }
        MouthStyle.GRILLZ -> {
            drawRoundRect(Color(0xFFFFD54F), Offset(cx - mw, my - headH * 0.03f), Size(mw * 2f, headH * 0.09f), CornerRadius(8f, 8f))
            drawLine(Color(0xFF8D6E63), Offset(cx, my - headH * 0.03f), Offset(cx, my + headH * 0.06f), 2f)
        }
        MouthStyle.SMIRK -> {
            drawLine(Color(0xFF3E2723), Offset(cx - mw * 0.7f, my + 2f), Offset(cx + mw * 0.8f, my - 5f), 4f, StrokeCap.Round)
        }
        MouthStyle.GRIN -> {
            drawArc(Color.White, 0f, 180f, true, Offset(cx - mw, my - headH * 0.05f), Size(mw * 2f, headH * 0.15f))
            drawArc(Color(0xFF3E2723), 0f, 180f, false, Offset(cx - mw, my - headH * 0.05f), Size(mw * 2f, headH * 0.15f), style = Stroke(2.5f))
        }
    }
}

private fun DrawScope.drawFacialHair(style: FacialHairStyle, color: Color, cx: Float, cy: Float, headW: Float, headH: Float) {
    when (style) {
        FacialHairStyle.NONE -> {}
        FacialHairStyle.HANDLEBAR -> {
            drawOval(color, Offset(cx - headW * 0.28f, cy + headH * 0.12f), Size(headW * 0.28f, headH * 0.09f))
            drawOval(color, Offset(cx, cy + headH * 0.12f), Size(headW * 0.28f, headH * 0.09f))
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

private fun DrawScope.drawFrontHair(style: HairStyle, color: Color, cx: Float, cy: Float, headW: Float, headH: Float) {
    when (style) {
        HairStyle.BALD -> {
            // Glossy shine on bald head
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
            drawRoundRect(
                color = color,
                topLeft = Offset(cx - headW * 0.13f, cy - headH * 0.78f),
                size = Size(headW * 0.26f, headH * 0.45f),
                cornerRadius = CornerRadius(14f, 14f)
            )
        }
        HairStyle.POMPADOUR -> {
            drawOval(
                color = color,
                topLeft = Offset(cx - headW * 0.42f, cy - headH * 0.66f),
                size = Size(headW * 0.96f, headH * 0.42f)
            )
        }
        HairStyle.BOB, HairStyle.LONG, HairStyle.PIGTAILS, HairStyle.MULLET -> {
            drawArc(
                color = color,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - headW * 0.52f, cy - headH * 0.56f),
                size = Size(headW * 1.04f, headH * 0.54f)
            )
        }
        HairStyle.AFRO -> {}
    }
}

private fun DrawScope.drawEyewear(style: EyewearStyle, cx: Float, ey: Float, headW: Float, headH: Float) {
    val sep = headW * 0.21f
    val lw = headW * 0.28f
    val lh = headH * 0.16f
    when (style) {
        EyewearStyle.NONE -> {}
        EyewearStyle.THUG_SHADES -> {
            drawRect(Color(0xFF111111), Offset(cx - sep - lw * 0.55f, ey - lh * 0.5f), Size(lw * 1.1f, lh))
            drawRect(Color(0xFF111111), Offset(cx + sep - lw * 0.55f, ey - lh * 0.5f), Size(lw * 1.1f, lh))
            drawRect(Color(0xFF111111), Offset(cx - sep, ey - lh * 0.5f), Size(sep * 2f, lh * 0.35f))
            drawLine(Color.White, Offset(cx - sep - lw * 0.2f, ey - lh * 0.2f), Offset(cx - sep + lw * 0.1f, ey + lh * 0.2f), 2.5f)
            drawLine(Color.White, Offset(cx + sep - lw * 0.2f, ey - lh * 0.2f), Offset(cx + sep + lw * 0.1f, ey + lh * 0.2f), 2.5f)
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
            drawRoundRect(
                color = Color(0xFF263238),
                topLeft = Offset(cx - headW * 0.46f, ey - lh * 0.65f),
                size = Size(headW * 0.92f, lh * 1.4f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = Color(0xFF00E5FF).copy(alpha = 0.7f),
                topLeft = Offset(cx - headW * 0.36f, ey - lh * 0.35f),
                size = Size(headW * 0.72f, lh * 0.75f),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }
        EyewearStyle.GLASSES_3D -> {
            drawRect(Color.White, Offset(cx - headW * 0.42f, ey - lh * 0.55f), Size(headW * 0.84f, lh * 1.1f), style = Stroke(3f))
            drawRect(Color(0xFFE53935).copy(alpha = 0.75f), Offset(cx - sep - lw * 0.45f, ey - lh * 0.45f), Size(lw * 0.9f, lh * 0.9f))
            drawRect(Color(0xFF29B6F6).copy(alpha = 0.75f), Offset(cx + sep - lw * 0.45f, ey - lh * 0.45f), Size(lw * 0.9f, lh * 0.9f))
        }
    }
}

private fun DrawScope.drawHat(style: HatStyle, accent: Color, cx: Float, hy: Float, headW: Float, headH: Float) {
    when (style) {
        HatStyle.NONE -> {}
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
