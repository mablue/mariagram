package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.avatar.AvatarConfig
import com.example.avatar.AvatarStudioDialog
import com.example.avatar.FunnyAvatarCanvas
import com.example.data.BotAppEntity
import com.example.data.CollectiveSnapshot
import com.example.data.MessageEntity
import com.example.data.ModerationFlagEntity
import com.example.data.NostrRepository
import com.example.data.ProfileEntity
import com.example.nostr.Bech32
import com.example.nostr.RelayState
import com.example.nostr.RelayStatus
import com.example.ui.components.HiddenAndReportedDialog
import com.example.ui.components.NostrAvatar
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportRequest
import com.example.ui.components.TagPillRow
import com.example.ui.components.TelegramSettingsIcon
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.LocaleHelper
import com.example.ui.theme.TgAmberConnecting
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBlueDeep
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError

@Composable
fun ContactsTab(
    selfPubkey: String,
    contacts: List<ProfileEntity>,
    discoveredProfiles: List<ProfileEntity>,
    moderationFlags: List<ModerationFlagEntity>,
    hideReportedContent: Boolean,
    onOpenDm: (String) -> Unit,
    onOpenSavedMessages: () -> Unit,
    onAddContactByAddress: () -> Unit,
    onToggleContact: (String) -> Unit,
    onHideSearchResult: (String, String, String) -> Unit,
    onReportTarget: (String, String, String, String, String, Boolean) -> Unit,
    onToggleProfileLike: (String) -> Unit = {}
) {
    val tg = LocalTelegramColors.current
    var reportRequest by remember { mutableStateOf<ReportRequest?>(null) }
    val flagMap = remember(moderationFlags) { moderationFlags.associateBy { it.targetKey } }

    val visibleContacts = remember(contacts, flagMap, hideReportedContent) {
        contacts.filter { p ->
            val flag = flagMap[NostrRepository.userFlagKey(p.pubkey)]
            !(hideReportedContent && flag?.isReported == true)
        }
    }
    val visibleDiscovered = remember(discoveredProfiles, flagMap, hideReportedContent) {
        discoveredProfiles.filter { p ->
            val flag = flagMap[NostrRepository.userFlagKey(p.pubkey)]
            !(flag?.isHidden == true || (hideReportedContent && flag?.isReported == true))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(tg.windowBg),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSavedMessages)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NostrAvatar(
                    title = "Saved Messages",
                    imageUrl = null,
                    isGroup = false,
                    seed = selfPubkey,
                    size = 46.dp,
                    isSavedMessages = true
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.saved_messages),
                        style = MaterialTheme.typography.titleMedium,
                        color = tg.textPrimary
                    )
                    Text(
                        text = "Personal encrypted notes & media",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tg.textSecondary
                    )
                }
            }
            HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 76.dp))
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onAddContactByAddress)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(tg.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PersonAdd,
                        contentDescription = null,
                        tint = tg.accent
                    )
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    text = "Invite or Find via npub / NIP-05",
                    style = MaterialTheme.typography.titleMedium,
                    color = tg.accent
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(tg.groupedBg)
            )
        }

        item {
            Text(
                text = "FOLLOW LIST (${visibleContacts.size})",
                style = MaterialTheme.typography.labelMedium,
                color = tg.accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }

        if (visibleContacts.isEmpty()) {
            item {
                Text(
                    text = "No contacts yet. Tap above to resolve an npub or NIP-05 identifier.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tg.textSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        } else {
            items(visibleContacts, key = { "c_${it.pubkey}" }) { profile ->
                val flag = flagMap[NostrRepository.userFlagKey(profile.pubkey)]
                val displayName = profile.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(profile.pubkey)
                TelegramContactRow(
                    profile = profile,
                    isReported = flag?.isReported == true,
                    onClick = { onOpenDm(profile.pubkey) },
                    onToggle = { onToggleContact(profile.pubkey) },
                    onLike = { onToggleProfileLike(profile.pubkey) },
                    onHide = {
                        onHideSearchResult(NostrRepository.userFlagKey(profile.pubkey), "USER", displayName)
                    },
                    onReport = {
                        reportRequest = ReportRequest(
                            targetKey = NostrRepository.userFlagKey(profile.pubkey),
                            targetType = "USER",
                            displayName = displayName,
                            pubkeyOrEventId = profile.pubkey
                        )
                    }
                )
            }
        }

        if (visibleDiscovered.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .background(tg.groupedBg)
                )
                Text(
                    text = "DISCOVERED PEERS",
                    style = MaterialTheme.typography.labelMedium,
                    color = tg.textSecondary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
            items(visibleDiscovered, key = { "d_${it.pubkey}" }) { profile ->
                if (profile.pubkey != selfPubkey) {
                    val flag = flagMap[NostrRepository.userFlagKey(profile.pubkey)]
                    val displayName = profile.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(profile.pubkey)
                    TelegramContactRow(
                        profile = profile,
                        isReported = flag?.isReported == true,
                        onClick = { onOpenDm(profile.pubkey) },
                        onToggle = { onToggleContact(profile.pubkey) },
                        onLike = { onToggleProfileLike(profile.pubkey) },
                        onHide = {
                            onHideSearchResult(NostrRepository.userFlagKey(profile.pubkey), "USER", displayName)
                        },
                        onReport = {
                            reportRequest = ReportRequest(
                                targetKey = NostrRepository.userFlagKey(profile.pubkey),
                                targetType = "USER",
                                displayName = displayName,
                                pubkeyOrEventId = profile.pubkey
                            )
                        }
                    )
                }
            }
        }
    }

    reportRequest?.let { req ->
        ReportContentDialog(
            request = req,
            hideReportedDefault = hideReportedContent,
            onDismiss = { reportRequest = null },
            onSubmitReport = { reason, alsoHide ->
                onReportTarget(req.targetKey, req.targetType, req.displayName, req.pubkeyOrEventId, reason, alsoHide)
                reportRequest = null
            }
        )
    }
}

@Composable
private fun TelegramContactRow(
    profile: ProfileEntity,
    isReported: Boolean,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onLike: () -> Unit,
    onHide: () -> Unit,
    onReport: () -> Unit
) {
    val tg = LocalTelegramColors.current
    val displayName = profile.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(profile.pubkey)
    val tags = remember(profile.tags) { NostrRepository.parseTagsInput(profile.tags) }
    var menuExpanded by remember { mutableStateOf(false) }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NostrAvatar(
                title = displayName,
                imageUrl = profile.picture,
                isGroup = false,
                seed = profile.pubkey,
                avatarJson = profile.avatarJson,
                size = 46.dp,
                allowExternalPhoto = profile.isContact
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = tg.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isReported) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = "Reported",
                            tint = TgRoseError,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = profile.nip05 ?: Bech32.shortNpub(profile.pubkey),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tg.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (tags.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    TagPillRow(tags = tags)
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onLike)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = if (profile.isLikedByMe) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = stringResource(R.string.action_like),
                    tint = if (profile.isLikedByMe) TgRoseError else tg.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                if (profile.likeCount > 0) {
                    Text(
                        text = profile.likeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (profile.isLikedByMe) TgRoseError else tg.textSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (profile.isContact) Icons.Filled.PersonRemove else Icons.Filled.PersonAdd,
                    contentDescription = if (profile.isContact) stringResource(R.string.remove_contact) else stringResource(R.string.add_contact),
                    tint = if (profile.isContact) tg.textSecondary else tg.accent
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More contact actions",
                        tint = tg.textSecondary
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Hide from search") },
                        leadingIcon = { Icon(Icons.Filled.VisibilityOff, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onHide()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Report user", color = TgRoseError) },
                        leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null, tint = TgRoseError) },
                        onClick = {
                            menuExpanded = false
                            onReport()
                        }
                    )
                }
            }
        }
        HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 76.dp))
    }
}

