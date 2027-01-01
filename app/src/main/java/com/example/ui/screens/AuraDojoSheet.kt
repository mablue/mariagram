package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.aura.AuraAvatarRing
import com.example.aura.AuraBelt
import com.example.aura.AuraBeltPill
import com.example.aura.AuraEngine
import com.example.aura.AuraMiniBeltBar
import com.example.aura.AuraQuest
import com.example.aura.AuraQuestAction
import com.example.aura.AuraSnapshot
import com.example.aura.AuraStore
import com.example.avatar.AvatarConfig
import com.example.avatar.FunnyAvatarCanvas
import com.example.ui.components.NostrAvatar
import com.example.ui.theme.LocalTelegramColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuraDojoSheet(
    selfPubkey: String,
    appLanguage: String,
    onDismiss: () -> Unit,
    onQuestAction: (AuraQuestAction) -> Unit
) {
    val tg = LocalTelegramColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val allSnapshots by AuraStore.snapshots.collectAsState()
    val selfSnapshot = allSnapshots[selfPubkey] ?: AuraStore.selfSnapshot.collectAsState().value

    val earnedBelt = selfSnapshot?.belt ?: AuraBelt.NONE
    val totalXp = selfSnapshot?.totalXp ?: 0
    val streakDays = selfSnapshot?.streakDays ?: 0
    val completedIds = selfSnapshot?.completedQuestIds ?: emptySet()
    val nextQuest = remember(completedIds) { AuraEngine.nextRecommendedQuest(completedIds) }

    var previewBelt by remember(earnedBelt) { mutableStateOf(earnedBelt) }
    var activeSection by remember { mutableIntStateOf(0) } // 0=Quests, 1=Breakdown, 2=Leaderboard
    var questFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Active, 2=Done

    val leaderboard = remember(allSnapshots) {
        allSnapshots.values
            .sortedWith(compareByDescending<AuraSnapshot> { it.totalXp }.thenBy { it.displayName })
            .take(25)
    }
    val myRank = remember(leaderboard, selfPubkey) {
        val idx = leaderboard.indexOfFirst { it.pubkey == selfPubkey }
        if (idx >= 0) idx + 1 else null
    }
    val filteredQuests = remember(questFilter, completedIds) {
        AuraQuest.entries.filter { q ->
            when (questFilter) {
                1 -> q.id !in completedIds
                2 -> q.id in completedIds
                else -> true
            }
        }
    }

    val avatarCfg = remember(selfSnapshot?.avatarJson, selfPubkey) {
        AvatarConfig.fromJsonString(selfSnapshot?.avatarJson) ?: AvatarConfig.fromSeed(selfPubkey.ifBlank { "mariagram" })
    }
    val animatedProgress by animateFloatAsState(
        targetValue = selfSnapshot?.progressToNext ?: 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "aura_hero_progress"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("aura_dojo_sheet")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.linearGradient(
                                    if (earnedBelt == AuraBelt.NONE) {
                                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                                    } else {
                                        listOf(Color(earnedBelt.primaryHex), Color(earnedBelt.secondaryHex))
                                    }
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (earnedBelt.isAnimated) Icons.Filled.AutoAwesome else Icons.Filled.MilitaryTech,
                            contentDescription = null,
                            tint = if (earnedBelt == AuraBelt.WHITE || earnedBelt == AuraBelt.YELLOW) Color(0xFF1A1D24) else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.aura_dojo_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.aura_dojo_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("aura_dojo_close")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_cancel)
                        )
                    }
                }
            }

            // Cinema-grade Hero Aura Stage
            item {
                val stageBg = when (previewBelt) {
                    AuraBelt.COSMIC_PRISM -> Brush.verticalGradient(
                        listOf(Color(0xFF1E1145), Color(0xFF0A1D36), Color(0xFF140E2C))
                    )
                    AuraBelt.GOLDEN_GRANDMASTER -> Brush.verticalGradient(
                        listOf(Color(0xFF473000), Color(0xFF211600), Color(0xFF332100))
                    )
                    AuraBelt.BLACK_DAN_1, AuraBelt.BLACK_DAN_3, AuraBelt.BLACK_DAN_5 -> Brush.verticalGradient(
                        listOf(Color(0xFF232733), Color(0xFF11131A))
                    )
                    AuraBelt.NONE -> Brush.verticalGradient(
                        listOf(tg.cardBg, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    )
                    else -> Brush.verticalGradient(
                        listOf(
                            Color(previewBelt.primaryHex).copy(alpha = 0.16f),
                            tg.cardBg,
                            Color(previewBelt.secondaryHex).copy(alpha = 0.08f)
                        )
                    )
                }
                val isDarkStage = previewBelt in setOf(
                    AuraBelt.BLACK_DAN_1,
                    AuraBelt.BLACK_DAN_3,
                    AuraBelt.BLACK_DAN_5,
                    AuraBelt.GOLDEN_GRANDMASTER,
                    AuraBelt.COSMIC_PRISM
                )
                val stageText = if (isDarkStage) Color.White else MaterialTheme.colorScheme.onSurface
                val stageSub = if (isDarkStage) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                    shape = RoundedCornerShape(26.dp),
                    color = Color.Transparent,
                    shadowElevation = 3.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(stageBg)
                            .border(
                                width = 1.2.dp,
                                brush = if (previewBelt == AuraBelt.NONE) {
                                    Brush.linearGradient(
                                        listOf(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.outlineVariant)
                                    )
                                } else {
                                    Brush.linearGradient(
                                        listOf(
                                            Color(previewBelt.primaryHex).copy(alpha = 0.85f),
                                            Color(previewBelt.secondaryHex).copy(alpha = 0.5f)
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(26.dp)
                            )
                    ) {
                        // Ambient radial glow behind avatar
                        if (previewBelt != AuraBelt.NONE) {
                            Canvas(
                                modifier = Modifier
                                    .matchParentSize()
                            ) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(previewBelt.primaryHex).copy(alpha = if (isDarkStage) 0.24f else 0.20f),
                                            Color(previewBelt.secondaryHex).copy(alpha = if (isDarkStage) 0.10f else 0.05f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width / 2f, size.height * 0.36f),
                                        radius = size.minDimension * 0.72f
                                    ),
                                    center = Offset(size.width / 2f, size.height * 0.36f),
                                    radius = size.minDimension * 0.72f
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Top status badges
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFFF8A3D).copy(alpha = if (isDarkStage) 0.25f else 0.14f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocalFireDepartment,
                                            contentDescription = stringResource(R.string.aura_streak_label),
                                            tint = Color(0xFFFF8A3D),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.aura_streak_days, streakDays),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDarkStage) Color(0xFFFFD0A8) else Color(0xFFBF4E00)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = (if (isDarkStage) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.1f)
                                    ) {
                                        Text(
                                            text = "${previewBelt.ordinal}/${AuraBelt.MAX_RANK_NUMBER}",
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = stageText
                                        )
                                    }
                                    if (myRank != null) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkStage) 0.34f else 0.15f)
                                        ) {
                                            Text(
                                                text = "#$myRank",
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isDarkStage) Color(0xFF9DF8FF) else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            AuraAvatarRing(
                                belt = previewBelt,
                                avatarSize = 96.dp,
                                strokeScale = 1.1f
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    FunnyAvatarCanvas(
                                        config = avatarCfg,
                                        headOnly = true,
                                        modifier = Modifier.size(96.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            AuraMiniBeltBar(belt = previewBelt, width = 62.dp, height = 10.dp)
                            Spacer(Modifier.height(8.dp))

                            Text(
                                text = previewBelt.label(appLanguage),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = stageText
                            )
                            Text(
                                text = previewBelt.subtitle(appLanguage),
                                style = MaterialTheme.typography.bodySmall,
                                color = stageSub,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(10.dp))

                            val isPreviewingDifferent = previewBelt != earnedBelt
                            val isHigherPreview = previewBelt.ordinal > earnedBelt.ordinal
                            if (isHigherPreview) {
                                val needed = (previewBelt.minXp - totalXp).coerceAtLeast(1)
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = if (isDarkStage) 0.14f else 0.72f),
                                    modifier = Modifier.border(
                                        1.dp,
                                        Color(previewBelt.primaryHex).copy(alpha = 0.75f),
                                        RoundedCornerShape(50)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = null,
                                            tint = stageText,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.aura_preview_needed_xp, needed),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = stageText
                                        )
                                    }
                                }
                            } else {
                                val nextXp = selfSnapshot?.nextBeltXp
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$totalXp XP",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = stageText
                                        )
                                        Text(
                                            text = if (nextXp != null) {
                                                stringResource(
                                                    R.string.aura_remaining_xp,
                                                    selfSnapshot.remainingXpToNext,
                                                    earnedBelt.nextBelt()?.shortLabel(appLanguage) ?: ""
                                                )
                                            } else {
                                                stringResource(R.string.aura_max_rank_reached)
                                            },
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = stageSub
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    AuraGradientProgressBar(
                                        progress = animatedProgress,
                                        belt = earnedBelt,
                                        trackColor = stageSub.copy(alpha = 0.22f),
                                        height = 9.dp
                                    )
                                }
                            }

                            if (isPreviewingDifferent) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    onClick = { previewBelt = earnedBelt },
                                    shape = RoundedCornerShape(50),
                                    color = (if (isDarkStage) Color.White else MaterialTheme.colorScheme.primary).copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .padding(horizontal = 12.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Replay,
                                            contentDescription = null,
                                            tint = stageText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.aura_back_to_my_belt),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = stageText
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background((if (isDarkStage) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.06f))
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                AuraStatMini(
                                    label = stringResource(R.string.aura_stat_likes),
                                    value = (selfSnapshot?.totalLikes ?: 0).toString(),
                                    color = stageText,
                                    subColor = stageSub
                                )
                                AuraStatMini(
                                    label = stringResource(R.string.aura_stat_quests),
                                    value = "${completedIds.size}/${AuraQuest.entries.size}",
                                    color = stageText,
                                    subColor = stageSub
                                )
                                AuraStatMini(
                                    label = stringResource(R.string.aura_stat_age),
                                    value = "${selfSnapshot?.accountAgeDays ?: 0}d",
                                    color = stageText,
                                    subColor = stageSub
                                )
                                AuraStatMini(
                                    label = stringResource(R.string.aura_stat_mastery),
                                    value = "${selfSnapshot?.masteryPercent ?: 0}%",
                                    color = stageText,
                                    subColor = stageSub
                                )
                            }
                        }
                    }
                }
            }

            // Next Recommended Mission Spotlight
            if (nextQuest != null) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("aura_next_quest_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                    RoundedCornerShape(20.dp)
                                )
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.aura_next_mission_badge, nextQuest.xpReward),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = nextQuest.title(appLanguage),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = {
                                    onDismiss()
                                    onQuestAction(nextQuest.action)
                                },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = nextQuest.cta(appLanguage),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Woven Taekwondo Belt Ladder Preview Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.aura_belt_ladder_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AuraBelt.entries.forEach { belt ->
                            val isSelected = belt == previewBelt
                            val isUnlocked = totalXp >= belt.minXp
                            val borderColor by animateColorAsState(
                                targetValue = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isUnlocked && belt != AuraBelt.NONE -> Color(belt.primaryHex).copy(alpha = 0.85f)
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                },
                                label = "belt_card_border"
                            )
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = borderColor,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { previewBelt = belt }
                                    .testTag("aura_belt_chip_${belt.name.lowercase()}"),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isUnlocked) 0.5f else 0.25f)
                                },
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    AuraMiniBeltBar(belt = belt, width = 46.dp, height = 10.dp)
                                    Text(
                                        text = belt.shortLabel(appLanguage),
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected || isUnlocked) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (!isUnlocked) {
                                            Icon(
                                                imageVector = Icons.Filled.Lock,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        } else if (belt != AuraBelt.NONE) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = Color(0xFF2E7D32),
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                        Text(
                                            text = "${belt.minXp}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sleek Segmented Tab Switcher
            item {
                val tabs = listOf(
                    Triple(0, Icons.Filled.Bolt, R.string.aura_tab_quests),
                    Triple(1, Icons.Filled.AutoAwesome, R.string.aura_tab_score),
                    Triple(2, Icons.Filled.Leaderboard, R.string.aura_tab_leaders)
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tabs.forEach { (idx, icon, labelRes) ->
                            val selected = activeSection == idx
                            val bg by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                label = "aura_seg_bg"
                            )
                            val fg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            Surface(
                                onClick = { activeSection = idx },
                                shape = RoundedCornerShape(12.dp),
                                color = bg,
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag(
                                        when (idx) {
                                            0 -> "aura_tab_quests"
                                            1 -> "aura_tab_score"
                                            else -> "aura_tab_leaders"
                                        }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(labelRes),
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (activeSection) {
                0 -> {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                R.string.aura_filter_all,
                                R.string.aura_filter_active,
                                R.string.aura_filter_done
                            ).forEachIndexed { idx, resId ->
                                FilterChip(
                                    selected = questFilter == idx,
                                    onClick = { questFilter = idx },
                                    label = {
                                        Text(
                                            text = stringResource(resId),
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                )
                            }
                        }
                    }

                    items(filteredQuests, key = { it.id }) { quest ->
                        AuraQuestCard(
                            quest = quest,
                            isDone = quest.id in completedIds,
                            appLanguage = appLanguage,
                            onAction = {
                                onDismiss()
                                onQuestAction(quest.action)
                            }
                        )
                    }
                }

                1 -> {
                    item {
                        val b = selfSnapshot?.breakdown
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "$totalXp / ${AuraEngine.TOTAL_MAX_XP} XP",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.aura_mastery_caption, selfSnapshot?.masteryPercent ?: 0),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    AuraMiniBeltBar(belt = earnedBelt, width = 54.dp, height = 10.dp)
                                }
                                Text(
                                    text = stringResource(R.string.aura_breakdown_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                AuraBreakdownRow(
                                    icon = Icons.Filled.Favorite,
                                    label = stringResource(R.string.aura_cat_likes),
                                    value = b?.likesXp ?: 0,
                                    max = AuraEngine.MAX_LIKES_XP,
                                    tint = Color(0xFFFF4B72)
                                )
                                AuraBreakdownRow(
                                    icon = Icons.Filled.Groups,
                                    label = stringResource(R.string.aura_cat_community),
                                    value = b?.communityXp ?: 0,
                                    max = AuraEngine.MAX_COMMUNITY_XP,
                                    tint = Color(0xFF009688)
                                )
                                AuraBreakdownRow(
                                    icon = Icons.Filled.Schedule,
                                    label = stringResource(R.string.aura_cat_longevity),
                                    value = b?.longevityXp ?: 0,
                                    max = AuraEngine.MAX_LONGEVITY_XP,
                                    tint = Color(0xFF5C6BC0)
                                )
                                AuraBreakdownRow(
                                    icon = Icons.Filled.Star,
                                    label = stringResource(R.string.aura_cat_quests),
                                    value = b?.questsXp ?: 0,
                                    max = AuraEngine.MAX_QUESTS_XP,
                                    tint = Color(0xFFFFA000)
                                )
                                AuraBreakdownRow(
                                    icon = Icons.Filled.AutoStories,
                                    label = stringResource(R.string.aura_cat_stories),
                                    value = b?.storiesXp ?: 0,
                                    max = AuraEngine.MAX_STORIES_XP,
                                    tint = Color(0xFFFB8C00)
                                )
                                AuraBreakdownRow(
                                    icon = Icons.Filled.ChatBubble,
                                    label = stringResource(R.string.aura_cat_messages),
                                    value = b?.messagesXp ?: 0,
                                    max = AuraEngine.MAX_MESSAGES_XP,
                                    tint = Color(0xFF1E88E5)
                                )
                                AuraBreakdownRow(
                                    icon = Icons.Filled.LocalFireDepartment,
                                    label = stringResource(R.string.aura_cat_streak),
                                    value = b?.streakXp ?: 0,
                                    max = AuraEngine.MAX_STREAK_XP,
                                    tint = Color(0xFFFF7043)
                                )
                                AuraBreakdownRow(
                                    icon = Icons.Filled.Person,
                                    label = stringResource(R.string.aura_cat_identity),
                                    value = b?.identityXp ?: 0,
                                    max = AuraEngine.MAX_IDENTITY_XP,
                                    tint = Color(0xFF7E57C2)
                                )
                                AuraBreakdownRow(
                                    icon = Icons.Filled.Key,
                                    label = stringResource(R.string.aura_cat_security),
                                    value = b?.securityXp ?: 0,
                                    max = AuraEngine.MAX_SECURITY_XP,
                                    tint = Color(0xFF43A047)
                                )
                            }
                        }
                    }
                }

                2 -> {
                    if (leaderboard.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.aura_leaderboard_empty),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        if (leaderboard.size >= 2) {
                            item {
                                AuraLeaderboardPodium(
                                    topThree = leaderboard.take(3),
                                    selfPubkey = selfPubkey,
                                    appLanguage = appLanguage
                                )
                            }
                        }
                        val rest = if (leaderboard.size >= 2) leaderboard.drop(3) else leaderboard
                        val startIdx = if (leaderboard.size >= 2) 3 else 0
                        items(rest.withIndex().toList(), key = { it.value.pubkey }) { (offset, entry) ->
                            val idx = startIdx + offset
                            val isMe = entry.pubkey == selfPubkey
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = if (isMe) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        modifier = Modifier.width(30.dp),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    NostrAvatar(
                                        title = entry.displayName,
                                        imageUrl = entry.imageUrl,
                                        isGroup = false,
                                        seed = entry.pubkey,
                                        size = 42.dp,
                                        avatarJson = entry.avatarJson
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isMe) "${entry.displayName} (${stringResource(R.string.aura_you_tag)})" else entry.displayName,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = entry.belt.label(appLanguage),
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${entry.totalXp} XP",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun AuraGradientProgressBar(
    progress: Float,
    belt: AuraBelt,
    trackColor: Color,
    height: androidx.compose.ui.unit.Dp = 8.dp
) {
    val brush = when (belt) {
        AuraBelt.COSMIC_PRISM -> Brush.horizontalGradient(
            listOf(Color(0xFF7C4DFF), Color(0xFF00E5FF), Color(0xFFFF66C4))
        )
        AuraBelt.GOLDEN_GRANDMASTER -> Brush.horizontalGradient(
            listOf(Color(0xFFFF8F00), Color(0xFFFFE57F), Color(0xFFFFC107))
        )
        AuraBelt.NONE -> Brush.horizontalGradient(
            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
        )
        AuraBelt.BLACK_DAN_1, AuraBelt.BLACK_DAN_3, AuraBelt.BLACK_DAN_5 -> Brush.horizontalGradient(
            listOf(Color(0xFFFFB300), Color(0xFFFFE082))
        )
        else -> Brush.horizontalGradient(
            listOf(Color(belt.primaryHex), Color(belt.secondaryHex))
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(brush)
        )
    }
}

@Composable
private fun AuraLeaderboardPodium(
    topThree: List<AuraSnapshot>,
    selfPubkey: String,
    appLanguage: String
) {
    val first = topThree.getOrNull(0)
    val second = topThree.getOrNull(1)
    val third = topThree.getOrNull(2)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            if (second != null) {
                PodiumSpot(
                    entry = second,
                    rank = 2,
                    isMe = second.pubkey == selfPubkey,
                    avatarSize = 48.dp,
                    medalColor = Color(0xFFB0BEC5),
                    appLanguage = appLanguage,
                    modifier = Modifier.weight(1f)
                )
            }
            if (first != null) {
                PodiumSpot(
                    entry = first,
                    rank = 1,
                    isMe = first.pubkey == selfPubkey,
                    avatarSize = 62.dp,
                    medalColor = Color(0xFFFFB300),
                    appLanguage = appLanguage,
                    modifier = Modifier.weight(1.15f)
                )
            }
            if (third != null) {
                PodiumSpot(
                    entry = third,
                    rank = 3,
                    isMe = third.pubkey == selfPubkey,
                    avatarSize = 44.dp,
                    medalColor = Color(0xFFCD7F32),
                    appLanguage = appLanguage,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PodiumSpot(
    entry: AuraSnapshot,
    rank: Int,
    isMe: Boolean,
    avatarSize: androidx.compose.ui.unit.Dp,
    medalColor: Color,
    appLanguage: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (rank == 1) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = medalColor,
                modifier = Modifier.size(20.dp)
            )
        }
        NostrAvatar(
            title = entry.displayName,
            imageUrl = entry.imageUrl,
            isGroup = false,
            seed = entry.pubkey,
            size = avatarSize,
            avatarJson = entry.avatarJson
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = medalColor.copy(alpha = 0.22f)
        ) {
            Text(
                text = "#$rank",
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = medalColor
            )
        }
        Text(
            text = if (isMe) stringResource(R.string.aura_you_tag) else entry.displayName,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "${entry.totalXp} XP",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = entry.belt.shortLabel(appLanguage),
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun AuraStatMini(
    label: String,
    value: String,
    color: Color,
    subColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
        Text(
            text = label,
            fontSize = 10.5.sp,
            color = subColor
        )
    }
}

@Composable
private fun AuraQuestCard(
    quest: AuraQuest,
    isDone: Boolean,
    appLanguage: String,
    onAction: () -> Unit
) {
    val (icon, tint) = when (quest) {
        AuraQuest.COMPLETE_NAME_BIO, AuraQuest.CLAIM_HANDLE -> Icons.Filled.Person to Color(0xFF7E57C2)
        AuraQuest.CUSTOM_AVATAR -> Icons.Filled.FaceRetouchingNatural to Color(0xFFEC407A)
        AuraQuest.FIRST_MESSAGE, AuraQuest.CONVERSATION_PRO -> Icons.Filled.ChatBubble to Color(0xFF1E88E5)
        AuraQuest.FIRST_STORY, AuraQuest.SOCIAL_STAR -> Icons.Filled.AutoStories to Color(0xFFFB8C00)
        AuraQuest.ADD_CONTACT -> Icons.Filled.PersonAdd to Color(0xFF00ACC1)
        AuraQuest.JOIN_OR_CREATE_GROUP -> Icons.Filled.Groups to Color(0xFF009688)
        AuraQuest.BACKUP_NSEC -> Icons.Filled.Key to Color(0xFF43A047)
        AuraQuest.PIN_WORLD_MAP -> Icons.Filled.Public to Color(0xFF5C6BC0)
        AuraQuest.CREATE_BOT -> Icons.Filled.SmartToy to Color(0xFF8E24AA)
        AuraQuest.KEEP_STREAK_3, AuraQuest.KEEP_STREAK_7 -> Icons.Filled.LocalFireDepartment to Color(0xFFFF7043)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("aura_quest_${quest.id}"),
        shape = RoundedCornerShape(18.dp),
        color = if (isDone) {
            Color(0xFF2E7D32).copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isDone) Color(0xFF2E7D32).copy(alpha = 0.16f)
                        else tint.copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Filled.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (isDone) Color(0xFF2E7D32) else tint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = quest.title(appLanguage),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isDone) Color(0xFF2E7D32).copy(alpha = 0.18f) else Color(0xFFFFC107).copy(alpha = 0.24f)
                    ) {
                        Text(
                            text = "+${quest.xpReward}",
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDone) Color(0xFF2E7D32) else Color(0xFFB26A00)
                        )
                    }
                }
                Text(
                    text = quest.guide(appLanguage),
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AnimatedVisibility(visible = !isDone) {
                    TextButton(
                        onClick = onAction,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .padding(top = 1.dp)
                    ) {
                        Text(
                            text = quest.cta(appLanguage),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = tint,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuraBreakdownRow(
    icon: ImageVector,
    label: String,
    value: Int,
    max: Int,
    tint: Color
) {
    val ratio = (value.toFloat() / max.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "breakdown_bar_$label"
    )
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$value / $max",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = tint
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(tint.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedRatio)
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(tint.copy(alpha = 0.78f), tint)
                        )
                    )
            )
        }
    }
}

@Composable
fun AuraRankUpDialog(
    newBelt: AuraBelt,
    selfPubkey: String,
    avatarJson: String?,
    appLanguage: String,
    onDismiss: () -> Unit,
    onOpenDojo: () -> Unit
) {
    val avatarCfg = remember(avatarJson, selfPubkey) {
        AvatarConfig.fromJsonString(avatarJson) ?: AvatarConfig.fromSeed(selfPubkey.ifBlank { "mariagram" })
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(148.dp)) {
                    // Celebratory radial starburst rays behind newly unlocked belt
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val rInner = size.minDimension * 0.36f
                        val rOuter = size.minDimension * 0.49f
                        val rayColor = if (newBelt == AuraBelt.NONE) Color(0xFFFFC107) else Color(newBelt.primaryHex)
                        for (i in 0 until 12) {
                            val rad = (i * 30.0) * PI / 180.0
                            val start = Offset(
                                center.x + (rInner * cos(rad)).toFloat(),
                                center.y + (rInner * sin(rad)).toFloat()
                            )
                            val end = Offset(
                                center.x + (rOuter * cos(rad)).toFloat(),
                                center.y + (rOuter * sin(rad)).toFloat()
                            )
                            drawLine(
                                color = rayColor.copy(alpha = if (i % 2 == 0) 0.75f else 0.38f),
                                start = start,
                                end = end,
                                strokeWidth = if (i % 2 == 0) 5f else 3f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    AuraAvatarRing(
                        belt = newBelt,
                        avatarSize = 86.dp,
                        strokeScale = 1.12f
                    ) {
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            FunnyAvatarCanvas(
                                config = avatarCfg,
                                headOnly = true,
                                modifier = Modifier.size(86.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                AuraMiniBeltBar(belt = newBelt, width = 64.dp, height = 10.dp)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.aura_rankup_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuraBeltPill(
                    belt = newBelt,
                    totalXp = newBelt.minXp,
                    appLanguage = appLanguage,
                    isPreview = true
                )
                Text(
                    text = newBelt.subtitle(appLanguage),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onOpenDojo()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(
                    text = stringResource(R.string.aura_dojo_title),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_ok),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    )
}
