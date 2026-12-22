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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform

/**
 * Full-body & headshot expressive funny avatar renderer using Jetpack Compose Canvas.
 * Supports two-segment articulated limbs, per-joint skeletal animation frames,
 * dynamic facial expression overrides/blinking, nostalgic Iranian & classic vehicles,
 * rich backdrops, face-effect sticker objects, hairstyles, scarves, mustaches, eyewear, outfits, and props.
 */
@Composable
fun FunnyAvatarCanvas(
    config: AvatarConfig,
    modifier: Modifier = Modifier,
    headOnly: Boolean = false,
    poseOverride: AvatarPose? = null,
    animFrame: AvatarAnimFrame? = null
) {
    val activeConfig = if (poseOverride != null) config.copy(pose = poseOverride) else config
    Canvas(modifier = modifier) {
        if (headOnly) {
            drawHeadOnly(activeConfig, animFrame)
        } else {
            drawFullBody(activeConfig, animFrame)
        }
    }
}

private fun skinColorAt(idx: Int): Color =
    AvatarPalettes.skinTones[idx.coerceIn(0, AvatarPalettes.skinTones.lastIndex)]

private fun hairColorAt(idx: Int): Color =
    AvatarPalettes.hairColors[idx.coerceIn(0, AvatarPalettes.hairColors.lastIndex)]

private fun outfitColorAt(idx: Int): Color =
    AvatarPalettes.outfitColors[idx.coerceIn(0, AvatarPalettes.outfitColors.lastIndex)]

private fun vehicleColorAt(idx: Int): Color =
    AvatarPalettes.vehicleColors[idx.coerceIn(0, AvatarPalettes.vehicleColors.lastIndex)]

internal fun DrawScope.drawAvatarTwinBust(
    cfg: AvatarConfig,
    skinTint: Color? = null,
    skinTintAlpha: Float = 0f,
    blushBoost: Float = 0f,
    headTiltDeg: Float = 0f,
    hideEyewearForEyes: Boolean = false,
    animFrame: AvatarAnimFrame? = null
) {
    val s = minOf(size.width, size.height)
    val cx = size.width / 2f
    val f = animFrame ?: AvatarAnimFrame()
    val headW = s * 0.56f * (0.88f + cfg.weightScale.coerceIn(0.74f, 1.38f) * 0.12f)
    val headH = s * 0.58f
    val headCy = size.height * 0.54f + f.headNodY * size.height
    val primary = outfitColorAt(cfg.outfitPrimaryIndex)
    withTransform({
        if (f.squashX != 1f || f.squashY != 1f || f.breathScale != 1f) {
            scale(f.squashX * f.breathScale, f.squashY * f.breathScale, pivot = Offset(cx, size.height * 0.92f))
        }
    }) {
        drawOval(
            color = primary,
            topLeft = Offset(cx - headW * 0.80f, headCy + headH * 0.42f),
            size = Size(headW * 1.6f, headH * 0.85f)
        )
        drawOval(
            color = Color.White.copy(alpha = 0.14f),
            topLeft = Offset(cx - headW * 0.55f, headCy + headH * 0.46f),
            size = Size(headW * 0.72f, headH * 0.24f)
        )
        withTransform({
            val tilt = headTiltDeg + f.headTiltDelta
            if (tilt != 0f) rotate(tilt, pivot = Offset(cx, headCy))
        }) {
            drawHead(
                cfg = cfg,
                cx = cx,
                cy = headCy,
                headW = headW,
                headH = headH,
                skinTint = skinTint,
                skinTintAlpha = skinTintAlpha,
                blushBoost = (blushBoost + f.blushBoost).coerceIn(0f, 0.70f),
                hideEyewearForEyes = hideEyewearForEyes,
                animFrame = animFrame
            )
        }
    }
}

private fun DrawScope.drawHeadOnly(cfg: AvatarConfig, animFrame: AvatarAnimFrame? = null) {
    val s = minOf(size.width, size.height)
    val cx = size.width / 2f
    val headW = s * 0.54f * (0.86f + cfg.weightScale.coerceIn(0.74f, 1.38f) * 0.14f)
    val headH = s * 0.58f
    val headCy = size.height * 0.56f + (animFrame?.headNodY ?: 0f) * size.height
    val primary = outfitColorAt(cfg.outfitPrimaryIndex)
    drawOval(
        color = primary,
        topLeft = Offset(cx - headW * 0.85f, headCy + headH * 0.42f),
        size = Size(headW * 1.7f, headH * 0.9f)
    )
    withTransform({
        val tilt = animFrame?.headTiltDelta ?: 0f
        if (tilt != 0f) rotate(tilt, pivot = Offset(cx, headCy))
    }) {
        drawHead(cfg, cx, headCy, headW, headH, animFrame = animFrame)
    }
}

