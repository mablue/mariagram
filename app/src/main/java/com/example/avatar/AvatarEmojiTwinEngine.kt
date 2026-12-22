package com.example.avatar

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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class EmojiTwinCategory {
    ALL, CLASSIC, FACES, LOVE, HANDS, PARTY, MOOD, ENERGY
}

enum class TwinAccessory {
    NONE,
    SPARKLES,
    HEARTS,
    LAUGH_TEARS,
    TEARS,
    CRY_STREAM,
    SWEAT,
    ANGER_VEIN,
    STEAM,
    FIRE,
    SNOW,
    CONFETTI,
    STARS,
    ZZZ,
    HALO,
    DEVIL_HORNS,
    CLOWN_NOSE,
    MONEY,
    THINK_BUBBLE,
    QUESTION,
    EXCLAIM,
    MIND_BLOWN,
    ZIP_MOUTH,
    SHUSH_BAR,
    MUSIC,
    LIGHTNING,
    CORNER_SYMBOL,
    GLOW_RING,
    CHECK_BADGE,
    CROSS_BADGE,
    SUN_RAYS,
    MOON_GLOW
}

enum class TwinMotion {
    BOUNCE,
    LAUGH_SHAKE,
    RAGE_VIBRATE,
    FLOAT_DREAM,
    PULSE_LOVE,
    SWAY_WAVE,
    SHIVER,
    POP_SHOCK,
    GLOW_GENTLE
}

data class EmojiTwinSpec(
    val emoji: String,
    val eyeStyle: EyeStyle? = null,
    val eyebrowStyle: EyebrowStyle? = null,
    val mouthStyle: MouthStyle? = null,
    val noseOverride: NoseStyle? = null,
    val skinTint: Color? = null,
    val skinTintAlpha: Float = 0f,
    val blushBoost: Float = 0f,
    val headTiltDeg: Float = 0f,
    val hideEyewearForEyes: Boolean = false,
    val accessory: TwinAccessory = TwinAccessory.NONE,
    val motion: TwinMotion = TwinMotion.GLOW_GENTLE,
    val cornerGlyph: String? = null,
    val bgTop: Color = Color(0xFF2B245C),
    val bgBottom: Color = Color(0xFF4A3A8C)
)

data class EmojiTwinEntry(
    val emoji: String,
    val category: EmojiTwinCategory,
    val spec: EmojiTwinSpec
)

/**
 * Generates a living personalized Avatar-Emoji Twin for ANY standard Unicode emoji.
 * Preserves the user's exact character DNA (species, skin, hair, hat, eyewear, beard, outfit)
 * while translating the emoji's semantic mood into expression, tint, accessory, and animation.
 */
object AvatarEmojiTwinEngine {
    const val TWIN_ANIM_PREFIX = "TWIN:"

    fun encodeTwinAnim(emoji: String): String = "$TWIN_ANIM_PREFIX$emoji"

    fun isTwinAnim(rawAnim: String?): Boolean = rawAnim?.startsWith(TWIN_ANIM_PREFIX) == true

    fun decodeTwinEmoji(rawAnim: String?): String? {
        if (rawAnim == null || !rawAnim.startsWith(TWIN_ANIM_PREFIX)) return null
        return rawAnim.removePrefix(TWIN_ANIM_PREFIX).takeIf { it.isNotBlank() }
    }

