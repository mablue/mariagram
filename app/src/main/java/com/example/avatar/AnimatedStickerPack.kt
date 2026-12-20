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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.MariagramBeakNavy
import com.example.ui.theme.MariagramLightPink
import com.example.ui.theme.MariagramMagenta
import com.example.ui.theme.MariagramRosePink
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class AnimatedStickerId(
    val label: String,
    val badge: String,
    val pose: AvatarPose,
    val particleSymbol: String,
    val bgTop: Color,
    val bgBottom: Color
) {
    WAVE(
        label = "Hey!",
        badge = "👋 HI",
        pose = AvatarPose.WAVE,
        particleSymbol = "✨",
        bgTop = Color(0xFF2D1E63),
        bgBottom = MariagramRosePink
    ),
    HYPE(
        label = "Hype",
        badge = "🎉 YES!",
        pose = AvatarPose.PARTY,
        particleSymbol = "🎊",
        bgTop = Color(0xFF1D4E89),
        bgBottom = MariagramMagenta
    ),
    LAUGH(
        label = "HAHA",
        badge = "😂 LOL",
        pose = AvatarPose.PARTY,
        particleSymbol = "😂",
        bgTop = Color(0xFF4A1942),
        bgBottom = Color(0xFFFF758F)
    ),
    COOL(
        label = "Cool",
        badge = "😎 CHILL",
        pose = AvatarPose.COOL,
        particleSymbol = "⭐",
        bgTop = MariagramBeakNavy,
        bgBottom = Color(0xFF3E4C9A)
    ),
    DUEL(
        label = "Duel!",
        badge = "⚔️ 1v1",
        pose = AvatarPose.FLEX,
        particleSymbol = "⚡",
        bgTop = Color(0xFF6A040F),
        bgBottom = Color(0xFFE85D04)
    ),
    FIRE(
        label = "Fire",
        badge = "🔥 LIT",
        pose = AvatarPose.FLEX,
        particleSymbol = "🔥",
        bgTop = Color(0xFF7F1D1D),
        bgBottom = Color(0xFFFB923C)
    ),
    GG(
        label = "GG",
        badge = "🏆 GG",
        pose = AvatarPose.WAVE,
        particleSymbol = "🏆",
        bgTop = Color(0xFF1B4332),
        bgBottom = Color(0xFF40916C)
    ),
    LOVE(
        label = "Thanks",
        badge = "💖 THX",
        pose = AvatarPose.WAVE,
        particleSymbol = "💗",
        bgTop = Color(0xFF831843),
        bgBottom = MariagramLightPink
    ),
    SHOCK(
        label = "WHOA",
        badge = "😲 OMG",
        pose = AvatarPose.PARTY,
        particleSymbol = "❗",
        bgTop = Color(0xFF312E81),
        bgBottom = Color(0xFF7C3AED)
    ),
    WAIT(
        label = "Wait",
        badge = "⏳ SEC",
        pose = AvatarPose.CHILL,
        particleSymbol = "⏳",
        bgTop = Color(0xFF1E3A5F),
        bgBottom = Color(0xFF38BDF8)
    ),
    SLEEP(
        label = "Sleepy",
        badge = "😴 ZZZ",
        pose = AvatarPose.CHILL,
        particleSymbol = "💤",
        bgTop = Color(0xFF0F172A),
        bgBottom = Color(0xFF475569)
    ),
    BOOST(
        label = "Boost",
        badge = "🚀 GO!",
        pose = AvatarPose.FLEX,
        particleSymbol = "🚀",
        bgTop = Color(0xFF1E1B54),
        bgBottom = MariagramMagenta
    );

    companion object {
        fun fromName(raw: String?, fallbackPose: AvatarPose = AvatarPose.WAVE): AnimatedStickerId {
            if (!raw.isNullOrBlank()) {
                entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }?.let { return it }
            }
            return entries.firstOrNull { it.pose == fallbackPose } ?: WAVE
        }
    }
}

val QUICK_ANIMATED_EMOJIS = listOf("🔥", "😂", "🎉", "👏", "🚀", "💯", "⚔️", "😎", "🤩", "🙌", "⚡", "✨")

