package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.collectAsState
import com.example.aura.AuraAvatarRing
import com.example.aura.AuraBelt
import com.example.aura.AuraStore
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.R
import com.example.avatar.AvatarConfig
import com.example.avatar.FunnyAvatarCanvas
import com.example.safety.MediaSafetyShield
import com.example.safety.SafeVisualMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.data.NostrRepository
import com.example.data.ProfileEntity
import com.example.data.UsernameAvailability
import com.example.nostr.Bech32
import com.example.nostr.RelayState
import com.example.nostr.RelayStatus
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.MariagramLightPink
import com.example.ui.theme.MariagramRoyalBlue
import com.example.ui.theme.TgAmberConnecting
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBlueDeep
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError

/**
 * Displays Mariagram's signature origami flamingo vector mark inside its royal-blue badge
 * with an optional soft flamingo-pink halo ring.
 */
@Composable
fun MariagramBrandLogo(
    size: Dp = 96.dp,
    showRing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ringWidth = if (size >= 64.dp) 2.5.dp else 1.5.dp
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (showRing) {
                    Modifier.shadow(
                        elevation = if (size >= 64.dp) 18.dp else 6.dp,
                        shape = CircleShape,
                        ambientColor = MariagramLightPink,
                        spotColor = Color(0xFF4A154B)
                    )
                } else {
                    Modifier
                }
            )
            .clip(CircleShape)
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFF14102E), Color(0xFF2A164B), Color(0xFF4A154B))
                )
            )
            .background(
                androidx.compose.ui.graphics.Brush.radialGradient(
                    listOf(
                        Color(0xFFFA4F9B).copy(alpha = 0.28f),
                        Color(0xFFDF196C).copy(alpha = 0.08f),
                        Color.Transparent
                    )
                )
            )
            .then(
                if (showRing) {
                    Modifier.border(ringWidth, MariagramLightPink.copy(alpha = 0.85f), CircleShape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = "Mariagram logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = 1.24f
                    scaleY = 1.24f
                }
        )
    }
}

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
    allowExternalPhoto: Boolean = true,
    showAuraRing: Boolean = true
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
        palette[(seed.hashCode() and 0x7FFFFFFF) % palette.size]
    }
    val customAvatar = remember(avatarJson) { AvatarConfig.fromJsonString(avatarJson) }
    val safetyMode by MediaSafetyShield.mode.collectAsState()
    val safetyVerdicts by MediaSafetyShield.verdicts.collectAsState()
    val context = LocalContext.current
    val validExternalUrl = allowExternalPhoto && !imageUrl.isNullOrBlank() && imageUrl.startsWith("https://")
    val cachedVerdict = if (validExternalUrl) safetyVerdicts[imageUrl] else null
    val metaFlagged = remember(imageUrl) {
        if (validExternalUrl) MediaSafetyShield.checkMetadata(imageUrl)?.isFlagged == true else false
    }
    val replaceWithSafeAvatar = validExternalUrl && (
        safetyMode == SafeVisualMode.STRICT ||
            (safetyMode == SafeVisualMode.BALANCED && (cachedVerdict?.isFlagged == true || metaFlagged))
        )

    // Lightweight offline pixel screening runs once per unique external avatar URL when Balanced mode is on.
    LaunchedEffect(imageUrl, safetyMode, customAvatar) {
        if (validExternalUrl && customAvatar == null && safetyMode == SafeVisualMode.BALANCED && cachedVerdict == null && imageUrl != null) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val req = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .size(96, 96)
                        .allowHardware(false)
                        .build()
                    val result = ImageLoader(context).execute(req)
                    if (result is SuccessResult) {
                        val bmp = result.drawable.toBitmap(width = 64, height = 64)
                        val verdict = MediaSafetyShield.analyzeBitmap(bmp)
                        MediaSafetyShield.recordVerdict(imageUrl, verdict)
                    }
                }
            }
        }
    }

    val auraSnapshots by AuraStore.snapshots.collectAsState()
    val auraBelt = if (showAuraRing && !isGroup && !isChannel && !isSavedMessages && seed.length == 64) {
        auraSnapshots[seed]?.belt ?: AuraBelt.NONE
    } else {
        AuraBelt.NONE
    }

    AuraAvatarRing(
        belt = auraBelt,
        avatarSize = size
    ) {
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
            validExternalUrl && !replaceWithSafeAvatar -> {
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
}

/**
 * Wraps any external/remote photo with offline MediaSafetyShield screening and community report
 * protection. Flagged (or Strict-mode) media is obscured until the user explicitly taps to reveal.
 */
@Composable
fun SafeRemotePhotoBox(
    model: Any?,
    contentDescription: String,
    safetyKey: String,
    isCommunityFlagged: Boolean = false,
    onReport: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tg = LocalTelegramColors.current
    val safetyMode by MediaSafetyShield.mode.collectAsState()
    val safetyVerdicts by MediaSafetyShield.verdicts.collectAsState()
    val revealedKeys by MediaSafetyShield.revealedKeys.collectAsState()
    val context = LocalContext.current

    val verdict = safetyVerdicts[safetyKey] ?: remember(safetyKey) { MediaSafetyShield.checkMetadata(safetyKey) }
    val isBlurred = remember(safetyKey, isCommunityFlagged, safetyMode, verdict, revealedKeys) {
        MediaSafetyShield.shouldBlurExternalImage(
            key = safetyKey,
            isCommunityFlagged = isCommunityFlagged,
            activeMode = safetyMode,
            revealed = revealedKeys
        )
    }

    LaunchedEffect(model, safetyKey, safetyMode) {
        if (model != null && safetyMode == SafeVisualMode.BALANCED && safetyVerdicts[safetyKey] == null) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val req = ImageRequest.Builder(context)
                        .data(model)
                        .size(128, 128)
                        .allowHardware(false)
                        .build()
                    val result = ImageLoader(context).execute(req)
                    if (result is SuccessResult) {
                        val bmp = result.drawable.toBitmap(width = 64, height = 64)
                        MediaSafetyShield.recordVerdict(safetyKey, MediaSafetyShield.analyzeBitmap(bmp))
                    }
                }
            }
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .then(if (isBlurred) Modifier.blur(26.dp) else Modifier)
        )
        if (isBlurred) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xFF141026).copy(alpha = 0.84f))
                    .clickable { MediaSafetyShield.reveal(safetyKey) }
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "Protected media",
                        tint = MariagramLightPink,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = when {
                            isCommunityFlagged -> "Hidden by community safety reports"
                            safetyMode == SafeVisualMode.STRICT -> "Hidden (Child-Safe Strict Mode)"
                            else -> verdict?.reason?.ifBlank { "Sensitive photo hidden offline" }
                                ?: "Sensitive photo hidden offline"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { MediaSafetyShield.reveal(safetyKey) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Text("Reveal", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (onReport != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = TgRoseError.copy(alpha = 0.90f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onReport() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Flag, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    Text("Report", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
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

/**
 * Compact pill button whose visible background/border hugs its content tightly
 * while preserving a full 48.dp accessible touch target on the outer wrapper.
 */
@Composable
fun SnugPillButton(
    onClick: () -> Unit,
    color: Color,
    modifier: Modifier = Modifier,
    border: BorderStroke? = null,
    shadowElevation: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = color,
            shape = shape,
            border = border,
            shadowElevation = shadowElevation
        ) {
            Box(
                modifier = Modifier.indication(interactionSource, ripple()),
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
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
    SnugPillButton(
        onClick = onClick,
        color = tg.composerFieldBg,
        border = BorderStroke(1.dp, tg.divider)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
                text = com.example.ui.theme.LocaleHelper.ltrIsolate("$connected/$total"),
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
                Text(androidx.compose.ui.res.stringResource(com.example.R.string.resolve_title))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    androidx.compose.ui.res.stringResource(com.example.R.string.resolve_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.resolve_input_label)) },
                    placeholder = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.resolve_input_placeholder)) },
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
                    Text(androidx.compose.ui.res.stringResource(com.example.R.string.common_open))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(androidx.compose.ui.res.stringResource(com.example.R.string.common_cancel))
            }
        }
    )
}

