package com.example.avatar

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Per-frame skeletal, facial, prop, and vehicle animation deltas.
 * Moves the character's actual joints, head, eyes, eyebrows, mouth, props, and ride
 * instead of merely rotating/scaling the whole static image.
 */
data class AvatarAnimFrame(
    val leftArmUpperDelta: Float = 0f,
    val leftArmLowerDelta: Float = 0f,
    val rightArmUpperDelta: Float = 0f,
    val rightArmLowerDelta: Float = 0f,
    val leftLegUpperDelta: Float = 0f,
    val leftLegLowerDelta: Float = 0f,
    val rightLegUpperDelta: Float = 0f,
    val rightLegLowerDelta: Float = 0f,
    val torsoTiltDelta: Float = 0f,
    val headTiltDelta: Float = 0f,
    val headNodY: Float = 0f,
    val bodyBobX: Float = 0f,
    val bodyBobY: Float = 0f,
    val breathScale: Float = 1f,
    val eyeBlink: Float = 0f, // 0f = open, 1f = fully blinked shut
    val pupilShiftX: Float = 0f,
    val pupilShiftY: Float = 0f,
    val eyeOverride: EyeStyle? = null,
    val eyebrowOverride: EyebrowStyle? = null,
    val mouthOverride: MouthStyle? = null,
    val propSwingDeg: Float = 0f,
    val vehicleBounceY: Float = 0f,
    val wheelSpinRad: Float = 0f,
    val showExhaustPuff: Boolean = false,
    val fxOverlay: FaceEffectStyle? = null,
    val fxPhase: Float = 0f,
    val squashX: Float = 1f,
    val squashY: Float = 1f,
    val blushBoost: Float = 0f
)

private fun autoBlink(phase: Float, at: Float = 0.86f): Float {
    val d = abs(phase - at)
    return if (d < 0.055f) (1f - d / 0.055f).coerceIn(0f, 1f) else 0f
}

/**
 * Computes bespoke, emotion-accurate character animation choreography for every sticker.
 * Drives joints (shoulders/elbows/hips/knees), dynamic face swaps, blinks, prop swings,
 * and vehicle suspension/wheel rotation at 60fps.
 */
