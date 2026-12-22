package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.notify.BadgeColor
import com.example.notify.CategoryNotifyConfig
import com.example.notify.MariagramNotificationManager
import com.example.notify.MuteMode
import com.example.notify.NotificationPreferences
import com.example.notify.NotifyCategory
import com.example.notify.SoundPreset
import com.example.notify.VibrationPreset
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.ProvideLocalizedContent
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError

/**
 * Free, decentralized local Android notification settings sheet.
 * Lets users control mute timers, vibration patterns, sound presets, badge/LED colors,
 * and test live notifications per category without any paid push server.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsSheet(
    appLanguage: String,
    onPrefsChanged: (NotificationPreferences) -> Unit = {},
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tg = LocalTelegramColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var prefs by remember { mutableStateOf(MariagramNotificationManager.loadPreferences(context)) }
    var hasPermission by remember { mutableStateOf(MariagramNotificationManager.hasNotificationPermission(context)) }

    val testSentMsg = stringResource(R.string.notify_test_sent)
    val testBlockedMsg = stringResource(R.string.notify_permission_needed)
    val testTitle = stringResource(R.string.notify_test_title)
    val testBody = stringResource(R.string.notify_test_body)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            val ok = MariagramNotificationManager.postNotification(
                context = context,
                category = NotifyCategory.PRIVATE_DM,
                title = testTitle,
                body = testBody,
                ignoreMuteForTest = true
            )
            if (ok) onNotify(testSentMsg)
        } else {
            onNotify(testBlockedMsg)
        }
    }

    fun updatePrefs(next: NotificationPreferences) {
        prefs = next
        MariagramNotificationManager.savePreferences(context, next)
        onPrefsChanged(next)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tg.cardBg
    ) {
        ProvideLocalizedContent(appLanguage = appLanguage) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .testTag("notification_settings_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFE53935)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (prefs.masterEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                            contentDescription = stringResource(R.string.notify_title),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.notify_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tg.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.notify_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textSecondary
                        )
                    }
                    Switch(
                        checked = prefs.masterEnabled,
                        onCheckedChange = { enabled -> updatePrefs(prefs.copy(masterEnabled = enabled)) },
                        modifier = Modifier.testTag("notify_master_switch")
                    )
                }

                // Free decentralized notice card
                Surface(
                    color = TgOnlineGreen.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.notify_free_local_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = tg.textPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                // Permission prompt button on Android 13+
                if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        colors = ButtonDefaults.buttonColors(containerColor = TgRoseError),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notify_grant_permission_button")
                    ) {
                        Text(stringResource(R.string.notify_grant_permission), color = Color.White)
                    }
                }

                // Per-category cards
                NotifyCategory.entries.forEach { category ->
                    val cfg = prefs.forCategory(category)
                    CategoryNotifyCard(
                        category = category,
                        config = cfg,
                        onMuteMode = { mode -> updatePrefs(prefs.withMute(category, mode)) },
                        onVibration = { vib -> updatePrefs(prefs.withCategory(category, cfg.copy(vibration = vib))) },
                        onSound = { snd -> updatePrefs(prefs.withCategory(category, cfg.copy(sound = snd))) },
                        onBadgeColor = { color -> updatePrefs(prefs.withCategory(category, cfg.copy(badgeColor = color))) },
                        onShowDot = { show -> updatePrefs(prefs.withCategory(category, cfg.copy(showBadgeDot = show))) },
                        onTest = {
                            if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val ok = MariagramNotificationManager.postNotification(
                                    context = context,
                                    category = category,
                                    title = context.getString(categoryLabelRes(category)),
                                    body = testBody,
                                    ignoreMuteForTest = true
                                )
                                onNotify(if (ok) testSentMsg else testBlockedMsg)
                            }
                        }
                    )
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notify_done_button")
                ) {
                    Text(stringResource(R.string.action_ok))
                }
            }
        }
    }
}

@Composable
private fun CategoryNotifyCard(
    category: NotifyCategory,
    config: CategoryNotifyConfig,
    onMuteMode: (MuteMode) -> Unit,
    onVibration: (VibrationPreset) -> Unit,
    onSound: (SoundPreset) -> Unit,
    onBadgeColor: (BadgeColor) -> Unit,
    onShowDot: (Boolean) -> Unit,
    onTest: () -> Unit
) {
    val tg = LocalTelegramColors.current
    val badgeColor = Color(config.badgeColor.argb)
    val muted = config.isMutedNow()

    Surface(
        color = tg.groupedBg,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.size(36.dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(badgeColor.copy(alpha = if (muted) 0.35f else 1f))
                            .align(Alignment.Center),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIcon(category),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (config.showBadgeDot && !muted) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(badgeColor)
                                .border(1.5.dp, tg.groupedBg, CircleShape)
                                .align(Alignment.TopEnd)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(categoryLabelRes(category)),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tg.textPrimary
                    )
                    Text(
                        text = stringResource(if (muted) R.string.notify_status_muted else R.string.notify_status_active),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (muted) TgRoseError else TgOnlineGreen
                    )
                }
                OutlinedButton(
                    onClick = onTest,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("notify_test_${category.channelSuffix}")
                ) {
                    Text(stringResource(R.string.notify_test_btn))
                }
            }

            // Mute timer chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MuteMode.entries.forEach { mode ->
                    FilterChip(
                        selected = config.muteMode == mode,
                        onClick = { onMuteMode(mode) },
                        label = { Text(stringResource(muteLabelRes(mode))) }
                    )
                }
            }

            HorizontalDivider(color = tg.divider)

            // Sound preset row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = tg.accent, modifier = Modifier.size(16.dp))
                Text(
                    text = stringResource(R.string.notify_sound_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = tg.textSecondary
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SoundPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = config.sound == preset,
                        onClick = { onSound(preset) },
                        label = { Text(stringResource(soundLabelRes(preset))) }
                    )
                }
            }

            // Vibration preset row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.Vibration, contentDescription = null, tint = tg.accent, modifier = Modifier.size(16.dp))
                Text(
                    text = stringResource(R.string.notify_vibration_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = tg.textSecondary
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VibrationPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = config.vibration == preset,
                        onClick = { onVibration(preset) },
                        label = { Text(stringResource(vibrationLabelRes(preset))) }
                    )
                }
            }

            // Badge color swatches + dot toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BadgeColor.entries.forEach { colorOption ->
                        val selected = config.badgeColor == colorOption
                        val swatchColor = Color(colorOption.argb)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (selected) 2.5.dp else 0.dp,
                                    color = if (selected) tg.textPrimary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { onBadgeColor(colorOption) }
                                .testTag("notify_color_${category.channelSuffix}_${colorOption.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = colorOption.name,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.width(4.dp))
                Switch(
                    checked = config.showBadgeDot,
                    onCheckedChange = onShowDot
                )
            }
        }
    }
}

private fun categoryIcon(category: NotifyCategory): ImageVector = when (category) {
    NotifyCategory.PRIVATE_DM -> Icons.Filled.Mail
    NotifyCategory.GROUP_CHAT -> Icons.Filled.Groups
    NotifyCategory.NEW_TAG -> Icons.Filled.AlternateEmail
    NotifyCategory.CONFERENCE_CALL -> Icons.Filled.Call
    NotifyCategory.QUIZ_REMINDER -> Icons.Filled.Quiz
}

private fun categoryLabelRes(category: NotifyCategory): Int = when (category) {
    NotifyCategory.PRIVATE_DM -> R.string.notify_cat_dm
    NotifyCategory.GROUP_CHAT -> R.string.notify_cat_group
    NotifyCategory.NEW_TAG -> R.string.notify_cat_tag
    NotifyCategory.CONFERENCE_CALL -> R.string.notify_cat_call
    NotifyCategory.QUIZ_REMINDER -> R.string.notify_cat_quiz
}

private fun muteLabelRes(mode: MuteMode): Int = when (mode) {
    MuteMode.ACTIVE -> R.string.notify_mute_active
    MuteMode.MUTE_1H -> R.string.notify_mute_1h
    MuteMode.MUTE_8H -> R.string.notify_mute_8h
    MuteMode.MUTE_FOREVER -> R.string.notify_mute_forever
}

private fun soundLabelRes(preset: SoundPreset): Int = when (preset) {
    SoundPreset.DEFAULT -> R.string.notify_sound_default
    SoundPreset.SOFT_PING -> R.string.notify_sound_soft
    SoundPreset.URGENT_RING -> R.string.notify_sound_urgent
    SoundPreset.SILENT -> R.string.notify_sound_silent
}

private fun vibrationLabelRes(preset: VibrationPreset): Int = when (preset) {
    VibrationPreset.OFF -> R.string.notify_vib_off
    VibrationPreset.SHORT -> R.string.notify_vib_short
    VibrationPreset.DOUBLE -> R.string.notify_vib_double
    VibrationPreset.LONG -> R.string.notify_vib_long
    VibrationPreset.PULSE -> R.string.notify_vib_pulse
}
