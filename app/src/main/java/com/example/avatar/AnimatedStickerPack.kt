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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.MariagramBeakNavy
import com.example.ui.theme.MariagramLightPink
import com.example.ui.theme.MariagramMagenta
import com.example.ui.theme.MariagramRosePink
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class StickerCategory(val labelRes: Int) {
    ALL(R.string.sticker_cat_all),
    GREET(R.string.sticker_cat_greet),
    FUN(R.string.sticker_cat_fun),
    LOVE(R.string.sticker_cat_love),
    MOOD(R.string.sticker_cat_mood),
    ACTION(R.string.sticker_cat_action)
}

enum class AnimatedStickerId(
    val labelRes: Int,
    val label: String,
    val badge: String,
    val category: StickerCategory,
    val pose: AvatarPose,
    val particleSymbol: String,
    val bgTop: Color,
    val bgBottom: Color
) {
    WAVE(R.string.sticker_wave, "Hey!", "👋", StickerCategory.GREET, AvatarPose.WAVE, "👋", Color(0xFF2D1E63), MariagramRosePink),
    BYE(R.string.sticker_bye, "Bye", "🫡", StickerCategory.GREET, AvatarPose.WAVE, "✨", Color(0xFF1E3A5F), Color(0xFF38BDF8)),
    MORNING(R.string.sticker_morning, "Morning", "☀️", StickerCategory.GREET, AvatarPose.PARTY, "☀️", Color(0xFF92400E), Color(0xFFFACC15)),
    NIGHT(R.string.sticker_night, "Night", "🌙", StickerCategory.GREET, AvatarPose.CHILL, "🌙", Color(0xFF0F172A), Color(0xFF312E81)),
    HYPE(R.string.sticker_hype, "Hype", "🎉", StickerCategory.FUN, AvatarPose.PARTY, "🎊", Color(0xFF1D4E89), MariagramMagenta),
    LAUGH(R.string.sticker_laugh, "HAHA", "😂", StickerCategory.FUN, AvatarPose.PARTY, "😂", Color(0xFF4A1942), Color(0xFFFF758F)),
    ROFL(R.string.sticker_rofl, "ROFL", "🤣", StickerCategory.FUN, AvatarPose.PARTY, "🤣", Color(0xFF5B1B6C), Color(0xFFFB7185)),
    CLOWN(R.string.sticker_clown, "Silly", "🤡", StickerCategory.FUN, AvatarPose.PARTY, "🤡", Color(0xFF7F1D1D), Color(0xFFFBBF24)),
    COOL(R.string.sticker_cool, "Cool", "😎", StickerCategory.FUN, AvatarPose.COOL, "⭐", MariagramBeakNavy, Color(0xFF3E4C9A)),
    DANCE(R.string.sticker_dance, "Dance", "🎵", StickerCategory.FUN, AvatarPose.PARTY, "🎵", Color(0xFF4C1D95), Color(0xFFEC4899)),
    LOVE(R.string.sticker_love, "Love", "💖", StickerCategory.LOVE, AvatarPose.WAVE, "💗", Color(0xFF831843), MariagramLightPink),
    THANKS(R.string.sticker_thanks, "Thanks", "🙏", StickerCategory.LOVE, AvatarPose.WAVE, "🙏", Color(0xFF1E3A8A), Color(0xFF60A5FA)),
    HUG(R.string.sticker_hug, "Hug", "🤗", StickerCategory.LOVE, AvatarPose.WAVE, "🤗", Color(0xFF7C2D12), Color(0xFFFB923C)),
    KISS(R.string.sticker_kiss, "Kiss", "😘", StickerCategory.LOVE, AvatarPose.WAVE, "💋", Color(0xFF881337), Color(0xFFF43F5E)),
    SHOCK(R.string.sticker_shock, "WHOA", "😲", StickerCategory.MOOD, AvatarPose.PARTY, "❗", Color(0xFF312E81), Color(0xFF7C3AED)),
    MINDBLOWN(R.string.sticker_mindblown, "Boom", "🤯", StickerCategory.MOOD, AvatarPose.PARTY, "🤯", Color(0xFF5B21B6), Color(0xFFFF5E62)),
    THINK(R.string.sticker_think, "Hmm", "🤔", StickerCategory.MOOD, AvatarPose.CHILL, "❓", Color(0xFF283048), Color(0xFF63768D)),
    SAD(R.string.sticker_sad, "Sad", "😢", StickerCategory.MOOD, AvatarPose.CHILL, "💧", Color(0xFF172554), Color(0xFF3B82F6)),
    RAGE(R.string.sticker_rage, "Mad", "😡", StickerCategory.MOOD, AvatarPose.FLEX, "💢", Color(0xFF450A0A), Color(0xFFEF4444)),
    FREEZE(R.string.sticker_freeze, "Cold", "🥶", StickerCategory.MOOD, AvatarPose.CHILL, "❄️", Color(0xFF0C4A6E), Color(0xFF7DD3FC)),
    SLEEP(R.string.sticker_sleep, "Sleepy", "😴", StickerCategory.MOOD, AvatarPose.CHILL, "💤", Color(0xFF0F172A), Color(0xFF475569)),
    COFFEE(R.string.sticker_coffee, "Coffee", "☕", StickerCategory.MOOD, AvatarPose.CHILL, "☕", Color(0xFF3E2723), Color(0xFF8D6E63)),
    FIRE(R.string.sticker_fire, "Fire", "🔥", StickerCategory.ACTION, AvatarPose.FLEX, "🔥", Color(0xFF7F1D1D), Color(0xFFFB923C)),
    DUEL(R.string.sticker_duel, "Duel!", "⚔️", StickerCategory.ACTION, AvatarPose.FLEX, "⚡", Color(0xFF6A040F), Color(0xFFE85D04)),
    GG(R.string.sticker_gg, "GG", "🏆", StickerCategory.ACTION, AvatarPose.WAVE, "🏆", Color(0xFF1B4332), Color(0xFF40916C)),
    BOOST(R.string.sticker_boost, "Boost", "🚀", StickerCategory.ACTION, AvatarPose.FLEX, "🚀", Color(0xFF1E1B54), MariagramMagenta),
    CLAP(R.string.sticker_clap, "Bravo", "👏", StickerCategory.ACTION, AvatarPose.PARTY, "👏", Color(0xFF065F46), Color(0xFF34D399)),
    WAIT(R.string.sticker_wait, "Wait", "⏳", StickerCategory.ACTION, AvatarPose.CHILL, "⏳", Color(0xFF1E3A5F), Color(0xFF38BDF8));

    companion object {
        fun fromName(raw: String?, fallbackPose: AvatarPose = AvatarPose.WAVE): AnimatedStickerId {
            if (!raw.isNullOrBlank()) {
                entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }?.let { return it }
            }
            return when (fallbackPose) {
                AvatarPose.WAVE -> WAVE
                AvatarPose.PARTY -> HYPE
                AvatarPose.COOL -> COOL
                AvatarPose.FLEX -> DUEL
                AvatarPose.CHILL -> WAIT
            }
        }
    }
}

