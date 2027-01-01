package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.runtime.collectAsState
import com.example.aura.AuraBelt
import com.example.aura.AuraQuestAction
import com.example.aura.AuraStore
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkChatRead
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.avatar.AvatarConfig
import com.example.data.BotAppEntity
import com.example.data.ChatFolderConfig
import com.example.data.ChatFolderDefaults
import com.example.data.CollectiveSnapshot
import com.example.data.CollectiveVerdict
import com.example.data.DialogItem
import com.example.data.GroupEntity
import com.example.data.MapPin
import com.example.data.MessageEntity
import com.example.data.ModerationFlagEntity
import com.example.data.NostrRepository
import com.example.data.ProfileEntity
import com.example.data.PublicPostItem
import com.example.data.StoryEntity
import com.example.data.UsernameAvailability
import com.example.mesh.DiscoveredMeshPeer
import com.example.mesh.MeshServerStats
import com.example.mesh.ResilientTransportConfig
import com.example.nostr.Bech32
import com.example.nostr.RelayState
import com.example.nostr.RelayStatus
import com.example.ui.components.CreateGroupDialog
import com.example.ui.components.MariagramBrandLogo
import com.example.ui.components.NostrAvatar
import com.example.ui.components.RelayStatusBadge
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportRequest
import com.example.ui.components.ResolveTargetDialog
import com.example.ui.components.TelegramSettingsIcon
import com.example.ui.components.localizedFolderTitle
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.LocaleHelper
import com.example.ui.theme.ProvideLocalizedContent
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBlueDeep
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTabsScreen(
    selfPubkey: String,
    selfProfile: ProfileEntity?,
    dialogs: List<DialogItem>,
    messageRequests: List<DialogItem>,
    blockedSpamDialogs: List<DialogItem>,
    blockedSpamCount: Int,
    contacts: List<ProfileEntity>,
    allProfiles: List<ProfileEntity>,
    allGroups: List<GroupEntity>,
    moderationFlags: List<ModerationFlagEntity>,
    hideReportedContent: Boolean,
    dmSpamShield: Boolean,
    strictMariagramOnly: Boolean = true,
    directoryLoading: Boolean = false,
    directoryHasMore: Boolean = true,
    stories: List<StoryEntity>,
    mapPins: List<MapPin>,
    publicPosts: List<PublicPostItem> = emptyList(),
    bots: List<BotAppEntity>,
    userLocation: Pair<Double, Double>?,
    pendingMapFocus: Pair<Double, Double>?,
    relayStatuses: List<RelayStatus>,
    relays: List<String>,
    blossomServer: String,
    groupRelay: String,
    darkTheme: Boolean,
    hasPasscode: Boolean,
    appLanguage: String = LocaleHelper.LANG_SYSTEM,
    chatFolders: List<ChatFolderConfig> = ChatFolderDefaults.defaultFolders(),
    onSaveChatFolders: (List<ChatFolderConfig>) -> Unit = {},
    safeVisualMode: com.example.safety.SafeVisualMode = com.example.safety.SafeVisualMode.BALANCED,
    onSetSafeVisualMode: (com.example.safety.SafeVisualMode) -> Unit = {},
    mapEvents: List<com.example.data.MapEventPin> = emptyList(),
    onCreateMapEvent: (String, String, com.example.data.MapEventCategory, Double, Double, Int) -> Unit = { _, _, _, _, _, _ -> },
    onToggleMapEventRsvp: (String) -> Unit = {},
    relayFailoverStatus: com.example.nostr.RelayFailoverStatus = com.example.nostr.RelayFailoverStatus(),
    onToggleAutoFailover: (Boolean) -> Unit = {},
    onHealRelaysNow: () -> Unit = {},
    turnConfig: com.example.call.TurnConfig = com.example.call.TurnConfig(),
    turnProbeStatus: com.example.call.TurnProbeStatus = com.example.call.TurnProbeStatus(),
    onSaveTurnConfig: (com.example.call.TurnConfig) -> Unit = {},
    onTestTurnServers: (com.example.call.TurnConfig) -> Unit = {},
    quarantinedMessages: List<MessageEntity> = emptyList(),
    collectiveSnapshot: CollectiveSnapshot = CollectiveSnapshot(),
    nsecBackedUp: Boolean = true,
    usernameAvailability: UsernameAvailability = UsernameAvailability.Idle,
    groupUsernameAvailability: UsernameAvailability = UsernameAvailability.Idle,
    resolveBusy: Boolean,
    resolveError: String?,
    onOpenDialog: (String) -> Unit,
    onAcceptMessageRequest: (String, String) -> Unit,
    onBlockSpammer: (String, String, String) -> Unit,
    onPurgeAllSpam: (Boolean) -> Unit,
    onJoinPublicGroup: (GroupEntity) -> Unit,
    onOpenSavedMessages: () -> Unit,
    onStartSecretChat: (String) -> Unit,
    onDeleteDialog: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onMarkRead: (String) -> Unit,
    onResolveAndOpen: (String, () -> Unit) -> Unit,
    onClearResolveError: () -> Unit,
    onCreateGroup: (String, List<String>, Boolean, Double?, Double?, String, String, Boolean, () -> Unit) -> Unit,
    onToggleContact: (String) -> Unit,
    onAddRelay: (String) -> Unit,
    onRemoveRelay: (String) -> Unit,
    onUpdateBlossomServer: (String) -> Unit,
    onUpdateGroupRelay: (String) -> Unit,
    onUpdateProfile: (String, String, String, String?) -> Unit,
    onCheckUsername: (String) -> Unit = {},
    onClearUsernameCheck: () -> Unit = {},
    onCheckGroupUsername: (String) -> Unit = {},
    onClearGroupUsernameCheck: () -> Unit = {},
    onRefreshDirectory: () -> Unit = {},
    onLoadMoreDirectory: () -> Unit = {},
    onMarkNsecBackedUp: () -> Unit = {},
    onUpdateAvatar: (AvatarConfig) -> Unit,
    onCreateBot: (String, String, String, String, String, List<Pair<String, String>>) -> Unit,
    onEditBot: (String, String, String, String, String, String, List<Pair<String, String>>) -> Unit = { _, _, _, _, _, _, _ -> },
    onCreateBotFlow: ((String, String, String, String, String, String) -> Unit)? = null,
    onEditBotFlow: ((String, String, String, String, String, String, String) -> Unit)? = null,
    onDuplicateBot: ((BotAppEntity) -> Unit)? = null,
    onLikeBot: (String) -> Unit = {},
    onDeleteBot: (String) -> Unit,
    onUpdateBotHighScore: (String, Int) -> Unit,
    onSetPasscode: (String?) -> Unit,
    onPublishStory: (String) -> Unit,
    onMarkStoryViewed: (String) -> Unit,
    onEditStory: (String, String) -> Unit = { _, _ -> },
    onDeleteStory: (String) -> Unit = {},
    onLikeStory: (String) -> Unit = {},
    onToggleProfileLike: (String) -> Unit = {},
    onToggleGroupLike: (String) -> Unit = {},
    onClearOwnMapPin: () -> Unit = {},
    onDeleteGroup: (String) -> Unit = {},
    onSetAppLanguage: (String) -> Unit = {},
    onRestoreQuarantined: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteQuarantined: (String) -> Unit = {},
    onVoteReport: (String, String, String) -> Unit = { _, _, _ -> },
    onVoteReporter: (String, String, String) -> Unit = { _, _, _ -> },
    onClearMapFocus: () -> Unit,
    onUpdateViewportLocation: (Double, Double) -> Unit,
    onBroadcastLocation: (Double, Double, String, String) -> Unit,
    onOpenMapPin: (MapPin) -> Unit,
    onHideSearchResult: (String, String, String) -> Unit,
    onUnhideFlag: (String) -> Unit,
    onReportTarget: (String, String, String, String, String, Boolean) -> Unit,
    onToggleHideReportedContent: (Boolean) -> Unit,
    onToggleDmSpamShield: (Boolean) -> Unit,
    onToggleStrictMariagramOnly: (Boolean) -> Unit = {},
    onToggleTheme: () -> Unit,
    onExportNsec: () -> String?,
    onExportNpub: () -> String?,
    onLogout: () -> Unit,
    onForgetEverythingAndVanish: () -> Unit,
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
    savedAccounts: List<com.example.nostr.SavedAccount> = emptyList(),
    accountBusy: Boolean = false,
    onSwitchAccount: (String) -> Unit = {},
    onCreateOrImportAccount: (String?, String, String) -> Unit = { _, _, _ -> },
    onRemoveSavedAccount: (String) -> Unit = {}
) {
    val tg = LocalTelegramColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showRelaysInSettings by remember { mutableStateOf(false) }
    var showTopBugSelfTest by remember { mutableStateOf(false) }
    var showAuraDojo by remember { mutableStateOf(false) }
    var pendingAuraAction by remember { mutableStateOf<AuraQuestAction?>(null) }
    val selfAuraSnapshot by AuraStore.selfSnapshot.collectAsState()
    val pendingRankUp by AuraStore.pendingRankUp.collectAsState()
    var selectedFolderId by remember { mutableStateOf(chatFolders.firstOrNull { it.isVisible }?.id ?: ChatFolderDefaults.ID_ALL) }
    var showArchivedView by remember { mutableStateOf(false) }
    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchInitialFilter by remember { mutableStateOf(SearchFilterType.ALL) }
    var showResolveDialog by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showBotStudio by remember { mutableStateOf(false) }
    var createGroupIsChannel by remember { mutableStateOf(false) }
    var showNewMessageSheet by remember { mutableStateOf(false) }
    var pendingReportRequest by remember { mutableStateOf<ReportRequest?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val profilesByPubkey = remember(allProfiles) { allProfiles.associateBy { it.pubkey } }
    val contactPubkeys = remember(contacts) { contacts.map { it.pubkey }.toSet() }
    val activePeerPubkeys = remember(dialogs, messageRequests) {
        (dialogs + messageRequests).filter { !it.isGroup }.map { it.pubkeyOrGroupId }.toSet()
    }
    val trustedPeerPubkeys = remember(dialogs) {
        dialogs.filter { !it.isGroup && it.isTrusted }.map { it.pubkeyOrGroupId }.toSet()
    }

    LaunchedEffect(pendingMapFocus) {
        if (pendingMapFocus != null) {
            selectedTab = 1
        }
    }

    val totalUnread = remember(dialogs) {
        dialogs.filter { !it.isArchived && !it.isMuted }.sumOf { it.unreadCount }
    }
    val unreadDmCount = remember(dialogs) {
        dialogs.filter { !it.isArchived && !it.isMuted && !it.isGroup && !it.isChannel }.sumOf { it.unreadCount }
    }
    val unreadGroupCount = remember(dialogs) {
        dialogs.filter { !it.isArchived && !it.isMuted && it.isGroup && !it.isChannel }.sumOf { it.unreadCount }
    }
    val unreadChannelCount = remember(dialogs) {
        dialogs.filter { !it.isArchived && !it.isMuted && it.isChannel }.sumOf { it.unreadCount }
    }
    val connectedRelays = remember(relayStatuses) {
        relayStatuses.count { it.state == RelayState.CONNECTED }
    }

    val navItems = listOf(
        Triple(stringResource(R.string.nav_chats), Icons.AutoMirrored.Filled.Chat, Icons.Outlined.ChatBubbleOutline),
        Triple(stringResource(R.string.nav_map), Icons.Filled.Explore, Icons.Outlined.Explore),
        Triple(stringResource(R.string.nav_contacts), Icons.Filled.People, Icons.Outlined.People),
        Triple(stringResource(R.string.nav_settings), Icons.Filled.Settings, Icons.Outlined.Settings)
    )

    BackHandler(enabled = searchActive) {
        searchActive = false
        searchQuery = ""
    }
    BackHandler(enabled = !searchActive && selectedTab == 0 && showArchivedView) {
        showArchivedView = false
    }
    BackHandler(enabled = !searchActive && selectedTab == 3 && showRelaysInSettings) {
        showRelaysInSettings = false
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(tg.windowBg)
    ) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = tg.windowBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (useRail) 12.dp else 90.dp)
                )
            },
            topBar = {
                TelegramMainTopBar(
                    selectedTab = selectedTab,
                    showArchivedView = showArchivedView,
                    showRelaysInSettings = showRelaysInSettings,
                    searchActive = searchActive,
                    searchQuery = searchQuery,
                    connectedRelays = connectedRelays,
                    relayStatuses = relayStatuses,
                    onBackArchived = { showArchivedView = false },
                    onBackRelays = { showRelaysInSettings = false },
                    onSearchQueryChange = { searchQuery = it },
                    onToggleSearch = {
                        searchActive = !searchActive
                        if (!searchActive) searchQuery = ""
                    },
                    onOpenRelays = {
                        selectedTab = 3
                        showRelaysInSettings = true
                    },
                    onOpenResolve = {
                        onClearResolveError()
                        showResolveDialog = true
                    },
                    onOpenBugSelfTest = { showTopBugSelfTest = true },
                    auraBelt = selfAuraSnapshot?.belt ?: AuraBelt.NONE,
                    onOpenAuraDojo = { showAuraDojo = true }
                )
            },
            floatingActionButton = {
                if (selectedTab == 0 || selectedTab == 2) {
                    FloatingActionButton(
                        onClick = { showNewMessageSheet = true },
                        shape = CircleShape,
                        containerColor = Color.Transparent,
                        contentColor = Color.White,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 8.dp,
                            pressedElevation = 12.dp
                        ),
                        modifier = Modifier
                            .padding(bottom = if (useRail) 8.dp else 82.dp)
                            .size(58.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                            .testTag("new_chat_fab")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(listOf(TgBlue, TgBlueDeep)),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = stringResource(R.string.new_chat),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = tg.windowBg,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(Modifier.height(12.dp))
                            navItems.forEachIndexed { index, (label, filled, outlined) ->
                                NavigationRailItem(
                                    selected = selectedTab == index,
                                    onClick = {
                                        selectedTab = index
                                        showRelaysInSettings = false
                                        showArchivedView = false
                                        searchActive = false
                                        searchQuery = ""
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selectedTab == index) filled else outlined,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (searchActive && (selectedTab == 0 || selectedTab == 2)) {
                            SearchDiscoveryPanel(
                                selfPubkey = selfPubkey,
                                searchQuery = searchQuery,
                                resolveBusy = resolveBusy,
                                allProfiles = allProfiles,
                                activePeerPubkeys = activePeerPubkeys,
                                trustedPeerPubkeys = trustedPeerPubkeys,
                                allGroups = allGroups,
                                mapPins = mapPins,
                                publicPosts = publicPosts,
                                userLocation = userLocation,
                                moderationFlags = moderationFlags,
                                hideReportedContent = hideReportedContent,
                                directoryLoading = directoryLoading,
                                directoryHasMore = directoryHasMore,
                                initialFilter = searchInitialFilter,
                                onRefreshDirectory = onRefreshDirectory,
                                onLoadMoreDirectory = onLoadMoreDirectory,
                                onOpenDialog = onOpenDialog,
                                onJoinPublicGroup = onJoinPublicGroup,
                                onOpenMapPin = onOpenMapPin,
                                onResolveQuery = { q ->
                                    onClearResolveError()
                                    onResolveAndOpen(q) {
                                        searchActive = false
                                        searchQuery = ""
                                    }
                                },
                                onHideSearchResult = { key, type, name ->
                                    onHideSearchResult(key, type, name)
                                    scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_hidden_fmt, name)) }
                                },
                                onReportTarget = { key, type, name, pubOrId, reason, alsoHide ->
                                    onReportTarget(key, type, name, pubOrId, reason, alsoHide)
                                    scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_reported_fmt, name)) }
                                },
                                onToggleProfileLike = onToggleProfileLike,
                                onToggleGroupLike = onToggleGroupLike,
                                onDeleteGroup = onDeleteGroup
                            )
                        } else {
                            when (selectedTab) {
                                0 -> ChatsTab(
                                    selfPubkey = selfPubkey,
                                    selfProfile = selfProfile,
                                    appLanguage = appLanguage,
                                    dialogs = dialogs,
                                    messageRequests = messageRequests,
                                    blockedSpamDialogs = blockedSpamDialogs,
                                    blockedSpamCount = blockedSpamCount,
                                    quarantinedMessages = quarantinedMessages,
                                    collectiveSnapshot = collectiveSnapshot,
                                    hideReportedContent = hideReportedContent,
                                    stories = stories,
                                    profilesByPubkey = profilesByPubkey,
                                    chatFolders = chatFolders,
                                    contactPubkeys = contactPubkeys,
                                    trustedPubkeys = trustedPeerPubkeys,
                                    selectedFolderId = selectedFolderId,
                                    showArchivedView = showArchivedView,
                                    searchQuery = searchQuery,
                                    resolveBusy = resolveBusy,
                                    onSelectFolder = { selectedFolderId = it },
                                    onSaveChatFolders = onSaveChatFolders,
                                    onOpenArchivedView = { showArchivedView = true },
                                    onOpenDialog = onOpenDialog,
                                    onAcceptMessageRequest = onAcceptMessageRequest,
                                    onBlockSpammer = { pub, name, dKey ->
                                        onBlockSpammer(pub, name, dKey)
                                        scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_spam_blocked_fmt, name)) }
                                    },
                                    onPurgeAllSpam = { includeRequests ->
                                        onPurgeAllSpam(includeRequests)
                                        scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_spam_cleaned)) }
                                    },
                                    onRestoreQuarantined = onRestoreQuarantined,
                                    onDeleteQuarantined = onDeleteQuarantined,
                                    onVoteReport = onVoteReport,
                                    onVoteReporter = onVoteReporter,
                                    onTogglePin = onTogglePin,
                                    onToggleArchive = onToggleArchive,
                                    onToggleMute = onToggleMute,
                                    onMarkRead = onMarkRead,
                                    onDeleteDialog = onDeleteDialog,
                                    onResolveQuery = { q ->
                                        onClearResolveError()
                                        onResolveAndOpen(q) {
                                            searchActive = false
                                            searchQuery = ""
                                        }
                                    },
                                    onStartNewChat = {
                                        onClearResolveError()
                                        showResolveDialog = true
                                    },
                                    onOpenSavedMessages = onOpenSavedMessages,
                                    onCreateGroup = {
                                        createGroupIsChannel = false
                                        showCreateGroupDialog = true
                                    },
                                    onDiscoverPublicGroups = {
                                        searchInitialFilter = SearchFilterType.GROUPS
                                        searchActive = true
                                        onRefreshDirectory()
                                    },
                                    onPublishStory = { text ->
                                        onPublishStory(text)
                                        scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_story_published)) }
                                    },
                                    onMarkStoryViewed = onMarkStoryViewed,
                                    onEditStory = onEditStory,
                                    onDeleteStory = onDeleteStory,
                                    onLikeStory = onLikeStory,
                                    onReportTarget = { key, type, name, pubOrId, reason, alsoHide ->
                                        onReportTarget(key, type, name, pubOrId, reason, alsoHide)
                                        scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_reported_fmt, name)) }
                                    }
                                )
                                1 -> WorldMapScreen(
                                    selfProfile = selfProfile,
                                    selfPubkey = selfPubkey,
                                    mapPins = mapPins,
                                    userLocation = userLocation,
                                    pendingFocus = pendingMapFocus,
                                    hideReportedDefault = hideReportedContent,
                                    mapSearchQuery = searchQuery,
                                    onClearFocus = onClearMapFocus,
                                    onUpdateViewportLocation = onUpdateViewportLocation,
                                    onBroadcastLocation = { lat, lon, label, tags ->
                                        onBroadcastLocation(lat, lon, label, tags)
                                        scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_pin_shared)) }
                                    },
                                    onCreateLocalGroup = { title, lat, lon, tags ->
                                        onCreateGroup(title, emptyList(), false, lat, lon, tags, "", false) {}
                                    },
                                    onOpenMapPin = onOpenMapPin,
                                    onToggleProfileLike = onToggleProfileLike,
                                    onToggleGroupLike = onToggleGroupLike,
                                    onClearOwnPin = onClearOwnMapPin,
                                    onDeleteGroup = onDeleteGroup,
                                    mapEvents = mapEvents,
                                    onCreateMapEvent = onCreateMapEvent,
                                    onToggleMapEventRsvp = onToggleMapEventRsvp,
                                    onReportTarget = { key, type, name, pubOrId, reason, alsoHide ->
                                        onReportTarget(key, type, name, pubOrId, reason, alsoHide)
                                        scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_reported_fmt, name)) }
                                    },
                                    appLanguage = appLanguage,
                                    onCreatePrivateGroup = { title, tags ->
                                        onCreateGroup(title, emptyList(), false, null, null, tags, "", true) {}
                                    },
                                    onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                )
                                2 -> ContactsTab(
                                    selfPubkey = selfPubkey,
                                    contacts = contacts,
                                    discoveredProfiles = allProfiles.filter {
                                        !it.isContact &&
                                            it.pubkey != selfPubkey &&
                                            (it.isMariagramUser || it.pubkey in activePeerPubkeys)
                                    },
                                    moderationFlags = moderationFlags,
                                    hideReportedContent = hideReportedContent,
                                    onOpenDm = { pub -> onOpenDialog(NostrRepository.dmDialogKey(pub)) },
                                    onOpenSavedMessages = onOpenSavedMessages,
                                    onAddContactByAddress = {
                                        onClearResolveError()
                                        showResolveDialog = true
                                    },
                                    onToggleContact = onToggleContact,
                                    onHideSearchResult = { key, type, name ->
                                        onHideSearchResult(key, type, name)
                                        scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_hidden_fmt, name)) }
                                    },
                                    onReportTarget = { key, type, name, pubOrId, reason, alsoHide ->
                                        onReportTarget(key, type, name, pubOrId, reason, alsoHide)
                                        scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_reported_fmt, name)) }
                                    },
                                    onToggleProfileLike = onToggleProfileLike
                                )
                                else -> if (showRelaysInSettings) {
                                    RelaysTab(
                                        relayStatuses = relayStatuses,
                                        relays = relays,
                                        blossomServer = blossomServer,
                                        groupRelay = groupRelay,
                                        onAddRelay = onAddRelay,
                                        onRemoveRelay = onRemoveRelay,
                                        onUpdateBlossomServer = {
                                            onUpdateBlossomServer(it)
                                            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_blossom_updated)) }
                                        },
                                        onUpdateGroupRelay = {
                                            onUpdateGroupRelay(it)
                                            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_group_relay_updated)) }
                                        },
                                        meshRelayEnabled = meshRelayEnabled,
                                        coverBridgeEnabled = coverBridgeEnabled,
                                        bleMeshEnabled = bleMeshEnabled,
                                        transportConfig = transportConfig,
                                        meshServerStats = meshServerStats,
                                        discoveredMeshPeers = discoveredMeshPeers,
                                        bleMeshStatus = bleMeshStatus,
                                        bleSyncCount = bleSyncCount,
                                        meshCapsuleCount = meshCapsuleCount,
                                        pendingUpstreamCapsuleCount = pendingUpstreamCapsuleCount,
                                        onToggleMeshRelay = onToggleMeshRelay,
                                        onToggleCoverBridge = onToggleCoverBridge,
                                        onToggleBleMesh = onToggleBleMesh,
                                        onRefreshBlePermissions = onRefreshBlePermissions,
                                        onSaveTransportConfig = {
                                            onSaveTransportConfig(it)
                                            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_transport_applied)) }
                                        },
                                        onAddManualMeshPeer = onAddManualMeshPeer,
                                        onSyncMeshNow = {
                                            onSyncMeshNow()
                                            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_mesh_sync)) }
                                        },
                                        relayFailoverStatus = relayFailoverStatus,
                                        onToggleAutoFailover = onToggleAutoFailover,
                                        onHealRelaysNow = {
                                            onHealRelaysNow()
                                            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_relays_checking)) }
                                        },
                                        turnConfig = turnConfig,
                                        turnProbeStatus = turnProbeStatus,
                                        onSaveTurnConfig = {
                                            onSaveTurnConfig(it)
                                            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_turn_saved)) }
                                        },
                                        onTestTurnServers = {
                                            onTestTurnServers(it)
                                            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_turn_testing)) }
                                        }
                                    )
                                } else SettingsTab(
                                    selfPubkey = selfPubkey,
                                    selfProfile = selfProfile,
                                    bots = bots,
                                    moderationFlags = moderationFlags,
                                    hideReportedContent = hideReportedContent,
                                    dmSpamShield = dmSpamShield,
                                    strictMariagramOnly = strictMariagramOnly,
                                    darkTheme = darkTheme,
                                    hasPasscode = hasPasscode,
                                    appLanguage = appLanguage,
                                    chatFolders = chatFolders,
                                    allDialogs = dialogs,
                                    contactPubkeys = contactPubkeys,
                                    trustedPubkeys = trustedPeerPubkeys,
                                    onSaveChatFolders = onSaveChatFolders,
                                    quarantinedMessages = quarantinedMessages,
                                    collectiveSnapshot = collectiveSnapshot,
                                    allProfiles = profilesByPubkey,
                                    savedAccounts = savedAccounts,
                                    accountBusy = accountBusy,
                                    onSwitchAccount = onSwitchAccount,
                                    onCreateOrImportAccount = onCreateOrImportAccount,
                                    onRemoveSavedAccount = onRemoveSavedAccount,
                                    nsecBackedUp = nsecBackedUp,
                                    usernameAvailability = usernameAvailability,
                                    onCheckUsername = onCheckUsername,
                                    onClearUsernameCheck = onClearUsernameCheck,
                                    onMarkNsecBackedUp = onMarkNsecBackedUp,
                                    onCopyUsername = { handle ->
                                        val formatted = if (handle.startsWith("@")) handle else "@$handle"
                                        clipboard.setText(AnnotatedString(formatted))
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                context.getString(R.string.snackbar_copied_handle_fmt, LocaleHelper.ltrIsolate(formatted))
                                            )
                                        }
                                    },
                                    onToggleTheme = onToggleTheme,
                                    onToggleHideReportedContent = onToggleHideReportedContent,
                                    onToggleDmSpamShield = onToggleDmSpamShield,
                                    onToggleStrictMariagramOnly = onToggleStrictMariagramOnly,
                                    meshRelayEnabled = meshRelayEnabled,
                                    meshServerStats = meshServerStats,
                                    relayFailoverStatus = relayFailoverStatus,
                                    turnConfig = turnConfig,
                                    turnProbeStatus = turnProbeStatus,
                                    onToggleMeshRelay = onToggleMeshRelay,
                                    onShowNotice = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                    safeVisualMode = safeVisualMode,
                                    onSetSafeVisualMode = onSetSafeVisualMode,
                                    onSetAppLanguage = onSetAppLanguage,
                                    onRestoreQuarantined = onRestoreQuarantined,
                                    onDeleteQuarantined = onDeleteQuarantined,
                                    onVoteReport = onVoteReport,
                                    onVoteReporter = onVoteReporter,
                                    onUnhideFlag = onUnhideFlag,
                                    onOpenSavedMessages = onOpenSavedMessages,
                                    onOpenRelaysTab = {
                                        selectedTab = 3
                                        showRelaysInSettings = true
                                    },
                                    onCopyNpub = {
                                        val npub = onExportNpub() ?: selfPubkey
                                        clipboard.setText(AnnotatedString(npub))
                                        scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_copied_npub)) }
                                    },
                                    onExportNsec = onExportNsec,
                                    onCopyNsec = { nsec ->
                                        clipboard.setText(AnnotatedString(nsec))
                                        scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_copied_nsec)) }
                                    },
                                    onUpdateProfile = { name, about, tags, username ->
                                        onUpdateProfile(name, about, tags, username)
                                        scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_profile_saved)) }
                                    },
                                    onUpdateAvatar = { cfg ->
                                        onUpdateAvatar(cfg)
                                        scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_avatar_saved)) }
                                    },
                                    onCreateBot = onCreateBot,
                                    onEditBot = onEditBot,
                                    onCreateBotFlow = onCreateBotFlow,
                                    onEditBotFlow = onEditBotFlow,
                                    onDuplicateBot = onDuplicateBot,
                                    onLikeBot = onLikeBot,
                                    onDeleteBot = onDeleteBot,
                                    onUpdateBotHighScore = onUpdateBotHighScore,
                                    onReportTarget = { key, type, name, pubOrId, reason, alsoHide ->
                                        onReportTarget(key, type, name, pubOrId, reason, alsoHide)
                                        scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_reported_fmt, name)) }
                                    },
                                    onSetPasscode = { pin ->
                                        onSetPasscode(pin)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                context.getString(
                                                    if (pin != null) R.string.snackbar_passcode_on else R.string.snackbar_passcode_off
                                                )
                                            )
                                        }
                                    },
                                    onLogout = onLogout,
                                    onForgetEverythingAndVanish = onForgetEverythingAndVanish,
                                    onOpenAuraDojo = { showAuraDojo = true },
                                    pendingAuraAction = pendingAuraAction,
                                    onConsumeAuraAction = { pendingAuraAction = null }
                                )
                            }
                        }
                    }
                }

                // Telegram 2025/2026 Floating Capsule Bottom Navigation Bar
                if (!useRail) {
                    TelegramFloatingBottomBar(
                        items = navItems,
                        selectedIndex = selectedTab,
                        unreadChats = totalUnread,
                        hasUnreadDm = unreadDmCount > 0,
                        hasUnreadGroup = unreadGroupCount > 0,
                        hasUnreadChannel = unreadChannelCount > 0,
                        onSelect = {
                            selectedTab = it
                            showRelaysInSettings = false
                            showArchivedView = false
                            searchActive = false
                            searchQuery = ""
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }

    if (showTopBugSelfTest) {
        val diagSnap = remember(
            selfPubkey, appLanguage, darkTheme, dialogs.size, allProfiles.size,
            contactPubkeys.size, bots.size, strictMariagramOnly, relayFailoverStatus,
            meshServerStats, turnConfig, turnProbeStatus
        ) {
            com.example.diagnostics.SelfTestSnapshot(
                selfPubkey = selfPubkey,
                appLanguage = appLanguage,
                darkTheme = darkTheme,
                dialogsCount = dialogs.size,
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
            snapshot = diagSnap,
            onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            onDismiss = { showTopBugSelfTest = false }
        )
    }

    if (showAuraDojo) {
        AuraDojoSheet(
            selfPubkey = selfPubkey,
            appLanguage = appLanguage,
            onDismiss = { showAuraDojo = false },
            onQuestAction = { action ->
                when (action) {
                    AuraQuestAction.OPEN_CHATS,
                    AuraQuestAction.POST_STORY -> {
                        showArchivedView = false
                        selectedTab = 0
                    }
                    AuraQuestAction.OPEN_MAP -> selectedTab = 1
                    AuraQuestAction.OPEN_CONTACTS -> selectedTab = 2
                    AuraQuestAction.EDIT_PROFILE,
                    AuraQuestAction.AVATAR_STUDIO,
                    AuraQuestAction.BACKUP_NSEC,
                    AuraQuestAction.CREATE_BOT -> {
                        showRelaysInSettings = false
                        selectedTab = 3
                        pendingAuraAction = action
                    }
                }
            }
        )
    }

    pendingRankUp?.let { newBelt ->
        AuraRankUpDialog(
            newBelt = newBelt,
            selfPubkey = selfPubkey,
            avatarJson = selfProfile?.avatarJson,
            appLanguage = appLanguage,
            onDismiss = { AuraStore.consumeRankUp() },
            onOpenDojo = { showAuraDojo = true }
        )
    }

    if (showNewMessageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNewMessageSheet = false },
            containerColor = tg.cardBg
        ) {
            ProvideLocalizedContent(appLanguage = appLanguage) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp)
            ) {
                Text(
                    text = stringResource(R.string.new_chat),
                    style = MaterialTheme.typography.titleLarge,
                    color = tg.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                SheetActionRow(
                    icon = Icons.Filled.PersonAdd,
                    iconBg = TgBlue,
                    title = stringResource(R.string.new_chat_encrypted_title),
                    subtitle = stringResource(R.string.new_chat_encrypted_subtitle),
                    onClick = {
                        showNewMessageSheet = false
                        onClearResolveError()
                        showResolveDialog = true
                    }
                )
                SheetActionRow(
                    icon = Icons.Filled.GroupAdd,
                    iconBg = Color(0xFF28B463),
                    title = stringResource(R.string.new_group),
                    subtitle = stringResource(
                        R.string.new_group_subtitle_fmt,
                        LocaleHelper.ltrIsolate(groupRelay.removePrefix("wss://"))
                    ),
                    onClick = {
                        showNewMessageSheet = false
                        createGroupIsChannel = false
                        showCreateGroupDialog = true
                    }
                )
                SheetActionRow(
                    icon = Icons.Filled.Campaign,
                    iconBg = Color(0xFF8E44AD),
                    title = stringResource(R.string.new_channel),
                    subtitle = stringResource(R.string.new_channel_subtitle),
                    onClick = {
                        showNewMessageSheet = false
                        createGroupIsChannel = true
                        showCreateGroupDialog = true
                    }
                )
                SheetActionRow(
                    icon = Icons.Filled.Search,
                    iconBg = Color(0xFF0288D1),
                    title = stringResource(R.string.discover_groups_title),
                    subtitle = stringResource(R.string.discover_groups_subtitle),
                    onClick = {
                        showNewMessageSheet = false
                        selectedTab = 0
                        searchInitialFilter = SearchFilterType.GROUPS
                        searchActive = true
                        onRefreshDirectory()
                    }
                )
                SheetActionRow(
                    icon = Icons.Filled.Bookmark,
                    iconBg = Color(0xFFF59E0B),
                    title = stringResource(R.string.saved_messages),
                    subtitle = stringResource(R.string.saved_messages_short_subtitle),
                    onClick = {
                        showNewMessageSheet = false
                        onOpenSavedMessages()
                    }
                )
                SheetActionRow(
                    icon = Icons.Filled.SmartToy,
                    iconBg = Color(0xFF00897B),
                    title = stringResource(R.string.bots_studio_title),
                    subtitle = stringResource(R.string.bots_studio_subtitle),
                    onClick = {
                        showNewMessageSheet = false
                        showBotStudio = true
                    }
                )
                if (contacts.isNotEmpty()) {
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(vertical = 8.dp))
                    Text(
                        text = stringResource(R.string.contacts_secret_chat_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = tg.accent,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                    contacts.take(6).forEach { contact ->
                        val name = contact.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(contact.pubkey)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showNewMessageSheet = false
                                    onOpenDialog(NostrRepository.dmDialogKey(contact.pubkey))
                                }
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NostrAvatar(
                                title = name,
                                imageUrl = contact.picture,
                                isGroup = false,
                                seed = contact.pubkey,
                                avatarJson = contact.avatarJson,
                                size = 40.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(name, style = MaterialTheme.typography.titleMedium, color = tg.textPrimary, modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                showNewMessageSheet = false
                                onStartSecretChat(contact.pubkey)
                            }) {
                                Icon(Icons.Filled.Lock, contentDescription = stringResource(R.string.start_secret_chat_cd), tint = TgOnlineGreen)
                            }
                        }
                    }
                }
            }
            }
        }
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
                pendingReportRequest = ReportRequest(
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

    pendingReportRequest?.let { req ->
        ReportContentDialog(
            request = req,
            hideReportedDefault = hideReportedContent,
            onDismiss = { pendingReportRequest = null },
            onSubmitReport = { reason, alsoHide ->
                onReportTarget(req.targetKey, req.targetType, req.displayName, req.pubkeyOrEventId, reason, alsoHide)
                pendingReportRequest = null
            }
        )
    }

    if (showResolveDialog) {
        ResolveTargetDialog(
            busy = resolveBusy,
            error = resolveError,
            onDismiss = { showResolveDialog = false },
            onResolve = { q ->
                onResolveAndOpen(q) {
                    showResolveDialog = false
                }
            }
        )
    }

    if (showCreateGroupDialog) {
        CreateGroupDialog(
            contacts = contacts,
            groupRelay = groupRelay,
            isChannel = createGroupIsChannel,
            usernameAvailability = groupUsernameAvailability,
            onCheckUsername = onCheckGroupUsername,
            onClearUsernameCheck = onClearGroupUsernameCheck,
            onDismiss = {
                onClearGroupUsernameCheck()
                showCreateGroupDialog = false
            },
            onCreate = { title, members, tags, username, isPrivate ->
                onCreateGroup(title, members, createGroupIsChannel, null, null, tags, username, isPrivate) {
                    showCreateGroupDialog = false
                }
            }
        )
    }
}

