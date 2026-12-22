package com.example.avatar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal data class LimbAngles(
    val upperDeg: Float,
    val lowerDeg: Float
)

internal data class PoseRigParams(
    val bodyOffsetX: Float = 0f,
    val bodyOffsetY: Float = 0f,
    val torsoTiltDeg: Float = 0f,
    val headTiltDeg: Float = 0f,
    val leftArm: LimbAngles = LimbAngles(18f, 10f),
    val rightArm: LimbAngles = LimbAngles(-18f, -10f),
    val leftLeg: LimbAngles = LimbAngles(6f, 0f),
    val rightLeg: LimbAngles = LimbAngles(-6f, 0f),
    val leftPeaceFingers: Boolean = false,
    val rightPointFinger: Boolean = false
)

internal fun rigForPose(pose: AvatarPose): PoseRigParams = when (pose) {
    AvatarPose.CHILL -> PoseRigParams(
        leftArm = LimbAngles(16f, 8f),
        rightArm = LimbAngles(-16f, -8f),
        leftLeg = LimbAngles(5f, 0f),
        rightLeg = LimbAngles(-5f, 0f)
    )
    AvatarPose.WAVE -> PoseRigParams(
        headTiltDeg = -4f,
        leftArm = LimbAngles(128f, 38f),
        rightArm = LimbAngles(-18f, -10f),
        leftLeg = LimbAngles(7f, 0f),
        rightLeg = LimbAngles(-7f, 0f)
    )
    AvatarPose.FLEX -> PoseRigParams(
        torsoTiltDeg = -2f,
        leftArm = LimbAngles(88f, 92f),
        rightArm = LimbAngles(-88f, -92f),
        leftLeg = LimbAngles(11f, -6f),
        rightLeg = LimbAngles(-11f, 6f)
    )
    AvatarPose.PARTY -> PoseRigParams(
        bodyOffsetY = -0.045f,
        headTiltDeg = 6f,
        leftArm = LimbAngles(138f, 22f),
        rightArm = LimbAngles(-138f, -22f),
        leftLeg = LimbAngles(24f, -28f),
        rightLeg = LimbAngles(-24f, 28f)
    )
    AvatarPose.COOL -> PoseRigParams(
        headTiltDeg = -5f,
        leftArm = LimbAngles(-26f, -95f),
        rightArm = LimbAngles(26f, 95f),
        leftLeg = LimbAngles(10f, 0f),
        rightLeg = LimbAngles(-10f, 0f)
    )
    AvatarPose.HANDS_ON_HIPS -> PoseRigParams(
        torsoTiltDeg = 2f,
        headTiltDeg = -3f,
        leftArm = LimbAngles(48f, -78f),
        rightArm = LimbAngles(-48f, 78f),
        leftLeg = LimbAngles(11f, 0f),
        rightLeg = LimbAngles(-8f, 4f)
    )
    AvatarPose.PEACE_SIGN -> PoseRigParams(
        headTiltDeg = 7f,
        leftArm = LimbAngles(116f, 48f),
        rightArm = LimbAngles(-28f, -16f),
        leftLeg = LimbAngles(6f, 0f),
        rightLeg = LimbAngles(-10f, 6f),
        leftPeaceFingers = true
    )
    AvatarPose.POINT_COOL -> PoseRigParams(
        torsoTiltDeg = 3f,
        headTiltDeg = -6f,
        leftArm = LimbAngles(42f, -74f),
        rightArm = LimbAngles(-94f, -6f),
        leftLeg = LimbAngles(10f, 0f),
        rightLeg = LimbAngles(-10f, 0f),
        rightPointFinger = true
    )
    AvatarPose.LEAN_CAR -> PoseRigParams(
        bodyOffsetX = -0.06f,
        torsoTiltDeg = 7f,
        headTiltDeg = -7f,
        leftArm = LimbAngles(44f, -76f),
        rightArm = LimbAngles(-56f, -28f),
        leftLeg = LimbAngles(4f, 0f),
        rightLeg = LimbAngles(-20f, 26f)
    )
    AvatarPose.ARMS_UP_JOY -> PoseRigParams(
        bodyOffsetY = -0.03f,
        headTiltDeg = -4f,
        leftArm = LimbAngles(152f, -14f),
        rightArm = LimbAngles(-152f, 14f),
        leftLeg = LimbAngles(14f, -8f),
        rightLeg = LimbAngles(-14f, 8f)
    )
    AvatarPose.THINKING -> PoseRigParams(
        headTiltDeg = 8f,
        leftArm = LimbAngles(-14f, -108f),
        rightArm = LimbAngles(-22f, -14f),
        leftLeg = LimbAngles(6f, 0f),
        rightLeg = LimbAngles(-9f, 5f)
    )
    AvatarPose.SALUTE -> PoseRigParams(
        torsoTiltDeg = -1f,
        leftArm = LimbAngles(122f, 108f),
        rightArm = LimbAngles(-10f, -6f),
        leftLeg = LimbAngles(3f, 0f),
        rightLeg = LimbAngles(-3f, 0f)
    )
    AvatarPose.KICK_FUN -> PoseRigParams(
        bodyOffsetY = -0.02f,
        torsoTiltDeg = -8f,
        headTiltDeg = 8f,
        leftArm = LimbAngles(78f, 18f),
        rightArm = LimbAngles(-68f, -18f),
        leftLeg = LimbAngles(4f, 0f),
        rightLeg = LimbAngles(-62f, -18f)
    )
    AvatarPose.RUN_HAPPY -> PoseRigParams(
        bodyOffsetY = -0.025f,
        torsoTiltDeg = 9f,
        headTiltDeg = -4f,
        leftArm = LimbAngles(-54f, -58f),
        rightArm = LimbAngles(52f, -62f),
        leftLeg = LimbAngles(42f, -38f),
        rightLeg = LimbAngles(-38f, 28f)
    )
}

