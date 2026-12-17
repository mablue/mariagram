package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdminPermissions
import com.example.data.GroupMemberEntity
import com.example.data.GroupRoles
import com.example.data.MemberRestrictions
import com.example.data.ProfileEntity
import com.example.nostr.Bech32
import com.example.ui.components.NostrAvatar
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgAmberConnecting
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgRoseError

@Composable
fun MemberPermissionsDialog(
    member: GroupMemberEntity,
    displayName: String,
    selfRole: String,
    canPromoteAdmins: Boolean,
    onDismiss: () -> Unit,
    onSavePermissions: (
        role: String,
        customTitle: String,
        permissionsJson: String,
        mutedUntilSec: Long
    ) -> Unit,
    onTransferOwnership: () -> Unit,
    onRemoveMember: () -> Unit
) {
    val tg = LocalTelegramColors.current
    var selectedRole by remember(member.pubkey) { mutableStateOf(member.role) }
    var customTitle by remember(member.pubkey) { mutableStateOf(member.customTitle) }
    var adminPerms by remember(member.pubkey) { mutableStateOf(AdminPermissions.fromMember(member)) }
    var memberRestr by remember(member.pubkey) { mutableStateOf(MemberRestrictions.fromMember(member)) }
    var muteHours by remember(member.pubkey) { mutableLongStateOf(24L) }
    var confirmTransfer by remember { mutableStateOf(false) }

    val canEditAdminPerms = selfRole == GroupRoles.OWNER || canPromoteAdmins
    val roleOptions = buildList {
        if (canEditAdminPerms) add(GroupRoles.ADMIN)
        add(GroupRoles.MOD)
        add(GroupRoles.MEMBER)
        add(GroupRoles.MUTED)
        add(GroupRoles.BANNED)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(stringResource(R.string.member_permissions_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(displayName, style = MaterialTheme.typography.labelMedium, color = tg.accent)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Role", style = MaterialTheme.typography.labelMedium, color = tg.accent, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    roleOptions.forEach { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = {
                                selectedRole = role
                                if (role == GroupRoles.ADMIN && member.role != GroupRoles.ADMIN) {
                                    adminPerms = AdminPermissions.adminDefaults()
                                } else if (role == GroupRoles.MOD && member.role != GroupRoles.MOD) {
                                    adminPerms = AdminPermissions.modDefaults()
                                }
                            },
                            label = { Text(GroupRoles.label(role)) }
                        )
                    }
                }

                if (selectedRole == GroupRoles.ADMIN || selectedRole == GroupRoles.MOD || selectedRole == GroupRoles.OWNER) {
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it.take(32) },
                        label = { Text(stringResource(R.string.custom_badge_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Admin Granular Permissions", style = MaterialTheme.typography.labelMedium, color = tg.accent, fontWeight = FontWeight.SemiBold)
                    PermSwitch("Change group/channel info", adminPerms.canChangeInfo) {
                        adminPerms = adminPerms.copy(canChangeInfo = it)
                    }
                    PermSwitch("Delete others' messages", adminPerms.canDeleteMessages) {
                        adminPerms = adminPerms.copy(canDeleteMessages = it)
                    }
                    PermSwitch("Edit channel/group posts", adminPerms.canEditMessages) {
                        adminPerms = adminPerms.copy(canEditMessages = it)
                    }
                    PermSwitch("Ban & mute users", adminPerms.canBanUsers) {
                        adminPerms = adminPerms.copy(canBanUsers = it)
                    }
                    PermSwitch("Invite & add members", adminPerms.canInviteUsers) {
                        adminPerms = adminPerms.copy(canInviteUsers = it)
                    }
                    PermSwitch("Pin messages", adminPerms.canPinMessages) {
                        adminPerms = adminPerms.copy(canPinMessages = it)
                    }
                    PermSwitch("Manage polls", adminPerms.canManagePolls) {
                        adminPerms = adminPerms.copy(canManagePolls = it)
                    }
                    if (selfRole == GroupRoles.OWNER) {
                        PermSwitch("Promote / manage admins", adminPerms.canPromoteAdmins) {
                            adminPerms = adminPerms.copy(canPromoteAdmins = it)
                        }
                    }
                } else if (selectedRole == GroupRoles.MEMBER) {
                    Text("Member Content Permissions", style = MaterialTheme.typography.labelMedium, color = tg.accent, fontWeight = FontWeight.SemiBold)
                    PermSwitch("Send text messages", memberRestr.canSendText) {
                        memberRestr = memberRestr.copy(canSendText = it)
                    }
                    PermSwitch("Send photos, files & voice", memberRestr.canSendMedia) {
                        memberRestr = memberRestr.copy(canSendMedia = it)
                    }
                    PermSwitch("Embed links & URLs", memberRestr.canSendLinks) {
                        memberRestr = memberRestr.copy(canSendLinks = it)
                    }
                    PermSwitch("Create polls", memberRestr.canSendPolls) {
                        memberRestr = memberRestr.copy(canSendPolls = it)
                    }
                    PermSwitch("Send stickers & mini-apps", memberRestr.canSendStickers) {
                        memberRestr = memberRestr.copy(canSendStickers = it)
                    }
                } else if (selectedRole == GroupRoles.MUTED) {
                    Text(stringResource(R.string.mute_duration_label), style = MaterialTheme.typography.labelMedium, color = TgAmberConnecting, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1L to "1h", 24L to "24h", 168L to "7d", 0L to "Permanent").forEach { (h, label) ->
                            FilterChip(
                                selected = muteHours == h,
                                onClick = { muteHours = h },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = tg.divider)
                if (selfRole == GroupRoles.OWNER) {
                    OutlinedButton(
                        onClick = { confirmTransfer = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.transfer_ownership))
                    }
                }
                OutlinedButton(
                    onClick = onRemoveMember,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TgRoseError),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Kick / Remove Member")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val json = when (selectedRole) {
                        GroupRoles.OWNER, GroupRoles.ADMIN, GroupRoles.MOD -> adminPerms.toJson()
                        GroupRoles.MEMBER -> memberRestr.toJson()
                        else -> ""
                    }
                    val mutedUntil = if (selectedRole == GroupRoles.MUTED && muteHours > 0L) {
                        System.currentTimeMillis() / 1000L + muteHours * 3600L
                    } else {
                        0L
                    }
                    onSavePermissions(selectedRole, customTitle.trim(), json, mutedUntil)
                },
                colors = ButtonDefaults.buttonColors(containerColor = TgBlue, contentColor = Color.White),
                modifier = Modifier.testTag("save_member_permissions_button")
            ) {
                Text(stringResource(R.string.save_permissions))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )

    if (confirmTransfer) {
        AlertDialog(
            onDismissRequest = { confirmTransfer = false },
            title = { Text(stringResource(R.string.transfer_ownership)) },
            text = { Text("Transferring ownership to $displayName will demote you to Admin. Continue?") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmTransfer = false
                        onTransferOwnership()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TgAmberConnecting, contentColor = Color.White)
                ) {
                    Text(stringResource(R.string.transfer_ownership))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmTransfer = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun PermSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tg = LocalTelegramColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = tg.textPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = tg.accent)
        )
    }
}

