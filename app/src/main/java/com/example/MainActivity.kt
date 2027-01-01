package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSavedStateRegistryOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.nostr.Bech32
import com.example.ui.MariagramViewModel
import com.example.ui.components.NsecBackupVaultDialog
import com.example.ui.components.TelegramChatWallpaper
import com.example.ui.screens.AudioCallOverlay
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MainTabsScreen
import com.example.ui.screens.PasscodeLockScreen
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.LocaleHelper
import com.example.ui.theme.MariagramTheme
import com.example.ui.theme.rememberLocalizedContextAndConfig

class MainActivity : ComponentActivity() {
    private var appViewModel: MariagramViewModel? = null
    private var pendingNotificationDialogKey: String? = null

    override fun attachBaseContext(newBase: Context) {
        val savedLang = LocaleHelper.getSavedLanguage(newBase)
        super.attachBaseContext(LocaleHelper.wrapContext(newBase, savedLang))
    }

    override fun onResume() {
        super.onResume()
        appViewModel?.onAppResumed()
    }

    override fun onPause() {
        appViewModel?.onAppPaused()
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val key = intent.getStringExtra(com.example.notify.MariagramNotificationManager.EXTRA_DIALOG_KEY)
        if (!key.isNullOrBlank()) {
            val vm = appViewModel
            if (vm != null && vm.selfPubkey.value != null) {
                vm.openDialog(key)
            } else {
                pendingNotificationDialogKey = key
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingNotificationDialogKey = intent?.getStringExtra(
            com.example.notify.MariagramNotificationManager.EXTRA_DIALOG_KEY
        )
        enableEdgeToEdge()
        setContent {
            val vm: MariagramViewModel = viewModel()
            appViewModel = vm
            val initialized by vm.initialized.collectAsStateWithLifecycle()
            val selfPubkey by vm.selfPubkey.collectAsStateWithLifecycle()
            val activeDialogKey by vm.activeDialogKey.collectAsStateWithLifecycle()
            val activeDialogState by vm.activeDialogState.collectAsStateWithLifecycle()
            val loginBusy by vm.loginBusy.collectAsStateWithLifecycle()
            val loginError by vm.loginError.collectAsStateWithLifecycle()
            val darkTheme by vm.darkTheme.collectAsStateWithLifecycle()
            val passcode by vm.passcode.collectAsStateWithLifecycle()
            val unlocked by vm.unlocked.collectAsStateWithLifecycle()
            val appLanguage by vm.appLanguage.collectAsStateWithLifecycle()
            val usernameAvailability by vm.usernameAvailability.collectAsStateWithLifecycle()
            val nsecBackedUp by vm.nsecBackedUp.collectAsStateWithLifecycle()
            val needsNsecBackupPrompt by vm.needsNsecBackupPrompt.collectAsStateWithLifecycle()
            val selfProfile by vm.selfProfile.collectAsStateWithLifecycle()

            val shouldSecureScreen = activeDialogKey != null &&
                (activeDialogState?.isSecretChat == true || activeDialogState?.screenshotProtected == true)

            val notifPermLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { _ -> }

            LaunchedEffect(selfPubkey, initialized) {
                if (!initialized || selfPubkey == null) return@LaunchedEffect
                pendingNotificationDialogKey?.takeIf { it.isNotBlank() }?.let { targetKey ->
                    pendingNotificationDialogKey = null
                    vm.openDialog(targetKey)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !com.example.notify.MariagramNotificationManager.hasNotificationPermission(this@MainActivity) &&
                    !com.example.notify.MariagramNotificationManager.hasAskedNotificationPermission(this@MainActivity)
                ) {
                    com.example.notify.MariagramNotificationManager.markAskedNotificationPermission(this@MainActivity)
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            LaunchedEffect(shouldSecureScreen) {
                if (shouldSecureScreen) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val (locCtx, locCfg, layoutDir) = rememberLocalizedContextAndConfig(appLanguage)

            CompositionLocalProvider(
                LocalContext provides locCtx,
                LocalConfiguration provides locCfg,
                LocalLayoutDirection provides layoutDir,
                LocalLifecycleOwner provides this@MainActivity,
                LocalSavedStateRegistryOwner provides this@MainActivity,
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity
            ) {
                MariagramTheme(darkTheme = darkTheme, appLanguage = appLanguage) {
                    val tg = LocalTelegramColors.current
                    Surface(modifier = Modifier.fillMaxSize(), color = tg.windowBg) {
                        when {
                            !initialized -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = tg.accent)
                                }
                            }
                            selfPubkey == null -> {
                                LoginScreen(
                                    busy = loginBusy,
                                    error = loginError,
                                    darkTheme = darkTheme,
                                    usernameAvailability = usernameAvailability,
                                    onCheckUsername = vm::checkUsernameAvailability,
                                    onToggleTheme = vm::toggleTheme,
                                    onLogin = vm::login
                                )
                            }
                            passcode != null && !unlocked -> {
                                PasscodeLockScreen(
                                    onVerifyPin = vm::unlockWithPasscode,
                                    onLogout = vm::logout
                                )
                            }
                            else -> {
                                val currentSelfPubkey = selfPubkey ?: return@Surface
                                val activeCall by vm.activeCall.collectAsStateWithLifecycle()
                                val globalNowSec by vm.nowSec.collectAsStateWithLifecycle()
                                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                    val isSplitLayout = maxWidth >= 840.dp
                                    if (isSplitLayout) {
                                        Row(modifier = Modifier.fillMaxSize()) {
                                            Box(modifier = Modifier.width(390.dp).fillMaxHeight()) {
                                                MariagramMainTabsHost(vm = vm, selfPubkey = currentSelfPubkey)
                                            }
                                            VerticalDivider(color = tg.divider)
                                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                                val key = activeDialogKey
                                                if (key == null) {
                                                    TelegramChatWallpaper(modifier = Modifier.fillMaxSize()) {
                                                        Surface(
                                                            color = tg.datePillBg,
                                                            shape = RoundedCornerShape(999.dp),
                                                            modifier = Modifier.align(Alignment.Center)
                                                        ) {
                                                            Text(
                                                                text = androidx.compose.ui.res.stringResource(R.string.select_chat_placeholder),
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                color = tg.datePillText,
                                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    MariagramChatHost(
                                                        vm = vm,
                                                        dialogKey = key,
                                                        selfPubkey = currentSelfPubkey,
                                                        showBackButton = false
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        val key = activeDialogKey
                                        if (key == null) {
                                            MariagramMainTabsHost(vm = vm, selfPubkey = currentSelfPubkey)
                                        } else {
                                            MariagramChatHost(
                                                vm = vm,
                                                dialogKey = key,
                                                selfPubkey = currentSelfPubkey,
                                                showBackButton = true
                                            )
                                        }
                                    }

                                    if (needsNsecBackupPrompt) {
                                        val onboardingNsec = remember(currentSelfPubkey) { vm.exportNsec() }
                                        val onboardingNpub = remember(currentSelfPubkey) { Bech32.npub(currentSelfPubkey) ?: currentSelfPubkey }
                                        if (onboardingNsec != null) {
                                            NsecBackupVaultDialog(
                                                nsec = onboardingNsec,
                                                npub = onboardingNpub,
                                                username = selfProfile?.username,
                                                displayName = selfProfile?.name,
                                                isOnboarding = true,
                                                initiallyBackedUp = nsecBackedUp,
                                                onBackupCompleted = vm::markNsecBackedUp,
                                                onDismiss = vm::dismissNewAccountBackupPrompt
                                            )
                                        }
                                    }

                                    val localVideoTrack by vm.localVideoTrack.collectAsStateWithLifecycle()
                                    val remoteVideoTrack by vm.remoteVideoTrack.collectAsStateWithLifecycle()
                                    val allCallProfiles by vm.allProfiles.collectAsStateWithLifecycle()
                                    val callLanguage by vm.appLanguage.collectAsStateWithLifecycle()
                                    AudioCallOverlay(
                                        callState = activeCall,
                                        nowSec = globalNowSec,
                                        onAccept = vm::acceptIncomingCall,
                                        onDecline = vm::declineIncomingCall,
                                        onHangup = vm::hangupCall,
                                        onToggleMute = vm::toggleCallMute,
                                        onToggleSpeaker = vm::toggleCallSpeaker,
                                        appLanguage = callLanguage,
                                        eglBaseContext = vm.callEglBaseContext,
                                        localVideoTrack = localVideoTrack,
                                        remoteVideoTrack = remoteVideoTrack,
                                        inviteableContacts = allCallProfiles.filter { it.isContact && it.pubkey != currentSelfPubkey },
                                        onToggleCamera = vm::toggleCallCamera,
                                        onSwitchCamera = vm::switchCallCamera,
                                        onToggleHandRaise = vm::toggleCallHandRaise,
                                        onToggleLayoutMode = vm::toggleCallLayoutMode,
                                        onSendReaction = vm::sendCallReaction,
                                        onInviteParticipant = vm::inviteToConference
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

@Composable
private fun MariagramMainTabsHost(
    vm: MariagramViewModel,
    selfPubkey: String
) {
    val context = LocalContext.current
    val selfProfile by vm.selfProfile.collectAsStateWithLifecycle()
    val dialogs by vm.dialogs.collectAsStateWithLifecycle()
    val messageRequests by vm.messageRequests.collectAsStateWithLifecycle()
    val blockedSpamDialogs by vm.blockedSpamDialogs.collectAsStateWithLifecycle()
    val blockedSpamCount by vm.blockedSpamCount.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val allProfiles by vm.allProfiles.collectAsStateWithLifecycle()
    val allGroups by vm.allGroups.collectAsStateWithLifecycle()
    val moderationFlags by vm.moderationFlags.collectAsStateWithLifecycle()
    val hideReportedContent by vm.hideReportedContent.collectAsStateWithLifecycle()
    val dmSpamShield by vm.dmSpamShield.collectAsStateWithLifecycle()
    val strictMariagramOnly by vm.strictMariagramOnly.collectAsStateWithLifecycle()
    val directoryLoading by vm.directoryLoading.collectAsStateWithLifecycle()
    val directoryHasMore by vm.directoryHasMore.collectAsStateWithLifecycle()
    val stories by vm.stories.collectAsStateWithLifecycle()
    val mapPins by vm.mapPins.collectAsStateWithLifecycle()
    val publicPosts by vm.publicPosts.collectAsStateWithLifecycle()
    val bots by vm.bots.collectAsStateWithLifecycle()
    val userLocation by vm.userLocation.collectAsStateWithLifecycle()
    val pendingMapFocus by vm.pendingMapFocus.collectAsStateWithLifecycle()
    val relayStatuses by vm.relayStatuses.collectAsStateWithLifecycle()
    val relays by vm.relays.collectAsStateWithLifecycle()
    val blossomServer by vm.blossomServer.collectAsStateWithLifecycle()
    val groupRelay by vm.groupRelay.collectAsStateWithLifecycle()
    val darkTheme by vm.darkTheme.collectAsStateWithLifecycle()
    val passcode by vm.passcode.collectAsStateWithLifecycle()
    val appLanguage by vm.appLanguage.collectAsStateWithLifecycle()
    val chatFolders by vm.chatFolders.collectAsStateWithLifecycle()
    val safeVisualMode by vm.safeVisualMode.collectAsStateWithLifecycle()
    val mapEvents by vm.mapEvents.collectAsStateWithLifecycle()
    val relayFailoverStatus by vm.relayFailoverStatus.collectAsStateWithLifecycle()
    val turnConfig by vm.turnConfig.collectAsStateWithLifecycle()
    val turnProbeStatus by vm.turnProbeStatus.collectAsStateWithLifecycle()
    val quarantinedMessages by vm.quarantinedMessages.collectAsStateWithLifecycle()
    val collectiveSnapshot by vm.collectiveSnapshot.collectAsStateWithLifecycle()
    val nsecBackedUp by vm.nsecBackedUp.collectAsStateWithLifecycle()
    val usernameAvailability by vm.usernameAvailability.collectAsStateWithLifecycle()
    val groupUsernameAvailability by vm.groupUsernameAvailability.collectAsStateWithLifecycle()
    val resolveBusy by vm.resolveBusy.collectAsStateWithLifecycle()
    val resolveError by vm.resolveError.collectAsStateWithLifecycle()
    val meshRelayEnabled by vm.meshRelayEnabled.collectAsStateWithLifecycle()
    val coverBridgeEnabled by vm.coverBridgeEnabled.collectAsStateWithLifecycle()
    val bleMeshEnabled by vm.bleMeshEnabled.collectAsStateWithLifecycle()
    val transportConfig by vm.transportConfig.collectAsStateWithLifecycle()
    val meshServerStats by vm.meshServerStats.collectAsStateWithLifecycle()
    val discoveredMeshPeers by vm.discoveredMeshPeers.collectAsStateWithLifecycle()
    val bleMeshStatus by vm.bleMeshStatus.collectAsStateWithLifecycle()
    val bleSyncCount by vm.bleSyncCount.collectAsStateWithLifecycle()
    val meshCapsuleCount by vm.meshCapsuleCount.collectAsStateWithLifecycle()
    val pendingUpstreamCapsuleCount by vm.pendingUpstreamCapsuleCount.collectAsStateWithLifecycle()
    val savedAccounts by vm.savedAccounts.collectAsStateWithLifecycle()
    val accountBusy by vm.loginBusy.collectAsStateWithLifecycle()

    MainTabsScreen(
        selfPubkey = selfPubkey,
        selfProfile = selfProfile,
        savedAccounts = savedAccounts,
        accountBusy = accountBusy,
        onSwitchAccount = vm::switchAccount,
        onCreateOrImportAccount = vm::createOrImportAccount,
        onRemoveSavedAccount = vm::removeSavedAccount,
        dialogs = dialogs,
        messageRequests = messageRequests,
        blockedSpamDialogs = blockedSpamDialogs,
        blockedSpamCount = blockedSpamCount,
        contacts = contacts,
        allProfiles = allProfiles,
        allGroups = allGroups,
        moderationFlags = moderationFlags,
        hideReportedContent = hideReportedContent,
        dmSpamShield = dmSpamShield,
        strictMariagramOnly = strictMariagramOnly,
        directoryLoading = directoryLoading,
        directoryHasMore = directoryHasMore,
        stories = stories,
        mapPins = mapPins,
        publicPosts = publicPosts,
        bots = bots,
        userLocation = userLocation,
        pendingMapFocus = pendingMapFocus,
        relayStatuses = relayStatuses,
        relays = relays,
        blossomServer = blossomServer,
        groupRelay = groupRelay,
        darkTheme = darkTheme,
        hasPasscode = passcode != null,
        appLanguage = appLanguage,
        chatFolders = chatFolders,
        onSaveChatFolders = vm::saveChatFolders,
        safeVisualMode = safeVisualMode,
        onSetSafeVisualMode = vm::setSafeVisualMode,
        mapEvents = mapEvents,
        onCreateMapEvent = vm::createMapEvent,
        onToggleMapEventRsvp = vm::toggleMapEventRsvp,
        relayFailoverStatus = relayFailoverStatus,
        onToggleAutoFailover = vm::setAutoRelayFailover,
        onHealRelaysNow = vm::triggerRelayHealNow,
        turnConfig = turnConfig,
        turnProbeStatus = turnProbeStatus,
        onSaveTurnConfig = vm::setTurnConfig,
        onTestTurnServers = vm::testTurnServersNow,
        quarantinedMessages = quarantinedMessages,
        collectiveSnapshot = collectiveSnapshot,
        nsecBackedUp = nsecBackedUp,
        usernameAvailability = usernameAvailability,
        groupUsernameAvailability = groupUsernameAvailability,
        resolveBusy = resolveBusy,
        resolveError = resolveError,
        onOpenDialog = vm::openDialog,
        onAcceptMessageRequest = vm::acceptMessageRequestAndOpen,
        onBlockSpammer = vm::blockAndReportSpammer,
        onPurgeAllSpam = vm::purgeAllSpamDialogs,
        onJoinPublicGroup = vm::joinPublicGroupAndOpen,
        onOpenSavedMessages = vm::openSavedMessages,
        onStartSecretChat = vm::startSecretChatAndOpen,
        onDeleteDialog = vm::deleteDialog,
        onTogglePin = vm::togglePin,
        onToggleArchive = vm::toggleArchive,
        onToggleMute = vm::toggleMute,
        onMarkRead = vm::markDialogRead,
        onResolveAndOpen = vm::resolveAndOpen,
        onClearResolveError = vm::clearResolveError,
        onCreateGroup = vm::createGroupAndOpen,
        onToggleContact = vm::toggleContact,
        onAddRelay = vm::addRelay,
        onRemoveRelay = vm::removeRelay,
        onUpdateBlossomServer = vm::updateBlossomServer,
        onUpdateGroupRelay = vm::updateGroupRelay,
        onUpdateProfile = vm::updateProfile,
        onCheckUsername = vm::checkUsernameAvailability,
        onClearUsernameCheck = vm::clearUsernameAvailability,
        onCheckGroupUsername = { handle -> vm.checkGroupUsernameAvailability(handle) },
        onClearGroupUsernameCheck = vm::clearGroupUsernameAvailability,
        onRefreshDirectory = vm::refreshPublicDirectory,
        onLoadMoreDirectory = vm::loadMorePublicDirectory,
        onMarkNsecBackedUp = vm::markNsecBackedUp,
        onUpdateAvatar = vm::updateAvatar,
        onCreateBot = vm::createBotOrApp,
        onEditBot = vm::editBotOrApp,
        onCreateBotFlow = vm::createBotFlow,
        onEditBotFlow = vm::editBotFlow,
        onDuplicateBot = vm::duplicateBot,
        onLikeBot = vm::toggleBotLike,
        onDeleteBot = vm::deleteBotOrApp,
        onUpdateBotHighScore = vm::updateBotHighScore,
        onSetPasscode = vm::setPasscode,
        onPublishStory = vm::publishStory,
        onMarkStoryViewed = vm::markStoryViewed,
        onEditStory = vm::editStory,
        onDeleteStory = vm::deleteStory,
        onLikeStory = vm::toggleStoryLike,
        onToggleProfileLike = vm::toggleProfileLike,
        onToggleGroupLike = vm::toggleGroupLike,
        onClearOwnMapPin = vm::clearOwnMapPin,
        onDeleteGroup = vm::deleteGroupOrChannel,
        onSetAppLanguage = { lang ->
            val current = LocaleHelper.normalizeLanguage(appLanguage)
            val next = LocaleHelper.normalizeLanguage(lang)
            vm.setAppLanguage(next)
            if (next != current) {
                LocaleHelper.findActivity(context)?.recreate()
            }
        },
        onRestoreQuarantined = vm::restoreQuarantinedMessage,
        onDeleteQuarantined = vm::deleteQuarantinedMessage,
        onVoteReport = vm::castReportAuditVote,
        onVoteReporter = vm::castReporterAuditVote,
        onClearMapFocus = vm::clearMapFocus,
        onUpdateViewportLocation = vm::updateViewportLocation,
        onBroadcastLocation = vm::broadcastLocation,
        onOpenMapPin = vm::openMapPin,
        onHideSearchResult = vm::hideSearchResult,
        onUnhideFlag = vm::unhideOrClearFlag,
        onReportTarget = vm::reportTarget,
        onToggleHideReportedContent = vm::setHideReportedContent,
        onToggleDmSpamShield = vm::setDmSpamShield,
        onToggleStrictMariagramOnly = vm::setStrictMariagramOnly,
        onToggleTheme = vm::toggleTheme,
        onExportNsec = vm::exportNsec,
        onExportNpub = vm::exportNpub,
        onLogout = vm::logout,
        onForgetEverythingAndVanish = vm::forgetEverythingAndVanish,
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
        onToggleMeshRelay = vm::setMeshRelayEnabled,
        onToggleCoverBridge = vm::setCoverBridgeEnabled,
        onToggleBleMesh = vm::setBleMeshEnabled,
        onRefreshBlePermissions = vm::refreshBleMeshIfPermitted,
        onSaveTransportConfig = vm::setResilientTransportConfig,
        onAddManualMeshPeer = vm::addManualMeshPeer,
        onSyncMeshNow = vm::syncMeshNow
    )
}

@Composable
private fun MariagramChatHost(
    vm: MariagramViewModel,
    dialogKey: String,
    selfPubkey: String,
    showBackButton: Boolean
) {
    val selfProfile by vm.selfProfile.collectAsStateWithLifecycle()
    val peerProfile by vm.activePeerProfile.collectAsStateWithLifecycle()
    val group by vm.activeGroup.collectAsStateWithLifecycle()
    val groupMembers by vm.activeGroupMembers.collectAsStateWithLifecycle()
    val groupMemberEntities by vm.activeGroupMemberEntities.collectAsStateWithLifecycle()
    val dialogState by vm.activeDialogState.collectAsStateWithLifecycle()
    val dialogs by vm.dialogs.collectAsStateWithLifecycle()
    val allProfiles by vm.allProfiles.collectAsStateWithLifecycle()
    val bots by vm.bots.collectAsStateWithLifecycle()
    val messages by vm.activeMessages.collectAsStateWithLifecycle()
    val mediaMap by vm.mediaMap.collectAsStateWithLifecycle()
    val userLocation by vm.userLocation.collectAsStateWithLifecycle()
    val nowSec by vm.nowSec.collectAsStateWithLifecycle()
    val actionNotice by vm.actionNotice.collectAsStateWithLifecycle()
    val sendingMedia by vm.sendingMedia.collectAsStateWithLifecycle()
    val hideReportedContent by vm.hideReportedContent.collectAsStateWithLifecycle()
    val quarantinedMessages by vm.quarantinedMessages.collectAsStateWithLifecycle()
    val activeQuarantinedCount by vm.activeQuarantinedCount.collectAsStateWithLifecycle()
    val collectiveSnapshot by vm.collectiveSnapshot.collectAsStateWithLifecycle()
    val groupUsernameAvailability by vm.groupUsernameAvailability.collectAsStateWithLifecycle()

    val profilesByPubkey = remember(allProfiles) {
        allProfiles.associateBy { it.pubkey }
    }
    val isTrustedPeer = remember(dialogKey, selfPubkey, peerProfile, dialogs, dialogState) {
        val isGrp = com.example.data.NostrRepository.isGroupDialog(dialogKey)
        val peerPub = com.example.data.NostrRepository.extractDmPubkey(dialogKey)
        val dialogMatch = dialogs.firstOrNull { it.dialogKey == dialogKey }
        isGrp ||
            peerPub == selfPubkey ||
            peerProfile?.isContact == true ||
            dialogMatch?.isTrusted == true ||
            dialogState?.isSecretChat == true
    }

    ChatScreen(
        dialogKey = dialogKey,
        selfPubkey = selfPubkey,
        selfProfile = selfProfile,
        peerProfile = peerProfile,
        group = group,
        groupMembers = groupMembers,
        groupMemberEntities = groupMemberEntities,
        dialogState = dialogState,
        allDialogs = dialogs,
        allProfiles = profilesByPubkey,
        bots = bots,
        messages = messages,
        mediaMap = mediaMap,
        userLocation = userLocation,
        nowSec = nowSec,
        actionNotice = actionNotice,
        onClearActionNotice = vm::clearActionNotice,
        sendingMedia = sendingMedia,
        showBackButton = showBackButton,
        hideReportedDefault = hideReportedContent,
        isTrustedPeer = isTrustedPeer,
        groupUsernameAvailability = groupUsernameAvailability,
        onCheckGroupUsername = vm::checkGroupUsernameAvailability,
        onClearGroupUsernameCheck = vm::clearGroupUsernameAvailability,
        quarantinedMessages = quarantinedMessages,
        activeQuarantinedCount = activeQuarantinedCount,
        collectiveSnapshot = collectiveSnapshot,
        onRestoreQuarantined = vm::restoreQuarantinedMessage,
        onDeleteQuarantined = vm::deleteQuarantinedMessage,
        onVoteReport = vm::castReportAuditVote,
        onVoteReporter = vm::castReporterAuditVote,
        onBack = vm::closeDialog,
        onSendMessage = vm::sendMessage,
        onScheduleMessage = vm::scheduleTextMessage,
        onEditMessage = vm::editMessage,
        onPinMessage = vm::pinMessage,
        onUnpinMessage = vm::unpinMessage,
        onSetAutoDelete = vm::setAutoDeleteTimer,
        onToggleSecretMode = vm::toggleSecretMode,
        onSetScreenshotProtected = vm::setScreenshotProtection,
        onNukeChat = vm::nukeChatHistory,
        onUpdateGroupSettings = vm::updateGroupSettings,
        onUpdateMemberPermissionsAndRole = vm::updateMemberPermissionsAndRole,
        onInviteMember = vm::inviteMemberToGroup,
        onTransferOwnership = vm::transferGroupOwnership,
        onLeaveGroup = vm::leaveGroupOrChannel,
        onDeleteGroup = vm::deleteGroupOrChannel,
        onRemoveGroupMember = vm::removeGroupMember,
        onBanSpamMessage = vm::banAndDeleteSpamMessage,
        onSendVoiceFile = vm::sendVoiceFile,
        onSendPoll = vm::sendPoll,
        onVotePoll = vm::votePoll,
        onSendLocation = vm::sendLocationMessage,
        onOpenOnMap = vm::focusOnMap,
        onSendAvatarSticker = vm::sendAvatarSticker,
        onSendAnimatedSticker = vm::sendAnimatedSticker,
        onSendEmojiTwin = vm::sendEmojiTwin,
        onStartAudioCall = vm::startAudioCall,
        onStartVideoCall = vm::startVideoCall,
        onStartGroupConference = vm::startGroupConference,
        onSendMiniAppCard = vm::sendMiniAppCard,
        onCreateBot = vm::createBotOrApp,
        onEditBot = vm::editBotOrApp,
        onCreateBotFlow = vm::createBotFlow,
        onEditBotFlow = vm::editBotFlow,
        onDuplicateBot = vm::duplicateBot,
        onBotCardButtonTap = { card, btn, onLaunch ->
            vm.executeBotCardButton(dialogKey, card, btn, onLaunch)
        },
        onLikeBot = vm::toggleBotLike,
        onDeleteBot = vm::deleteBotOrApp,
        onUpdateBotHighScore = vm::updateBotHighScore,
        onSendAttachment = vm::sendUriAttachment,
        onDownloadMedia = vm::downloadMedia,
        onToggleReaction = vm::toggleReaction,
        onForwardMessage = vm::forwardMessage,
        onDeleteMessage = vm::deleteMessage,
        onToggleContact = vm::toggleContact,
        onToggleProfileLike = vm::toggleProfileLike,
        onToggleGroupLike = vm::toggleGroupLike,
        onToggleMute = vm::toggleMute,
        onSaveDraft = vm::saveDraft,
        onDeleteDialog = vm::deleteDialog,
        onReportTarget = vm::reportTarget
    )
}