val QUICK_ANIMATED_EMOJIS = listOf("🔥", "😂", "🎉", "👏", "🚀", "💯", "⚔️", "😎", "🤩", "🙌", "⚡", "✨")

@Composable
fun AnimatedAvatarSticker(
    config: AvatarConfig,
    sticker: AnimatedStickerId,
    size: Dp = 148.dp,
    showBadge: Boolean = false,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "sticker_${sticker.name}")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (sticker) {
                    AnimatedStickerId.DUEL, AnimatedStickerId.SHOCK, AnimatedStickerId.FIRE, AnimatedStickerId.RAGE, AnimatedStickerId.FREEZE -> 820
                    AnimatedStickerId.SLEEP, AnimatedStickerId.WAIT, AnimatedStickerId.SAD -> 2300
                    else -> 1300
                },
                easing = if (sticker == AnimatedStickerId.COOL || sticker == AnimatedStickerId.SLEEP || sticker == AnimatedStickerId.SAD) {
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
    val bounceX = when (sticker) {
        AnimatedStickerId.RAGE, AnimatedStickerId.FREEZE -> sin(rad * 4f) * 4.5f
        AnimatedStickerId.DANCE -> sin(rad) * 5f
        else -> 0f
    }
    val bounceY = when (sticker) {
        AnimatedStickerId.HYPE, AnimatedStickerId.GG, AnimatedStickerId.BOOST, AnimatedStickerId.CLAP, AnimatedStickerId.DANCE -> -abs(sin(rad)) * 11f
        AnimatedStickerId.LAUGH, AnimatedStickerId.ROFL -> sin(rad * 2f) * 6f
        AnimatedStickerId.SLEEP, AnimatedStickerId.SAD -> sin(rad) * 3.5f
        else -> sin(rad) * 4.5f
    }
    val rotZ = when (sticker) {
        AnimatedStickerId.WAVE, AnimatedStickerId.BYE, AnimatedStickerId.LOVE, AnimatedStickerId.HUG -> sin(rad) * 8f
        AnimatedStickerId.DUEL, AnimatedStickerId.SHOCK, AnimatedStickerId.MINDBLOWN -> sin(rad * 3f) * 7f
        AnimatedStickerId.ROFL -> sin(rad * 2f) * 14f
        AnimatedStickerId.LAUGH, AnimatedStickerId.CLOWN, AnimatedStickerId.DANCE -> sin(rad * 2f) * 6f
        AnimatedStickerId.COOL, AnimatedStickerId.THINK -> sin(rad) * 3f
        else -> 0f
    }
    val scalePulse = when (sticker) {
        AnimatedStickerId.FIRE, AnimatedStickerId.BOOST, AnimatedStickerId.HYPE -> 1f + sin(rad * 2f) * 0.055f
        AnimatedStickerId.SHOCK, AnimatedStickerId.MINDBLOWN -> 1f + abs(sin(rad * 2f)) * 0.07f
        AnimatedStickerId.LOVE, AnimatedStickerId.KISS -> 1f + abs(sin(rad)) * 0.05f
        AnimatedStickerId.SLEEP -> 1f + sin(rad) * 0.03f
        else -> 1f + sin(rad) * 0.02f
    }

    val appliedConfig = remember(config, sticker) {
        config.copy(
            pose = sticker.pose,
            eyeStyle = when (sticker) {
                AnimatedStickerId.LOVE, AnimatedStickerId.HUG -> EyeStyle.HEART
                AnimatedStickerId.KISS -> EyeStyle.WINK
                AnimatedStickerId.COOL -> EyeStyle.NORMAL
                AnimatedStickerId.SHOCK, AnimatedStickerId.MINDBLOWN, AnimatedStickerId.CLOWN, AnimatedStickerId.FREEZE -> EyeStyle.GOOGLY
                AnimatedStickerId.SLEEP, AnimatedStickerId.SAD, AnimatedStickerId.THANKS, AnimatedStickerId.LAUGH, AnimatedStickerId.ROFL -> EyeStyle.SLEEPY
                AnimatedStickerId.DUEL, AnimatedStickerId.FIRE, AnimatedStickerId.RAGE -> EyeStyle.LASER
                else -> config.eyeStyle
            },
            eyebrowStyle = when (sticker) {
                AnimatedStickerId.RAGE, AnimatedStickerId.DUEL -> EyebrowStyle.ANGRY
                AnimatedStickerId.SHOCK, AnimatedStickerId.MINDBLOWN, AnimatedStickerId.THINK, AnimatedStickerId.FREEZE -> EyebrowStyle.SHOCKED
                else -> config.eyebrowStyle
            },
            mouthStyle = when (sticker) {
                AnimatedStickerId.SHOCK, AnimatedStickerId.MINDBLOWN, AnimatedStickerId.SLEEP -> MouthStyle.SHOCKED
                AnimatedStickerId.LAUGH, AnimatedStickerId.ROFL, AnimatedStickerId.HYPE, AnimatedStickerId.CLAP, AnimatedStickerId.MORNING -> MouthStyle.GRIN
                AnimatedStickerId.COOL, AnimatedStickerId.THINK, AnimatedStickerId.SAD -> MouthStyle.SMIRK
                AnimatedStickerId.FREEZE -> MouthStyle.GRILLZ
                else -> config.mouthStyle
            },
            noseStyle = if (sticker == AnimatedStickerId.CLOWN) NoseStyle.CLOWN else config.noseStyle
        )
    }

    val corner = (size.value * 0.22f).coerceIn(14f, 24f).dp
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(Brush.verticalGradient(listOf(sticker.bgTop, sticker.bgBottom)))
            .border(
                width = 1.2.dp,
                color = Color.White.copy(alpha = 0.22f),
                shape = RoundedCornerShape(corner)
            ),
        contentAlignment = Alignment.Center
    ) {
        // Soft animated orbital sparkles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val orbitR = this.size.minDimension * 0.39f
            for (i in 0 until 6) {
                val angle = rad + i * (PI.toFloat() / 3f)
                val px = cx + cos(angle) * orbitR
                val py = cy + sin(angle) * (orbitR * 0.85f)
                val dotAlpha = 0.22f + 0.42f * abs(sin(rad + i))
                drawCircle(
                    color = Color.White.copy(alpha = dotAlpha),
                    radius = (2.5f + 2f * abs(cos(rad + i))),
                    center = Offset(px, py)
                )
            }
        }

        // Animated full-body avatar
        FunnyAvatarCanvas(
            config = appliedConfig,
            headOnly = false,
            modifier = Modifier
                .size(size * 0.90f)
                .graphicsLayer {
                    translationX = bounceX
                    translationY = bounceY
                    rotationZ = rotZ
                    scaleX = scalePulse
                    scaleY = scalePulse
                }
        )

        // Floating animated particle glyph in top-end corner
        Text(
            text = sticker.particleSymbol,
            fontSize = (size.value * 0.19f).coerceIn(14f, 28f).sp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding((size.value * 0.06f).coerceIn(4f, 9f).dp)
                .graphicsLayer {
                    translationY = -sin(rad * 2f) * 4f
                    rotationZ = cos(rad) * 14f
                }
        )

        if (showBadge) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MariagramBeakNavy.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
            ) {
                Text(
                    text = stringResource(sticker.labelRes),
                    color = Color.White,
                    fontSize = (size.value * 0.088f).coerceIn(9f, 12f).sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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
    var selectedCategory by remember { mutableStateOf(StickerCategory.ALL) }
    val filtered = remember(selectedCategory) {
        if (selectedCategory == StickerCategory.ALL) AnimatedStickerId.entries
        else AnimatedStickerId.entries.filter { it.category == selectedCategory }
    }

    Surface(
        color = tg.cardBg,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(340.dp)
            .testTag("animated_sticker_picker_panel")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.stickers_animated_pack_title),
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
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close), tint = tg.textSecondary)
                }
            }

            // Quick emoji twin strip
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StickerCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(stringResource(cat.labelRes), maxLines = 1) }
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 90.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.name }) { sticker ->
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
                            size = 82.dp,
                            showBadge = false
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = stringResource(sticker.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = tg.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