    val curatedEntries: List<EmojiTwinEntry> = listOf(
        // --- FACES ---
        e("😀", EmojiTwinCategory.FACES, EmojiTwinSpec("😀", EyeStyle.NORMAL, EyebrowStyle.NORMAL, MouthStyle.GRIN, blushBoost = 0.22f, accessory = TwinAccessory.SPARKLES, motion = TwinMotion.BOUNCE, bgTop = Color(0xFF3E356B), bgBottom = Color(0xFFF4B400))),
        e("😄", EmojiTwinCategory.FACES, EmojiTwinSpec("😄", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.GRIN, blushBoost = 0.28f, accessory = TwinAccessory.STARS, motion = TwinMotion.BOUNCE, bgTop = Color(0xFF2E3192), bgBottom = Color(0xFFF7971E))),
        e("😁", EmojiTwinCategory.FACES, EmojiTwinSpec("😁", EyeStyle.NORMAL, EyebrowStyle.SHOCKED, MouthStyle.BUCK_TEETH, blushBoost = 0.20f, accessory = TwinAccessory.SPARKLES, motion = TwinMotion.POP_SHOCK, bgTop = Color(0xFF1F4068), bgBottom = Color(0xFFE43F5A))),
        e("😂", EmojiTwinCategory.FACES, EmojiTwinSpec("😂", EyeStyle.SLEEPY, EyebrowStyle.SHOCKED, MouthStyle.GRIN, blushBoost = 0.35f, headTiltDeg = -7f, hideEyewearForEyes = true, accessory = TwinAccessory.LAUGH_TEARS, motion = TwinMotion.LAUGH_SHAKE, bgTop = Color(0xFF1D4E89), bgBottom = Color(0xFF38BDF8))),
        e("🤣", EmojiTwinCategory.FACES, EmojiTwinSpec("🤣", EyeStyle.SLEEPY, EyebrowStyle.ANGRY, MouthStyle.GRIN, blushBoost = 0.42f, headTiltDeg = 18f, hideEyewearForEyes = true, accessory = TwinAccessory.LAUGH_TEARS, motion = TwinMotion.LAUGH_SHAKE, bgTop = Color(0xFF4A1942), bgBottom = Color(0xFFFF758F))),
        e("😊", EmojiTwinCategory.FACES, EmojiTwinSpec("😊", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.SMIRK, blushBoost = 0.46f, accessory = TwinAccessory.HEARTS, motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF4A2545), bgBottom = Color(0xFFF28482))),
        e("😉", EmojiTwinCategory.FACES, EmojiTwinSpec("😉", EyeStyle.WINK, EyebrowStyle.FANCY, MouthStyle.SMIRK, blushBoost = 0.2f, headTiltDeg = 5f, hideEyewearForEyes = true, accessory = TwinAccessory.SPARKLES, motion = TwinMotion.SWAY_WAVE, bgTop = Color(0xFF2C2A4A), bgBottom = Color(0xFF907AD6))),
        e("😎", EmojiTwinCategory.FACES, EmojiTwinSpec("😎", EyeStyle.NORMAL, EyebrowStyle.NORMAL, MouthStyle.SMIRK, headTiltDeg = -3f, accessory = TwinAccessory.GLOW_RING, motion = TwinMotion.SWAY_WAVE, bgTop = Color(0xFF0F2027), bgBottom = Color(0xFF2C5364))),
        e("🤩", EmojiTwinCategory.FACES, EmojiTwinSpec("🤩", EyeStyle.LASER, EyebrowStyle.SHOCKED, MouthStyle.GRIN, blushBoost = 0.28f, hideEyewearForEyes = true, accessory = TwinAccessory.STARS, motion = TwinMotion.BOUNCE, bgTop = Color(0xFF3A1C71), bgBottom = Color(0xFFD76D77))),
        e("😜", EmojiTwinCategory.FACES, EmojiTwinSpec("😜", EyeStyle.WINK, EyebrowStyle.FANCY, MouthStyle.TONGUE, headTiltDeg = -6f, hideEyewearForEyes = true, accessory = TwinAccessory.SPARKLES, motion = TwinMotion.SWAY_WAVE, bgTop = Color(0xFF6A1B9A), bgBottom = Color(0xFFEC407A))),
        e("🤪", EmojiTwinCategory.FACES, EmojiTwinSpec("🤪", EyeStyle.GOOGLY, EyebrowStyle.SHOCKED, MouthStyle.TONGUE, headTiltDeg = 10f, hideEyewearForEyes = true, accessory = TwinAccessory.EXCLAIM, motion = TwinMotion.LAUGH_SHAKE, bgTop = Color(0xFF4E0250), bgBottom = Color(0xFFFF8C42))),
        e("😏", EmojiTwinCategory.FACES, EmojiTwinSpec("😏", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.SMIRK, headTiltDeg = -4f, accessory = TwinAccessory.GLOW_RING, motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF232526), bgBottom = Color(0xFF5D4157))),
        e("🤓", EmojiTwinCategory.FACES, EmojiTwinSpec("🤓", EyeStyle.NORMAL, EyebrowStyle.SHOCKED, MouthStyle.BUCK_TEETH, accessory = TwinAccessory.QUESTION, motion = TwinMotion.FLOAT_DREAM, bgTop = Color(0xFF1A2980), bgBottom = Color(0xFF26D0CE))),
        e("🤔", EmojiTwinCategory.FACES, EmojiTwinSpec("🤔", EyeStyle.NORMAL, EyebrowStyle.ANGRY, MouthStyle.SMIRK, headTiltDeg = 7f, accessory = TwinAccessory.THINK_BUBBLE, motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF283048), bgBottom = Color(0xFF63768D))),
        e("🧐", EmojiTwinCategory.FACES, EmojiTwinSpec("🧐", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.SMIRK, headTiltDeg = -5f, accessory = TwinAccessory.QUESTION, motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF2D2A32), bgBottom = Color(0xFF8C7A6B))),
        e("😮", EmojiTwinCategory.FACES, EmojiTwinSpec("😮", EyeStyle.GOOGLY, EyebrowStyle.SHOCKED, MouthStyle.SHOCKED, hideEyewearForEyes = true, accessory = TwinAccessory.EXCLAIM, motion = TwinMotion.POP_SHOCK, bgTop = Color(0xFF312E81), bgBottom = Color(0xFF7C3AED))),
        e("😱", EmojiTwinCategory.FACES, EmojiTwinSpec("😱", EyeStyle.GOOGLY, EyebrowStyle.SHOCKED, MouthStyle.SHOCKED, skinTint = Color(0xFF80DEEA), skinTintAlpha = 0.22f, hideEyewearForEyes = true, accessory = TwinAccessory.SWEAT, motion = TwinMotion.RAGE_VIBRATE, bgTop = Color(0xFF1E3A5F), bgBottom = Color(0xFF3B82F6))),
        e("🤯", EmojiTwinCategory.FACES, EmojiTwinSpec("🤯", EyeStyle.GOOGLY, EyebrowStyle.SHOCKED, MouthStyle.SHOCKED, blushBoost = 0.35f, hideEyewearForEyes = true, accessory = TwinAccessory.MIND_BLOWN, motion = TwinMotion.POP_SHOCK, bgTop = Color(0xFF5B1B6C), bgBottom = Color(0xFFFF5E62))),
        e("😬", EmojiTwinCategory.FACES, EmojiTwinSpec("😬", EyeStyle.NORMAL, EyebrowStyle.SHOCKED, MouthStyle.GRILLZ, accessory = TwinAccessory.SWEAT, motion = TwinMotion.SHIVER, bgTop = Color(0xFF2F3E46), bgBottom = Color(0xFF52796F))),
        e("🙄", EmojiTwinCategory.FACES, EmojiTwinSpec("🙄", EyeStyle.GOOGLY, EyebrowStyle.UNIBROW, MouthStyle.SMIRK, headTiltDeg = -4f, accessory = TwinAccessory.NONE, motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF2B2D42), bgBottom = Color(0xFF6C757D))),
        e("🤫", EmojiTwinCategory.FACES, EmojiTwinSpec("🤫", EyeStyle.WINK, EyebrowStyle.FANCY, MouthStyle.SMIRK, accessory = TwinAccessory.SHUSH_BAR, motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF1F242D), bgBottom = Color(0xFF4A4E69))),
        e("🤐", EmojiTwinCategory.FACES, EmojiTwinSpec("🤐", EyeStyle.NORMAL, EyebrowStyle.NORMAL, MouthStyle.SMIRK, accessory = TwinAccessory.ZIP_MOUTH, motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF263238), bgBottom = Color(0xFF607D8B))),
        e("😅", EmojiTwinCategory.FACES, EmojiTwinSpec("😅", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.GRIN, blushBoost = 0.25f, accessory = TwinAccessory.SWEAT, motion = TwinMotion.SWAY_WAVE, bgTop = Color(0xFF1D4E89), bgBottom = Color(0xFF60A5FA))),
        e("🤑", EmojiTwinCategory.FACES, EmojiTwinSpec("🤑", EyeStyle.MONEY, EyebrowStyle.FANCY, MouthStyle.GRILLZ, hideEyewearForEyes = true, accessory = TwinAccessory.MONEY, motion = TwinMotion.BOUNCE, bgTop = Color(0xFF134E4A), bgBottom = Color(0xFF10B981))),
        e("🤡", EmojiTwinCategory.FACES, EmojiTwinSpec("🤡", EyeStyle.GOOGLY, EyebrowStyle.FANCY, MouthStyle.GRIN, noseOverride = NoseStyle.CLOWN, blushBoost = 0.48f, hideEyewearForEyes = true, accessory = TwinAccessory.CLOWN_NOSE, motion = TwinMotion.LAUGH_SHAKE, bgTop = Color(0xFF7F1D1D), bgBottom = Color(0xFFFBBF24))),
        e("😇", EmojiTwinCategory.FACES, EmojiTwinSpec("😇", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.GRIN, blushBoost = 0.3f, accessory = TwinAccessory.HALO, motion = TwinMotion.FLOAT_DREAM, bgTop = Color(0xFF1E3A8A), bgBottom = Color(0xFF93C5FD))),
        e("😈", EmojiTwinCategory.FACES, EmojiTwinSpec("😈", EyeStyle.LASER, EyebrowStyle.ANGRY, MouthStyle.SMIRK, skinTint = Color(0xFF8E24AA), skinTintAlpha = 0.26f, hideEyewearForEyes = true, accessory = TwinAccessory.DEVIL_HORNS, motion = TwinMotion.RAGE_VIBRATE, bgTop = Color(0xFF3B0764), bgBottom = Color(0xFF9333EA))),
        e("💀", EmojiTwinCategory.FACES, EmojiTwinSpec("💀", EyeStyle.SLEEPY, EyebrowStyle.SHOCKED, MouthStyle.SHOCKED, skinTint = Color(0xFFE2E8F0), skinTintAlpha = 0.45f, hideEyewearForEyes = true, accessory = TwinAccessory.CORNER_SYMBOL, cornerGlyph = "💀", motion = TwinMotion.FLOAT_DREAM, bgTop = Color(0xFF0F172A), bgBottom = Color(0xFF475569))),
        e("🤠", EmojiTwinCategory.FACES, EmojiTwinSpec("🤠", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.GRIN, accessory = TwinAccessory.CORNER_SYMBOL, cornerGlyph = "🤠", motion = TwinMotion.BOUNCE, bgTop = Color(0xFF5D4037), bgBottom = Color(0xFFD97706))),
        e("🫠", EmojiTwinCategory.FACES, EmojiTwinSpec("🫠", EyeStyle.SLEEPY, EyebrowStyle.NORMAL, MouthStyle.SMIRK, blushBoost = 0.32f, headTiltDeg = 12f, skinTint = Color(0xFFFBBF24), skinTintAlpha = 0.22f, accessory = TwinAccessory.SWEAT, motion = TwinMotion.FLOAT_DREAM, bgTop = Color(0xFF78350F), bgBottom = Color(0xFFF59E0B))),

        // --- LOVE ---
        e("😍", EmojiTwinCategory.LOVE, EmojiTwinSpec("😍", EyeStyle.HEART, EyebrowStyle.FANCY, MouthStyle.GRIN, blushBoost = 0.45f, hideEyewearForEyes = true, accessory = TwinAccessory.HEARTS, motion = TwinMotion.PULSE_LOVE, bgTop = Color(0xFF831843), bgBottom = Color(0xFFF472B6))),
        e("🥰", EmojiTwinCategory.LOVE, EmojiTwinSpec("🥰", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.SMIRK, blushBoost = 0.56f, headTiltDeg = -5f, accessory = TwinAccessory.HEARTS, motion = TwinMotion.PULSE_LOVE, bgTop = Color(0xFF9D174D), bgBottom = Color(0xFFFB7185))),
        e("😘", EmojiTwinCategory.LOVE, EmojiTwinSpec("😘", EyeStyle.WINK, EyebrowStyle.FANCY, MouthStyle.SHOCKED, blushBoost = 0.42f, hideEyewearForEyes = true, accessory = TwinAccessory.HEARTS, cornerGlyph = "💋", motion = TwinMotion.PULSE_LOVE, bgTop = Color(0xFF701A75), bgBottom = Color(0xFFEC4899))),
        e("❤️", EmojiTwinCategory.LOVE, EmojiTwinSpec("❤️", EyeStyle.HEART, EyebrowStyle.FANCY, MouthStyle.GRIN, blushBoost = 0.4f, hideEyewearForEyes = true, accessory = TwinAccessory.HEARTS, cornerGlyph = "❤️", motion = TwinMotion.PULSE_LOVE, bgTop = Color(0xFF881337), bgBottom = Color(0xFFE11D48))),
        e("💖", EmojiTwinCategory.LOVE, EmojiTwinSpec("💖", EyeStyle.HEART, EyebrowStyle.FANCY, MouthStyle.GRIN, blushBoost = 0.45f, hideEyewearForEyes = true, accessory = TwinAccessory.SPARKLES, cornerGlyph = "💖", motion = TwinMotion.PULSE_LOVE, bgTop = Color(0xFF86198F), bgBottom = Color(0xFFF472B6))),
        e("💗", EmojiTwinCategory.LOVE, EmojiTwinSpec("💗", EyeStyle.HEART, EyebrowStyle.FANCY, MouthStyle.SMIRK, blushBoost = 0.48f, hideEyewearForEyes = true, accessory = TwinAccessory.HEARTS, cornerGlyph = "💗", motion = TwinMotion.PULSE_LOVE, bgTop = Color(0xFF9D174D), bgBottom = Color(0xFFF9A8D4))),
        e("🥺", EmojiTwinCategory.LOVE, EmojiTwinSpec("🥺", EyeStyle.GOOGLY, EyebrowStyle.SHOCKED, MouthStyle.SMIRK, blushBoost = 0.4f, headTiltDeg = 6f, hideEyewearForEyes = true, accessory = TwinAccessory.TEARS, motion = TwinMotion.FLOAT_DREAM, bgTop = Color(0xFF312E81), bgBottom = Color(0xFFA78BFA))),
        e("🤗", EmojiTwinCategory.LOVE, EmojiTwinSpec("🤗", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.GRIN, blushBoost = 0.36f, accessory = TwinAccessory.HEARTS, cornerGlyph = "🤗", motion = TwinMotion.SWAY_WAVE, bgTop = Color(0xFF7C2D12), bgBottom = Color(0xFFFB923C))),
        e("💔", EmojiTwinCategory.LOVE, EmojiTwinSpec("💔", EyeStyle.SLEEPY, EyebrowStyle.SHOCKED, MouthStyle.SMIRK, skinTint = Color(0xFF94A3B8), skinTintAlpha = 0.22f, hideEyewearForEyes = true, accessory = TwinAccessory.TEARS, cornerGlyph = "💔", motion = TwinMotion.FLOAT_DREAM, bgTop = Color(0xFF1F2937), bgBottom = Color(0xFF9F1239))),
        e("💋", EmojiTwinCategory.LOVE, EmojiTwinSpec("💋", EyeStyle.WINK, EyebrowStyle.FANCY, MouthStyle.SMIRK, blushBoost = 0.45f, hideEyewearForEyes = true, accessory = TwinAccessory.HEARTS, cornerGlyph = "💋", motion = TwinMotion.PULSE_LOVE, bgTop = Color(0xFF881337), bgBottom = Color(0xFFF43F5E))),
        e("🌹", EmojiTwinCategory.LOVE, EmojiTwinSpec("🌹", EyeStyle.HEART, EyebrowStyle.FANCY, MouthStyle.SMIRK, blushBoost = 0.32f, hideEyewearForEyes = true, accessory = TwinAccessory.SPARKLES, cornerGlyph = "🌹", motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF4C0519), bgBottom = Color(0xFFBE123C))),
        e("💌", EmojiTwinCategory.LOVE, EmojiTwinSpec("💌", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.GRIN, blushBoost = 0.36f, accessory = TwinAccessory.HEARTS, cornerGlyph = "💌", motion = TwinMotion.FLOAT_DREAM, bgTop = Color(0xFF701A75), bgBottom = Color(0xFFF0ABFC))),

        // --- HANDS & REACTIONS ---
        e("👍", EmojiTwinCategory.HANDS, EmojiTwinSpec("👍", EyeStyle.WINK, EyebrowStyle.FANCY, MouthStyle.GRIN, hideEyewearForEyes = true, accessory = TwinAccessory.CORNER_SYMBOL, cornerGlyph = "👍", motion = TwinMotion.BOUNCE, bgTop = Color(0xFF064E3B), bgBottom = Color(0xFF10B981))),
        e("👎", EmojiTwinCategory.HANDS, EmojiTwinSpec("👎", EyeStyle.NORMAL, EyebrowStyle.ANGRY, MouthStyle.SMIRK, accessory = TwinAccessory.CORNER_SYMBOL, cornerGlyph = "👎", motion = TwinMotion.SWAY_WAVE, bgTop = Color(0xFF450A0A), bgBottom = Color(0xFF991B1B))),
        e("👏", EmojiTwinCategory.HANDS, EmojiTwinSpec("👏", EyeStyle.NORMAL, EyebrowStyle.SHOCKED, MouthStyle.GRIN, blushBoost = 0.2f, accessory = TwinAccessory.SPARKLES, cornerGlyph = "👏", motion = TwinMotion.BOUNCE, bgTop = Color(0xFF1E3A8A), bgBottom = Color(0xFF38BDF8))),
        e("🙌", EmojiTwinCategory.HANDS, EmojiTwinSpec("🙌", EyeStyle.LASER, EyebrowStyle.SHOCKED, MouthStyle.GRIN, hideEyewearForEyes = true, accessory = TwinAccessory.STARS, cornerGlyph = "🙌", motion = TwinMotion.BOUNCE, bgTop = Color(0xFF4C1D95), bgBottom = Color(0xFFA855F7))),
        e("🙏", EmojiTwinCategory.HANDS, EmojiTwinSpec("🙏", EyeStyle.SLEEPY, EyebrowStyle.FANCY, MouthStyle.SMIRK, blushBoost = 0.25f, hideEyewearForEyes = true, accessory = TwinAccessory.HALO, cornerGlyph = "🙏", motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF1E3A5F), bgBottom = Color(0xFF60A5FA))),
        e("👋", EmojiTwinCategory.HANDS, EmojiTwinSpec("👋", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.GRIN, headTiltDeg = -5f, accessory = TwinAccessory.CORNER_SYMBOL, cornerGlyph = "👋", motion = TwinMotion.SWAY_WAVE, bgTop = Color(0xFF2D1E63), bgBottom = Color(0xFFE04F9A))),
        e("🤝", EmojiTwinCategory.HANDS, EmojiTwinSpec("🤝", EyeStyle.NORMAL, EyebrowStyle.NORMAL, MouthStyle.GRIN, accessory = TwinAccessory.SPARKLES, cornerGlyph = "🤝", motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF0F766E), bgBottom = Color(0xFF2DD4BF))),
        e("💪", EmojiTwinCategory.HANDS, EmojiTwinSpec("💪", EyeStyle.LASER, EyebrowStyle.ANGRY, MouthStyle.GRIN, hideEyewearForEyes = true, accessory = TwinAccessory.LIGHTNING, cornerGlyph = "💪", motion = TwinMotion.POP_SHOCK, bgTop = Color(0xFF7C2D12), bgBottom = Color(0xFFF97316))),
        e("✌️", EmojiTwinCategory.HANDS, EmojiTwinSpec("✌️", EyeStyle.WINK, EyebrowStyle.FANCY, MouthStyle.SMIRK, headTiltDeg = 5f, hideEyewearForEyes = true, accessory = TwinAccessory.SPARKLES, cornerGlyph = "✌️", motion = TwinMotion.SWAY_WAVE, bgTop = Color(0xFF312E81), bgBottom = Color(0xFF6366F1))),
        e("🤞", EmojiTwinCategory.HANDS, EmojiTwinSpec("🤞", EyeStyle.SLEEPY, EyebrowStyle.SHOCKED, MouthStyle.SMIRK, hideEyewearForEyes = true, accessory = TwinAccessory.STARS, cornerGlyph = "🤞", motion = TwinMotion.FLOAT_DREAM, bgTop = Color(0xFF155E75), bgBottom = Color(0xFF22D3EE))),
        e("👌", EmojiTwinCategory.HANDS, EmojiTwinSpec("👌", EyeStyle.WINK, EyebrowStyle.FANCY, MouthStyle.GRIN, hideEyewearForEyes = true, accessory = TwinAccessory.SPARKLES, cornerGlyph = "👌", motion = TwinMotion.BOUNCE, bgTop = Color(0xFF166534), bgBottom = Color(0xFF4ADE80))),
        e("🫡", EmojiTwinCategory.HANDS, EmojiTwinSpec("🫡", EyeStyle.NORMAL, EyebrowStyle.NORMAL, MouthStyle.SMIRK, accessory = TwinAccessory.CHECK_BADGE, cornerGlyph = "🫡", motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF1E293B), bgBottom = Color(0xFF0EA5E9))),

        // --- PARTY & FUN ---
        e("🎉", EmojiTwinCategory.PARTY, EmojiTwinSpec("🎉", EyeStyle.NORMAL, EyebrowStyle.SHOCKED, MouthStyle.GRIN, blushBoost = 0.25f, accessory = TwinAccessory.CONFETTI, cornerGlyph = "🎉", motion = TwinMotion.BOUNCE, bgTop = Color(0xFF1D4E89), bgBottom = Color(0xFFE04F9A))),
        e("🥳", EmojiTwinCategory.PARTY, EmojiTwinSpec("🥳", EyeStyle.WINK, EyebrowStyle.SHOCKED, MouthStyle.GRIN, blushBoost = 0.35f, hideEyewearForEyes = true, accessory = TwinAccessory.CONFETTI, cornerGlyph = "🥳", motion = TwinMotion.LAUGH_SHAKE, bgTop = Color(0xFF5B21B6), bgBottom = Color(0xFFEC4899))),
        e("🎊", EmojiTwinCategory.PARTY, EmojiTwinSpec("🎊", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.GRIN, accessory = TwinAccessory.CONFETTI, cornerGlyph = "🎊", motion = TwinMotion.BOUNCE, bgTop = Color(0xFF701A75), bgBottom = Color(0xFFF59E0B))),
        e("🎂", EmojiTwinCategory.PARTY, EmojiTwinSpec("🎂", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.GRIN, blushBoost = 0.28f, accessory = TwinAccessory.CONFETTI, cornerGlyph = "🎂", motion = TwinMotion.BOUNCE, bgTop = Color(0xFF831843), bgBottom = Color(0xFFFBBF24))),
        e("🎁", EmojiTwinCategory.PARTY, EmojiTwinSpec("🎁", EyeStyle.GOOGLY, EyebrowStyle.SHOCKED, MouthStyle.GRIN, hideEyewearForEyes = true, accessory = TwinAccessory.SPARKLES, cornerGlyph = "🎁", motion = TwinMotion.POP_SHOCK, bgTop = Color(0xFF7F1D1D), bgBottom = Color(0xFFF43F5E))),
        e("🏆", EmojiTwinCategory.PARTY, EmojiTwinSpec("🏆", EyeStyle.LASER, EyebrowStyle.FANCY, MouthStyle.GRIN, hideEyewearForEyes = true, accessory = TwinAccessory.STARS, cornerGlyph = "🏆", motion = TwinMotion.BOUNCE, bgTop = Color(0xFF713F12), bgBottom = Color(0xFFFACC15))),
        e("👑", EmojiTwinCategory.PARTY, EmojiTwinSpec("👑", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.SMIRK, accessory = TwinAccessory.STARS, cornerGlyph = "👑", motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF422006), bgBottom = Color(0xFFEAB308))),
        e("🎵", EmojiTwinCategory.PARTY, EmojiTwinSpec("🎵", EyeStyle.SLEEPY, EyebrowStyle.FANCY, MouthStyle.SMIRK, headTiltDeg = -6f, hideEyewearForEyes = true, accessory = TwinAccessory.MUSIC, motion = TwinMotion.SWAY_WAVE, bgTop = Color(0xFF312E81), bgBottom = Color(0xFFEC4899))),
        e("☕", EmojiTwinCategory.PARTY, EmojiTwinSpec("☕", EyeStyle.SLEEPY, EyebrowStyle.NORMAL, MouthStyle.SMIRK, hideEyewearForEyes = true, accessory = TwinAccessory.STEAM, cornerGlyph = "☕", motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF3E2723), bgBottom = Color(0xFF8D6E63))),
        e("🍕", EmojiTwinCategory.PARTY, EmojiTwinSpec("🍕", EyeStyle.HEART, EyebrowStyle.FANCY, MouthStyle.TONGUE, hideEyewearForEyes = true, accessory = TwinAccessory.SPARKLES, cornerGlyph = "🍕", motion = TwinMotion.BOUNCE, bgTop = Color(0xFF7C2D12), bgBottom = Color(0xFFF59E0B))),
        e("🎮", EmojiTwinCategory.PARTY, EmojiTwinSpec("🎮", EyeStyle.LASER, EyebrowStyle.ANGRY, MouthStyle.GRIN, hideEyewearForEyes = true, accessory = TwinAccessory.LIGHTNING, cornerGlyph = "🎮", motion = TwinMotion.LAUGH_SHAKE, bgTop = Color(0xFF1E1B4B), bgBottom = Color(0xFF7C3AED))),
        e("💎", EmojiTwinCategory.PARTY, EmojiTwinSpec("💎", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.GRILLZ, accessory = TwinAccessory.SPARKLES, cornerGlyph = "💎", motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF0C4A6E), bgBottom = Color(0xFF38BDF8))),

        // --- MOOD & WEATHER ---
        e("😢", EmojiTwinCategory.MOOD, EmojiTwinSpec("😢", EyeStyle.NORMAL, EyebrowStyle.SHOCKED, MouthStyle.SMIRK, headTiltDeg = 4f, hideEyewearForEyes = true, accessory = TwinAccessory.TEARS, motion = TwinMotion.FLOAT_DREAM, bgTop = Color(0xFF1E3A5F), bgBottom = Color(0xFF3B82F6))),
        e("😭", EmojiTwinCategory.MOOD, EmojiTwinSpec("😭", EyeStyle.SLEEPY, EyebrowStyle.SHOCKED, MouthStyle.SHOCKED, blushBoost = 0.2f, hideEyewearForEyes = true, accessory = TwinAccessory.CRY_STREAM, motion = TwinMotion.SHIVER, bgTop = Color(0xFF172554), bgBottom = Color(0xFF60A5FA))),
        e("😡", EmojiTwinCategory.MOOD, EmojiTwinSpec("😡", EyeStyle.LASER, EyebrowStyle.ANGRY, MouthStyle.GRILLZ, skinTint = Color(0xFFEF4444), skinTintAlpha = 0.34f, hideEyewearForEyes = true, accessory = TwinAccessory.ANGER_VEIN, motion = TwinMotion.RAGE_VIBRATE, bgTop = Color(0xFF450A0A), bgBottom = Color(0xFFDC2626))),
        e("😤", EmojiTwinCategory.MOOD, EmojiTwinSpec("😤", EyeStyle.NORMAL, EyebrowStyle.ANGRY, MouthStyle.SMIRK, skinTint = Color(0xFFF97316), skinTintAlpha = 0.18f, accessory = TwinAccessory.STEAM, motion = TwinMotion.RAGE_VIBRATE, bgTop = Color(0xFF7C2D12), bgBottom = Color(0xFFEA580C))),
        e("🤬", EmojiTwinCategory.MOOD, EmojiTwinSpec("🤬", EyeStyle.LASER, EyebrowStyle.ANGRY, MouthStyle.SHOCKED, skinTint = Color(0xFFDC2626), skinTintAlpha = 0.42f, hideEyewearForEyes = true, accessory = TwinAccessory.ANGER_VEIN, cornerGlyph = "#$!", motion = TwinMotion.RAGE_VIBRATE, bgTop = Color(0xFF3B0000), bgBottom = Color(0xFFEF4444))),
        e("🥶", EmojiTwinCategory.MOOD, EmojiTwinSpec("🥶", EyeStyle.GOOGLY, EyebrowStyle.SHOCKED, MouthStyle.GRILLZ, skinTint = Color(0xFF38BDF8), skinTintAlpha = 0.36f, hideEyewearForEyes = true, accessory = TwinAccessory.SNOW, motion = TwinMotion.SHIVER, bgTop = Color(0xFF0C4A6E), bgBottom = Color(0xFF7DD3FC))),
        e("🥵", EmojiTwinCategory.MOOD, EmojiTwinSpec("🥵", EyeStyle.GOOGLY, EyebrowStyle.SHOCKED, MouthStyle.TONGUE, skinTint = Color(0xFFEF4444), skinTintAlpha = 0.30f, hideEyewearForEyes = true, accessory = TwinAccessory.SWEAT, motion = TwinMotion.SHIVER, bgTop = Color(0xFF7C2D12), bgBottom = Color(0xFFF97316))),
        e("😴", EmojiTwinCategory.MOOD, EmojiTwinSpec("😴", EyeStyle.SLEEPY, EyebrowStyle.NORMAL, MouthStyle.SHOCKED, headTiltDeg = -9f, hideEyewearForEyes = true, accessory = TwinAccessory.ZZZ, motion = TwinMotion.FLOAT_DREAM, bgTop = Color(0xFF0F172A), bgBottom = Color(0xFF334155))),
        e("🥱", EmojiTwinCategory.MOOD, EmojiTwinSpec("🥱", EyeStyle.SLEEPY, EyebrowStyle.NORMAL, MouthStyle.SHOCKED, headTiltDeg = 6f, hideEyewearForEyes = true, accessory = TwinAccessory.ZZZ, motion = TwinMotion.FLOAT_DREAM, bgTop = Color(0xFF1E293B), bgBottom = Color(0xFF64748B))),
        e("🤢", EmojiTwinCategory.MOOD, EmojiTwinSpec("🤢", EyeStyle.SLEEPY, EyebrowStyle.ANGRY, MouthStyle.SMIRK, skinTint = Color(0xFF4ADE80), skinTintAlpha = 0.36f, hideEyewearForEyes = true, accessory = TwinAccessory.SWEAT, motion = TwinMotion.SHIVER, bgTop = Color(0xFF14532D), bgBottom = Color(0xFF4ADE80))),
        e("😷", EmojiTwinCategory.MOOD, EmojiTwinSpec("😷", EyeStyle.SLEEPY, EyebrowStyle.NORMAL, MouthStyle.SMIRK, hideEyewearForEyes = true, accessory = TwinAccessory.CORNER_SYMBOL, cornerGlyph = "😷", motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF1E3A5F), bgBottom = Color(0xFF475569))),
        e("☀️", EmojiTwinCategory.MOOD, EmojiTwinSpec("☀️", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.GRIN, blushBoost = 0.2f, accessory = TwinAccessory.SUN_RAYS, cornerGlyph = "☀️", motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF92400E), bgBottom = Color(0xFFFACC15))),
        e("🌙", EmojiTwinCategory.MOOD, EmojiTwinSpec("🌙", EyeStyle.SLEEPY, EyebrowStyle.FANCY, MouthStyle.SMIRK, hideEyewearForEyes = true, accessory = TwinAccessory.MOON_GLOW, cornerGlyph = "🌙", motion = TwinMotion.FLOAT_DREAM, bgTop = Color(0xFF0F172A), bgBottom = Color(0xFF312E81))),

        // --- ENERGY & SYMBOLS ---
        e("🔥", EmojiTwinCategory.ENERGY, EmojiTwinSpec("🔥", EyeStyle.LASER, EyebrowStyle.ANGRY, MouthStyle.GRIN, blushBoost = 0.2f, hideEyewearForEyes = true, accessory = TwinAccessory.FIRE, cornerGlyph = "🔥", motion = TwinMotion.POP_SHOCK, bgTop = Color(0xFF7F1D1D), bgBottom = Color(0xFFFB923C))),
        e("🚀", EmojiTwinCategory.ENERGY, EmojiTwinSpec("🚀", EyeStyle.LASER, EyebrowStyle.SHOCKED, MouthStyle.GRIN, hideEyewearForEyes = true, accessory = TwinAccessory.STARS, cornerGlyph = "🚀", motion = TwinMotion.BOUNCE, bgTop = Color(0xFF1E1B4B), bgBottom = Color(0xFFD946EF))),
        e("💯", EmojiTwinCategory.ENERGY, EmojiTwinSpec("💯", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.GRILLZ, accessory = TwinAccessory.SPARKLES, cornerGlyph = "💯", motion = TwinMotion.POP_SHOCK, bgTop = Color(0xFF7F1D1D), bgBottom = Color(0xFFF43F5E))),
        e("⚡", EmojiTwinCategory.ENERGY, EmojiTwinSpec("⚡", EyeStyle.LASER, EyebrowStyle.SHOCKED, MouthStyle.GRIN, hideEyewearForEyes = true, accessory = TwinAccessory.LIGHTNING, cornerGlyph = "⚡", motion = TwinMotion.RAGE_VIBRATE, bgTop = Color(0xFF1E3A8A), bgBottom = Color(0xFFFACC15))),
        e("✨", EmojiTwinCategory.ENERGY, EmojiTwinSpec("✨", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.GRIN, blushBoost = 0.25f, accessory = TwinAccessory.SPARKLES, cornerGlyph = "✨", motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF3B0764), bgBottom = Color(0xFFC084FC))),
        e("👀", EmojiTwinCategory.ENERGY, EmojiTwinSpec("👀", EyeStyle.GOOGLY, EyebrowStyle.SHOCKED, MouthStyle.SMIRK, headTiltDeg = 6f, hideEyewearForEyes = true, accessory = TwinAccessory.CORNER_SYMBOL, cornerGlyph = "👀", motion = TwinMotion.SWAY_WAVE, bgTop = Color(0xFF1E293B), bgBottom = Color(0xFF64748B))),
        e("💡", EmojiTwinCategory.ENERGY, EmojiTwinSpec("💡", EyeStyle.NORMAL, EyebrowStyle.SHOCKED, MouthStyle.GRIN, accessory = TwinAccessory.STARS, cornerGlyph = "💡", motion = TwinMotion.POP_SHOCK, bgTop = Color(0xFF713F12), bgBottom = Color(0xFFFDE047))),
        e("✅", EmojiTwinCategory.ENERGY, EmojiTwinSpec("✅", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.GRIN, accessory = TwinAccessory.CHECK_BADGE, motion = TwinMotion.BOUNCE, bgTop = Color(0xFF064E3B), bgBottom = Color(0xFF22C55E))),
        e("❌", EmojiTwinCategory.ENERGY, EmojiTwinSpec("❌", EyeStyle.NORMAL, EyebrowStyle.ANGRY, MouthStyle.SMIRK, accessory = TwinAccessory.CROSS_BADGE, motion = TwinMotion.RAGE_VIBRATE, bgTop = Color(0xFF450A0A), bgBottom = Color(0xFFEF4444))),
        e("❓", EmojiTwinCategory.ENERGY, EmojiTwinSpec("❓", EyeStyle.GOOGLY, EyebrowStyle.SHOCKED, MouthStyle.SMIRK, headTiltDeg = 8f, hideEyewearForEyes = true, accessory = TwinAccessory.QUESTION, motion = TwinMotion.SWAY_WAVE, bgTop = Color(0xFF1E3A5F), bgBottom = Color(0xFF60A5FA))),
        e("⚔️", EmojiTwinCategory.ENERGY, EmojiTwinSpec("⚔️", EyeStyle.LASER, EyebrowStyle.ANGRY, MouthStyle.GRIN, hideEyewearForEyes = true, accessory = TwinAccessory.LIGHTNING, cornerGlyph = "⚔️", motion = TwinMotion.RAGE_VIBRATE, bgTop = Color(0xFF6A040F), bgBottom = Color(0xFFE85D04))),
        e("🌟", EmojiTwinCategory.ENERGY, EmojiTwinSpec("🌟", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.GRIN, accessory = TwinAccessory.STARS, cornerGlyph = "🌟", motion = TwinMotion.BOUNCE, bgTop = Color(0xFF422006), bgBottom = Color(0xFFFACC15))),

        // --- CLASSIC & NOSTALGIA ---
        e("🍵", EmojiTwinCategory.CLASSIC, EmojiTwinSpec("🍵", EyeStyle.SLEEPY, EyebrowStyle.CLASSIC_THICK, MouthStyle.SMIRK, hideEyewearForEyes = true, accessory = TwinAccessory.STEAM, cornerGlyph = "🍵", motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF4E2A1E), bgBottom = Color(0xFFBC6C25))),
        e("🫖", EmojiTwinCategory.CLASSIC, EmojiTwinSpec("🫖", EyeStyle.NORMAL, EyebrowStyle.CLASSIC_THICK, MouthStyle.LAUGH_WIDE, accessory = TwinAccessory.STEAM, cornerGlyph = "🫖", motion = TwinMotion.BOUNCE, bgTop = Color(0xFF6A3D00), bgBottom = Color(0xFFFFCA28))),
        e("🚗", EmojiTwinCategory.CLASSIC, EmojiTwinSpec("🚗", EyeStyle.SMUG_HALF, EyebrowStyle.CLASSIC_THICK, MouthStyle.GRIN, accessory = TwinAccessory.SPARKLES, cornerGlyph = "🚗", motion = TwinMotion.SWAY_WAVE, bgTop = Color(0xFF3E2A6E), bgBottom = Color(0xFFFFA726))),
        e("🚙", EmojiTwinCategory.CLASSIC, EmojiTwinSpec("🚙", EyeStyle.WINK, EyebrowStyle.CLASSIC_THICK, MouthStyle.LAUGH_WIDE, hideEyewearForEyes = true, accessory = TwinAccessory.SUN_RAYS, cornerGlyph = "🚙", motion = TwinMotion.BOUNCE, bgTop = Color(0xFF0D47A1), bgBottom = Color(0xFF42A5F5))),
        e("🚐", EmojiTwinCategory.CLASSIC, EmojiTwinSpec("🚐", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.WHISTLE, accessory = TwinAccessory.MUSIC, cornerGlyph = "🚐", motion = TwinMotion.BOUNCE, bgTop = Color(0xFFE65100), bgBottom = Color(0xFFFFCA28))),
        e("🏍️", EmojiTwinCategory.CLASSIC, EmojiTwinSpec("🏍️", EyeStyle.WINK, EyebrowStyle.ANGRY, MouthStyle.GRIN, hideEyewearForEyes = true, accessory = TwinAccessory.FIRE, cornerGlyph = "🏍️", motion = TwinMotion.RAGE_VIBRATE, bgTop = Color(0xFF7F1D1D), bgBottom = Color(0xFFFB923C))),
        e("🛵", EmojiTwinCategory.CLASSIC, EmojiTwinSpec("🛵", EyeStyle.SPARKLE_GLAM, EyebrowStyle.SCULPTED, MouthStyle.KISS_POUT, blushBoost = 0.35f, hideEyewearForEyes = true, accessory = TwinAccessory.HEARTS, cornerGlyph = "🛵", motion = TwinMotion.SWAY_WAVE, bgTop = Color(0xFF831843), bgBottom = Color(0xFFF48FB1))),
        e("🚲", EmojiTwinCategory.CLASSIC, EmojiTwinSpec("🚲", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.GRIN, accessory = TwinAccessory.SPARKLES, cornerGlyph = "🚲", motion = TwinMotion.SWAY_WAVE, bgTop = Color(0xFF00695C), bgBottom = Color(0xFF4DB6AC))),
        e("🍦", EmojiTwinCategory.CLASSIC, EmojiTwinSpec("🍦", EyeStyle.SPARKLE_GLAM, EyebrowStyle.FANCY, MouthStyle.TONGUE, hideEyewearForEyes = true, accessory = TwinAccessory.STARS, cornerGlyph = "🍦", motion = TwinMotion.BOUNCE, bgTop = Color(0xFF0E7490), bgBottom = Color(0xFFFACC15))),
        e("💐", EmojiTwinCategory.CLASSIC, EmojiTwinSpec("💐", EyeStyle.HEART, EyebrowStyle.SCULPTED, MouthStyle.KISS_POUT, blushBoost = 0.42f, hideEyewearForEyes = true, accessory = TwinAccessory.HEARTS, cornerGlyph = "💐", motion = TwinMotion.PULSE_LOVE, bgTop = Color(0xFF881337), bgBottom = Color(0xFFF472B6))),
        e("📻", EmojiTwinCategory.CLASSIC, EmojiTwinSpec("📻", EyeStyle.NORMAL, EyebrowStyle.FANCY, MouthStyle.LAUGH_WIDE, accessory = TwinAccessory.MUSIC, cornerGlyph = "📻", motion = TwinMotion.SWAY_WAVE, bgTop = Color(0xFF4C1D95), bgBottom = Color(0xFFEC4899))),
        e("📷", EmojiTwinCategory.CLASSIC, EmojiTwinSpec("📷", EyeStyle.WINK, EyebrowStyle.FANCY, MouthStyle.SMIRK, hideEyewearForEyes = true, accessory = TwinAccessory.SPARKLES, cornerGlyph = "📷", motion = TwinMotion.POP_SHOCK, bgTop = Color(0xFF263238), bgBottom = Color(0xFF607D8B))),
        e("🌻", EmojiTwinCategory.CLASSIC, EmojiTwinSpec("🌻", EyeStyle.NORMAL, EyebrowStyle.CLASSIC_THICK, MouthStyle.GRIN, accessory = TwinAccessory.SUN_RAYS, cornerGlyph = "🌻", motion = TwinMotion.GLOW_GENTLE, bgTop = Color(0xFF1B1B3A), bgBottom = Color(0xFFF59E0B))),
        e("🪕", EmojiTwinCategory.CLASSIC, EmojiTwinSpec("🪕", EyeStyle.SLEEPY, EyebrowStyle.FANCY, MouthStyle.SMIRK, hideEyewearForEyes = true, accessory = TwinAccessory.MUSIC, cornerGlyph = "🪕", motion = TwinMotion.SWAY_WAVE, bgTop = Color(0xFF004D40), bgBottom = Color(0xFF26A69A))),
        e("🎲", EmojiTwinCategory.CLASSIC, EmojiTwinSpec("🎲", EyeStyle.SMUG_HALF, EyebrowStyle.CLASSIC_THICK, MouthStyle.SMIRK, accessory = TwinAccessory.STARS, cornerGlyph = "🎲", motion = TwinMotion.BOUNCE, bgTop = Color(0xFF3E2723), bgBottom = Color(0xFFD7A86E))),
        e("🥸", EmojiTwinCategory.CLASSIC, EmojiTwinSpec("🥸", EyeStyle.GOOGLY, EyebrowStyle.UNIBROW, MouthStyle.SMIRK, noseOverride = NoseStyle.AQUILINE, accessory = TwinAccessory.SPARKLES, cornerGlyph = "🥸", motion = TwinMotion.LAUGH_SHAKE, bgTop = Color(0xFF2D2A32), bgBottom = Color(0xFF8C7A6B)))
    )

    private val curatedMap: Map<String, EmojiTwinSpec> = curatedEntries.associate { it.emoji to it.spec }

    private fun e(emoji: String, category: EmojiTwinCategory, spec: EmojiTwinSpec) =
        EmojiTwinEntry(emoji, category, spec)

    /**
     * Returns an exact crafted twin spec for curated emojis, or deterministically synthesizes
     * a coherent animated twin spec for ANY arbitrary Unicode emoji on-device.
     */
    fun specFor(rawEmoji: String): EmojiTwinSpec {
        val emoji = rawEmoji.trim().ifEmpty { "😀" }
        curatedMap[emoji]?.let { return it }
        // Strip variation selector FE0F fallback check
        val stripped = emoji.replace("\uFE0F", "")
        curatedMap.entries.firstOrNull { it.key.replace("\uFE0F", "") == stripped }?.let { return it.value }

        // Deterministic Unicode codepoint DNA synthesis for ANY unknown emoji!
        val cp = try { emoji.codePointAt(0) } catch (_: Exception) { emoji.hashCode() }
        val h = abs(cp * 31 + emoji.hashCode())
        val eye = when (h % 6) {
            0 -> EyeStyle.NORMAL
            1 -> EyeStyle.WINK
            2 -> EyeStyle.GOOGLY
            3 -> EyeStyle.HEART
            4 -> EyeStyle.SLEEPY
            else -> EyeStyle.LASER
        }
        val mouth = when ((h / 7) % 5) {
            0 -> MouthStyle.GRIN
            1 -> MouthStyle.SMIRK
            2 -> MouthStyle.SHOCKED
            3 -> MouthStyle.TONGUE
            else -> MouthStyle.BUCK_TEETH
        }
        val brow = EyebrowStyle.entries[(h / 13) % EyebrowStyle.entries.size]
        val accessory = when {
            cp in 0x1F493..0x1F49F || cp == 0x2764 || cp == 0x1F9E1 -> TwinAccessory.HEARTS
            cp in 0x1F600..0x1F64F -> TwinAccessory.SPARKLES
            cp in 0x1F300..0x1F320 || cp in 0x2600..0x26FF -> TwinAccessory.STARS
            cp in 0x1F380..0x1F39F -> TwinAccessory.CONFETTI
            cp in 0x1F4B0..0x1F4B8 -> TwinAccessory.MONEY
            else -> TwinAccessory.CORNER_SYMBOL
        }
        val palettes = listOf(
            Color(0xFF2D1E63) to Color(0xFFE04F9A),
            Color(0xFF1D4E89) to Color(0xFF38BDF8),
            Color(0xFF064E3B) to Color(0xFF10B981),
            Color(0xFF5B21B6) to Color(0xFFA855F7),
            Color(0xFF7C2D12) to Color(0xFFFB923C),
            Color(0xFF831843) to Color(0xFFF472B6)
        )
        val (top, bottom) = palettes[h % palettes.size]
        return EmojiTwinSpec(
            emoji = emoji,
            eyeStyle = eye,
            eyebrowStyle = brow,
            mouthStyle = mouth,
            blushBoost = if (accessory == TwinAccessory.HEARTS) 0.35f else 0.14f,
            headTiltDeg = ((h % 11) - 5).toFloat(),
            hideEyewearForEyes = eye == EyeStyle.HEART || eye == EyeStyle.WINK || eye == EyeStyle.SLEEPY,
            accessory = accessory,
            motion = TwinMotion.entries[(h / 17) % TwinMotion.entries.size],
            cornerGlyph = emoji,
            bgTop = top,
            bgBottom = bottom
        )
    }

    /**
     * Checks if a string contains at least one emoji / pictograph character so the user can
     * type ANY emoji in the search box and immediately get a live avatar twin.
     */
    fun extractFirstEmoji(text: String): String? {
        if (text.isBlank()) return null
        val trimmed = text.trim()
        // Check known emojis first (handles multi-codepoint sequences)
        curatedEntries.firstOrNull { trimmed.contains(it.emoji) }?.let { return it.emoji }
        var i = 0
        while (i < trimmed.length) {
            val cp = trimmed.codePointAt(i)
            val charCount = Character.charCount(cp)
            val isEmojiRange = cp in 0x1F000..0x1FAFF ||
                cp in 0x2600..0x27BF ||
                cp in 0x2300..0x23FF ||
                cp in 0x2B00..0x2BFF
            if (isEmojiRange) {
                var end = i + charCount
                if (end < trimmed.length && trimmed[end] == '\uFE0F') end++
                return trimmed.substring(i, end)
            }
            i += charCount
        }
        return null
    }
}