private fun DrawScope.drawFullBody(cfg: AvatarConfig, animFrame: AvatarAnimFrame? = null) {
    val w = size.width
    val h = size.height
    val groundY = h * 0.93f
    val f = animFrame ?: AvatarAnimFrame()

    // 1. Optional nostalgic backdrop
    drawAvatarBackdrop(cfg.backdrop, groundY)

    // 2. Optional iconic vehicle rendered behind/beside character with live suspension & spinning wheels
    val hasVehicle = cfg.vehicle != VehicleStyle.NONE
    if (hasVehicle) {
        drawAvatarVehicle(
            style = cfg.vehicle,
            bodyColor = vehicleColorAt(cfg.vehicleColorIndex),
            groundY = groundY,
            bounceY = f.vehicleBounceY,
            wheelSpinRad = f.wheelSpinRad,
            showExhaustPuff = f.showExhaustPuff
        )
    }

    val baseRig = rigForPose(cfg.pose)
    val leftArmAngles = LimbAngles(baseRig.leftArm.upperDeg + f.leftArmUpperDelta, baseRig.leftArm.lowerDeg + f.leftArmLowerDelta)
    val rightArmAngles = LimbAngles(baseRig.rightArm.upperDeg + f.rightArmUpperDelta, baseRig.rightArm.lowerDeg + f.rightArmLowerDelta)
    val leftLegAngles = LimbAngles(baseRig.leftLeg.upperDeg + f.leftLegUpperDelta, baseRig.leftLeg.lowerDeg + f.leftLegLowerDelta)
    val rightLegAngles = LimbAngles(baseRig.rightLeg.upperDeg + f.rightLegUpperDelta, baseRig.rightLeg.lowerDeg + f.rightLegLowerDelta)

    val hScale = cfg.heightScale.coerceIn(0.75f, 1.3f)
    val wScale = cfg.weightScale.coerceIn(0.74f, 1.38f)

    // Shift character slightly forward-left when posing next to a classic vehicle
    val cx = w * (if (hasVehicle) 0.34f else 0.50f) + (baseRig.bodyOffsetX + f.bodyBobX) * w
    val charScale = if (hasVehicle) 0.86f else 1.0f

    val skin = skinColorAt(cfg.skinIndex)
    val primary = outfitColorAt(cfg.outfitPrimaryIndex)
    val accent = outfitColorAt(cfg.outfitAccentIndex)

    val totalHeight = h * 0.80f * charScale * (0.76f + 0.24f * hScale)
    val topY = groundY - totalHeight + (baseRig.bodyOffsetY + f.bodyBobY) * h

    // Ground contact shadow shrinks slightly when jumping
    val jumpLift = (-(baseRig.bodyOffsetY + f.bodyBobY)).coerceAtLeast(0f)
    val shadowScale = (1f - jumpLift * 2.2f).coerceIn(0.60f, 1f)
    drawOval(
        color = Color.Black.copy(alpha = 0.24f * shadowScale),
        topLeft = Offset(cx - w * 0.21f * wScale * charScale * shadowScale, groundY - h * 0.024f),
        size = Size(w * 0.42f * wScale * charScale * shadowScale, h * 0.048f * shadowScale)
    )

    withTransform({
        if (f.squashX != 1f || f.squashY != 1f) {
            scale(f.squashX, f.squashY, pivot = Offset(cx, groundY))
        }
    }) {
    val headH = totalHeight * 0.275f
    val headW = headH * (0.92f * (0.85f + wScale * 0.15f))
    val headCy = topY + headH * 0.58f + f.headNodY * h

    val shoulderW = when (cfg.sex) {
        AvatarSex.MALE -> totalHeight * 0.20f * wScale
        AvatarSex.FEMALE -> totalHeight * 0.165f * wScale
        AvatarSex.ROBOT -> totalHeight * 0.215f * wScale
        AvatarSex.ALIEN -> totalHeight * 0.15f * wScale
    } * f.breathScale
    val waistW = when (cfg.sex) {
        AvatarSex.FEMALE -> shoulderW * (0.74f + (wScale - 1f).coerceAtLeast(0f) * 0.38f)
        else -> shoulderW * (0.88f + (wScale - 1f).coerceAtLeast(0f) * 0.35f)
    }

    val neckTop = headCy + headH * 0.44f
    val torsoTop = neckTop + totalHeight * 0.03f
    val torsoH = totalHeight * 0.32f
    val torsoBottom = torsoTop + torsoH
    val legTotal = (groundY - torsoBottom) * 0.90f
    val legW = (waistW * 0.40f).coerceAtLeast(w * 0.042f)

    // Back cape or long coat
    if (cfg.topStyle == TopStyle.SUPERHERO || cfg.topStyle == TopStyle.WIZARD_ROBE || cfg.topStyle == TopStyle.FLORAL_TUNIC) {
        val capeColor = when (cfg.topStyle) {
            TopStyle.SUPERHERO -> Color(0xFFD32F2F)
            TopStyle.FLORAL_TUNIC -> primary.copy(alpha = 0.94f)
            else -> accent
        }
        val capeSway = f.torsoTiltDelta * 1.4f
        val capePath = Path().apply {
            moveTo(cx - shoulderW * 0.85f, torsoTop)
            lineTo(cx + shoulderW * 0.85f, torsoTop)
            lineTo(cx + shoulderW * 1.28f + capeSway, torsoBottom + legTotal * (if (cfg.topStyle == TopStyle.FLORAL_TUNIC) 0.52f else 0.82f))
            lineTo(cx - shoulderW * 1.28f + capeSway, torsoBottom + legTotal * (if (cfg.topStyle == TopStyle.FLORAL_TUNIC) 0.52f else 0.82f))
            close()
        }
        drawPath(capePath, capeColor)
        if (cfg.topStyle == TopStyle.FLORAL_TUNIC) {
            for (i in -1..1) {
                drawCircle(accent.copy(alpha = 0.85f), shoulderW * 0.14f, Offset(cx + i * shoulderW * 0.65f, torsoBottom + legTotal * 0.34f))
                drawCircle(Color(0xFFFFF59D), shoulderW * 0.055f, Offset(cx + i * shoulderW * 0.65f, torsoBottom + legTotal * 0.34f))
            }
        }
    }

    // Two-segment articulated legs & bottoms
    val pantsColor = when (cfg.bottomStyle) {
        BottomStyle.JEANS -> Color(0xFF28558A)
        BottomStyle.BAGGY_90S -> Color(0xFF396B9D)
        BottomStyle.SPACE_LEGS -> Color(0xFFE0E7EF)
        BottomStyle.CARGO -> Color(0xFF5D6D47)
        BottomStyle.CLASSIC_SLACKS -> Color(0xFF37474F)
        BottomStyle.BELL_BOTTOMS -> accent.copy(alpha = 0.95f)
        else -> accent.copy(alpha = 0.90f)
    }
    val hipY = torsoBottom - 4f
    val leftHip = Offset(cx - waistW * 0.42f, hipY)
    val rightHip = Offset(cx + waistW * 0.42f, hipY)
    val isShorts = cfg.bottomStyle == BottomStyle.SHORTS || cfg.bottomStyle == BottomStyle.SKIRT || cfg.bottomStyle == BottomStyle.PLEATED_SKIRT
    val isBell = cfg.bottomStyle == BottomStyle.BELL_BOTTOMS

    val leftAnkle = drawArticulatedLeg(leftHip, legTotal * 0.50f, legTotal * 0.48f, legW, leftLegAngles, pantsColor, skin, isShorts, isBell)
    val rightAnkle = drawArticulatedLeg(rightHip, legTotal * 0.50f, legTotal * 0.48f, legW, rightLegAngles, pantsColor, skin, isShorts, isBell)

    drawArticulatedShoe(cfg.shoeStyle, accent, leftAnkle, legW, faceRight = true)
    drawArticulatedShoe(cfg.shoeStyle, accent, rightAnkle, legW, faceRight = true)

    // Pleated or classic skirt overlay
    if (cfg.bottomStyle == BottomStyle.SKIRT || cfg.bottomStyle == BottomStyle.PLEATED_SKIRT) {
        val skirtPath = Path().apply {
            moveTo(cx - waistW * 0.95f, torsoBottom - 4f)
            lineTo(cx + waistW * 0.95f, torsoBottom - 4f)
            lineTo(cx + waistW * 1.48f, torsoBottom + legTotal * 0.54f)
            lineTo(cx - waistW * 1.48f, torsoBottom + legTotal * 0.54f)
            close()
        }
        drawPath(skirtPath, pantsColor)
        drawPath(skirtPath, Color(0xFF231F20).copy(alpha = 0.25f), style = Stroke(2f))
        if (cfg.bottomStyle == BottomStyle.PLEATED_SKIRT) {
            for (i in -2..2) {
                drawLine(Color.Black.copy(alpha = 0.16f), Offset(cx + i * waistW * 0.34f, torsoBottom), Offset(cx + i * waistW * 0.50f, torsoBottom + legTotal * 0.52f), 2f)
            }
        }
    }

    // Upper body group with dynamic torso tilt
    withTransform({
        val tilt = baseRig.torsoTiltDeg + f.torsoTiltDelta
        if (tilt != 0f) rotate(tilt, pivot = Offset(cx, torsoBottom))
    }) {
        drawRect(skin.copy(alpha = 0.94f), Offset(cx - headW * 0.16f, neckTop - 4f), Size(headW * 0.32f, totalHeight * 0.065f))
        drawRect(Color.Black.copy(alpha = 0.10f), Offset(cx - headW * 0.16f, neckTop - 2f), Size(headW * 0.32f, totalHeight * 0.022f))

        val armW = (shoulderW * 0.28f).coerceAtLeast(w * 0.036f)
        val armHalf = torsoH * 0.46f
        val isShortSleeve = cfg.topStyle == TopStyle.CROP_TOP || cfg.topStyle == TopStyle.TSHIRT || cfg.topStyle == TopStyle.RETRO_POLO || cfg.topStyle == TopStyle.HAWAIIAN
        val upperSleeve = when (cfg.topStyle) {
            TopStyle.TUXEDO -> Color(0xFF1B2430)
            TopStyle.ASTRONAUT -> Color(0xFFECEFF1)
            TopStyle.LEATHER_JACKET -> Color(0xFF262A2F)
            TopStyle.DENIM_JACKET -> Color(0xFF396B9D)
            else -> primary
        }
        val lowerSleeve = if (isShortSleeve) skin else upperSleeve

        val leftShoulder = Offset(cx - shoulderW * 0.92f, torsoTop + armW * 0.45f)
        val rightShoulder = Offset(cx + shoulderW * 0.92f, torsoTop + armW * 0.45f)

        drawArticulatedArm(
            shoulder = leftShoulder,
            upperLen = armHalf,
            lowerLen = armHalf * 0.94f,
            thickness = armW,
            angles = leftArmAngles,
            upperColor = upperSleeve,
            lowerColor = lowerSleeve,
            skinColor = skin,
            peaceFingers = baseRig.leftPeaceFingers
        )

        drawTorsoOutfit(cfg, cx, torsoTop, torsoH, shoulderW, waistW, skin, primary, accent)

        val rightHand = drawArticulatedArm(
            shoulder = rightShoulder,
            upperLen = armHalf,
            lowerLen = armHalf * 0.94f,
            thickness = armW,
            angles = rightArmAngles,
            upperColor = upperSleeve,
            lowerColor = lowerSleeve,
            skinColor = skin,
            pointFinger = baseRig.rightPointFinger
        )

        if (cfg.handProp != HandPropStyle.NONE) {
            withTransform({
                if (f.propSwingDeg != 0f) rotate(f.propSwingDeg, pivot = rightHand)
            }) {
                drawHandProp(cfg.handProp, rightHand, armW)
            }
        }

        // Dynamic head tilt & nod
        withTransform({
            val headTilt = baseRig.headTiltDeg + f.headTiltDelta
            if (headTilt != 0f) rotate(headTilt, pivot = Offset(cx, neckTop))
        }) {
            drawHead(cfg, cx, headCy, headW, headH, blushBoost = f.blushBoost, animFrame = f)
        }
    }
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
        drawRoundRect(skin, Offset(cx - waistW * 0.88f, torsoTop + effectiveTorsoH - 8f), Size(waistW * 1.76f, torsoH * 0.36f), CornerRadius(14f, 14f))
    }

    val topColor = when (cfg.topStyle) {
        TopStyle.TUXEDO -> Color(0xFF1B2430)
        TopStyle.ASTRONAUT -> Color(0xFFECEFF1)
        TopStyle.LEATHER_JACKET -> Color(0xFF262A2F)
        TopStyle.DENIM_JACKET -> Color(0xFF396B9D)
        else -> primary
    }

    val bodyPath = Path().apply {
        moveTo(cx - shoulderW, torsoTop)
        lineTo(cx + shoulderW, torsoTop)
        lineTo(cx + waistW, torsoTop + effectiveTorsoH)
        lineTo(cx - waistW, torsoTop + effectiveTorsoH)
        close()
    }
    drawPath(bodyPath, topColor)
    // Soft 2.5D shoulder highlight & bottom shadow band for storybook polish
    val sheenPath = Path().apply {
        moveTo(cx - shoulderW * 0.90f, torsoTop + 2f)
        lineTo(cx + shoulderW * 0.40f, torsoTop + 2f)
        lineTo(cx - waistW * 0.12f, torsoTop + effectiveTorsoH * 0.72f)
        lineTo(cx - waistW * 0.90f, torsoTop + effectiveTorsoH * 0.42f)
        close()
    }
    drawPath(sheenPath, Color.White.copy(alpha = 0.11f))
    drawPath(bodyPath, Color(0xFF231F20).copy(alpha = 0.28f), style = Stroke(2.2f, join = StrokeJoin.Round))

    if (cfg.weightScale > 1.08f) {
        drawOval(topColor, Offset(cx - waistW * 1.08f, torsoTop + effectiveTorsoH * 0.25f), Size(waistW * 2.16f, effectiveTorsoH * 0.78f))
    }

    when (cfg.topStyle) {
        TopStyle.HOODIE -> {
            drawRoundRect(accent.copy(alpha = 0.85f), Offset(cx - waistW * 0.55f, torsoTop + effectiveTorsoH * 0.58f), Size(waistW * 1.1f, effectiveTorsoH * 0.30f), CornerRadius(12f, 12f))
            drawLine(Color.White, Offset(cx - shoulderW * 0.16f, torsoTop + 6f), Offset(cx - shoulderW * 0.16f, torsoTop + effectiveTorsoH * 0.36f), 3f)
            drawLine(Color.White, Offset(cx + shoulderW * 0.16f, torsoTop + 6f), Offset(cx + shoulderW * 0.16f, torsoTop + effectiveTorsoH * 0.36f), 3f)
        }
        TopStyle.TUXEDO -> {
            val vPath = Path().apply {
                moveTo(cx - shoulderW * 0.3f, torsoTop)
                lineTo(cx + shoulderW * 0.3f, torsoTop)
                lineTo(cx, torsoTop + effectiveTorsoH * 0.55f)
                close()
            }
            drawPath(vPath, Color.White)
            drawCircle(accent, shoulderW * 0.11f, Offset(cx, torsoTop + 14f))
        }
        TopStyle.LEATHER_JACKET -> {
            drawLine(Color(0xFFCFD8DC), Offset(cx + shoulderW * 0.14f, torsoTop + 4f), Offset(cx - waistW * 0.14f, torsoTop + effectiveTorsoH - 4f), 3.2f)
            drawRect(Color.White.copy(alpha = 0.88f), Offset(cx - shoulderW * 0.22f, torsoTop), Size(shoulderW * 0.44f, effectiveTorsoH * 0.30f))
        }
        TopStyle.DENIM_JACKET -> {
            drawLine(Color(0xFFFFD54F), Offset(cx, torsoTop), Offset(cx, torsoTop + effectiveTorsoH), 2.5f)
            drawRect(Color(0xFF284F75), Offset(cx - shoulderW * 0.58f, torsoTop + effectiveTorsoH * 0.28f), Size(shoulderW * 0.36f, effectiveTorsoH * 0.24f))
            drawRect(Color(0xFF284F75), Offset(cx + shoulderW * 0.22f, torsoTop + effectiveTorsoH * 0.28f), Size(shoulderW * 0.36f, effectiveTorsoH * 0.24f))
        }
        TopStyle.RETRO_POLO -> {
            drawRect(accent, Offset(cx - shoulderW * 0.96f, torsoTop + effectiveTorsoH * 0.34f), Size(shoulderW * 1.92f, effectiveTorsoH * 0.18f))
            drawLine(Color.White, Offset(cx, torsoTop), Offset(cx, torsoTop + effectiveTorsoH * 0.32f), 3f)
        }
        TopStyle.EMBROIDERED_SHIRT -> {
            drawRect(accent.copy(alpha = 0.85f), Offset(cx - shoulderW * 0.28f, torsoTop + 4f), Size(shoulderW * 0.56f, effectiveTorsoH * 0.62f))
            for (i in 0..3) {
                drawCircle(Color(0xFFFFF59D), shoulderW * 0.06f, Offset(cx, torsoTop + effectiveTorsoH * (0.14f + i * 0.13f)))
            }
        }
        TopStyle.CARDIGAN -> {
            drawRect(Color(0xFFF5ECE0), Offset(cx - shoulderW * 0.26f, torsoTop), Size(shoulderW * 0.52f, effectiveTorsoH))
            for (i in 0..2) {
                drawCircle(Color(0xFF3E2723), shoulderW * 0.055f, Offset(cx - shoulderW * 0.34f, torsoTop + effectiveTorsoH * (0.28f + i * 0.24f)))
            }
        }
        TopStyle.PUFFER_JACKET -> {
            for (i in 1..3) {
                val qy = torsoTop + effectiveTorsoH * (i * 0.25f)
                drawLine(Color.Black.copy(alpha = 0.16f), Offset(cx - shoulderW * 0.9f, qy), Offset(cx + shoulderW * 0.9f, qy), 2.5f)
            }
            drawLine(Color.White, Offset(cx, torsoTop), Offset(cx, torsoTop + effectiveTorsoH), 3f)
        }
        TopStyle.HAWAIIAN -> {
            listOf(
                Offset(cx - waistW * 0.4f, torsoTop + effectiveTorsoH * 0.32f),
                Offset(cx + waistW * 0.35f, torsoTop + effectiveTorsoH * 0.65f),
                Offset(cx - waistW * 0.15f, torsoTop + effectiveTorsoH * 0.78f)
            ).forEach { center ->
                drawCircle(accent, shoulderW * 0.16f, center)
                drawCircle(Color.Yellow, shoulderW * 0.06f, center)
            }
        }
        TopStyle.SUPERHERO -> {
            drawCircle(accent, shoulderW * 0.28f, Offset(cx, torsoTop + effectiveTorsoH * 0.36f))
            drawCircle(Color.Yellow, shoulderW * 0.14f, Offset(cx, torsoTop + effectiveTorsoH * 0.36f))
        }
        TopStyle.TRACKSUIT -> drawLine(Color.White, Offset(cx, torsoTop), Offset(cx, torsoTop + effectiveTorsoH), 4f)
        TopStyle.ASTRONAUT -> {
            drawRect(accent, Offset(cx - shoulderW * 0.4f, torsoTop + effectiveTorsoH * 0.24f), Size(shoulderW * 0.8f, effectiveTorsoH * 0.28f))
            drawCircle(Color(0xFF4CAF50), shoulderW * 0.08f, Offset(cx - shoulderW * 0.2f, torsoTop + effectiveTorsoH * 0.38f))
            drawCircle(Color(0xFFE53935), shoulderW * 0.08f, Offset(cx + shoulderW * 0.2f, torsoTop + effectiveTorsoH * 0.38f))
        }
        else -> Unit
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
    hideEyewearForEyes: Boolean = false,
    animFrame: AvatarAnimFrame? = null
) {
    val skin = skinColorAt(cfg.skinIndex)
    val hairColor = hairColorAt(cfg.hairColorIndex)
    val headOutline = Color(0xFF231F20).copy(alpha = 0.24f)

    val activeEyes = animFrame?.eyeOverride ?: cfg.eyeStyle
    val activeBrows = animFrame?.eyebrowOverride ?: cfg.eyebrowStyle
    val activeMouth = animFrame?.mouthOverride ?: cfg.mouthStyle
    val blink = animFrame?.eyeBlink ?: 0f
    val pupilX = animFrame?.pupilShiftX ?: 0f
    val pupilY = animFrame?.pupilShiftY ?: 0f

    drawBackHair(cfg.hairStyle, hairColor, cx, cy, headW, headH)

    if (cfg.sex == AvatarSex.ALIEN) {
        drawLine(skin, Offset(cx - headW * 0.25f, cy - headH * 0.45f), Offset(cx - headW * 0.42f, cy - headH * 0.72f), 4f)
        drawLine(skin, Offset(cx + headW * 0.25f, cy - headH * 0.45f), Offset(cx + headW * 0.42f, cy - headH * 0.72f), 4f)
        drawCircle(Color(0xFF00E676), headW * 0.09f, Offset(cx - headW * 0.42f, cy - headH * 0.72f))
        drawCircle(Color(0xFF00E676), headW * 0.09f, Offset(cx + headW * 0.42f, cy - headH * 0.72f))
    } else {
        drawCircle(skin, headW * 0.13f, Offset(cx - headW * 0.49f, cy + headH * 0.04f))
        drawCircle(skin, headW * 0.13f, Offset(cx + headW * 0.49f, cy + headH * 0.04f))
        if (cfg.sex == AvatarSex.FEMALE) {
            drawCircle(Color(0xFFFFD54F), headW * 0.055f, Offset(cx - headW * 0.50f, cy + headH * 0.16f), style = Stroke(2.2f))
            drawCircle(Color(0xFFFFD54F), headW * 0.055f, Offset(cx + headW * 0.50f, cy + headH * 0.16f), style = Stroke(2.2f))
        }
    }

    if (cfg.sex == AvatarSex.ROBOT) {
        drawRoundRect(skin, Offset(cx - headW * 0.5f, cy - headH * 0.5f), Size(headW, headH), CornerRadius(headW * 0.18f, headW * 0.18f))
        drawRoundRect(headOutline, Offset(cx - headW * 0.5f, cy - headH * 0.5f), Size(headW, headH), CornerRadius(headW * 0.18f, headW * 0.18f), style = Stroke(2.2f))
    } else {
        drawOval(skin, Offset(cx - headW * 0.5f, cy - headH * 0.5f), Size(headW, headH))
        drawOval(headOutline, Offset(cx - headW * 0.5f, cy - headH * 0.5f), Size(headW, headH), style = Stroke(2.2f))
    }

    drawOval(Color.White.copy(alpha = 0.16f), Offset(cx - headW * 0.26f, cy - headH * 0.37f), Size(headW * 0.32f, headH * 0.15f))
    // Subtle chin depth shadow for softer 2.5D head volume
    drawArc(
        color = Color(0xFF5D4037).copy(alpha = 0.09f),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(cx - headW * 0.46f, cy - headH * 0.42f),
        size = Size(headW * 0.92f, headH * 0.88f),
        style = Stroke(width = headW * 0.06f, cap = StrokeCap.Round)
    )

    if (skinTint != null && skinTintAlpha > 0f) {
        if (cfg.sex == AvatarSex.ROBOT) {
            drawRoundRect(skinTint.copy(alpha = skinTintAlpha.coerceIn(0f, 0.55f)), Offset(cx - headW * 0.5f, cy - headH * 0.5f), Size(headW, headH), CornerRadius(headW * 0.18f, headW * 0.18f))
        } else {
            drawOval(skinTint.copy(alpha = skinTintAlpha.coerceIn(0f, 0.55f)), Offset(cx - headW * 0.5f, cy - headH * 0.5f), Size(headW, headH))
        }
    }

    val baseBlush = if (cfg.sex == AvatarSex.FEMALE || cfg.weightScale > 1.15f) 0.28f else 0.08f
    val totalBlush = (baseBlush + blushBoost).coerceIn(0f, 0.65f)
    if (totalBlush > 0f) {
        val cheekR = headW * (0.115f + blushBoost * 0.055f)
        drawCircle(Color(0xFFFF4F79).copy(alpha = totalBlush * 0.50f), cheekR * 1.28f, Offset(cx - headW * 0.28f, cy + headH * 0.11f))
        drawCircle(Color(0xFFFF4F79).copy(alpha = totalBlush * 0.50f), cheekR * 1.28f, Offset(cx + headW * 0.28f, cy + headH * 0.11f))
        drawCircle(Color(0xFFFF4F79).copy(alpha = totalBlush * 0.82f), cheekR * 0.82f, Offset(cx - headW * 0.28f, cy + headH * 0.11f))
        drawCircle(Color(0xFFFF4F79).copy(alpha = totalBlush * 0.82f), cheekR * 0.82f, Offset(cx + headW * 0.28f, cy + headH * 0.11f))
    }

    // Smooth progressive eyelid blinking instead of abrupt snapping!
    drawEyes(activeEyes, cx, cy - headH * 0.08f, headW, headH, pupilX, pupilY, blink = blink, skinColor = skin)
    drawEyebrows(activeBrows, hairColor, cx, cy - headH * 0.22f, headW, headH)
    drawNose(cfg.noseStyle, skin, cx, cy + headH * 0.06f, headW, headH)
    drawMouth(activeMouth, cx, cy + headH * 0.24f, headW, headH)
    drawFacialHair(cfg.facialHair, hairColor, cx, cy, headW, headH)
    drawFrontHair(cfg.hairStyle, hairColor, cx, cy, headW, headH)

    if (!hideEyewearForEyes) {
        drawEyewear(cfg.eyewear, cx, cy - headH * 0.08f, headW, headH)
    }
    drawHat(cfg.hat, outfitColorAt(cfg.outfitAccentIndex), cx, cy - headH * 0.44f, headW, headH)

    // Shared face-effect sticker object (user's chosen design effect OR animated sticker emotion FX!)
    val activeFx = animFrame?.fxOverlay ?: cfg.faceEffect
    if (activeFx != FaceEffectStyle.NONE) {
        drawFaceEffectOverlay(activeFx, cx, cy, headW, headH, animFrame?.fxPhase ?: 0.25f)
    }
}

private fun DrawScope.drawEyes(
    style: EyeStyle,
    cx: Float,
    ey: Float,
    headW: Float,
    headH: Float,
    pupilShiftX: Float = 0f,
    pupilShiftY: Float = 0f,
    blink: Float = 0f,
    skinColor: Color = Color(0xFFFFD1B3)
) {
    val sep = headW * 0.20f
    val r = headW * 0.095f
    val px = pupilShiftX * r * 0.9f
    val py = pupilShiftY * r * 0.9f
    if (blink >= 0.72f && style != EyeStyle.HEART && style != EyeStyle.LASER) {
        drawArc(Color(0xFF1F242D), 12f, 156f, false, Offset(cx - sep - r, ey - r * 0.35f), Size(r * 2f, r * 0.9f), style = Stroke(3.6f, cap = StrokeCap.Round))
        drawArc(Color(0xFF1F242D), 12f, 156f, false, Offset(cx + sep - r, ey - r * 0.35f), Size(r * 2f, r * 0.9f), style = Stroke(3.6f, cap = StrokeCap.Round))
        return
    }
    when (style) {
        EyeStyle.CYCLOPS -> {
            drawCircle(Color.White, r * 1.9f, Offset(cx, ey))
            drawCircle(Color(0xFF1F242D), r * 0.95f, Offset(cx + px, ey + py))
            drawCircle(Color.White, r * 0.3f, Offset(cx + px - r * 0.3f, ey + py - r * 0.3f))
        }
        EyeStyle.GOOGLY -> {
            drawCircle(Color.White, r * 1.35f, Offset(cx - sep, ey))
            drawCircle(Color.White, r * 1.35f, Offset(cx + sep, ey))
            drawCircle(Color.Black, r * 0.6f, Offset(cx - sep - r * 0.35f + px, ey - r * 0.25f + py))
            drawCircle(Color.Black, r * 0.6f, Offset(cx + sep + r * 0.35f - px, ey + r * 0.25f - py))
        }
        EyeStyle.WINK -> {
            drawCircle(Color.White, r, Offset(cx - sep, ey))
            drawCircle(Color(0xFF1F242D), r * 0.55f, Offset(cx - sep + px, ey + py))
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
        EyeStyle.SPARKLE_GLAM -> {
            for (side in listOf(-1f, 1f)) {
                val ex = cx + side * sep
                drawCircle(Color.White, r * 1.15f, Offset(ex, ey))
                drawCircle(Color(0xFF2B2420), r * 0.65f, Offset(ex + px, ey + py))
                drawCircle(Color.White, r * 0.28f, Offset(ex + px - r * 0.25f, ey + py - r * 0.28f))
                drawCircle(Color.White, r * 0.14f, Offset(ex + px + r * 0.24f, ey + py + r * 0.22f))
                drawLine(Color(0xFF1F242D), Offset(ex + side * r * 0.7f, ey - r * 0.4f), Offset(ex + side * r * 1.38f, ey - r * 0.85f), 2.8f, StrokeCap.Round)
            }
        }
        EyeStyle.SMUG_HALF -> {
            for (side in listOf(-1f, 1f)) {
                val ex = cx + side * sep
                drawCircle(Color.White, r, Offset(ex, ey))
                drawCircle(Color(0xFF1F242D), r * 0.56f, Offset(ex + r * 0.22f + px, ey + py))
                drawLine(Color(0xFF1F242D), Offset(ex - r, ey - r * 0.35f), Offset(ex + r, ey - r * 0.25f), 3.6f, StrokeCap.Round)
            }
        }
        EyeStyle.NORMAL -> {
            drawCircle(Color.White, r, Offset(cx - sep, ey))
            drawCircle(Color.White, r, Offset(cx + sep, ey))
            drawCircle(Color(0xFF1F242D), r * 0.56f, Offset(cx - sep + px, ey + py))
            drawCircle(Color(0xFF1F242D), r * 0.56f, Offset(cx + sep + px, ey + py))
            drawCircle(Color.White, r * 0.22f, Offset(cx - sep + px - r * 0.24f, ey + py - r * 0.24f))
            drawCircle(Color.White, r * 0.22f, Offset(cx + sep + px - r * 0.24f, ey + py - r * 0.24f))
            drawCircle(Color.White.copy(alpha = 0.65f), r * 0.10f, Offset(cx - sep + px + r * 0.20f, ey + py + r * 0.20f))
            drawCircle(Color.White.copy(alpha = 0.65f), r * 0.10f, Offset(cx + sep + px + r * 0.20f, ey + py + r * 0.20f))
        }
    }
    // Smooth descending upper eyelid curtain during partial blink (0.08..0.72)
    if (blink in 0.08f..0.72f && style != EyeStyle.SLEEPY && style != EyeStyle.HEART && style != EyeStyle.LASER) {
        val lidH = (r * 2.15f) * (blink / 0.72f)
        for (side in listOf(-1f, 1f)) {
            val ex = cx + side * sep
            drawRoundRect(
                color = skinColor,
                topLeft = Offset(ex - r * 1.15f, ey - r * 1.10f),
                size = Size(r * 2.30f, lidH),
                cornerRadius = CornerRadius(r * 0.4f, r * 0.4f)
            )
            drawLine(
                color = Color(0xFF1F242D),
                start = Offset(ex - r * 1.05f, ey - r * 1.10f + lidH),
                end = Offset(ex + r * 1.05f, ey - r * 1.10f + lidH),
                strokeWidth = 2.8f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawEyebrows(style: EyebrowStyle, color: Color, cx: Float, by: Float, headW: Float, headH: Float) {
    val sep = headW * 0.20f
    val bw = headW * 0.14f
    val stroke = (headW * 0.045f).coerceAtLeast(2.5f)
    when (style) {
        EyebrowStyle.UNIBROW -> drawLine(color, Offset(cx - sep - bw, by), Offset(cx + sep + bw, by), stroke * 1.25f, StrokeCap.Round)
        EyebrowStyle.CLASSIC_THICK -> {
            drawLine(color, Offset(cx - sep - bw * 1.08f, by), Offset(cx - sep + bw * 1.05f, by - 2f), stroke * 1.4f, StrokeCap.Round)
            drawLine(color, Offset(cx + sep - bw * 1.05f, by - 2f), Offset(cx + sep + bw * 1.08f, by), stroke * 1.4f, StrokeCap.Round)
        }
        EyebrowStyle.SCULPTED -> {
            drawArc(color, 195f, 150f, false, Offset(cx - sep - bw, by - 5f), Size(bw * 2.0f, bw * 1.1f), style = Stroke(stroke * 0.85f, cap = StrokeCap.Round))
            drawArc(color, 195f, 150f, false, Offset(cx + sep - bw, by - 5f), Size(bw * 2.0f, bw * 1.1f), style = Stroke(stroke * 0.85f, cap = StrokeCap.Round))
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
        NoseStyle.AQUILINE -> {
            val p = Path().apply {
                moveTo(cx - headW * 0.02f, ny - headH * 0.08f)
                quadraticTo(cx + headW * 0.11f, ny + headH * 0.01f, cx + headW * 0.02f, ny + headH * 0.06f)
            }
            drawPath(p, Color.Black.copy(alpha = 0.30f), style = Stroke(3.2f, cap = StrokeCap.Round))
        }
        NoseStyle.CLASSIC -> drawLine(Color.Black.copy(alpha = 0.32f), Offset(cx, ny - headH * 0.05f), Offset(cx + headW * 0.04f, ny + headH * 0.04f), 3f, StrokeCap.Round)
        NoseStyle.BUTTON -> drawCircle(Color.Black.copy(alpha = 0.22f), headW * 0.045f, Offset(cx, ny))
    }
}

private fun DrawScope.drawMouth(style: MouthStyle, cx: Float, my: Float, headW: Float, headH: Float) {
    val mw = headW * 0.28f
    when (style) {
        MouthStyle.SHOCKED -> drawOval(Color(0xFF4A141C), Offset(cx - mw * 0.4f, my - headH * 0.06f), Size(mw * 0.8f, headH * 0.13f))
        MouthStyle.WHISTLE -> drawCircle(Color(0xFF4A141C), mw * 0.26f, Offset(cx + mw * 0.18f, my))
        MouthStyle.KISS_POUT -> {
            drawOval(Color(0xFFE91E63), Offset(cx - mw * 0.42f, my - headH * 0.04f), Size(mw * 0.84f, headH * 0.09f))
            drawLine(Color(0xFF880E4F), Offset(cx - mw * 0.38f, my), Offset(cx + mw * 0.38f, my), 1.8f)
        }
        MouthStyle.LAUGH_WIDE -> {
            drawArc(Color(0xFF3E1019), 0f, 180f, true, Offset(cx - mw * 1.15f, my - headH * 0.06f), Size(mw * 2.3f, headH * 0.21f))
            drawRoundRect(Color.White, Offset(cx - mw * 0.88f, my - headH * 0.05f), Size(mw * 1.76f, headH * 0.055f), CornerRadius(5f, 5f))
            drawOval(Color(0xFFFF5277), Offset(cx - mw * 0.48f, my + headH * 0.045f), Size(mw * 0.96f, headH * 0.085f))
            drawArc(Color(0xFF231F20).copy(alpha = 0.28f), 0f, 180f, false, Offset(cx - mw * 1.15f, my - headH * 0.06f), Size(mw * 2.3f, headH * 0.21f), style = Stroke(2.2f))
        }
        MouthStyle.TONGUE -> {
            drawArc(Color(0xFF3E1019), 0f, 180f, true, Offset(cx - mw, my - headH * 0.05f), Size(mw * 2f, headH * 0.14f))
            drawOval(Color(0xFFFF5277), Offset(cx - mw * 0.35f, my + headH * 0.02f), Size(mw * 0.7f, headH * 0.125f))
            drawLine(Color(0xFFC2185B).copy(alpha = 0.45f), Offset(cx, my + headH * 0.04f), Offset(cx, my + headH * 0.11f), 1.8f, StrokeCap.Round)
        }
        MouthStyle.BUCK_TEETH -> {
            drawArc(Color(0xFF4A141C), 0f, 180f, true, Offset(cx - mw, my - headH * 0.04f), Size(mw * 2f, headH * 0.12f))
            drawRect(Color.White, Offset(cx - mw * 0.28f, my), Size(mw * 0.26f, headH * 0.07f))
            drawRect(Color.White, Offset(cx + mw * 0.02f, my), Size(mw * 0.26f, headH * 0.07f))
        }
        MouthStyle.GRILLZ -> {
            drawRoundRect(Color(0xFFFFD54F), Offset(cx - mw, my - headH * 0.03f), Size(mw * 2f, headH * 0.09f), CornerRadius(8f, 8f))
            drawLine(Color(0xFF8D6E63), Offset(cx, my - headH * 0.03f), Offset(cx, my + headH * 0.06f), 2f)
            drawLine(Color.White.copy(alpha = 0.65f), Offset(cx - mw * 0.75f, my - headH * 0.01f), Offset(cx + mw * 0.75f, my - headH * 0.01f), 1.8f, StrokeCap.Round)
        }
        MouthStyle.SMIRK -> {
            val sPath = Path().apply {
                moveTo(cx - mw * 0.72f, my + 2f)
                quadraticTo(cx + mw * 0.10f, my + 7f, cx + mw * 0.82f, my - 5f)
            }
            drawPath(sPath, Color(0xFF3E2723), style = Stroke(3.8f, cap = StrokeCap.Round))
        }
        MouthStyle.GRIN -> {
            drawArc(Color.White, 0f, 180f, true, Offset(cx - mw, my - headH * 0.05f), Size(mw * 2f, headH * 0.155f))
            drawArc(Color(0xFF3E2723), 0f, 180f, false, Offset(cx - mw, my - headH * 0.05f), Size(mw * 2f, headH * 0.155f), style = Stroke(2.6f))
        }
    }
}
