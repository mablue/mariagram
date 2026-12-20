package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.avatar.AvatarConfig
import com.example.avatar.AvatarPose
import com.example.avatar.FunnyAvatarCanvas
import com.example.data.BotAppEntity
import com.example.data.CollectiveSnapshot
import com.example.data.DialogItem
import com.example.data.DialogStateEntity
import com.example.data.GroupEntity
import com.example.data.GroupMemberEntity
import com.example.data.GroupRoles
import com.example.data.MediaEntity
import com.example.data.MessageEntity
import com.example.data.NostrRepository
import com.example.data.ProfileEntity
import com.example.data.SecretChatSecurity
import com.example.data.UsernameAvailability
import com.example.nostr.Bech32
import com.example.ui.components.NostrAvatar
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportRequest
import com.example.ui.components.SnugPillButton
import com.example.ui.components.TelegramChatWallpaper
import com.example.ui.components.TelegramSettingsIcon
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBlueDeep
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val QUICK_EMOJIS = listOf("👍", "❤️", "🔥", "😂", "😮", "🎉")
private val PICKER_EMOJIS = listOf(
    "👍", "❤️", "😂", "😮", "😢", "🙏", "🔥", "🎉",
    "🚀", "✨", "👀", "💯", "🤝", "😍", "🥳", "⚡"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    dialogKey: String,
    selfPubkey: String,
    selfProfile: ProfileEntity?,
    peerProfile: ProfileEntity?,
    group: GroupEntity?,
    groupMembers: List<String>,
    groupMemberEntities: List<GroupMemberEntity>,
    dialogState: DialogStateEntity?,
    allDialogs: List<DialogItem>,
    allProfiles: Map<String, ProfileEntity>,
    bots: List<BotAppEntity>,
    messages: List<MessageEntity>,
    mediaMap: Map<String, MediaEntity>,
    userLocation: Pair<Double, Double>?,
    nowSec: Long,
    actionNotice: String?,
    onClearActionNotice: () -> Unit,
    sendingMedia: Boolean,
    showBackButton: Boolean,
    hideReportedDefault: Boolean,
    isTrustedPeer: Boolean = false,
    groupUsernameAvailability: UsernameAvailability = UsernameAvailability.Idle,
    onCheckGroupUsername: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onClearGroupUsernameCheck: () -> Unit = {},
    quarantinedMessages: List<MessageEntity> = emptyList(),
    activeQuarantinedCount: Int = 0,
    collectiveSnapshot: CollectiveSnapshot = CollectiveSnapshot(),
    onRestoreQuarantined: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteQuarantined: (String) -> Unit = {},
    onVoteReport: (String, String, String) -> Unit = { _, _, _ -> },
    onVoteReporter: (String, String, String) -> Unit = { _, _, _ -> },
    onBack: () -> Unit,
    onSendMessage: (String, MessageEntity?, String?) -> Unit,
    onScheduleMessage: (String, String, Long) -> Unit,
    onEditMessage: (String, String) -> Unit,
    onPinMessage: (String, MessageEntity) -> Unit,
    onUnpinMessage: (String) -> Unit,
    onSetAutoDelete: (String, Long) -> Unit,
    onToggleSecretMode: (String) -> Unit,
    onSetScreenshotProtected: (String, Boolean) -> Unit,
    onNukeChat: (String) -> Unit,
    onUpdateGroupSettings: (String, String, String, Boolean, Int, Boolean, Boolean, Boolean, Boolean, String, String, Boolean, String?, Boolean?) -> Unit,
    onUpdateMemberPermissionsAndRole: (String, String, String, String, String, Long) -> Unit = { _, _, _, _, _, _ -> },
    onInviteMember: (String, String, String) -> Unit = { _, _, _ -> },
    onTransferOwnership: (String, String) -> Unit = { _, _ -> },
    onLeaveGroup: (String) -> Unit = {},
    onDeleteGroup: (String) -> Unit = {},
    onRemoveGroupMember: (String, String) -> Unit,
    onBanSpamMessage: (String, String, String) -> Unit,
    onSendVoiceFile: (File, Int) -> Unit,
    onSendPoll: (String, List<String>) -> Unit,
    onVotePoll: (String, Int) -> Unit,
    onSendLocation: (Double, Double, String) -> Unit,
    onOpenOnMap: (Double, Double) -> Unit,
    onSendAvatarSticker: (AvatarPose) -> Unit,
    onSendAnimatedSticker: (com.example.avatar.AnimatedStickerId) -> Unit = { onSendAvatarSticker(it.pose) },
    onStartAudioCall: (String) -> Unit = {},
    onSendMiniAppCard: (String, BotAppEntity) -> Unit,
    onCreateBot: (String, String, String, String, String, List<Pair<String, String>>) -> Unit,
    onEditBot: (String, String, String, String, String, String, List<Pair<String, String>>) -> Unit = { _, _, _, _, _, _, _ -> },
    onLikeBot: (String) -> Unit = {},
    onDeleteBot: (String) -> Unit,
    onUpdateBotHighScore: (String, Int) -> Unit,
    onSendAttachment: (Uri) -> Unit,
    onDownloadMedia: (MediaEntity) -> Unit,
    onToggleReaction: (String, String) -> Unit,
    onForwardMessage: (String, MessageEntity) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onToggleContact: (String) -> Unit,
    onToggleProfileLike: (String) -> Unit = {},
    onToggleGroupLike: (String) -> Unit = {},
    onToggleMute: (String) -> Unit,
    onSaveDraft: (String, String) -> Unit,
    onDeleteDialog: (String) -> Unit,
    onReportTarget: (String, String, String, String, String, Boolean) -> Unit
) {
    BackHandler(enabled = showBackButton) {
        onBack()
    }

    val tg = LocalTelegramColors.current
    val context = LocalContext.current
    val isGroup = NostrRepository.isGroupDialog(dialogKey)
    val peerPubkey = NostrRepository.extractDmPubkey(dialogKey)
    val isSavedMessages = !isGroup && peerPubkey == selfPubkey
    val isMuted = dialogState?.isMuted == true
    val isSecretChat = dialogState?.isSecretChat == true
    val screenshotProtected = dialogState?.screenshotProtected == true
    val autoDeleteSec = dialogState?.autoDeleteSec ?: 0L

    val selfMember = remember(groupMemberEntities, selfPubkey) {
        groupMemberEntities.firstOrNull { it.pubkey == selfPubkey }
    }
    val selfGroupRole = remember(selfMember, group, selfPubkey) {
        selfMember?.role
            ?: if (group?.ownerPubkey == selfPubkey) GroupRoles.OWNER else GroupRoles.MEMBER
    }
    val isStaff = GroupRoles.isPrivileged(selfGroupRole)
    val canEditAnyMsg = isGroup && (selfGroupRole == GroupRoles.OWNER || GroupRoles.hasAdminPermission(selfMember) { it.canEditMessages })
    val canDeleteAnyMsg = isGroup && (selfGroupRole == GroupRoles.OWNER || GroupRoles.hasAdminPermission(selfMember) { it.canDeleteMessages })
    val canBanAnyUser = isGroup && (selfGroupRole == GroupRoles.OWNER || GroupRoles.hasAdminPermission(selfMember) { it.canBanUsers })
    val canPinAnyMsg = !isGroup || selfGroupRole == GroupRoles.OWNER || GroupRoles.hasAdminPermission(selfMember) { it.canPinMessages }
    val isBroadcastLocked = isGroup && group?.isBroadcastOnly == true && !isStaff
    val isMutedOrBanned = isGroup && (selfGroupRole == GroupRoles.MUTED || selfGroupRole == GroupRoles.BANNED)

    val title = when {
        isSavedMessages -> stringResource(R.string.saved_messages)
        isGroup -> group?.name?.takeIf { it.isNotBlank() } ?: group?.groupId ?: "Group"
        else -> peerProfile?.name?.takeIf { it.isNotBlank() } ?: peerPubkey?.let { Bech32.shortNpub(it) } ?: "Chat"
    }
    val peerHandle = peerProfile?.username?.takeIf { NostrRepository.isValidUsername(it) }?.let { "@$it" }
    val subtitle = when {
        sendingMedia -> "sending encrypted media…"
        isSavedMessages -> "cloud notes & media"
        isGroup && group?.isChannel == true -> "Broadcast Channel • ${groupMembers.size.coerceAtLeast(1)} subscribers"
        isGroup -> buildString {
            append("${groupMembers.size.coerceAtLeast(1)} members")
            if ((group?.slowModeSec ?: 0) > 0) append(" • Slow ${group?.slowModeSec}s")
            if (group?.antiSpamEnabled == true) append(" • Anti-Spam")
        }
        isSecretChat -> "Secret Chat • Auto-delete ${if (autoDeleteSec > 0L) "${autoDeleteSec}s" else "on"}"
        autoDeleteSec > 0L -> "NIP-17 • Auto-delete ${autoDeleteSec}s"
        peerHandle != null -> "$peerHandle • NIP-17 encrypted"
        else -> peerProfile?.nip05 ?: "NIP-17 encrypted"
    }

    var input by remember(dialogKey) { mutableStateOf(dialogState?.draftText.orEmpty()) }
    LaunchedEffect(dialogKey, dialogState?.draftText) {
        if (input.isEmpty() && !dialogState?.draftText.isNullOrEmpty()) {
            input = dialogState?.draftText.orEmpty()
        }
    }

    var replyTarget by remember(dialogKey) { mutableStateOf<MessageEntity?>(null) }
    var editTarget by remember(dialogKey) { mutableStateOf<MessageEntity?>(null) }
    var contextTarget by remember { mutableStateOf<MessageEntity?>(null) }
    var forwardTarget by remember { mutableStateOf<MessageEntity?>(null) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showEmojiTray by remember { mutableStateOf(false) }
    var trayTabIndex by remember { mutableIntStateOf(0) } // 0 = Emoji, 1 = Avatar Stickers
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var showGroupGovernance by remember { mutableStateOf(false) }
    var showBotStudio by remember { mutableStateOf(false) }
    var runningMiniApp by remember { mutableStateOf<BotAppEntity?>(null) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showInChatSearch by remember { mutableStateOf(false) }
    var inChatQuery by remember { mutableStateOf("") }
    var searchMatchIdx by remember { mutableIntStateOf(0) }
    var fullscreenImageFile by remember { mutableStateOf<File?>(null) }
    var reportRequest by remember { mutableStateOf<ReportRequest?>(null) }
    var showCollectiveSafety by remember { mutableStateOf(false) }

    var voiceSession by remember { mutableStateOf<VoiceRecorderSession?>(null) }
    var recordingElapsedSec by remember { mutableIntStateOf(0) }

    LaunchedEffect(voiceSession) {
        if (voiceSession != null) {
            recordingElapsedSec = 0
            while (voiceSession != null) {
                delay(1000L)
                recordingElapsedSec++
            }
        }
    }

    DisposableEffect(dialogKey) {
        onDispose {
            onSaveDraft(dialogKey, input)
            voiceSession?.cancel()
            voiceSession = null
        }
    }

    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(actionNotice) {
        if (!actionNotice.isNullOrBlank()) {
            snackbarHostState.showSnackbar(actionNotice)
            onClearActionNotice()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val s = VoiceRecorderSession(context)
            if (s.start()) voiceSession = s
        } else {
            scope.launch { snackbarHostState.showSnackbar("Microphone permission required for voice notes") }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onSendAttachment(uri)
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onSendAttachment(uri)
    }

    val matchingIndices = remember(messages, inChatQuery) {
        if (inChatQuery.isBlank()) emptyList()
        else messages.mapIndexedNotNull { idx, m ->
            if (m.text.contains(inChatQuery, ignoreCase = true)) idx else null
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty() && !showInChatSearch) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun resolveSenderName(msg: MessageEntity): String {
        if (msg.isOutgoing) return "You"
        val prof = allProfiles[msg.senderPubkey]
        return prof?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(msg.senderPubkey)
    }

    fun submitText() {
        if (input.isNotBlank()) {
            val editing = editTarget
            if (editing != null) {
                onEditMessage(editing.eventId, input)
                editTarget = null
            } else {
                val reply = replyTarget
                val replySender = reply?.let { resolveSenderName(it) }
                onSendMessage(input, reply, replySender)
                replyTarget = null
            }
            input = ""
            showEmojiTray = false
        }
    }

    Scaffold(
        containerColor = tg.windowBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(color = tg.topBarBg) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    if (showInChatSearch) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                showInChatSearch = false
                                inChatQuery = ""
                            }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close search", tint = tg.textPrimary)
                            }
                            BasicTextField(
                                value = inChatQuery,
                                onValueChange = {
                                    inChatQuery = it
                                    searchMatchIdx = 0
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = tg.textPrimary),
                                cursorBrush = SolidColor(tg.accent),
                                modifier = Modifier.weight(1f)
                            ) { inner ->
                                if (inChatQuery.isEmpty()) {
                                    Text("Search in chat…", color = tg.textSecondary, style = MaterialTheme.typography.bodyLarge)
                                }
                                inner()
                            }
                            if (matchingIndices.isNotEmpty()) {
                                Text(
                                    text = "${searchMatchIdx + 1}/${matchingIndices.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tg.textSecondary
                                )
                                IconButton(onClick = {
                                    val next = (searchMatchIdx - 1 + matchingIndices.size) % matchingIndices.size
                                    searchMatchIdx = next
                                    scope.launch { listState.animateScrollToItem(matchingIndices[next]) }
                                }) {
                                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Previous match", tint = tg.textPrimary)
                                }
                                IconButton(onClick = {
                                    val next = (searchMatchIdx + 1) % matchingIndices.size
                                    searchMatchIdx = next
                                    scope.launch { listState.animateScrollToItem(matchingIndices[next]) }
                                }) {
                                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Next match", tint = tg.textPrimary)
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showBackButton) {
                                IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tg.textPrimary)
                                }
                            } else {
                                Spacer(Modifier.width(12.dp))
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showInfoSheet = true }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NostrAvatar(
                                    title = title,
                                    imageUrl = if (isGroup) group?.picture else peerProfile?.picture,
                                    isGroup = isGroup,
                                    isChannel = group?.isChannel == true,
                                    seed = peerPubkey ?: group?.chatKey ?: dialogKey,
                                    avatarJson = if (isGroup) null else peerProfile?.avatarJson,
                                    size = 40.dp,
                                    isSavedMessages = isSavedMessages,
                                    allowExternalPhoto = isTrustedPeer
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tg.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isMuted) {
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                Icons.Filled.NotificationsOff,
                                                contentDescription = "Muted",
                                                tint = tg.textSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sendingMedia) tg.accent else tg.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (!isGroup && !isSavedMessages && peerPubkey != null) {
                                val micCallLauncher = rememberLauncherForActivityResult(
                                    contract = ActivityResultContracts.RequestPermission()
                                ) { granted ->
                                    if (granted) onStartAudioCall(peerPubkey)
                                }
                                IconButton(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            onStartAudioCall(peerPubkey)
                                        } else {
                                            micCallLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    modifier = Modifier.testTag("chat_audio_call_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Call,
                                        contentDescription = "Start voice call",
                                        tint = tg.accent
                                    )
                                }
                            }
                            Box {
                                IconButton(onClick = { showOverflowMenu = true }) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = "More options", tint = tg.textPrimary)
                                }
                                DropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("View Info") },
                                        onClick = {
                                            showOverflowMenu = false
                                            showInfoSheet = true
                                        }
                                    )
                                    if (isGroup && group != null) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (group.isChannel) {
                                                        stringResource(R.string.channel_management_title)
                                                    } else {
                                                        stringResource(R.string.group_management_title)
                                                    }
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                showGroupGovernance = true
                                            }
                                        )
                                    } else if (!isSavedMessages) {
                                        DropdownMenuItem(
                                            text = { Text(if (isSecretChat) "Disable Secret Mode" else "Enable Secret Chat") },
                                            onClick = {
                                                showOverflowMenu = false
                                                onToggleSecretMode(dialogKey)
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (activeQuarantinedCount > 0) {
                                                    "${stringResource(R.string.collective_safety_title)} ($activeQuarantinedCount)"
                                                } else {
                                                    stringResource(R.string.collective_safety_title)
                                                }
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            showCollectiveSafety = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Mini-Apps & Games") },
                                        onClick = {
                                            showOverflowMenu = false
                                            showBotStudio = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Schedule Message") },
                                        onClick = {
                                            showOverflowMenu = false
                                            showScheduleDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Search") },
                                        onClick = {
                                            showOverflowMenu = false
                                            showInChatSearch = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isMuted) "Unmute" else "Mute") },
                                        onClick = {
                                            showOverflowMenu = false
                                            onToggleMute(dialogKey)
                                        }
                                    )
                                    if (!isGroup && !isSavedMessages && peerPubkey != null) {
                                        val isContact = peerProfile?.isContact == true
                                        DropdownMenuItem(
                                            text = { Text(if (isContact) "Remove Contact" else "Add to Contacts") },
                                            onClick = {
                                                showOverflowMenu = false
                                                onToggleContact(peerPubkey)
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(if (peerHandle != null && !isGroup) "Copy @username" else "Copy Address") },
                                        onClick = {
                                            showOverflowMenu = false
                                            val copyText = if (isGroup) {
                                                "${group?.relay?.removePrefix("wss://")}'${group?.groupId}"
                                            } else {
                                                peerHandle ?: peerPubkey?.let { Bech32.npub(it) ?: it }.orEmpty()
                                            }
                                            if (copyText.isNotEmpty()) {
                                                clipboard.setText(AnnotatedString(copyText))
                                                scope.launch { snackbarHostState.showSnackbar("Copied $copyText") }
                                            }
                                        }
                                    )
                                    if (!isSavedMessages) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    when {
                                                        group?.isChannel == true -> "Report Channel"
                                                        isGroup -> "Report Group"
                                                        else -> "Report User"
                                                    },
                                                    color = TgRoseError
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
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
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Nuke / Shred History", color = TgRoseError) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onNukeChat(dialogKey)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Delete Chat", color = TgRoseError) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onDeleteDialog(dialogKey)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = tg.divider, thickness = 0.7.dp)

                    // Pinned Message Banner (Telegram style)
                    val pinnedEventId = dialogState?.pinnedEventId
                    val pinnedPreview = dialogState?.pinnedPreview
                    if (!pinnedEventId.isNullOrBlank() && !pinnedPreview.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(tg.windowBg)
                                .clickable {
                                    val idx = messages.indexOfFirst { it.eventId == pinnedEventId }
                                    if (idx >= 0) scope.launch { listState.animateScrollToItem(idx) }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.PushPin, contentDescription = null, tint = tg.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(26.dp)
                                    .background(tg.accent, RoundedCornerShape(2.dp))
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Pinned Message", style = MaterialTheme.typography.labelSmall, color = tg.accent, fontWeight = FontWeight.Bold)
                                Text(pinnedPreview, style = MaterialTheme.typography.bodySmall, color = tg.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onUnpinMessage(dialogKey) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Unpin message", tint = tg.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                        HorizontalDivider(color = tg.divider, thickness = 0.6.dp)
                    }

                    if (isSecretChat && peerPubkey != null) {
                        val fp = remember(selfPubkey, peerPubkey) { SecretChatSecurity.fingerprintEmojis(selfPubkey, peerPubkey) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TgOnlineGreen.copy(alpha = 0.14f))
                                .clickable { showInfoSheet = true }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = TgOnlineGreen, modifier = Modifier.size(15.dp))
                            Text(
                                text = "Secret Chat • Key: $fp • ${if (screenshotProtected) "Screenshots Blocked" else "Timer ${autoDeleteSec}s"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = tg.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HorizontalDivider(color = tg.divider, thickness = 0.6.dp)
                    }

                    if (activeQuarantinedCount > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TgRoseError.copy(alpha = 0.12f))
                                .clickable { showCollectiveSafety = true }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                                .testTag("chat_quarantine_banner"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = TgRoseError, modifier = Modifier.size(16.dp))
                            Text(
                                text = stringResource(R.string.quarantine_chat_banner_fmt, activeQuarantinedCount),
                                style = MaterialTheme.typography.labelMedium,
                                color = TgRoseError,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(color = tg.divider, thickness = 0.6.dp)
                    }
                }
            }
        },
        bottomBar = {
            Surface(color = tg.composerBg) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    HorizontalDivider(color = tg.divider, thickness = 0.7.dp)

                    // Edit Banner above input
                    AnimatedVisibility(visible = editTarget != null) {
                        editTarget?.let { ed ->
                            val edPreview = if (ed.messageType == "POLL" && !ed.extraJson.isNullOrBlank()) {
                                runCatching { JSONObject(ed.extraJson).optString("question", ed.text) }.getOrDefault(ed.text)
                            } else {
                                ed.text
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, tint = tg.accent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(32.dp)
                                        .background(tg.accent, RoundedCornerShape(2.dp))
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Edit Message", style = MaterialTheme.typography.labelMedium, color = tg.accent, fontWeight = FontWeight.SemiBold)
                                    Text(edPreview, style = MaterialTheme.typography.bodyMedium, color = tg.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = {
                                    editTarget = null
                                    input = ""
                                }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Cancel edit", tint = tg.textSecondary)
                                }
                            }
                        }
                    }

                    // Telegram Reply Quote Preview above input
                    AnimatedVisibility(visible = replyTarget != null && editTarget == null) {
                        replyTarget?.let { rep ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, tint = tg.accent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(32.dp)
                                        .background(tg.accent, RoundedCornerShape(2.dp))
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Reply to ${resolveSenderName(rep)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tg.accent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = rep.text.ifBlank { "Attachment" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tg.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { replyTarget = null }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Cancel reply", tint = tg.textSecondary)
                                }
                            }
                        }
                    }

                    // Voice Recording Active Bar or Restricted Channel Banner or Standard Telegram Composer
                    val activeRec = voiceSession
                    if (isBroadcastLocked || isMutedOrBanned) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showInfoSheet = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isMutedOrBanned) Icons.Filled.Block else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = tg.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    selfGroupRole == GroupRoles.BANNED -> "You are banned from posting in this group"
                                    selfGroupRole == GroupRoles.MUTED -> "You are muted by group moderators"
                                    else -> "Broadcast Channel — Only Owners & Admins can post"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = tg.textSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else if (activeRec != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                activeRec.cancel()
                                voiceSession = null
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Cancel voice note", tint = TgRoseError)
                            }
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(TgRoseError)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = String.format(Locale.US, "Recording %d:%02d", recordingElapsedSec / 60, recordingElapsedSec % 60),
                                style = MaterialTheme.typography.titleMedium,
                                color = tg.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = {
                                    val res = activeRec.stopAndFinish()
                                    voiceSession = null
                                    if (res != null) onSendVoiceFile(res.first, res.second)
                                },
                                shape = CircleShape,
                                color = TgBlue,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send voice note", tint = Color.White)
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Surface(
                                color = tg.composerFieldBg,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    IconButton(onClick = { showEmojiTray = !showEmojiTray }) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEmotions,
                                            contentDescription = "Emoji & Stickers",
                                            tint = if (showEmojiTray) tg.accent else tg.textSecondary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(vertical = 12.dp)
                                    ) {
                                        BasicTextField(
                                            value = input,
                                            onValueChange = { input = it },
                                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = tg.textPrimary),
                                            cursorBrush = SolidColor(tg.accent),
                                            maxLines = 5,
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                            keyboardActions = KeyboardActions(onSend = { submitText() }),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("chat_message_input")
                                        ) { inner ->
                                            if (input.isEmpty()) {
                                                Text(
                                                    text = stringResource(R.string.type_message_hint),
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = tg.textSecondary
                                                )
                                            }
                                            inner()
                                        }
                                    }
                                    IconButton(
                                        onClick = { showAttachSheet = true },
                                        enabled = !sendingMedia,
                                        modifier = Modifier.testTag("attach_file_button")
                                    ) {
                                        Icon(Icons.Filled.AttachFile, contentDescription = "Attach", tint = tg.textSecondary)
                                    }
                                }
                            }

                            Spacer(Modifier.width(8.dp))

                            if (sendingMedia) {
                                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp, color = tg.accent)
                                }
                            } else {
                                Surface(
                                    onClick = {
                                        if (input.isNotBlank()) {
                                            submitText()
                                        } else {
                                            val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                            if (hasMic) {
                                                val s = VoiceRecorderSession(context)
                                                if (s.start()) voiceSession = s
                                            } else {
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (input.isNotBlank()) TgBlue else tg.composerFieldBg,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("chat_send_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = when {
                                                editTarget != null -> Icons.Filled.Check
                                                input.isNotBlank() -> Icons.AutoMirrored.Filled.Send
                                                else -> Icons.Filled.Mic
                                            },
                                            contentDescription = if (input.isNotBlank()) stringResource(R.string.send) else "Record voice message",
                                            tint = if (input.isNotBlank()) Color.White else tg.textSecondary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Toggleable Emoji & Full-Body Avatar Stickers Tray
                    AnimatedVisibility(visible = showEmojiTray) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(tg.groupedBg)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = trayTabIndex == 0,
                                    onClick = { trayTabIndex = 0 },
                                    label = { Text("Emojis") }
                                )
                                FilterChip(
                                    selected = trayTabIndex == 1,
                                    onClick = { trayTabIndex = 1 },
                                    label = { Text("Avatar Stickers") }
                                )
                            }
                            if (trayTabIndex == 0) {
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PICKER_EMOJIS.forEach { emoji ->
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable { input += emoji },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(text = emoji, fontSize = 24.sp)
                                        }
                                    }
                                }
                            } else {
                                val myAvatar = remember(selfProfile?.avatarJson, selfPubkey) {
                                    AvatarConfig.fromJsonString(selfProfile?.avatarJson) ?: AvatarConfig.fromSeed(selfPubkey)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    com.example.avatar.AnimatedStickerId.entries.forEach { sticker ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable {
                                                    onSendAnimatedSticker(sticker)
                                                    showEmojiTray = false
                                                }
                                                .padding(2.dp)
                                                .testTag("chat_sticker_${sticker.name.lowercase()}")
                                        ) {
                                            com.example.avatar.AnimatedAvatarSticker(
                                                config = myAvatar,
                                                sticker = sticker,
                                                size = 92.dp,
                                                showBadge = true
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = sticker.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tg.textPrimary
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
    ) { innerPadding ->
        TelegramChatWallpaper(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (messages.isEmpty()) {
                Surface(
                    color = tg.datePillBg,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 32.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "No messages here yet…",
                            style = MaterialTheme.typography.titleMedium,
                            color = tg.datePillText
                        )
                        Text(
                            text = when {
                                isSavedMessages -> "Write notes or save encrypted files to yourself"
                                isGroup -> "Send a message to this NIP-29 group"
                                else -> "Messages are sealed with NIP-44 & NIP-59"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = tg.datePillText.copy(alpha = 0.85f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    itemsIndexed(messages, key = { _, m -> m.eventId }) { idx, msg ->
                        val prev = messages.getOrNull(idx - 1)
                        val next = messages.getOrNull(idx + 1)
                        val showDateHeader = prev == null || !isSameDay(prev.dateSec, msg.dateSec)
                        val isLastInSenderBurst = next == null ||
                            next.senderPubkey != msg.senderPubkey ||
                            !isSameDay(msg.dateSec, next.dateSec)
                        val topGap = if (prev != null && !showDateHeader && prev.senderPubkey == msg.senderPubkey) 2.dp else 8.dp
                        val highlighted = inChatQuery.isNotBlank() && msg.text.contains(inChatQuery, ignoreCase = true)

                        if (showDateHeader) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    color = tg.datePillBg,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = formatDatePill(msg.dateSec),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tg.datePillText,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        val senderName = if (isGroup && !msg.isOutgoing && (prev == null || showDateHeader || prev.senderPubkey != msg.senderPubkey)) {
                            resolveSenderName(msg)
                        } else {
                            null
                        }
                        val media = msg.mediaId?.let { mediaMap[it] }

                        Spacer(Modifier.height(topGap))
                        TelegramMessageBubble(
                            message = msg,
                            senderName = senderName,
                            media = media,
                            nowSec = nowSec,
                            isLastInBurst = isLastInSenderBurst,
                            highlighted = highlighted,
                            onDownloadMedia = onDownloadMedia,
                            onOpenImage = { file -> fullscreenImageFile = file },
                            onVotePoll = { idxOpt -> onVotePoll(msg.eventId, idxOpt) },
                            onOpenOnMap = onOpenOnMap,
                            onLaunchMiniApp = { botApp -> runningMiniApp = botApp },
                            onJumpToReply = { replyId ->
                                val targetIdx = messages.indexOfFirst { it.eventId == replyId }
                                if (targetIdx >= 0) {
                                    scope.launch { listState.animateScrollToItem(targetIdx) }
                                }
                            },
                            onToggleReaction = { emoji -> onToggleReaction(msg.eventId, emoji) },
                            onLongPress = { contextTarget = msg },
                            onReportImage = {
                                reportRequest = ReportRequest(
                                    targetKey = NostrRepository.messageFlagKey(msg.eventId),
                                    targetType = "MESSAGE",
                                    displayName = "Image message",
                                    pubkeyOrEventId = msg.eventId
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    // Telegram Attachment Bottom Sheet
    if (showAttachSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAttachSheet = false },
            containerColor = tg.cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp)
            ) {
                Text(
                    text = "Attach Media",
                    style = MaterialTheme.typography.titleLarge,
                    color = tg.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showAttachSheet = false
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .testTag("attach_photo_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TelegramSettingsIcon(icon = Icons.Filled.Photo, containerColor = TgBlue)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(stringResource(R.string.attach_photo), style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
                        Text("Pick image from Android Photo Picker", style = MaterialTheme.typography.bodyMedium, color = tg.textSecondary)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showAttachSheet = false
                            filePicker.launch(arrayOf("*/*"))
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TelegramSettingsIcon(icon = Icons.AutoMirrored.Filled.InsertDriveFile, containerColor = Color(0xFF28B463))
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(stringResource(R.string.attach_file), style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
                        Text("Upload encrypted document to Blossom", style = MaterialTheme.typography.bodyMedium, color = tg.textSecondary)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showAttachSheet = false
                            showPollDialog = true
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TelegramSettingsIcon(icon = Icons.Filled.Poll, containerColor = Color(0xFFF59E0B))
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Poll", style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
                        Text("Ask a question with multiple choices", style = MaterialTheme.typography.bodyMedium, color = tg.textSecondary)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showAttachSheet = false
                            showLocationDialog = true
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TelegramSettingsIcon(icon = Icons.Filled.LocationOn, containerColor = Color(0xFFE53935))
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Location Pin", style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
                        Text("Share coordinates or view on World Map", style = MaterialTheme.typography.bodyMedium, color = tg.textSecondary)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showAttachSheet = false
                            showBotStudio = true
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TelegramSettingsIcon(icon = Icons.Filled.Apps, containerColor = Color(0xFF8E44AD))
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Mini-App / Game", style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
                        Text("Share an interactive bot or playable game card", style = MaterialTheme.typography.bodyMedium, color = tg.textSecondary)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showAttachSheet = false
                            showScheduleDialog = true
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TelegramSettingsIcon(icon = Icons.Filled.Schedule, containerColor = Color(0xFF00897B))
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Schedule Message", style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
                        Text("Send automatically after 10s, 1m, or 1h", style = MaterialTheme.typography.bodyMedium, color = tg.textSecondary)
                    }
                }
            }
        }
    }

    // Long-press Message Context & Quick-Reactions Sheet
    contextTarget?.let { msg ->
        ModalBottomSheet(
            onDismissRequest = { contextTarget = null },
            containerColor = tg.cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    QUICK_EMOJIS.forEach { emoji ->
                        Surface(
                            onClick = {
                                onToggleReaction(msg.eventId, emoji)
                                contextTarget = null
                            },
                            shape = CircleShape,
                            color = tg.composerFieldBg
                        ) {
                            Text(
                                text = emoji,
                                fontSize = 22.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(color = tg.divider, modifier = Modifier.padding(vertical = 6.dp))
                MessageActionItem(Icons.AutoMirrored.Filled.Reply, "Reply") {
                    editTarget = null
                    replyTarget = msg
                    contextTarget = null
                }
                val canEditMsg = (msg.isOutgoing || canEditAnyMsg) &&
                    (msg.messageType == "TEXT" || msg.messageType == "MEDIA" || msg.messageType == "POLL")
                if (canEditMsg) {
                    MessageActionItem(Icons.Filled.Edit, stringResource(R.string.action_edit)) {
                        replyTarget = null
                        editTarget = msg
                        input = if (msg.messageType == "POLL" && !msg.extraJson.isNullOrBlank()) {
                            runCatching { JSONObject(msg.extraJson).optString("question", msg.text) }.getOrDefault(msg.text)
                        } else {
                            msg.text
                        }
                        contextTarget = null
                    }
                }
                if (canPinAnyMsg) {
                    MessageActionItem(Icons.Filled.PushPin, "Pin message") {
                        onPinMessage(dialogKey, msg)
                        contextTarget = null
                        scope.launch { snackbarHostState.showSnackbar("Message pinned") }
                    }
                }
                if (msg.text.isNotBlank()) {
                    MessageActionItem(Icons.Filled.ContentCopy, "Copy text") {
                        clipboard.setText(AnnotatedString(msg.text))
                        contextTarget = null
                        scope.launch { snackbarHostState.showSnackbar("Copied message") }
                    }
                }
                MessageActionItem(Icons.AutoMirrored.Filled.Forward, "Forward") {
                    forwardTarget = msg
                    contextTarget = null
                }
                if (!msg.isOutgoing) {
                    MessageActionItem(Icons.Filled.Flag, "Report message", tint = TgRoseError) {
                        reportRequest = ReportRequest(
                            targetKey = NostrRepository.messageFlagKey(msg.eventId),
                            targetType = "MESSAGE",
                            displayName = msg.text.take(48).ifBlank { "Message from ${resolveSenderName(msg)}" },
                            pubkeyOrEventId = msg.eventId
                        )
                        contextTarget = null
                    }
                }
                if (isGroup && !msg.isOutgoing && (isStaff || canBanAnyUser)) {
                    MessageActionItem(Icons.Filled.Block, "Ban Spam & Delete", tint = TgRoseError) {
                        onBanSpamMessage(dialogKey, msg.eventId, msg.senderPubkey)
                        contextTarget = null
                    }
                }
                if (msg.isOutgoing || !isGroup || isStaff || canDeleteAnyMsg) {
                    MessageActionItem(Icons.Filled.Delete, stringResource(R.string.action_delete), tint = TgRoseError) {
                        onDeleteMessage(msg.eventId)
                        contextTarget = null
                    }
                }
            }
        }
    }

    // Forward Message Sheet
    forwardTarget?.let { msg ->
        ModalBottomSheet(
            onDismissRequest = { forwardTarget = null },
            containerColor = tg.cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp)
            ) {
                Text(
                    text = "Forward to…",
                    style = MaterialTheme.typography.titleLarge,
                    color = tg.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                allDialogs.forEach { dialog ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onForwardMessage(dialog.dialogKey, msg)
                                forwardTarget = null
                                scope.launch { snackbarHostState.showSnackbar("Forwarded to ${dialog.title}") }
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NostrAvatar(
                            title = dialog.title,
                            imageUrl = dialog.avatarUrl,
                            isGroup = dialog.isGroup,
                            isChannel = dialog.isChannel,
                            seed = dialog.pubkeyOrGroupId,
                            avatarJson = dialog.avatarJson,
                            size = 40.dp,
                            isSavedMessages = dialog.isSavedMessages,
                            allowExternalPhoto = dialog.isTrusted
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(dialog.title, style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
                    }
                }
            }
        }
    }

    if (showPollDialog) {
        CreatePollDialog(
            onDismiss = { showPollDialog = false },
            onCreate = { q, opts ->
                onSendPoll(q, opts)
                showPollDialog = false
            }
        )
    }

    if (showLocationDialog) {
        SendLocationDialog(
            initialLocation = userLocation,
            onDismiss = { showLocationDialog = false },
            onSend = { lat, lon, label ->
                onSendLocation(lat, lon, label)
                showLocationDialog = false
            }
        )
    }

    if (showInfoSheet) {
        ChatInfoSheet(
            title = title,
            subtitle = subtitle,
            avatarUrl = if (isGroup) group?.picture else peerProfile?.picture,
            seed = peerPubkey ?: group?.chatKey ?: dialogKey,
            selfPubkey = selfPubkey,
            isGroup = isGroup,
            isSavedMessages = isSavedMessages,
            isMuted = isMuted,
            isSecretChat = isSecretChat,
            screenshotProtected = screenshotProtected,
            autoDeleteSec = autoDeleteSec,
            peerProfile = peerProfile,
            peerPubkey = peerPubkey,
            group = group,
            groupMembers = groupMembers,
            groupMemberEntities = groupMemberEntities,
            allProfiles = allProfiles,
            messages = messages,
            mediaMap = mediaMap,
            hideReportedDefault = hideReportedDefault,
            allowExternalPhoto = isTrustedPeer,
            onDismiss = { showInfoSheet = false },
            onToggleMute = { onToggleMute(dialogKey) },
            onToggleSecretMode = { onToggleSecretMode(dialogKey) },
            onSetScreenshotProtected = { enabled -> onSetScreenshotProtected(dialogKey, enabled) },
            onSetAutoDelete = { sec ->
                onSetAutoDelete(dialogKey, sec)
                scope.launch {
                    snackbarHostState.showSnackbar(if (sec == 0L) "Auto-delete disabled" else "Auto-delete timer: ${sec}s")
                }
            },
            onNukeChat = { onNukeChat(dialogKey) },
            onOpenGroupGovernance = { showGroupGovernance = true },
            onOpenSearch = { showInChatSearch = true },
            onToggleContact = onToggleContact,
            onToggleLike = {
                if (isGroup && group != null) onToggleGroupLike(group.chatKey)
                else if (peerPubkey != null) onToggleProfileLike(peerPubkey)
            },
            onLeaveGroup = {
                if (group != null) {
                    showInfoSheet = false
                    onLeaveGroup(group.chatKey)
                }
            },
            onDeleteGroup = {
                if (group != null) {
                    showInfoSheet = false
                    onDeleteGroup(group.chatKey)
                }
            },
            onCopyAddress = { text ->
                clipboard.setText(AnnotatedString(text))
                scope.launch { snackbarHostState.showSnackbar("Copied to clipboard") }
            },
            onReportTarget = { key, type, name, pubOrId, reason, alsoHide ->
                onReportTarget(key, type, name, pubOrId, reason, alsoHide)
                scope.launch { snackbarHostState.showSnackbar("Reported \"$name\" (NIP-56)") }
            }
        )
    }

    if (showGroupGovernance && group != null) {
        GroupGovernanceSheet(
            group = group,
            selfPubkey = selfPubkey,
            memberEntities = groupMemberEntities,
            allProfiles = allProfiles,
            usernameAvailability = groupUsernameAvailability,
            onCheckUsername = { handle -> onCheckGroupUsername(handle, group.chatKey, false) },
            onClearUsernameCheck = onClearGroupUsernameCheck,
            onDismiss = {
                onClearGroupUsernameCheck()
                showGroupGovernance = false
            },
            onCopyInvite = { inv ->
                clipboard.setText(AnnotatedString(inv))
                scope.launch { snackbarHostState.showSnackbar("Copied invite link") }
            },
            onSaveSettings = { n, a, bcast, slow, mediaOk, linksOk, addOk, spamOk, words, tagsInput, isChannel, usernameInput, isPrivateInput ->
                onUpdateGroupSettings(group.chatKey, n, a, bcast, slow, mediaOk, linksOk, addOk, spamOk, words, tagsInput, isChannel, usernameInput, isPrivateInput)
                showGroupGovernance = false
                scope.launch { snackbarHostState.showSnackbar("Rules published to relay") }
            },
            onUpdateMemberPermissionsAndRole = { pub, role, badge, permsJson, mutedUntilSec ->
                onUpdateMemberPermissionsAndRole(group.chatKey, pub, role, badge, permsJson, mutedUntilSec)
            },
            onInviteMember = { query, role ->
                onInviteMember(group.chatKey, query, role)
            },
            onTransferOwnership = { newOwnerPub ->
                onTransferOwnership(group.chatKey, newOwnerPub)
            },
            onRemoveMember = { pub -> onRemoveGroupMember(group.chatKey, pub) },
            onLeaveGroup = {
                showGroupGovernance = false
                onLeaveGroup(group.chatKey)
            },
            onDeleteGroup = {
                showGroupGovernance = false
                onDeleteGroup(group.chatKey)
            }
        )
    }

    if (showCollectiveSafety) {
        CollectiveSafetySheet(
            quarantinedMessages = quarantinedMessages,
            collectiveSnapshot = collectiveSnapshot,
            allProfiles = allProfiles,
            filterDialogKey = dialogKey,
            initialTab = if (activeQuarantinedCount > 0) 0 else 1,
            onDismiss = { showCollectiveSafety = false },
            onRestoreMessage = onRestoreQuarantined,
            onDeleteQuarantined = onDeleteQuarantined,
            onVoteReport = onVoteReport,
            onVoteReporter = onVoteReporter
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
                scope.launch { snackbarHostState.showSnackbar("Reported (NIP-56)") }
            }
        )
    }

    if (showBotStudio) {
        BotMiniAppStudioDialog(
            bots = bots,
            canShareToActiveChat = true,
            onDismiss = { showBotStudio = false },
            onCreateBot = onCreateBot,
            onEditBot = onEditBot,
            onLikeBot = onLikeBot,
            onReportBot = { bot ->
                reportRequest = ReportRequest(
                    targetKey = NostrRepository.botFlagKey(bot.botId),
                    targetType = "BOT",
                    displayName = bot.name,
                    pubkeyOrEventId = bot.botPubkey.ifBlank { bot.botId }
                )
            },
            onDeleteBot = onDeleteBot,
            onUpdateHighScore = onUpdateBotHighScore,
            onShareToChat = { bot -> onSendMiniAppCard(dialogKey, bot) }
        )
    }

    runningMiniApp?.let { app ->
        BotAppRunnerDialog(
            bot = app,
            onDismiss = { runningMiniApp = null },
            onUpdateHighScore = { score ->
                onUpdateBotHighScore(app.botId, score)
                if (score > app.highScore) runningMiniApp = app.copy(highScore = score)
            }
        )
    }

    if (showScheduleDialog) {
        var schedText by remember { mutableStateOf(input) }
        var delaySec by remember { mutableIntStateOf(60) }
        AlertDialog(
            onDismissRequest = { showScheduleDialog = false },
            title = { Text("Schedule Message") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = schedText,
                        onValueChange = { schedText = it },
                        label = { Text("Message text") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10 to "10s", 60 to "1m", 600 to "10m", 3600 to "1h").forEach { (s, label) ->
                            FilterChip(
                                selected = delaySec == s,
                                onClick = { delaySec = s },
                                label = { Text("+$label") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (schedText.isNotBlank()) {
                            onScheduleMessage(dialogKey, schedText, delaySec.toLong())
                            if (schedText == input) input = ""
                            showScheduleDialog = false
                        }
                    },
                    enabled = schedText.isNotBlank()
                ) {
                    Text("Schedule")
                }
            },
            dismissButton = {
                TextButton(onClick = { showScheduleDialog = false }) { Text("Cancel") }
            }
        )
    }

    fullscreenImageFile?.let { file ->
        Dialog(
            onDismissRequest = { fullscreenImageFile = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { fullscreenImageFile = null }
            ) {
                AsyncImage(
                    model = file,
                    contentDescription = "Full image preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = { fullscreenImageFile = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun TelegramMessageBubble(
    message: MessageEntity,
    senderName: String?,
    media: MediaEntity?,
    nowSec: Long,
    isLastInBurst: Boolean,
    highlighted: Boolean,
    onDownloadMedia: (MediaEntity) -> Unit,
    onOpenImage: (File) -> Unit,
    onVotePoll: (Int) -> Unit,
    onOpenOnMap: (Double, Double) -> Unit,
    onLaunchMiniApp: (BotAppEntity) -> Unit,
    onJumpToReply: (String) -> Unit,
    onToggleReaction: (String) -> Unit,
    onLongPress: () -> Unit,
    onReportImage: (() -> Unit)? = null
) {
    val tg = LocalTelegramColors.current
    if (message.messageType == "SYSTEM") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(color = tg.datePillBg, shape = RoundedCornerShape(999.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.labelMedium,
                    color = tg.datePillText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
        return
    }
    val alignment = if (message.isOutgoing) Alignment.CenterEnd else Alignment.CenterStart
    val bubbleColor = when {
        highlighted -> tg.accent.copy(alpha = 0.28f)
        message.isOutgoing -> tg.outBubble
        else -> tg.inBubble
    }
    val textColor = if (message.isOutgoing) tg.outText else tg.inText
    val metaColor = if (message.isOutgoing) tg.outMeta else tg.inMeta
    val shape = when {
        message.isOutgoing && isLastInBurst -> RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
        !message.isOutgoing && isLastInBurst -> RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
        else -> RoundedCornerShape(18.dp)
    }

    val reactions = remember(message.reactionsJson) {
        val list = mutableListOf<Pair<String, Int>>()
        if (!message.reactionsJson.isNullOrBlank()) {
            try {
                val obj = JSONObject(message.reactionsJson)
                obj.keys().forEach { k ->
                    val count = obj.optInt(k, 0)
                    if (count > 0) list.add(k to count)
                }
            } catch (_: Exception) {
            }
        }
        list
    }

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = alignment) {
        Column(horizontalAlignment = if (message.isOutgoing) Alignment.End else Alignment.Start) {
            if (message.messageType == "STICKER") {
                Box(
                    modifier = Modifier
                        .combinedClickable(onClick = {}, onLongClick = onLongPress)
                        .padding(vertical = 2.dp)
                ) {
                    AvatarStickerContent(message = message)
                    Surface(
                        color = Color.Black.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(formatTime(message.dateSec), fontSize = 10.sp, color = Color.White)
                            if (message.isOutgoing) {
                                Icon(Icons.Filled.DoneAll, contentDescription = "Sent", tint = Color.White, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                }
            } else {
                Surface(
                    color = bubbleColor,
                    shape = shape,
                    shadowElevation = if (tg.isDark) 0.dp else 1.dp,
                    modifier = Modifier
                        .widthIn(min = 76.dp, max = 310.dp)
                        .clip(shape)
                        .combinedClickable(
                            onClick = {},
                            onLongClick = onLongPress
                        )
                ) {
                    Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)) {
                    if (senderName != null) {
                        Text(
                            text = senderName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tg.accent
                        )
                        Spacer(Modifier.height(2.dp))
                    }

                    // Telegram Reply Quote Bar inside bubble
                    if (message.replyToEventId != null && !message.replyToText.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(tg.accent.copy(alpha = 0.14f))
                                .clickable { onJumpToReply(message.replyToEventId) }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(28.dp)
                                    .background(tg.accent, RoundedCornerShape(2.dp))
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = message.replyToSender ?: "Message",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tg.accent,
                                    maxLines = 1
                                )
                                Text(
                                    text = message.replyToText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColor.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                    }

                    if (message.messageType == "MINIAPP") {
                        MiniAppBubbleContent(
                            message = message,
                            textColor = textColor,
                            metaColor = metaColor,
                            onLaunch = onLaunchMiniApp
                        )
                    } else if (message.messageType == "POLL") {
                        PollBubbleContent(
                            message = message,
                            textColor = textColor,
                            metaColor = metaColor,
                            onVotePoll = onVotePoll
                        )
                    } else if (message.messageType == "LOCATION") {
                        LocationBubbleContent(
                            message = message,
                            textColor = textColor,
                            metaColor = metaColor,
                            onOpenOnMap = onOpenOnMap
                        )
                    } else if (message.messageType == "VOICE") {
                        if (media != null) {
                            LaunchedEffect(media.mediaId, media.localPath) {
                                if (media.localPath == null) onDownloadMedia(media)
                            }
                        }
                        VoiceMessageBubbleContent(
                            message = message,
                            media = media,
                            textColor = textColor,
                            metaColor = metaColor,
                            onDownloadMedia = onDownloadMedia
                        )
                    } else {
                        if (media != null) {
                            LaunchedEffect(media.mediaId, media.localPath) {
                                if (media.localPath == null) {
                                    onDownloadMedia(media)
                                }
                            }
                            val localFile = media.localPath?.let { File(it) }?.takeIf { it.exists() }
                            if (localFile != null && media.mime?.startsWith("image/") == true) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenImage(localFile) }
                                ) {
                                    com.example.ui.components.SafeRemotePhotoBox(
                                        model = localFile,
                                        contentDescription = media.name ?: "Image attachment",
                                        safetyKey = media.sha256 ?: media.url.ifBlank { media.mediaId },
                                        isCommunityFlagged = false,
                                        onReport = if (!message.isOutgoing) onReportImage else null,
                                        modifier = Modifier.matchParentSize()
                                    )
                                    if (message.text.isBlank()) {
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.52f),
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = formatTime(message.dateSec),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White
                                                )
                                                if (message.isOutgoing) {
                                                    Icon(
                                                        imageVector = Icons.Filled.DoneAll,
                                                        contentDescription = "Sent",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tg.windowBg.copy(alpha = 0.3f))
                                        .clickable { onDownloadMedia(media) }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(tg.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (localFile != null) Icons.AutoMirrored.Filled.InsertDriveFile else Icons.Filled.Download,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = media.name ?: "Attachment",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = textColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (localFile != null) "${media.size} B • Saved" else "Tap to download (${media.size} B)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = metaColor
                                        )
                                    }
                                }
                            }
                            if (message.text.isNotBlank()) Spacer(Modifier.height(6.dp))
                        }

                        if (message.text.isNotBlank()) {
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = textColor
                            )
                        }
                    }

                    if (message.messageType != "MEDIA" || message.text.isNotBlank() || media == null || media.mime?.startsWith("image/") != true) {
                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.align(Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (message.expiresAtSec > nowSec) {
                                val rem = (message.expiresAtSec - nowSec).coerceAtLeast(1L)
                                Text(
                                    text = "🔥 ${rem}s",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (message.isOutgoing) Color.White else TgRoseError
                                )
                            }
                            if (message.scheduledAtSec > 0L) {
                                Text(
                                    text = "⏰ Scheduled",
                                    fontSize = 10.sp,
                                    color = metaColor
                                )
                            }
                            if (message.isEdited) {
                                Text(
                                    text = "edited",
                                    fontSize = 10.sp,
                                    color = metaColor
                                )
                            }
                            Text(
                                text = formatTime(message.dateSec),
                                fontSize = 11.sp,
                                color = metaColor
                            )
                            if (message.isOutgoing) {
                                Icon(
                                    imageVector = Icons.Filled.DoneAll,
                                    contentDescription = "Sent",
                                    tint = tg.checkmarkTint,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
            }

            Spacer(Modifier.height(2.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                reactions.forEach { (emoji, count) ->
                    SnugPillButton(
                        onClick = { onToggleReaction(emoji) },
                        color = tg.accent.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = "$emoji $count",
                            fontSize = 12.sp,
                            color = tg.textPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (reactions.none { it.first == "❤️" }) {
                    SnugPillButton(
                        onClick = { onToggleReaction("❤️") },
                        color = tg.composerFieldBg.copy(alpha = 0.7f),
                        modifier = Modifier.testTag("msg_like_${message.eventId}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FavoriteBorder,
                                contentDescription = stringResource(R.string.action_like),
                                tint = tg.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val tg = LocalTelegramColors.current
    val resolvedTint = tint ?: tg.textPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = resolvedTint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(text = label, style = MaterialTheme.typography.titleMedium, color = resolvedTint)
    }
}

private fun formatTime(epochSec: Long): String {
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    return sdf.format(Date(epochSec * 1000L))
}

private fun isSameDay(aSec: Long, bSec: Long): Boolean {
    val ca = Calendar.getInstance().apply { timeInMillis = aSec * 1000L }
    val cb = Calendar.getInstance().apply { timeInMillis = bSec * 1000L }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
        ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
}

private fun formatDatePill(epochSec: Long): String {
    val msgCal = Calendar.getInstance().apply { timeInMillis = epochSec * 1000L }
    val nowCal = Calendar.getInstance()
    if (msgCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
        msgCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)
    ) {
        return "Today"
    }
    nowCal.add(Calendar.DAY_OF_YEAR, -1)
    if (msgCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
        msgCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)
    ) {
        return "Yesterday"
    }
    return SimpleDateFormat("MMMM d", Locale.getDefault()).format(Date(epochSec * 1000L))
}