@Composable
private fun TelegramMainTopBar(
    selectedTab: Int,
    showArchivedView: Boolean,
    showRelaysInSettings: Boolean,
    searchActive: Boolean,
    searchQuery: String,
    connectedRelays: Int,
    relayStatuses: List<RelayStatus>,
    onBackArchived: () -> Unit,
    onBackRelays: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onOpenRelays: () -> Unit,
    onOpenResolve: () -> Unit,
    onOpenBugSelfTest: () -> Unit = {},
    auraBelt: AuraBelt = AuraBelt.NONE,
    onOpenAuraDojo: () -> Unit = {}
) {
    val tg = LocalTelegramColors.current
    Surface(
        color = tg.topBarBg,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (searchActive && selectedTab in listOf(0, 1, 2)) {
                    IconButton(onClick = onToggleSearch) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.search_close), tint = tg.textPrimary)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(tg.composerFieldBg)
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = tg.textPrimary),
                            cursorBrush = SolidColor(tg.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chats_filter_input")
                        ) { innerTextField ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(
                                        if (selectedTab == 1) R.string.search_map_hint else R.string.search_chats_hint
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tg.textSecondary
                                )
                            }
                            innerTextField()
                        }
                    }
                } else {
                    if (showArchivedView && selectedTab == 0) {
                        IconButton(onClick = onBackArchived) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close_archive), tint = tg.textPrimary)
                        }
                    } else if (showRelaysInSettings && selectedTab == 3) {
                        IconButton(
                            onClick = onBackRelays,
                            modifier = Modifier.testTag("relays_back_to_settings_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back_to_settings),
                                tint = tg.textPrimary
                            )
                        }
                    } else if (selectedTab == 0) {
                        MariagramBrandLogo(
                            size = 30.dp,
                            showRing = true
                        )
                        Spacer(Modifier.width(10.dp))
                    } else {
                        Spacer(Modifier.width(6.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                selectedTab == 0 && showArchivedView -> stringResource(R.string.archived_chats)
                                selectedTab == 0 && connectedRelays == 0 -> stringResource(R.string.status_connecting)
                                selectedTab == 0 -> stringResource(R.string.app_name)
                                selectedTab == 1 -> stringResource(R.string.map_title)
                                selectedTab == 2 -> stringResource(R.string.nav_contacts)
                                selectedTab == 3 && showRelaysInSettings -> stringResource(R.string.nav_relays)
                                else -> stringResource(R.string.nav_settings)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tg.textPrimary
                        )
                    }
                    RelayStatusBadge(statuses = relayStatuses, onClick = onOpenRelays)
                    IconButton(
                        onClick = onOpenAuraDojo,
                        modifier = Modifier.testTag("top_aura_dojo_button")
                    ) {
                        val beltTint = when (auraBelt) {
                            AuraBelt.NONE -> tg.textSecondary
                            AuraBelt.WHITE -> tg.accent
                            AuraBelt.BLACK_DAN_1, AuraBelt.BLACK_DAN_3, AuraBelt.BLACK_DAN_5 -> Color(0xFFFFC107)
                            AuraBelt.GOLDEN_GRANDMASTER -> Color(0xFFFFB300)
                            AuraBelt.COSMIC_PRISM -> Color(0xFF9C7AFF)
                            else -> Color(auraBelt.secondaryHex)
                        }
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.MilitaryTech,
                                contentDescription = stringResource(R.string.aura_dojo_title),
                                tint = beltTint
                            )
                            if (auraBelt != AuraBelt.NONE) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(auraBelt.primaryHex), Color(auraBelt.secondaryHex))
                                            )
                                        )
                                        .border(1.dp, tg.topBarBg, CircleShape)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onOpenBugSelfTest,
                        modifier = Modifier.testTag("top_bug_selftest_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BugReport,
                            contentDescription = stringResource(R.string.selftest_bug_button_cd),
                            tint = Color(0xFFD81B60)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (selectedTab in listOf(0, 1, 2)) onToggleSearch() else onOpenResolve()
                        },
                        modifier = Modifier.testTag("top_resolve_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = stringResource(R.string.search_content_desc),
                            tint = tg.textPrimary
                        )
                    }
                }
            }
            HorizontalDivider(color = tg.divider, thickness = 0.7.dp)
        }
    }
}