@Composable
fun InviteMemberDialog(
    contacts: List<ProfileEntity>,
    existingMemberPubkeys: Set<String>,
    canAssignStaffRoles: Boolean,
    onDismiss: () -> Unit,
    onInvite: (queryOrPubkey: String, role: String) -> Unit
) {
    val tg = LocalTelegramColors.current
    var query by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(GroupRoles.MEMBER) }
    val candidates = remember(contacts, existingMemberPubkeys) {
        contacts.filter { it.pubkey !in existingMemberPubkeys }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = TgBlue)
                Text(stringResource(R.string.invite_member))
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("npub1…, hex key, or user@domain") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (canAssignStaffRoles) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(GroupRoles.MEMBER, GroupRoles.MOD, GroupRoles.ADMIN).forEach { r ->
                            FilterChip(
                                selected = role == r,
                                onClick = { role = r },
                                label = { Text(GroupRoles.label(r)) }
                            )
                        }
                    }
                }
                if (candidates.isNotEmpty()) {
                    Text("Contacts", style = MaterialTheme.typography.labelMedium, color = tg.accent)
                    LazyColumn(modifier = Modifier.heightIn(max = 180.dp)) {
                        items(candidates, key = { it.pubkey }) { prof ->
                            val name = prof.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(prof.pubkey)
                            Surface(
                                onClick = { onInvite(prof.pubkey, role) },
                                color = Color.Transparent,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    NostrAvatar(
                                        title = name,
                                        imageUrl = prof.picture,
                                        isGroup = false,
                                        seed = prof.pubkey,
                                        avatarJson = prof.avatarJson,
                                        size = 36.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(name, style = MaterialTheme.typography.bodyMedium, color = tg.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text("Add", style = MaterialTheme.typography.labelMedium, color = TgBlue, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onInvite(query.trim(), role) },
                enabled = query.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
