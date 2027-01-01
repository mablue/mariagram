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

    private var reactionSeq = 0L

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
                    sdpMLineIndex = candidate.sdpMLineIndex,
                    roomId = cur.roomId.ifBlank { null }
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
                        errorText = null,
                        participants = cur.participants.map { p ->
                            if (p.isSelf || p.pubkey == cur.peerPubkey) p.copy(isConnected = true) else p
                        }
                    )
                    failed -> cur.copy(
                        phase = com.example.call.CallPhase.ENDED,
                        statusText = "Connection failed",
                        errorText = detail
                    )
                    else -> cur.copy(statusText = detail)
                }
            }

            override fun onConnectionQualityUpdated(
                quality: com.example.call.ConnectionQuality,
                latencyMs: Int?,
                routeLabel: String
            ) {
                val cur = _activeCall.value
                if (cur.phase == com.example.call.CallPhase.IDLE) return
                _activeCall.value = cur.copy(
                    connectionQuality = quality,
                    latencyMs = latencyMs,
                    relayRouteLabel = routeLabel
                )
            }

            override fun onRemoteVideoStateChanged(available: Boolean) {
                val cur = _activeCall.value
                if (cur.phase == com.example.call.CallPhase.IDLE) return
                _activeCall.value = cur.copy(
                    remoteVideoAvailable = available,
                    isVideoCall = cur.isVideoCall || available,
                    participants = cur.participants.map { p ->
                        if (p.pubkey == cur.peerPubkey) p.copy(isCameraOn = available) else p
                    }
                )
            }

            override fun onRenegotiationOffer(sdp: String, isVideo: Boolean) {
                val cur = _activeCall.value
                if (cur.callId.isBlank() || cur.peerPubkey.isBlank()) return
                if (cur.phase == com.example.call.CallPhase.IDLE || cur.phase == com.example.call.CallPhase.ENDED) return
                val sig = com.example.call.CallSignal(
                    callId = cur.callId,
                    type = com.example.call.CallSignalType.OFFER,
                    sdp = sdp,
                    isVideo = isVideo || cur.isVideoCall || cur.isCameraOn,
                    isCameraOn = cur.isCameraOn,
                    roomId = cur.roomId.ifBlank { null }
                )
                viewModelScope.launch { broadcastToCallPeers(cur, sig) }
            }

            override fun onLocalSpeakingChanged(speaking: Boolean) {
                val cur = _activeCall.value
                if (cur.phase != com.example.call.CallPhase.ACTIVE) return
                val selfPub = selfPubkey.value.orEmpty()
                val actual = speaking && !cur.isMuted
                _activeCall.value = cur.copy(
                    participants = cur.participants.map { p ->
                        if (p.isSelf || p.pubkey == selfPub) p.copy(isSpeaking = actual) else p
                    }
                )
            }

            override fun onRemoteSpeakingChanged(speaking: Boolean) {
                val cur = _activeCall.value
                if (cur.phase != com.example.call.CallPhase.ACTIVE) return
                _activeCall.value = cur.copy(
                    activeSpeakerPubkey = if (speaking) cur.peerPubkey else cur.activeSpeakerPubkey,
                    participants = cur.participants.map { p ->
                        if (p.pubkey == cur.peerPubkey) p.copy(isSpeaking = speaking) else p
                    }
                )
            }
        }
    )

    val callEglBaseContext: org.webrtc.EglBase.Context?
        get() = callEngine.eglBaseContext
    val localVideoTrack: StateFlow<org.webrtc.VideoTrack?> = callEngine.localVideoTrack
    val remoteVideoTrack: StateFlow<org.webrtc.VideoTrack?> = callEngine.remoteVideoTrack

    init {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            callEngine.warmUp()
        }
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
        viewModelScope.launch {
            _activeDialogKey.collect { key ->
                repo.setActiveDialogKey(key)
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
        val clean = repo.setAppLanguageSync(lang)
        viewModelScope.launch {
            repo.setAppLanguage(clean)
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

    val savedAccounts: StateFlow<List<com.example.nostr.SavedAccount>> = repo.savedAccounts

    fun switchAccount(targetPubkey: String) {
        if (_loginBusy.value) return
        _activeDialogKey.value = null
        _loginBusy.value = true
        viewModelScope.launch {
            val ok = repo.switchAccount(targetPubkey)
            _loginBusy.value = false
            if (!ok) {
                _loginError.value = "Could not switch account."
            }
        }
    }

    fun createOrImportAccount(rawSecretOrNull: String?, rawName: String, rawUsername: String) {
        if (_loginBusy.value) return
        val secretTrimmed = rawSecretOrNull?.trim().orEmpty()
        val parsedSecret = if (secretTrimmed.isNotEmpty()) Bech32.parseSecretKey(secretTrimmed) else null
        if (secretTrimmed.isNotEmpty() && parsedSecret == null) {
            _loginError.value = "That doesn't look like a valid nsec or 64-character hex key."
            return
        }
        val cleanName = rawName.trim()
        val cleanHandle = NostrRepository.normalizeUsername(rawUsername)
        if (cleanHandle.isNotEmpty() && !NostrRepository.isValidUsername(cleanHandle)) {
            _loginError.value = "Username must be 4–24 characters using a–z, 0–9, or _."
            return
        }
        _activeDialogKey.value = null
        _loginBusy.value = true
        viewModelScope.launch {
            val ok = repo.login(parsedSecret, cleanName, cleanHandle)
            _loginBusy.value = false
            if (!ok) {
                _loginError.value = "Could not add account."
            }
        }
    }

    fun removeSavedAccount(pubkey: String) {
        viewModelScope.launch {
            repo.removeSavedAccount(pubkey)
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

    private fun buildSelfParticipant(
        isMuted: Boolean = false,
        isCameraOn: Boolean = false,
        isHandRaised: Boolean = false
    ): com.example.call.CallParticipant {
        val pub = selfPubkey.value.orEmpty()
        val me = selfProfile.value
        return com.example.call.CallParticipant(
            pubkey = pub.ifBlank { "self" },
            displayName = me?.name?.takeIf { it.isNotBlank() } ?: "You",
            avatarUrl = me?.picture,
            avatarJson = me?.avatarJson,
            isSelf = true,
            isMuted = isMuted,
            isCameraOn = isCameraOn,
            isHandRaised = isHandRaised,
            isConnected = true
        )
    }

    private fun buildPeerParticipant(pubkey: String, isConnected: Boolean = false): com.example.call.CallParticipant {
        val peer = allProfiles.value.firstOrNull { it.pubkey == pubkey }
        return com.example.call.CallParticipant(
            pubkey = pubkey,
            displayName = peer?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(pubkey),
            avatarUrl = peer?.picture,
            avatarJson = peer?.avatarJson,
            isSelf = false,
            isConnected = isConnected
        )
    }

    fun startAudioCall(peerPubkey: String) = startPeerCall(peerPubkey, enableVideo = false)

    fun startVideoCall(peerPubkey: String) = startPeerCall(peerPubkey, enableVideo = true)

    private fun startPeerCall(peerPubkey: String, enableVideo: Boolean) {
        if (_activeCall.value.phase != com.example.call.CallPhase.IDLE) return
        val peer = allProfiles.value.firstOrNull { it.pubkey == peerPubkey }
        val callId = "call_${System.currentTimeMillis()}"
        val now = System.currentTimeMillis() / 1000L
        // Audio-first default: camera starts OFF until user explicitly toggles it ON.
        _activeCall.value = com.example.call.ActiveCallState(
            callId = callId,
            peerPubkey = peerPubkey,
            peerName = peer?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(peerPubkey),
            peerAvatarUrl = peer?.picture,
            peerAvatarJson = peer?.avatarJson,
            isOutgoing = true,
            isVideoCall = enableVideo,
            isCameraOn = false,
            isSpeakerOn = enableVideo,
            phase = com.example.call.CallPhase.OUTGOING_RINGING,
            startedAtSec = now,
            statusText = "Ringing…",
            participants = listOf(
                buildSelfParticipant(isCameraOn = false),
                buildPeerParticipant(peerPubkey)
            )
        )
        if (!callEngine.startPeerConnection(enableVideo = false, clearPendingCandidates = true)) {
            _activeCall.value = _activeCall.value.copy(
                phase = com.example.call.CallPhase.ENDED,
                statusText = "Media setup failed",
                errorText = "Could not initialize WebRTC media on this device."
            )
            return
        }
        callEngine.createOffer(
            receiveVideo = true,
            onReady = { sdp ->
                val sig = com.example.call.CallSignal(
                    callId = callId,
                    type = com.example.call.CallSignalType.INVITE,
                    sdp = sdp,
                    isVideo = enableVideo,
                    isCameraOn = false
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

    fun startGroupConference(
        groupId: String,
        roomTitle: String,
        memberPubkeys: List<String>,
        withVideo: Boolean = true
    ) {
        if (_activeCall.value.phase != com.example.call.CallPhase.IDLE) return
        val selfPub = selfPubkey.value.orEmpty()
        val targetMembers = memberPubkeys.filter { it.isNotBlank() && it != selfPub }.distinct()
        val primaryPeer = targetMembers.firstOrNull().orEmpty()
        val callId = "conf_${System.currentTimeMillis()}"
        val roomId = groupId.ifBlank { callId }
        val now = System.currentTimeMillis() / 1000L
        val participants = buildList {
            add(buildSelfParticipant(isCameraOn = false))
            targetMembers.take(12).forEach { add(buildPeerParticipant(it)) }
        }
        _activeCall.value = com.example.call.ActiveCallState(
            callId = callId,
            peerPubkey = primaryPeer,
            peerName = roomTitle.ifBlank { "Conference" },
            isOutgoing = true,
            isVideoCall = withVideo,
            isCameraOn = false,
            isSpeakerOn = true,
            isGroupConference = true,
            roomId = roomId,
            roomTitle = roomTitle,
            layoutMode = com.example.call.ConferenceLayoutMode.GRID,
            phase = if (primaryPeer.isNotBlank()) com.example.call.CallPhase.OUTGOING_RINGING else com.example.call.CallPhase.ACTIVE,
            startedAtSec = now,
            connectedAtSec = if (primaryPeer.isBlank()) now else 0L,
            statusText = if (primaryPeer.isNotBlank()) "Inviting…" else "Conference active",
            participants = participants
        )
        if (!callEngine.startPeerConnection(enableVideo = false, clearPendingCandidates = true)) {
            _activeCall.value = _activeCall.value.copy(
                phase = com.example.call.CallPhase.ENDED,
                statusText = "Conference setup failed",
                errorText = "Could not initialize WebRTC media on this device."
            )
            return
        }
        if (primaryPeer.isNotBlank()) {
            callEngine.createOffer(
                receiveVideo = true,
                onReady = { sdp ->
                    val invitePrimary = com.example.call.CallSignal(
                        callId = callId,
                        type = com.example.call.CallSignalType.INVITE,
                        sdp = sdp,
                        isVideo = withVideo,
                        isCameraOn = false,
                        roomId = roomId,
                        roomTitle = roomTitle,
                        members = targetMembers
                    )
                    viewModelScope.launch { repo.sendCallSignal(primaryPeer, invitePrimary.toJsonString()) }
                },
                onError = { err ->
                    _activeCall.value = _activeCall.value.copy(
                        phase = com.example.call.CallPhase.ENDED,
                        statusText = "Conference failed",
                        errorText = err
                    )
                }
            )
            targetMembers.drop(1).take(10).forEach { memberPub ->
                val confInvite = com.example.call.CallSignal(
                    callId = callId,
                    type = com.example.call.CallSignalType.CONF_INVITE,
                    isVideo = withVideo,
                    roomId = roomId,
                    roomTitle = roomTitle,
                    members = targetMembers
                )
                viewModelScope.launch { repo.sendCallSignal(memberPub, confInvite.toJsonString()) }
            }
        }
    }

    fun inviteToConference(peerPubkey: String) {
        val cur = _activeCall.value
        if (cur.phase == com.example.call.CallPhase.IDLE || peerPubkey.isBlank()) return
        val existing = cur.participants.any { it.pubkey == peerPubkey }
        val updatedParticipants = if (existing) cur.participants else cur.participants + buildPeerParticipant(peerPubkey)
        _activeCall.value = cur.copy(
            isGroupConference = true,
            roomId = cur.roomId.ifBlank { cur.callId },
            roomTitle = cur.roomTitle.ifBlank { cur.peerName },
            participants = updatedParticipants
        )
        val sig = com.example.call.CallSignal(
            callId = cur.callId,
            type = com.example.call.CallSignalType.CONF_INVITE,
            isVideo = cur.isVideoCall || cur.isCameraOn,
            roomId = cur.roomId.ifBlank { cur.callId },
            roomTitle = cur.roomTitle.ifBlank { cur.peerName },
            members = updatedParticipants.map { it.pubkey }
        )
        viewModelScope.launch { repo.sendCallSignal(peerPubkey, sig.toJsonString()) }
    }

    fun acceptIncomingCall() {
        val cur = _activeCall.value
        val offerSdp = pendingIncomingOfferSdp
        if (cur.phase != com.example.call.CallPhase.INCOMING_RINGING) return
        com.example.notify.MariagramNotificationManager.cancelNotification(
            getApplication(),
            com.example.notify.MariagramNotificationManager.CALL_NOTIFICATION_ID
        )
        if (offerSdp.isNullOrBlank()) {
            // Pure conference invite without SDP offer: join room state & announce CONF_JOIN
            val now = System.currentTimeMillis() / 1000L
            _activeCall.value = cur.copy(
                phase = com.example.call.CallPhase.ACTIVE,
                connectedAtSec = now,
                statusText = "Connected"
            )
            callEngine.startPeerConnection(enableVideo = false)
            val joinSig = com.example.call.CallSignal(
                callId = cur.callId,
                type = com.example.call.CallSignalType.CONF_JOIN,
                isVideo = cur.isVideoCall,
                isCameraOn = false,
                roomId = cur.roomId.ifBlank { cur.callId }
            )
            viewModelScope.launch { broadcastToCallPeers(cur, joinSig) }
            return
        }
        _activeCall.value = cur.copy(phase = com.example.call.CallPhase.CONNECTING, statusText = "Connecting…")
        if (!callEngine.startPeerConnection(enableVideo = false, clearPendingCandidates = false)) {
            _activeCall.value = cur.copy(
                phase = com.example.call.CallPhase.ENDED,
                statusText = "Media setup failed",
                errorText = "Could not initialize WebRTC media."
            )
            return
        }
        callEngine.handleRemoteOfferAndCreateAnswer(
            remoteSdp = offerSdp,
            receiveVideo = true,
            onAnswerReady = { answerSdp ->
                val sig = com.example.call.CallSignal(
                    callId = cur.callId,
                    type = com.example.call.CallSignalType.ANSWER,
                    sdp = answerSdp,
                    isVideo = cur.isVideoCall,
                    isCameraOn = false,
                    roomId = cur.roomId.ifBlank { null }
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
        if (cur.phase != com.example.call.CallPhase.ENDED && cur.callId.isNotBlank()) {
            val type = if (cur.isGroupConference) com.example.call.CallSignalType.CONF_LEAVE else com.example.call.CallSignalType.HANGUP
            val sig = com.example.call.CallSignal(
                callId = cur.callId,
                type = type,
                roomId = cur.roomId.ifBlank { null }
            )
            viewModelScope.launch { broadcastToCallPeers(cur, sig) }
        }
        resetCall()
    }

    fun toggleCallMute() {
        val cur = _activeCall.value
        val next = !cur.isMuted
        callEngine.setMuted(next)
        _activeCall.value = cur.copy(
            isMuted = next,
            participants = cur.participants.map { if (it.isSelf) it.copy(isMuted = next, isSpeaking = if (next) false else it.isSpeaking) else it }
        )
        sendMediaStateSignal()
    }

    fun toggleCallSpeaker() {
        val next = !_activeCall.value.isSpeakerOn
        callEngine.setSpeakerphone(next)
        _activeCall.value = _activeCall.value.copy(isSpeakerOn = next)
    }

    fun toggleCallCamera() {
        val cur = _activeCall.value
        val target = !cur.isCameraOn
        val actual = callEngine.setCameraEnabled(target)
        _activeCall.value = cur.copy(
            isCameraOn = actual,
            isVideoCall = cur.isVideoCall || actual,
            localVideoAvailable = actual,
            participants = cur.participants.map { if (it.isSelf) it.copy(isCameraOn = actual) else it }
        )
        sendMediaStateSignal()
    }

    fun switchCallCamera() {
        callEngine.switchCamera { isFront ->
            _activeCall.value = _activeCall.value.copy(isFrontCamera = isFront)
        }
    }

    fun toggleCallHandRaise() {
        val cur = _activeCall.value
        val next = !cur.isHandRaised
        _activeCall.value = cur.copy(
            isHandRaised = next,
            participants = cur.participants.map { if (it.isSelf) it.copy(isHandRaised = next) else it }
        )
        val sig = com.example.call.CallSignal(
            callId = cur.callId,
            type = com.example.call.CallSignalType.HAND_RAISE,
            handRaised = next,
            roomId = cur.roomId.ifBlank { null }
        )
        viewModelScope.launch { broadcastToCallPeers(cur, sig) }
    }

    fun toggleCallLayoutMode() {
        val cur = _activeCall.value
        val next = if (cur.layoutMode == com.example.call.ConferenceLayoutMode.GRID) {
            com.example.call.ConferenceLayoutMode.SPOTLIGHT
        } else {
            com.example.call.ConferenceLayoutMode.GRID
        }
        _activeCall.value = cur.copy(layoutMode = next)
    }

    fun sendCallReaction(emoji: String) {
        val cur = _activeCall.value
        if (cur.callId.isBlank()) return
        val myName = selfProfile.value?.name?.takeIf { it.isNotBlank() } ?: "You"
        pushFloatingReaction(emoji, myName)
        val sig = com.example.call.CallSignal(
            callId = cur.callId,
            type = com.example.call.CallSignalType.REACT,
            reaction = emoji,
            roomId = cur.roomId.ifBlank { null }
        )
        viewModelScope.launch { broadcastToCallPeers(cur, sig) }
    }

    private fun pushFloatingReaction(emoji: String, senderName: String) {
        val id = ++reactionSeq
        val xFrac = 0.22f + (((id * 37) % 100) / 100f) * 0.56f
        val item = com.example.call.FloatingCallReaction(
            id = id,
            emoji = emoji,
            senderName = senderName,
            xFraction = xFrac
        )
        _activeCall.value = _activeCall.value.copy(
            activeReactions = (_activeCall.value.activeReactions + item).takeLast(12)
        )
        viewModelScope.launch {
            kotlinx.coroutines.delay(2600L)
            _activeCall.value = _activeCall.value.copy(
                activeReactions = _activeCall.value.activeReactions.filterNot { it.id == id }
            )
        }
    }

    private fun sendMediaStateSignal() {
        val cur = _activeCall.value
        if (cur.callId.isBlank()) return
        val sig = com.example.call.CallSignal(
            callId = cur.callId,
            type = com.example.call.CallSignalType.MEDIA_STATE,
            isMuted = cur.isMuted,
            isCameraOn = cur.isCameraOn,
            handRaised = cur.isHandRaised,
            roomId = cur.roomId.ifBlank { null }
        )
        viewModelScope.launch { broadcastToCallPeers(cur, sig) }
    }

    private suspend fun broadcastToCallPeers(
        cur: com.example.call.ActiveCallState,
        signal: com.example.call.CallSignal
    ) {
        val json = signal.toJsonString()
        val targets = buildSet {
            if (cur.peerPubkey.isNotBlank()) add(cur.peerPubkey)
            cur.participants.filter { !it.isSelf && it.pubkey.isNotBlank() }.forEach { add(it.pubkey) }
        }
        targets.forEach { pub -> runCatching { repo.sendCallSignal(pub, json) } }
    }

    private fun handleIncomingCallSignal(peerPub: String, rawJson: String) {
        val sig = com.example.call.CallSignal.fromJsonString(rawJson) ?: return
        val now = System.currentTimeMillis() / 1000L
        if ((sig.type == com.example.call.CallSignalType.INVITE || sig.type == com.example.call.CallSignalType.CONF_INVITE)
            && sig.sentAtSec > 0L && (now - sig.sentAtSec) > 90L
        ) {
            return
        }
        val cur = _activeCall.value
        when (sig.type) {
            com.example.call.CallSignalType.INVITE,
            com.example.call.CallSignalType.CONF_INVITE -> {
                if (cur.phase != com.example.call.CallPhase.IDLE) {
                    val busy = com.example.call.CallSignal(sig.callId, com.example.call.CallSignalType.BUSY)
                    viewModelScope.launch { repo.sendCallSignal(peerPub, busy.toJsonString()) }
                    return
                }
                val peer = allProfiles.value.firstOrNull { it.pubkey == peerPub }
                pendingIncomingOfferSdp = sig.sdp
                val isConf = sig.type == com.example.call.CallSignalType.CONF_INVITE || sig.members.size > 1 || !sig.roomId.isNullOrBlank()
                val selfPub = selfPubkey.value.orEmpty()
                val participants = buildList {
                    add(buildSelfParticipant(isCameraOn = false))
                    add(buildPeerParticipant(peerPub))
                    sig.members.filter { it != selfPub && it != peerPub }.take(10).forEach {
                        add(buildPeerParticipant(it))
                    }
                }
                val callerLabel = peer?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(peerPub)
                val callBody = when {
                    isConf -> "Incoming group call…"
                    sig.isVideo -> "Incoming video call…"
                    else -> "Incoming voice call…"
                }
                _activeCall.value = com.example.call.ActiveCallState(
                    callId = sig.callId,
                    peerPubkey = peerPub,
                    peerName = callerLabel,
                    peerAvatarUrl = peer?.picture,
                    peerAvatarJson = peer?.avatarJson,
                    isOutgoing = false,
                    isVideoCall = sig.isVideo,
                    isCameraOn = false,
                    isSpeakerOn = sig.isVideo,
                    isGroupConference = isConf,
                    roomId = sig.roomId.orEmpty(),
                    roomTitle = sig.roomTitle.orEmpty(),
                    layoutMode = if (isConf) com.example.call.ConferenceLayoutMode.GRID else com.example.call.ConferenceLayoutMode.SPOTLIGHT,
                    phase = com.example.call.CallPhase.INCOMING_RINGING,
                    startedAtSec = now,
                    statusText = callBody,
                    participants = participants
                )
                com.example.notify.MariagramNotificationManager.postNotification(
                    context = getApplication(),
                    category = com.example.notify.NotifyCategory.CONFERENCE_CALL,
                    title = callerLabel,
                    body = callBody,
                    notificationId = com.example.notify.MariagramNotificationManager.CALL_NOTIFICATION_ID,
                    dialogKey = NostrRepository.dmDialogKey(peerPub),
                    isOngoingCall = true
                )
            }
            com.example.call.CallSignalType.ANSWER -> {
                if (cur.callId == sig.callId && !sig.sdp.isNullOrBlank()) {
                    _activeCall.value = cur.copy(
                        phase = com.example.call.CallPhase.CONNECTING,
                        statusText = "Connecting…",
                        isVideoCall = cur.isVideoCall || sig.isVideo
                    )
                    callEngine.handleRemoteAnswer(sig.sdp) { err ->
                        _activeCall.value = _activeCall.value.copy(
                            phase = com.example.call.CallPhase.ENDED,
                            statusText = "Connection failed",
                            errorText = err
                        )
                    }
                }
            }
            com.example.call.CallSignalType.OFFER -> {
                if (cur.callId == sig.callId && !sig.sdp.isNullOrBlank()) {
                    _activeCall.value = cur.copy(
                        isVideoCall = cur.isVideoCall || sig.isVideo,
                        statusText = if (cur.phase == com.example.call.CallPhase.ACTIVE) cur.statusText else "Reconnecting…"
                    )
                    callEngine.handleRemoteOfferAndCreateAnswer(
                        remoteSdp = sig.sdp,
                        receiveVideo = true,
                        onAnswerReady = { answerSdp ->
                            val reply = com.example.call.CallSignal(
                                callId = cur.callId,
                                type = com.example.call.CallSignalType.ANSWER,
                                sdp = answerSdp,
                                isVideo = cur.isVideoCall || sig.isVideo,
                                isCameraOn = cur.isCameraOn,
                                roomId = cur.roomId.ifBlank { null }
                            )
                            viewModelScope.launch { repo.sendCallSignal(peerPub, reply.toJsonString()) }
                        },
                        onError = { _ -> }
                    )
                }
            }
            com.example.call.CallSignalType.ICE -> {
                if (cur.callId == sig.callId && !sig.candidate.isNullOrBlank()) {
                    callEngine.addRemoteIceCandidate(
                        org.webrtc.IceCandidate(sig.sdpMid, sig.sdpMLineIndex, sig.candidate)
                    )
                }
            }
            com.example.call.CallSignalType.MEDIA_STATE -> {
                if (cur.callId == sig.callId) {
                    _activeCall.value = cur.copy(
                        participants = cur.participants.map { p ->
                            if (p.pubkey == peerPub) p.copy(
                                isMuted = sig.isMuted,
                                isCameraOn = sig.isCameraOn,
                                isHandRaised = sig.handRaised,
                                isSpeaking = if (sig.isMuted) false else p.isSpeaking
                            ) else p
                        }
                    )
                }
            }
            com.example.call.CallSignalType.HAND_RAISE -> {
                if (cur.callId == sig.callId) {
                    _activeCall.value = cur.copy(
                        participants = cur.participants.map { p ->
                            if (p.pubkey == peerPub) p.copy(isHandRaised = sig.handRaised) else p
                        }
                    )
                }
            }
            com.example.call.CallSignalType.REACT -> {
                if (cur.callId == sig.callId && !sig.reaction.isNullOrBlank()) {
                    val sender = allProfiles.value.firstOrNull { it.pubkey == peerPub }?.name?.takeIf { it.isNotBlank() }
                        ?: Bech32.shortNpub(peerPub)
                    pushFloatingReaction(sig.reaction, sender)
                }
            }
            com.example.call.CallSignalType.CONF_JOIN -> {
                if (cur.callId == sig.callId) {
                    val exists = cur.participants.any { it.pubkey == peerPub }
                    val updated = if (exists) {
                        cur.participants.map { if (it.pubkey == peerPub) it.copy(isConnected = true, isCameraOn = sig.isCameraOn) else it }
                    } else {
                        cur.participants + buildPeerParticipant(peerPub, isConnected = true).copy(isCameraOn = sig.isCameraOn)
                    }
                    _activeCall.value = cur.copy(isGroupConference = true, participants = updated)
                }
            }
            com.example.call.CallSignalType.CONF_LEAVE -> {
                if (cur.callId == sig.callId) {
                    _activeCall.value = cur.copy(participants = cur.participants.filterNot { it.pubkey == peerPub })
                }
            }
            com.example.call.CallSignalType.REJECT,
            com.example.call.CallSignalType.BUSY,
            com.example.call.CallSignalType.HANGUP -> {
                if (cur.callId == sig.callId) {
                    com.example.notify.MariagramNotificationManager.cancelNotification(
                        getApplication(),
                        com.example.notify.MariagramNotificationManager.CALL_NOTIFICATION_ID
                    )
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
        com.example.notify.MariagramNotificationManager.cancelNotification(
            getApplication(),
            com.example.notify.MariagramNotificationManager.CALL_NOTIFICATION_ID
        )
        callEngine.endCall()
        pendingIncomingOfferSdp = null
        _activeCall.value = com.example.call.ActiveCallState()
    }

    override fun onCleared() {
        callEngine.releaseAll()
        super.onCleared()
    }

    fun onAppResumed() {
        repo.onAppResumed()
    }

    fun onAppPaused() {
        repo.onAppPaused()
    }

    fun exportNsec(): String? = repo.exportNsec()

    fun exportNpub(): String? = selfPubkey.value?.let { Bech32.npub(it) }
}