@Composable
fun CreateGroupDialog(
    contacts: List<ProfileEntity>,
    groupRelay: String,
    isChannel: Boolean = false,
    usernameAvailability: UsernameAvailability = UsernameAvailability.Idle,
    onCheckUsername: (String) -> Unit = {},
    onClearUsernameCheck: () -> Unit = {},
    onDismiss: () -> Unit,
    onCreate: (title: String, members: List<String>, tags: String, username: String, isPrivate: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var tagsInput by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(false) }
    var usernameInput by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }

    val cleanHandle = remember(usernameInput) { NostrRepository.normalizeUsername(usernameInput) }
    val usernameBlocked = !isPrivate && cleanHandle.isNotEmpty() && (
        !NostrRepository.isValidUsername(cleanHandle) ||
            usernameAvailability is UsernameAvailability.Taken ||
            usernameAvailability is UsernameAvailability.Invalid
        )

    AlertDialog(
        onDismissRequest = {
            onClearUsernameCheck()
            onDismiss()
        },
        title = {
            Text(
                androidx.compose.ui.res.stringResource(
                    if (isChannel) com.example.R.string.new_channel else com.example.R.string.new_group
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    androidx.compose.ui.res.stringResource(
                        com.example.R.string.create_group_relay_fmt,
                        com.example.ui.theme.LocaleHelper.ltrIsolate(groupRelay.removePrefix("wss://"))
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isPrivate,
                        onClick = { isPrivate = false },
                        leadingIcon = { Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.create_group_public)) },
                        modifier = Modifier.testTag("create_group_public_chip")
                    )
                    FilterChip(
                        selected = isPrivate,
                        onClick = {
                            isPrivate = true
                            usernameInput = ""
                            onClearUsernameCheck()
                        },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.create_group_private)) },
                        modifier = Modifier.testTag("create_group_private_chip")
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = {
                        Text(
                            androidx.compose.ui.res.stringResource(
                                if (isChannel) com.example.R.string.create_channel_name else com.example.R.string.create_group_name
                            )
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_group_title_input")
                )
                if (!isPrivate) {
                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { raw ->
                            val cleaned = raw.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }.take(24)
                            usernameInput = cleaned
                            onCheckUsername(cleaned)
                        },
                        leadingIcon = { Icon(Icons.Filled.AlternateEmail, contentDescription = null) },
                        trailingIcon = {
                            when (usernameAvailability) {
                                is UsernameAvailability.Checking -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                is UsernameAvailability.Available -> if (cleanHandle.isNotEmpty()) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = TgOnlineGreen)
                                else -> {}
                            }
                        },
                        label = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.create_group_username_label)) },
                        placeholder = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.create_group_username_placeholder)) },
                        supportingText = {
                            when {
                                cleanHandle.isEmpty() -> Text(androidx.compose.ui.res.stringResource(com.example.R.string.create_group_username_hint))
                                !NostrRepository.isValidUsername(cleanHandle) -> Text(androidx.compose.ui.res.stringResource(com.example.R.string.create_group_username_rules), color = TgRoseError)
                                usernameAvailability is UsernameAvailability.Available -> Text(androidx.compose.ui.res.stringResource(com.example.R.string.create_group_username_available_fmt, com.example.ui.theme.LocaleHelper.ltrIsolate(cleanHandle)), color = TgOnlineGreen)
                                usernameAvailability is UsernameAvailability.Taken -> Text(androidx.compose.ui.res.stringResource(com.example.R.string.create_group_username_taken_fmt, com.example.ui.theme.LocaleHelper.ltrIsolate(usernameAvailability.handle)), color = TgRoseError)
                                usernameAvailability is UsernameAvailability.Invalid -> Text(usernameAvailability.message, color = TgRoseError)
                                usernameAvailability is UsernameAvailability.Checking -> Text(androidx.compose.ui.res.stringResource(com.example.R.string.create_group_username_checking))
                                else -> {}
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_group_username_input")
                    )
                    OutlinedTextField(
                        value = tagsInput,
                        onValueChange = { tagsInput = it },
                        label = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.create_group_tags_label)) },
                        placeholder = { Text("#nostr, #tech, #music") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_group_tags_input")
                    )
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = androidx.compose.ui.res.stringResource(com.example.R.string.create_group_private_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (contacts.isNotEmpty()) {
                    Text(
                        androidx.compose.ui.res.stringResource(
                            if (isChannel) com.example.R.string.create_channel_invite else com.example.R.string.create_group_add_members
                        ),
                        style = MaterialTheme.typography.titleMedium
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 180.dp)) {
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
                onClick = {
                    val handle = if (isPrivate) "" else cleanHandle
                    val tags = if (isPrivate) "" else tagsInput
                    onClearUsernameCheck()
                    onCreate(title, selected.toList(), tags, handle, isPrivate)
                },
                enabled = title.isNotBlank() && !usernameBlocked,
                modifier = Modifier.testTag("create_group_confirm_button")
            ) {
                Text(androidx.compose.ui.res.stringResource(com.example.R.string.common_create))
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onClearUsernameCheck()
                onDismiss()
            }) {
                Text(androidx.compose.ui.res.stringResource(com.example.R.string.common_cancel))
            }
        }
    )
}
