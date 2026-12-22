package com.example.avatar

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBlueDeep

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AvatarStudioDialog(
    initialConfig: AvatarConfig,
    onDismiss: () -> Unit,
    onSave: (AvatarConfig) -> Unit
) {
    val tg = LocalTelegramColors.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var cfg by remember { mutableStateOf(initialConfig) }
    var categoryTab by remember { mutableIntStateOf(0) }
    var previewStickerCat by remember { mutableStateOf(StickerCategory.ALL) }

    val categories = remember(isRtl) {
        if (isRtl) {
            listOf(
                "آماده‌ها",
                "استیکرها",
                "خودرو و موتور",
                "پس‌زمینه",
                "سیبیل و صورت",
                "مو و شال",
                "لباس و کفش",
                "وسایل و عینک",
                "بدن و رنگ"
            )
        } else {
            listOf(
                "Presets",
                "Stickers",
                "Vehicles",
                "Backdrop",
                "Mustache & Face",
                "Hair & Scarf",
                "Outfit",
                "Props & Shades",
                "Body & Colors"
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = tg.windowBg,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("avatar_studio_close_btn")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = tg.textPrimary)
                    }
                    Text(
                        text = if (isRtl) "استودیو شخصیت‌ساز" else "Character Studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = tg.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { cfg = AvatarConfig.randomize() },
                        modifier = Modifier.testTag("avatar_studio_random_btn")
                    ) {
                        Icon(Icons.Filled.Casino, contentDescription = "Randomize", tint = tg.accent)
                    }
                    Button(
                        onClick = { onSave(cfg) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TgBlue, contentColor = Color.White),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("avatar_studio_save_btn")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isRtl) "ذخیره" else "Save")
                    }
                }

                // Wide Cinematic Live Preview Stage (highlights live breathing, blinking, vehicles & articulated poses)
                val idleTransition = rememberInfiniteTransition(label = "studio_idle")
                val idlePhase by idleTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 2600, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "studio_phase"
                )
                val idleFrame = remember(cfg.faceEffect, cfg.vehicle, idlePhase) {
                    val rad = idlePhase * 2f * kotlin.math.PI.toFloat()
                    val blinkDist = kotlin.math.abs(idlePhase - 0.85f)
                    val smoothBlink = if (blinkDist < 0.06f) (1f - blinkDist / 0.06f).coerceIn(0f, 1f) else 0f
                    AvatarAnimFrame(
                        breathScale = 1f + kotlin.math.sin(rad) * 0.022f,
                        headNodY = kotlin.math.sin(rad) * 0.005f,
                        eyeBlink = smoothBlink,
                        wheelSpinRad = if (cfg.vehicle != VehicleStyle.NONE) rad * 0.65f else 0f,
                        vehicleBounceY = if (cfg.vehicle != VehicleStyle.NONE) -kotlin.math.abs(kotlin.math.sin(rad * 2f)) * 2.2f else 0f,
                        fxOverlay = cfg.faceEffect,
                        fxPhase = idlePhase
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(272.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(TgBlue.copy(alpha = 0.22f), TgBlueDeep.copy(alpha = 0.14f), tg.groupedBg),
                                radius = 720f
                            )
                        )
                ) {
                    FunnyAvatarCanvas(
                        config = cfg,
                        animFrame = idleFrame,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 44.dp)
                            .testTag("avatar_studio_stage")
                    )

                    // Pose switcher chips along bottom of stage
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AvatarPose.entries.forEach { pose ->
                            val selected = cfg.pose == pose
                            FilterChip(
                                selected = selected,
                                onClick = { cfg = cfg.copy(pose = pose) },
                                label = { Text(poseDisplayLabel(pose, isRtl), maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TgBlue,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                ScrollableTabRow(
                    selectedTabIndex = categoryTab,
                    containerColor = tg.windowBg,
                    contentColor = tg.accent,
                    edgePadding = 12.dp
                ) {
                    categories.forEachIndexed { idx, label ->
                        Tab(
                            selected = categoryTab == idx,
                            onClick = { categoryTab = idx },
                            text = {
                                Text(
                                    text = label,
                                    fontWeight = if (categoryTab == idx) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
                HorizontalDivider(color = tg.divider)

                if (categoryTab == 0) {
                    // Presets grid with live rendered previews
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        contentPadding = PaddingValues(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        items(AvatarConfig.presets, key = { it.id }) { preset ->
                            val isActive = cfg.vehicle == preset.config.vehicle &&
                                cfg.facialHair == preset.config.facialHair &&
                                cfg.hat == preset.config.hat &&
                                cfg.hairStyle == preset.config.hairStyle
                            Surface(
                                color = if (isActive) TgBlue.copy(alpha = 0.14f) else tg.groupedBg,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (isActive) 2.dp else 1.dp,
                                        color = if (isActive) TgBlue else tg.divider,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { cfg = preset.config }
                                    .testTag("avatar_preset_${preset.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    FunnyAvatarCanvas(
                                        config = preset.config,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(112.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "${preset.emoji} ${presetDisplayLabel(preset, isRtl)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = tg.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else if (categoryTab == 1) {
                    // Live Animated Stickers gallery synced with the current character!
                    val stickerItems = remember(previewStickerCat) {
                        if (previewStickerCat == StickerCategory.ALL) AnimatedStickerId.entries
                        else AnimatedStickerId.entries.filter { it.category == previewStickerCat }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StickerCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = previewStickerCat == cat,
                                    onClick = { previewStickerCat = cat },
                                    label = { Text(stringResource(cat.labelRes), maxLines = 1) }
                                )
                            }
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 104.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("avatar_studio_stickers_grid")
                        ) {
                            items(stickerItems, key = { it.name }) { sticker ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            cfg = cfg.copy(
                                                pose = sticker.pose,
                                                vehicle = sticker.overrideVehicle ?: cfg.vehicle,
                                                vehicleColorIndex = sticker.overrideVehicleColor ?: cfg.vehicleColorIndex,
                                                backdrop = sticker.overrideBackdrop ?: cfg.backdrop,
                                                handProp = sticker.overrideProp ?: cfg.handProp,
                                                eyewear = sticker.overrideEyewear ?: cfg.eyewear
                                            )
                                        }
                                        .padding(2.dp)
                                ) {
                                    AnimatedAvatarSticker(
                                        config = cfg,
                                        sticker = sticker,
                                        size = 96.dp,
                                        showBadge = false
                                    )
                                    Spacer(Modifier.height(4.dp))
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
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (categoryTab) {
                            2 -> {
                                SectionLabel(if (isRtl) "خودرو، موتور و دوچرخه نوستالژیک" else "Classic Vehicles & Rides")
                                ChipSelector(
                                    items = VehicleStyle.entries,
                                    selected = cfg.vehicle,
                                    labelOf = { vehicleDisplayLabel(it, isRtl) },
                                    onSelect = { v ->
                                        val suggestedColor = when (v) {
                                            VehicleStyle.PEYKAN_CLASSIC -> 0
                                            VehicleStyle.NISSAN_ZAMYAD -> 1
                                            VehicleStyle.CLASSIC_MINIBUS -> 2
                                            VehicleStyle.BENZ_CLASSIC -> 9
                                            VehicleStyle.PRIDE_RETRO -> 8
                                            VehicleStyle.MOTORCYCLE_CLASSIC -> 3
                                            VehicleStyle.VESPA_SCOOTER -> 7
                                            VehicleStyle.BICYCLE_RETRO -> 6
                                            VehicleStyle.NONE -> cfg.vehicleColorIndex
                                        }
                                        cfg = cfg.copy(vehicle = v, vehicleColorIndex = suggestedColor)
                                    }
                                )
                                if (cfg.vehicle != VehicleStyle.NONE) {
                                    SectionLabel(if (isRtl) "رنگ بدنه" else "Paint Color")
                                    ColorSwatchRow(AvatarPalettes.vehicleColors, cfg.vehicleColorIndex) {
                                        cfg = cfg.copy(vehicleColorIndex = it)
                                    }
                                }
                            }

                            3 -> {
                                SectionLabel(if (isRtl) "لوکیشن و پس‌زمینه" else "Scenic Backdrop")
                                ChipSelector(
                                    items = AvatarBackdrop.entries,
                                    selected = cfg.backdrop,
                                    labelOf = { backdropDisplayLabel(it, isRtl) },
                                    onSelect = { cfg = cfg.copy(backdrop = it) }
                                )
                            }

                            4 -> {
                                SectionLabel(if (isRtl) "سیبیل و ریش کلاسیک و خنده‌دار" else "Mustaches & Beards")
                                ChipSelector(
                                    items = FacialHairStyle.entries,
                                    selected = cfg.facialHair,
                                    labelOf = { facialHairDisplayLabel(it, isRtl) },
                                    onSelect = { cfg = cfg.copy(facialHair = it) }
                                )
                                SectionLabel(if (isRtl) "چشم‌ها" else "Eyes")
                                ChipSelector(EyeStyle.entries, cfg.eyeStyle, { it.label }) {
                                    cfg = cfg.copy(eyeStyle = it)
                                }
                                SectionLabel(if (isRtl) "ابروها" else "Eyebrows")
                                ChipSelector(EyebrowStyle.entries, cfg.eyebrowStyle, { it.label }) {
                                    cfg = cfg.copy(eyebrowStyle = it)
                                }
                                SectionLabel(if (isRtl) "بینی" else "Nose")
                                ChipSelector(NoseStyle.entries, cfg.noseStyle, { it.label }) {
                                    cfg = cfg.copy(noseStyle = it)
                                }
                                SectionLabel(if (isRtl) "دهان و لبخند" else "Mouth & Expression")
                                ChipSelector(MouthStyle.entries, cfg.mouthStyle, { it.label }) {
                                    cfg = cfg.copy(mouthStyle = it)
                                }
                                SectionLabel(if (isRtl) "استیکر و افکت چهره (اشک، قلب، بخار، ستاره...)" else "Face Effects & Emotion Objects")
                                ChipSelector(
                                    items = FaceEffectStyle.entries,
                                    selected = cfg.faceEffect,
                                    labelOf = { faceEffectDisplayLabel(it, isRtl) },
                                    onSelect = { cfg = cfg.copy(faceEffect = it) }
                                )
                            }

                            5 -> {
                                SectionLabel(if (isRtl) "مدل مو (دخترانه و کلاسیک)" else "Hairstyles")
                                ChipSelector(
                                    items = HairStyle.entries,
                                    selected = cfg.hairStyle,
                                    labelOf = { hairDisplayLabel(it, isRtl) },
                                    onSelect = { cfg = cfg.copy(hairStyle = it) }
                                )
                                SectionLabel(if (isRtl) "رنگ مو" else "Hair Color")
                                ColorSwatchRow(AvatarPalettes.hairColors, cfg.hairColorIndex) {
                                    cfg = cfg.copy(hairColorIndex = it)
                                }
                                SectionLabel(if (isRtl) "شال، روسری و کلاه" else "Scarves, Shawls & Hats")
                                ChipSelector(
                                    items = HatStyle.entries,
                                    selected = cfg.hat,
                                    labelOf = { hatDisplayLabel(it, isRtl) },
                                    onSelect = { cfg = cfg.copy(hat = it) }
                                )
                            }

                            6 -> {
                                SectionLabel(if (isRtl) "بالاپوش و مانتو" else "Top / Jacket / Manto")
                                ChipSelector(TopStyle.entries, cfg.topStyle, { it.label }) {
                                    cfg = cfg.copy(topStyle = it)
                                }
                                SectionLabel(if (isRtl) "شلوار و دامن" else "Bottoms & Skirts")
                                ChipSelector(BottomStyle.entries, cfg.bottomStyle, { it.label }) {
                                    cfg = cfg.copy(bottomStyle = it)
                                }
                                SectionLabel(if (isRtl) "کفش و صندل" else "Shoes")
                                ChipSelector(ShoeStyle.entries, cfg.shoeStyle, { it.label }) {
                                    cfg = cfg.copy(shoeStyle = it)
                                }
                                SectionLabel(if (isRtl) "رنگ اصلی لباس" else "Outfit Main Color")
                                ColorSwatchRow(AvatarPalettes.outfitColors, cfg.outfitPrimaryIndex) {
                                    cfg = cfg.copy(outfitPrimaryIndex = it)
                                }
                                SectionLabel(if (isRtl) "رنگ دوم لباس" else "Outfit Accent Color")
                                ColorSwatchRow(AvatarPalettes.outfitColors, cfg.outfitAccentIndex) {
                                    cfg = cfg.copy(outfitAccentIndex = it)
                                }
                            }

                            7 -> {
                                SectionLabel(if (isRtl) "عینک و اکسسوری صورت" else "Eyewear & Shades")
                                ChipSelector(
                                    items = EyewearStyle.entries,
                                    selected = cfg.eyewear,
                                    labelOf = { eyewearDisplayLabel(it, isRtl) },
                                    onSelect = { cfg = cfg.copy(eyewear = it) }
                                )
                                SectionLabel(if (isRtl) "وسایل دست (چای، تار، سماور...)" else "Hand Props & Objects")
                                ChipSelector(
                                    items = HandPropStyle.entries,
                                    selected = cfg.handProp,
                                    labelOf = { propDisplayLabel(it, isRtl) },
                                    onSelect = { cfg = cfg.copy(handProp = it) }
                                )
                            }

                            else -> {
                                SectionLabel(if (isRtl) "تیپ / جنسیت" else "Character Type")
                                ChipSelector(AvatarSex.entries, cfg.sex, { it.label }) {
                                    cfg = cfg.copy(sex = it)
                                }
                                SectionLabel(if (isRtl) "قد: ${(cfg.heightScale * 172).toInt()} سانت" else "Height: ${(cfg.heightScale * 172).toInt()} cm")
                                Slider(
                                    value = cfg.heightScale,
                                    onValueChange = { cfg = cfg.copy(heightScale = it) },
                                    valueRange = 0.78f..1.25f,
                                    colors = SliderDefaults.colors(thumbColor = TgBlue, activeTrackColor = TgBlue)
                                )
                                SectionLabel(if (isRtl) "وزن / اندام: ${(cfg.weightScale * 72).toInt()} کیلو" else "Build: ${(cfg.weightScale * 72).toInt()} kg")
                                Slider(
                                    value = cfg.weightScale,
                                    onValueChange = { cfg = cfg.copy(weightScale = it) },
                                    valueRange = 0.76f..1.35f,
                                    colors = SliderDefaults.colors(thumbColor = TgBlue, activeTrackColor = TgBlue)
                                )
                                SectionLabel(if (isRtl) "رنگ پوست" else "Skin Tone")
                                ColorSwatchRow(AvatarPalettes.skinTones, cfg.skinIndex) {
                                    cfg = cfg.copy(skinIndex = it)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun presetDisplayLabel(p: AvatarPreset, isRtl: Boolean): String = if (!isRtl) p.label else when (p.id) {
    "uncle_peykan" -> "عمو پیکان"
    "cafe_girl" -> "دختر کافه‌نشین"
    "dash_classic" -> "آقا کلاسیک"
    "zamyad_driver" -> "راننده نیسان آبی"
    "minibus_crew" -> "رفیق مینی‌بوس"
    "setar_artist" -> "موزیسین سنتی"
    "disco_70s" -> "دهه پنجاهی"
    "speedy_125" -> "موتورسوار شاد"
    "joyful_aunt" -> "خاله خوش‌خنده"
    "retro_student" -> "دانشجو رترو"
    else -> p.label
}

private fun vehicleDisplayLabel(v: VehicleStyle, isRtl: Boolean): String = if (!isRtl) v.label else when (v) {
    VehicleStyle.NONE -> "بدون وسیله"
    VehicleStyle.PEYKAN_CLASSIC -> "پیکان کلاسیک"
    VehicleStyle.NISSAN_ZAMYAD -> "نیسان آبی"
    VehicleStyle.CLASSIC_MINIBUS -> "مینی‌بوس بنز"
    VehicleStyle.BENZ_CLASSIC -> "بنز کلاسیک"
    VehicleStyle.PRIDE_RETRO -> "پراید قدیمی"
    VehicleStyle.MOTORCYCLE_CLASSIC -> "موتور ۱۲۵"
    VehicleStyle.VESPA_SCOOTER -> "وسپا رنگی"
    VehicleStyle.BICYCLE_RETRO -> "دوچرخه ۲۸"
}

private fun backdropDisplayLabel(b: AvatarBackdrop, isRtl: Boolean): String = if (!isRtl) b.label else when (b) {
    AvatarBackdrop.NONE -> "ساده استودیویی"
    AvatarBackdrop.SUNSET_STREET -> "غروب خیابان"
    AvatarBackdrop.BAZAAR_ARCH -> "طاق سنتی"
    AvatarBackdrop.MOUNTAIN_ROAD -> "جاده کوهستان"
    AvatarBackdrop.RETRO_TILE -> "کاشی فیروزه‌ای"
    AvatarBackdrop.NEON_CITY -> "شب شهر"
    AvatarBackdrop.GARDEN_PARK -> "باغ و حوض"
}

private fun facialHairDisplayLabel(f: FacialHairStyle, isRtl: Boolean): String = if (!isRtl) f.label else when (f) {
    FacialHairStyle.NONE -> "بدون سیبیل"
    FacialHairStyle.HANDLEBAR -> "فرانسوی"
    FacialHairStyle.WIZARD_BEARD -> "ریش بلند"
    FacialHairStyle.GOATEE -> "پروفسوری"
    FacialHairStyle.STUBBLE -> "ته‌ریش"
    FacialHairStyle.CHAHO_CURL -> "چخماقی تاب‌دار"
    FacialHairStyle.GHABLI_THICK -> "پهلوانی پرپشت"
    FacialHairStyle.TEHRAN_HANDLEBAR -> "آویز کلاسیک"
    FacialHairStyle.PENCIL_CLASSIC -> "باریک سینمایی"
    FacialHairStyle.SHERVIN_FANCY -> "فانتزی کلاسیک"
    FacialHairStyle.BABA_BEARD -> "ریش بابابزرگ"
    FacialHairStyle.DAEI_BUSHY -> "سیبیل دایی‌جان"
    FacialHairStyle.CHOP_SIDEBURNS -> "خط ریش دهه ۵۰"
}

private fun hairDisplayLabel(h: HairStyle, isRtl: Boolean): String = if (!isRtl) h.label else when (h) {
    HairStyle.SPIKY -> "سیخ‌سیخی"
    HairStyle.AFRO -> "فرفری بزرگ"
    HairStyle.LONG -> "بلند لخت"
    HairStyle.MOHAWK -> "موهاک"
    HairStyle.PIGTAILS -> "دو گوشی"
    HairStyle.POMPADOUR -> "پف کلاسیک"
    HairStyle.MULLET -> "دهه هفتادی"
    HairStyle.BOB -> "باب کلاسیک"
    HairStyle.BALD -> "کچل براق"
    HairStyle.CURLY_WAVY -> "موج‌دار دخترانه"
    HairStyle.HIGH_BUN -> "گوجه‌ای بالا"
    HairStyle.BRAIDS -> "بافته دوتایی"
    HairStyle.SIDE_SWEEP -> "فرق کج شیک"
    HairStyle.LAYERED_LONG -> "بلند طبقه‌ای"
    HairStyle.PONYTAIL -> "دم‌اسبی"
    HairStyle.CURLY_BANGS -> "چتری فرفری"
    HairStyle.CLASSIC_PART -> "فرق کلاسیک"
    HairStyle.DISCO_AFRO -> "دیسکو دهه ۵۰"
    HairStyle.SHAGGY_70S -> "شگی کلاسیک"
}

private fun hatDisplayLabel(h: HatStyle, isRtl: Boolean): String = if (!isRtl) h.label else when (h) {
    HatStyle.NONE -> "هیچکدام"
    HatStyle.PROPELLER -> "کلاه ملخی"
    HatStyle.CROWN -> "تاج"
    HatStyle.COWBOY -> "کابویی"
    HatStyle.CAT_EARS -> "گوش گربه‌ای"
    HatStyle.VIKING -> "شاخدار"
    HatStyle.CHEF -> "سرآشپز"
    HatStyle.CAP -> "کپ برعکس"
    HatStyle.TINFOIL -> "فویلی"
    HatStyle.SHAWL_COLORFUL -> "شال رنگی"
    HatStyle.SILK_SCARF -> "روسری خالدار"
    HatStyle.HEADBAND_BOW -> "تل پاپیونی"
    HatStyle.FLAT_CAP -> "کلاه لبه‌دار عمو"
    HatStyle.KOLA_NAMADI -> "کلاه نمدی"
    HatStyle.FEDORA_CLASSIC -> "فدورا کلاسیک"
    HatStyle.BEANIE_KNIT -> "بافتنی پوم‌پوم"
    HatStyle.STRAW_HAT -> "حصیری تابستانی"
    HatStyle.FLOWER_CROWN -> "تاج گل"
}

private fun eyewearDisplayLabel(e: EyewearStyle, isRtl: Boolean): String = if (!isRtl) e.label else when (e) {
    EyewearStyle.NONE -> "بدون عینک"
    EyewearStyle.THUG_SHADES -> "پیکسلی"
    EyewearStyle.ROUND_GLASSES -> "گرد فانتزی"
    EyewearStyle.HEART_SHADES -> "قلبی"
    EyewearStyle.MONOCLE -> "تک‌چشم طلایی"
    EyewearStyle.VR_HEADSET -> "هدست VR"
    EyewearStyle.GLASSES_3D -> "سه‌بعدی"
    EyewearStyle.AVIATOR_CLASSIC -> "خلبانی طلایی"
    EyewearStyle.CAT_EYE_RETRO -> "گربه‌ای رترو"
    EyewearStyle.OVERSIZED_GLAM -> "بزرگ مجلسی"
    EyewearStyle.HALF_RIM_PROF -> "نیم‌فریم استاد"
    EyewearStyle.SHUTTER_SHADES -> "مهمانی خطی"
}

private fun propDisplayLabel(p: HandPropStyle, isRtl: Boolean): String = if (!isRtl) p.label else when (p) {
    HandPropStyle.NONE -> "دست خالی"
    HandPropStyle.COFFEE -> "ماگ قهوه"
    HandPropStyle.PIZZA -> "پیتزا"
    HandPropStyle.CHICKEN -> "مرغ خنده‌دار"
    HandPropStyle.GUITAR -> "گیتار برقی"
    HandPropStyle.WAND -> "چوب جادو"
    HandPropStyle.DUMBBELL -> "دمبل"
    HandPropStyle.PHONE -> "گوشی سلفی"
    HandPropStyle.TEA_GLASS -> "استکان چای"
    HandPropStyle.SAMOVAR_POT -> "سماور طلایی"
    HandPropStyle.TAR_SETAR -> "تار و سه‌تار"
    HandPropStyle.BOOMBOX -> "ضبط کاست"
    HandPropStyle.SUNFLOWER_SEEDS -> "تخمه آفتابگردان"
    HandPropStyle.ICE_CREAM_CONE -> "بستنی سنتی"
    HandPropStyle.BACKGAMMON -> "تخته نرد"
    HandPropStyle.BOUQUET -> "دسته گل"
    HandPropStyle.CAMERA_RETRO -> "دوربین فیلمی"
    HandPropStyle.NOTEBOOK_PEN -> "دفتر و خودکار"
}

private fun poseDisplayLabel(p: AvatarPose, isRtl: Boolean): String = if (!isRtl) p.label else when (p) {
    AvatarPose.CHILL -> "آرام"
    AvatarPose.WAVE -> "سلام"
    AvatarPose.FLEX -> "عضله"
    AvatarPose.PARTY -> "جشن"
    AvatarPose.COOL -> "دست‌به‌سینه"
    AvatarPose.HANDS_ON_HIPS -> "دست به کمر"
    AvatarPose.PEACE_SIGN -> "علامت پیروزی"
    AvatarPose.POINT_COOL -> "اشاره باحال"
    AvatarPose.LEAN_CAR -> "تکیه به ماشین"
    AvatarPose.ARMS_UP_JOY -> "دست بالا شاد"
    AvatarPose.THINKING -> "در حال فکر"
    AvatarPose.SALUTE -> "احترام"
    AvatarPose.KICK_FUN -> "لگد شوخ"
    AvatarPose.RUN_HAPPY -> "دویدن شاد"
}

private fun faceEffectDisplayLabel(f: FaceEffectStyle, isRtl: Boolean): String = if (!isRtl) f.label else when (f) {
    FaceEffectStyle.NONE -> "هیچکدام"
    FaceEffectStyle.LAUGH_TEARS -> "اشک خنده"
    FaceEffectStyle.HEART_FLOAT -> "قلب شناور"
    FaceEffectStyle.SPARKLE_GLOW -> "درخشش ستاره"
    FaceEffectStyle.SWEAT_DROP -> "قطره عرق"
    FaceEffectStyle.ANGER_VEIN -> "رگ عصبانیت"
    FaceEffectStyle.STEAM_PUFF -> "بخار داغ"
    FaceEffectStyle.SLEEP_ZZZ -> "خواب Zzz"
    FaceEffectStyle.MUSIC_NOTES -> "نت موسیقی"
    FaceEffectStyle.QUESTION_MARK -> "علامت سؤال"
    FaceEffectStyle.EXCLAIM_BOLT -> "علامت تعجب"
    FaceEffectStyle.BLUSH_STICKER -> "گونه قلبی"
    FaceEffectStyle.HALO_RING -> "هاله طلایی"
    FaceEffectStyle.SNOW_FROST -> "دانه برف"
    FaceEffectStyle.FIRE_AURA -> "شعله انرژی"
    FaceEffectStyle.CONFETTI_POP -> "کاغذ رنگی"
    FaceEffectStyle.KISS_MARK -> "رد بوسه"
    FaceEffectStyle.THUMBS_BADGE -> "نشان تأیید"
    FaceEffectStyle.DIZZY_STARS -> "ستاره سرگیجه"
}

@Composable
private fun SectionLabel(text: String) {
    val tg = LocalTelegramColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = tg.accent
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipSelector(
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { item ->
            val isSel = item == selected
            FilterChip(
                selected = isSel,
                onClick = { onSelect(item) },
                label = { Text(labelOf(item)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = TgBlue,
                    selectedLabelColor = Color.White
                )
            )
        }
    }
}

@Composable
private fun ColorSwatchRow(
    colors: List<Color>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val tg = LocalTelegramColors.current
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        colors.forEachIndexed { idx, color ->
            val isSel = idx == selectedIndex
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onSelect(idx) }
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSel) 3.dp else 1.dp,
                            color = if (isSel) tg.accent else tg.divider,
                            shape = CircleShape
                        )
                )
            }
        }
    }
}