private fun stepOffset(origin: Offset, length: Float, angleFromDownDeg: Float): Offset {
    val rad = angleFromDownDeg * (PI.toFloat() / 180f)
    return Offset(
        x = origin.x - sin(rad) * length,
        y = origin.y + cos(rad) * length
    )
}

/**
 * Draws a crisp two-segment articulated arm (shoulder -> elbow joint -> wrist/hand)
 * with ink outline, cuff accent, and returns the exact world-space hand center for props.
 */
internal fun DrawScope.drawArticulatedArm(
    shoulder: Offset,
    upperLen: Float,
    lowerLen: Float,
    thickness: Float,
    angles: LimbAngles,
    upperColor: Color,
    lowerColor: Color,
    skinColor: Color,
    peaceFingers: Boolean = false,
    pointFinger: Boolean = false
): Offset {
    val outline = Color(0xFF231F20).copy(alpha = 0.30f)
    val elbow = stepOffset(shoulder, upperLen, angles.upperDeg)
    val wrist = stepOffset(elbow, lowerLen, angles.upperDeg + angles.lowerDeg)

    // Subtle dark ink silhouette pass
    drawLine(outline, shoulder, elbow, strokeWidth = thickness + 3.5f, cap = StrokeCap.Round)
    drawLine(outline, elbow, wrist, strokeWidth = thickness * 0.90f + 3.2f, cap = StrokeCap.Round)

    // Filled articulated upper arm & forearm
    drawLine(upperColor, shoulder, elbow, strokeWidth = thickness, cap = StrokeCap.Round)
    drawLine(lowerColor, elbow, wrist, strokeWidth = thickness * 0.90f, cap = StrokeCap.Round)

    // Soft rounded elbow joint highlight for dimensional polish
    drawCircle(lowerColor, radius = thickness * 0.45f, center = elbow)
    drawCircle(Color.White.copy(alpha = 0.16f), radius = thickness * 0.20f, center = Offset(elbow.x - thickness * 0.1f, elbow.y - thickness * 0.1f))

    // Hand
    val handR = thickness * 0.56f
    drawCircle(outline, radius = handR + 1.4f, center = wrist)
    drawCircle(skinColor, radius = handR, center = wrist)

    if (peaceFingers) {
        val fLen = handR * 1.45f
        drawLine(skinColor, wrist, Offset(wrist.x - handR * 0.55f, wrist.y - fLen), strokeWidth = thickness * 0.26f, cap = StrokeCap.Round)
        drawLine(skinColor, wrist, Offset(wrist.x + handR * 0.55f, wrist.y - fLen), strokeWidth = thickness * 0.26f, cap = StrokeCap.Round)
    } else if (pointFinger) {
        drawLine(skinColor, wrist, Offset(wrist.x + handR * 1.65f, wrist.y - handR * 0.25f), strokeWidth = thickness * 0.28f, cap = StrokeCap.Round)
    }
    return wrist
}

/**
 * Draws a two-segment articulated leg (hip -> knee joint -> ankle)
 * with optional shorts skin exposure and returns the ankle Offset for shoe placement.
 */
