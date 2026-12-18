package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.NostrRepository
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgAmberConnecting
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBlueDeep
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError

@Composable
fun NsecBackupVaultDialog(
    nsec: String,
    npub: String,
    username: String?,
    displayName: String?,
    isOnboarding: Boolean,
    initiallyBackedUp: Boolean,
    onBackupCompleted: () -> Unit,
    onDismiss: () -> Unit,
    onNotice: (String) -> Unit = {}
) {
    val tg = LocalTelegramColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var revealKey by remember { mutableStateOf(false) }
    var didCopy by remember { mutableStateOf(false) }
    var didSaveFile by remember { mutableStateOf(false) }
    var didShare by remember { mutableStateOf(false) }
    var riskAccepted by remember { mutableStateOf(false) }
    val hasCompletedAnyBackup = initiallyBackedUp || didCopy || didSaveFile || didShare

    val recoveryText = remember(nsec, npub, username, displayName) {
        NostrRepository.buildRecoveryBackupText(
            nsec = nsec,
            npub = npub,
            username = username,
            displayName = displayName
        )
    }

    val cleanHandle = remember(username) {
        NostrRepository.normalizeUsername(username).takeIf { NostrRepository.isValidUsername(it) }
    }

    val createFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            val written = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(recoveryText.toByteArray(Charsets.UTF_8))
                }
                true
            }.getOrDefault(false)
            if (written) {
                didSaveFile = true
                onBackupCompleted()
                onNotice("Recovery key saved to file")
            } else {
                onNotice("Could not write recovery file")
            }
        }
    }

    Dialog(
        onDismissRequest = {
            if (!isOnboarding) onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isOnboarding,
            dismissOnClickOutside = !isOnboarding
        )
    ) {
        Surface(
            color = tg.cardBg,
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 8.dp,
            border = BorderStroke(1.dp, if (hasCompletedAnyBackup) TgOnlineGreen.copy(alpha = 0.45f) else TgRoseError.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .testTag("nsec_backup_vault_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Serious Warning Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                if (hasCompletedAnyBackup) {
                                    listOf(Color(0xFF1B5E20), Color(0xFF00897B))
                                } else {
                                    listOf(Color(0xFFB71C1C), Color(0xFFD84315))
                                }
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (hasCompletedAnyBackup) Icons.Filled.Shield else Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.nsec_vault_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (hasCompletedAnyBackup) {
                                    "Backup recorded — keep it offline & private"
                                } else {
                                    "NO SERVER RECOVERY • SAVE IN MULTIPLE WAYS"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }

                // Detailed Critical Warning Text
                Surface(
                    color = TgRoseError.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, TgRoseError.copy(alpha = 0.30f))
                ) {
                    Text(
                        text = stringResource(R.string.nsec_vault_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = tg.textPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                // Account Identity Summary
                Surface(
                    color = tg.composerFieldBg,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = displayName?.takeIf { it.isNotBlank() } ?: "Mariagram Identity",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tg.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (cleanHandle != null) {
                                Surface(
                                    color = TgBlue.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "@$cleanHandle",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tg.accent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "npub: $npub",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = tg.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Secret nsec Key Display Card
                Surface(
                    color = tg.windowBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, tg.divider)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            tint = TgAmberConnecting,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SECRET KEY (nsec)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TgAmberConnecting,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (revealKey) nsec else "${nsec.take(10)}••••••••••••••••••••••••••••••••••••${nsec.takeLast(6)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = tg.textPrimary,
                                modifier = Modifier.testTag("nsec_vault_key_text")
                            )
                        }
                        IconButton(
                            onClick = { revealKey = !revealKey },
                            modifier = Modifier.testTag("nsec_vault_reveal_button")
                        ) {
                            Icon(
                                imageVector = if (revealKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (revealKey) "Hide nsec" else "Reveal nsec",
                                tint = tg.accent
                            )
                        }
                    }
                }

                // All 3 Multi-Method Backup Actions
                Text(
                    text = "CHOOSE AT LEAST ONE BACKUP METHOD",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tg.textSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BackupMethodTile(
                        icon = Icons.Filled.ContentCopy,
                        label = stringResource(R.string.nsec_vault_copy),
                        completed = didCopy,
                        accentColor = TgBlue,
                        onClick = {
                            clipboard.setText(AnnotatedString(nsec))
                            didCopy = true
                            onBackupCompleted()
                            onNotice("nsec copied — paste it into a password manager")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nsec_vault_copy_button")
                    )
                    BackupMethodTile(
                        icon = Icons.Filled.Download,
                        label = stringResource(R.string.nsec_vault_save_file),
                        completed = didSaveFile,
                        accentColor = Color(0xFF00897B),
                        onClick = {
                            val suffix = cleanHandle ?: npub.take(12)
                            createFileLauncher.launch("mariagram-recovery-$suffix.txt")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nsec_vault_save_file_button")
                    )
                    BackupMethodTile(
                        icon = Icons.Filled.Share,
                        label = stringResource(R.string.nsec_vault_share),
                        completed = didShare,
                        accentColor = Color(0xFF7C4DFF),
                        onClick = {
                            shareRecoveryTextSafely(context, recoveryText)
                            didShare = true
                            onBackupCompleted()
                            onNotice("Save the shared recovery block to a private vault")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nsec_vault_share_button")
                    )
                }

                if (isOnboarding) {
                    if (!hasCompletedAnyBackup) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { riskAccepted = !riskAccepted }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = riskAccepted,
                                onCheckedChange = { riskAccepted = it },
                                modifier = Modifier.testTag("nsec_vault_ack_checkbox")
                            )
                            Text(
                                text = stringResource(R.string.nsec_vault_ack_checkbox),
                                style = MaterialTheme.typography.bodySmall,
                                color = tg.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        enabled = hasCompletedAnyBackup || riskAccepted,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasCompletedAnyBackup) TgOnlineGreen else TgBlueDeep,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("nsec_vault_continue_button")
                    ) {
                        Text(
                            text = if (hasCompletedAnyBackup) {
                                stringResource(R.string.nsec_vault_continue_verified)
                            } else {
                                stringResource(R.string.nsec_vault_continue_ack)
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("nsec_vault_close_button")
                        ) {
                            Text(stringResource(R.string.action_close))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupMethodTile(
    icon: ImageVector,
    label: String,
    completed: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tg = LocalTelegramColors.current
    val tint = if (completed) TgOnlineGreen else accentColor
    Surface(
        onClick = onClick,
        color = tint.copy(alpha = if (completed) 0.16f else 0.11f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = if (completed) 0.65f else 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (completed) Icons.Filled.CheckCircle else icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (completed) TgOnlineGreen else tg.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal fun shareRecoveryTextSafely(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Mariagram Secret Recovery Key (nsec)")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    var c: Context? = context
    while (c is ContextWrapper && c !is Activity) {
        c = c.baseContext
    }
    val activity = c as? Activity
    val chooser = Intent.createChooser(intent, "Save / Share Secret Key (nsec)").apply {
        if (activity == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        (activity ?: context).startActivity(chooser)
    }
}