fun computeStickerAnimFrame(sticker: AnimatedStickerId, phase: Float): AvatarAnimFrame {
    val rad = phase * 2f * PI.toFloat()
    val s1 = sin(rad)
    val c1 = cos(rad)
    val s2 = sin(rad * 2f)
    val s3 = sin(rad * 3f)
    val s4 = sin(rad * 4f)
    val bounceAbs = abs(s1)
    val blink = autoBlink(phase)

    return when (sticker) {
        // Real hand-wave at elbow + head nod + friendly blink
        AnimatedStickerId.WAVE -> AvatarAnimFrame(
            leftArmUpperDelta = s1 * 12f,
            leftArmLowerDelta = s2 * 36f,
            rightArmUpperDelta = -s1 * 6f,
            headTiltDelta = s1 * 7f,
            headNodY = abs(s1) * 0.008f,
            bodyBobY = -abs(s1) * 0.015f,
            eyeBlink = blink,
            mouthOverride = if (s1 > 0.35f) MouthStyle.LAUGH_WIDE else MouthStyle.GRIN,
            fxOverlay = FaceEffectStyle.SPARKLE_GLOW,
            fxPhase = phase
        )
        AnimatedStickerId.BYE, AnimatedStickerId.SALUTE_SIR -> AvatarAnimFrame(
            leftArmUpperDelta = abs(s1) * 8f - 4f,
            leftArmLowerDelta = s1 * 14f,
            headTiltDelta = -s1 * 4f,
            headNodY = abs(s1) * 0.014f,
            torsoTiltDelta = s1 * 3f,
            eyeBlink = autoBlink(phase, 0.72f),
            eyeOverride = if (phase in 0.45f..0.62f) EyeStyle.WINK else null,
            mouthOverride = if (s1 > 0.2f) MouthStyle.GRIN else MouthStyle.SMIRK,
            fxOverlay = FaceEffectStyle.SPARKLE_GLOW,
            fxPhase = phase
        )
        AnimatedStickerId.PEACE_V -> AvatarAnimFrame(
            leftArmUpperDelta = s1 * 10f,
            leftArmLowerDelta = s2 * 22f,
            rightArmUpperDelta = -s1 * 8f,
            headTiltDelta = 6f * s1,
            bodyBobY = -bounceAbs * 0.025f,
            eyeOverride = if (phase in 0.30f..0.62f) EyeStyle.WINK else EyeStyle.SPARKLE_GLAM,
            mouthOverride = if (phase in 0.30f..0.62f) MouthStyle.KISS_POUT else MouthStyle.GRIN,
            fxOverlay = FaceEffectStyle.BLUSH_STICKER,
            fxPhase = phase
        )
        AnimatedStickerId.MORNING -> AvatarAnimFrame(
            leftArmUpperDelta = s1 * 18f,
            rightArmUpperDelta = -s1 * 18f,
            headNodY = -s1 * 0.015f,
            bodyBobY = -bounceAbs * 0.03f,
            breathScale = 1f + s1 * 0.035f,
            eyeOverride = if (phase < 0.22f) EyeStyle.SLEEPY else EyeStyle.NORMAL,
            mouthOverride = if (phase < 0.22f) MouthStyle.SHOCKED else MouthStyle.LAUGH_WIDE,
            fxOverlay = FaceEffectStyle.SPARKLE_GLOW,
            fxPhase = phase
        )
        AnimatedStickerId.NIGHT, AnimatedStickerId.SLEEP -> AvatarAnimFrame(
            torsoTiltDelta = s1 * 3.5f,
            headTiltDelta = -6f + s1 * 9f,
            headNodY = 0.012f + bounceAbs * 0.016f,
            breathScale = 1f + s1 * 0.045f,
            leftArmUpperDelta = s1 * 4f,
            rightArmUpperDelta = -s1 * 4f,
            eyeOverride = EyeStyle.SLEEPY,
            mouthOverride = if (phase in 0.42f..0.68f) MouthStyle.SHOCKED else MouthStyle.WHISTLE,
            fxOverlay = FaceEffectStyle.SLEEP_ZZZ,
            fxPhase = phase
        )

        // Belly-laugh shakes shoulders, bends knees, tips head back & swaps mouth rapidly!
        AnimatedStickerId.LAUGH, AnimatedStickerId.ROFL -> AvatarAnimFrame(
            torsoTiltDelta = if (sticker == AnimatedStickerId.ROFL) s2 * 12f else s2 * 6f,
            headTiltDelta = if (sticker == AnimatedStickerId.ROFL) -s2 * 16f else -s2 * 10f,
            headNodY = abs(s3) * 0.018f,
            bodyBobY = -abs(s2) * 0.035f,
            leftArmUpperDelta = -12f + s2 * 22f,
            leftArmLowerDelta = s3 * 24f,
            rightArmUpperDelta = 12f - s2 * 22f,
            rightArmLowerDelta = -s3 * 24f,
            leftLegUpperDelta = abs(s2) * 10f,
            rightLegUpperDelta = -abs(s2) * 10f,
            eyeOverride = EyeStyle.SLEEPY,
            mouthOverride = if (s2 > -0.25f) MouthStyle.LAUGH_WIDE else MouthStyle.GRIN,
            fxOverlay = FaceEffectStyle.LAUGH_TEARS,
            fxPhase = phase,
            squashX = 1f + abs(s2) * 0.04f,
            squashY = 1f - abs(s2) * 0.03f,
            blushBoost = 0.24f
        )

        // Party / Hype / Clap / Hug — real jumping jacks & elastic squash-stretch
        AnimatedStickerId.HYPE, AnimatedStickerId.CLAP, AnimatedStickerId.HUG -> AvatarAnimFrame(
            bodyBobY = -bounceAbs * 0.068f,
            torsoTiltDelta = s1 * 5f,
            headTiltDelta = -s1 * 5f,
            leftArmUpperDelta = s2 * 26f,
            leftArmLowerDelta = if (sticker == AnimatedStickerId.CLAP) abs(s2) * -65f else s2 * 18f,
            rightArmUpperDelta = -s2 * 26f,
            rightArmLowerDelta = if (sticker == AnimatedStickerId.CLAP) abs(s2) * 65f else -s2 * 18f,
            leftLegUpperDelta = bounceAbs * 18f,
            leftLegLowerDelta = -bounceAbs * 22f,
            rightLegUpperDelta = -bounceAbs * 18f,
            rightLegLowerDelta = bounceAbs * 22f,
            eyeBlink = blink,
            mouthOverride = if (s1 > 0.1f) MouthStyle.LAUGH_WIDE else MouthStyle.GRIN,
            fxOverlay = if (sticker == AnimatedStickerId.HUG) FaceEffectStyle.HEART_FLOAT else FaceEffectStyle.CONFETTI_POP,
            fxPhase = phase,
            squashX = if (bounceAbs > 0.5f) 0.95f else 1.05f,
            squashY = if (bounceAbs > 0.5f) 1.06f else 0.95f,
            blushBoost = if (sticker == AnimatedStickerId.HUG) 0.28f else 0.12f
        )

        // Dance & Fun Kick — real hip sway & kicking leg!
        AnimatedStickerId.DANCE, AnimatedStickerId.KICK_PARTY -> AvatarAnimFrame(
            bodyBobX = s1 * 0.045f,
            bodyBobY = -abs(s2) * 0.045f,
            torsoTiltDelta = -s1 * 10f,
            headTiltDelta = s1 * 11f,
            leftArmUpperDelta = s1 * 38f,
            leftArmLowerDelta = s2 * 30f,
            rightArmUpperDelta = -s1 * 34f,
            rightArmLowerDelta = -s2 * 24f,
            leftLegUpperDelta = if (s1 > 0f) s1 * 22f else 0f,
            rightLegUpperDelta = if (sticker == AnimatedStickerId.KICK_PARTY) -abs(s1) * 42f else (-s1 * 24f),
            rightLegLowerDelta = if (sticker == AnimatedStickerId.KICK_PARTY) -abs(s1) * 20f else 0f,
            propSwingDeg = s2 * 18f,
            eyeBlink = blink,
            mouthOverride = if (s2 > 0.3f) MouthStyle.LAUGH_WIDE else MouthStyle.WHISTLE,
            fxOverlay = FaceEffectStyle.MUSIC_NOTES,
            fxPhase = phase
        )

        AnimatedStickerId.CLOWN -> AvatarAnimFrame(
            bodyBobX = s2 * 0.03f,
            bodyBobY = -bounceAbs * 0.04f,
            headTiltDelta = s2 * 12f,
            leftArmUpperDelta = s2 * 28f,
            rightArmUpperDelta = -s2 * 28f,
            pupilShiftX = s2 * 0.35f,
            pupilShiftY = c1 * 0.25f,
            mouthOverride = if (s1 > 0f) MouthStyle.TONGUE else MouthStyle.BUCK_TEETH,
            fxOverlay = FaceEffectStyle.CONFETTI_POP,
            fxPhase = phase
        )

        AnimatedStickerId.COOL -> AvatarAnimFrame(
            torsoTiltDelta = s1 * 3f,
            headTiltDelta = -4f + s1 * 4f,
            headNodY = abs(s2) * 0.012f,
            leftLegUpperDelta = s1 * 4f,
            rightLegUpperDelta = -s1 * 4f,
            eyeOverride = if (phase in 0.55f..0.72f) EyeStyle.WINK else EyeStyle.SMUG_HALF,
            mouthOverride = MouthStyle.SMIRK,
            fxOverlay = FaceEffectStyle.SPARKLE_GLOW,
            fxPhase = phase
        )

        AnimatedStickerId.HIPS_SASS -> AvatarAnimFrame(
            bodyBobX = s1 * 0.035f,
            torsoTiltDelta = s1 * 7f,
            headTiltDelta = -s1 * 8f,
            leftArmUpperDelta = s1 * 6f,
            rightArmUpperDelta = -s1 * 6f,
            eyeOverride = EyeStyle.SMUG_HALF,
            pupilShiftX = s1 * 0.25f,
            mouthOverride = if (s1 > 0.2f) MouthStyle.WHISTLE else MouthStyle.SMIRK,
            fxOverlay = FaceEffectStyle.SPARKLE_GLOW,
            fxPhase = phase
        )

        // Love & Kiss — leaning warmth, pulsing hearts, blown kiss wink!
        AnimatedStickerId.LOVE, AnimatedStickerId.THANKS, AnimatedStickerId.KISS -> AvatarAnimFrame(
            torsoTiltDelta = s1 * 4f,
            headTiltDelta = -s1 * 8f,
            headNodY = abs(s1) * 0.010f,
            leftArmUpperDelta = s1 * 14f,
            leftArmLowerDelta = s2 * 16f,
            rightArmUpperDelta = if (sticker == AnimatedStickerId.KISS) -42f + s1 * 20f else -s1 * 10f,
            rightArmLowerDelta = if (sticker == AnimatedStickerId.KISS) -30f else 0f,
            eyeOverride = if (sticker == AnimatedStickerId.KISS) EyeStyle.WINK else EyeStyle.HEART,
            mouthOverride = if (sticker == AnimatedStickerId.KISS) MouthStyle.KISS_POUT else MouthStyle.GRIN,
            fxOverlay = if (sticker == AnimatedStickerId.KISS) FaceEffectStyle.KISS_MARK else FaceEffectStyle.HEART_FLOAT,
            fxPhase = phase
        )

        // Shock & Mindblown — hands fly to head, pupils widen, elastic pop stretch!
        AnimatedStickerId.SHOCK, AnimatedStickerId.MINDBLOWN -> AvatarAnimFrame(
            bodyBobY = -abs(s2) * 0.050f,
            torsoTiltDelta = s3 * 3f,
            headTiltDelta = s2 * 8f,
            leftArmUpperDelta = -12f + s2 * 16f,
            leftArmLowerDelta = -18f + s3 * 20f,
            rightArmUpperDelta = 12f - s2 * 16f,
            rightArmLowerDelta = 18f - s3 * 20f,
            eyeOverride = EyeStyle.GOOGLY,
            eyebrowOverride = EyebrowStyle.SHOCKED,
            mouthOverride = MouthStyle.SHOCKED,
            pupilShiftX = s4 * 0.25f,
            fxOverlay = if (sticker == AnimatedStickerId.MINDBLOWN) FaceEffectStyle.DIZZY_STARS else FaceEffectStyle.EXCLAIM_BOLT,
            fxPhase = phase,
            squashX = 0.96f + (1f - abs(s2)) * 0.06f,
            squashY = 1.06f - (1f - abs(s2)) * 0.06f
        )

        // Think & Wait — chin tapping arm, looking up, tapping foot!
        AnimatedStickerId.THINK, AnimatedStickerId.WAIT -> AvatarAnimFrame(
            headTiltDelta = 5f + s1 * 5f,
            leftArmLowerDelta = s2 * 12f,
            rightLegUpperDelta = -abs(s2) * 10f,
            rightLegLowerDelta = abs(s2) * 14f,
            pupilShiftX = s1 * 0.30f,
            pupilShiftY = -0.25f,
            eyeBlink = autoBlink(phase, 0.78f),
            eyebrowOverride = if (s1 > 0.2f) EyebrowStyle.SHOCKED else EyebrowStyle.ANGRY,
            mouthOverride = MouthStyle.SMIRK,
            fxOverlay = FaceEffectStyle.QUESTION_MARK,
            fxPhase = phase
        )

        AnimatedStickerId.SAD -> AvatarAnimFrame(
            torsoTiltDelta = s1 * 2.5f,
            headTiltDelta = 6f + s1 * 4f,
            headNodY = 0.018f + abs(s1) * 0.012f,
            leftArmUpperDelta = -4f + s1 * 4f,
            rightArmUpperDelta = 4f - s1 * 4f,
            eyeOverride = EyeStyle.SLEEPY,
            mouthOverride = MouthStyle.SMIRK,
            fxOverlay = FaceEffectStyle.SWEAT_DROP,
            fxPhase = phase
        )

        // Rage / Duel / Fire — shaking fists, trembling torso, laser eyes & steam!
        AnimatedStickerId.RAGE, AnimatedStickerId.DUEL, AnimatedStickerId.FIRE -> AvatarAnimFrame(
            bodyBobX = s4 * 0.022f,
            bodyBobY = -abs(s3) * 0.025f,
            torsoTiltDelta = s4 * 4f,
            headTiltDelta = -s4 * 5f,
            leftArmUpperDelta = s3 * 18f,
            leftArmLowerDelta = -s3 * 22f,
            rightArmUpperDelta = -s3 * 18f,
            rightArmLowerDelta = s3 * 22f,
            breathScale = 1f + abs(s2) * 0.05f,
            eyeOverride = EyeStyle.LASER,
            eyebrowOverride = EyebrowStyle.ANGRY,
            mouthOverride = if (s2 > 0f) MouthStyle.SHOCKED else MouthStyle.GRILLZ,
            fxOverlay = if (sticker == AnimatedStickerId.FIRE) FaceEffectStyle.FIRE_AURA else FaceEffectStyle.STEAM_PUFF,
            fxPhase = phase
        )

        // Freeze — shivering knees & shoulders + chattering teeth
        AnimatedStickerId.FREEZE -> AvatarAnimFrame(
            bodyBobX = sin(rad * 6f) * 0.020f,
            leftArmUpperDelta = -8f + sin(rad * 6f) * 6f,
            rightArmUpperDelta = 8f - sin(rad * 6f) * 6f,
            leftLegUpperDelta = sin(rad * 6f) * 5f,
            rightLegUpperDelta = -sin(rad * 6f) * 5f,
            eyeOverride = EyeStyle.GOOGLY,
            mouthOverride = MouthStyle.GRILLZ,
            fxOverlay = FaceEffectStyle.SNOW_FROST,
            fxPhase = phase
        )

        // Boost & GG — full running/victory pump!
        AnimatedStickerId.BOOST, AnimatedStickerId.MOTO_RIDER -> AvatarAnimFrame(
            bodyBobY = -abs(s2) * 0.045f,
            torsoTiltDelta = 6f + s2 * 4f,
            leftArmUpperDelta = s2 * 30f,
            leftArmLowerDelta = -s2 * 26f,
            rightArmUpperDelta = -s2 * 30f,
            rightArmLowerDelta = s2 * 26f,
            leftLegUpperDelta = -s2 * 30f,
            leftLegLowerDelta = abs(s2) * 24f,
            rightLegUpperDelta = s2 * 30f,
            rightLegLowerDelta = -abs(s2) * 24f,
            vehicleBounceY = -abs(s3) * 4.5f,
            wheelSpinRad = rad * 2f,
            showExhaustPuff = sticker == AnimatedStickerId.MOTO_RIDER,
            eyeBlink = blink,
            mouthOverride = MouthStyle.LAUGH_WIDE,
            fxOverlay = FaceEffectStyle.FIRE_AURA,
            fxPhase = phase
        )
        AnimatedStickerId.GG -> AvatarAnimFrame(
            bodyBobY = -bounceAbs * 0.04f,
            leftArmUpperDelta = s1 * 18f,
            leftArmLowerDelta = s2 * 18f,
            headNodY = abs(s1) * 0.01f,
            eyeBlink = blink,
            mouthOverride = MouthStyle.LAUGH_WIDE,
            fxOverlay = FaceEffectStyle.THUMBS_BADGE,
            fxPhase = phase
        )

        // Cozy sip / bite rhythm! Right arm gently lifts Estekan tea, coffee, seeds or ice cream toward mouth
        AnimatedStickerId.TEA_TIME, AnimatedStickerId.COFFEE, AnimatedStickerId.SEEDS_CHILL,
        AnimatedStickerId.ICE_CREAM, AnimatedStickerId.SAMOVAR_WARM -> AvatarAnimFrame(
            rightArmUpperDelta = -32f * bounceAbs,
            rightArmLowerDelta = -36f * bounceAbs,
            headNodY = bounceAbs * 0.016f,
            headTiltDelta = s1 * 4f,
            breathScale = 1f + s1 * 0.025f,
            propSwingDeg = -bounceAbs * 18f,
            eyeBlink = if (bounceAbs > 0.7f) 1f else blink,
            mouthOverride = if (bounceAbs > 0.65f) MouthStyle.WHISTLE else MouthStyle.GRIN,
            fxOverlay = if (sticker == AnimatedStickerId.TEA_TIME || sticker == AnimatedStickerId.COFFEE || sticker == AnimatedStickerId.SAMOVAR_WARM) {
                FaceEffectStyle.STEAM_PUFF
            } else {
                FaceEffectStyle.SPARKLE_GLOW
            },
            fxPhase = phase
        )

        // Tar & Setar — strumming arm + dreamy head sway + floating music notes
        AnimatedStickerId.TAR_MUSIC -> AvatarAnimFrame(
            torsoTiltDelta = s1 * 5f,
            headTiltDelta = -s1 * 9f,
            leftArmUpperDelta = s1 * 16f,
            leftArmLowerDelta = s2 * 12f,
            rightArmUpperDelta = s2 * 14f,
            rightArmLowerDelta = s3 * 22f,
            propSwingDeg = s1 * 12f,
            eyeOverride = if (phase in 0.2f..0.55f) EyeStyle.SLEEPY else EyeStyle.SPARKLE_GLAM,
            mouthOverride = MouthStyle.SMIRK,
            fxOverlay = FaceEffectStyle.MUSIC_NOTES,
            fxPhase = phase
        )

        AnimatedStickerId.BACKGAMMON_GG -> AvatarAnimFrame(
            rightArmUpperDelta = -s2 * 24f,
            rightArmLowerDelta = s2 * 28f,
            headTiltDelta = -s1 * 6f,
            eyeOverride = EyeStyle.SMUG_HALF,
            mouthOverride = if (s1 > 0.25f) MouthStyle.LAUGH_WIDE else MouthStyle.SMIRK,
            propSwingDeg = s2 * 14f,
            fxOverlay = FaceEffectStyle.SPARKLE_GLOW,
            fxPhase = phase
        )

        // Classic iconic vehicles: spinning wheels, engine chug bounce, exhaust puff & living character!
        AnimatedStickerId.PEYKAN_CHILL,
        AnimatedStickerId.ZAMYAD_BOSS,
        AnimatedStickerId.MINIBUS_TRIP,
        AnimatedStickerId.BENZ_VIP,
        AnimatedStickerId.VESPA_CHIC,
        AnimatedStickerId.BIKE_RIDE,
        AnimatedStickerId.PRIDE_DRIVE -> AvatarAnimFrame(
            torsoTiltDelta = s1 * 4f,
            headTiltDelta = -s1 * 6f,
            headNodY = abs(s2) * 0.010f,
            bodyBobY = -abs(s2) * 0.018f,
            leftArmUpperDelta = s1 * 14f,
            leftArmLowerDelta = s2 * 22f,
            rightArmUpperDelta = -abs(s1) * 18f,
            rightArmLowerDelta = -abs(s1) * 14f,
            vehicleBounceY = -abs(s3) * 3.8f,
            wheelSpinRad = rad,
            showExhaustPuff = sticker != AnimatedStickerId.BIKE_RIDE,
            propSwingDeg = s1 * 10f,
            eyeBlink = blink,
            mouthOverride = if (sticker == AnimatedStickerId.MINIBUS_TRIP) MouthStyle.WHISTLE else if (s1 > 0.3f) MouthStyle.LAUGH_WIDE else null,
            fxOverlay = when (sticker) {
                AnimatedStickerId.VESPA_CHIC -> FaceEffectStyle.HEART_FLOAT
                AnimatedStickerId.MINIBUS_TRIP -> FaceEffectStyle.MUSIC_NOTES
                AnimatedStickerId.BENZ_VIP -> FaceEffectStyle.SPARKLE_GLOW
                else -> FaceEffectStyle.SPARKLE_GLOW
            },
            fxPhase = phase
        )
    }
}

