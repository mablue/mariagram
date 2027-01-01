package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CollectiveIntelligence
import com.example.data.CollectiveSnapshot
import com.example.data.CollectiveVerdict
import com.example.data.MessageEntity
import com.example.data.ProfileEntity
import com.example.data.ReporterCredibilitySummary
import com.example.data.ReporterTier
import com.example.data.TargetConsensusSummary
import com.example.nostr.Bech32
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgAmberConnecting
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectiveSafetySheet(
    quarantinedMessages: List<MessageEntity>,
    collectiveSnapshot: CollectiveSnapshot,
    allProfiles: Map<String, ProfileEntity>,
    filterDialogKey: String? = null,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
    onRestoreMessage: (eventId: String, alsoTrustSender: Boolean) -> Unit,
    onDeleteQuarantined: (eventId: String) -> Unit,
    onVoteReport: (targetKey: String, voteType: String, reason: String) -> Unit,
    onVoteReporter: (reporterPubkey: String, voteType: String, reason: String) -> Unit
) {
    val tg = LocalTelegramColors.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var onlyCurrentChat by remember(filterDialogKey) { mutableStateOf(filterDialogKey != null) }

    val displayedQuarantined = remember(quarantinedMessages, onlyCurrentChat, filterDialogKey) {
        if (onlyCurrentChat && filterDialogKey != null) {
            quarantinedMessages.filter { it.dialogKey == filterDialogKey }
        } else {
            quarantinedMessages
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tg.groupedBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(max = 680.dp)
        ) {
            Surface(color = tg.windowBg, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(TgOnlineGreen.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = TgOnlineGreen)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.collective_safety_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = tg.textPrimary
                            )
                            Text(
                                text = stringResource(R.string.collective_safety_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = tg.textSecondary
                            )
                        }
                    }
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = tg.cardBg,
                contentColor = tg.accent
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            stringResource(R.string.tab_quarantine, displayedQuarantined.size),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            stringResource(R.string.tab_collective_shield, collectiveSnapshot.rankedTargets.size),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = {
                        Text(
                            stringResource(R.string.tab_reporter_audit, collectiveSnapshot.rankedReporters.size),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }

            when (selectedTab) {
                0 -> {
                    Column(modifier = Modifier.fillMaxWidth().weight(1f, fill = false)) {
                        if (filterDialogKey != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = onlyCurrentChat,
                                    onClick = { onlyCurrentChat = true },
                                    label = { Text(stringResource(R.string.filter_this_chat), maxLines = 1, softWrap = false) }
                                )
                                FilterChip(
                                    selected = !onlyCurrentChat,
                                    onClick = { onlyCurrentChat = false },
                                    label = { Text(stringResource(R.string.filter_all_chats), maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                        if (displayedQuarantined.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.quarantine_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tg.textSecondary
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                                contentPadding = PaddingValues(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(displayedQuarantined, key = { it.eventId }) { msg ->
                                    val senderProf = allProfiles[msg.senderPubkey]
                                    val senderLabel = senderProf?.name?.takeIf { it.isNotBlank() }
                                        ?: Bech32.shortNpub(msg.senderPubkey)
                                    QuarantinedMessageCard(
                                        message = msg,
                                        senderLabel = senderLabel,
                                        onRestore = { trust -> onRestoreMessage(msg.eventId, trust) },
                                        onDelete = { onDeleteQuarantined(msg.eventId) }
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (collectiveSnapshot.rankedTargets.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.collective_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tg.textSecondary
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(collectiveSnapshot.rankedTargets, key = { it.targetKey }) { target ->
                                CollectiveTargetCard(
                                    target = target,
                                    onConfirm = {
                                        onVoteReport(
                                            target.targetKey,
                                            CollectiveIntelligence.VOTE_CONFIRM_REPORT,
                                            target.topReason
                                        )
                                    },
                                    onDispute = {
                                        onVoteReport(
                                            target.targetKey,
                                            CollectiveIntelligence.VOTE_DISPUTE_REPORT,
                                            "Verified safe by community peer"
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
                else -> {
                    if (collectiveSnapshot.rankedReporters.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.reporters_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tg.textSecondary
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(collectiveSnapshot.rankedReporters, key = { it.pubkey }) { reporter ->
                                val prof = allProfiles[reporter.pubkey]
                                val label = prof?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(reporter.pubkey)
                                ReporterAuditCard(
                                    reporter = reporter,
                                    displayName = label,
                                    onTrust = {
                                        onVoteReporter(
                                            reporter.pubkey,
                                            CollectiveIntelligence.VOTE_TRUST_REPORTER,
                                            "Accurate community reports"
                                        )
                                    },
                                    onFlagAbusive = {
                                        onVoteReporter(
                                            reporter.pubkey,
                                            CollectiveIntelligence.VOTE_FLAG_ABUSIVE,
                                            "Suspected false / sabotage reporting"
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuarantinedMessageCard(
    message: MessageEntity,
    senderLabel: String,
    onRestore: (alsoTrustSender: Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val tg = LocalTelegramColors.current
    val timeText = remember(message.dateSec) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(message.dateSec * 1000L))
    }
    Surface(
        color = tg.cardBg,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quarantined_card_${message.eventId}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(senderLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tg.textPrimary)
                    Text("$timeText • ${message.spamDetectedBy.ifBlank { "SHIELD" }}", style = MaterialTheme.typography.labelSmall, color = tg.textSecondary)
                }
                Surface(color = TgRoseError.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "Risk ${message.spamScore.coerceAtLeast(1)}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TgRoseError,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            if (message.spamReason.isNotBlank()) {
                Text(
                    text = message.spamReason,
                    style = MaterialTheme.typography.labelMedium,
                    color = TgAmberConnecting,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Surface(color = tg.composerFieldBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = message.text.ifBlank { "[Media / Attachment]" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = tg.textPrimary,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Text(
                text = stringResource(R.string.quarantine_action_hint),
                style = MaterialTheme.typography.labelSmall,
                color = tg.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onRestore(false) },
                    colors = ButtonDefaults.buttonColors(containerColor = TgOnlineGreen, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("restore_quarantined_${message.eventId}")
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.btn_not_spam_restore),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { onRestore(true) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("trust_quarantined_${message.eventId}")
                ) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp), tint = TgBlue)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.btn_restore_trust),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TgBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TgRoseError),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("delete_quarantined_${message.eventId}")
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.btn_delete),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CollectiveTargetCard(
    target: TargetConsensusSummary,
    onConfirm: () -> Unit,
    onDispute: () -> Unit
) {
    val tg = LocalTelegramColors.current
    val (verdictLabel, verdictColor) = when (target.verdict) {
        CollectiveVerdict.COLLECTIVE_QUARANTINE -> "QUARANTINE" to TgRoseError
        CollectiveVerdict.ADVISORY -> "ADVISORY" to TgAmberConnecting
        CollectiveVerdict.SAFE -> "SAFE" to TgOnlineGreen
    }
    Surface(color = tg.cardBg, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Security, contentDescription = null, tint = verdictColor, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(target.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tg.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${target.targetType} • ${target.reportCount} reports • +${target.confirmCount} / -${target.disputeCount}", style = MaterialTheme.typography.labelSmall, color = tg.textSecondary)
                }
                Surface(color = verdictColor.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                    Text(verdictLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = verdictColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }
            Text("Reason: ${target.topReason}", style = MaterialTheme.typography.bodySmall, color = tg.textPrimary)
            if (target.brigadeWarning) {
                Surface(color = TgAmberConnecting.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = TgAmberConnecting, modifier = Modifier.size(15.dp))
                        Text(stringResource(R.string.brigade_warning), style = MaterialTheme.typography.labelSmall, color = TgAmberConnecting)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onConfirm,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TgRoseError),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.ThumbDown, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.btn_confirm_report), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onDispute,
                    colors = ButtonDefaults.buttonColors(containerColor = TgOnlineGreen, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.btn_dispute_safe), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ReporterAuditCard(
    reporter: ReporterCredibilitySummary,
    displayName: String,
    onTrust: () -> Unit,
    onFlagAbusive: () -> Unit
) {
    val tg = LocalTelegramColors.current
    val (tierLabel, tierColor) = when (reporter.tier) {
        ReporterTier.TRUSTED_SENTINEL -> "Trusted Sentinel" to TgOnlineGreen
        ReporterTier.NEUTRAL -> "Neutral Peer" to TgBlue
        ReporterTier.DISPUTED -> "Disputed" to TgAmberConnecting
        ReporterTier.ABUSIVE_REPORTER -> "Abusive Reporter" to TgRoseError
    }
    Surface(color = tg.cardBg, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Gavel, contentDescription = null, tint = tierColor, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tg.textPrimary)
                    Text(
                        "Reports: ${reporter.totalReports} • Confirmed: ${reporter.confirmedCount} • Disputed: ${reporter.disputedCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tg.textSecondary
                    )
                }
                Surface(color = tierColor.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                    Text(tierLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = tierColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LinearProgressIndicator(
                    progress = { (reporter.score / 100f).coerceIn(0f, 1f) },
                    color = tierColor,
                    trackColor = tg.divider,
                    modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                )
                Text("${reporter.score}/100", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = tierColor)
            }
            if (reporter.isBrigading) {
                Text(
                    text = "Burst reporting anomaly detected (>3 reports in 15m)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TgRoseError
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onTrust,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp), tint = TgOnlineGreen)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.btn_trust_reporter), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onFlagAbusive,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TgRoseError),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.btn_flag_abusive), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