@Composable
private fun TelegramFloatingBottomBar(
    items: List<Triple<String, ImageVector, ImageVector>>,
    selectedIndex: Int,
    unreadChats: Int,
    hasUnreadDm: Boolean = false,
    hasUnreadGroup: Boolean = false,
    hasUnreadChannel: Boolean = false,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tg = LocalTelegramColors.current
    val barBorderBrush = remember(tg.glassNavBorder, tg.divider, tg.accent) {
        Brush.linearGradient(
            listOf(
                tg.glassNavBorder,
                tg.divider.copy(alpha = 0.3f),
                tg.accent.copy(alpha = 0.4f)
            )
        )
    }
    val badgeBrush = remember { Brush.linearGradient(listOf(TgBlue, TgBlueDeep)) }
    Surface(
        color = tg.glassNavBg,
        shape = RoundedCornerShape(32.dp),
        shadowElevation = 14.dp,
        modifier = modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .border(1.dp, barBorderBrush, RoundedCornerShape(32.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, (label, filled, outlined) ->
                val selected = selectedIndex == index
                val pillBg by animateColorAsState(
                    targetValue = if (selected) tg.accent.copy(alpha = 0.16f) else Color.Transparent,
                    label = "navPillBg_$index"
                )
                val itemTint by animateColorAsState(
                    targetValue = if (selected) tg.accent else tg.textSecondary,
                    label = "navItemTint_$index"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.12f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "navIconScale_$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(pillBg)
                        .then(
                            if (selected) {
                                Modifier.border(
                                    width = 0.75.dp,
                                    color = tg.accent.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(24.dp)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onSelect(index) }
                        .padding(vertical = 6.dp)
                        .testTag("nav_tab_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box {
                            Icon(
                                imageVector = if (selected) filled else outlined,
                                contentDescription = label,
                                tint = itemTint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            if (index == 0 && unreadChats > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .background(
                                            if (hasUnreadDm) Color(0xFFE53935)
                                            else if (hasUnreadChannel) Color(0xFFD81B60)
                                            else Color(0xFF1E88E5),
                                            CircleShape
                                        )
                                        .border(1.dp, tg.glassNavBg, CircleShape)
                                ) {
                                    Text(
                                        text = if (unreadChats > 99) "99+" else unreadChats.toString(),
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            if (index == 0 && (hasUnreadGroup || hasUnreadChannel) && unreadChats > 0) {
                                Row(
                                    modifier = Modifier.align(Alignment.BottomStart),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (hasUnreadGroup) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF1E88E5))
                                                .border(0.75.dp, tg.glassNavBg, CircleShape)
                                        )
                                    }
                                    if (hasUnreadChannel) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFD81B60))
                                                .border(0.75.dp, tg.glassNavBg, CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = itemTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ChatsTab(
    selfPubkey: String,
    selfProfile: ProfileEntity?,
    appLanguage: String = LocaleHelper.LANG_SYSTEM,
    dialogs: List<DialogItem>,
    messageRequests: List<DialogItem>,
    blockedSpamDialogs: List<DialogItem>,
    blockedSpamCount: Int,
    quarantinedMessages: List<MessageEntity>,
    collectiveSnapshot: CollectiveSnapshot,
    hideReportedContent: Boolean,
    stories: List<StoryEntity>,
    profilesByPubkey: Map<String, ProfileEntity>,
    chatFolders: List<ChatFolderConfig>,
    contactPubkeys: Set<String>,
    trustedPubkeys: Set<String>,
    selectedFolderId: String,
    showArchivedView: Boolean,
    searchQuery: String,
    resolveBusy: Boolean,
    onSelectFolder: (String) -> Unit,
    onSaveChatFolders: (List<ChatFolderConfig>) -> Unit,
    onOpenArchivedView: () -> Unit,
    onOpenDialog: (String) -> Unit,
    onAcceptMessageRequest: (String, String) -> Unit,
    onBlockSpammer: (String, String, String) -> Unit,
    onPurgeAllSpam: (Boolean) -> Unit,
    onRestoreQuarantined: (String, Boolean) -> Unit,
    onDeleteQuarantined: (String) -> Unit,
    onVoteReport: (String, String, String) -> Unit,
    onVoteReporter: (String, String, String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onMarkRead: (String) -> Unit,
    onDeleteDialog: (String) -> Unit,
    onResolveQuery: (String) -> Unit,
    onStartNewChat: () -> Unit,
    onOpenSavedMessages: () -> Unit,
    onCreateGroup: () -> Unit,
    onDiscoverPublicGroups: () -> Unit = {},
    onPublishStory: (String) -> Unit,
    onMarkStoryViewed: (String) -> Unit,
    onEditStory: (String, String) -> Unit,
    onDeleteStory: (String) -> Unit,
    onLikeStory: (String) -> Unit,
    onReportTarget: (String, String, String, String, String, Boolean) -> Unit
) {
    val tg = LocalTelegramColors.current
    val scope = rememberCoroutineScope()
    var actionTarget by remember { mutableStateOf<DialogItem?>(null) }
    var pendingDelete by remember { mutableStateOf<DialogItem?>(null) }
    var showRequestsSheet by remember { mutableStateOf(false) }
    var showCollectiveSafety by remember { mutableStateOf(false) }
    var showFoldersEditor by remember { mutableStateOf(false) }
    var focusFolderIdForEdit by remember { mutableStateOf<String?>(null) }
    var folderAssignTarget by remember { mutableStateOf<DialogItem?>(null) }
    var storyReportRequest by remember { mutableStateOf<ReportRequest?>(null) }

    val archivedDialogs = remember(dialogs) { dialogs.filter { it.isArchived } }
    val visibleFolders = remember(chatFolders) {
        val sanitized = ChatFolderDefaults.sanitize(chatFolders)
        sanitized.filter { it.isVisible }.ifEmpty { listOf(sanitized.first()) }
    }
    val initialIdx = remember(visibleFolders, selectedFolderId) {
        visibleFolders.indexOfFirst { it.id == selectedFolderId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialIdx) { visibleFolders.size }
    val tabScrollState = rememberScrollState()

    LaunchedEffect(pagerState.currentPage, visibleFolders) {
        val current = visibleFolders.getOrNull(pagerState.currentPage)
        if (current != null && current.id != selectedFolderId) {
            onSelectFolder(current.id)
        }
    }

    LaunchedEffect(selectedFolderId, visibleFolders) {
        val target = visibleFolders.indexOfFirst { it.id == selectedFolderId }
        if (target >= 0 && target != pagerState.currentPage && !pagerState.isScrollInProgress) {
            pagerState.scrollToPage(target)
        }
    }

    val looksResolvable = remember(searchQuery) {
        val q = searchQuery.trim()
        q.startsWith("npub1") ||
            (q.startsWith("@") && NostrRepository.isValidUsername(q)) ||
            q.contains("@") ||
            q.contains("'") ||
            q.matches(Regex("[0-9a-fA-F]{64}"))
    }

    val hasCollectiveQuarantine = remember(collectiveSnapshot) {
        collectiveSnapshot.rankedTargets.any { it.verdict == CollectiveVerdict.COLLECTIVE_QUARANTINE }
    }
    val hasShieldItems = messageRequests.isNotEmpty() ||
        blockedSpamDialogs.isNotEmpty() ||
        blockedSpamCount > 0 ||
        quarantinedMessages.isNotEmpty() ||
        hasCollectiveQuarantine

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tg.windowBg)
    ) {
        if (!showArchivedView && searchQuery.isBlank()) {
            TelegramStoriesRow(
                selfPubkey = selfPubkey,
                selfProfile = selfProfile,
                stories = stories,
                profilesByPubkey = profilesByPubkey,
                onPublishStory = onPublishStory,
                onMarkViewed = onMarkStoryViewed,
                onEditStory = onEditStory,
                onDeleteStory = onDeleteStory,
                onLikeStory = onLikeStory,
                onReportStory = { story ->
                    storyReportRequest = ReportRequest(
                        targetKey = NostrRepository.storyFlagKey(story.eventId),
                        targetType = "STORY",
                        displayName = story.text.take(48).ifBlank { "Story" },
                        pubkeyOrEventId = story.eventId
                    )
                }
            )
        }
        // Telegram-style Customizable Horizontal Folder Tabs (long-press any tab or tap Tune to edit)
        if (!showArchivedView) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(tabScrollState)
                        .padding(start = 10.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    visibleFolders.forEachIndexed { index, folder ->
                        val isSelected = pagerState.currentPage == index
                        val badgeCount = remember(folder, dialogs, contactPubkeys, trustedPubkeys) {
                            ChatFolderDefaults.unreadCount(folder, dialogs, contactPubkeys, trustedPubkeys)
                        }
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .combinedClickable(
                                    onClick = {
                                        onSelectFolder(folder.id)
                                        scope.launch { pagerState.animateScrollToPage(index) }
                                    },
                                    onLongClick = {
                                        focusFolderIdForEdit = folder.id
                                        showFoldersEditor = true
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("chat_folder_tab_${folder.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = localizedFolderTitle(folder),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) tg.accent else tg.textSecondary
                                )
                                if (badgeCount > 0) {
                                    Surface(
                                        color = if (isSelected) tg.unreadBadgeActive else tg.unreadBadgeMuted,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .height(3.dp)
                                    .width(28.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (isSelected) tg.accent else Color.Transparent)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        focusFolderIdForEdit = null
                        showFoldersEditor = true
                    },
                    modifier = Modifier.testTag("edit_chat_folders_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = stringResource(R.string.folder_edit_cd),
                        tint = tg.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            HorizontalDivider(color = tg.divider, thickness = 0.7.dp)
        }

        AnimatedVisibility(visible = looksResolvable) {
            Surface(
                color = tg.accent.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !resolveBusy) { onResolveQuery(searchQuery) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = tg.accent)
                    Text(
                        text = if (resolveBusy) {
                            stringResource(R.string.resolving)
                        } else {
                            stringResource(R.string.open_nostr_target_fmt, LocaleHelper.ltrIsolate(searchQuery.trim()))
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = tg.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (showArchivedView) {
            val filteredArchived = remember(archivedDialogs, searchQuery) {
                if (searchQuery.isBlank()) archivedDialogs
                else archivedDialogs.filter {
                    it.title.contains(searchQuery, ignoreCase = true) ||
                        it.lastText.contains(searchQuery, ignoreCase = true) ||
                        it.subtitle.contains(searchQuery, ignoreCase = true)
                }
            }
            DialogFolderPageList(
                folder = null,
                folderDialogs = filteredArchived,
                archivedDialogs = emptyList(),
                showArchivedView = true,
                searchQuery = searchQuery,
                showShieldBanner = false,
                messageRequests = messageRequests,
                blockedSpamDialogs = blockedSpamDialogs,
                blockedSpamCount = blockedSpamCount,
                quarantinedMessages = quarantinedMessages,
                collectiveSnapshot = collectiveSnapshot,
                hasCollectiveQuarantine = hasCollectiveQuarantine,
                onOpenShieldSheet = { showRequestsSheet = true },
                onOpenCollectiveSafety = { showCollectiveSafety = true },
                onOpenArchivedView = onOpenArchivedView,
                onOpenDialog = onOpenDialog,
                onActionTarget = { actionTarget = it },
                onStartNewChat = onStartNewChat,
                onOpenSavedMessages = onOpenSavedMessages,
                onCreateGroup = onCreateGroup,
                onDiscoverPublicGroups = onDiscoverPublicGroups,
                onEditCurrentFolder = {
                    focusFolderIdForEdit = null
                    showFoldersEditor = true
                }
            )
        } else {
            HorizontalPager(
                state = pagerState,
                key = { page -> visibleFolders.getOrNull(page)?.id ?: page },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("chat_folders_pager")
            ) { page ->
                val folder = visibleFolders[page]
                val folderDialogs = remember(folder, dialogs, contactPubkeys, trustedPubkeys, searchQuery) {
                    ChatFolderDefaults.filterDialogs(folder, dialogs, contactPubkeys, trustedPubkeys, searchQuery)
                }
                val isPrimaryAllPage = folder.isAllChats || (page == 0 && visibleFolders.none { it.isAllChats })
                DialogFolderPageList(
                    folder = folder,
                    folderDialogs = folderDialogs,
                    archivedDialogs = if (isPrimaryAllPage) archivedDialogs else emptyList(),
                    showArchivedView = false,
                    searchQuery = searchQuery,
                    showShieldBanner = isPrimaryAllPage && hasShieldItems && searchQuery.isBlank(),
                    messageRequests = messageRequests,
                    blockedSpamDialogs = blockedSpamDialogs,
                    blockedSpamCount = blockedSpamCount,
                    quarantinedMessages = quarantinedMessages,
                    collectiveSnapshot = collectiveSnapshot,
                    hasCollectiveQuarantine = hasCollectiveQuarantine,
                    onOpenShieldSheet = { showRequestsSheet = true },
                    onOpenCollectiveSafety = { showCollectiveSafety = true },
                    onOpenArchivedView = onOpenArchivedView,
                    onOpenDialog = onOpenDialog,
                    onActionTarget = { actionTarget = it },
                    onStartNewChat = onStartNewChat,
                    onOpenSavedMessages = onOpenSavedMessages,
                    onCreateGroup = onCreateGroup,
                    onDiscoverPublicGroups = onDiscoverPublicGroups,
                    onEditCurrentFolder = {
                        focusFolderIdForEdit = folder.id
                        showFoldersEditor = true
                    }
                )
            }
        }
    }

    if (showFoldersEditor) {
        ChatFoldersEditorDialog(
            initialFolders = chatFolders,
            allDialogs = dialogs,
            contactPubkeys = contactPubkeys,
            trustedPubkeys = trustedPubkeys,
            focusFolderId = focusFolderIdForEdit,
            onDismiss = {
                showFoldersEditor = false
                focusFolderIdForEdit = null
            },
            onSaveFolders = onSaveChatFolders
        )
    }

    actionTarget?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { actionTarget = null },
            containerColor = tg.cardBg
        ) {
            ProvideLocalizedContent(appLanguage = appLanguage) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp)
            ) {
                Text(
                    text = if (item.isSavedMessages) stringResource(R.string.saved_messages) else item.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = tg.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                SheetActionRow(
                    icon = Icons.Filled.PushPin,
                    iconBg = TgBlue,
                    title = stringResource(if (item.isPinned) R.string.action_unpin else R.string.action_pin),
                    subtitle = stringResource(R.string.action_pin_subtitle),
                    onClick = {
                        onTogglePin(item.dialogKey)
                        actionTarget = null
                    }
                )
                SheetActionRow(
                    icon = Icons.Filled.Folder,
                    iconBg = Color(0xFFF39C12),
                    title = stringResource(R.string.action_add_to_folder),
                    subtitle = stringResource(R.string.action_add_to_folder_subtitle),
                    onClick = {
                        folderAssignTarget = item
                        actionTarget = null
                    }
                )
                SheetActionRow(
                    icon = if (item.isMuted) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                    iconBg = Color(0xFFF59E0B),
                    title = stringResource(if (item.isMuted) R.string.action_unmute else R.string.action_mute),
                    subtitle = stringResource(R.string.action_mute_subtitle),
                    onClick = {
                        onToggleMute(item.dialogKey)
                        actionTarget = null
                    }
                )
                if (item.unreadCount > 0) {
                    SheetActionRow(
                        icon = Icons.Filled.MarkChatRead,
                        iconBg = Color(0xFF28B463),
                        title = stringResource(R.string.action_mark_read),
                        subtitle = stringResource(R.string.action_mark_read_subtitle),
                        onClick = {
                            onMarkRead(item.dialogKey)
                            actionTarget = null
                        }
                    )
                }
                SheetActionRow(
                    icon = if (item.isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                    iconBg = Color(0xFF5C6BC0),
                    title = stringResource(if (item.isArchived) R.string.action_unarchive else R.string.action_archive),
                    subtitle = stringResource(if (item.isArchived) R.string.action_unarchive_subtitle else R.string.action_archive_subtitle),
                    onClick = {
                        onToggleArchive(item.dialogKey)
                        actionTarget = null
                    }
                )
                if (!item.isGroup && !item.isSavedMessages) {
                    SheetActionRow(
                        icon = Icons.Filled.Block,
                        iconBg = Color(0xFFD81B60),
                        title = stringResource(R.string.action_block_report_spam),
                        subtitle = stringResource(R.string.action_block_report_spam_subtitle),
                        onClick = {
                            onBlockSpammer(item.pubkeyOrGroupId, item.title, item.dialogKey)
                            actionTarget = null
                        }
                    )
                }
                SheetActionRow(
                    icon = Icons.Filled.Delete,
                    iconBg = TgRoseError,
                    title = stringResource(R.string.action_delete_chat),
                    subtitle = stringResource(R.string.action_delete_chat_subtitle),
                    onClick = {
                        pendingDelete = item
                        actionTarget = null
                    }
                )
            }
            }
        }
    }

    folderAssignTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { folderAssignTarget = null },
            title = {
                Text(
                    text = stringResource(R.string.folder_for_title_fmt, target.title),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val editableFolders = chatFolders.filterNot { it.isAllChats }
                    if (editableFolders.isEmpty()) {
                        Text(
                            text = stringResource(R.string.folder_none_custom),
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textSecondary
                        )
                    } else {
                        editableFolders.forEach { folder ->
                            val isMember = ChatFolderDefaults.matches(
                                folder, target, contactPubkeys, trustedPubkeys
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val updated = chatFolders.map { f ->
                                            if (f.id != folder.id) f
                                            else if (isMember) {
                                                f.copy(
                                                    includedDialogKeys = f.includedDialogKeys - target.dialogKey,
                                                    excludedDialogKeys = f.excludedDialogKeys + target.dialogKey
                                                )
                                            } else {
                                                f.copy(
                                                    excludedDialogKeys = f.excludedDialogKeys - target.dialogKey,
                                                    includedDialogKeys = f.includedDialogKeys + target.dialogKey
                                                )
                                            }
                                        }
                                        onSaveChatFolders(updated)
                                    }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = isMember, onCheckedChange = null)
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = localizedFolderTitle(folder),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tg.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(
                                            if (folder.isVisible) R.string.folder_visible_tab else R.string.folder_hidden_tab
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tg.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        folderAssignTarget = null
                        focusFolderIdForEdit = null
                        showFoldersEditor = true
                    }
                ) {
                    Text(stringResource(R.string.folder_manage), color = tg.accent)
                }
            },
            confirmButton = {
                TextButton(onClick = { folderAssignTarget = null }) {
                    Text(stringResource(R.string.action_close), color = tg.accent)
                }
            }
        )
    }

    if (showRequestsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRequestsSheet = false },
            containerColor = tg.cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .heightIn(max = 560.dp)
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.requests_sheet_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = tg.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.requests_sheet_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textSecondary
                        )
                    }
                    if (blockedSpamDialogs.isNotEmpty() || messageRequests.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                onPurgeAllSpam(blockedSpamDialogs.isEmpty())
                                showRequestsSheet = false
                            },
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp), tint = TgRoseError)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(
                                    if (blockedSpamDialogs.isNotEmpty()) R.string.requests_purge_spam else R.string.requests_clear_all
                                ),
                                color = TgRoseError,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        showRequestsSheet = false
                        showCollectiveSafety = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .testTag("open_collective_safety_from_requests")
                ) {
                    Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(18.dp), tint = TgOnlineGreen)
                    Spacer(Modifier.width(8.dp))
                    Text("${stringResource(R.string.collective_safety_title)} (${quarantinedMessages.size})")
                }
                HorizontalDivider(color = tg.divider, modifier = Modifier.padding(top = 6.dp))
                if (messageRequests.isEmpty() && blockedSpamDialogs.isEmpty()) {
                    Text(
                        text = stringResource(R.string.requests_blocked_summary_fmt, blockedSpamCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tg.textSecondary,
                        modifier = Modifier.padding(20.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        if (messageRequests.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.requests_unknown_header_fmt, messageRequests.size),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tg.accent,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                )
                            }
                            items(messageRequests, key = { "req_${it.dialogKey}" }) { req ->
                                ShieldDialogRow(
                                    item = req,
                                    badgeText = stringResource(R.string.requests_unknown_badge),
                                    badgeColor = TgBlue,
                                    onAccept = {
                                        showRequestsSheet = false
                                        onAcceptMessageRequest(req.pubkeyOrGroupId, req.dialogKey)
                                    },
                                    onBlock = {
                                        onBlockSpammer(req.pubkeyOrGroupId, req.title, req.dialogKey)
                                    }
                                )
                            }
                        }
                        if (blockedSpamDialogs.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.requests_spam_header_fmt, blockedSpamDialogs.size),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TgRoseError,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                )
                            }
                            items(blockedSpamDialogs, key = { "spam_${it.dialogKey}" }) { spam ->
                                ShieldDialogRow(
                                    item = spam,
                                    badgeText = spam.spamReason.ifBlank { stringResource(R.string.requests_suspected_scam) },
                                    badgeColor = TgRoseError,
                                    onAccept = {
                                        showRequestsSheet = false
                                        onAcceptMessageRequest(spam.pubkeyOrGroupId, spam.dialogKey)
                                    },
                                    onBlock = {
                                        onBlockSpammer(spam.pubkeyOrGroupId, spam.title, spam.dialogKey)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.delete_chat_title)) },
            text = { Text(stringResource(R.string.delete_chat_body_fmt, item.title)) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteDialog(item.dialogKey)
                        pendingDelete = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showCollectiveSafety) {
        CollectiveSafetySheet(
            quarantinedMessages = quarantinedMessages,
            collectiveSnapshot = collectiveSnapshot,
            allProfiles = profilesByPubkey,
            filterDialogKey = null,
            initialTab = if (quarantinedMessages.isNotEmpty()) 0 else 1,
            onDismiss = { showCollectiveSafety = false },
            onRestoreMessage = onRestoreQuarantined,
            onDeleteQuarantined = onDeleteQuarantined,
            onVoteReport = onVoteReport,
            onVoteReporter = onVoteReporter
        )
    }

    storyReportRequest?.let { req ->
        ReportContentDialog(
            request = req,
            hideReportedDefault = hideReportedContent,
            onDismiss = { storyReportRequest = null },
            onSubmitReport = { reason, alsoHide ->
                onReportTarget(req.targetKey, req.targetType, req.displayName, req.pubkeyOrEventId, reason, alsoHide)
                storyReportRequest = null
            }
        )
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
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
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TelegramSettingsIcon(icon = icon, containerColor = iconBg)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = tg.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = tg.textSecondary)
        }
    }
}

@Composable
private fun ShieldDialogRow(
    item: DialogItem,
    badgeText: String,
    badgeColor: Color,
    onAccept: () -> Unit,
    onBlock: () -> Unit
) {
    val tg = LocalTelegramColors.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NostrAvatar(
                title = item.title,
                imageUrl = null,
                isGroup = false,
                seed = item.pubkeyOrGroupId,
                avatarJson = item.avatarJson,
                size = 46.dp,
                allowExternalPhoto = false
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = tg.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.lastText.ifBlank { if (item.hasMedia) stringResource(R.string.attachment_generic) else "" },
                    style = MaterialTheme.typography.bodySmall,
                    color = tg.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onAccept) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = stringResource(R.string.accept_chat_cd),
                    tint = TgOnlineGreen
                )
            }
            IconButton(onClick = onBlock) {
                Icon(
                    imageVector = Icons.Filled.Block,
                    contentDescription = stringResource(R.string.block_report_cd),
                    tint = TgRoseError
                )
            }
        }
        HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 74.dp))
    }
}

internal fun formatTelegramListTime(epochSec: Long): String {
    val msgCal = Calendar.getInstance().apply { timeInMillis = epochSec * 1000L }
    val nowCal = Calendar.getInstance()
    val sameDay = msgCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
        msgCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)
    val pattern = if (sameDay) "HH:mm" else "MMM d"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(epochSec * 1000L))
}
