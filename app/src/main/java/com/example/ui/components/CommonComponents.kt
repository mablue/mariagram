package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.avatar.AvatarConfig
import com.example.avatar.FunnyAvatarCanvas
import com.example.data.ProfileEntity
import com.example.nostr.Bech32
import com.example.nostr.RelayState
import com.example.nostr.RelayStatus
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgAmberConnecting
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBlueDeep
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError
import kotlin.math.absoluteValue

@Composable
fun NostrAvatar(
    title: String,
    imageUrl: String?,
    isGroup: Boolean,
    seed: String,
    size: Dp = 52.dp,
    isSavedMessages: Boolean = false,
    isChannel: Boolean = false,
    avatarJson: String? = null,
    preferFullBody: Boolean = false,
    allowExternalPhoto: Boolean = true
) {
    val palette = listOf(
        Color(0xFFFF885E) to Color(0xFFFF516A),
        Color(0xFFFFCD6A) to Color(0xFFFFA85C),
        Color(0xFF82B1FF) to Color(0xFF665FFF),
        Color(0xFFA0DE7E) to Color(0xFF54CB68),
        Color(0xFF53EDD6) to Color(0xFF28C9B7),
        Color(0xFF72D5FD) to Color(0xFF2A9EF1),
        Color(0xFFE0A2F3) to Color(0xFFD669ED)
    )
    val pair = if (isSavedMessages) {
        TgBlueDeep to TgBlue
    } else {
        palette[(seed.hashCode().absoluteValue) % palette.size]
    }
    val customAvatar = remember(avatarJson) { AvatarConfig.fromJsonString(avatarJson) }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(pair.first, pair.second))),
        contentAlignment = Alignment.Center
    ) {
        when {
            isSavedMessages -> {
                Icon(
                    imageVector = Icons.Filled.Bookmark,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.52f)
                )
            }
            customAvatar != null -> {
                FunnyAvatarCanvas(
                    config = customAvatar,
                    headOnly = !preferFullBody,
                    modifier = Modifier.matchParentSize()
                )
            }
            allowExternalPhoto && !imageUrl.isNullOrBlank() && imageUrl.startsWith("https://") -> {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            isChannel -> {
                Icon(
                    imageVector = Icons.Filled.Campaign,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.52f)
                )
            }
            isGroup -> {
                Icon(
                    imageVector = Icons.Filled.Group,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.5f)
                )
            }
            else -> {
                FunnyAvatarCanvas(
                    config = AvatarConfig.fromSeed(seed),
                    headOnly = !preferFullBody,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
    }
}

@Composable
fun TelegramSettingsIcon(
    icon: ImageVector,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun RelayStatusBadge(statuses: List<RelayStatus>, onClick: () -> Unit) {
    val tg = LocalTelegramColors.current
    val connected = statuses.count { it.state == RelayState.CONNECTED }
    val connecting = statuses.any { it.state == RelayState.CONNECTING }
    val total = statuses.size
    val dotColor = when {
        connected > 0 -> TgOnlineGreen
        connecting -> TgAmberConnecting
        else -> TgRoseError
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = tg.composerFieldBg,
        modifier = Modifier.border(1.dp, tg.divider, RoundedCornerShape(999.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = "$connected/$total",
                style = MaterialTheme.typography.labelMedium,
                color = tg.textPrimary
            )
        }
    }
}

@Composable
fun ResolveTargetDialog(
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onResolve: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("New Encrypted Chat")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Enter a Nostr npub, 64-char hex pubkey, NIP-05 identifier (user@domain), or NIP-29 group address (host'groupId).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Recipient or Group") },
                    placeholder = { Text("npub1… or groups.0xchat.com'id") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resolve_input")
                )
                if (error != null) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onResolve(query) },
                enabled = !busy && query.isNotBlank(),
                modifier = Modifier.testTag("resolve_confirm_button")
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Open")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CreateGroupDialog(
    contacts: List<ProfileEntity>,
    groupRelay: String,
    isChannel: Boolean = false,
    onDismiss: () -> Unit,
    onCreate: (String, List<String>, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var tagsInput by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isChannel) "New Broadcast Channel" else "New Group") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "NIP-29 Relay: ${groupRelay.removePrefix("wss://")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isChannel) "Channel name" else "Group name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_group_title_input")
                )
                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    label = { Text("Discovery tags (optional)") },
                    placeholder = { Text("#nostr, #tech, #music") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_group_tags_input")
                )
                if (contacts.isNotEmpty()) {
                    Text(if (isChannel) "Invite subscribers" else "Add members", style = MaterialTheme.typography.titleMedium)
                    LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                        items(contacts, key = { it.pubkey }) { profile ->
                            val checked = profile.pubkey in selected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selected.remove(profile.pubkey) else selected.add(profile.pubkey)
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (it) selected.add(profile.pubkey) else selected.remove(profile.pubkey)
                                    }
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = profile.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(profile.pubkey),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, selected.toList(), tagsInput) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("create_group_confirm_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
