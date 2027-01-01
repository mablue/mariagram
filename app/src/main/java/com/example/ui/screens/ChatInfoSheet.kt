package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalConfiguration
import com.example.aura.AuraBelt
import com.example.aura.AuraBeltPill
import com.example.aura.AuraStore
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.avatar.AvatarConfig
import com.example.avatar.FunnyAvatarCanvas
import com.example.data.GroupEntity
import com.example.data.GroupMemberEntity
import com.example.data.GroupRoles
import com.example.data.MediaEntity
import com.example.data.MessageEntity
import com.example.data.NostrRepository
import com.example.data.ProfileEntity
import com.example.data.SecretChatSecurity
import com.example.nostr.Bech32
import com.example.ui.components.NostrAvatar
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportRequest
import com.example.ui.components.TagPillRow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBlueDeep
import com.example.ui.theme.TgRoseError
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInfoSheet(
    title: String,
    subtitle: String,
    avatarUrl: String?,
    seed: String,
    selfPubkey: String,
    isGroup: Boolean,
    isSavedMessages: Boolean,
    isMuted: Boolean,
    isSecretChat: Boolean,
    screenshotProtected: Boolean,
    autoDeleteSec: Long,
    peerProfile: ProfileEntity?,
    peerPubkey: String?,
    group: GroupEntity?,
    groupMembers: List<String>,
    groupMemberEntities: List<GroupMemberEntity>,
    allProfiles: Map<String, ProfileEntity>,
    messages: List<MessageEntity>,
    mediaMap: Map<String, MediaEntity>,
    hideReportedDefault: Boolean,
    allowExternalPhoto: Boolean = false,
    onDismiss: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSecretMode: () -> Unit,
    onSetScreenshotProtected: (Boolean) -> Unit,
    onSetAutoDelete: (Long) -> Unit,
    onNukeChat: () -> Unit,
    onOpenGroupGovernance: () -> Unit,
    onOpenSearch: () -> Unit,
    onToggleContact: (String) -> Unit,
    onToggleLike: () -> Unit = {},
    onLeaveGroup: () -> Unit = {},
    onDeleteGroup: () -> Unit = {},
    onCopyAddress: (String) -> Unit,
    onReportTarget: (String, String, String, String, String, Boolean) -> Unit
) {
    val tg = LocalTelegramColors.current
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var confirmNuke by remember { mutableStateOf(false) }
    var reportRequest by remember { mutableStateOf<ReportRequest?>(null) }

    val roleByPubkey = remember(groupMemberEntities) {
        groupMemberEntities.associate { it.pubkey to it.role }
    }

    val chatMedia = remember(messages, mediaMap) {
        messages.mapNotNull { it.mediaId?.let { id -> mediaMap[id] } }.distinctBy { it.mediaId }
    }
    val imageMedia = remember(chatMedia) {
        chatMedia.filter { it.mime?.startsWith("image/") == true }
    }
    val fileMedia = remember(chatMedia) {
        chatMedia.filter { it.mime?.startsWith("image/") != true }
    }

    val peerHandle = remember(isGroup, isSavedMessages, peerProfile?.username, group?.username, group?.isPrivate) {
        when {
            isGroup && group != null && !group.isPrivate ->
                group.username?.takeIf { NostrRepository.isValidUsername(it) }?.let { "@$it" }
            !isGroup && !isSavedMessages ->
                peerProfile?.username?.takeIf { NostrRepository.isValidUsername(it) }?.let { "@$it" }
            else -> null
        }
    }
    val npubAddress = remember(isGroup, group, peerPubkey) {
        if (isGroup) {
            "${group?.relay?.removePrefix("wss://")}'${group?.groupId}"
        } else {
            peerPubkey?.let { Bech32.npub(it) ?: it }.orEmpty()
        }
    }
    val identifier = remember(peerHandle, npubAddress) {
        peerHandle ?: npubAddress
    }

    val tabs = remember(isGroup, groupMembers.size, imageMedia.size, fileMedia.size) {
        if (isGroup) listOf("Members (${groupMembers.size})", "Media (${imageMedia.size})", "Files (${fileMedia.size})")
        else listOf("Media (${imageMedia.size})", "Files (${fileMedia.size})")
    }

    val mediaTabIndex = if (isGroup) 1 else 0
    val filesTabIndex = if (isGroup) 2 else 1
    val imageRows = remember(imageMedia) { imageMedia.chunked(3) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tg.groupedBg
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            // Header Profile Block
            item(key = "info_header") {
            Surface(color = tg.windowBg, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!isGroup && !isSavedMessages) {
                        val avatarCfg = remember(peerProfile?.avatarJson, seed) {
                            AvatarConfig.fromJsonString(peerProfile?.avatarJson) ?: AvatarConfig.fromSeed(seed)
                        }
                        Box(
                            modifier = Modifier
                                .size(width = 92.dp, height = 108.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Brush.verticalGradient(listOf(TgBlueDeep, TgBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            FunnyAvatarCanvas(
                                config = avatarCfg,
                                headOnly = false,
                                modifier = Modifier.size(width = 92.dp, height = 108.dp)
                            )
                        }
                    } else {
                        NostrAvatar(
                            title = title,
                            imageUrl = avatarUrl,
                            isGroup = isGroup,
                            isChannel = group?.isChannel == true,
                            seed = seed,
                            avatarJson = peerProfile?.avatarJson,
                            size = 76.dp,
                            isSavedMessages = isSavedMessages,
                            allowExternalPhoto = allowExternalPhoto
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = tg.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isGroup && !isSavedMessages && seed.length == 64) {
                        val auraSnapshots by AuraStore.snapshots.collectAsState()
                        val peerAura = auraSnapshots[seed]
                        val langCode = LocalConfiguration.current.locales.get(0)?.language ?: "en"
                        if (peerAura != null && peerAura.belt != AuraBelt.NONE) {
                            Spacer(Modifier.height(6.dp))
                            AuraBeltPill(
                                belt = peerAura.belt,
                                totalXp = peerAura.totalXp,
                                appLanguage = langCode
                            )
                        }
                    }
                    if (peerHandle != null) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            color = TgBlue.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onCopyAddress(peerHandle) }
                        ) {
                            Text(
                                text = peerHandle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tg.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tg.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(14.dp))

                    // Telegram Quick Action Tiles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InfoQuickTile(
                            icon = if (isMuted) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                            label = if (isMuted) "Unmute" else "Mute",
                            onClick = onToggleMute,
                            modifier = Modifier.weight(1f)
                        )
                        InfoQuickTile(
                            icon = Icons.Filled.Search,
                            label = "Search",
                            onClick = {
                                onDismiss()
                                onOpenSearch()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        InfoQuickTile(
                            icon = Icons.Filled.Share,
                            label = "Share",
                            onClick = {
                                if (identifier.isNotEmpty()) {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, identifier)
                                    }
                                    var c: android.content.Context? = context
                                    while (c is android.content.ContextWrapper && c !is android.app.Activity) {
                                        c = c.baseContext
                                    }
                                    val activity = c as? android.app.Activity
                                    val chooser = Intent.createChooser(intent, "Share Nostr address").apply {
                                        if (activity == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    runCatching {
                                        (activity ?: context).startActivity(chooser)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (!isSavedMessages) {
                            val liked = if (isGroup) group?.isLikedByMe == true else peerProfile?.isLikedByMe == true
                            val likeCnt = if (isGroup) (group?.likeCount ?: 0) else (peerProfile?.likeCount ?: 0)
                            InfoQuickTile(
                                icon = if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                label = if (likeCnt > 0) "❤️ $likeCnt" else "Like",
                                onClick = onToggleLike,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (!isGroup && !isSavedMessages && peerPubkey != null) {
                            val isContact = peerProfile?.isContact == true
                            InfoQuickTile(
                                icon = if (isContact) Icons.Filled.PersonRemove else Icons.Filled.PersonAdd,
                                label = if (isContact) "Remove" else "Add",
                                onClick = { onToggleContact(peerPubkey) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            }

            item(key = "info_spacer_controls") {
                Spacer(Modifier.height(8.dp))
            }

            // Security, Governance, & Self-Destruct Controls
            item(key = "info_controls") {
            Surface(color = tg.cardBg, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                    if (peerHandle != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCopyAddress(peerHandle) }
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = peerHandle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tg.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Mariagram Unique @username (tap to copy)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tg.textSecondary
                                )
                            }
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy username", tint = tg.accent, modifier = Modifier.size(18.dp))
                        }
                        HorizontalDivider(color = tg.divider, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (npubAddress.isNotEmpty()) onCopyAddress(npubAddress)
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = npubAddress.ifEmpty { "Unknown" },
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = tg.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    isGroup -> "NIP-29 Group Address (tap to copy)"
                                    peerHandle != null -> "Nostr Public Key fallback (tap to copy)"
                                    else -> "Nostr Public Key (tap to copy)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = tg.textSecondary
                            )
                        }
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", tint = tg.accent, modifier = Modifier.size(18.dp))
                    }

                    val bio = if (isGroup) group?.about else peerProfile?.about
                    if (!bio.isNullOrBlank()) {
                        HorizontalDivider(color = tg.divider, modifier = Modifier.padding(vertical = 8.dp))
                        Text(text = bio, style = MaterialTheme.typography.bodyMedium, color = tg.textPrimary)
                        Text(text = "Bio", style = MaterialTheme.typography.labelSmall, color = tg.textSecondary)
                    }
                    val tags = remember(isGroup, group?.tags, peerProfile?.tags) {
                        NostrRepository.parseTagsInput(if (isGroup) group?.tags.orEmpty() else peerProfile?.tags.orEmpty())
                    }
                    if (tags.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        TagPillRow(tags = tags)
                    }

                    if (isGroup && group != null) {
                        HorizontalDivider(color = tg.divider, modifier = Modifier.padding(vertical = 8.dp))
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenGroupGovernance()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TgBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("chat_info_manage_roles_button")
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Manage Roles, Permissions & Anti-Spam",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else if (!isSavedMessages && peerPubkey != null) {
                        HorizontalDivider(color = tg.divider, modifier = Modifier.padding(vertical = 8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.EnhancedEncryption, contentDescription = null, tint = tg.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Secret Chat Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = tg.textPrimary)
                                val fp = SecretChatSecurity.fingerprintEmojis(selfPubkey, peerPubkey)
                                Text("Visual Key: $fp", style = MaterialTheme.typography.labelSmall, color = tg.textSecondary)
                            }
                            Switch(
                                checked = isSecretChat,
                                onCheckedChange = { onToggleSecretMode() },
                                colors = SwitchDefaults.colors(checkedTrackColor = tg.accent)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.Screenshot, contentDescription = null, tint = tg.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Block Screenshots (FLAG_SECURE)", style = MaterialTheme.typography.bodyMedium, color = tg.textPrimary)
                            }
                            Switch(
                                checked = screenshotProtected || isSecretChat,
                                onCheckedChange = onSetScreenshotProtected,
                                colors = SwitchDefaults.colors(checkedTrackColor = tg.accent)
                            )
                        }
                    }

                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(vertical = 8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = tg.accent, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Self-Destruct / Auto-Delete Timer",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tg.textPrimary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    val timers = listOf(0L to "Off", 5L to "5s", 15L to "15s", 30L to "30s", 60L to "1m", 3600L to "1h", 86400L to "24h")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        timers.forEach { (sec, label) ->
                            FilterChip(
                                selected = autoDeleteSec == sec,
                                onClick = { onSetAutoDelete(sec) },
                                label = { Text(label, maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { confirmNuke = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TgRoseError),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("chat_info_nuke_button")
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Self-Destruct / Nuke Chat History",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!isSavedMessages) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                reportRequest = if (isGroup && group != null) {
                                    ReportRequest(
                                        targetKey = NostrRepository.groupFlagKey(group.chatKey),
                                        targetType = if (group.isChannel) "CHANNEL" else "GROUP",
                                        displayName = title,
                                        pubkeyOrEventId = group.chatKey
                                    )
                                } else {
                                    val pub = peerPubkey.orEmpty()
                                    ReportRequest(
                                        targetKey = NostrRepository.userFlagKey(pub),
                                        targetType = "USER",
                                        displayName = title,
                                        pubkeyOrEventId = pub
                                    )
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TgRoseError),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("chat_info_report_button")
                        ) {
                            Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    group?.isChannel == true -> "Report Channel"
                                    isGroup -> "Report Group"
                                    else -> "Report User"
                                },
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isGroup && group != null) {
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onLeaveGroup()
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TgRoseError),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("chat_info_leave_group_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (group.isChannel) "Leave Channel" else "Leave Group",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (group.ownerPubkey == selfPubkey) {
                                Spacer(Modifier.height(6.dp))
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onDeleteGroup()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TgRoseError, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("chat_info_delete_group_button")
                                ) {
                                    Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (group.isChannel) "Delete Channel" else "Delete Group",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }

            item(key = "info_spacer_tabs") {
                Spacer(Modifier.height(8.dp))
            }

            // Shared Media / Files / Members Tabs
            item(key = "info_tabs_header") {
                Surface(color = tg.cardBg, modifier = Modifier.fillMaxWidth()) {
                    TabRow(
                        selectedTabIndex = selectedTab.coerceAtMost(tabs.lastIndex),
                        containerColor = tg.cardBg,
                        contentColor = tg.accent
                    ) {
                        tabs.forEachIndexed { index, label ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (selectedTab == index) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            )
                        }
                    }
                }
            }

            when {
                isGroup && selectedTab == 0 -> {
                    items(groupMembers, key = { "member_$it" }) { pub ->
                        val prof = allProfiles[pub]
                        val memberEntity = groupMemberEntities.firstOrNull { it.pubkey == pub }
                        val memberName = prof?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(pub)
                        val role = memberEntity?.role ?: if (group?.ownerPubkey == pub) GroupRoles.OWNER else GroupRoles.MEMBER
                        Surface(color = tg.cardBg, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NostrAvatar(
                                    title = memberName,
                                    imageUrl = prof?.picture,
                                    isGroup = false,
                                    seed = pub,
                                    avatarJson = prof?.avatarJson,
                                    size = 38.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = memberName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tg.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        RoleBadge(role = role)
                                    }
                                    val sub = buildString {
                                        val titleBadge = memberEntity?.customTitle.orEmpty()
                                        if (titleBadge.isNotBlank()) append("$titleBadge • ")
                                        append(prof?.nip05 ?: Bech32.shortNpub(pub))
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tg.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                selectedTab == mediaTabIndex -> {
                    if (imageMedia.isEmpty()) {
                        item(key = "media_empty") {
                            Surface(color = tg.cardBg, modifier = Modifier.fillMaxWidth()) {
                                EmptyTabHint("No shared photos yet")
                            }
                        }
                    } else {
                        items(imageRows, key = { row -> "media_row_${row.first().mediaId}" }) { row ->
                            Surface(color = tg.cardBg, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    row.forEach { media ->
                                        val file = media.localPath?.let { File(it) }?.takeIf { it.exists() }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(86.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(tg.composerFieldBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (file != null) {
                                                AsyncImage(
                                                    model = file,
                                                    contentDescription = media.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.matchParentSize()
                                                )
                                            }
                                        }
                                    }
                                    repeat(3 - row.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
                selectedTab == filesTabIndex -> {
                    if (fileMedia.isEmpty()) {
                        item(key = "files_empty") {
                            Surface(color = tg.cardBg, modifier = Modifier.fillMaxWidth()) {
                                EmptyTabHint("No shared files yet")
                            }
                        }
                    } else {
                        items(fileMedia, key = { "file_${it.mediaId}" }) { media ->
                            Surface(color = tg.cardBg, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.InsertDriveFile,
                                        contentDescription = null,
                                        tint = tg.accent
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = media.name ?: "File",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tg.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${media.size} bytes",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tg.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmNuke) {
        AlertDialog(
            onDismissRequest = { confirmNuke = false },
            title = { Text("Nuke Chat History?") },
            text = { Text("This immediately deletes all messages in this conversation locally and sends a self-destruct signal in Secret DMs.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = TgRoseError, contentColor = Color.White),
                    onClick = {
                        confirmNuke = false
                        onNukeChat()
                        onDismiss()
                    }
                ) {
                    Text("Shred History")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmNuke = false }) { Text(androidx.compose.ui.res.stringResource(com.example.R.string.common_cancel)) }
            }
        )
    }

    reportRequest?.let { req ->
        ReportContentDialog(
            request = req,
            hideReportedDefault = hideReportedDefault,
            onDismiss = { reportRequest = null },
            onSubmitReport = { reason, alsoHide ->
                onReportTarget(req.targetKey, req.targetType, req.displayName, req.pubkeyOrEventId, reason, alsoHide)
                reportRequest = null
            }
        )
    }
}

@Composable
private fun InfoQuickTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tg = LocalTelegramColors.current
    Surface(
        onClick = onClick,
        color = tg.composerFieldBg,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tg.accent, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tg.accent,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyTabHint(text: String) {
    val tg = LocalTelegramColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = tg.textSecondary)
    }
}
