package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GroupEntity
import com.example.data.GroupMemberEntity
import com.example.data.GroupRoles
import com.example.data.NostrRepository
import com.example.data.ProfileEntity
import com.example.data.UsernameAvailability
import com.example.nostr.Bech32
import com.example.ui.components.NostrAvatar
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgAmberConnecting
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupGovernanceSheet(
    group: GroupEntity,
    selfPubkey: String,
    memberEntities: List<GroupMemberEntity>,
    allProfiles: Map<String, ProfileEntity>,
    usernameAvailability: UsernameAvailability = UsernameAvailability.Idle,
    onCheckUsername: (String) -> Unit = {},
    onClearUsernameCheck: () -> Unit = {},
    onDismiss: () -> Unit,
    onCopyInvite: (String) -> Unit,
    onSaveSettings: (
        name: String,
        about: String,
        isBroadcastOnly: Boolean,
        slowModeSec: Int,
        canSendMedia: Boolean,
        canSendLinks: Boolean,
        canAddMembers: Boolean,
        antiSpamEnabled: Boolean,
        blockedWords: String,
        tags: String,
        isChannel: Boolean,
        username: String,
        isPrivate: Boolean
    ) -> Unit,
    onUpdateMemberPermissionsAndRole: (
        pubkey: String,
        role: String,
        customTitle: String,
        permissionsJson: String,
        mutedUntilSec: Long
    ) -> Unit,
    onInviteMember: (queryOrPubkey: String, role: String) -> Unit,
    onTransferOwnership: (pubkey: String) -> Unit,
    onRemoveMember: (pubkey: String) -> Unit,
    onLeaveGroup: () -> Unit,
    onDeleteGroup: () -> Unit
) {
    val tg = LocalTelegramColors.current
    val selfMember = memberEntities.firstOrNull { it.pubkey == selfPubkey }
    val selfRole = selfMember?.role ?: if (group.ownerPubkey == selfPubkey) GroupRoles.OWNER else GroupRoles.MEMBER
    val isOwner = selfRole == GroupRoles.OWNER
    val canChangeInfo = isOwner || GroupRoles.hasAdminPermission(selfMember) { it.canChangeInfo }
    val canInvite = isOwner || GroupRoles.hasAdminPermission(selfMember) { it.canInviteUsers } || group.canAddMembers
    val canPromoteAdmins = isOwner || GroupRoles.hasAdminPermission(selfMember) { it.canPromoteAdmins }
    val isStaff = GroupRoles.isPrivileged(selfRole)

    var selectedTab by remember { mutableIntStateOf(0) }
    var name by remember(group.chatKey, group.name) { mutableStateOf(group.name.orEmpty()) }
    var about by remember(group.chatKey, group.about) { mutableStateOf(group.about.orEmpty()) }
    var tags by remember(group.chatKey, group.tags) { mutableStateOf(group.tags) }
    var isPrivate by remember(group.chatKey, group.isPrivate) { mutableStateOf(group.isPrivate) }
    var username by remember(group.chatKey, group.username) { mutableStateOf(group.username.orEmpty()) }
    var isChannel by remember(group.chatKey, group.isChannel) { mutableStateOf(group.isChannel) }
    var isBroadcastOnly by remember(group.chatKey, group.isBroadcastOnly) { mutableStateOf(group.isBroadcastOnly) }
    var slowModeSec by remember(group.chatKey, group.slowModeSec) { mutableIntStateOf(group.slowModeSec) }
    var canSendMedia by remember(group.chatKey, group.canSendMedia) { mutableStateOf(group.canSendMedia) }
    var canSendLinks by remember(group.chatKey, group.canSendLinks) { mutableStateOf(group.canSendLinks) }
    var canAddMembers by remember(group.chatKey, group.canAddMembers) { mutableStateOf(group.canAddMembers) }
    var antiSpamEnabled by remember(group.chatKey, group.antiSpamEnabled) { mutableStateOf(group.antiSpamEnabled) }
    var blockedWords by remember(group.chatKey, group.blockedWords) { mutableStateOf(group.blockedWords) }

    val cleanHandle = remember(username) { NostrRepository.normalizeUsername(username) }
    val usernameBlocked = !isPrivate && cleanHandle.isNotEmpty() && cleanHandle != group.username.orEmpty().lowercase() && (
        !NostrRepository.isValidUsername(cleanHandle) ||
            usernameAvailability is UsernameAvailability.Taken ||
            usernameAvailability is UsernameAvailability.Invalid
        )

    var editingMember by remember { mutableStateOf<GroupMemberEntity?>(null) }
    var showInviteDialog by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val sortedMembers = remember(memberEntities) {
        memberEntities.sortedWith(
            compareByDescending<GroupMemberEntity> { GroupRoles.rank(it.role) }
                .thenBy { it.pubkey }
        )
    }

    val inviteAddress = remember(group) {
        "${group.relay.removePrefix("wss://")}'${group.groupId}"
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
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = tg.accent,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (group.isChannel) stringResource(R.string.channel_management_title) else stringResource(R.string.group_management_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = tg.textPrimary
                            )
                            Text(
                                text = "Role: ${GroupRoles.label(selfRole)}" +
                                    (selfMember?.customTitle?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""),
                                style = MaterialTheme.typography.labelMedium,
                                color = tg.accent
                            )
                        }
                        RoleBadge(role = selfRole)
                    }

                    Spacer(Modifier.height(10.dp))
                    Surface(
                        onClick = { onCopyInvite(inviteAddress) },
                        color = tg.composerFieldBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("NIP-29 Invite Link", style = MaterialTheme.typography.labelSmall, color = tg.textSecondary)
                                Text(inviteAddress, style = MaterialTheme.typography.bodyMedium, color = tg.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy invite link", tint = tg.accent, modifier = Modifier.size(18.dp))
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
                            "Rules & Anti-Spam",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (selectedTab == 0) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            "Members & Roles (${sortedMembers.size})",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (selectedTab == 1) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(color = tg.cardBg, shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("IDENTITY", style = MaterialTheme.typography.labelMedium, color = tg.accent, fontWeight = FontWeight.SemiBold)
                                OutlinedTextField(
                                    value = name,
                                    onValueChange = { if (canChangeInfo) name = it },
                                    enabled = canChangeInfo,
                                    label = { Text(if (isChannel) "Channel name" else "Group name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = about,
                                    onValueChange = { if (canChangeInfo) about = it },
                                    enabled = canChangeInfo,
                                    label = { Text("Description / Rules") },
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !isPrivate,
                                        enabled = canChangeInfo,
                                        onClick = { if (canChangeInfo) isPrivate = false },
                                        leadingIcon = { Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text("Public", maxLines = 1, softWrap = false) },
                                        modifier = Modifier.testTag("group_public_chip")
                                    )
                                    FilterChip(
                                        selected = isPrivate,
                                        enabled = canChangeInfo,
                                        onClick = {
                                            if (canChangeInfo) {
                                                isPrivate = true
                                                username = ""
                                                onClearUsernameCheck()
                                            }
                                        },
                                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text("Private", maxLines = 1, softWrap = false) },
                                        modifier = Modifier.testTag("group_private_chip")
                                    )
                                }
                                if (!isPrivate) {
                                    OutlinedTextField(
                                        value = username,
                                        onValueChange = { raw ->
                                            if (canChangeInfo) {
                                                val cleaned = raw.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }.take(24)
                                                username = cleaned
                                                if (cleaned == group.username.orEmpty().lowercase()) {
                                                    onClearUsernameCheck()
                                                } else {
                                                    onCheckUsername(cleaned)
                                                }
                                            }
                                        },
                                        enabled = canChangeInfo,
                                        leadingIcon = { Icon(Icons.Filled.AlternateEmail, contentDescription = null) },
                                        trailingIcon = {
                                            when (usernameAvailability) {
                                                is UsernameAvailability.Checking -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                                is UsernameAvailability.Available -> if (cleanHandle.isNotEmpty()) Icon(Icons.Filled.CheckCircle, contentDescription = "Available", tint = TgOnlineGreen)
                                                else -> {}
                                            }
                                        },
                                        label = { Text("Public @username (optional)") },
                                        placeholder = { Text("e.g. tech_talk") },
                                        supportingText = {
                                            when {
                                                cleanHandle.isEmpty() -> Text("Searchable by @username in Public Directory")
                                                cleanHandle == group.username.orEmpty().lowercase() -> Text("Current @username")
                                                !NostrRepository.isValidUsername(cleanHandle) -> Text("4–24 lowercase letters, numbers, or _", color = TgRoseError)
                                                usernameAvailability is UsernameAvailability.Available -> Text("@$cleanHandle is available", color = TgOnlineGreen)
                                                usernameAvailability is UsernameAvailability.Taken -> Text("@${usernameAvailability.handle} is already taken", color = TgRoseError)
                                                usernameAvailability is UsernameAvailability.Invalid -> Text(usernameAvailability.message, color = TgRoseError)
                                                usernameAvailability is UsernameAvailability.Checking -> Text("Checking availability…")
                                                else -> {}
                                            }
                                        },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("group_username_input")
                                    )
                                    OutlinedTextField(
                                        value = tags,
                                        onValueChange = { if (canChangeInfo) tags = it },
                                        enabled = canChangeInfo,
                                        label = { Text("Discovery #tags") },
                                        placeholder = { Text("#nostr, #community, #tech") },
                                        trailingIcon = {
                                            if (canChangeInfo && tags.isNotEmpty()) {
                                                IconButton(
                                                    onClick = { tags = "" },
                                                    modifier = Modifier.testTag("clear_group_tags_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Close,
                                                        contentDescription = "Clear tags",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("group_tags_input")
                                    )
                                } else {
                                    Text(
                                        text = "Private groups & channels cannot have a public @username and are removed from the public directory.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tg.textSecondary
                                    )
                                }
                                PermissionToggleRow(
                                    title = stringResource(R.string.channel_mode_toggle),
                                    subtitle = stringResource(R.string.channel_mode_subtitle),
                                    checked = isChannel,
                                    enabled = canChangeInfo,
                                    onCheckedChange = {
                                        isChannel = it
                                        if (it) isBroadcastOnly = true
                                    }
                                )
                            }
                        }
                    }

                    item {
                        Surface(color = tg.cardBg, shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.Security, contentDescription = null, tint = tg.accent, modifier = Modifier.size(18.dp))
                                    Text("MEMBER PERMISSIONS", style = MaterialTheme.typography.labelMedium, color = tg.accent, fontWeight = FontWeight.SemiBold)
                                }
                                PermissionToggleRow(
                                    title = "Broadcast-Only Mode",
                                    subtitle = "Only Owners, Admins & Mods can post",
                                    checked = isBroadcastOnly,
                                    enabled = canChangeInfo,
                                    onCheckedChange = { isBroadcastOnly = it }
                                )
                                HorizontalDivider(color = tg.divider)
                                PermissionToggleRow(
                                    title = "Allow Media Attachments",
                                    subtitle = "Photos, files & voice notes",
                                    checked = canSendMedia,
                                    enabled = canChangeInfo,
                                    onCheckedChange = { canSendMedia = it }
                                )
                                HorizontalDivider(color = tg.divider)
                                PermissionToggleRow(
                                    title = "Allow Links & URLs",
                                    subtitle = "Block external links when off",
                                    checked = canSendLinks,
                                    enabled = canChangeInfo,
                                    onCheckedChange = { canSendLinks = it }
                                )
                                HorizontalDivider(color = tg.divider)
                                PermissionToggleRow(
                                    title = "Allow Inviting Members",
                                    subtitle = "Regular members can share & add peers",
                                    checked = canAddMembers,
                                    enabled = canChangeInfo,
                                    onCheckedChange = { canAddMembers = it }
                                )
                            }
                        }
                    }

                    item {
                        Surface(color = tg.cardBg, shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.Shield, contentDescription = null, tint = TgOnlineGreen, modifier = Modifier.size(18.dp))
                                    Text("ANTI-SPAM & SLOW MODE", style = MaterialTheme.typography.labelMedium, color = tg.accent, fontWeight = FontWeight.SemiBold)
                                }
                                Text("Slow Mode Interval", style = MaterialTheme.typography.bodyMedium, color = tg.textPrimary)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(0 to "Off", 10 to "10s", 30 to "30s", 60 to "1m", 300 to "5m").forEach { (sec, label) ->
                                        FilterChip(
                                            selected = slowModeSec == sec,
                                            onClick = { if (canChangeInfo) slowModeSec = sec },
                                            enabled = canChangeInfo,
                                            label = { Text(label, maxLines = 1, softWrap = false) }
                                        )
                                    }
                                }
                                HorizontalDivider(color = tg.divider)
                                PermissionToggleRow(
                                    title = "Auto Flood & Duplicate Shield",
                                    subtitle = "Auto-mute burst spammers & duplicate messages",
                                    checked = antiSpamEnabled,
                                    enabled = canChangeInfo,
                                    onCheckedChange = { antiSpamEnabled = it }
                                )
                                OutlinedTextField(
                                    value = blockedWords,
                                    onValueChange = { if (canChangeInfo) blockedWords = it },
                                    enabled = canChangeInfo,
                                    label = { Text("Blocked keywords (comma-separated)") },
                                    placeholder = { Text("airdrop, scam, promo") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    if (canChangeInfo) {
                        item {
                            Button(
                                onClick = {
                                    val finalHandle = if (isPrivate) "" else cleanHandle
                                    val finalTags = if (isPrivate) "" else tags
                                    onClearUsernameCheck()
                                    onSaveSettings(
                                        name, about, isBroadcastOnly, slowModeSec,
                                        canSendMedia, canSendLinks, canAddMembers,
                                        antiSpamEnabled, blockedWords, finalTags, isChannel,
                                        finalHandle, isPrivate
                                    )
                                },
                                enabled = name.isNotBlank() && !usernameBlocked,
                                colors = ButtonDefaults.buttonColors(containerColor = TgBlue, contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("save_group_permissions_button")
                            ) {
                                Text(
                                    text = "Save & Publish Rules to Relay",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { confirmLeave = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TgRoseError),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (group.isChannel) stringResource(R.string.leave_channel) else stringResource(R.string.leave_group),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isOwner) {
                                Button(
                                    onClick = { confirmDelete = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = TgRoseError, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (group.isChannel) stringResource(R.string.delete_channel) else stringResource(R.string.delete_group),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp)
                ) {
                    if (canInvite) {
                        item(key = "invite_member_row") {
                            Button(
                                onClick = { showInviteDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = TgBlue, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .heightIn(min = 48.dp)
                                    .testTag("invite_member_button")
                            ) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.invite_member),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    items(sortedMembers, key = { it.pubkey }) { member ->
                        val prof = allProfiles[member.pubkey]
                        val displayName = prof?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(member.pubkey)
                        val canMod = member.pubkey != selfPubkey && GroupRoles.canModerate(selfRole, member.role)
                        val nowSec = System.currentTimeMillis() / 1000L

                        Surface(
                            color = tg.cardBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = canMod) { editingMember = member }
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    NostrAvatar(
                                        title = displayName,
                                        imageUrl = prof?.picture,
                                        isGroup = false,
                                        seed = member.pubkey,
                                        avatarJson = prof?.avatarJson,
                                        size = 42.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = if (member.pubkey == selfPubkey) "$displayName (You)" else displayName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = tg.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            RoleBadge(role = member.role)
                                        }
                                        val sub = buildString {
                                            if (member.customTitle.isNotBlank()) append("${member.customTitle} • ")
                                            if (member.role == GroupRoles.MUTED && member.mutedUntilSec > nowSec) {
                                                val mins = ((member.mutedUntilSec - nowSec) / 60L).coerceAtLeast(1L)
                                                append("Muted ${mins}m • ")
                                            }
                                            append(prof?.nip05 ?: Bech32.shortNpub(member.pubkey))
                                        }
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tg.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (canMod) {
                                        IconButton(onClick = { editingMember = member }) {
                                            Icon(Icons.Filled.Tune, contentDescription = "Configure member permissions", tint = tg.accent)
                                        }
                                    }
                                }
                                HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 70.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    editingMember?.let { target ->
        val prof = allProfiles[target.pubkey]
        val displayName = prof?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(target.pubkey)
        MemberPermissionsDialog(
            member = target,
            displayName = displayName,
            selfRole = selfRole,
            canPromoteAdmins = canPromoteAdmins,
            onDismiss = { editingMember = null },
            onSavePermissions = { role, customTitle, permsJson, mutedUntil ->
                onUpdateMemberPermissionsAndRole(target.pubkey, role, customTitle, permsJson, mutedUntil)
                editingMember = null
            },
            onTransferOwnership = {
                onTransferOwnership(target.pubkey)
                editingMember = null
            },
            onRemoveMember = {
                onRemoveMember(target.pubkey)
                editingMember = null
            }
        )
    }

    if (showInviteDialog) {
        InviteMemberDialog(
            contacts = allProfiles.values.filter { it.isContact && it.pubkey != selfPubkey },
            existingMemberPubkeys = memberEntities.map { it.pubkey }.toSet(),
            canAssignStaffRoles = isOwner || isStaff,
            onDismiss = { showInviteDialog = false },
            onInvite = { q, r ->
                onInviteMember(q, r)
                showInviteDialog = false
            }
        )
    }

    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(if (group.isChannel) stringResource(R.string.leave_channel) else stringResource(R.string.leave_group)) },
            text = { Text("Leave \"${group.name ?: group.groupId}\" and remove it from your active list?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = TgRoseError, contentColor = Color.White),
                    onClick = {
                        confirmLeave = false
                        onLeaveGroup()
                        onDismiss()
                    }
                ) {
                    Text("Leave")
                }
            },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(if (group.isChannel) stringResource(R.string.delete_channel) else stringResource(R.string.delete_group)) },
            text = { Text("Permanently delete \"${group.name ?: group.groupId}\" for all members on the relay (NIP-29 kind 9008)?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = TgRoseError, contentColor = Color.White),
                    onClick = {
                        confirmDelete = false
                        onDeleteGroup()
                        onDismiss()
                    }
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
fun RoleBadge(role: String) {
    val (bg, fg) = when (role) {
        GroupRoles.OWNER -> Color(0xFFF59E0B).copy(alpha = 0.20f) to Color(0xFFD97706)
        GroupRoles.ADMIN -> TgBlue.copy(alpha = 0.18f) to TgBlue
        GroupRoles.MOD -> Color(0xFF0D9488).copy(alpha = 0.18f) to Color(0xFF0D9488)
        GroupRoles.MUTED -> TgAmberConnecting.copy(alpha = 0.20f) to TgAmberConnecting
        GroupRoles.BANNED -> TgRoseError.copy(alpha = 0.18f) to TgRoseError
        else -> Color(0xFF64748B).copy(alpha = 0.15f) to Color(0xFF64748B)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = GroupRoles.label(role),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}

@Composable
private fun PermissionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tg = LocalTelegramColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tg.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tg.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = tg.accent)
        )
    }
}
