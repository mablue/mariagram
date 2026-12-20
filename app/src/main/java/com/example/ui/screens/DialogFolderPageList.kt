package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChatFolderConfig
import com.example.data.CollectiveSnapshot
import com.example.data.CollectiveVerdict
import com.example.data.DialogItem
import com.example.data.MessageEntity
import com.example.ui.components.NostrAvatar
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DialogFolderPageList(
    folder: ChatFolderConfig?,
    folderDialogs: List<DialogItem>,
    archivedDialogs: List<DialogItem>,
    showArchivedView: Boolean,
    searchQuery: String,
    showShieldBanner: Boolean,
    messageRequests: List<DialogItem>,
    blockedSpamDialogs: List<DialogItem>,
    blockedSpamCount: Int,
    quarantinedMessages: List<MessageEntity>,
    collectiveSnapshot: CollectiveSnapshot,
    hasCollectiveQuarantine: Boolean,
    onOpenShieldSheet: () -> Unit,
    onOpenCollectiveSafety: () -> Unit,
    onOpenArchivedView: () -> Unit,
    onOpenDialog: (String) -> Unit,
    onActionTarget: (DialogItem) -> Unit,
    onStartNewChat: () -> Unit,
    onOpenSavedMessages: () -> Unit,
    onCreateGroup: () -> Unit,
    onDiscoverPublicGroups: () -> Unit,
    onEditCurrentFolder: () -> Unit
) {
    val tg = LocalTelegramColors.current

    Column(modifier = Modifier.fillMaxSize()) {
        if (showShieldBanner) {
            val onlyCollectiveOrQuarantine = messageRequests.isEmpty() && blockedSpamDialogs.isEmpty() && blockedSpamCount == 0
            Surface(
                onClick = {
                    if (onlyCollectiveOrQuarantine) onOpenCollectiveSafety() else onOpenShieldSheet()
                },
                color = tg.cardBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("spam_requests_banner")
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(TgOnlineGreen.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = "Anti-Spam Shield",
                                tint = TgOnlineGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            val titleText = buildString {
                                if (messageRequests.isNotEmpty()) {
                                    append("${messageRequests.size} Message Request")
                                    if (messageRequests.size > 1) append("s")
                                }
                                if (blockedSpamCount > 0) {
                                    if (isNotEmpty()) append(" • ")
                                    append("$blockedSpamCount Spam Blocked")
                                }
                                if (quarantinedMessages.isNotEmpty()) {
                                    if (isNotEmpty()) append(" • ")
                                    append("${quarantinedMessages.size} Quarantined")
                                }
                                if (isEmpty() && hasCollectiveQuarantine) {
                                    val qCount = collectiveSnapshot.rankedTargets.count {
                                        it.verdict == CollectiveVerdict.COLLECTIVE_QUARANTINE
                                    }
                                    append("$qCount Collective Quarantine Alert(s)")
                                }
                            }
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tg.textPrimary
                            )
                            Text(
                                text = "Collective Shield • Inspect quarantined spam, restore false positives & audit reporters",
                                style = MaterialTheme.typography.bodySmall,
                                color = tg.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            color = TgBlue.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Inspect",
                                color = TgBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = tg.divider, thickness = 0.7.dp)
                }
            }
        }

        if (folderDialogs.isEmpty() && archivedDialogs.isEmpty()) {
            val isCustomEmptyFolder = folder != null && !folder.isAllChats && !showArchivedView && searchQuery.isBlank()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp, vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = tg.accent.copy(alpha = 0.14f),
                        shape = CircleShape,
                        modifier = Modifier.size(76.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isCustomEmptyFolder) Icons.Filled.Tune else Icons.AutoMirrored.Filled.Chat,
                                contentDescription = null,
                                tint = tg.accent,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isCustomEmptyFolder) {
                            "No chats in \"${folder?.title}\""
                        } else {
                            stringResource(R.string.chats_empty_title)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = tg.textPrimary
                    )
                    Text(
                        text = if (isCustomEmptyFolder) {
                            "Adjust which chat types or specific conversations belong to this tab."
                        } else {
                            stringResource(R.string.chats_empty_subtitle)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = tg.textSecondary
                    )
                    if (isCustomEmptyFolder) {
                        Button(
                            onClick = onEditCurrentFolder,
                            colors = ButtonDefaults.buttonColors(containerColor = TgBlue, contentColor = Color.White)
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Folder Rules")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onStartNewChat,
                                colors = ButtonDefaults.buttonColors(containerColor = TgBlue, contentColor = Color.White)
                            ) {
                                Text(stringResource(R.string.new_chat))
                            }
                            OutlinedButton(onClick = onOpenSavedMessages) {
                                Text("Saved")
                            }
                            OutlinedButton(onClick = onCreateGroup) {
                                Text("Group")
                            }
                        }
                        OutlinedButton(onClick = onDiscoverPublicGroups) {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Browse public groups & channels")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 112.dp)
            ) {
                if (!showArchivedView && archivedDialogs.isNotEmpty() && searchQuery.isBlank()) {
                    item(key = "archived_banner") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenArchivedView)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(tg.unreadBadgeMuted.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Archive, contentDescription = null, tint = Color.White)
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.archived_chats),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tg.textPrimary
                                )
                                Text(
                                    text = archivedDialogs.joinToString(", ") { it.title },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tg.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                color = tg.unreadBadgeMuted,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = archivedDialogs.size.toString(),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 84.dp))
                    }
                }

                items(folderDialogs, key = { it.dialogKey }) { item ->
                    val rowBg = if (item.isPinned) tg.pinnedBg else tg.windowBg
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .combinedClickable(
                                onClick = { onOpenDialog(item.dialogKey) },
                                onLongClick = { onActionTarget(item) }
                            )
                            .testTag("dialog_row_${item.dialogKey}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NostrAvatar(
                                title = item.title,
                                imageUrl = item.avatarUrl,
                                isGroup = item.isGroup,
                                isChannel = item.isChannel,
                                seed = item.pubkeyOrGroupId,
                                avatarJson = item.avatarJson,
                                size = 54.dp,
                                isSavedMessages = item.isSavedMessages,
                                allowExternalPhoto = item.isTrusted
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (item.isSecretChat) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = "Secret Chat",
                                            tint = TgOnlineGreen,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (item.isSecretChat) TgOnlineGreen else tg.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (item.isMuted) {
                                        Spacer(Modifier.width(5.dp))
                                        Icon(
                                            imageVector = Icons.Filled.NotificationsOff,
                                            contentDescription = "Muted",
                                            tint = tg.textSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    if (item.lastOutgoing && item.lastDateSec > 0L) {
                                        Icon(
                                            imageVector = Icons.Filled.DoneAll,
                                            contentDescription = "Sent",
                                            tint = tg.checkmarkTint,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    if (item.lastDateSec > 0L) {
                                        Text(
                                            text = formatTelegramListTime(item.lastDateSec),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.unreadCount > 0 && !item.isMuted) tg.accent else tg.textSecondary
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val previewText = remember(item.draftText, item.hasMedia, item.lastText, item.lastOutgoing) {
                                        buildAnnotatedString {
                                            if (item.draftText.isNotBlank()) {
                                                withStyle(SpanStyle(color = TgRoseError, fontWeight = FontWeight.Medium)) {
                                                    append("Draft: ")
                                                }
                                                append(item.draftText)
                                            } else {
                                                if (item.lastOutgoing) {
                                                    withStyle(SpanStyle(color = tg.textPrimary.copy(alpha = 0.78f))) {
                                                        append("You: ")
                                                    }
                                                }
                                                val msgBody = when {
                                                    item.hasMedia && item.lastText.isBlank() -> "Photo / Attachment"
                                                    item.hasMedia -> "Attachment: ${item.lastText}"
                                                    else -> item.lastText
                                                }
                                                append(msgBody)
                                            }
                                        }
                                    }
                                    Text(
                                        text = previewText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tg.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (item.unreadCount > 0) {
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            color = if (item.isMuted) tg.unreadBadgeMuted else tg.unreadBadgeActive,
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = item.unreadCount.toString(),
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else if (item.isPinned) {
                                        Spacer(Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Filled.PushPin,
                                            contentDescription = "Pinned",
                                            tint = tg.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(
                            color = tg.divider,
                            thickness = 0.7.dp,
                            modifier = Modifier.padding(start = 80.dp)
                        )
                    }
                }
            }
        }
    }
}
