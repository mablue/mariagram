package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import com.example.aura.AuraBelt
import com.example.aura.AuraBeltPill
import com.example.aura.AuraEngine
import com.example.aura.AuraMiniBeltBar
import com.example.aura.AuraQuest
import com.example.aura.AuraQuestAction
import com.example.aura.AuraStore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import com.example.R
import com.example.avatar.AvatarConfig
import com.example.avatar.AvatarStudioDialog
import com.example.avatar.FunnyAvatarCanvas
import com.example.data.BotAppEntity
import com.example.data.ChatFolderConfig
import com.example.data.ChatFolderDefaults
import com.example.data.CollectiveSnapshot
import com.example.data.DialogItem
import com.example.data.MessageEntity
import com.example.data.ModerationFlagEntity
import com.example.data.NostrRepository
import com.example.data.ProfileEntity
import com.example.data.UsernameAvailability
import com.example.mesh.BleMeshTransport
import com.example.mesh.DiscoveredMeshPeer
import com.example.mesh.MeshServerStats
import com.example.mesh.ResilientTransportConfig
import com.example.nostr.Bech32
import com.example.nostr.RelayState
import com.example.nostr.RelayStatus
import com.example.ui.components.HiddenAndReportedDialog
import com.example.ui.components.NostrAvatar
import com.example.ui.components.NsecBackupVaultDialog
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportRequest
import com.example.ui.components.SnugPillButton
import com.example.ui.components.TagPillRow
import com.example.ui.components.TelegramSettingsIcon
import com.example.ui.components.localizedSafeModeLabel
import com.example.ui.components.localizedSafeModeSubtitle
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.LocaleHelper
import com.example.ui.theme.MariagramLightPink
import com.example.ui.theme.MariagramRoyalBlue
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
            !NostrRepository.isDeletedProfile(p) && !(hideReportedContent && flag?.isReported == true)
        }
    }
    val visibleDiscovered = remember(discoveredProfiles, flagMap, hideReportedContent) {
        discoveredProfiles.filter { p ->
            val flag = flagMap[NostrRepository.userFlagKey(p.pubkey)]
            !NostrRepository.isDeletedProfile(p) && !(flag?.isHidden == true || (hideReportedContent && flag?.isReported == true))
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
                    title = stringResource(R.string.saved_messages),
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
                        text = stringResource(R.string.contacts_saved_subtitle),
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
                    text = stringResource(R.string.contacts_invite_find),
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
                text = stringResource(R.string.contacts_follow_list_fmt, visibleContacts.size),
                style = MaterialTheme.typography.labelMedium,
                color = tg.accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }

        if (visibleContacts.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.contacts_empty),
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
                    text = stringResource(R.string.contacts_discovered),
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
                    text = NostrRepository.formatDisplayHandle(profile.username, profile.pubkey, profile.nip05),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (!profile.username.isNullOrBlank()) tg.accent else tg.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (tags.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    TagPillRow(tags = tags)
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
                        text = { Text(stringResource(R.string.contacts_hide_search)) },
                        leadingIcon = { Icon(Icons.Filled.VisibilityOff, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onHide()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.contacts_report_user), color = TgRoseError) },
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
    onUpdateGroupRelay: (String) -> Unit,
    meshRelayEnabled: Boolean = true,
    coverBridgeEnabled: Boolean = false,
    bleMeshEnabled: Boolean = false,
    transportConfig: ResilientTransportConfig = ResilientTransportConfig(),
    meshServerStats: MeshServerStats = MeshServerStats(),
    discoveredMeshPeers: List<DiscoveredMeshPeer> = emptyList(),
    bleMeshStatus: String = "Off",
    bleSyncCount: Int = 0,
    meshCapsuleCount: Int = 0,
    pendingUpstreamCapsuleCount: Int = 0,
    onToggleMeshRelay: (Boolean) -> Unit = {},
    onToggleCoverBridge: (Boolean) -> Unit = {},
    onToggleBleMesh: (Boolean) -> Unit = {},
    onRefreshBlePermissions: () -> Unit = {},
    onSaveTransportConfig: (ResilientTransportConfig) -> Unit = {},
    onAddManualMeshPeer: (String) -> Unit = {},
    onSyncMeshNow: () -> Unit = {},
    relayFailoverStatus: com.example.nostr.RelayFailoverStatus = com.example.nostr.RelayFailoverStatus(),
    onToggleAutoFailover: (Boolean) -> Unit = {},
    onHealRelaysNow: () -> Unit = {},
    turnConfig: com.example.call.TurnConfig = com.example.call.TurnConfig(),
    turnProbeStatus: com.example.call.TurnProbeStatus = com.example.call.TurnProbeStatus(),
    onSaveTurnConfig: (com.example.call.TurnConfig) -> Unit = {},
    onTestTurnServers: (com.example.call.TurnConfig) -> Unit = {}
) {
    val tg = LocalTelegramColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var newRelay by remember { mutableStateOf("") }
    var blossomInput by remember(blossomServer) { mutableStateOf(blossomServer) }
    var groupRelayInput by remember(groupRelay) { mutableStateOf(groupRelay) }
    var manualPeerInput by remember { mutableStateOf("") }

    var dohDraft by remember(transportConfig) { mutableStateOf(transportConfig.dohEnabled) }
    var paddingDraft by remember(transportConfig) { mutableStateOf(transportConfig.coverPaddingEnabled) }
    var proxyEnabledDraft by remember(transportConfig) { mutableStateOf(transportConfig.proxyEnabled) }
    var proxyTypeDraft by remember(transportConfig) { mutableStateOf(transportConfig.proxyType) }
    var proxyHostDraft by remember(transportConfig) { mutableStateOf(transportConfig.proxyHost) }
    var proxyPortDraft by remember(transportConfig) { mutableStateOf(transportConfig.proxyPort.toString()) }

    var turnBuiltInDraft by remember(turnConfig) { mutableStateOf(turnConfig.useBuiltInPublicTurn) }
    var turnRelayOnlyDraft by remember(turnConfig) { mutableStateOf(turnConfig.relayOnlyMode) }
    var turnUrlsDraft by remember(turnConfig) { mutableStateOf(turnConfig.customUrlsRaw) }
    var turnUserDraft by remember(turnConfig) { mutableStateOf(turnConfig.customUsername) }
    var turnCredDraft by remember(turnConfig) { mutableStateOf(turnConfig.customCredential) }

    val blePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) {
            onToggleBleMesh(true)
            onRefreshBlePermissions()
        } else {
            onToggleBleMesh(false)
        }
    }

    val statusMap = remember(relayStatuses) { relayStatuses.associateBy { it.url } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(tg.groupedBg)
            .testTag("relays_tab_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.relays_section_failover),
                style = MaterialTheme.typography.labelMedium,
                color = tg.accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                color = tg.cardBg,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("relay_auto_failover_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TelegramSettingsIcon(Icons.Filled.Shield, TgOnlineGreen)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.relays_pool_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tg.textPrimary
                            )
                            Text(
                                text = stringResource(
                                    R.string.relays_pool_sub_fmt,
                                    relayFailoverStatus.connectedCount,
                                    relayFailoverStatus.activeCount,
                                    relayFailoverStatus.candidatePoolSize
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = tg.textSecondary
                            )
                        }
                        Switch(
                            checked = relayFailoverStatus.autoFailoverEnabled,
                            onCheckedChange = onToggleAutoFailover,
                            colors = SwitchDefaults.colors(checkedTrackColor = tg.accent),
                            modifier = Modifier.testTag("relay_auto_failover_switch")
                        )
                    }
                    Text(
                        text = relayFailoverStatus.lastEventSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = tg.textSecondary
                    )
                    Text(
                        text = "Automatically checks public free relay directories every 6h, listens to NIP-66 monitors, probes latency, and swaps unreachable relays without manual setup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tg.textSecondary
                    )
                    Button(
                        onClick = onHealRelaysNow,
                        enabled = !relayFailoverStatus.isHealing,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("relay_heal_now_button")
                    ) {
                        if (relayFailoverStatus.isHealing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.relays_discovering))
                        } else {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.relays_heal_now))
                        }
                    }
                }
            }
        }
        item {
            val draftTurnConfig = com.example.call.TurnConfig(
                useBuiltInPublicTurn = turnBuiltInDraft,
                relayOnlyMode = turnRelayOnlyDraft,
                customUrlsRaw = turnUrlsDraft,
                customUsername = turnUserDraft,
                customCredential = turnCredDraft
            )
            val activeTurnCount = com.example.call.IceServerProvider.buildIceServerSpecs(draftTurnConfig).count { it.isTurn }
            Text(
                text = "VOICE CALL TURN RELAYS",
                style = MaterialTheme.typography.labelMedium,
                color = tg.accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                color = tg.cardBg,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("turn_settings_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TelegramSettingsIcon(Icons.Filled.Call, TgOnlineGreen)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Built-in TURN Fallback",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tg.textPrimary
                            )
                            Text(
                                text = "$activeTurnCount TURN routes ready (UDP/TCP/TLS on 80 & 443)",
                                style = MaterialTheme.typography.bodySmall,
                                color = tg.textSecondary
                            )
                        }
                        Switch(
                            checked = turnBuiltInDraft,
                            onCheckedChange = { checked ->
                                turnBuiltInDraft = checked
                                onSaveTurnConfig(draftTurnConfig.copy(useBuiltInPublicTurn = checked))
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = tg.accent),
                            modifier = Modifier.testTag("turn_builtin_switch")
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Relay-Only Mode (Hide Peer IP)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = tg.textPrimary
                            )
                            Text(
                                text = "Force all call audio through TURN relays instead of direct P2P",
                                style = MaterialTheme.typography.bodySmall,
                                color = tg.textSecondary
                            )
                        }
                        Switch(
                            checked = turnRelayOnlyDraft,
                            onCheckedChange = { checked ->
                                turnRelayOnlyDraft = checked
                                onSaveTurnConfig(draftTurnConfig.copy(relayOnlyMode = checked))
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = tg.accent),
                            modifier = Modifier.testTag("turn_relay_only_switch")
                        )
                    }
                    HorizontalDivider(color = tg.divider)
                    Text(
                        text = "Optional Custom TURN Server (Coturn / Private)",
                        style = MaterialTheme.typography.labelLarge,
                        color = tg.textPrimary
                    )
                    OutlinedTextField(
                        value = turnUrlsDraft,
                        onValueChange = { turnUrlsDraft = it },
                        label = { Text(stringResource(R.string.relays_turn_url_label)) },
                        placeholder = { Text(LocaleHelper.ltrIsolate("turns:turn.example.com:443?transport=tcp")) },
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("turn_custom_urls_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = turnUserDraft,
                            onValueChange = { turnUserDraft = it },
                            label = { Text(stringResource(R.string.relays_turn_user_label)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("turn_custom_user_input")
                        )
                        OutlinedTextField(
                            value = turnCredDraft,
                            onValueChange = { turnCredDraft = it },
                            label = { Text(stringResource(R.string.relays_turn_cred_label)) },
                            singleLine = true,
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("turn_custom_cred_input")
                        )
                    }
                    Text(
                        text = turnProbeStatus.summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (turnProbeStatus.reachableCount > 0) TgOnlineGreen else tg.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onTestTurnServers(draftTurnConfig) },
                            enabled = !turnProbeStatus.isProbing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("turn_test_button")
                        ) {
                            if (turnProbeStatus.isProbing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.relays_turn_testing))
                            } else {
                                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.relays_turn_test_btn))
                            }
                        }
                        Button(
                            onClick = { onSaveTurnConfig(draftTurnConfig) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tg.accent,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("turn_save_button")
                        ) {
                            Text(stringResource(R.string.relays_turn_save_btn))
                        }
                    }
                }
            }
        }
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
                        Text(stringResource(R.string.relays_blossom_title), style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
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
                            Text(stringResource(R.string.action_save))
                        }
                    }
                    HorizontalDivider(color = tg.divider)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TelegramSettingsIcon(Icons.Filled.Groups, TgBlue)
                        Text(stringResource(R.string.relays_group_relay_title), style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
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
                            Text(stringResource(R.string.action_save))
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "PEER MICRO-RELAY & OFFLINE SYNC",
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelegramSettingsIcon(Icons.Filled.Router, Color(0xFF00897B))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.relays_local_micro_title), style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
                            Text(
                                text = "Store & carry encrypted NIP-59 capsules on LAN & hotspot without inspecting payloads",
                                style = MaterialTheme.typography.bodySmall,
                                color = tg.textSecondary
                            )
                        }
                        Switch(
                            checked = meshRelayEnabled,
                            onCheckedChange = onToggleMeshRelay
                        )
                    }

                    val primaryLocalUrl = meshServerStats.localUrls.firstOrNull()
                    if (meshRelayEnabled) {
                        Surface(
                            color = tg.composerFieldBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.7.dp, tg.divider)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (meshServerStats.running && primaryLocalUrl != null) {
                                            LocaleHelper.ltrIsolate(primaryLocalUrl)
                                        } else {
                                            "Micro-Relay port ${meshServerStats.port.takeIf { it > 0 } ?: 18080}"
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = tg.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$meshCapsuleCount blind capsules • $pendingUpstreamCapsuleCount pending upstream • ${meshServerStats.relayedEvents} relayed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tg.textSecondary
                                    )
                                }
                                if (primaryLocalUrl != null) {
                                    IconButton(onClick = { clipboard.setText(AnnotatedString(primaryLocalUrl)) }) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy micro-relay URL", tint = tg.accent)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onSyncMeshNow,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mesh_sync_now_button")
                            ) {
                                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.relays_sync_now))
                            }
                        }
                    }

                    HorizontalDivider(color = tg.divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelegramSettingsIcon(Icons.Filled.Hub, Color(0xFF5C6BC0))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.relays_cover_bridge_title), style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
                            Text(
                                text = "When connected to upstream relays, blindly forward peer capsules to keep connectivity alive",
                                style = MaterialTheme.typography.bodySmall,
                                color = tg.textSecondary
                            )
                        }
                        Switch(
                            checked = coverBridgeEnabled,
                            onCheckedChange = onToggleCoverBridge
                        )
                    }

                    HorizontalDivider(color = tg.divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelegramSettingsIcon(Icons.Filled.Bluetooth, Color(0xFF1E88E5))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.relays_ble_sync_title), style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
                            Text(
                                text = "Proximity BLE capsule exchange ($bleMeshStatus • $bleSyncCount synced)",
                                style = MaterialTheme.typography.bodySmall,
                                color = tg.textSecondary
                            )
                        }
                        Switch(
                            checked = bleMeshEnabled,
                            onCheckedChange = { wantEnable ->
                                if (!wantEnable) {
                                    onToggleBleMesh(false)
                                } else {
                                    val perms = BleMeshTransport.requiredPermissions()
                                    val granted = perms.all { p ->
                                        ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED
                                    }
                                    if (granted) {
                                        onToggleBleMesh(true)
                                        onRefreshBlePermissions()
                                    } else {
                                        blePermissionLauncher.launch(perms)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "NEARBY PEER BRIDGES (${discoveredMeshPeers.size})",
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
                            value = manualPeerInput,
                            onValueChange = { manualPeerInput = it },
                            placeholder = { Text("ws://192.168.43.1:18080") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mesh_add_peer_input")
                        )
                        Button(
                            onClick = {
                                onAddManualMeshPeer(manualPeerInput)
                                manualPeerInput = ""
                            },
                            enabled = manualPeerInput.isNotBlank(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add local peer bridge")
                        }
                    }

                    if (discoveredMeshPeers.isEmpty()) {
                        Text(
                            text = "No dynamic peers discovered yet on this Wi-Fi or hotspot. Devices running Local Micro-Relay announce automatically via mDNS/UDP or can be added above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textSecondary
                        )
                    } else {
                        discoveredMeshPeers.forEachIndexed { idx, peer ->
                            if (idx > 0) HorizontalDivider(color = tg.divider)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (peer.isBridge) TgOnlineGreen else TgBlue)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = peer.wsUrl,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = tg.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(peer.transport)
                                            if (peer.isBridge) append(" • Cover Bridge")
                                            if (peer.capsuleCount > 0) append(" • ${peer.capsuleCount} relayed")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tg.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "RESILIENT TRANSPORT",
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelegramSettingsIcon(Icons.Filled.Dns, Color(0xFF8E24AA))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.relays_doh_title), style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
                            Text(
                                text = "Detect invalid local DNS sinkholes and resolve public relays via DoH",
                                style = MaterialTheme.typography.bodySmall,
                                color = tg.textSecondary
                            )
                        }
                        Switch(checked = dohDraft, onCheckedChange = { dohDraft = it })
                    }

                    HorizontalDivider(color = tg.divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelegramSettingsIcon(Icons.Filled.Shield, Color(0xFF00897B))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.relays_padding_title), style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
                            Text(
                                text = "Pad blind gift-wrapped packets to fixed bucket sizes with anti-flood PoW",
                                style = MaterialTheme.typography.bodySmall,
                                color = tg.textSecondary
                            )
                        }
                        Switch(checked = paddingDraft, onCheckedChange = { paddingDraft = it })
                    }

                    HorizontalDivider(color = tg.divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelegramSettingsIcon(Icons.Filled.VpnLock, Color(0xFFF59E0B))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.relays_proxy_title), style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
                            Text(
                                text = "Optional local tunnel for public relays; LAN/hotspot mesh peers always connect directly",
                                style = MaterialTheme.typography.bodySmall,
                                color = tg.textSecondary
                            )
                        }
                        Switch(checked = proxyEnabledDraft, onCheckedChange = { proxyEnabledDraft = it })
                    }

                    if (proxyEnabledDraft) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("SOCKS", "HTTP").forEach { kind ->
                                FilterChip(
                                    selected = proxyTypeDraft.equals(kind, ignoreCase = true),
                                    onClick = { proxyTypeDraft = kind },
                                    label = { Text(kind) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = proxyHostDraft,
                                onValueChange = { proxyHostDraft = it },
                                label = { Text(stringResource(R.string.relays_proxy_host_label)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.6f)
                            )
                            OutlinedTextField(
                                value = proxyPortDraft,
                                onValueChange = { proxyPortDraft = it.filter { ch -> ch.isDigit() }.take(5) },
                                label = { Text(stringResource(R.string.relays_proxy_port_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val parsedPort = proxyPortDraft.toIntOrNull()?.coerceIn(1, 65535) ?: 9050
                            onSaveTransportConfig(
                                ResilientTransportConfig(
                                    dohEnabled = dohDraft,
                                    proxyEnabled = proxyEnabledDraft,
                                    proxyType = proxyTypeDraft,
                                    proxyHost = proxyHostDraft.trim().ifBlank { "127.0.0.1" },
                                    proxyPort = parsedPort,
                                    coverPaddingEnabled = paddingDraft
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transport_save_button")
                    ) {
                        Text(stringResource(R.string.relays_apply_transport))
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
    strictMariagramOnly: Boolean = true,
    darkTheme: Boolean,
    hasPasscode: Boolean,
    appLanguage: String = LocaleHelper.LANG_SYSTEM,
    chatFolders: List<ChatFolderConfig> = ChatFolderDefaults.defaultFolders(),
    allDialogs: List<DialogItem> = emptyList(),
    contactPubkeys: Set<String> = emptySet(),
    trustedPubkeys: Set<String> = emptySet(),
    onSaveChatFolders: (List<ChatFolderConfig>) -> Unit = {},
    quarantinedMessages: List<MessageEntity> = emptyList(),
    collectiveSnapshot: CollectiveSnapshot = CollectiveSnapshot(),
    allProfiles: Map<String, ProfileEntity> = emptyMap(),
    savedAccounts: List<com.example.nostr.SavedAccount> = emptyList(),
    accountBusy: Boolean = false,
    onSwitchAccount: (String) -> Unit = {},
    onCreateOrImportAccount: (String?, String, String) -> Unit = { _, _, _ -> },
    onRemoveSavedAccount: (String) -> Unit = {},
    nsecBackedUp: Boolean = true,
    usernameAvailability: UsernameAvailability = UsernameAvailability.Idle,
    onCheckUsername: (String) -> Unit = {},
    onClearUsernameCheck: () -> Unit = {},
    onMarkNsecBackedUp: () -> Unit = {},
    onCopyUsername: (String) -> Unit = {},
    onToggleTheme: () -> Unit,
    onToggleHideReportedContent: (Boolean) -> Unit,
    onToggleDmSpamShield: (Boolean) -> Unit,
    onToggleStrictMariagramOnly: (Boolean) -> Unit = {},
    meshRelayEnabled: Boolean = true,
    meshServerStats: MeshServerStats = MeshServerStats(),
    relayFailoverStatus: com.example.nostr.RelayFailoverStatus = com.example.nostr.RelayFailoverStatus(),
    turnConfig: com.example.call.TurnConfig = com.example.call.TurnConfig(),
    turnProbeStatus: com.example.call.TurnProbeStatus = com.example.call.TurnProbeStatus(),
    onToggleMeshRelay: (Boolean) -> Unit = {},
    onShowNotice: (String) -> Unit = {},
    safeVisualMode: com.example.safety.SafeVisualMode = com.example.safety.SafeVisualMode.BALANCED,
    onSetSafeVisualMode: (com.example.safety.SafeVisualMode) -> Unit = {},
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
    onUpdateProfile: (String, String, String, String?) -> Unit,
    onUpdateAvatar: (AvatarConfig) -> Unit,
    onCreateBot: (String, String, String, String, String, List<Pair<String, String>>) -> Unit,
    onEditBot: (String, String, String, String, String, String, List<Pair<String, String>>) -> Unit = { _, _, _, _, _, _, _ -> },
    onCreateBotFlow: ((String, String, String, String, String, String) -> Unit)? = null,
    onEditBotFlow: ((String, String, String, String, String, String, String) -> Unit)? = null,
    onDuplicateBot: ((BotAppEntity) -> Unit)? = null,
    onLikeBot: (String) -> Unit = {},
    onDeleteBot: (String) -> Unit,
    onUpdateBotHighScore: (String, Int) -> Unit,
    onReportTarget: (String, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onSetPasscode: (String?) -> Unit,
    onLogout: () -> Unit,
    onForgetEverythingAndVanish: () -> Unit,
    onOpenAuraDojo: () -> Unit = {},
    pendingAuraAction: AuraQuestAction? = null,
    onConsumeAuraAction: () -> Unit = {}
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
    var showMediaSafetyDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showMultiPlatformSheet by remember { mutableStateOf(false) }
    var showSelfTestSheet by remember { mutableStateOf(false) }
    var showAegisVaultSheet by remember { mutableStateOf(false) }
    var showPrivacyAccessSheet by remember { mutableStateOf(false) }
    var showEntryQuizSheet by remember { mutableStateOf(false) }
    var showNotificationSheet by remember { mutableStateOf(false) }
    var showAccountSwitcher by remember { mutableStateOf(false) }
    var notifyPrefs by remember {
        mutableStateOf(com.example.notify.MariagramNotificationManager.loadPreferences(context))
    }
    var showChatFoldersEditor by remember { mutableStateOf(false) }
    var botReportRequest by remember { mutableStateOf<ReportRequest?>(null) }
    var revealedNsec by remember { mutableStateOf<String?>(null) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }
    var confirmVanish by remember { mutableStateOf(false) }
    val selfAuraSnapshot by AuraStore.selfSnapshot.collectAsState()

    LaunchedEffect(pendingAuraAction) {
        when (pendingAuraAction) {
            AuraQuestAction.EDIT_PROFILE -> {
                showEditProfile = true
                onConsumeAuraAction()
            }
            AuraQuestAction.AVATAR_STUDIO -> {
                showAvatarStudio = true
                onConsumeAuraAction()
            }
            AuraQuestAction.BACKUP_NSEC -> {
                showAegisVaultSheet = true
                onConsumeAuraAction()
            }
            AuraQuestAction.CREATE_BOT -> {
                showBotStudio = true
                onConsumeAuraAction()
            }
            else -> Unit
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(tg.groupedBg)
            .testTag("settings_list"),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        if (!nsecBackedUp) {
            item(key = "unbacked_nsec_warning") {
                Surface(
                    onClick = { revealedNsec = onExportNsec() },
                    color = TgRoseError.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, TgRoseError.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("settings_unbacked_nsec_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(TgRoseError),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.nsec_settings_banner_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TgRoseError
                            )
                            Text(
                                text = stringResource(R.string.nsec_settings_banner_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = tg.textPrimary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = TgRoseError
                        )
                    }
                }
            }
        }

        // Elevated Profile Hero Card with Ambient Gradient, @username Pill, Full-Body Avatar & npub Fallback
        item {
            Surface(
                color = tg.windowBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(tg.auroraOrbPrimary, Color.Transparent),
                                center = Offset(w * 0.2f, h * 0.24f),
                                radius = w * 0.56f
                            ),
                            center = Offset(w * 0.2f, h * 0.24f),
                            radius = w * 0.56f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(tg.auroraOrbSecondary, Color.Transparent),
                                center = Offset(w * 0.84f, h * 0.22f),
                                radius = w * 0.52f
                            ),
                            center = Offset(w * 0.84f, h * 0.22f),
                            radius = w * 0.52f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(tg.auroraOrbTertiary, Color.Transparent),
                                center = Offset(w * 0.52f, h * 0.62f),
                                radius = w * 0.44f
                            ),
                            center = Offset(w * 0.52f, h * 0.62f),
                            radius = w * 0.44f
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            onClick = { showAvatarStudio = true },
                            shape = RoundedCornerShape(30.dp),
                            border = BorderStroke(
                                2.5.dp,
                                Brush.linearGradient(
                                    listOf(MariagramLightPink, TgBlue, MariagramRoyalBlue)
                                )
                            ),
                            shadowElevation = 12.dp,
                            color = Color.Transparent,
                            modifier = Modifier.size(width = 132.dp, height = 152.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                TgBlueDeep,
                                                TgBlue,
                                                MariagramRoyalBlue.copy(alpha = 0.88f)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                FunnyAvatarCanvas(
                                    config = currentAvatar,
                                    headOnly = false,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { showAvatarStudio = true },
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(Icons.Filled.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_customize_avatar))
                        }
                        Spacer(Modifier.height(10.dp))
                        val curBelt = selfAuraSnapshot?.belt ?: AuraBelt.NONE
                        val curXp = selfAuraSnapshot?.totalXp ?: 0
                        val curStreak = selfAuraSnapshot?.streakDays ?: 0
                        val curProgress = selfAuraSnapshot?.progressToNext ?: 0f
                        val doneIds = selfAuraSnapshot?.completedQuestIds ?: emptySet()
                        val doneQuests = doneIds.size
                        val nextRec = remember(doneIds) { AuraEngine.nextRecommendedQuest(doneIds) }
                        val barBrush = when (curBelt) {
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
                                listOf(Color(curBelt.primaryHex), Color(curBelt.secondaryHex))
                            )
                        }
                        Surface(
                            onClick = onOpenAuraDojo,
                            shape = RoundedCornerShape(20.dp),
                            color = if (curBelt == AuraBelt.NONE) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            } else {
                                Color(curBelt.secondaryHex).copy(alpha = 0.12f)
                            },
                            border = BorderStroke(
                                1.1.dp,
                                if (curBelt == AuraBelt.NONE) {
                                    tg.divider
                                } else {
                                    Color(curBelt.primaryHex).copy(alpha = 0.78f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_aura_dojo_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    AuraBeltPill(
                                        belt = curBelt,
                                        totalXp = curXp,
                                        appLanguage = appLanguage,
                                        streakDays = curStreak
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "$doneQuests/${AuraQuest.entries.size}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = tg.textSecondary
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = tg.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AuraMiniBeltBar(belt = curBelt, width = 38.dp, height = 8.dp)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(tg.divider)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(curProgress.coerceIn(0f, 1f))
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(barBrush)
                                        )
                                    }
                                }
                                Text(
                                    text = if (nextRec != null) {
                                        "${nextRec.title(appLanguage)} (+${nextRec.xpReward} XP)"
                                    } else {
                                        stringResource(R.string.aura_settings_card_hint)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (nextRec != null) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (nextRec != null) MaterialTheme.colorScheme.primary else tg.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = selfProfile?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(selfPubkey),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = tg.textPrimary
                        )
                        Spacer(Modifier.height(6.dp))

                        val handle = selfProfile?.username?.takeIf { it.isNotBlank() }
                        if (handle != null) {
                            SnugPillButton(
                                onClick = { onCopyUsername(handle) },
                                color = TgBlue.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, TgBlue.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("settings_username_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = LocaleHelper.ltrIsolate("@$handle"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = tg.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = stringResource(R.string.copy_npub),
                                        tint = tg.accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    onClearUsernameCheck()
                                    showEditProfile = true
                                },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.testTag("settings_claim_username_button")
                            ) {
                                Icon(Icons.Filled.AlternateEmail, contentDescription = null, modifier = Modifier.size(16.dp), tint = tg.accent)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_claim_username),
                                    color = tg.accent,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = selfProfile?.about?.takeIf { it.isNotBlank() } ?: stringResource(R.string.settings_default_bio),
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
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.7.dp, tg.divider)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_public_id_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tg.textSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = LocaleHelper.ltrIsolate(npub),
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
                                        var c: android.content.Context? = context
                                        while (c is android.content.ContextWrapper && c !is android.app.Activity) {
                                            c = c.baseContext
                                        }
                                        val activity = c as? android.app.Activity
                                        val chooser = Intent.createChooser(intent, context.getString(R.string.settings_share_npub_cd)).apply {
                                            if (activity == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        runCatching {
                                            (activity ?: context).startActivity(chooser)
                                        }
                                    }) {
                                        Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.settings_share_npub_cd), tint = tg.accent)
                                    }
                                }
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
                        icon = Icons.Filled.SwitchAccount,
                        iconBg = Color(0xFF5E35B1),
                        title = stringResource(R.string.accounts_title),
                        subtitle = stringResource(
                            R.string.accounts_row_sub_fmt,
                            LocaleHelper.ltrIsolate(savedAccounts.size.coerceAtLeast(1).toString())
                        ),
                        badgeDotColor = if (savedAccounts.size > 1) TgOnlineGreen else Color(0xFF5E35B1),
                        modifier = Modifier.testTag("settings_accounts_row"),
                        onClick = { showAccountSwitcher = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.Edit,
                        iconBg = TgBlue,
                        title = stringResource(R.string.settings_edit_profile_title),
                        subtitle = if (selfProfile?.username.isNullOrBlank()) {
                            stringResource(R.string.settings_edit_profile_sub_empty)
                        } else {
                            stringResource(
                                R.string.settings_edit_profile_sub_fmt,
                                LocaleHelper.ltrIsolate("@${selfProfile.username}")
                            )
                        },
                        onClick = {
                            onClearUsernameCheck()
                            showEditProfile = true
                        }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.Bookmark,
                        iconBg = Color(0xFFF59E0B),
                        title = stringResource(R.string.saved_messages),
                        subtitle = stringResource(R.string.settings_saved_messages_sub),
                        onClick = onOpenSavedMessages
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.Key,
                        iconBg = if (nsecBackedUp) Color(0xFF00897B) else TgRoseError,
                        title = stringResource(R.string.export_nsec),
                        subtitle = stringResource(
                            if (nsecBackedUp) R.string.settings_nsec_backed_up_sub else R.string.settings_nsec_not_backed_up_sub
                        ),
                        modifier = Modifier.testTag("settings_backup_nsec_row"),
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
                            containerColor = Color(0xFF1E1B54)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_theme_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = tg.textPrimary
                            )
                            Text(
                                text = stringResource(
                                    if (darkTheme) R.string.settings_theme_dark_sub else R.string.settings_theme_light_sub
                                ),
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
                                text = stringResource(R.string.settings_spam_shield_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = tg.textPrimary
                            )
                            Text(
                                text = stringResource(
                                    if (dmSpamShield) R.string.settings_spam_shield_on else R.string.settings_spam_shield_off
                                ),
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
                            .clickable { onToggleStrictMariagramOnly(!strictMariagramOnly) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("strict_mariagram_only_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TelegramSettingsIcon(
                            icon = Icons.Filled.Security,
                            containerColor = Color(0xFF1565C0)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_mariagram_only_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = tg.textPrimary
                            )
                            Text(
                                text = stringResource(
                                    if (strictMariagramOnly) R.string.settings_mariagram_only_on else R.string.settings_mariagram_only_off
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tg.textSecondary
                            )
                        }
                        Switch(
                            checked = strictMariagramOnly,
                            onCheckedChange = onToggleStrictMariagramOnly,
                            colors = SwitchDefaults.colors(checkedTrackColor = tg.accent),
                            modifier = Modifier.testTag("strict_mariagram_only_switch")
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
                                text = stringResource(R.string.settings_hide_reported_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = tg.textPrimary
                            )
                            Text(
                                text = stringResource(
                                    if (hideReportedContent) R.string.settings_hide_reported_on else R.string.settings_hide_reported_off
                                ),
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
                        icon = Icons.Filled.Devices,
                        iconBg = Color(0xFF7B1FA2),
                        title = stringResource(R.string.multiplat_title),
                        subtitle = stringResource(R.string.settings_multiplat_row_sub),
                        onClick = { showMultiPlatformSheet = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.BugReport,
                        iconBg = Color(0xFFD81B60),
                        title = stringResource(R.string.selftest_title),
                        subtitle = stringResource(R.string.selftest_row_sub),
                        onClick = { showSelfTestSheet = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.Shield,
                        iconBg = Color(0xFF00897B),
                        title = stringResource(R.string.aegis_title),
                        subtitle = stringResource(R.string.aegis_row_sub),
                        onClick = { showAegisVaultSheet = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.Security,
                        iconBg = TgOnlineGreen,
                        title = stringResource(R.string.collective_safety_title),
                        subtitle = stringResource(
                            R.string.settings_collective_sub_fmt,
                            quarantinedMessages.size,
                            collectiveSnapshot.rankedTargets.size,
                            collectiveSnapshot.rankedReporters.size
                        ),
                        onClick = { showCollectiveSafety = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.Shield,
                        iconBg = com.example.ui.theme.TgBlue,
                        title = stringResource(R.string.settings_media_safety_title),
                        subtitle = stringResource(
                            R.string.settings_media_safety_sub_fmt,
                            localizedSafeModeLabel(safeVisualMode)
                        ),
                        onClick = { showMediaSafetyDialog = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.VisibilityOff,
                        iconBg = Color(0xFF546E7A),
                        title = stringResource(R.string.settings_hidden_reported_title),
                        subtitle = if (moderationFlags.isEmpty()) {
                            stringResource(R.string.settings_hidden_reported_empty)
                        } else {
                            stringResource(R.string.settings_hidden_reported_count_fmt, moderationFlags.size)
                        },
                        onClick = { showModerationManager = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.SmartToy,
                        iconBg = Color(0xFF8E44AD),
                        title = stringResource(R.string.settings_bot_studio_title),
                        subtitle = stringResource(R.string.settings_bot_studio_sub_fmt, bots.size),
                        onClick = { showBotStudio = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.Folder,
                        iconBg = Color(0xFFF39C12),
                        title = stringResource(R.string.settings_folders_title),
                        subtitle = stringResource(
                            R.string.settings_folders_sub_fmt,
                            chatFolders.count { it.isVisible }
                        ),
                        onClick = { showChatFoldersEditor = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.Hub,
                        iconBg = Color(0xFF28B463),
                        title = stringResource(R.string.settings_relays_title),
                        subtitle = stringResource(R.string.settings_relays_sub),
                        onClick = onOpenRelaysTab
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.PhonelinkLock,
                        iconBg = Color(0xFF0288D1),
                        title = stringResource(R.string.settings_passcode_title),
                        subtitle = stringResource(
                            if (hasPasscode) R.string.settings_passcode_on_sub else R.string.settings_passcode_off_sub
                        ),
                        onClick = { showPasscodeDialog = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.NotificationsActive,
                        iconBg = Color(0xFFE53935),
                        title = stringResource(R.string.notify_title),
                        subtitle = stringResource(R.string.notify_row_sub),
                        badgeDotColor = if (notifyPrefs.masterEnabled) Color(0xFFE53935) else Color(0xFF9E9E9E),
                        modifier = Modifier.testTag("settings_notifications_row"),
                        onClick = { showNotificationSheet = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.Quiz,
                        iconBg = Color(0xFFFB8C00),
                        title = stringResource(R.string.quiz_title),
                        subtitle = stringResource(R.string.quiz_row_sub),
                        badgeDotColor = Color(0xFFFB8C00),
                        modifier = Modifier.testTag("settings_quizzes_row"),
                        onClick = { showEntryQuizSheet = true }
                    )
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 58.dp))
                    TelegramSettingsRow(
                        icon = Icons.Filled.Lock,
                        iconBg = Color(0xFF00897B),
                        title = stringResource(R.string.privacy_access_title),
                        subtitle = stringResource(R.string.privacy_access_row_sub),
                        badgeDotColor = TgOnlineGreen,
                        modifier = Modifier.testTag("settings_privacy_row"),
                        onClick = { showPrivacyAccessSheet = true }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // One-Click Right to Be Forgotten & Log Out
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
                                text = stringResource(R.string.settings_vanish_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TgRoseError
                            )
                            Text(
                                text = stringResource(R.string.settings_vanish_sub),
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
        var usernameInput by remember { mutableStateOf(selfProfile?.username.orEmpty()) }
        var about by remember { mutableStateOf(selfProfile?.about.orEmpty()) }
        var tags by remember { mutableStateOf(selfProfile?.tags.orEmpty()) }
        val normalizedInput = NostrRepository.normalizeUsername(usernameInput)
        val currentHandle = NostrRepository.normalizeUsername(selfProfile?.username)
        val isUnchangedHandle = normalizedInput.isNotEmpty() && normalizedInput == currentHandle
        val canSave = normalizedInput.isEmpty() ||
            isUnchangedHandle ||
            (NostrRepository.isValidUsername(normalizedInput) && usernameAvailability !is UsernameAvailability.Taken && usernameAvailability !is UsernameAvailability.Invalid)

        AlertDialog(
            onDismissRequest = {
                onClearUsernameCheck()
                showEditProfile = false
            },
            title = { Text(stringResource(R.string.settings_edit_profile_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.settings_display_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { raw ->
                            val clean = NostrRepository.normalizeUsername(raw).take(24)
                            usernameInput = clean
                            if (clean == currentHandle && clean.isNotEmpty()) {
                                onClearUsernameCheck()
                            } else {
                                onCheckUsername(clean)
                            }
                        },
                        label = { Text(stringResource(R.string.username_label)) },
                        placeholder = { Text(stringResource(R.string.username_hint)) },
                        prefix = { Text("@", color = tg.accent, fontWeight = FontWeight.Bold) },
                        singleLine = true,
                        trailingIcon = {
                            if (isUnchangedHandle || usernameAvailability is UsernameAvailability.Available) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = TgOnlineGreen)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_username_input")
                    )
                    if (normalizedInput.isNotEmpty() && !isUnchangedHandle) {
                        val (statusText, statusColor) = when (usernameAvailability) {
                            UsernameAvailability.Checking -> stringResource(R.string.settings_username_checking) to tg.textSecondary
                            is UsernameAvailability.Available -> stringResource(
                                R.string.settings_username_available_fmt,
                                LocaleHelper.ltrIsolate(usernameAvailability.handle)
                            ) to TgOnlineGreen
                            is UsernameAvailability.Taken -> stringResource(
                                R.string.settings_username_taken_fmt,
                                LocaleHelper.ltrIsolate(usernameAvailability.handle)
                            ) to TgRoseError
                            is UsernameAvailability.Invalid -> usernameAvailability.message to TgRoseError
                            UsernameAvailability.Idle -> stringResource(R.string.settings_username_idle) to tg.textSecondary
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor
                        )
                    }
                    OutlinedTextField(
                        value = about,
                        onValueChange = { about = it },
                        label = { Text(stringResource(R.string.settings_bio_label)) },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = { Text(stringResource(R.string.settings_tags_label)) },
                        placeholder = { Text(LocaleHelper.ltrIsolate("#nostr, #bitcoin, #dev")) },
                        trailingIcon = {
                            if (tags.isNotEmpty()) {
                                IconButton(
                                    onClick = { tags = "" },
                                    modifier = Modifier.testTag("clear_profile_tags_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.action_close),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_tags_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = canSave,
                    onClick = {
                        onUpdateProfile(name, about, tags, normalizedInput)
                        onClearUsernameCheck()
                        showEditProfile = false
                    },
                    modifier = Modifier.testTag("edit_profile_save_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    onClearUsernameCheck()
                    showEditProfile = false
                }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        )
    }

    if (showChatFoldersEditor) {
        ChatFoldersEditorDialog(
            initialFolders = chatFolders,
            allDialogs = allDialogs,
            contactPubkeys = contactPubkeys,
            trustedPubkeys = trustedPubkeys,
            onDismiss = { showChatFoldersEditor = false },
            onSaveFolders = onSaveChatFolders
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
            title = { Text(stringResource(R.string.settings_privacy_dialog_title)) },
            text = {
                Text(
                    stringResource(R.string.settings_privacy_dialog_body),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text(stringResource(R.string.action_ok)) }
            }
        )
    }

    revealedNsec?.let { nsec ->
        NsecBackupVaultDialog(
            nsec = nsec,
            npub = npub,
            username = selfProfile?.username,
            displayName = selfProfile?.name,
            isOnboarding = false,
            initiallyBackedUp = nsecBackedUp,
            onBackupCompleted = onMarkNsecBackedUp,
            onDismiss = { revealedNsec = null }
        )
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text(stringResource(R.string.settings_logout_title)) },
            text = { Text(stringResource(R.string.settings_logout_body)) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        confirmLogout = false
                        onLogout()
                    }
                ) {
                    Text(stringResource(R.string.log_out))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (confirmVanish) {
        AlertDialog(
            onDismissRequest = { confirmVanish = false },
            title = { Text(stringResource(R.string.settings_vanish_dialog_title)) },
            text = {
                Text(stringResource(R.string.settings_vanish_dialog_body))
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB71C1C), contentColor = Color.White),
                    onClick = {
                        confirmVanish = false
                        onForgetEverythingAndVanish()
                    }
                ) {
                    Text(stringResource(R.string.settings_vanish_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmVanish = false }) { Text(stringResource(R.string.action_cancel)) }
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
            onCreateBotFlow = onCreateBotFlow,
            onEditBotFlow = onEditBotFlow,
            onDuplicateBot = onDuplicateBot,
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

    if (showMediaSafetyDialog) {
        AlertDialog(
            onDismissRequest = { showMediaSafetyDialog = false },
            title = { Text(stringResource(R.string.settings_media_safety_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.settings_media_safety_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = tg.textSecondary
                    )
                    com.example.safety.SafeVisualMode.entries.forEach { option ->
                        val isSelected = safeVisualMode == option
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) com.example.ui.theme.TgBlue.copy(alpha = 0.14f) else tg.groupedBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSetSafeVisualMode(option)
                                    showMediaSafetyDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        onSetSafeVisualMode(option)
                                        showMediaSafetyDialog = false
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = localizedSafeModeLabel(option),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = tg.textPrimary
                                    )
                                    Text(
                                        text = localizedSafeModeSubtitle(option),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tg.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMediaSafetyDialog = false }) {
                    Text(stringResource(R.string.action_close), color = tg.accent)
                }
            }
        )
    }

    if (showMultiPlatformSheet) {
        MultiPlatformCenterSheet(
            appLanguage = appLanguage,
            selfPubkey = selfPubkey,
            displayName = selfProfile?.name.orEmpty(),
            meshRelayEnabled = meshRelayEnabled,
            meshServerStats = meshServerStats,
            strictMariagramOnly = strictMariagramOnly,
            onToggleMeshRelay = onToggleMeshRelay,
            onToggleStrictMariagramOnly = onToggleStrictMariagramOnly,
            onNotify = onShowNotice,
            onDismiss = { showMultiPlatformSheet = false }
        )
    }

    if (showSelfTestSheet) {
        val diagSnapshot = remember(
            selfPubkey, appLanguage, darkTheme, allDialogs.size, allProfiles.size,
            contactPubkeys.size, bots.size, strictMariagramOnly, relayFailoverStatus,
            meshServerStats, turnConfig, turnProbeStatus
        ) {
            com.example.diagnostics.SelfTestSnapshot(
                selfPubkey = selfPubkey,
                appLanguage = appLanguage,
                darkTheme = darkTheme,
                dialogsCount = allDialogs.size,
                profilesCount = allProfiles.size,
                contactsCount = contactPubkeys.size,
                botsCount = bots.size,
                strictMariagramOnly = strictMariagramOnly,
                relayFailoverStatus = relayFailoverStatus,
                meshServerStats = meshServerStats,
                turnConfig = turnConfig,
                turnProbeStatus = turnProbeStatus
            )
        }
        SelfTestSheet(
            appLanguage = appLanguage,
            snapshot = diagSnapshot,
            onNotify = onShowNotice,
            onDismiss = { showSelfTestSheet = false }
        )
    }

    if (showAegisVaultSheet) {
        AegisVaultSheet(
            appLanguage = appLanguage,
            selfPubkey = selfPubkey,
            onNotify = onShowNotice,
            onDismiss = { showAegisVaultSheet = false }
        )
    }

    if (showPrivacyAccessSheet) {
        val availableGroups = remember(allDialogs) {
            allDialogs
                .filter { it.isGroup && it.pubkeyOrGroupId.isNotBlank() }
                .map { it.pubkeyOrGroupId to it.title.ifBlank { it.pubkeyOrGroupId.take(10) } }
                .distinctBy { it.first }
        }
        val availablePeople = remember(allProfiles, contactPubkeys, allDialogs, selfPubkey) {
            val map = linkedMapOf<String, String>()
            allProfiles.forEach { (pk, prof) ->
                if (pk != selfPubkey && pk.isNotBlank()) {
                    map[pk] = prof.name.orEmpty().ifBlank { prof.username.orEmpty().ifBlank { pk.take(10) } }
                }
            }
            allDialogs.filter { !it.isGroup && !it.isSavedMessages && it.pubkeyOrGroupId != selfPubkey }.forEach { dlg ->
                if (dlg.pubkeyOrGroupId.isNotBlank() && dlg.pubkeyOrGroupId !in map) {
                    map[dlg.pubkeyOrGroupId] = dlg.title.ifBlank { dlg.pubkeyOrGroupId.take(10) }
                }
            }
            contactPubkeys.forEach { pk ->
                if (pk != selfPubkey && pk.isNotBlank() && pk !in map) {
                    map[pk] = pk.take(10)
                }
            }
            map.entries.map { it.key to it.value }
        }
        PrivacyAccessSheet(
            appLanguage = appLanguage,
            selfPubkey = selfPubkey,
            availableGroups = availableGroups,
            availablePeople = availablePeople,
            contactPubkeys = contactPubkeys,
            onNotify = onShowNotice,
            onDismiss = { showPrivacyAccessSheet = false }
        )
    }

    if (showEntryQuizSheet) {
        EntryQuizSheet(
            appLanguage = appLanguage,
            onNotify = onShowNotice,
            onDismiss = { showEntryQuizSheet = false }
        )
    }

    if (showNotificationSheet) {
        NotificationSettingsSheet(
            appLanguage = appLanguage,
            onPrefsChanged = { notifyPrefs = it },
            onNotify = onShowNotice,
            onDismiss = { showNotificationSheet = false }
        )
    }

    if (showAccountSwitcher) {
        AccountSwitcherSheet(
            appLanguage = appLanguage,
            activePubkey = selfPubkey,
            accounts = savedAccounts,
            busy = accountBusy,
            onSwitchAccount = { pk ->
                showAccountSwitcher = false
                onSwitchAccount(pk)
            },
            onCreateOrImportAccount = { sec, name, handle ->
                showAccountSwitcher = false
                onCreateOrImportAccount(sec, name, handle)
            },
            onRemoveAccount = onRemoveSavedAccount,
            onDismiss = { showAccountSwitcher = false }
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
    badgeDotColor: Color? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tg = LocalTelegramColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(34.dp)) {
            TelegramSettingsIcon(
                icon = icon,
                containerColor = iconBg,
                modifier = Modifier.align(Alignment.Center)
            )
            if (badgeDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(badgeDotColor)
                        .border(1.5.dp, tg.cardBg, CircleShape)
                        .align(Alignment.TopEnd)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = tg.textSecondary)
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = tg.textSecondary.copy(alpha = 0.65f)
        )
    }
}