internal fun DrawScope.drawArticulatedLeg(
    hip: Offset,
    thighLen: Float,
    shinLen: Float,
    thickness: Float,
    angles: LimbAngles,
    pantsColor: Color,
    skinColor: Color,
    isShorts: Boolean,
    isBellBottom: Boolean
): Offset {
    val outline = Color(0xFF231F20).copy(alpha = 0.30f)
    val knee = stepOffset(hip, thighLen, angles.upperDeg)
    val ankle = stepOffset(knee, shinLen, angles.upperDeg + angles.lowerDeg)
    val shinColor = if (isShorts) skinColor else pantsColor
    val shinWidth = if (isBellBottom) thickness * 1.24f else thickness * 0.92f

    // Ink contour
    drawLine(outline, hip, knee, strokeWidth = thickness + 3.5f, cap = StrokeCap.Round)
    drawLine(outline, knee, ankle, strokeWidth = shinWidth + 3.2f, cap = StrokeCap.Round)

    // Upper thigh & lower shin
    drawLine(pantsColor, hip, knee, strokeWidth = thickness, cap = StrokeCap.Round)
    drawLine(shinColor, knee, ankle, strokeWidth = shinWidth, cap = StrokeCap.Round)

    // Knee joint polish
    drawCircle(shinColor, radius = thickness * 0.44f, center = knee)
    if (isShorts) {
        // Crisp shorts hem cuff
        drawLine(pantsColor.copy(alpha = 0.85f), Offset(knee.x - thickness * 0.55f, knee.y - 2f), Offset(knee.x + thickness * 0.55f, knee.y - 2f), thickness * 0.26f, StrokeCap.Round)
    }
    // Subtle outer seam highlight
    drawLine(
        color = Color.White.copy(alpha = 0.14f),
        start = Offset(hip.x - thickness * 0.18f, hip.y + 4f),
        end = Offset(knee.x - thickness * 0.18f, knee.y - 4f),
        strokeWidth = (thickness * 0.14f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round
    )
    return ankle
}

internal fun DrawScope.drawArticulatedShoe(
    style: ShoeStyle,
    accent: Color,
    ankle: Offset,
    legW: Float,
    faceRight: Boolean = true
) {
    val dir = if (faceRight) 1f else -1f
    val shoeLen = when (style) {
        ShoeStyle.CLOWN -> legW * 1.85f
        ShoeStyle.HEELS_CUTE -> legW * 1.35f
        else -> legW * 1.48f
    }
    val shoeColor = when (style) {
        ShoeStyle.CLOWN -> Color(0xFFE53935)
        ShoeStyle.BOOTS -> Color(0xFF4E342E)
        ShoeStyle.CHELSEA_BOOTS -> Color(0xFF2B211E)
        ShoeStyle.LOAFERS -> Color(0xFF3E2723)
        ShoeStyle.HEELS_CUTE -> accent
        ShoeStyle.PLASTIC_SANDAL -> Color(0xFF1E88E5)
        ShoeStyle.FLIP_FLOPS -> Color(0xFF26C6DA)
        ShoeStyle.ROLLER_SKATES -> accent
        ShoeStyle.SNEAKERS -> Color(0xFFF5F7FA)
    }
    val toe = Offset(ankle.x + dir * shoeLen * 0.65f, ankle.y + legW * 0.12f)
    val outline = Color(0xFF231F20).copy(alpha = 0.35f)
    drawLine(outline, ankle, toe, strokeWidth = legW * 0.88f + 3f, cap = StrokeCap.Round)
    drawLine(shoeColor, ankle, toe, strokeWidth = legW * 0.84f, cap = StrokeCap.Round)
    drawCircle(Color.White.copy(alpha = 0.4f), legW * 0.22f, Offset(toe.x - dir * legW * 0.1f, toe.y - legW * 0.18f))

    if (style == ShoeStyle.HEELS_CUTE) {
        drawLine(Color(0xFF212121), Offset(ankle.x - dir * legW * 0.2f, ankle.y + legW * 0.2f), Offset(ankle.x - dir * legW * 0.2f, ankle.y + legW * 0.65f), legW * 0.24f, StrokeCap.Round)
    }
    if (style == ShoeStyle.ROLLER_SKATES) {
        val wy = ankle.y + legW * 0.62f
        val r = legW * 0.28f
        drawCircle(Color(0xFF212121), r, Offset(ankle.x - dir * legW * 0.15f, wy))
        drawCircle(Color(0xFF212121), r, Offset(toe.x, wy))
        drawCircle(Color(0xFFFFD54F), r * 0.4f, Offset(ankle.x - dir * legW * 0.15f, wy))
        drawCircle(Color(0xFFFFD54F), r * 0.4f, Offset(toe.x, wy))
    }
    if (style == ShoeStyle.SNEAKERS) {
        drawLine(accent, Offset(ankle.x, ankle.y - legW * 0.05f), Offset(toe.x - dir * legW * 0.12f, toe.y - legW * 0.05f), 2.6f, StrokeCap.Round)
    }
    if (style == ShoeStyle.LOAFERS || style == ShoeStyle.CHELSEA_BOOTS) {
        drawCircle(Color(0xFFFFD54F), legW * 0.12f, Offset(ankle.x + dir * legW * 0.25f, ankle.y), style = Stroke(2f))
    }
}
