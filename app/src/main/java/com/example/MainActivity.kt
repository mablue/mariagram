package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MariagramViewModel
import com.example.ui.components.TelegramChatWallpaper
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MainTabsScreen
import com.example.ui.screens.PasscodeLockScreen
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.MariagramTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MariagramViewModel = viewModel()
            val initialized by vm.initialized.collectAsStateWithLifecycle()
            val selfPubkey by vm.selfPubkey.collectAsStateWithLifecycle()
            val selfProfile by vm.selfProfile.collectAsStateWithLifecycle()
            val dialogs by vm.dialogs.collectAsStateWithLifecycle()
            val contacts by vm.contacts.collectAsStateWithLifecycle()
            val allProfiles by vm.allProfiles.collectAsStateWithLifecycle()
            val allGroups by vm.allGroups.collectAsStateWithLifecycle()
            val moderationFlags by vm.moderationFlags.collectAsStateWithLifecycle()
            val hideReportedContent by vm.hideReportedContent.collectAsStateWithLifecycle()
            val dmSpamShield by vm.dmSpamShield.collectAsStateWithLifecycle()
            val messageRequests by vm.messageRequests.collectAsStateWithLifecycle()
            val blockedSpamDialogs by vm.blockedSpamDialogs.collectAsStateWithLifecycle()
            val blockedSpamCount by vm.blockedSpamCount.collectAsStateWithLifecycle()
            val stories by vm.stories.collectAsStateWithLifecycle()
            val mapPins by vm.mapPins.collectAsStateWithLifecycle()
            val bots by vm.bots.collectAsStateWithLifecycle()
            val userLocation by vm.userLocation.collectAsStateWithLifecycle()
            val pendingMapFocus by vm.pendingMapFocus.collectAsStateWithLifecycle()
            val relayStatuses by vm.relayStatuses.collectAsStateWithLifecycle()
            val relays by vm.relays.collectAsStateWithLifecycle()
            val blossomServer by vm.blossomServer.collectAsStateWithLifecycle()
            val groupRelay by vm.groupRelay.collectAsStateWithLifecycle()
            val activeDialogKey by vm.activeDialogKey.collectAsStateWithLifecycle()
            val activeDialogState by vm.activeDialogState.collectAsStateWithLifecycle()
            val activeMessages by vm.activeMessages.collectAsStateWithLifecycle()
            val activePeerProfile by vm.activePeerProfile.collectAsStateWithLifecycle()
            val activeGroup by vm.activeGroup.collectAsStateWithLifecycle()
            val activeGroupMembers by vm.activeGroupMembers.collectAsStateWithLifecycle()
            val activeGroupMemberEntities by vm.activeGroupMemberEntities.collectAsStateWithLifecycle()
            val mediaMap by vm.mediaMap.collectAsStateWithLifecycle()
            val nowSec by vm.nowSec.collectAsStateWithLifecycle()
            val actionNotice by vm.actionNotice.collectAsStateWithLifecycle()
            val loginBusy by vm.loginBusy.collectAsStateWithLifecycle()
            val loginError by vm.loginError.collectAsStateWithLifecycle()
            val resolveBusy by vm.resolveBusy.collectAsStateWithLifecycle()
            val resolveError by vm.resolveError.collectAsStateWithLifecycle()
            val sendingMedia by vm.sendingMedia.collectAsStateWithLifecycle()
            val darkTheme by vm.darkTheme.collectAsStateWithLifecycle()
            val passcode by vm.passcode.collectAsStateWithLifecycle()
            val unlocked by vm.unlocked.collectAsStateWithLifecycle()

            val shouldSecureScreen = activeDialogKey != null &&
                (activeDialogState?.isSecretChat == true || activeDialogState?.screenshotProtected == true)

            LaunchedEffect(shouldSecureScreen) {
                if (shouldSecureScreen) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val profilesByPubkey = remember(allProfiles) {
                allProfiles.associateBy { it.pubkey }
            }

            MariagramTheme(darkTheme = darkTheme) {
                val tg = LocalTelegramColors.current
                Surface(modifier = Modifier.fillMaxSize(), color = tg.windowBg) {
                    if (!initialized) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = tg.accent)
                        }
                    } else if (selfPubkey == null) {
                        LoginScreen(
                            busy = loginBusy,
                            error = loginError,
                            darkTheme = darkTheme,
                            onToggleTheme = vm::toggleTheme,
                            onLogin = vm::login
                        )
                    } else if (passcode != null && !unlocked) {
                        PasscodeLockScreen(
                            onVerifyPin = vm::unlockWithPasscode,
                            onLogout = vm::logout
                        )
                    } else {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val isSplitLayout = maxWidth >= 840.dp
                            if (isSplitLayout) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Box(modifier = Modifier.width(390.dp).fillMaxHeight()) {
                                        MainTabsScreen(
                                            selfPubkey = selfPubkey!!,
                                            selfProfile = selfProfile,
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
                                            stories = stories,
                                            mapPins = mapPins,
                                            bots = bots,
                                            userLocation = userLocation,
                                            pendingMapFocus = pendingMapFocus,
                                            relayStatuses = relayStatuses,
                                            relays = relays,
                                            blossomServer = blossomServer,
                                            groupRelay = groupRelay,
                                            darkTheme = darkTheme,
                                            hasPasscode = passcode != null,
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
                                            onUpdateAvatar = vm::updateAvatar,
                                            onCreateBot = vm::createBotOrApp,
                                            onDeleteBot = vm::deleteBotOrApp,
                                            onUpdateBotHighScore = vm::updateBotHighScore,
                                            onSetPasscode = vm::setPasscode,
                                            onPublishStory = vm::publishStory,
                                            onMarkStoryViewed = vm::markStoryViewed,
                                            onClearMapFocus = vm::clearMapFocus,
                                            onUpdateViewportLocation = vm::updateViewportLocation,
                                            onBroadcastLocation = vm::broadcastLocation,
                                            onOpenMapPin = vm::openMapPin,
                                            onHideSearchResult = vm::hideSearchResult,
                                            onUnhideFlag = vm::unhideOrClearFlag,
                                            onReportTarget = vm::reportTarget,
                                            onToggleHideReportedContent = vm::setHideReportedContent,
                                            onToggleDmSpamShield = vm::setDmSpamShield,
                                            onToggleTheme = vm::toggleTheme,
                                            onExportNsec = vm::exportNsec,
                                            onExportNpub = vm::exportNpub,
                                            onLogout = vm::logout,
                                            onForgetEverythingAndVanish = vm::forgetEverythingAndVanish
                                        )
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
                                                        text = "Select a chat to start messaging",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = tg.datePillText,
                                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                                    )
                                                }
                                            }
                                        } else {
                                            ChatScreen(
                                                dialogKey = key,
                                                selfPubkey = selfPubkey!!,
                                                selfProfile = selfProfile,
                                                peerProfile = activePeerProfile,
                                                group = activeGroup,
                                                groupMembers = activeGroupMembers,
                                                groupMemberEntities = activeGroupMemberEntities,
                                                dialogState = activeDialogState,
                                                allDialogs = dialogs,
                                                allProfiles = profilesByPubkey,
                                                bots = bots,
                                                messages = activeMessages,
                                                mediaMap = mediaMap,
                                                userLocation = userLocation,
                                                nowSec = nowSec,
                                                actionNotice = actionNotice,
                                                onClearActionNotice = vm::clearActionNotice,
                                                sendingMedia = sendingMedia,
                                                showBackButton = false,
                                                hideReportedDefault = hideReportedContent,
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
                                                onSetGroupMemberRole = vm::setGroupMemberRole,
                                                onRemoveGroupMember = vm::removeGroupMember,
                                                onBanSpamMessage = vm::banAndDeleteSpamMessage,
                                                onSendVoiceFile = vm::sendVoiceFile,
                                                onSendPoll = vm::sendPoll,
                                                onVotePoll = vm::votePoll,
                                                onSendLocation = vm::sendLocationMessage,
                                                onOpenOnMap = vm::focusOnMap,
                                                onSendAvatarSticker = vm::sendAvatarSticker,
                                                onSendMiniAppCard = vm::sendMiniAppCard,
                                                onCreateBot = vm::createBotOrApp,
                                                onDeleteBot = vm::deleteBotOrApp,
                                                onUpdateBotHighScore = vm::updateBotHighScore,
                                                onSendAttachment = vm::sendUriAttachment,
                                                onDownloadMedia = vm::downloadMedia,
                                                onToggleReaction = vm::toggleReaction,
                                                onForwardMessage = vm::forwardMessage,
                                                onDeleteMessage = vm::deleteMessage,
                                                onToggleContact = vm::toggleContact,
                                                onToggleMute = vm::toggleMute,
                                                onSaveDraft = vm::saveDraft,
                                                onDeleteDialog = vm::deleteDialog,
                                                onReportTarget = vm::reportTarget
                                            )
                                        }
                                    }
                                }
                            } else {
                                val key = activeDialogKey
                                if (key == null) {
                                    MainTabsScreen(
                                        selfPubkey = selfPubkey!!,
                                        selfProfile = selfProfile,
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
                                        stories = stories,
                                        mapPins = mapPins,
                                        bots = bots,
                                        userLocation = userLocation,
                                        pendingMapFocus = pendingMapFocus,
                                        relayStatuses = relayStatuses,
                                        relays = relays,
                                        blossomServer = blossomServer,
                                        groupRelay = groupRelay,
                                        darkTheme = darkTheme,
                                        hasPasscode = passcode != null,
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
                                        onUpdateAvatar = vm::updateAvatar,
                                        onCreateBot = vm::createBotOrApp,
                                        onDeleteBot = vm::deleteBotOrApp,
                                        onUpdateBotHighScore = vm::updateBotHighScore,
                                        onSetPasscode = vm::setPasscode,
                                        onPublishStory = vm::publishStory,
                                        onMarkStoryViewed = vm::markStoryViewed,
                                        onClearMapFocus = vm::clearMapFocus,
                                        onUpdateViewportLocation = vm::updateViewportLocation,
                                        onBroadcastLocation = vm::broadcastLocation,
                                        onOpenMapPin = vm::openMapPin,
                                        onHideSearchResult = vm::hideSearchResult,
                                        onUnhideFlag = vm::unhideOrClearFlag,
                                        onReportTarget = vm::reportTarget,
                                        onToggleHideReportedContent = vm::setHideReportedContent,
                                        onToggleDmSpamShield = vm::setDmSpamShield,
                                        onToggleTheme = vm::toggleTheme,
                                        onExportNsec = vm::exportNsec,
                                        onExportNpub = vm::exportNpub,
                                        onLogout = vm::logout,
                                        onForgetEverythingAndVanish = vm::forgetEverythingAndVanish
                                    )
                                } else {
                                    ChatScreen(
                                        dialogKey = key,
                                        selfPubkey = selfPubkey!!,
                                        selfProfile = selfProfile,
                                        peerProfile = activePeerProfile,
                                        group = activeGroup,
                                        groupMembers = activeGroupMembers,
                                        groupMemberEntities = activeGroupMemberEntities,
                                        dialogState = activeDialogState,
                                        allDialogs = dialogs,
                                        allProfiles = profilesByPubkey,
                                        bots = bots,
                                        messages = activeMessages,
                                        mediaMap = mediaMap,
                                        userLocation = userLocation,
                                        nowSec = nowSec,
                                        actionNotice = actionNotice,
                                        onClearActionNotice = vm::clearActionNotice,
                                        sendingMedia = sendingMedia,
                                        showBackButton = true,
                                        hideReportedDefault = hideReportedContent,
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
                                        onSetGroupMemberRole = vm::setGroupMemberRole,
                                        onRemoveGroupMember = vm::removeGroupMember,
                                        onBanSpamMessage = vm::banAndDeleteSpamMessage,
                                        onSendVoiceFile = vm::sendVoiceFile,
                                        onSendPoll = vm::sendPoll,
                                        onVotePoll = vm::votePoll,
                                        onSendLocation = vm::sendLocationMessage,
                                        onOpenOnMap = vm::focusOnMap,
                                        onSendAvatarSticker = vm::sendAvatarSticker,
                                        onSendMiniAppCard = vm::sendMiniAppCard,
                                        onCreateBot = vm::createBotOrApp,
                                        onDeleteBot = vm::deleteBotOrApp,
                                        onUpdateBotHighScore = vm::updateBotHighScore,
                                        onSendAttachment = vm::sendUriAttachment,
                                        onDownloadMedia = vm::downloadMedia,
                                        onToggleReaction = vm::toggleReaction,
                                        onForwardMessage = vm::forwardMessage,
                                        onDeleteMessage = vm::deleteMessage,
                                        onToggleContact = vm::toggleContact,
                                        onToggleMute = vm::toggleMute,
                                        onSaveDraft = vm::saveDraft,
                                        onDeleteDialog = vm::deleteDialog,
                                        onReportTarget = vm::reportTarget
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
