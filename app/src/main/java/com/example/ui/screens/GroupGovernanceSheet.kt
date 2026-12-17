package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GroupEntity
import com.example.data.GroupMemberEntity
import com.example.data.GroupRoles
import com.example.data.ProfileEntity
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
        tags: String
    ) -> Unit,
    onSetMemberRole: (pubkey: String, role: String) -> Unit,
    onRemoveMember: (pubkey: String) -> Unit
) {
    val tg = LocalTelegramColors.current
    val selfMember = memberEntities.firstOrNull { it.pubkey == selfPubkey }
    val selfRole = selfMember?.role ?: if (group.ownerPubkey == selfPubkey) GroupRoles.OWNER else GroupRoles.MEMBER
    val isStaff = GroupRoles.isPrivileged(selfRole)

    var selectedTab by remember { mutableIntStateOf(0) }
    var name by remember(group.chatKey, group.name) { mutableStateOf(group.name.orEmpty()) }
    var about by remember(group.chatKey, group.about) { mutableStateOf(group.about.orEmpty()) }
    var tags by remember(group.chatKey, group.tags) { mutableStateOf(group.tags) }
    var isBroadcastOnly by remember(group.chatKey, group.isBroadcastOnly) { mutableStateOf(group.isBroadcastOnly) }
    var slowModeSec by remember(group.chatKey, group.slowModeSec) { mutableIntStateOf(group.slowModeSec) }
    var canSendMedia by remember(group.chatKey, group.canSendMedia) { mutableStateOf(group.canSendMedia) }
    var canSendLinks by remember(group.chatKey, group.canSendLinks) { mutableStateOf(group.canSendLinks) }
    var canAddMembers by remember(group.chatKey, group.canAddMembers) { mutableStateOf(group.canAddMembers) }
    var antiSpamEnabled by remember(group.chatKey, group.antiSpamEnabled) { mutableStateOf(group.antiSpamEnabled) }
    var blockedWords by remember(group.chatKey, group.blockedWords) { mutableStateOf(group.blockedWords) }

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
                .heightIn(max = 660.dp)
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
                                text = if (group.isChannel) "Channel Management" else "Group Permissions & Anti-Spam",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = tg.textPrimary
                            )
                            Text(
                                text = "Your role: ${GroupRoles.label(selfRole)}",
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
                    text = { Text("Rules & Anti-Spam", fontWeight = if (selectedTab == 0) FontWeight.SemiBold else FontWeight.Normal) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Members & Roles (${sortedMembers.size})", fontWeight = if (selectedTab == 1) FontWeight.SemiBold else FontWeight.Normal) }
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(color = tg.cardBg, shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("IDENTITY", style = MaterialTheme.typography.labelMedium, color = tg.accent, fontWeight = FontWeight.SemiBold)
                                OutlinedTextField(
                                    value = name,
                                    onValueChange = { if (isStaff) name = it },
                                    enabled = isStaff,
                                    label = { Text(if (group.isChannel) "Channel name" else "Group name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = about,
                                    onValueChange = { if (isStaff) about = it },
                                    enabled = isStaff,
                                    label = { Text("Description / Rules") },
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = tags,
                                    onValueChange = { if (isStaff) tags = it },
                                    enabled = isStaff,
                                    label = { Text("Discovery #tags") },
                                    placeholder = { Text("#nostr, #community, #tech") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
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
                                    enabled = isStaff,
                                    onCheckedChange = { isBroadcastOnly = it }
                                )
                                HorizontalDivider(color = tg.divider)
                                PermissionToggleRow(
                                    title = "Allow Media Attachments",
                                    subtitle = "Photos, files & voice notes",
                                    checked = canSendMedia,
                                    enabled = isStaff,
                                    onCheckedChange = { canSendMedia = it }
                                )
                                HorizontalDivider(color = tg.divider)
                                PermissionToggleRow(
                                    title = "Allow Links & URLs",
                                    subtitle = "Block external links when off",
                                    checked = canSendLinks,
                                    enabled = isStaff,
                                    onCheckedChange = { canSendLinks = it }
                                )
                                HorizontalDivider(color = tg.divider)
                                PermissionToggleRow(
                                    title = "Allow Inviting Members",
                                    subtitle = "Regular members can share & add peers",
                                    checked = canAddMembers,
                                    enabled = isStaff,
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
                                            onClick = { if (isStaff) slowModeSec = sec },
                                            enabled = isStaff,
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                HorizontalDivider(color = tg.divider)
                                PermissionToggleRow(
                                    title = "Auto Flood & Duplicate Shield",
                                    subtitle = "Auto-mute burst spammers & duplicate messages",
                                    checked = antiSpamEnabled,
                                    enabled = isStaff,
                                    onCheckedChange = { antiSpamEnabled = it }
                                )
                                OutlinedTextField(
                                    value = blockedWords,
                                    onValueChange = { if (isStaff) blockedWords = it },
                                    enabled = isStaff,
                                    label = { Text("Blocked keywords (comma-separated)") },
                                    placeholder = { Text("airdrop, scam, promo") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    if (isStaff) {
                        item {
                            Button(
                                onClick = {
                                    onSaveSettings(
                                        name,
                                        about,
                                        isBroadcastOnly,
                                        slowModeSec,
                                        canSendMedia,
                                        canSendLinks,
                                        canAddMembers,
                                        antiSpamEnabled,
                                        blockedWords,
                                        tags
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TgBlue, contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("save_group_permissions_button")
                            ) {
                                Text("Save & Publish Rules to Relay", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(sortedMembers, key = { it.pubkey }) { member ->
                        val prof = allProfiles[member.pubkey]
                        val displayName = prof?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(member.pubkey)
                        val canMod = member.pubkey != selfPubkey && GroupRoles.canModerate(selfRole, member.role)
                        var menuOpen by remember { mutableStateOf(false) }

                        Surface(
                            color = tg.cardBg,
                            modifier = Modifier.fillMaxWidth()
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
                                        Text(
                                            text = prof?.nip05 ?: Bech32.shortNpub(member.pubkey),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tg.textSecondary
                                        )
                                    }
                                    if (canMod) {
                                        Box {
                                            IconButton(onClick = { menuOpen = true }) {
                                                Icon(Icons.Filled.MoreVert, contentDescription = "Manage member role", tint = tg.textSecondary)
                                            }
                                            DropdownMenu(
                                                expanded = menuOpen,
                                                onDismissRequest = { menuOpen = false }
                                            ) {
                                                if (selfRole == GroupRoles.OWNER) {
                                                    DropdownMenuItem(
                                                        text = { Text("Promote to Admin") },
                                                        onClick = {
                                                            menuOpen = false
                                                            onSetMemberRole(member.pubkey, GroupRoles.ADMIN)
                                                        }
                                                    )
                                                }
                                                DropdownMenuItem(
                                                    text = { Text("Set as Moderator") },
                                                    onClick = {
                                                        menuOpen = false
                                                        onSetMemberRole(member.pubkey, GroupRoles.MOD)
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Set as Member") },
                                                    onClick = {
                                                        menuOpen = false
                                                        onSetMemberRole(member.pubkey, GroupRoles.MEMBER)
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Mute Member", color = TgAmberConnecting) },
                                                    onClick = {
                                                        menuOpen = false
                                                        onSetMemberRole(member.pubkey, GroupRoles.MUTED)
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Ban Member", color = TgRoseError) },
                                                    onClick = {
                                                        menuOpen = false
                                                        onSetMemberRole(member.pubkey, GroupRoles.BANNED)
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Kick / Remove", color = TgRoseError) },
                                                    onClick = {
                                                        menuOpen = false
                                                        onRemoveMember(member.pubkey)
                                                    }
                                                )
                                            }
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
