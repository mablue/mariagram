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
    RIDES(R.string.sticker_cat_rides),
    CLASSIC(R.string.sticker_cat_classic),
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
    val bgBottom: Color,
    val overrideVehicle: VehicleStyle? = null,
    val overrideVehicleColor: Int? = null,
    val overrideBackdrop: AvatarBackdrop? = null,
    val overrideProp: HandPropStyle? = null,
    val overrideEyewear: EyewearStyle? = null
) {
    // Classic & Greeting
    WAVE(R.string.sticker_wave, "Hey!", "👋", StickerCategory.GREET, AvatarPose.WAVE, "👋", Color(0xFF2D1E63), MariagramRosePink),
    BYE(R.string.sticker_bye, "Bye", "🫡", StickerCategory.GREET, AvatarPose.SALUTE, "✨", Color(0xFF1E3A5F), Color(0xFF38BDF8)),
    MORNING(R.string.sticker_morning, "Morning", "☀️", StickerCategory.GREET, AvatarPose.ARMS_UP_JOY, "☀️", Color(0xFF92400E), Color(0xFFFACC15)),
    NIGHT(R.string.sticker_night, "Night", "🌙", StickerCategory.GREET, AvatarPose.CHILL, "🌙", Color(0xFF0F172A), Color(0xFF312E81)),
    SALUTE_SIR(R.string.sticker_salute_sir, "Salute!", "🫡", StickerCategory.GREET, AvatarPose.SALUTE, "🫡", Color(0xFF1E293B), Color(0xFF0EA5E9)),
    PEACE_V(R.string.sticker_peace_v, "Peace!", "✌️", StickerCategory.GREET, AvatarPose.PEACE_SIGN, "✌️", Color(0xFF312E81), Color(0xFFEC4899)),

    // Nostalgic Classic Vehicles & Rides
    PEYKAN_CHILL(
        R.string.sticker_peykan_chill, "Peykan", "🚗", StickerCategory.RIDES, AvatarPose.LEAN_CAR, "🚗",
        Color(0xFF3E2A6E), Color(0xFFFFA726),
        overrideVehicle = VehicleStyle.PEYKAN_CLASSIC, overrideVehicleColor = 0,
        overrideBackdrop = AvatarBackdrop.SUNSET_STREET, overrideProp = HandPropStyle.TEA_GLASS,
        overrideEyewear = EyewearStyle.AVIATOR_CLASSIC
    ),
    ZAMYAD_BOSS(
        R.string.sticker_zamyad_boss, "Blue Pickup", "🚙", StickerCategory.RIDES, AvatarPose.POINT_COOL, "🚙",
        Color(0xFF0D47A1), Color(0xFF42A5F5),
        overrideVehicle = VehicleStyle.NISSAN_ZAMYAD, overrideVehicleColor = 1,
        overrideBackdrop = AvatarBackdrop.MOUNTAIN_ROAD, overrideProp = HandPropStyle.SUNFLOWER_SEEDS
    ),
    MINIBUS_TRIP(
        R.string.sticker_minibus_trip, "Minibus", "🚐", StickerCategory.RIDES, AvatarPose.ARMS_UP_JOY, "🚐",
        Color(0xFFE65100), Color(0xFFFFCA28),
        overrideVehicle = VehicleStyle.CLASSIC_MINIBUS, overrideVehicleColor = 2,
        overrideBackdrop = AvatarBackdrop.MOUNTAIN_ROAD, overrideProp = HandPropStyle.BOOMBOX
    ),
    BENZ_VIP(
        R.string.sticker_benz_vip, "Classic Benz", "🚘", StickerCategory.RIDES, AvatarPose.HANDS_ON_HIPS, "✨",
        Color(0xFF1F2937), Color(0xFFD97706),
        overrideVehicle = VehicleStyle.BENZ_CLASSIC, overrideVehicleColor = 9,
        overrideBackdrop = AvatarBackdrop.BAZAAR_ARCH, overrideProp = HandPropStyle.BACKGAMMON
    ),
    VESPA_CHIC(
        R.string.sticker_vespa_chic, "Vespa Ride", "🛵", StickerCategory.RIDES, AvatarPose.PEACE_SIGN, "🛵",
        Color(0xFF831843), Color(0xFFF48FB1),
        overrideVehicle = VehicleStyle.VESPA_SCOOTER, overrideVehicleColor = 7,
        overrideBackdrop = AvatarBackdrop.GARDEN_PARK, overrideProp = HandPropStyle.BOUQUET
    ),
    MOTO_RIDER(
        R.string.sticker_moto_rider, "Moto 125", "🏍️", StickerCategory.RIDES, AvatarPose.RUN_HAPPY, "🏍️",
        Color(0xFF7F1D1D), Color(0xFFFB923C),
        overrideVehicle = VehicleStyle.MOTORCYCLE_CLASSIC, overrideVehicleColor = 3,
        overrideBackdrop = AvatarBackdrop.SUNSET_STREET, overrideProp = HandPropStyle.ICE_CREAM_CONE
    ),
    BIKE_RIDE(
        R.string.sticker_bike_ride, "Bicycle 28", "🚲", StickerCategory.RIDES, AvatarPose.WAVE, "🚲",
        Color(0xFF00695C), Color(0xFF4DB6AC),
        overrideVehicle = VehicleStyle.BICYCLE_RETRO, overrideVehicleColor = 6,
        overrideBackdrop = AvatarBackdrop.GARDEN_PARK, overrideProp = HandPropStyle.CAMERA_RETRO
    ),
    PRIDE_DRIVE(
        R.string.sticker_pride_drive, "Retro Pride", "🚕", StickerCategory.RIDES, AvatarPose.POINT_COOL, "🚕",
        Color(0xFF141136), Color(0xFFFFCA28),
        overrideVehicle = VehicleStyle.PRIDE_RETRO, overrideVehicleColor = 8,
        overrideBackdrop = AvatarBackdrop.NEON_CITY, overrideProp = HandPropStyle.BOOMBOX
    ),

    // Nostalgia, Tea, Music & Gatherings
    TEA_TIME(
        R.string.sticker_tea_time, "Tea Glass", "🍵", StickerCategory.CLASSIC, AvatarPose.CHILL, "🍵",
        Color(0xFF4E2A1E), Color(0xFFBC6C25),
        overrideBackdrop = AvatarBackdrop.BAZAAR_ARCH, overrideProp = HandPropStyle.TEA_GLASS
    ),
    SAMOVAR_WARM(
        R.string.sticker_samovar_warm, "Samovar", "🫖", StickerCategory.CLASSIC, AvatarPose.HANDS_ON_HIPS, "🫖",
        Color(0xFF6A3D00), Color(0xFFFFCA28),
        overrideBackdrop = AvatarBackdrop.RETRO_TILE, overrideProp = HandPropStyle.SAMOVAR_POT
    ),
    TAR_MUSIC(
        R.string.sticker_tar_music, "Tar & Setar", "🪕", StickerCategory.CLASSIC, AvatarPose.WAVE, "🎶",
        Color(0xFF004D40), Color(0xFF26A69A),
        overrideBackdrop = AvatarBackdrop.RETRO_TILE, overrideProp = HandPropStyle.TAR_SETAR
    ),
    SEEDS_CHILL(
        R.string.sticker_seeds_chill, "Seeds", "🌻", StickerCategory.CLASSIC, AvatarPose.CHILL, "🌻",
        Color(0xFF1B1B3A), Color(0xFFF59E0B),
        overrideBackdrop = AvatarBackdrop.NEON_CITY, overrideProp = HandPropStyle.SUNFLOWER_SEEDS
    ),
    ICE_CREAM(
        R.string.sticker_ice_cream, "Ice Cream", "🍦", StickerCategory.CLASSIC, AvatarPose.ARMS_UP_JOY, "🍦",
        Color(0xFF0E7490), Color(0xFFFACC15),
        overrideBackdrop = AvatarBackdrop.GARDEN_PARK, overrideProp = HandPropStyle.ICE_CREAM_CONE
    ),
    BACKGAMMON_GG(
        R.string.sticker_backgammon_gg, "Backgammon", "🎲", StickerCategory.CLASSIC, AvatarPose.POINT_COOL, "🎲",
        Color(0xFF3E2723), Color(0xFFD7A86E),
        overrideBackdrop = AvatarBackdrop.BAZAAR_ARCH, overrideProp = HandPropStyle.BACKGAMMON
    ),

    // Fun & Expressive Articulated Poses
    HYPE(R.string.sticker_hype, "Hype", "🎉", StickerCategory.FUN, AvatarPose.ARMS_UP_JOY, "🎊", Color(0xFF1D4E89), MariagramMagenta),
    LAUGH(R.string.sticker_laugh, "HAHA", "😂", StickerCategory.FUN, AvatarPose.PARTY, "😂", Color(0xFF4A1942), Color(0xFFFF758F)),
    ROFL(R.string.sticker_rofl, "ROFL", "🤣", StickerCategory.FUN, AvatarPose.KICK_FUN, "🤣", Color(0xFF5B1B6C), Color(0xFFFB7185)),
    CLOWN(R.string.sticker_clown, "Silly", "🤡", StickerCategory.FUN, AvatarPose.PARTY, "🤡", Color(0xFF7F1D1D), Color(0xFFFBBF24)),
    COOL(R.string.sticker_cool, "Cool", "😎", StickerCategory.FUN, AvatarPose.COOL, "⭐", MariagramBeakNavy, Color(0xFF3E4C9A)),
    DANCE(R.string.sticker_dance, "Dance", "🎵", StickerCategory.FUN, AvatarPose.KICK_FUN, "🎵", Color(0xFF4C1D95), Color(0xFFEC4899)),
    KICK_PARTY(R.string.sticker_kick_party, "Fun Kick", "🕺", StickerCategory.FUN, AvatarPose.KICK_FUN, "✨", Color(0xFF5B21B6), Color(0xFFF97316), overrideProp = HandPropStyle.BOOMBOX),
    HIPS_SASS(R.string.sticker_hips_sass, "Hands Hips", "💁", StickerCategory.FUN, AvatarPose.HANDS_ON_HIPS, "💫", Color(0xFF701A75), Color(0xFFFB7185)),

    // Love
    LOVE(R.string.sticker_love, "Love", "💖", StickerCategory.LOVE, AvatarPose.WAVE, "💗", Color(0xFF831843), MariagramLightPink),
    THANKS(R.string.sticker_thanks, "Thanks", "🙏", StickerCategory.LOVE, AvatarPose.WAVE, "🙏", Color(0xFF1E3A8A), Color(0xFF60A5FA)),
    HUG(R.string.sticker_hug, "Hug", "🤗", StickerCategory.LOVE, AvatarPose.ARMS_UP_JOY, "🤗", Color(0xFF7C2D12), Color(0xFFFB923C)),
    KISS(R.string.sticker_kiss, "Kiss", "😘", StickerCategory.LOVE, AvatarPose.PEACE_SIGN, "💋", Color(0xFF881337), Color(0xFFF43F5E)),

    // Mood
    SHOCK(R.string.sticker_shock, "WHOA", "😲", StickerCategory.MOOD, AvatarPose.ARMS_UP_JOY, "❗", Color(0xFF312E81), Color(0xFF7C3AED)),
    MINDBLOWN(R.string.sticker_mindblown, "Boom", "🤯", StickerCategory.MOOD, AvatarPose.PARTY, "🤯", Color(0xFF5B21B6), Color(0xFFFF5E62)),
    THINK(R.string.sticker_think, "Hmm", "🤔", StickerCategory.MOOD, AvatarPose.THINKING, "❓", Color(0xFF283048), Color(0xFF63768D)),
    SAD(R.string.sticker_sad, "Sad", "😢", StickerCategory.MOOD, AvatarPose.CHILL, "💧", Color(0xFF172554), Color(0xFF3B82F6)),
    RAGE(R.string.sticker_rage, "Mad", "😡", StickerCategory.MOOD, AvatarPose.FLEX, "💢", Color(0xFF450A0A), Color(0xFFEF4444)),
    FREEZE(R.string.sticker_freeze, "Cold", "🥶", StickerCategory.MOOD, AvatarPose.CHILL, "❄️", Color(0xFF0C4A6E), Color(0xFF7DD3FC)),
    SLEEP(R.string.sticker_sleep, "Sleepy", "😴", StickerCategory.MOOD, AvatarPose.CHILL, "💤", Color(0xFF0F172A), Color(0xFF475569)),
    COFFEE(R.string.sticker_coffee, "Coffee", "☕", StickerCategory.MOOD, AvatarPose.CHILL, "☕", Color(0xFF3E2723), Color(0xFF8D6E63), overrideProp = HandPropStyle.COFFEE),

    // Action
    FIRE(R.string.sticker_fire, "Fire", "🔥", StickerCategory.ACTION, AvatarPose.FLEX, "🔥", Color(0xFF7F1D1D), Color(0xFFFB923C)),
    DUEL(R.string.sticker_duel, "Duel!", "⚔️", StickerCategory.ACTION, AvatarPose.POINT_COOL, "⚡", Color(0xFF6A040F), Color(0xFFE85D04)),
    GG(R.string.sticker_gg, "GG", "🏆", StickerCategory.ACTION, AvatarPose.PEACE_SIGN, "🏆", Color(0xFF1B4332), Color(0xFF40916C)),
    BOOST(R.string.sticker_boost, "Boost", "🚀", StickerCategory.ACTION, AvatarPose.RUN_HAPPY, "🚀", Color(0xFF1E1B54), MariagramMagenta),
    CLAP(R.string.sticker_clap, "Bravo", "👏", StickerCategory.ACTION, AvatarPose.ARMS_UP_JOY, "👏", Color(0xFF065F46), Color(0xFF34D399)),
    WAIT(R.string.sticker_wait, "Wait", "⏳", StickerCategory.ACTION, AvatarPose.THINKING, "⏳", Color(0xFF1E3A5F), Color(0xFF38BDF8));

    companion object {
        fun fromName(raw: String?, fallbackPose: AvatarPose = AvatarPose.WAVE): AnimatedStickerId {
            if (!raw.isNullOrBlank()) {
                entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }?.let { return it }
            }
            return when (fallbackPose) {
                AvatarPose.WAVE -> WAVE
                AvatarPose.PEACE_SIGN -> PEACE_V
                AvatarPose.SALUTE -> SALUTE_SIR
                AvatarPose.PARTY, AvatarPose.ARMS_UP_JOY -> HYPE
                AvatarPose.KICK_FUN -> KICK_PARTY
                AvatarPose.RUN_HAPPY -> BOOST
                AvatarPose.COOL -> COOL
                AvatarPose.LEAN_CAR -> PEYKAN_CHILL
                AvatarPose.HANDS_ON_HIPS -> HIPS_SASS
                AvatarPose.FLEX -> FIRE
                AvatarPose.POINT_COOL -> DUEL
                AvatarPose.THINKING -> THINK
                AvatarPose.CHILL -> WAIT
            }
        }
    }
}