@Composable
fun AnimatedAvatarSticker(
    config: AvatarConfig,
    sticker: AnimatedStickerId,
    size: Dp = 148.dp,
    showBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "sticker_${sticker.name}")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (sticker) {
                    AnimatedStickerId.DUEL, AnimatedStickerId.SHOCK, AnimatedStickerId.FIRE -> 900
                    AnimatedStickerId.SLEEP, AnimatedStickerId.WAIT -> 2400
                    else -> 1350
                },
                easing = if (sticker == AnimatedStickerId.COOL || sticker == AnimatedStickerId.SLEEP) {
                    FastOutSlowInEasing
                } else {
                    LinearEasing
                }
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val rad = phase * 2f * PI.toFloat()
    val bounceY = when (sticker) {
        AnimatedStickerId.HYPE, AnimatedStickerId.GG, AnimatedStickerId.BOOST -> -kotlin.math.abs(sin(rad)) * 12f
        AnimatedStickerId.LAUGH -> sin(rad * 2f) * 6f
        AnimatedStickerId.SLEEP -> sin(rad) * 4f
        else -> sin(rad) * 5f
    }
    val rotZ = when (sticker) {
        AnimatedStickerId.WAVE, AnimatedStickerId.LOVE -> sin(rad) * 8f
        AnimatedStickerId.DUEL, AnimatedStickerId.SHOCK -> sin(rad * 3f) * 7f
        AnimatedStickerId.LAUGH -> sin(rad * 2f) * 6f
        AnimatedStickerId.COOL -> sin(rad) * 3f
        else -> 0f
    }
    val scalePulse = when (sticker) {
        AnimatedStickerId.FIRE, AnimatedStickerId.BOOST, AnimatedStickerId.HYPE -> 1f + sin(rad * 2f) * 0.055f
        AnimatedStickerId.SHOCK -> 1f + kotlin.math.abs(sin(rad * 2f)) * 0.07f
        AnimatedStickerId.SLEEP -> 1f + sin(rad) * 0.03f
        else -> 1f + sin(rad) * 0.025f
    }

    val appliedConfig = config.copy(
        pose = sticker.pose,
        eyeStyle = when (sticker) {
            AnimatedStickerId.LOVE -> EyeStyle.HEART
            AnimatedStickerId.COOL -> EyeStyle.NORMAL
            AnimatedStickerId.SHOCK -> EyeStyle.GOOGLY
            AnimatedStickerId.SLEEP -> EyeStyle.SLEEPY
            AnimatedStickerId.DUEL, AnimatedStickerId.FIRE -> EyeStyle.LASER
            else -> config.eyeStyle
        },
        mouthStyle = when (sticker) {
            AnimatedStickerId.SHOCK -> MouthStyle.SHOCKED
            AnimatedStickerId.LAUGH, AnimatedStickerId.HYPE -> MouthStyle.GRIN
            AnimatedStickerId.COOL -> MouthStyle.SMIRK
            else -> config.mouthStyle
        }
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(sticker.bgTop, sticker.bgBottom)))
            .border(
                width = 1.5.dp,
                color = Color.White.copy(alpha = 0.25f),
                shape = RoundedCornerShape(22.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        // Soft animated radial sparkles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val orbitR = this.size.minDimension * 0.38f
            for (i in 0 until 6) {
                val angle = rad + i * (PI.toFloat() / 3f)
                val px = cx + cos(angle) * orbitR
                val py = cy + sin(angle) * (orbitR * 0.85f)
                val dotAlpha = 0.25f + 0.45f * kotlin.math.abs(sin(rad + i))
                drawCircle(
                    color = Color.White.copy(alpha = dotAlpha),
                    radius = (3f + 2.5f * kotlin.math.abs(cos(rad + i))),
                    center = Offset(px, py)
                )
            }
        }

        // Animated avatar body
        FunnyAvatarCanvas(
            config = appliedConfig,
            headOnly = false,
            modifier = Modifier
                .size(size * 0.88f)
                .graphicsLayer {
                    translationY = bounceY
                    rotationZ = rotZ
                    scaleX = scalePulse
                    scaleY = scalePulse
                }
        )

        // Floating animated particle emoji in top-right corner
        Text(
            text = sticker.particleSymbol,
            fontSize = (size.value * 0.16f).coerceIn(14f, 26f).sp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .graphicsLayer {
                    translationY = -sin(rad * 2f) * 5f
                    rotationZ = cos(rad) * 14f
                }
        )

        if (showBadge) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MariagramBeakNavy.copy(alpha = 0.86f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 7.dp)
            ) {
                Text(
                    text = sticker.badge,
                    color = Color.White,
                    fontSize = (size.value * 0.082f).coerceIn(9f, 12f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun AnimatedStickerPickerPanel(
    selfAvatarConfig: AvatarConfig,
    onSelectSticker: (AnimatedStickerId) -> Unit,
    onSelectEmoji: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tg = LocalTelegramColors.current
    Surface(
        color = tg.cardBg,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(310.dp)
            .testTag("animated_sticker_picker_panel")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Animated Avatar Pack",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tg.textPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_sticker_picker_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close stickers", tint = tg.textSecondary)
                }
            }

            // Animated quick emoji strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QUICK_ANIMATED_EMOJIS.forEachIndexed { idx, emoji ->
                    Surface(
                        shape = CircleShape,
                        color = tg.accent.copy(alpha = 0.14f),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onSelectEmoji(emoji) }
                            .testTag("quick_emoji_$idx")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = emoji, fontSize = 22.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 96.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(AnimatedStickerId.entries, key = { it.name }) { sticker ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectSticker(sticker) }
                            .padding(2.dp)
                            .testTag("sticker_pick_${sticker.name.lowercase()}")
                    ) {
                        AnimatedAvatarSticker(
                            config = selfAvatarConfig,
                            sticker = sticker,
                            size = 86.dp,
                            showBadge = true
                        )
                    }
                }
            }
        }
    }
}