/**
 * Shared vector renderer for all 20 customizable face/emotion sticker objects.
 * Used BOTH inside Character Studio (Design tab) AND live inside Animated Stickers.
 */
internal fun DrawScope.drawFaceEffectOverlay(
    effect: FaceEffectStyle,
    cx: Float,
    cy: Float,
    headW: Float,
    headH: Float,
    phase: Float = 0.25f
) {
    if (effect == FaceEffectStyle.NONE) return
    val rad = phase * 2f * PI.toFloat()
    val s = sin(rad)
    val c = cos(rad)
    val ab = abs(s)

    when (effect) {
        FaceEffectStyle.NONE -> Unit

        FaceEffectStyle.LAUGH_TEARS -> {
            val drop = ab * headH * 0.16f
            for (side in listOf(-1f, 1f)) {
                val tx = cx + side * (headW * 0.56f + drop * 0.35f)
                val ty = cy - headH * 0.02f + drop * 0.72f
                val tear = Path().apply {
                    moveTo(tx - side * headW * 0.10f, ty - headH * 0.06f)
                    quadraticTo(tx + side * headW * 0.14f, ty - headH * 0.04f, tx + side * headW * 0.12f, ty + headH * 0.09f)
                    quadraticTo(tx + side * headW * 0.02f, ty + headH * 0.14f, tx - side * headW * 0.06f, ty + headH * 0.04f)
                    close()
                }
                drawPath(tear, Color(0xFF0288D1).copy(alpha = 0.45f))
                drawPath(tear, Color(0xFF29B6F6))
                drawCircle(Color.White.copy(alpha = 0.85f), headW * 0.03f, Offset(tx + side * headW * 0.03f, ty + headH * 0.01f))
                drawCircle(Color(0xFF81D4FA), headW * 0.038f, Offset(tx + side * headW * 0.18f, ty + headH * 0.12f + drop * 0.25f))
            }
        }

        FaceEffectStyle.HEART_FLOAT -> {
            val fy = s * headH * 0.12f
            drawFxHeart(Offset(cx - headW * 0.64f, cy - headH * 0.34f + fy), headW * 0.155f, Color(0xFFFF4081))
            drawFxHeart(Offset(cx + headW * 0.65f, cy - headH * 0.42f - fy), headW * 0.135f, Color(0xFFFF80AB))
            drawFxHeart(Offset(cx + headW * 0.54f, cy + headH * 0.16f + fy * 0.7f), headW * 0.10f, Color(0xFFE91E63))
            drawFxStar(Offset(cx - headW * 0.50f, cy - headH * 0.50f - fy * 0.4f), headW * 0.06f, Color.White.copy(alpha = 0.85f))
        }

        FaceEffectStyle.SPARKLE_GLOW -> {
            val pulse = 0.72f + 0.38f * ab
            drawFxStar(Offset(cx - headW * 0.62f, cy - headH * 0.38f), headW * 0.15f * pulse, Color(0xFFFFEB3B).copy(alpha = 0.32f))
            drawFxStar(Offset(cx - headW * 0.62f, cy - headH * 0.38f), headW * 0.125f * pulse, Color(0xFFFFEB3B))
            drawFxStar(Offset(cx + headW * 0.62f, cy - headH * 0.32f), headW * 0.115f * (1.28f - pulse * 0.3f), Color.White)
            drawFxStar(Offset(cx + headW * 0.54f, cy + headH * 0.18f), headW * 0.095f * pulse, Color(0xFFFFD54F))
        }

        FaceEffectStyle.SWEAT_DROP -> {
            val dy = ab * headH * 0.14f
            val tx = cx + headW * 0.54f
            val ty = cy - headH * 0.28f + dy
            val p = Path().apply {
                moveTo(tx, ty - headH * 0.17f)
                quadraticTo(tx + headW * 0.13f, ty + headH * 0.02f, tx + headW * 0.08f, ty + headH * 0.08f)
                quadraticTo(tx, ty + headH * 0.15f, tx - headW * 0.08f, ty + headH * 0.08f)
                quadraticTo(tx - headW * 0.13f, ty + headH * 0.02f, tx, ty - headH * 0.17f)
                close()
            }
            drawPath(p, Color(0xFF0288D1).copy(alpha = 0.45f), style = Stroke(3f))
            drawPath(p, Color(0xFF4FC3F7))
            drawCircle(Color.White.copy(alpha = 0.85f), headW * 0.028f, Offset(tx - headW * 0.03f, ty + headH * 0.02f))
        }

        FaceEffectStyle.ANGER_VEIN -> {
            val vx = cx + headW * 0.44f
            val vy = cy - headH * 0.34f
            val r = headW * (0.11f + ab * 0.03f)
            val gap = r * 0.26f
            val col = Color(0xFFFF1744)
            val sw = (headW * 0.048f).coerceAtLeast(2.6f)
            // Classic rounded four-corner anime vein pop
            val drawCorner = { sx: Float, sy: Float ->
                val p = Path().apply {
                    moveTo(vx + sx * r, vy + sy * gap)
                    quadraticTo(vx + sx * gap, vy + sy * gap, vx + sx * gap, vy + sy * r)
                }
                drawPath(p, Color.White.copy(alpha = 0.6f), style = Stroke(sw + 2.2f, cap = StrokeCap.Round))
                drawPath(p, col, style = Stroke(sw, cap = StrokeCap.Round))
            }
            drawCorner(-1f, -1f)
            drawCorner(1f, -1f)
            drawCorner(-1f, 1f)
            drawCorner(1f, 1f)
        }

        FaceEffectStyle.STEAM_PUFF -> {
            val puff = ab * headW * 0.20f
            val alpha = (0.88f - ab * 0.48f).coerceIn(0.2f, 0.9f)
            for (side in listOf(-1f, 1f)) {
                val bx = cx + side * (headW * 0.58f + puff)
                val by = cy + headH * 0.06f - puff * 0.48f
                val rr = headW * (0.10f + ab * 0.05f)
                drawCircle(Color.White.copy(alpha = alpha), rr, Offset(bx, by))
                drawCircle(Color.White.copy(alpha = alpha * 0.92f), rr * 0.78f, Offset(bx + side * rr * 0.72f, by - rr * 0.32f))
                drawCircle(Color.White.copy(alpha = alpha * 0.85f), rr * 0.64f, Offset(bx - side * rr * 0.45f, by - rr * 0.55f))
            }
        }

        FaceEffectStyle.SLEEP_ZZZ -> {
            // Crisp floating "Z" letter glyphs rising diagonally!
            for (i in 0..2) {
                val t = (phase + i * 0.33f) % 1f
                val alpha = (1f - t * 0.85f).coerceIn(0.15f, 1f)
                val zx = cx + headW * (0.48f + t * 0.38f)
                val zy = cy - headH * (0.18f + t * 0.58f)
                val zs = headW * (0.08f + t * 0.09f)
                val sw = (zs * 0.28f).coerceAtLeast(2.2f)
                val col = Color(0xFF90CAF9).copy(alpha = alpha)
                val zPath = Path().apply {
                    moveTo(zx - zs, zy - zs)
                    lineTo(zx + zs, zy - zs)
                    lineTo(zx - zs, zy + zs)
                    lineTo(zx + zs, zy + zs)
                }
                drawPath(zPath, Color(0xFF0D47A1).copy(alpha = alpha * 0.35f), style = Stroke(sw + 2f, cap = StrokeCap.Round))
                drawPath(zPath, col, style = Stroke(sw, cap = StrokeCap.Round))
            }
        }

        FaceEffectStyle.MUSIC_NOTES -> {
            val bob = s * headH * 0.12f
            // Left single eighth note
            val lx = cx - headW * 0.62f
            val ly = cy - headH * 0.30f + bob
            drawCircle(Color(0xFFE040FB), headW * 0.082f, Offset(lx, ly))
            drawLine(Color(0xFFE040FB), Offset(lx + headW * 0.06f, ly), Offset(lx + headW * 0.06f, ly - headH * 0.26f), 3.4f, StrokeCap.Round)
            drawLine(Color(0xFFE040FB), Offset(lx + headW * 0.06f, ly - headH * 0.26f), Offset(lx + headW * 0.20f, ly - headH * 0.16f), 3.4f, StrokeCap.Round)
            // Right beamed double eighth note
            val rx = cx + headW * 0.56f
            val ry = cy - headH * 0.34f - bob
            val r2x = rx + headW * 0.20f
            drawCircle(Color(0xFF40C4FF), headW * 0.072f, Offset(rx, ry))
            drawCircle(Color(0xFF40C4FF), headW * 0.072f, Offset(r2x, ry + headH * 0.04f))
            drawLine(Color(0xFF40C4FF), Offset(rx + headW * 0.055f, ry), Offset(rx + headW * 0.055f, ry - headH * 0.24f), 3.2f, StrokeCap.Round)
            drawLine(Color(0xFF40C4FF), Offset(r2x + headW * 0.055f, ry + headH * 0.04f), Offset(r2x + headW * 0.055f, ry - headH * 0.20f), 3.2f, StrokeCap.Round)
            drawLine(Color(0xFF40C4FF), Offset(rx + headW * 0.055f, ry - headH * 0.24f), Offset(r2x + headW * 0.055f, ry - headH * 0.20f), 5.0f, StrokeCap.Round)
        }

        FaceEffectStyle.QUESTION_MARK -> {
            val qx = cx + headW * 0.62f
            val qy = cy - headH * 0.44f + s * headH * 0.07f
            val qPath = Path().apply {
                moveTo(qx - headW * 0.10f, qy - headH * 0.10f)
                quadraticTo(qx - headW * 0.08f, qy - headH * 0.24f, qx + headW * 0.04f, qy - headH * 0.22f)
                quadraticTo(qx + headW * 0.14f, qy - headH * 0.18f, qx + headW * 0.06f, qy - headH * 0.04f)
                quadraticTo(qx, qy + headH * 0.01f, qx, qy + headH * 0.06f)
            }
            drawPath(qPath, Color.Black.copy(alpha = 0.28f), style = Stroke(7f, cap = StrokeCap.Round))
            drawPath(qPath, Color(0xFF29B6F6), style = Stroke(4.5f, cap = StrokeCap.Round))
            drawCircle(Color.Black.copy(alpha = 0.28f), headW * 0.052f, Offset(qx, qy + headH * 0.16f))
            drawCircle(Color(0xFF29B6F6), headW * 0.042f, Offset(qx, qy + headH * 0.16f))
        }

        FaceEffectStyle.EXCLAIM_BOLT -> {
            val ex = cx + headW * 0.60f
            val ey = cy - headH * 0.42f + s * headH * 0.05f
            val bolt = Path().apply {
                moveTo(ex - headW * 0.065f, ey - headH * 0.22f)
                lineTo(ex + headW * 0.065f, ey - headH * 0.22f)
                lineTo(ex + headW * 0.028f, ey + headH * 0.04f)
                lineTo(ex - headW * 0.028f, ey + headH * 0.04f)
                close()
            }
            drawPath(bolt, Color(0xFFFF6F00).copy(alpha = 0.38f), style = Stroke(4f))
            drawPath(bolt, Color(0xFFFFCA28))
            drawCircle(Color(0xFFFFCA28), headW * 0.048f, Offset(ex, ey + headH * 0.14f))
        }

        FaceEffectStyle.BLUSH_STICKER -> {
            val p = 1f + ab * 0.12f
            drawFxHeart(Offset(cx - headW * 0.30f, cy + headH * 0.12f), headW * 0.085f * p, Color(0xFFFF4081).copy(alpha = 0.85f))
            drawFxHeart(Offset(cx + headW * 0.30f, cy + headH * 0.12f), headW * 0.085f * p, Color(0xFFFF4081).copy(alpha = 0.85f))
        }

        FaceEffectStyle.HALO_RING -> {
            val hy = cy - headH * 0.72f + s * headH * 0.04f
            drawOval(Color(0xFFFFEB3B).copy(alpha = 0.30f), Offset(cx - headW * 0.48f, hy - 4f), Size(headW * 0.96f, headH * 0.22f), style = Stroke(8f))
            drawOval(Color(0xFFFFEB3B), Offset(cx - headW * 0.42f, hy), Size(headW * 0.84f, headH * 0.18f), style = Stroke(4.5f))
        }

        FaceEffectStyle.SNOW_FROST -> {
            for (i in 0..4) {
                val sx = cx + (i - 2) * headW * 0.32f + sin(rad + i) * headW * 0.05f
                val sy = cy - headH * 0.64f + ((phase + i * 0.21f) % 1f) * headH * 1.2f
                val r = headW * 0.068f
                val rot = rad * 0.7f + i
                for (k in 0..2) {
                    val a = rot + k * (PI.toFloat() / 3f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.92f),
                        start = Offset(sx - cos(a) * r, sy - sin(a) * r),
                        end = Offset(sx + cos(a) * r, sy + sin(a) * r),
                        strokeWidth = 2.0f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        FaceEffectStyle.FIRE_AURA -> {
            val fh = headH * (0.30f + ab * 0.14f)
            for (side in listOf(-1f, 1f)) {
                val bx = cx + side * headW * 0.60f
                val sway = s * headW * 0.07f * side
                val outer = Path().apply {
                    moveTo(bx - headW * 0.15f, cy + headH * 0.20f)
                    quadraticTo(bx - headW * 0.18f + sway, cy + headH * 0.02f, bx + sway, cy + headH * 0.18f - fh)
                    quadraticTo(bx + headW * 0.18f + sway, cy + headH * 0.02f, bx + headW * 0.15f, cy + headH * 0.20f)
                    close()
                }
                val inner = Path().apply {
                    moveTo(bx - headW * 0.08f, cy + headH * 0.18f)
                    quadraticTo(bx + sway * 0.6f, cy + headH * 0.18f - fh * 0.72f, bx + headW * 0.08f, cy + headH * 0.18f)
                    close()
                }
                drawPath(outer, Color(0xFFFF5722).copy(alpha = 0.88f))
                drawPath(inner, Color(0xFFFFEB3B).copy(alpha = 0.95f))
            }
        }

        FaceEffectStyle.CONFETTI_POP -> {
            val cols = listOf(Color(0xFFFFCA28), Color(0xFFEC407A), Color(0xFF29B6F6), Color(0xFF66BB6A), Color(0xFFFF7043), Color(0xFFAB47BC))
            for (i in 0..7) {
                val ang = rad + i * (PI.toFloat() / 4f)
                val dist = headW * (0.56f + ab * 0.24f)
                val px = cx + cos(ang) * dist
                val py = cy + sin(ang) * dist * 0.72f
                val rw = headW * 0.10f
                val rh = headH * 0.055f
                val p = Path().apply {
                    val c0 = cos(ang * 2f)
                    val s0 = sin(ang * 2f)
                    moveTo(px + (-rw * c0 + rh * s0) * 0.5f, py + (-rw * s0 - rh * c0) * 0.5f)
                    lineTo(px + (rw * c0 + rh * s0) * 0.5f, py + (rw * s0 - rh * c0) * 0.5f)
                    lineTo(px + (rw * c0 - rh * s0) * 0.5f, py + (rw * s0 + rh * c0) * 0.5f)
                    lineTo(px + (-rw * c0 - rh * s0) * 0.5f, py + (-rw * s0 + rh * c0) * 0.5f)
                    close()
                }
                drawPath(p, cols[i % cols.size])
            }
        }

        FaceEffectStyle.KISS_MARK -> {
            val kx = cx + headW * (0.56f + ab * 0.16f)
            val ky = cy + headH * (0.12f - ab * 0.20f)
            val upper = Path().apply {
                moveTo(kx - headW * 0.13f, ky)
                quadraticTo(kx - headW * 0.06f, ky - headH * 0.09f, kx, ky - headH * 0.03f)
                quadraticTo(kx + headW * 0.06f, ky - headH * 0.09f, kx + headW * 0.13f, ky)
                close()
            }
            val lower = Path().apply {
                moveTo(kx - headW * 0.12f, ky + 1f)
                quadraticTo(kx, ky + headH * 0.10f, kx + headW * 0.12f, ky + 1f)
                close()
            }
            drawPath(upper, Color(0xFFE91E63))
            drawPath(lower, Color(0xFFD81B60))
            drawFxHeart(Offset(kx + headW * 0.14f, ky - headH * 0.16f), headW * 0.09f, Color(0xFFFF4081))
        }

        FaceEffectStyle.THUMBS_BADGE -> {
            val bx = cx + headW * 0.56f
            val by = cy - headH * 0.34f + s * headH * 0.06f
            drawCircle(Color(0xFF22C55E).copy(alpha = 0.28f), headW * 0.22f, Offset(bx, by))
            drawCircle(Color(0xFF22C55E), headW * 0.16f, Offset(bx, by))
            drawLine(Color.White, Offset(bx - headW * 0.07f, by), Offset(bx - headW * 0.01f, by + headH * 0.06f), 3.6f, StrokeCap.Round)
            drawLine(Color.White, Offset(bx - headW * 0.01f, by + headH * 0.06f), Offset(bx + headW * 0.08f, by - headH * 0.05f), 3.6f, StrokeCap.Round)
        }

        FaceEffectStyle.DIZZY_STARS -> {
            drawOval(
                color = Color(0xFFFFF59D).copy(alpha = 0.45f),
                topLeft = Offset(cx - headW * 0.56f, cy - headH * 0.72f),
                size = Size(headW * 1.12f, headH * 0.20f),
                style = Stroke(2.2f)
            )
            for (i in 0..2) {
                val a = rad + i * (2f * PI.toFloat() / 3f)
                drawFxStar(
                    Offset(cx + cos(a) * headW * 0.56f, cy - headH * 0.62f + sin(a) * headH * 0.10f),
                    headW * 0.11f,
                    Color(0xFFFFD54F)
                )
            }
        }
    }
}

private fun DrawScope.drawFxHeart(center: Offset, radius: Float, color: Color) {
    drawCircle(color, radius * 0.55f, Offset(center.x - radius * 0.42f, center.y - radius * 0.2f))
    drawCircle(color, radius * 0.55f, Offset(center.x + radius * 0.42f, center.y - radius * 0.2f))
    val p = Path().apply {
        moveTo(center.x - radius * 0.92f, center.y - radius * 0.05f)
        lineTo(center.x + radius * 0.92f, center.y - radius * 0.05f)
        lineTo(center.x, center.y + radius * 1.05f)
        close()
    }
    drawPath(p, color)
    drawCircle(Color.White.copy(alpha = 0.55f), radius * 0.16f, Offset(center.x - radius * 0.34f, center.y - radius * 0.28f))
}

private fun DrawScope.drawFxStar(center: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(center.x, center.y - r)
        lineTo(center.x + r * 0.28f, center.y - r * 0.28f)
        lineTo(center.x + r, center.y)
        lineTo(center.x + r * 0.28f, center.y + r * 0.28f)
        lineTo(center.x, center.y + r)
        lineTo(center.x - r * 0.28f, center.y + r * 0.28f)
        lineTo(center.x - r, center.y)
        lineTo(center.x - r * 0.28f, center.y - r * 0.28f)
        close()
    }
    drawPath(p, color)
}