@Composable
fun RelaysTab(
    relayStatuses: List<RelayStatus>,
    relays: List<String>,
    blossomServer: String,
    groupRelay: String,
    onAddRelay: (String) -> Unit,
    onRemoveRelay: (String) -> Unit,
    onUpdateBlossomServer: (String) -> Unit,
    onUpdateGroupRelay: (String) -> Unit
) {
    val tg = LocalTelegramColors.current
    var newRelay by remember { mutableStateOf("") }
    var blossomInput by remember(blossomServer) { mutableStateOf(blossomServer) }
    var groupRelayInput by remember(groupRelay) { mutableStateOf(groupRelay) }
    val statusMap = remember(relayStatuses) { relayStatuses.associateBy { it.url } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(tg.groupedBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "INBOX & OUTBOX RELAYS (KIND 10050)",
                style = MaterialTheme.typography.labelMedium,
                color = tg.accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                color = tg.cardBg,
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newRelay,
                            onValueChange = { newRelay = it },
                            placeholder = { Text("wss://relay.example.com") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onAddRelay(newRelay)
                                newRelay = ""
                            },
                            enabled = newRelay.isNotBlank(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add relay")
                        }
                    }

                    relays.forEachIndexed { index, url ->
                        val st = statusMap[url]?.state ?: RelayState.DISCONNECTED
                        val color = when (st) {
                            RelayState.CONNECTED -> TgOnlineGreen
                            RelayState.CONNECTING -> TgAmberConnecting
                            RelayState.DISCONNECTED -> TgRoseError
                        }
                        if (index > 0) {
                            HorizontalDivider(color = tg.divider)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = url,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = tg.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = st.name.lowercase().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = color
                                )
                            }
                            if (relays.size > 1) {
                                IconButton(onClick = { onRemoveRelay(url) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove relay", tint = tg.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "MEDIA & GROUP INFRASTRUCTURE",
                style = MaterialTheme.typography.labelMedium,
                color = tg.accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                color = tg.cardBg,
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TelegramSettingsIcon(Icons.Filled.CloudUpload, Color(0xFF28B463))
                        Text("Blossom Media Server", style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = blossomInput,
                            onValueChange = { blossomInput = it },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { onUpdateBlossomServer(blossomInput) }, shape = RoundedCornerShape(12.dp)) {
                            Text("Save")
                        }
                    }
                    HorizontalDivider(color = tg.divider)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TelegramSettingsIcon(Icons.Filled.Groups, Color(0xFF3390EC))
                        Text("Default NIP-29 Group Relay", style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = groupRelayInput,
                            onValueChange = { groupRelayInput = it },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { onUpdateGroupRelay(groupRelayInput) }, shape = RoundedCornerShape(12.dp)) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsTab(
    selfPubkey: String,
    selfProfile: ProfileEntity?,
    bots: List<BotAppEntity>,
    moderationFlags: List<ModerationFlagEntity>,
    hideReportedContent: Boolean,
    dmSpamShield: Boolean,
    darkTheme: Boolean,
    hasPasscode: Boolean,
    appLanguage: String = LocaleHelper.LANG_SYSTEM,
    quarantinedMessages: List<MessageEntity> = emptyList(),
    collectiveSnapshot: CollectiveSnapshot = CollectiveSnapshot(),
    allProfiles: Map<String, ProfileEntity> = emptyMap(),
    onToggleTheme: () -> Unit,
    onToggleHideReportedContent: (Boolean) -> Unit,
    onToggleDmSpamShield: (Boolean) -> Unit,
    onSetAppLanguage: (String) -> Unit = {},
    onRestoreQuarantined: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteQuarantined: (String) -> Unit = {},
    onVoteReport: (String, String, String) -> Unit = { _, _, _ -> },
    onVoteReporter: (String, String, String) -> Unit = { _, _, _ -> },
    onUnhideFlag: (String) -> Unit,
    onOpenSavedMessages: () -> Unit,
    onOpenRelaysTab: () -> Unit,
    onCopyNpub: () -> Unit,
    onExportNsec: () -> String?,
    onCopyNsec: (String) -> Unit,
    onUpdateProfile: (String, String, String) -> Unit,
    onUpdateAvatar: (AvatarConfig) -> Unit,
    onCreateBot: (String, String, String, String, String, List<Pair<String, String>>) -> Unit,
    onEditBot: (String, String, String, String, String, String, List<Pair<String, String>>) -> Unit = { _, _, _, _, _, _, _ -> },
    onLikeBot: (String) -> Unit = {},
    onDeleteBot: (String) -> Unit,
    onUpdateBotHighScore: (String, Int) -> Unit,
    onReportTarget: (String, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onSetPasscode: (String?) -> Unit,
    onLogout: () -> Unit,
    onForgetEverythingAndVanish: () -> Unit
) {
    val tg = LocalTelegramColors.current
    val context = LocalContext.current
    val npub = remember(selfPubkey) { Bech32.npub(selfPubkey) ?: selfPubkey }
    val currentAvatar = remember(selfProfile?.avatarJson, selfPubkey) {
        AvatarConfig.fromJsonString(selfProfile?.avatarJson) ?: AvatarConfig.fromSeed(selfPubkey)
    }
    var showEditProfile by remember { mutableStateOf(false) }
    var showAvatarStudio by remember { mutableStateOf(false) }
    var showBotStudio by remember { mutableStateOf(false) }
    var showPasscodeDialog by remember { mutableStateOf(false) }
    var showModerationManager by remember { mutableStateOf(false) }
    var showCollectiveSafety by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var botReportRequest by remember { mutableStateOf<ReportRequest?>(null) }
    var revealedNsec by remember { mutableStateOf<String?>(null) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }
    var confirmVanish by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(tg.groupedBg),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        // Telegram 2025/2026 Centered Profile Banner with Full-Body Funny Avatar
        item {
            Surface(
                color = tg.windowBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 128.dp, height = 148.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(Brush.verticalGradient(listOf(TgBlueDeep, TgBlue)))
                            .clickable { showAvatarStudio = true },
                        contentAlignment = Alignment.Center
                    ) {
                        FunnyAvatarCanvas(
                            config = currentAvatar,
                            headOnly = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showAvatarStudio = true },
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(Icons.Filled.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Customize Full-Body Avatar")
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = selfProfile?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(selfPubkey),
                        style = MaterialTheme.typography.headlineSmall,
                        color = tg.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = selfProfile?.about?.takeIf { it.isNotBlank() } ?: "Nostr End-to-End Encrypted Identity",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tg.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val selfTags = remember(selfProfile?.tags) {
                        NostrRepository.parseTagsInput(selfProfile?.tags.orEmpty())
                    }
                    if (selfTags.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        TagPillRow(tags = selfTags)
                    }
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = tg.composerFieldBg,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = npub,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = tg.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onCopyNpub) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.copy_npub), tint = tg.accent)
                            }
                            IconButton(onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, npub)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Nostr npub"))
                            }) {
                                Icon(Icons.Filled.Share, contentDescription = "Share npub", tint = tg.accent)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Grouped Account Section
        item {
            Surface(
                color = tg.cardBg,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column {
                    TelegramSettingsRow(
                        icon = Icons.Filled.Edit,
                        iconBg = Color(0xFF3390EC),
                        title = "Edit Profile",
                        subtitle = "Display name & Nostr kind-0 bio",
                        onClick = { showEditProfile = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.Bookmark,
                        iconBg = Color(0xFFF59E0B),
                        title = stringResource(R.string.saved_messages),
                        subtitle = "Personal encrypted cloud notes",
                        onClick = onOpenSavedMessages
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.Key,
                        iconBg = Color(0xFF8E44AD),
                        title = stringResource(R.string.export_nsec),
                        subtitle = "Backup your private Nostr key",
                        onClick = { revealedNsec = onExportNsec() }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Grouped Preferences Section
        item {
            Surface(
                color = tg.cardBg,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onToggleTheme)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TelegramSettingsIcon(
                            icon = Icons.Filled.DarkMode,
                            containerColor = Color(0xFF5C6BC0)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Night Blue Theme",
                                style = MaterialTheme.typography.titleMedium,
                                color = tg.textPrimary
                            )
                            Text(
                                text = if (darkTheme) "Telegram Night Blue active" else "Telegram Day Classic active",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tg.textSecondary
                            )
                        }
                        Switch(
                            checked = darkTheme,
                            onCheckedChange = { onToggleTheme() },
                            colors = SwitchDefaults.colors(checkedTrackColor = tg.accent)
                        )
                    }
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleDmSpamShield(!dmSpamShield) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TelegramSettingsIcon(
                            icon = Icons.Filled.Shield,
                            containerColor = TgOnlineGreen
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DM Anti-Spam & Stranger Shield",
                                style = MaterialTheme.typography.titleMedium,
                                color = tg.textPrimary
                            )
                            Text(
                                text = if (dmSpamShield) {
                                    "ON • Blocks scam bots, isolates unknown DMs & hides stranger photos"
                                } else {
                                    "OFF • Unsolicited DMs appear directly in Chats"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = tg.textSecondary
                            )
                        }
                        Switch(
                            checked = dmSpamShield,
                            onCheckedChange = onToggleDmSpamShield,
                            colors = SwitchDefaults.colors(checkedTrackColor = tg.accent)
                        )
                    }
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleHideReportedContent(!hideReportedContent) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TelegramSettingsIcon(
                            icon = Icons.Filled.Flag,
                            containerColor = Color(0xFFE65100)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hide Reported Contents",
                                style = MaterialTheme.typography.titleMedium,
                                color = tg.textPrimary
                            )
                            Text(
                                text = if (hideReportedContent) {
                                    "ON by default • Reported users, groups & messages are hidden"
                                } else {
                                    "OFF • Reported contents stay visible with a flag"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = tg.textSecondary
                            )
                        }
                        Switch(
                            checked = hideReportedContent,
                            onCheckedChange = onToggleHideReportedContent,
                            colors = SwitchDefaults.colors(checkedTrackColor = tg.accent)
                        )
                    }
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    val langLabel = when (appLanguage) {
                        LocaleHelper.LANG_ENGLISH -> stringResource(R.string.language_english)
                        LocaleHelper.LANG_PERSIAN -> stringResource(R.string.language_persian)
                        LocaleHelper.LANG_ARABIC -> stringResource(R.string.language_arabic)
                        else -> stringResource(R.string.language_system)
                    }
                    TelegramSettingsRow(
                        icon = Icons.Filled.Language,
                        iconBg = Color(0xFF00ACC1),
                        title = stringResource(R.string.language_title),
                        subtitle = langLabel,
                        onClick = { showLanguageDialog = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.Security,
                        iconBg = TgOnlineGreen,
                        title = stringResource(R.string.collective_safety_title),
                        subtitle = "${quarantinedMessages.size} quarantined • ${collectiveSnapshot.rankedTargets.size} peer reports • ${collectiveSnapshot.rankedReporters.size} reporters",
                        onClick = { showCollectiveSafety = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.VisibilityOff,
                        iconBg = Color(0xFF546E7A),
                        title = "Hidden & Reported Items",
                        subtitle = if (moderationFlags.isEmpty()) {
                            "No hidden search results or reports yet"
                        } else {
                            "${moderationFlags.size} flagged • tap to inspect or restore"
                        },
                        onClick = { showModerationManager = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.SmartToy,
                        iconBg = Color(0xFF8E44AD),
                        title = "Bots, Games & Mini-Apps Studio",
                        subtitle = "Create Nostr bots, slash commands & play games (${bots.size})",
                        onClick = { showBotStudio = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.Hub,
                        iconBg = Color(0xFF28B463),
                        title = "Relays & Blossom Media",
                        subtitle = "Manage WebSocket relays & file storage",
                        onClick = onOpenRelaysTab
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.PhonelinkLock,
                        iconBg = Color(0xFF0288D1),
                        title = "Passcode Lock",
                        subtitle = if (hasPasscode) "4-digit PIN enabled" else "Off — tap to protect Mariagram",
                        onClick = { showPasscodeDialog = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.Lock,
                        iconBg = Color(0xFF00897B),
                        title = "Privacy & Encryption",
                        subtitle = "Android Keystore • NIP-44 • NIP-59",
                        onClick = { showPrivacyDialog = true }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // One-Click Right to Be Forgotten (حق فراموشی با یک کلیک) & Log Out
        item {
            Surface(
                color = tg.cardBg,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { confirmVanish = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TelegramSettingsIcon(
                            icon = Icons.Filled.DeleteForever,
                            containerColor = Color(0xFFB71C1C)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "One-Click Right to Be Forgotten",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TgRoseError
                            )
                            Text(
                                text = "حق فراموشی با یک کلیک • NIP-62 Vanish + NIP-09 Wipe",
                                style = MaterialTheme.typography.bodySmall,
                                color = tg.textSecondary
                            )
                        }
                    }
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { confirmLogout = true }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TelegramSettingsIcon(
                            icon = Icons.AutoMirrored.Filled.Logout,
                            containerColor = TgRoseError
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = stringResource(R.string.log_out),
                            style = MaterialTheme.typography.titleMedium,
                            color = TgRoseError
                        )
                    }
                }
            }
        }
    }

    if (showEditProfile) {
        var name by remember { mutableStateOf(selfProfile?.name.orEmpty()) }
        var about by remember { mutableStateOf(selfProfile?.about.orEmpty()) }
        var tags by remember { mutableStateOf(selfProfile?.tags.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Display name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = about,
                        onValueChange = { about = it },
                        label = { Text("Bio") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = { Text("Discovery #tags (optional)") },
                        placeholder = { Text("#nostr, #bitcoin, #dev") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(name, about, tags)
                    showEditProfile = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text("Cancel") }
            }
        )
    }

    if (showModerationManager) {
        HiddenAndReportedDialog(
            flags = moderationFlags,
            onDismiss = { showModerationManager = false },
            onRestore = onUnhideFlag
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Encryption Architecture") },
            text = {
                Text(
                    "• Private DMs use NIP-17 rumors sealed in NIP-59 gift wraps with NIP-44 v2 (secp256k1 ECDH + ChaCha20 + HMAC-SHA256) and randomized timestamps.\n\n" +
                        "• Private attachments are encrypted client-side with AES-256-GCM before uploading to Blossom.\n\n" +
                        "• Your secp256k1 secret key is encrypted at rest using the hardware-backed Android Keystore.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("OK") }
            }
        )
    }

    revealedNsec?.let { nsec ->
        AlertDialog(
            onDismissRequest = { revealedNsec = null },
            title = { Text("Secret Key (nsec)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Keep this secret key private. Anyone with it controls your Nostr identity.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = nsec,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCopyNsec(nsec)
                    revealedNsec = null
                }) {
                    Text("Copy")
                }
            },
            dismissButton = {
                TextButton(onClick = { revealedNsec = null }) { Text("Close") }
            }
        )
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Log out?") },
            text = { Text("This will wipe the encrypted secret key from Android Keystore and delete local messages. Make sure you backed up your nsec.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        confirmLogout = false
                        onLogout()
                    }
                ) {
                    Text("Log out")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) { Text("Cancel") }
            }
        )
    }

    if (confirmVanish) {
        AlertDialog(
            onDismissRequest = { confirmVanish = false },
            title = { Text("حق فراموشی با یک کلیک • Vanish Permanently?") },
            text = {
                Text(
                    "This single action will:\n" +
                        "• Broadcast NIP-62 Request to Vanish (ALL_RELAYS)\n" +
                        "• Publish NIP-09 deletion events for your posts & stories\n" +
                        "• Tombstone your Nostr profile & clear follow list\n" +
                        "• Leave all joined NIP-29 groups\n" +
                        "• Shred encrypted media cache, Keystore key & local DB"
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB71C1C), contentColor = Color.White),
                    onClick = {
                        confirmVanish = false
                        onForgetEverythingAndVanish()
                    }
                ) {
                    Text("Forget Everything Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmVanish = false }) { Text("Cancel") }
            }
        )
    }

    if (showBotStudio) {
        BotMiniAppStudioDialog(
            bots = bots,
            canShareToActiveChat = false,
            onDismiss = { showBotStudio = false },
            onCreateBot = onCreateBot,
            onEditBot = onEditBot,
            onLikeBot = onLikeBot,
            onReportBot = { bot ->
                botReportRequest = ReportRequest(
                    targetKey = NostrRepository.botFlagKey(bot.botId),
                    targetType = "BOT",
                    displayName = bot.name,
                    pubkeyOrEventId = bot.botPubkey.ifBlank { bot.botId }
                )
            },
            onDeleteBot = onDeleteBot,
            onUpdateHighScore = onUpdateBotHighScore,
            onShareToChat = null
        )
    }

    botReportRequest?.let { req ->
        ReportContentDialog(
            request = req,
            hideReportedDefault = hideReportedContent,
            onDismiss = { botReportRequest = null },
            onSubmitReport = { reason, alsoHide ->
                onReportTarget(req.targetKey, req.targetType, req.displayName, req.pubkeyOrEventId, reason, alsoHide)
                botReportRequest = null
            }
        )
    }

    if (showCollectiveSafety) {
        CollectiveSafetySheet(
            quarantinedMessages = quarantinedMessages,
            collectiveSnapshot = collectiveSnapshot,
            allProfiles = allProfiles,
            filterDialogKey = null,
            initialTab = if (quarantinedMessages.isNotEmpty()) 0 else 1,
            onDismiss = { showCollectiveSafety = false },
            onRestoreMessage = onRestoreQuarantined,
            onDeleteQuarantined = onDeleteQuarantined,
            onVoteReport = onVoteReport,
            onVoteReporter = onVoteReporter
        )
    }

    if (showLanguageDialog) {
        val options = listOf(
            LocaleHelper.LANG_SYSTEM to stringResource(R.string.language_system),
            LocaleHelper.LANG_ENGLISH to stringResource(R.string.language_english),
            LocaleHelper.LANG_PERSIAN to stringResource(R.string.language_persian),
            LocaleHelper.LANG_ARABIC to stringResource(R.string.language_arabic)
        )
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(stringResource(R.string.language_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    options.forEach { (code, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSetAppLanguage(code)
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = appLanguage == code,
                                onClick = {
                                    onSetAppLanguage(code)
                                    showLanguageDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge, color = tg.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    if (showAvatarStudio) {
        AvatarStudioDialog(
            initialConfig = currentAvatar,
            onDismiss = { showAvatarStudio = false },
            onSave = { updated ->
                onUpdateAvatar(updated)
                showAvatarStudio = false
            }
        )
    }

    if (showPasscodeDialog) {
        SetPasscodeDialog(
            hasPasscode = hasPasscode,
            onDismiss = { showPasscodeDialog = false },
            onSavePasscode = onSetPasscode
        )
    }
}

@Composable
private fun TelegramSettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val tg = LocalTelegramColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TelegramSettingsIcon(icon = icon, containerColor = iconBg)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = tg.textSecondary)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = tg.textSecondary.copy(alpha = 0.65f))
    }
}