val QUICK_ANIMATED_EMOJIS = listOf(
    "🚗", "🚙", "🛵", "🍵", "🎶", "🍦",
    "🔥", "😂", "🎉", "👏", "🚀", "😎", "✌️", "🫡", "✨"
)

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
                    AnimatedStickerId.DUEL, AnimatedStickerId.SHOCK, AnimatedStickerId.FIRE,
                    AnimatedStickerId.RAGE, AnimatedStickerId.FREEZE, AnimatedStickerId.MOTO_RIDER -> 820
                    AnimatedStickerId.SLEEP, AnimatedStickerId.WAIT, AnimatedStickerId.SAD,
                    AnimatedStickerId.TEA_TIME, AnimatedStickerId.SEEDS_CHILL -> 2300
                    else -> 1300
                },
                easing = if (sticker == AnimatedStickerId.COOL || sticker == AnimatedStickerId.SLEEP ||
                    sticker == AnimatedStickerId.SAD || sticker == AnimatedStickerId.TEA_TIME
                ) {
                    FastOutSlowInEasing
                } else {
                    LinearEasing
                }
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val animFrame = computeStickerAnimFrame(sticker, phase)
    val hasSceneVehicle = sticker.overrideVehicle != null

    val appliedConfig = remember(config, sticker) {
        config.copy(
            pose = sticker.pose,
            vehicle = sticker.overrideVehicle ?: config.vehicle,
            vehicleColorIndex = sticker.overrideVehicleColor ?: config.vehicleColorIndex,
            backdrop = sticker.overrideBackdrop ?: config.backdrop,
            handProp = sticker.overrideProp ?: config.handProp,
            eyewear = sticker.overrideEyewear ?: config.eyewear,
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
                width = 1.4.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.09f))
                ),
                shape = RoundedCornerShape(corner)
            ),
        contentAlignment = Alignment.Center
    ) {
        // Soft radial studio spotlight behind character for depth
        if (!hasSceneVehicle && sticker.overrideBackdrop == null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(this.size.width * 0.5f, this.size.height * 0.44f),
                        radius = this.size.minDimension * 0.52f
                    ),
                    radius = this.size.minDimension * 0.52f,
                    center = Offset(this.size.width * 0.5f, this.size.height * 0.44f)
                )
            }
        }

        // Real skeletal, facial, blink, squash-stretch, prop & vehicle animation inside the character itself!
        FunnyAvatarCanvas(
            config = appliedConfig,
            headOnly = false,
            animFrame = animFrame,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (hasSceneVehicle) 0.dp else (size * 0.03f))
        )

        // Clean frosted micro-badge for instant sticker scanning without cluttering the head
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.24f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding((size.value * 0.045f).coerceIn(3f, 6f).dp)
        ) {
            Text(
                text = sticker.particleSymbol,
                fontSize = (size.value * 0.135f).coerceIn(10f, 18f).sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        if (showBadge) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MariagramBeakNavy.copy(alpha = 0.80f),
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