@Composable
fun AvatarEmojiTwinSticker(
    config: AvatarConfig,
    emoji: String,
    size: Dp = 76.dp,
    animate: Boolean = true,
    showReferenceBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val spec = remember(emoji) { AvatarEmojiTwinEngine.specFor(emoji) }
    val appliedConfig = remember(config, spec) {
        config.copy(
            eyeStyle = spec.eyeStyle ?: config.eyeStyle,
            eyebrowStyle = spec.eyebrowStyle ?: config.eyebrowStyle,
            mouthStyle = spec.mouthStyle ?: config.mouthStyle,
            noseStyle = spec.noseOverride ?: config.noseStyle
        )
    }

    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "twin_${emoji.hashCode()}")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (spec.motion) {
                        TwinMotion.RAGE_VIBRATE, TwinMotion.SHIVER -> 650
                        TwinMotion.LAUGH_SHAKE, TwinMotion.POP_SHOCK -> 900
                        TwinMotion.FLOAT_DREAM, TwinMotion.GLOW_GENTLE -> 2200
                        else -> 1350
                    },
                    easing = if (spec.motion == TwinMotion.FLOAT_DREAM || spec.motion == TwinMotion.GLOW_GENTLE) {
                        FastOutSlowInEasing
                    } else {
                        LinearEasing
                    }
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "twin_phase"
        )
        p
    } else {
        0.2f
    }

    val rad = phase * 2f * PI.toFloat()
    val s1 = sin(rad)
    val s2 = sin(rad * 2f)
    val s4 = sin(rad * 4f)
    val ab = abs(s1)
    val blinkD = abs(phase - 0.85f)
    val blink = if (blinkD < 0.055f) (1f - blinkD / 0.055f).coerceIn(0f, 1f) else 0f

    val twinAnimFrame = when (spec.motion) {
        TwinMotion.BOUNCE -> AvatarAnimFrame(
            headNodY = -ab * 0.055f,
            squashX = if (ab > 0.55f) 0.96f else 1.05f,
            squashY = if (ab > 0.55f) 1.05f else 0.95f,
            eyeBlink = blink,
            blushBoost = ab * 0.14f,
            fxPhase = phase
        )
        TwinMotion.LAUGH_SHAKE -> AvatarAnimFrame(
            headTiltDelta = s2 * 9f,
            headNodY = abs(s2) * 0.025f,
            squashX = 1f + abs(s2) * 0.04f,
            squashY = 1f - abs(s2) * 0.03f,
            blushBoost = 0.20f,
            fxPhase = phase
        )
        TwinMotion.RAGE_VIBRATE -> AvatarAnimFrame(
            headTiltDelta = s4 * 6f,
            breathScale = 1f + abs(s2) * 0.05f,
            pupilShiftX = s4 * 0.20f,
            fxPhase = phase
        )
        TwinMotion.FLOAT_DREAM -> AvatarAnimFrame(
            headNodY = s1 * 0.032f,
            headTiltDelta = s1 * 5f,
            breathScale = 1f + s1 * 0.03f,
            eyeBlink = blink * 0.65f,
            pupilShiftY = -0.18f,
            fxPhase = phase
        )
        TwinMotion.PULSE_LOVE -> AvatarAnimFrame(
            headTiltDelta = s1 * 6f,
            breathScale = 1f + ab * 0.055f,
            blushBoost = 0.18f + ab * 0.18f,
            eyeBlink = blink,
            fxPhase = phase
        )
        TwinMotion.SWAY_WAVE -> AvatarAnimFrame(
            headTiltDelta = s1 * 9f,
            pupilShiftX = s1 * 0.28f,
            eyeBlink = blink,
            fxPhase = phase
        )
        TwinMotion.SHIVER -> AvatarAnimFrame(
            headTiltDelta = s4 * 5.5f,
            headNodY = abs(s4) * 0.014f,
            pupilShiftX = s4 * 0.25f,
            fxPhase = phase
        )
        TwinMotion.POP_SHOCK -> AvatarAnimFrame(
            headNodY = -abs(s2) * 0.035f,
            squashX = 0.96f + (1f - abs(s2)) * 0.07f,
            squashY = 1.06f - (1f - abs(s2)) * 0.06f,
            pupilShiftX = s2 * 0.22f,
            fxPhase = phase
        )
        TwinMotion.GLOW_GENTLE -> AvatarAnimFrame(
            breathScale = 1f + s1 * 0.025f,
            headNodY = s1 * 0.016f,
            eyeBlink = blink,
            pupilShiftX = s1 * 0.12f,
            fxPhase = phase
        )
    }

    val cornerRadius = (size.value * 0.24f).coerceIn(12f, 26f).dp
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Brush.verticalGradient(listOf(spec.bgTop, spec.bgBottom)))
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.10f))
                ),
                shape = RoundedCornerShape(cornerRadius)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(this.size.width * 0.5f, this.size.height * 0.42f),
                    radius = this.size.minDimension * 0.52f
                ),
                radius = this.size.minDimension * 0.52f,
                center = Offset(this.size.width * 0.5f, this.size.height * 0.42f)
            )
            drawTwinBackgroundEffects(spec.accessory, rad)
            drawAvatarTwinBust(
                cfg = appliedConfig,
                skinTint = spec.skinTint,
                skinTintAlpha = spec.skinTintAlpha,
                blushBoost = spec.blushBoost,
                headTiltDeg = spec.headTiltDeg,
                hideEyewearForEyes = spec.hideEyewearForEyes,
                animFrame = twinAnimFrame
            )
            drawTwinForegroundEffects(spec.accessory, rad)
        }

        if (showReferenceBadge) {
            val glyph = spec.cornerGlyph ?: spec.emoji
            val badgeSize = (size.value * 0.30f).coerceIn(18f, 34f).dp
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.38f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding((size.value * 0.04f).coerceIn(2f, 6f).dp)
                    .size(badgeSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = glyph,
                        fontSize = (size.value * 0.16f).coerceIn(9f, 18f).sp
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawTwinBackgroundEffects(accessory: TwinAccessory, rad: Float) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.42f
    when (accessory) {
        TwinAccessory.FIRE -> {
            drawCircle(
                color = Color(0xFFFF6D00).copy(alpha = 0.35f + 0.15f * abs(sin(rad * 2f))),
                radius = r * 1.15f,
                center = Offset(cx, cy + size.height * 0.06f)
            )
            for (i in 0 until 5) {
                val fx = cx + (i - 2) * (size.width * 0.17f)
                val fh = size.height * (0.28f + 0.08f * abs(sin(rad * 2f + i)))
                val p = Path().apply {
                    moveTo(fx - size.width * 0.09f, size.height)
                    lineTo(fx, size.height - fh - size.height * 0.38f)
                    lineTo(fx + size.width * 0.09f, size.height)
                    close()
                }
                drawPath(p, Color(0xFFFFAB00).copy(alpha = 0.42f))
            }
        }
        TwinAccessory.SUN_RAYS -> {
            for (i in 0 until 8) {
                val a = rad * 0.5f + i * (PI.toFloat() / 4f)
                drawLine(
                    color = Color(0xFFFDE047).copy(alpha = 0.35f),
                    start = Offset(cx + cos(a) * r * 0.55f, cy + sin(a) * r * 0.55f),
                    end = Offset(cx + cos(a) * r * 1.1f, cy + sin(a) * r * 1.1f),
                    strokeWidth = size.minDimension * 0.045f,
                    cap = StrokeCap.Round
                )
            }
        }
        TwinAccessory.MOON_GLOW -> {
            drawCircle(Color(0xFFE0E7FF).copy(alpha = 0.22f), r * 0.9f, Offset(cx, cy))
        }
        TwinAccessory.GLOW_RING -> {
            drawCircle(
                color = Color.White.copy(alpha = 0.22f + 0.12f * sin(rad)),
                radius = r * 0.92f,
                center = Offset(cx, cy),
                style = Stroke(width = size.minDimension * 0.03f)
            )
        }
        TwinAccessory.MIND_BLOWN -> {
            val puffY = size.height * 0.18f - abs(sin(rad)) * size.height * 0.06f
            drawCircle(Color(0xFFFFAB40).copy(alpha = 0.72f), r * 0.36f, Offset(cx - r * 0.32f, puffY))
            drawCircle(Color(0xFFFF5252).copy(alpha = 0.72f), r * 0.42f, Offset(cx, puffY - r * 0.12f))
            drawCircle(Color(0xFFFFD740).copy(alpha = 0.72f), r * 0.34f, Offset(cx + r * 0.34f, puffY))
        }
        else -> {}
    }
}

private fun DrawScope.drawTwinForegroundEffects(accessory: TwinAccessory, rad: Float) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val unit = size.minDimension
    when (accessory) {
        TwinAccessory.LAUGH_TEARS -> {
            val drop = abs(sin(rad * 2f)) * h * 0.05f
            drawOval(Color(0xFF38BDF8), Offset(w * 0.14f - drop * 0.3f, cy - h * 0.03f + drop), Size(w * 0.13f, h * 0.10f))
            drawOval(Color(0xFF38BDF8), Offset(w * 0.73f + drop * 0.3f, cy - h * 0.03f + drop), Size(w * 0.13f, h * 0.10f))
        }
        TwinAccessory.TEARS -> {
            val dy = (rad / (2f * PI.toFloat())) * h * 0.12f
            drawOval(Color(0xFF60A5FA), Offset(w * 0.30f, cy + h * 0.02f + dy), Size(w * 0.07f, h * 0.10f))
            drawOval(Color(0xFF60A5FA), Offset(w * 0.63f, cy + h * 0.02f + dy), Size(w * 0.07f, h * 0.10f))
        }
        TwinAccessory.CRY_STREAM -> {
            drawRoundRect(Color(0xFF60A5FA).copy(alpha = 0.85f), Offset(w * 0.28f, cy + h * 0.01f), Size(w * 0.09f, h * 0.36f), CornerRadius(6f, 6f))
            drawRoundRect(Color(0xFF60A5FA).copy(alpha = 0.85f), Offset(w * 0.63f, cy + h * 0.01f), Size(w * 0.09f, h * 0.36f), CornerRadius(6f, 6f))
        }
        TwinAccessory.SWEAT -> {
            val dy = abs(sin(rad)) * h * 0.06f
            val p = Path().apply {
                moveTo(w * 0.78f, h * 0.18f + dy)
                lineTo(w * 0.85f, h * 0.32f + dy)
                lineTo(w * 0.71f, h * 0.32f + dy)
                close()
            }
            drawPath(p, Color(0xFF38BDF8))
            drawCircle(Color(0xFF38BDF8), w * 0.07f, Offset(w * 0.78f, h * 0.32f + dy))
        }
        TwinAccessory.HEARTS -> {
            val floatY = sin(rad) * h * 0.05f
            drawMiniHeart(Offset(w * 0.20f, h * 0.22f + floatY), unit * 0.095f, Color(0xFFFF4081))
            drawMiniHeart(Offset(w * 0.82f, h * 0.18f - floatY), unit * 0.085f, Color(0xFFFF80AB))
            drawMiniHeart(Offset(w * 0.16f, h * 0.68f - floatY), unit * 0.065f, Color(0xFFF43F5E))
        }
        TwinAccessory.SPARKLES, TwinAccessory.STARS -> {
            val pulse = 0.75f + 0.35f * abs(sin(rad * 2f))
            drawMiniStar(Offset(w * 0.18f, h * 0.20f), unit * 0.075f * pulse, Color(0xFFFDE047))
            drawMiniStar(Offset(w * 0.84f, h * 0.24f), unit * 0.065f * (1.2f - pulse * 0.3f), Color.White)
            drawMiniStar(Offset(w * 0.20f, h * 0.76f), unit * 0.05f * pulse, Color(0xFFFBBF24))
        }
        TwinAccessory.CONFETTI -> {
            val colors = listOf(Color(0xFFFACC15), Color(0xFFEC4899), Color(0xFF38BDF8), Color(0xFF4ADE80), Color(0xFFFB923C))
            for (i in 0 until 7) {
                val x = w * (0.12f + i * 0.125f)
                val y = ((phaseFromIndex(rad, i)) * h * 0.85f)
                drawRoundRect(
                    color = colors[i % colors.size],
                    topLeft = Offset(x, y),
                    size = Size(unit * 0.055f, unit * 0.032f),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
        }
        TwinAccessory.SNOW -> {
            for (i in 0 until 6) {
                val sx = w * (0.12f + i * 0.15f)
                val sy = phaseFromIndex(rad, i) * h
                drawCircle(Color.White.copy(alpha = 0.85f), unit * 0.032f, Offset(sx, sy))
            }
        }
        TwinAccessory.ANGER_VEIN -> {
            val vx = w * 0.76f
            val vy = h * 0.22f
            val r = unit * 0.08f
            val col = Color(0xFFFF1744)
            val sw = unit * 0.032f
            drawLine(col, Offset(vx - r, vy - r), Offset(vx, vy), sw, StrokeCap.Round)
            drawLine(col, Offset(vx + r, vy - r), Offset(vx, vy), sw, StrokeCap.Round)
            drawLine(col, Offset(vx - r, vy + r), Offset(vx, vy), sw, StrokeCap.Round)
            drawLine(col, Offset(vx + r, vy + r), Offset(vx, vy), sw, StrokeCap.Round)
        }
        TwinAccessory.STEAM -> {
            val puff = abs(sin(rad)) * w * 0.06f
            drawCircle(Color.White.copy(alpha = 0.72f), unit * 0.085f, Offset(w * 0.22f - puff, h * 0.66f))
            drawCircle(Color.White.copy(alpha = 0.72f), unit * 0.085f, Offset(w * 0.78f + puff, h * 0.66f))
        }
        TwinAccessory.HALO -> {
            drawOval(
                color = Color(0xFFFDE047),
                topLeft = Offset(cx - w * 0.26f, h * 0.07f + sin(rad) * 2f),
                size = Size(w * 0.52f, h * 0.10f),
                style = Stroke(width = unit * 0.048f)
            )
        }
        TwinAccessory.DEVIL_HORNS -> {
            val horn = Color(0xFFC026D3)
            val left = Path().apply {
                moveTo(w * 0.22f, h * 0.30f)
                lineTo(w * 0.16f, h * 0.10f)
                lineTo(w * 0.34f, h * 0.24f)
                close()
            }
            val right = Path().apply {
                moveTo(w * 0.78f, h * 0.30f)
                lineTo(w * 0.84f, h * 0.10f)
                lineTo(w * 0.66f, h * 0.24f)
                close()
            }
            drawPath(left, horn)
            drawPath(right, horn)
        }
        TwinAccessory.ZZZ -> {
            val basePhase = ((rad / (2f * PI.toFloat())) % 1f + 1f) % 1f
            for (i in 0..1) {
                val t = (basePhase + i * 0.5f) % 1f
                val alpha = (1f - t * 0.78f).coerceIn(0.2f, 1f)
                val zx = w * (0.70f + t * 0.18f)
                val zy = h * (0.34f - t * 0.24f)
                val zs = unit * (0.042f + t * 0.042f)
                val zp = Path().apply {
                    moveTo(zx - zs, zy - zs)
                    lineTo(zx + zs, zy - zs)
                    lineTo(zx - zs, zy + zs)
                    lineTo(zx + zs, zy + zs)
                }
                drawPath(zp, Color(0xFF90CAF9).copy(alpha = alpha), style = Stroke((zs * 0.34f).coerceAtLeast(2f), cap = StrokeCap.Round))
            }
        }
        TwinAccessory.LIGHTNING -> {
            val p = Path().apply {
                moveTo(w * 0.82f, h * 0.08f)
                lineTo(w * 0.70f, h * 0.30f)
                lineTo(w * 0.80f, h * 0.30f)
                lineTo(w * 0.68f, h * 0.52f)
                lineTo(w * 0.88f, h * 0.25f)
                lineTo(w * 0.77f, h * 0.25f)
                close()
            }
            drawPath(p, Color(0xFFFACC15))
        }
        TwinAccessory.MONEY -> {
            val floatY = sin(rad * 2f) * h * 0.05f
            drawRoundRect(Color(0xFF22C55E), Offset(w * 0.10f, h * 0.16f + floatY), Size(w * 0.20f, h * 0.12f), CornerRadius(4f, 4f))
            drawRoundRect(Color(0xFF16A34A), Offset(w * 0.70f, h * 0.18f - floatY), Size(w * 0.20f, h * 0.12f), CornerRadius(4f, 4f))
        }
        TwinAccessory.THINK_BUBBLE -> {
            drawCircle(Color.White.copy(alpha = 0.88f), unit * 0.035f, Offset(w * 0.70f, h * 0.38f))
            drawCircle(Color.White.copy(alpha = 0.90f), unit * 0.055f, Offset(w * 0.78f, h * 0.26f))
            drawCircle(Color.White.copy(alpha = 0.95f), unit * 0.085f, Offset(w * 0.86f, h * 0.14f))
        }
        TwinAccessory.ZIP_MOUTH -> {
            drawRoundRect(Color(0xFF94A3B8), Offset(cx - w * 0.16f, cy + h * 0.13f), Size(w * 0.32f, h * 0.06f), CornerRadius(3f, 3f))
            for (i in 0..4) {
                val zx = cx - w * 0.12f + i * w * 0.06f
                drawLine(Color(0xFF1E293B), Offset(zx, cy + h * 0.12f), Offset(zx, cy + h * 0.20f), 2f)
            }
        }
        TwinAccessory.SHUSH_BAR -> {
            drawRoundRect(
                color = Color(0xFFFFC107),
                topLeft = Offset(cx - w * 0.045f, cy + h * 0.06f),
                size = Size(w * 0.09f, h * 0.24f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
        TwinAccessory.MUSIC -> {
            val bob = sin(rad * 2f) * h * 0.04f
            drawCircle(Color(0xFFF472B6), unit * 0.05f, Offset(w * 0.76f, h * 0.26f + bob))
            drawLine(Color(0xFFF472B6), Offset(w * 0.80f, h * 0.26f + bob), Offset(w * 0.80f, h * 0.12f + bob), 3f)
        }
        TwinAccessory.CHECK_BADGE -> {
            drawCircle(Color(0xFF22C55E), unit * 0.11f, Offset(w * 0.80f, h * 0.20f))
            drawLine(Color.White, Offset(w * 0.74f, h * 0.20f), Offset(w * 0.79f, h * 0.25f), 3f, StrokeCap.Round)
            drawLine(Color.White, Offset(w * 0.79f, h * 0.25f), Offset(w * 0.86f, h * 0.15f), 3f, StrokeCap.Round)
        }
        TwinAccessory.CROSS_BADGE -> {
            drawCircle(Color(0xFFEF4444), unit * 0.11f, Offset(w * 0.80f, h * 0.20f))
            drawLine(Color.White, Offset(w * 0.75f, h * 0.15f), Offset(w * 0.85f, h * 0.25f), 3f, StrokeCap.Round)
            drawLine(Color.White, Offset(w * 0.85f, h * 0.15f), Offset(w * 0.75f, h * 0.25f), 3f, StrokeCap.Round)
        }
        TwinAccessory.QUESTION -> {
            val qx = w * 0.80f
            val qy = h * 0.21f + sin(rad) * h * 0.025f
            val qp = Path().apply {
                moveTo(qx - unit * 0.055f, qy - unit * 0.055f)
                quadraticTo(qx - unit * 0.045f, qy - unit * 0.13f, qx + unit * 0.025f, qy - unit * 0.12f)
                quadraticTo(qx + unit * 0.075f, qy - unit * 0.10f, qx + unit * 0.02f, qy - unit * 0.02f)
                quadraticTo(qx, qy, qx, qy + unit * 0.03f)
            }
            drawPath(qp, Color(0xFF38BDF8), style = Stroke(unit * 0.036f, cap = StrokeCap.Round))
            drawCircle(Color(0xFF38BDF8), unit * 0.024f, Offset(qx, qy + unit * 0.085f))
        }
        TwinAccessory.EXCLAIM -> {
            drawLine(Color(0xFFFACC15), Offset(w * 0.82f, h * 0.10f), Offset(w * 0.82f, h * 0.24f), unit * 0.055f, StrokeCap.Round)
            drawCircle(Color(0xFFFACC15), unit * 0.032f, Offset(w * 0.82f, h * 0.30f))
        }
        else -> {}
    }
}

private fun phaseFromIndex(rad: Float, index: Int): Float {
    val t = ((rad / (2f * PI.toFloat())) + index * 0.19f) % 1f
    return if (t < 0f) t + 1f else t
}

private fun DrawScope.drawMiniHeart(center: Offset, radius: Float, color: Color) {
    drawCircle(color, radius * 0.55f, Offset(center.x - radius * 0.42f, center.y - radius * 0.2f))
    drawCircle(color, radius * 0.55f, Offset(center.x + radius * 0.42f, center.y - radius * 0.2f))
    val p = Path().apply {
        moveTo(center.x - radius * 0.92f, center.y - radius * 0.05f)
        lineTo(center.x + radius * 0.92f, center.y - radius * 0.05f)
        lineTo(center.x, center.y + radius * 1.05f)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.drawMiniStar(center: Offset, r: Float, color: Color) {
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
