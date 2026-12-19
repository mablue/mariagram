package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Hub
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
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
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
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.LocaleHelper
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class ChatFolder(val labelRes: Int) {
    ALL(R.string.folder_all),
    UNREAD(R.string.folder_unread),
    PERSONAL(R.string.folder_personal),
    GROUPS(R.string.folder_groups),
    CHANNELS(R.string.folder_channels)
}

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
    onSyncMeshNow: () -> Unit = {}
) {
    val tg = LocalTelegramColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedFolder by remember { mutableStateOf(ChatFolder.ALL) }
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
    val profilesByPubkey = remember(allProfiles) { allProfiles.associateBy { it.pubkey } }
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
    val connectedRelays = remember(relayStatuses) {
        relayStatuses.count { it.state == RelayState.CONNECTED }
    }

    val navItems = listOf(
        Triple(stringResource(R.string.nav_chats), Icons.AutoMirrored.Filled.Chat, Icons.Outlined.ChatBubbleOutline),
        Triple(stringResource(R.string.nav_map), Icons.Filled.Explore, Icons.Outlined.Explore),
        Triple(stringResource(R.string.nav_contacts), Icons.Filled.People, Icons.Outlined.People),
        Triple(stringResource(R.string.nav_relays), Icons.Filled.Hub, Icons.Outlined.Hub),
        Triple(stringResource(R.string.nav_settings), Icons.Filled.Settings, Icons.Outlined.Settings)
    )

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
                    searchActive = searchActive,
                    searchQuery = searchQuery,
                    connectedRelays = connectedRelays,
                    relayStatuses = relayStatuses,
                    onBackArchived = { showArchivedView = false },
                    onSearchQueryChange = { searchQuery = it },
                    onToggleSearch = {
                        searchActive = !searchActive
                        if (!searchActive) searchQuery = ""
                    },
                    onOpenRelays = { selectedTab = 3 },
                    onOpenResolve = {
                        onClearResolveError()
                        showResolveDialog = true
                    }
                )
            },
            floatingActionButton = {
                if (selectedTab == 0 || selectedTab == 2) {
                    FloatingActionButton(
                        onClick = { showNewMessageSheet = true },
                        shape = CircleShape,
                        containerColor = TgBlue,
                        contentColor = Color.White,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 5.dp),
                        modifier = Modifier
                            .padding(bottom = if (useRail) 8.dp else 82.dp)
                            .size(56.dp)
                            .testTag("new_chat_fab")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.new_chat))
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
                                    scope.launch { snackbarHostState.showSnackbar("Hidden \"$name\" from search") }
                                },
                                onReportTarget = { key, type, name, pubOrId, reason, alsoHide ->
                                    onReportTarget(key, type, name, pubOrId, reason, alsoHide)
                                    scope.launch { snackbarHostState.showSnackbar("Reported \"$name\" (NIP-56)") }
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
                                    dialogs = dialogs,
                                    messageRequests = messageRequests,
                                    blockedSpamDialogs = blockedSpamDialogs,
                                    blockedSpamCount = blockedSpamCount,
                                    quarantinedMessages = quarantinedMessages,
                                    collectiveSnapshot = collectiveSnapshot,
                                    hideReportedContent = hideReportedContent,
                                    stories = stories,
                                    profilesByPubkey = profilesByPubkey,
                                    selectedFolder = selectedFolder,
                                    showArchivedView = showArchivedView,
                                    searchQuery = searchQuery,
                                    resolveBusy = resolveBusy,
                                    onSelectFolder = { selectedFolder = it },
                                    onOpenArchivedView = { showArchivedView = true },
                                    onOpenDialog = onOpenDialog,
                                    onAcceptMessageRequest = onAcceptMessageRequest,
                                    onBlockSpammer = { pub, name, dKey ->
                                        onBlockSpammer(pub, name, dKey)
                                        scope.launch { snackbarHostState.showSnackbar("Blocked & reported \"$name\"") }
                                    },
                                    onPurgeAllSpam = { includeRequests ->
                                        onPurgeAllSpam(includeRequests)
                                        scope.launch { snackbarHostState.showSnackbar("Cleaned spam & scam DMs") }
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
                                        scope.launch { snackbarHostState.showSnackbar("Story published to Nostr relays") }
                                    },
                                    onMarkStoryViewed = onMarkStoryViewed,
                                    onEditStory = onEditStory,
                                    onDeleteStory = onDeleteStory,
                                    onLikeStory = onLikeStory,
                                    onReportTarget = { key, type, name, pubOrId, reason, alsoHide ->
                                        onReportTarget(key, type, name, pubOrId, reason, alsoHide)
                                        scope.launch { snackbarHostState.showSnackbar("Reported \"$name\" (NIP-56)") }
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
                                        scope.launch { snackbarHostState.showSnackbar("Location pin shared on World Map") }
                                    },
                                    onCreateLocalGroup = { title, lat, lon, tags ->
                                        onCreateGroup(title, emptyList(), false, lat, lon, tags, "", false) {}
                                    },
                                    onOpenMapPin = onOpenMapPin,
                                    onToggleProfileLike = onToggleProfileLike,
                                    onToggleGroupLike = onToggleGroupLike,
                                    onClearOwnPin = onClearOwnMapPin,
                                    onDeleteGroup = onDeleteGroup,
                                    onReportTarget = { key, type, name, pubOrId, reason, alsoHide ->
                                        onReportTarget(key, type, name, pubOrId, reason, alsoHide)
                                        scope.launch { snackbarHostState.showSnackbar("Reported \"$name\" (NIP-56)") }
                                    }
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
                                        scope.launch { snackbarHostState.showSnackbar("Hidden \"$name\"") }
                                    },
                                    onReportTarget = { key, type, name, pubOrId, reason, alsoHide ->
                                        onReportTarget(key, type, name, pubOrId, reason, alsoHide)
                                        scope.launch { snackbarHostState.showSnackbar("Reported \"$name\" (NIP-56)") }
                                    },
                                    onToggleProfileLike = onToggleProfileLike
                                )
                                3 -> RelaysTab(
                                    relayStatuses = relayStatuses,
                                    relays = relays,
                                    blossomServer = blossomServer,
                                    groupRelay = groupRelay,
                                    onAddRelay = onAddRelay,
                                    onRemoveRelay = onRemoveRelay,
                                    onUpdateBlossomServer = {
                                        onUpdateBlossomServer(it)
                                        scope.launch { snackbarHostState.showSnackbar("Blossom server updated") }
                                    },
                                    onUpdateGroupRelay = {
                                        onUpdateGroupRelay(it)
                                        scope.launch { snackbarHostState.showSnackbar("Group relay updated") }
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
                                        scope.launch { snackbarHostState.showSnackbar("Resilient transport settings applied") }
                                    },
                                    onAddManualMeshPeer = onAddManualMeshPeer,
                                    onSyncMeshNow = {
                                        onSyncMeshNow()
                                        scope.launch { snackbarHostState.showSnackbar("Local peer sync triggered") }
                                    }
                                )
                                else -> SettingsTab(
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
                                    quarantinedMessages = quarantinedMessages,
                                    collectiveSnapshot = collectiveSnapshot,
                                    allProfiles = profilesByPubkey,
                                    nsecBackedUp = nsecBackedUp,
                                    usernameAvailability = usernameAvailability,
                                    onCheckUsername = onCheckUsername,
                                    onClearUsernameCheck = onClearUsernameCheck,
                                    onMarkNsecBackedUp = onMarkNsecBackedUp,
                                    onCopyUsername = { handle ->
                                        val formatted = if (handle.startsWith("@")) handle else "@$handle"
                                        clipboard.setText(AnnotatedString(formatted))
                                        scope.launch { snackbarHostState.showSnackbar("Copied $formatted to clipboard") }
                                    },
                                    onToggleTheme = onToggleTheme,
                                    onToggleHideReportedContent = onToggleHideReportedContent,
                                    onToggleDmSpamShield = onToggleDmSpamShield,
                                    onToggleStrictMariagramOnly = onToggleStrictMariagramOnly,
                                    onSetAppLanguage = onSetAppLanguage,
                                    onRestoreQuarantined = onRestoreQuarantined,
                                    onDeleteQuarantined = onDeleteQuarantined,
                                    onVoteReport = onVoteReport,
                                    onVoteReporter = onVoteReporter,
                                    onUnhideFlag = onUnhideFlag,
                                    onOpenSavedMessages = onOpenSavedMessages,
                                    onOpenRelaysTab = { selectedTab = 3 },
                                    onCopyNpub = {
                                        val npub = onExportNpub() ?: selfPubkey
                                        clipboard.setText(AnnotatedString(npub))
                                        scope.launch { snackbarHostState.showSnackbar("Copied npub to clipboard") }
                                    },
                                    onExportNsec = onExportNsec,
                                    onCopyNsec = { nsec ->
                                        clipboard.setText(AnnotatedString(nsec))
                                        scope.launch { snackbarHostState.showSnackbar("Copied nsec to clipboard") }
                                    },
                                    onUpdateProfile = { name, about, tags, username ->
                                        onUpdateProfile(name, about, tags, username)
                                        scope.launch { snackbarHostState.showSnackbar("Profile saved & published to relays") }
                                    },
                                    onUpdateAvatar = { cfg ->
                                        onUpdateAvatar(cfg)
                                        scope.launch { snackbarHostState.showSnackbar("Funny avatar saved & published!") }
                                    },
                                    onCreateBot = onCreateBot,
                                    onEditBot = onEditBot,
                                    onLikeBot = onLikeBot,
                                    onDeleteBot = onDeleteBot,
                                    onUpdateBotHighScore = onUpdateBotHighScore,
                                    onReportTarget = { key, type, name, pubOrId, reason, alsoHide ->
                                        onReportTarget(key, type, name, pubOrId, reason, alsoHide)
                                        scope.launch { snackbarHostState.showSnackbar("Reported \"$name\" (NIP-56)") }
                                    },
                                    onSetPasscode = { pin ->
                                        onSetPasscode(pin)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(if (pin != null) "Passcode Lock enabled" else "Passcode Lock turned off")
                                        }
                                    },
                                    onLogout = onLogout,
                                    onForgetEverythingAndVanish = onForgetEverythingAndVanish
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
                        onSelect = {
                            selectedTab = it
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

    if (showNewMessageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNewMessageSheet = false },
            containerColor = tg.cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp)
            ) {
                Text(
                    text = "New Message",
                    style = MaterialTheme.typography.titleLarge,
                    color = tg.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                SheetActionRow(
                    icon = Icons.Filled.PersonAdd,
                    iconBg = TgBlue,
                    title = "New Encrypted Chat",
                    subtitle = "Find by @username, npub, NIP-05, or group ID",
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
                    subtitle = "Create a NIP-29 group on ${groupRelay.removePrefix("wss://")}",
                    onClick = {
                        showNewMessageSheet = false
                        createGroupIsChannel = false
                        showCreateGroupDialog = true
                    }
                )
                SheetActionRow(
                    icon = Icons.Filled.Campaign,
                    iconBg = Color(0xFF8E44AD),
                    title = "New Broadcast Channel",
                    subtitle = "Publish announcements to subscribers",
                    onClick = {
                        showNewMessageSheet = false
                        createGroupIsChannel = true
                        showCreateGroupDialog = true
                    }
                )
                SheetActionRow(
                    icon = Icons.Filled.Search,
                    iconBg = Color(0xFF0288D1),
                    title = "Discover Public Groups & Channels",
                    subtitle = "Browse global directory with lazy loading",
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
                    subtitle = "Keep private notes & encrypted files",
                    onClick = {
                        showNewMessageSheet = false
                        onOpenSavedMessages()
                    }
                )
                SheetActionRow(
                    icon = Icons.Filled.SmartToy,
                    iconBg = Color(0xFF00897B),
                    title = "Bots, Games & Mini-Apps",
                    subtitle = "Build custom bots or launch arcade games",
                    onClick = {
                        showNewMessageSheet = false
                        showBotStudio = true
                    }
                )
                if (contacts.isNotEmpty()) {
                    HorizontalDivider(color = tg.divider, modifier = Modifier.padding(vertical = 8.dp))
                    Text(
                        text = "CONTACTS (TAP LOCK FOR SECRET CHAT)",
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
                                Icon(Icons.Filled.Lock, contentDescription = "Start Secret Chat", tint = TgOnlineGreen)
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
    searchActive: Boolean,
    searchQuery: String,
    connectedRelays: Int,
    relayStatuses: List<RelayStatus>,
    onBackArchived: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onOpenRelays: () -> Unit,
    onOpenResolve: () -> Unit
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
                        Icon(Icons.Filled.Close, contentDescription = "Close search", tint = tg.textPrimary)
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
                                    text = if (selectedTab == 1) {
                                        "Search pins, geohashes, or #tags…"
                                    } else {
                                        "Search users, groups, channels, #tags…"
                                    },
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
                            Icon(Icons.Filled.Close, contentDescription = "Close archive", tint = tg.textPrimary)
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
                                selectedTab == 0 && connectedRelays == 0 -> "Connecting…"
                                selectedTab == 0 -> stringResource(R.string.app_name)
                                selectedTab == 1 -> "World Map"
                                selectedTab == 2 -> stringResource(R.string.nav_contacts)
                                selectedTab == 3 -> stringResource(R.string.nav_relays)
                                else -> stringResource(R.string.nav_settings)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tg.textPrimary
                        )
                    }
                    RelayStatusBadge(statuses = relayStatuses, onClick = onOpenRelays)
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = {
                            if (selectedTab in listOf(0, 1, 2)) onToggleSearch() else onOpenResolve()
                        },
                        modifier = Modifier.testTag("top_resolve_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search",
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
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tg = LocalTelegramColors.current
    Surface(
        color = tg.glassNavBg,
        shape = RoundedCornerShape(32.dp),
        shadowElevation = 10.dp,
        modifier = modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .border(1.dp, tg.glassNavBorder, RoundedCornerShape(32.dp))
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
                val pillBg = if (selected) tg.accent.copy(alpha = 0.14f) else Color.Transparent
                val itemTint = if (selected) tg.accent else tg.textSecondary
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(pillBg)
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
                                modifier = Modifier.size(22.dp)
                            )
                            if (index == 0 && unreadChats > 0) {
                                Surface(
                                    color = TgBlue,
                                    shape = CircleShape,
                                    modifier = Modifier.align(Alignment.TopEnd)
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
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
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
    dialogs: List<DialogItem>,
    messageRequests: List<DialogItem>,
    blockedSpamDialogs: List<DialogItem>,
    blockedSpamCount: Int,
    quarantinedMessages: List<MessageEntity>,
    collectiveSnapshot: CollectiveSnapshot,
    hideReportedContent: Boolean,
    stories: List<StoryEntity>,
    profilesByPubkey: Map<String, ProfileEntity>,
    selectedFolder: ChatFolder,
    showArchivedView: Boolean,
    searchQuery: String,
    resolveBusy: Boolean,
    onSelectFolder: (ChatFolder) -> Unit,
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
    var actionTarget by remember { mutableStateOf<DialogItem?>(null) }
    var pendingDelete by remember { mutableStateOf<DialogItem?>(null) }
    var showRequestsSheet by remember { mutableStateOf(false) }
    var showCollectiveSafety by remember { mutableStateOf(false) }
    var storyReportRequest by remember { mutableStateOf<ReportRequest?>(null) }

    val archivedDialogs = remember(dialogs) { dialogs.filter { it.isArchived } }
    val activeDialogs = remember(dialogs) { dialogs.filter { !it.isArchived } }
    val unreadCountTotal = remember(activeDialogs) { activeDialogs.count { it.unreadCount > 0 } }

    val folderDialogs = remember(activeDialogs, archivedDialogs, selectedFolder, showArchivedView, searchQuery) {
        val base = if (showArchivedView) {
            archivedDialogs
        } else {
            when (selectedFolder) {
                ChatFolder.ALL -> activeDialogs
                ChatFolder.UNREAD -> activeDialogs.filter { it.unreadCount > 0 }
                ChatFolder.PERSONAL -> activeDialogs.filter { !it.isGroup }
                ChatFolder.GROUPS -> activeDialogs.filter { it.isGroup && !it.isChannel }
                ChatFolder.CHANNELS -> activeDialogs.filter { it.isChannel }
            }
        }
        if (searchQuery.isBlank()) base
        else base.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.lastText.contains(searchQuery, ignoreCase = true) ||
                it.subtitle.contains(searchQuery, ignoreCase = true)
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
        // Telegram Horizontal Folder Tabs
        if (!showArchivedView) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ChatFolder.entries.forEach { folder ->
                    val isSelected = selectedFolder == folder
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectFolder(folder) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(folder.labelRes),
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 14.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) tg.accent else tg.textSecondary
                            )
                            if (folder == ChatFolder.UNREAD && unreadCountTotal > 0) {
                                Surface(
                                    color = if (isSelected) tg.accent else tg.unreadBadgeMuted,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = unreadCountTotal.toString(),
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
                        text = if (resolveBusy) "Resolving…" else "Open Nostr target: ${searchQuery.trim()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = tg.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        val hasCollectiveQuarantine = remember(collectiveSnapshot) {
            collectiveSnapshot.rankedTargets.any { it.verdict == CollectiveVerdict.COLLECTIVE_QUARANTINE }
        }
        val hasShieldItems = messageRequests.isNotEmpty() ||
            blockedSpamDialogs.isNotEmpty() ||
            blockedSpamCount > 0 ||
            quarantinedMessages.isNotEmpty() ||
            hasCollectiveQuarantine
        if (!showArchivedView && hasShieldItems && selectedFolder == ChatFolder.ALL && searchQuery.isBlank()) {
            val onlyCollectiveOrQuarantine = messageRequests.isEmpty() && blockedSpamDialogs.isEmpty() && blockedSpamCount == 0
            Surface(
                onClick = {
                    if (onlyCollectiveOrQuarantine) showCollectiveSafety = true else showRequestsSheet = true
                },
                color = tg.cardBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("spam_requests_banner")
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(TgOnlineGreen.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = "Anti-Spam Shield",
                                tint = TgOnlineGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            val titleText = buildString {
                                if (messageRequests.isNotEmpty()) {
                                    append("${messageRequests.size} Message Request")
                                    if (messageRequests.size > 1) append("s")
                                }
                                if (blockedSpamCount > 0) {
                                    if (isNotEmpty()) append(" • ")
                                    append("$blockedSpamCount Spam Blocked")
                                }
                                if (quarantinedMessages.isNotEmpty()) {
                                    if (isNotEmpty()) append(" • ")
                                    append("${quarantinedMessages.size} Quarantined")
                                }
                                if (isEmpty() && hasCollectiveQuarantine) {
                                    val qCount = collectiveSnapshot.rankedTargets.count { it.verdict == CollectiveVerdict.COLLECTIVE_QUARANTINE }
                                    append("$qCount Collective Quarantine Alert(s)")
                                }
                            }
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tg.textPrimary
                            )
                            Text(
                                text = "Collective Shield • Inspect quarantined spam, restore false positives & audit reporters",
                                style = MaterialTheme.typography.bodySmall,
                                color = tg.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            color = TgBlue.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Inspect",
                                color = TgBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = tg.divider, thickness = 0.7.dp)
                }
            }
        }

        if (folderDialogs.isEmpty() && (showArchivedView || archivedDialogs.isEmpty())) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp, vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = tg.accent.copy(alpha = 0.14f),
                        shape = CircleShape,
                        modifier = Modifier.size(76.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = null,
                                tint = tg.accent,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.chats_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tg.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.chats_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tg.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onStartNewChat,
                            colors = ButtonDefaults.buttonColors(containerColor = TgBlue, contentColor = Color.White)
                        ) {
                            Text(stringResource(R.string.new_chat))
                        }
                        OutlinedButton(onClick = onOpenSavedMessages) {
                            Text("Saved")
                        }
                        OutlinedButton(onClick = onCreateGroup) {
                            Text("Group")
                        }
                    }
                    OutlinedButton(onClick = onDiscoverPublicGroups) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Browse public groups & channels")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 112.dp)
            ) {
                if (!showArchivedView && archivedDialogs.isNotEmpty() && selectedFolder == ChatFolder.ALL && searchQuery.isBlank()) {
                    item(key = "archived_banner") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenArchivedView)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(tg.unreadBadgeMuted.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Archive, contentDescription = null, tint = Color.White)
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.archived_chats),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tg.textPrimary
                                )
                                Text(
                                    text = archivedDialogs.joinToString(", ") { it.title },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tg.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                color = tg.unreadBadgeMuted,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = archivedDialogs.size.toString(),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 84.dp))
                    }
                }

                items(folderDialogs, key = { it.dialogKey }) { item ->
                    val rowBg = if (item.isPinned) tg.pinnedBg else tg.windowBg
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .combinedClickable(
                                onClick = { onOpenDialog(item.dialogKey) },
                                onLongClick = { actionTarget = item }
                            )
                            .testTag("dialog_row_${item.dialogKey}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NostrAvatar(
                                title = item.title,
                                imageUrl = item.avatarUrl,
                                isGroup = item.isGroup,
                                isChannel = item.isChannel,
                                seed = item.pubkeyOrGroupId,
                                avatarJson = item.avatarJson,
                                size = 54.dp,
                                isSavedMessages = item.isSavedMessages,
                                allowExternalPhoto = item.isTrusted
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (item.isSecretChat) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = "Secret Chat",
                                            tint = TgOnlineGreen,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (item.isSecretChat) TgOnlineGreen else tg.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (item.isMuted) {
                                        Spacer(Modifier.width(5.dp))
                                        Icon(
                                            imageVector = Icons.Filled.NotificationsOff,
                                            contentDescription = "Muted",
                                            tint = tg.textSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    if (item.lastOutgoing && item.lastDateSec > 0L) {
                                        Icon(
                                            imageVector = Icons.Filled.DoneAll,
                                            contentDescription = "Sent",
                                            tint = tg.checkmarkTint,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    if (item.lastDateSec > 0L) {
                                        Text(
                                            text = formatTelegramListTime(item.lastDateSec),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.unreadCount > 0 && !item.isMuted) tg.accent else tg.textSecondary
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val previewText = remember(item.draftText, item.hasMedia, item.lastText, item.lastOutgoing) {
                                        buildAnnotatedString {
                                            if (item.draftText.isNotBlank()) {
                                                withStyle(SpanStyle(color = TgRoseError, fontWeight = FontWeight.Medium)) {
                                                    append("Draft: ")
                                                }
                                                append(item.draftText)
                                            } else {
                                                if (item.lastOutgoing) {
                                                    withStyle(SpanStyle(color = tg.textPrimary.copy(alpha = 0.78f))) {
                                                        append("You: ")
                                                    }
                                                }
                                                val msgBody = when {
                                                    item.hasMedia && item.lastText.isBlank() -> "Photo / Attachment"
                                                    item.hasMedia -> "Attachment: ${item.lastText}"
                                                    else -> item.lastText
                                                }
                                                append(msgBody)
                                            }
                                        }
                                    }
                                    Text(
                                        text = previewText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tg.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (item.unreadCount > 0) {
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            color = if (item.isMuted) tg.unreadBadgeMuted else tg.unreadBadgeActive,
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = item.unreadCount.toString(),
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else if (item.isPinned) {
                                        Spacer(Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Filled.PushPin,
                                            contentDescription = "Pinned",
                                            tint = tg.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(
                            color = tg.divider,
                            thickness = 0.7.dp,
                            modifier = Modifier.padding(start = 80.dp)
                        )
                    }
                }
            }
        }
    }

    actionTarget?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { actionTarget = null },
            containerColor = tg.cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = tg.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                SheetActionRow(
                    icon = Icons.Filled.PushPin,
                    iconBg = TgBlue,
                    title = if (item.isPinned) "Unpin from top" else "Pin to top",
                    subtitle = "Keep conversation pinned in folder",
                    onClick = {
                        onTogglePin(item.dialogKey)
                        actionTarget = null
                    }
                )
                SheetActionRow(
                    icon = if (item.isMuted) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                    iconBg = Color(0xFFF59E0B),
                    title = if (item.isMuted) "Unmute notifications" else "Mute notifications",
                    subtitle = "Control unread badge highlight",
                    onClick = {
                        onToggleMute(item.dialogKey)
                        actionTarget = null
                    }
                )
                if (item.unreadCount > 0) {
                    SheetActionRow(
                        icon = Icons.Filled.MarkChatRead,
                        iconBg = Color(0xFF28B463),
                        title = "Mark as read",
                        subtitle = "Clear unread counter",
                        onClick = {
                            onMarkRead(item.dialogKey)
                            actionTarget = null
                        }
                    )
                }
                SheetActionRow(
                    icon = if (item.isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                    iconBg = Color(0xFF5C6BC0),
                    title = if (item.isArchived) "Unarchive chat" else "Archive chat",
                    subtitle = if (item.isArchived) "Move back to main chat list" else "Hide from main chat list",
                    onClick = {
                        onToggleArchive(item.dialogKey)
                        actionTarget = null
                    }
                )
                if (!item.isGroup && !item.isSavedMessages) {
                    SheetActionRow(
                        icon = Icons.Filled.Block,
                        iconBg = Color(0xFFD81B60),
                        title = "Block & Report Spam (NIP-56)",
                        subtitle = "Delete chat & permanently block this sender",
                        onClick = {
                            onBlockSpammer(item.pubkeyOrGroupId, item.title, item.dialogKey)
                            actionTarget = null
                        }
                    )
                }
                SheetActionRow(
                    icon = Icons.Filled.Delete,
                    iconBg = TgRoseError,
                    title = "Delete chat",
                    subtitle = "Remove local history",
                    onClick = {
                        pendingDelete = item
                        actionTarget = null
                    }
                )
            }
        }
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
                            text = "Stranger Requests & Spam Shield",
                            style = MaterialTheme.typography.titleLarge,
                            color = tg.textPrimary
                        )
                        Text(
                            text = "Non-contacts & scam lures stay out of your Chats inbox",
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
                                text = if (blockedSpamDialogs.isNotEmpty()) "Purge Spam" else "Clear All",
                                color = TgRoseError,
                                fontSize = 12.sp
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
                        text = "$blockedSpamCount scam message(s) were automatically blocked before reaching your inbox.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tg.textSecondary,
                        modifier = Modifier.padding(20.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        if (messageRequests.isNotEmpty()) {
                            item {
                                Text(
                                    text = "UNKNOWN MESSAGE REQUESTS (${messageRequests.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tg.accent,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                )
                            }
                            items(messageRequests, key = { "req_${it.dialogKey}" }) { req ->
                                ShieldDialogRow(
                                    item = req,
                                    badgeText = "Unknown Sender",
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
                                    text = "QUARANTINED SCAM & SPAM (${blockedSpamDialogs.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TgRoseError,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                )
                            }
                            items(blockedSpamDialogs, key = { "spam_${it.dialogKey}" }) { spam ->
                                ShieldDialogRow(
                                    item = spam,
                                    badgeText = spam.spamReason.ifBlank { "Suspected Scam" },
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
            title = { Text("Delete chat?") },
            text = { Text("Remove local message history for ${item.title}?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteDialog(item.dialogKey)
                        pendingDelete = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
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
                    text = item.lastText.ifBlank { if (item.hasMedia) "Attachment" else "" },
                    style = MaterialTheme.typography.bodySmall,
                    color = tg.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onAccept) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Accept chat",
                    tint = TgOnlineGreen
                )
            }
            IconButton(onClick = onBlock) {
                Icon(
                    imageVector = Icons.Filled.Block,
                    contentDescription = "Block & report spam",
                    tint = TgRoseError
                )
            }
        }
        HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 74.dp))
    }
}

private fun formatTelegramListTime(epochSec: Long): String {
    val msgCal = Calendar.getInstance().apply { timeInMillis = epochSec * 1000L }
    val nowCal = Calendar.getInstance()
    val sameDay = msgCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
        msgCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)
    val pattern = if (sameDay) "HH:mm" else "MMM d"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(epochSec * 1000L))
}
