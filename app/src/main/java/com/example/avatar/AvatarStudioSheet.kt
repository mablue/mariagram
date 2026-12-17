package com.example.avatar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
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
    var cfg by remember { mutableStateOf(initialConfig) }
    var categoryTab by remember { mutableIntStateOf(0) }
    val categories = listOf("Body & Sex", "Face & Hair", "Clothes", "Accessories")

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
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = tg.textPrimary)
                    }
                    Text(
                        text = "Full-Body Avatar Studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = tg.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { cfg = AvatarConfig.randomize() }) {
                        Icon(Icons.Filled.Casino, contentDescription = "Randomize", tint = tg.accent)
                    }
                    Button(
                        onClick = { onSave(cfg) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TgBlue, contentColor = Color.White),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save")
                    }
                }

                // Spotlight Full-Body Live Stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(TgBlueDeep.copy(alpha = 0.25f), tg.groupedBg)
                            )
                        )
                ) {
                    FunnyAvatarCanvas(
                        config = cfg,
                        modifier = Modifier
                            .size(220.dp)
                            .align(Alignment.Center)
                    )

                    // Pose switcher chips along bottom of stage
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AvatarPose.entries.forEach { pose ->
                            val selected = cfg.pose == pose
                            FilterChip(
                                selected = selected,
                                onClick = { cfg = cfg.copy(pose = pose) },
                                label = { Text(pose.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TgBlue,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                TabRow(
                    selectedTabIndex = categoryTab,
                    containerColor = tg.windowBg,
                    contentColor = tg.accent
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

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (categoryTab) {
                        0 -> {
                            SectionLabel("Sex / Body Type")
                            ChipSelector(
                                items = AvatarSex.entries,
                                selected = cfg.sex,
                                labelOf = { it.label },
                                onSelect = { cfg = cfg.copy(sex = it) }
                            )

                            SectionLabel("Height: ${(cfg.heightScale * 172).toInt()} cm")
                            Slider(
                                value = cfg.heightScale,
                                onValueChange = { cfg = cfg.copy(heightScale = it) },
                                valueRange = 0.78f..1.25f,
                                colors = SliderDefaults.colors(thumbColor = TgBlue, activeTrackColor = TgBlue)
                            )

                            SectionLabel("Weight / Build: ${(cfg.weightScale * 72).toInt()} kg")
                            Slider(
                                value = cfg.weightScale,
                                onValueChange = { cfg = cfg.copy(weightScale = it) },
                                valueRange = 0.76f..1.35f,
                                colors = SliderDefaults.colors(thumbColor = TgBlue, activeTrackColor = TgBlue)
                            )

                            SectionLabel("Skin / Material Tone")
                            ColorSwatchRow(
                                colors = AvatarPalettes.skinTones,
                                selectedIndex = cfg.skinIndex,
                                onSelect = { cfg = cfg.copy(skinIndex = it) }
                            )
                        }

                        1 -> {
                            SectionLabel("Hair Style")
                            ChipSelector(HairStyle.entries, cfg.hairStyle, { it.label }) {
                                cfg = cfg.copy(hairStyle = it)
                            }
                            SectionLabel("Hair Color")
                            ColorSwatchRow(AvatarPalettes.hairColors, cfg.hairColorIndex) {
                                cfg = cfg.copy(hairColorIndex = it)
                            }
                            SectionLabel("Funny Eyes")
                            ChipSelector(EyeStyle.entries, cfg.eyeStyle, { it.label }) {
                                cfg = cfg.copy(eyeStyle = it)
                            }
                            SectionLabel("Eyebrows")
                            ChipSelector(EyebrowStyle.entries, cfg.eyebrowStyle, { it.label }) {
                                cfg = cfg.copy(eyebrowStyle = it)
                            }
                            SectionLabel("Nose")
                            ChipSelector(NoseStyle.entries, cfg.noseStyle, { it.label }) {
                                cfg = cfg.copy(noseStyle = it)
                            }
                            SectionLabel("Mouth")
                            ChipSelector(MouthStyle.entries, cfg.mouthStyle, { it.label }) {
                                cfg = cfg.copy(mouthStyle = it)
                            }
                            SectionLabel("Facial Hair")
                            ChipSelector(FacialHairStyle.entries, cfg.facialHair, { it.label }) {
                                cfg = cfg.copy(facialHair = it)
                            }
                        }

                        2 -> {
                            SectionLabel("Top / Suit")
                            ChipSelector(TopStyle.entries, cfg.topStyle, { it.label }) {
                                cfg = cfg.copy(topStyle = it)
                            }
                            SectionLabel("Bottoms")
                            ChipSelector(BottomStyle.entries, cfg.bottomStyle, { it.label }) {
                                cfg = cfg.copy(bottomStyle = it)
                            }
                            SectionLabel("Shoes")
                            ChipSelector(ShoeStyle.entries, cfg.shoeStyle, { it.label }) {
                                cfg = cfg.copy(shoeStyle = it)
                            }
                            SectionLabel("Outfit Main Color")
                            ColorSwatchRow(AvatarPalettes.outfitColors, cfg.outfitPrimaryIndex) {
                                cfg = cfg.copy(outfitPrimaryIndex = it)
                            }
                            SectionLabel("Outfit Accent Color")
                            ColorSwatchRow(AvatarPalettes.outfitColors, cfg.outfitAccentIndex) {
                                cfg = cfg.copy(outfitAccentIndex = it)
                            }
                        }

                        else -> {
                            SectionLabel("Face Objects / Eyewear")
                            ChipSelector(EyewearStyle.entries, cfg.eyewear, { it.label }) {
                                cfg = cfg.copy(eyewear = it)
                            }
                            SectionLabel("Hats & Headgear")
                            ChipSelector(HatStyle.entries, cfg.hat, { it.label }) {
                                cfg = cfg.copy(hat = it)
                            }
                            SectionLabel("Hand Props")
                            ChipSelector(HandPropStyle.entries, cfg.handProp, { it.label }) {
                                cfg = cfg.copy(handProp = it)
                            }
                        }
                    }
                }
            }
        }
    }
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
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        colors.forEachIndexed { idx, color ->
            val isSel = idx == selectedIndex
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
                    .clickable { onSelect(idx) }
            )
        }
    }
}
