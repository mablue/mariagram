package com.example.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MariagramApp
import com.example.avatar.AvatarConfig
import com.example.avatar.AvatarPose
import com.example.data.BotAppEntity
import com.example.data.ChatFolderConfig
import com.example.data.CollectiveSnapshot
import com.example.data.DialogItem
import com.example.data.DialogStateEntity
import com.example.data.GroupEntity
import com.example.data.GroupMemberEntity
import com.example.data.MapEventCategory
import com.example.data.MapEventPin
import com.example.data.MapPin
import com.example.data.MediaEntity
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
import com.example.nostr.RelayStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class MariagramViewModel(application: Application) : AndroidViewModel(application) {

    private val repo: NostrRepository = (application as MariagramApp).repository

    val initialized: StateFlow<Boolean> = repo.initialized
    val selfPubkey: StateFlow<String?> = repo.selfPubkey
    val relays: StateFlow<List<String>> = repo.relays
    val relayStatuses: StateFlow<List<RelayStatus>> = repo.relayStatuses
    val blossomServer: StateFlow<String> = repo.blossomServer
    val groupRelay: StateFlow<String> = repo.groupRelay
    val darkTheme: StateFlow<Boolean> = repo.darkTheme
    val passcode: StateFlow<String?> = repo.passcode
    val hideReportedContent: StateFlow<Boolean> = repo.hideReportedContent
    val dmSpamShield: StateFlow<Boolean> = repo.dmSpamShield
    val strictMariagramOnly: StateFlow<Boolean> = repo.strictMariagramOnly
    val directoryLoading: StateFlow<Boolean> = repo.directoryLoading
    val directoryHasMore: StateFlow<Boolean> = repo.directoryHasMore
    val appLanguage: StateFlow<String> = repo.appLanguage
    val chatFolders: StateFlow<List<ChatFolderConfig>> = repo.chatFolders
    val safeVisualMode: StateFlow<com.example.safety.SafeVisualMode> = repo.safeVisualMode
    val mapEvents: StateFlow<List<MapEventPin>> = repo.mapEvents
    val relayFailoverStatus: StateFlow<com.example.nostr.RelayFailoverStatus> = repo.relayFailoverStatus
    val turnConfig: StateFlow<com.example.call.TurnConfig> = repo.turnConfig
    val turnProbeStatus: StateFlow<com.example.call.TurnProbeStatus> = repo.turnProbeStatus
    val userLocation: StateFlow<Pair<Double, Double>?> = repo.userLocation

    private val _activeCall = MutableStateFlow(com.example.call.ActiveCallState())
    val activeCall: StateFlow<com.example.call.ActiveCallState> = _activeCall.asStateFlow()
    private var pendingIncomingOfferSdp: String? = null

    private val callEngine = com.example.call.WebRtcAudioCallEngine(
        context = application,
        callbacks = object : com.example.call.WebRtcCallCallbacks {
            override fun onLocalIceCandidate(candidate: org.webrtc.IceCandidate) {
                val cur = _activeCall.value
                if (cur.callId.isBlank() || cur.peerPubkey.isBlank()) return
                val sig = com.example.call.CallSignal(
                    callId = cur.callId,
                    type = com.example.call.CallSignalType.ICE,
                    candidate = candidate.sdp,
                    sdpMid = candidate.sdpMid,
                    sdpMLineIndex = candidate.sdpMLineIndex
                )
                viewModelScope.launch { repo.sendCallSignal(cur.peerPubkey, sig.toJsonString()) }
            }

            override fun onConnectionStateChanged(connected: Boolean, failed: Boolean, detail: String) {
                val cur = _activeCall.value
                if (cur.phase == com.example.call.CallPhase.IDLE) return
                _activeCall.value = when {
                    connected -> cur.copy(
                        phase = com.example.call.CallPhase.ACTIVE,
                        connectedAtSec = if (cur.connectedAtSec == 0L) System.currentTimeMillis() / 1000L else cur.connectedAtSec,
                        statusText = detail,
                        errorText = null
                    )
                    failed -> cur.copy(
                        phase = com.example.call.CallPhase.ENDED,
                        statusText = "Connection failed",
                        errorText = detail
                    )
                    else -> cur.copy(statusText = detail)
                }
            }
        }
    )

    init {
        viewModelScope.launch {
            repo.incomingCallSignals.collect { (peerPub, rawJson) ->
                handleIncomingCallSignal(peerPub, rawJson)
            }
        }
        viewModelScope.launch {
            repo.turnConfig.collect { cfg ->
                callEngine.updateTurnConfig(cfg)
            }
        }
    }
    val nowSec: StateFlow<Long> = repo.nowSec
    val actionNotice: StateFlow<String?> = repo.actionNotice
    val nsecBackedUp: StateFlow<Boolean> = repo.nsecBackedUp
    val needsNsecBackupPrompt: StateFlow<Boolean> = repo.needsNsecBackupPrompt
    val meshRelayEnabled: StateFlow<Boolean> = repo.meshRelayEnabled
    val coverBridgeEnabled: StateFlow<Boolean> = repo.coverBridgeEnabled
    val bleMeshEnabled: StateFlow<Boolean> = repo.bleMeshEnabled
    val transportConfig: StateFlow<ResilientTransportConfig> = repo.transportConfig
    val meshServerStats: StateFlow<MeshServerStats> = repo.meshServerStats
    val discoveredMeshPeers: StateFlow<List<DiscoveredMeshPeer>> = repo.discoveredMeshPeers
    val bleMeshStatus: StateFlow<String> = repo.bleMeshStatus
    val bleSyncCount: StateFlow<Int> = repo.bleSyncCount
    val meshCapsuleCount: StateFlow<Int> = repo.meshCapsuleCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val pendingUpstreamCapsuleCount: StateFlow<Int> = repo.pendingUpstreamCapsuleCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val dialogs: StateFlow<List<DialogItem>> = repo.dialogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messageRequests: StateFlow<List<DialogItem>> = repo.messageRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blockedSpamDialogs: StateFlow<List<DialogItem>> = repo.blockedSpamDialogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blockedSpamCount: StateFlow<Int> = repo.blockedSpamCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val quarantinedMessages: StateFlow<List<MessageEntity>> = repo.observeQuarantinedMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val collectiveSnapshot: StateFlow<CollectiveSnapshot> = repo.collectiveSnapshot
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CollectiveSnapshot())

    val mapPins: StateFlow<List<MapPin>> = repo.mapPins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val publicPosts: StateFlow<List<PublicPostItem>> = repo.publicPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stories: StateFlow<List<StoryEntity>> = repo.observeStories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contacts: StateFlow<List<ProfileEntity>> = repo.observeContacts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allProfiles: StateFlow<List<ProfileEntity>> = repo.observeAllProfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allGroups: StateFlow<List<GroupEntity>> = repo.observeAllGroups()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val moderationFlags: StateFlow<List<ModerationFlagEntity>> = repo.observeModerationFlags()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bots: StateFlow<List<BotAppEntity>> = repo.observeBots()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mediaMap: StateFlow<Map<String, MediaEntity>> = repo.observeMediaMap()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val selfProfile: StateFlow<ProfileEntity?> = repo.selfPubkey
        .flatMapLatest { pub -> if (pub == null) flowOf(null) else repo.observeProfile(pub) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _activeDialogKey = MutableStateFlow<String?>(null)
    val activeDialogKey: StateFlow<String?> = _activeDialogKey.asStateFlow()

    val activeMessages: StateFlow<List<MessageEntity>> = _activeDialogKey
        .flatMapLatest { key -> if (key == null) flowOf(emptyList()) else repo.observeMessages(key) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeQuarantinedCount: StateFlow<Int> = _activeDialogKey
        .flatMapLatest { key -> if (key == null) flowOf(0) else repo.observeQuarantinedCountForDialog(key) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val activeDialogState: StateFlow<DialogStateEntity?> = _activeDialogKey
        .flatMapLatest { key -> if (key == null) flowOf(null) else repo.observeDialogState(key) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activePeerProfile: StateFlow<ProfileEntity?> = _activeDialogKey
        .flatMapLatest { key ->
            val pub = key?.let { NostrRepository.extractDmPubkey(it) }
            if (pub == null) flowOf(null) else repo.observeProfile(pub)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeGroup: StateFlow<GroupEntity?> = _activeDialogKey
        .flatMapLatest { key ->
            val chatKey = key?.let { NostrRepository.extractGroupChatKey(it) }
            if (chatKey == null) flowOf(null) else repo.observeGroup(chatKey)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeGroupMembers: StateFlow<List<String>> = _activeDialogKey
        .flatMapLatest { key ->
            val chatKey = key?.let { NostrRepository.extractGroupChatKey(it) }
            if (chatKey == null) flowOf(emptyList()) else repo.observeGroupMembers(chatKey)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeGroupMemberEntities: StateFlow<List<GroupMemberEntity>> = _activeDialogKey
        .flatMapLatest { key ->
            val chatKey = key?.let { NostrRepository.extractGroupChatKey(it) }
            if (chatKey == null) flowOf(emptyList()) else repo.observeGroupMemberEntities(chatKey)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _loginBusy = MutableStateFlow(false)
    val loginBusy: StateFlow<Boolean> = _loginBusy.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _resolveBusy = MutableStateFlow(false)
    val resolveBusy: StateFlow<Boolean> = _resolveBusy.asStateFlow()

    private val _resolveError = MutableStateFlow<String?>(null)
    val resolveError: StateFlow<String?> = _resolveError.asStateFlow()

    private val _sendingMedia = MutableStateFlow(false)
    val sendingMedia: StateFlow<Boolean> = _sendingMedia.asStateFlow()

    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    private val _pendingMapFocus = MutableStateFlow<Pair<Double, Double>?>(null)
    val pendingMapFocus: StateFlow<Pair<Double, Double>?> = _pendingMapFocus.asStateFlow()

    private val _usernameAvailability = MutableStateFlow<UsernameAvailability>(UsernameAvailability.Idle)
    val usernameAvailability: StateFlow<UsernameAvailability> = _usernameAvailability.asStateFlow()
    private var usernameCheckJob: Job? = null

    private val _groupUsernameAvailability = MutableStateFlow<UsernameAvailability>(UsernameAvailability.Idle)
    val groupUsernameAvailability: StateFlow<UsernameAvailability> = _groupUsernameAvailability.asStateFlow()
    private var groupUsernameCheckJob: Job? = null

    fun clearActionNotice() {
        repo.clearActionNotice()
    }

    fun unlockWithPasscode(pin: String): Boolean {
        val current = passcode.value
        if (current == null || current == pin) {
            _unlocked.value = true
            return true
        }
        return false
    }

    fun lockApp() {
        if (passcode.value != null) _unlocked.value = false
    }

    fun setPasscode(pin: String?) {
        viewModelScope.launch {
            repo.setPasscode(pin)
            if (pin != null) _unlocked.value = true
        }
    }

    fun toggleTheme() {
        viewModelScope.launch {
            repo.setDarkTheme(!darkTheme.value)
        }
    }

    fun setHideReportedContent(enabled: Boolean) {
        viewModelScope.launch {
            repo.setHideReportedContent(enabled)
        }
    }

    fun setDmSpamShield(enabled: Boolean) {
        viewModelScope.launch {
            repo.setDmSpamShield(enabled)
        }
    }

    fun setStrictMariagramOnly(enabled: Boolean) {
        viewModelScope.launch {
            repo.setStrictMariagramOnly(enabled)
        }
    }

    fun saveChatFolders(folders: List<ChatFolderConfig>) {
        viewModelScope.launch {
            repo.saveChatFolders(folders)
        }
    }

    fun refreshPublicDirectory() {
        viewModelScope.launch {
            repo.refreshPublicDirectory()
        }
    }

    fun loadMorePublicDirectory() {
        viewModelScope.launch {
            repo.loadMorePublicDirectory()
        }
    }

    fun setAppLanguage(lang: String) {
        com.example.ui.theme.LocaleHelper.saveLanguage(getApplication(), lang)
        viewModelScope.launch {
            repo.setAppLanguage(lang)
        }
    }

    fun restoreQuarantinedMessage(eventId: String, alsoTrustSender: Boolean = false) {
        viewModelScope.launch {
            repo.restoreQuarantinedMessage(eventId, alsoTrustSender)
        }
    }

    fun deleteQuarantinedMessage(eventId: String) {
        viewModelScope.launch {
            repo.deleteQuarantinedMessage(eventId)
        }
    }

    fun castReportAuditVote(targetKey: String, voteType: String, reason: String = "") {
        viewModelScope.launch {
            repo.castReportAuditVote(targetKey, voteType, reason)
        }
    }

    fun castReporterAuditVote(reporterPubkey: String, voteType: String, reason: String = "") {
        viewModelScope.launch {
            repo.castReporterAuditVote(reporterPubkey, voteType, reason)
        }
    }

    fun acceptMessageRequestAndOpen(pubkey: String, dialogKey: String) {
        viewModelScope.launch {
            repo.acceptMessageRequest(pubkey)
            openDialog(dialogKey)
        }
    }

    fun blockAndReportSpammer(
        pubkey: String,
        displayName: String,
        dialogKey: String,
        reason: String = "DM spam / phishing scam"
    ) {
        if (_activeDialogKey.value == dialogKey) {
            _activeDialogKey.value = null
        }
        viewModelScope.launch {
            repo.blockAndReportSpammer(pubkey, displayName, dialogKey, reason)
        }
    }

    fun purgeAllSpamDialogs(includeRequests: Boolean = false) {
        viewModelScope.launch {
            repo.purgeAllSpamDialogs(includeRequests)
        }
    }

    fun hideSearchResult(targetKey: String, targetType: String, displayName: String) {
        viewModelScope.launch {
            repo.hideSearchResult(targetKey, targetType, displayName)
        }
    }

    fun unhideOrClearFlag(targetKey: String) {
        viewModelScope.launch {
            repo.unhideOrClearModerationFlag(targetKey)
        }
    }

    fun reportTarget(
        targetKey: String,
        targetType: String,
        displayName: String,
        pubkeyOrEventId: String,
        reason: String,
        alsoHideFromSearch: Boolean = true
    ) {
        viewModelScope.launch {
            repo.reportTarget(
                targetKey = targetKey,
                targetType = targetType,
                displayName = displayName,
                pubkeyOrEventId = pubkeyOrEventId,
                reason = reason,
                alsoHideFromSearch = alsoHideFromSearch
            )
        }
    }

    fun checkUsernameAvailability(rawUsername: String, immediate: Boolean = false) {
        usernameCheckJob?.cancel()
        val trimmed = NostrRepository.normalizeUsername(rawUsername)
        if (trimmed.isEmpty()) {
            _usernameAvailability.value = UsernameAvailability.Idle
            return
        }
        if (!NostrRepository.isValidUsername(trimmed)) {
            _usernameAvailability.value = UsernameAvailability.Invalid("Use 4–24 lowercase letters, numbers, or _")
            return
        }
        _usernameAvailability.value = UsernameAvailability.Checking
        usernameCheckJob = viewModelScope.launch {
            if (!immediate) delay(320L)
            _usernameAvailability.value = repo.checkUsernameAvailability(trimmed)
        }
    }

    fun clearUsernameAvailability() {
        usernameCheckJob?.cancel()
        _usernameAvailability.value = UsernameAvailability.Idle
    }

    fun checkGroupUsernameAvailability(rawUsername: String, excludeChatKey: String = "", immediate: Boolean = false) {
        groupUsernameCheckJob?.cancel()
        val trimmed = NostrRepository.normalizeUsername(rawUsername)
        if (trimmed.isEmpty()) {
            _groupUsernameAvailability.value = UsernameAvailability.Idle
            return
        }
        if (!NostrRepository.isValidUsername(trimmed)) {
            _groupUsernameAvailability.value = UsernameAvailability.Invalid("Use 4–24 lowercase letters, numbers, or _")
            return
        }
        _groupUsernameAvailability.value = UsernameAvailability.Checking
        groupUsernameCheckJob = viewModelScope.launch {
            if (!immediate) delay(320L)
            _groupUsernameAvailability.value = repo.checkGroupUsernameAvailability(trimmed, excludeChatKey)
        }
    }

    fun clearGroupUsernameAvailability() {
        groupUsernameCheckJob?.cancel()
        _groupUsernameAvailability.value = UsernameAvailability.Idle
    }

    fun markNsecBackedUp() {
        viewModelScope.launch {
            repo.markNsecBackedUp()
        }
    }

    fun dismissNewAccountBackupPrompt() {
        viewModelScope.launch {
            repo.dismissNewAccountBackupPrompt()
        }
    }

    fun login(rawSecret: String, rawName: String, rawUsername: String = "") {
        if (_loginBusy.value) return
        val secretTrimmed = rawSecret.trim()
        val name = rawName.trim()
        val cleanHandle = NostrRepository.normalizeUsername(rawUsername)
        var secretHex: String? = null
        if (secretTrimmed.isNotEmpty()) {
            secretHex = Bech32.parseSecretKey(secretTrimmed)
            if (secretHex == null) {
                _loginError.value = "That doesn't look like a valid nsec or 64-character hex key."
                return
            }
        } else if (name.isEmpty() && cleanHandle.isEmpty()) {
            _loginError.value = "Choose a display name or @username for your new identity."
            return
        }
        if (name.length > 64) {
            _loginError.value = "Display names can be at most 64 characters."
            return
        }
        if (cleanHandle.isNotEmpty() && !NostrRepository.isValidUsername(cleanHandle)) {
            _loginError.value = "Username must be 4–24 characters using a–z, 0–9, or _."
            return
        }
        _loginError.value = null
        _loginBusy.value = true
        viewModelScope.launch {
            if (cleanHandle.isNotEmpty() && secretHex == null) {
                val availability = repo.checkUsernameAvailability(cleanHandle)
                if (availability is UsernameAvailability.Taken) {
                    _loginBusy.value = false
                    _usernameAvailability.value = availability
                    _loginError.value = "@$cleanHandle is already taken. Pick another @username or leave blank to use npub."
                    return@launch
                }
            }
            val ok = repo.login(secretHex, name, cleanHandle)
            _loginBusy.value = false
            if (!ok) {
                _loginError.value = if (cleanHandle.isNotEmpty()) {
                    "Could not create account — @$cleanHandle may be taken or key storage failed."
                } else {
                    "Couldn't store this key securely on the device. Try again."
                }
            } else {
                _usernameAvailability.value = UsernameAvailability.Idle
            }
        }
    }

    fun logout() {
        _activeDialogKey.value = null
        viewModelScope.launch {
            repo.logout()
        }
    }

    fun forgetEverythingAndVanish() {
        _activeDialogKey.value = null
        viewModelScope.launch {
            repo.forgetEverythingAndVanish()
        }
    }

    fun openDialog(dialogKey: String) {
        _activeDialogKey.value = dialogKey
        viewModelScope.launch {
            repo.markDialogRead(dialogKey)
            repo.requestPeerProfileIfNeeded(dialogKey)
        }
    }

    fun openSavedMessages() {
        val self = selfPubkey.value ?: return
        openDialog(NostrRepository.dmDialogKey(self))
    }

    fun startSecretChatAndOpen(pubkey: String) {
        viewModelScope.launch {
            val dKey = repo.startSecretChat(pubkey)
            openDialog(dKey)
        }
    }

    fun toggleSecretMode(dialogKey: String) {
        viewModelScope.launch { repo.toggleSecretMode(dialogKey) }
    }

    fun setScreenshotProtection(dialogKey: String, enabled: Boolean) {
        viewModelScope.launch { repo.setScreenshotProtection(dialogKey, enabled) }
    }

    fun nukeChatHistory(dialogKey: String) {
        viewModelScope.launch { repo.nukeChatHistory(dialogKey) }
    }

    fun closeDialog() {
        _activeDialogKey.value = null
    }

    fun deleteDialog(dialogKey: String) {
        if (_activeDialogKey.value == dialogKey) {
            _activeDialogKey.value = null
        }
        viewModelScope.launch {
            repo.deleteDialog(dialogKey)
        }
    }

    fun togglePin(dialogKey: String) {
        viewModelScope.launch { repo.togglePin(dialogKey) }
    }

    fun toggleArchive(dialogKey: String) {
        viewModelScope.launch { repo.toggleArchive(dialogKey) }
    }

    fun toggleMute(dialogKey: String) {
        viewModelScope.launch { repo.toggleMute(dialogKey) }
    }

    fun saveDraft(dialogKey: String, text: String) {
        viewModelScope.launch { repo.saveDraft(dialogKey, text) }
    }

    fun markDialogRead(dialogKey: String) {
        viewModelScope.launch { repo.markDialogRead(dialogKey) }
    }

    fun pinMessage(dialogKey: String, message: MessageEntity) {
        viewModelScope.launch { repo.pinMessage(dialogKey, message) }
    }

    fun unpinMessage(dialogKey: String) {
        viewModelScope.launch { repo.unpinMessage(dialogKey) }
    }

    fun setAutoDeleteTimer(dialogKey: String, seconds: Long) {
        viewModelScope.launch { repo.setAutoDeleteTimer(dialogKey, seconds) }
    }

    fun updateGroupSettings(
        chatKey: String,
        name: String,
        about: String,
        isBroadcastOnly: Boolean,
        slowModeSec: Int,
        canSendMedia: Boolean,
        canSendLinks: Boolean,
        canAddMembers: Boolean,
        antiSpamEnabled: Boolean,
        blockedWords: String,
        tags: String = "",
        isChannel: Boolean? = null,
        username: String? = null,
        isPrivate: Boolean? = null
    ) {
        viewModelScope.launch {
            repo.updateGroupSettings(
                chatKey = chatKey,
                name = name,
                about = about,
                isBroadcastOnly = isBroadcastOnly,
                slowModeSec = slowModeSec,
                canSendMedia = canSendMedia,
                canSendLinks = canSendLinks,
                canAddMembers = canAddMembers,
                antiSpamEnabled = antiSpamEnabled,
                blockedWords = blockedWords,
                tagsRaw = tags,
                isChannel = isChannel,
                usernameRaw = username,
                isPrivate = isPrivate
            )
        }
    }

    fun setGroupMemberRole(chatKey: String, targetPubkey: String, newRole: String) {
        viewModelScope.launch { repo.setGroupMemberRole(chatKey, targetPubkey, newRole) }
    }

    fun updateMemberPermissionsAndRole(
        chatKey: String,
        targetPubkey: String,
        newRole: String,
        customTitle: String = "",
        permissionsJson: String = "",
        mutedUntilSec: Long = 0L
    ) {
        viewModelScope.launch {
            repo.updateMemberPermissionsAndRole(
                chatKey = chatKey,
                targetPubkey = targetPubkey,
                newRole = newRole,
                customTitle = customTitle,
                permissionsJson = permissionsJson,
                mutedUntilSec = mutedUntilSec
            )
        }
    }

    fun inviteMemberToGroup(chatKey: String, queryOrPubkey: String, role: String = "MEMBER") {
        viewModelScope.launch { repo.inviteMemberToGroup(chatKey, queryOrPubkey, role) }
    }

    fun transferGroupOwnership(chatKey: String, newOwnerPubkey: String) {
        viewModelScope.launch { repo.transferGroupOwnership(chatKey, newOwnerPubkey) }
    }

    fun leaveGroupOrChannel(chatKey: String) {
        if (_activeDialogKey.value == NostrRepository.groupDialogKey(chatKey)) {
            _activeDialogKey.value = null
        }
        viewModelScope.launch { repo.leaveGroupOrChannel(chatKey) }
    }

    fun deleteGroupOrChannel(chatKey: String) {
        if (_activeDialogKey.value == NostrRepository.groupDialogKey(chatKey)) {
            _activeDialogKey.value = null
        }
        viewModelScope.launch { repo.deleteGroupOrChannel(chatKey) }
    }

    fun removeGroupMember(chatKey: String, targetPubkey: String) {
        viewModelScope.launch { repo.removeGroupMember(chatKey, targetPubkey) }
    }

    fun banAndDeleteSpamMessage(dialogKey: String, eventId: String, senderPubkey: String) {
        viewModelScope.launch { repo.banAndDeleteSpamMessage(dialogKey, eventId, senderPubkey) }
    }

    fun resolveAndOpen(query: String, onSuccess: () -> Unit) {
        if (_resolveBusy.value) return
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _resolveError.value = "Enter an npub, NIP-05 (user@domain), or group (host'id)."
            return
        }
        _resolveError.value = null
        _resolveBusy.value = true
        viewModelScope.launch {
            val key = repo.resolveTarget(trimmed)
            _resolveBusy.value = false
            if (key == null) {
                _resolveError.value = "Could not resolve Nostr identity or group address."
            } else {
                openDialog(key)
                onSuccess()
            }
        }
    }

    fun clearResolveError() {
        _resolveError.value = null
    }

    fun createGroupAndOpen(
        title: String,
        memberPubkeys: List<String>,
        isChannel: Boolean = false,
        lat: Double? = null,
        lon: Double? = null,
        tags: String = "",
        username: String = "",
        isPrivate: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val key = repo.createGroup(
                title = clean,
                memberPubkeys = memberPubkeys,
                isChannel = isChannel,
                lat = lat,
                lon = lon,
                tagsRaw = tags,
                usernameRaw = username,
                isPrivate = isPrivate
            )
            if (key != null) {
                openDialog(key)
                onSuccess()
            }
        }
    }

    fun joinPublicGroupAndOpen(group: GroupEntity) {
        viewModelScope.launch {
            val key = repo.joinPublicGroup(group)
            openDialog(key)
        }
    }

    fun openMapPin(pin: MapPin) {
        viewModelScope.launch {
            if (pin.isGroup) {
                val key = repo.joinMapGroup(pin)
                if (key != null) openDialog(key)
            } else if (pin.dialogKey != null) {
                openDialog(pin.dialogKey)
            }
        }
    }

    fun broadcastLocation(lat: Double, lon: Double, label: String = "", tags: String = "") {
        viewModelScope.launch {
            repo.broadcastLocation(lat, lon, label, tags)
        }
    }

    fun updateViewportLocation(lat: Double, lon: Double) {
        repo.updateLocalViewportLocation(lat, lon)
    }

    fun focusOnMap(lat: Double, lon: Double) {
        _pendingMapFocus.value = lat to lon
        _activeDialogKey.value = null
    }

    fun clearMapFocus() {
        _pendingMapFocus.value = null
    }

    fun sendMessage(text: String, replyTo: MessageEntity? = null, replySenderLabel: String? = null) {
        val key = _activeDialogKey.value ?: return
        viewModelScope.launch {
            repo.sendTextMessage(key, text, replyTo, replySenderLabel)
        }
    }

    fun scheduleTextMessage(dialogKey: String, text: String, delaySec: Long) {
        viewModelScope.launch {
            repo.scheduleTextMessage(dialogKey, text, delaySec)
        }
    }

    fun editMessage(eventId: String, newText: String) {
        viewModelScope.launch { repo.editMessage(eventId, newText) }
    }

    fun sendPoll(question: String, options: List<String>) {
        val key = _activeDialogKey.value ?: return
        viewModelScope.launch { repo.sendPollMessage(key, question, options) }
    }

    fun votePoll(eventId: String, optionIndex: Int) {
        viewModelScope.launch { repo.votePoll(eventId, optionIndex) }
    }

    fun sendLocationMessage(lat: Double, lon: Double, label: String) {
        val key = _activeDialogKey.value ?: return
        viewModelScope.launch { repo.sendLocationMessage(key, lat, lon, label) }
    }

    fun sendAvatarSticker(pose: AvatarPose, animName: String = pose.name) {
        val key = _activeDialogKey.value ?: return
        viewModelScope.launch { repo.sendAvatarSticker(key, pose, animName) }
    }

    fun sendAnimatedSticker(sticker: com.example.avatar.AnimatedStickerId) {
        val key = _activeDialogKey.value ?: return
        viewModelScope.launch { repo.sendAvatarSticker(key, sticker.pose, sticker.name) }
    }

    fun sendEmojiTwin(emoji: String) {
        val key = _activeDialogKey.value ?: return
        val animName = com.example.avatar.AvatarEmojiTwinEngine.encodeTwinAnim(emoji)
        viewModelScope.launch { repo.sendAvatarSticker(key, AvatarPose.WAVE, animName) }
    }

    fun setSafeVisualMode(mode: com.example.safety.SafeVisualMode) {
        viewModelScope.launch { repo.setSafeVisualMode(mode) }
    }

    fun createMapEvent(
        title: String,
        description: String,
        category: MapEventCategory,
        lat: Double,
        lon: Double,
        durationHours: Int
    ) {
        viewModelScope.launch {
            repo.createMapEvent(title, description, category, lat, lon, durationHours)
        }
    }

    fun toggleMapEventRsvp(eventId: String) {
        viewModelScope.launch { repo.toggleMapEventRsvp(eventId) }
    }

    fun createBotOrApp(
        name: String,
        username: String,
        description: String,
        appType: String,
        gameKind: String,
        commands: List<Pair<String, String>>
    ) {
        viewModelScope.launch {
            repo.createBotOrApp(name, username, description, appType, gameKind, commands)
        }
    }

    fun editBotOrApp(
        botId: String,
        name: String,
        username: String,
        description: String,
        appType: String,
        gameKind: String,
        commands: List<Pair<String, String>>
    ) {
        viewModelScope.launch {
            repo.editBotOrApp(botId, name, username, description, appType, gameKind, commands)
        }
    }

    fun createBotFlow(
        name: String,
        username: String,
        description: String,
        appType: String,
        gameKind: String,
        flowJson: String
    ) {
        viewModelScope.launch {
            repo.createBotOrAppFlow(name, username, description, appType, gameKind, flowJson)
        }
    }

    fun editBotFlow(
        botId: String,
        name: String,
        username: String,
        description: String,
        appType: String,
        gameKind: String,
        flowJson: String
    ) {
        viewModelScope.launch {
            repo.editBotOrAppFlow(botId, name, username, description, appType, gameKind, flowJson)
        }
    }

    fun duplicateBot(bot: BotAppEntity) {
        viewModelScope.launch {
            repo.duplicateBotOrApp(bot.botId)
        }
    }

    fun executeBotCardButton(
        dialogKey: String,
        card: com.example.bot.BotCardPayload,
        button: com.example.bot.BotCardButton,
        onLaunchGame: (BotAppEntity) -> Unit
    ) {
        viewModelScope.launch {
            val launch = repo.executeBotCardButton(dialogKey, card, button)
            if (launch != null) onLaunchGame(launch)
        }
    }

    fun toggleBotLike(botId: String) {
        viewModelScope.launch { repo.toggleBotLike(botId) }
    }

    fun deleteBotOrApp(botId: String) {
        viewModelScope.launch { repo.deleteBotOrApp(botId) }
    }

    fun updateBotHighScore(botId: String, score: Int) {
        viewModelScope.launch { repo.updateBotHighScore(botId, score) }
    }

    fun sendMiniAppCard(dialogKey: String, bot: BotAppEntity) {
        viewModelScope.launch { repo.sendMiniAppCard(dialogKey, bot) }
    }

    fun sendVoiceFile(file: File, durationSec: Int) {
        val key = _activeDialogKey.value ?: return
        if (_sendingMedia.value) return
        _sendingMedia.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (file.exists()) {
                    val bytes = file.readBytes()
                    if (bytes.isNotEmpty()) {
                        repo.sendVoiceMessage(key, bytes, durationSec)
                    }
                    file.delete()
                }
            } finally {
                _sendingMedia.value = false
            }
        }
    }

    fun toggleReaction(eventId: String, emoji: String) {
        val key = _activeDialogKey.value ?: return
        viewModelScope.launch {
            repo.toggleReaction(key, eventId, emoji)
        }
    }

    fun forwardMessage(targetDialogKey: String, message: MessageEntity) {
        viewModelScope.launch {
            repo.forwardMessage(targetDialogKey, message)
        }
    }

    fun deleteMessage(eventId: String) {
        viewModelScope.launch {
            repo.deleteMessage(eventId)
        }
    }

    fun sendUriAttachment(uri: Uri, caption: String = "") {
        val key = _activeDialogKey.value ?: return
        if (_sendingMedia.value) return
        _sendingMedia.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val resolver = getApplication<Application>().contentResolver
                val mime = resolver.getType(uri) ?: "application/octet-stream"
                var fileName = "attachment"
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        fileName = cursor.getString(0) ?: fileName
                    }
                }
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null && bytes.isNotEmpty()) {
                    repo.sendMediaMessage(key, bytes, fileName, mime, caption)
                }
            } finally {
                _sendingMedia.value = false
            }
        }
    }

    fun downloadMedia(media: MediaEntity) {
        viewModelScope.launch {
            repo.ensureMediaDownloaded(media)
        }
    }

    fun toggleContact(pubkey: String) {
        viewModelScope.launch {
            repo.toggleContact(pubkey)
        }
    }

    fun updateProfile(name: String, about: String, tags: String = "", username: String? = null) {
        viewModelScope.launch {
            repo.updateSelfProfile(name, about, tags, username)
        }
    }

    fun updateAvatar(config: AvatarConfig) {
        viewModelScope.launch {
            repo.updateSelfAvatar(config)
        }
    }

    fun publishStory(text: String) {
        viewModelScope.launch {
            repo.publishStory(text)
        }
    }

    fun markStoryViewed(eventId: String) {
        viewModelScope.launch {
            repo.markStoryViewed(eventId)
        }
    }

    fun editStory(eventId: String, newText: String) {
        viewModelScope.launch { repo.editStory(eventId, newText) }
    }

    fun deleteStory(eventId: String) {
        viewModelScope.launch { repo.deleteStory(eventId) }
    }

    fun toggleStoryLike(eventId: String) {
        viewModelScope.launch { repo.toggleStoryLike(eventId) }
    }

    fun toggleProfileLike(pubkey: String) {
        viewModelScope.launch { repo.toggleProfileLike(pubkey) }
    }

    fun toggleGroupLike(chatKey: String) {
        viewModelScope.launch { repo.toggleGroupLike(chatKey) }
    }

    fun clearOwnMapPin() {
        viewModelScope.launch { repo.clearOwnMapPin() }
    }

    fun addRelay(url: String) {
        val current = relays.value.toMutableList()
        if (url.isNotBlank()) {
            current.add(url.trim())
            viewModelScope.launch { repo.setRelays(current) }
        }
    }

    fun removeRelay(url: String) {
        val current = relays.value.filterNot { it == url }
        if (current.isNotEmpty()) {
            viewModelScope.launch { repo.setRelays(current) }
        }
    }

    fun updateBlossomServer(url: String) {
        viewModelScope.launch { repo.setBlossomServer(url) }
    }

    fun updateGroupRelay(url: String) {
        viewModelScope.launch { repo.setGroupRelay(url) }
    }

    fun setMeshRelayEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setMeshRelayEnabled(enabled) }
    }

    fun setCoverBridgeEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setCoverBridgeEnabled(enabled) }
    }

    fun setBleMeshEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setBleMeshEnabled(enabled) }
    }

    fun refreshBleMeshIfPermitted() {
        repo.refreshBleMeshIfPermitted()
    }

    fun setResilientTransportConfig(config: ResilientTransportConfig) {
        viewModelScope.launch { repo.setResilientTransportConfig(config) }
    }

    fun addManualMeshPeer(url: String) {
        viewModelScope.launch { repo.addManualMeshPeer(url) }
    }

    fun syncMeshNow() {
        viewModelScope.launch { repo.syncMeshNow() }
    }

    fun setAutoRelayFailover(enabled: Boolean) {
        viewModelScope.launch { repo.setAutoRelayFailover(enabled) }
    }

    fun triggerRelayHealNow() {
        repo.triggerRelayHealNow(forceDirectoryRefresh = true)
    }

    fun setTurnConfig(config: com.example.call.TurnConfig) {
        callEngine.updateTurnConfig(config)
        viewModelScope.launch { repo.setTurnConfig(config) }
    }

    fun testTurnServersNow(configOverride: com.example.call.TurnConfig? = null) {
        repo.testTurnServersNow(configOverride)
    }

    fun startAudioCall(peerPubkey: String) {
        if (_activeCall.value.phase != com.example.call.CallPhase.IDLE) return
        val peer = allProfiles.value.firstOrNull { it.pubkey == peerPubkey }
        val callId = "call_${System.currentTimeMillis()}"
        val now = System.currentTimeMillis() / 1000L
        _activeCall.value = com.example.call.ActiveCallState(
            callId = callId,
            peerPubkey = peerPubkey,
            peerName = peer?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(peerPubkey),
            peerAvatarUrl = peer?.picture,
            peerAvatarJson = peer?.avatarJson,
            isOutgoing = true,
            phase = com.example.call.CallPhase.OUTGOING_RINGING,
            startedAtSec = now,
            statusText = "Ringing…"
        )
        if (!callEngine.startPeerConnection()) {
            _activeCall.value = _activeCall.value.copy(
                phase = com.example.call.CallPhase.ENDED,
                statusText = "Audio setup failed",
                errorText = "Could not initialize WebRTC audio on this device."
            )
            return
        }
        callEngine.createOffer(
            onReady = { sdp ->
                val sig = com.example.call.CallSignal(
                    callId = callId,
                    type = com.example.call.CallSignalType.INVITE,
                    sdp = sdp
                )
                viewModelScope.launch { repo.sendCallSignal(peerPubkey, sig.toJsonString()) }
            },
            onError = { err ->
                _activeCall.value = _activeCall.value.copy(
                    phase = com.example.call.CallPhase.ENDED,
                    statusText = "Call failed",
                    errorText = err
                )
            }
        )
    }

    fun acceptIncomingCall() {
        val cur = _activeCall.value
        val offerSdp = pendingIncomingOfferSdp
        if (cur.phase != com.example.call.CallPhase.INCOMING_RINGING || offerSdp.isNullOrBlank()) return
        _activeCall.value = cur.copy(phase = com.example.call.CallPhase.CONNECTING, statusText = "Connecting…")
        if (!callEngine.startPeerConnection()) {
            _activeCall.value = cur.copy(
                phase = com.example.call.CallPhase.ENDED,
                statusText = "Audio setup failed",
                errorText = "Could not initialize WebRTC audio."
            )
            return
        }
        callEngine.handleRemoteOfferAndCreateAnswer(
            remoteSdp = offerSdp,
            onAnswerReady = { answerSdp ->
                val sig = com.example.call.CallSignal(
                    callId = cur.callId,
                    type = com.example.call.CallSignalType.ANSWER,
                    sdp = answerSdp
                )
                viewModelScope.launch { repo.sendCallSignal(cur.peerPubkey, sig.toJsonString()) }
            },
            onError = { err ->
                _activeCall.value = _activeCall.value.copy(
                    phase = com.example.call.CallPhase.ENDED,
                    statusText = "Connection failed",
                    errorText = err
                )
            }
        )
    }

    fun declineIncomingCall() {
        val cur = _activeCall.value
        if (cur.callId.isNotBlank() && cur.peerPubkey.isNotBlank()) {
            val sig = com.example.call.CallSignal(cur.callId, com.example.call.CallSignalType.REJECT)
            viewModelScope.launch { repo.sendCallSignal(cur.peerPubkey, sig.toJsonString()) }
        }
        resetCall()
    }

    fun hangupCall() {
        val cur = _activeCall.value
        if (cur.phase != com.example.call.CallPhase.ENDED && cur.callId.isNotBlank() && cur.peerPubkey.isNotBlank()) {
            val sig = com.example.call.CallSignal(cur.callId, com.example.call.CallSignalType.HANGUP)
            viewModelScope.launch { repo.sendCallSignal(cur.peerPubkey, sig.toJsonString()) }
        }
        resetCall()
    }

    fun toggleCallMute() {
        val next = !_activeCall.value.isMuted
        callEngine.setMuted(next)
        _activeCall.value = _activeCall.value.copy(isMuted = next)
    }

    fun toggleCallSpeaker() {
        val next = !_activeCall.value.isSpeakerOn
        callEngine.setSpeakerphone(next)
        _activeCall.value = _activeCall.value.copy(isSpeakerOn = next)
    }

    private fun handleIncomingCallSignal(peerPub: String, rawJson: String) {
        val sig = com.example.call.CallSignal.fromJsonString(rawJson) ?: return
        val now = System.currentTimeMillis() / 1000L
        // Ignore stale call invites older than 60 seconds
        if (sig.type == com.example.call.CallSignalType.INVITE && sig.sentAtSec > 0L && (now - sig.sentAtSec) > 60L) {
            return
        }
        val cur = _activeCall.value
        when (sig.type) {
            com.example.call.CallSignalType.INVITE -> {
                if (cur.phase != com.example.call.CallPhase.IDLE) {
                    val busy = com.example.call.CallSignal(sig.callId, com.example.call.CallSignalType.BUSY)
                    viewModelScope.launch { repo.sendCallSignal(peerPub, busy.toJsonString()) }
                    return
                }
                val peer = allProfiles.value.firstOrNull { it.pubkey == peerPub }
                pendingIncomingOfferSdp = sig.sdp
                _activeCall.value = com.example.call.ActiveCallState(
                    callId = sig.callId,
                    peerPubkey = peerPub,
                    peerName = peer?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(peerPub),
                    peerAvatarUrl = peer?.picture,
                    peerAvatarJson = peer?.avatarJson,
                    isOutgoing = false,
                    phase = com.example.call.CallPhase.INCOMING_RINGING,
                    startedAtSec = now,
                    statusText = "Incoming voice call…"
                )
            }
            com.example.call.CallSignalType.ANSWER -> {
                if (cur.callId == sig.callId && !sig.sdp.isNullOrBlank()) {
                    _activeCall.value = cur.copy(phase = com.example.call.CallPhase.CONNECTING, statusText = "Connecting…")
                    callEngine.handleRemoteAnswer(sig.sdp) { err ->
                        _activeCall.value = _activeCall.value.copy(
                            phase = com.example.call.CallPhase.ENDED,
                            statusText = "Connection failed",
                            errorText = err
                        )
                    }
                }
            }
            com.example.call.CallSignalType.ICE -> {
                if (cur.callId == sig.callId && !sig.candidate.isNullOrBlank()) {
                    callEngine.addRemoteIceCandidate(
                        org.webrtc.IceCandidate(sig.sdpMid, sig.sdpMLineIndex, sig.candidate)
                    )
                }
            }
            com.example.call.CallSignalType.REJECT,
            com.example.call.CallSignalType.BUSY,
            com.example.call.CallSignalType.HANGUP -> {
                if (cur.callId == sig.callId) {
                    callEngine.endCall()
                    pendingIncomingOfferSdp = null
                    _activeCall.value = cur.copy(
                        phase = com.example.call.CallPhase.ENDED,
                        statusText = when (sig.type) {
                            com.example.call.CallSignalType.REJECT -> "Declined"
                            com.example.call.CallSignalType.BUSY -> "User busy"
                            else -> "Call ended"
                        }
                    )
                }
            }
        }
    }

    private fun resetCall() {
        callEngine.endCall()
        pendingIncomingOfferSdp = null
        _activeCall.value = com.example.call.ActiveCallState()
    }

    override fun onCleared() {
        callEngine.releaseAll()
        super.onCleared()
    }

    fun exportNsec(): String? = repo.exportNsec()

    fun exportNpub(): String? = selfPubkey.value?.let { Bech32.npub(it) }
}
