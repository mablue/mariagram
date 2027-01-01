package com.example.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.aura.AuraEngine
import com.example.aura.AuraInput
import com.example.aura.AuraSnapshot
import com.example.aura.AuraStore
import com.example.avatar.AvatarConfig
import com.example.avatar.AvatarPose
import com.example.mesh.BleMeshTransport
import com.example.mesh.DiscoveredMeshPeer
import com.example.mesh.MeshDiscoveryManager
import com.example.mesh.MeshMicroRelayServer
import com.example.mesh.MeshPeerSyncClient
import com.example.mesh.MeshServerStats
import com.example.mesh.ResilientHttpFactory
import com.example.mesh.ResilientTransportConfig
import com.example.nostr.Bech32
import com.example.nostr.BlossomClient
import com.example.nostr.EnvelopeVerification
import com.example.nostr.Geohash
import com.example.nostr.MariagramEnvelope
import com.example.nostr.Nip59
import com.example.nostr.NostrCrypto
import com.example.nostr.NostrEvent
import com.example.nostr.NostrKeyStore
import com.example.nostr.RelayPool
import com.example.nostr.RelayPoolListener
import com.example.nostr.RelayState
import com.example.nostr.RelayStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class DialogItem(
    val dialogKey: String,
    val title: String,
    val subtitle: String,
    val avatarUrl: String?,
    val avatarJson: String? = null,
    val isGroup: Boolean,
    val isChannel: Boolean = false,
    val isSavedMessages: Boolean,
    val pubkeyOrGroupId: String,
    val lastText: String,
    val lastDateSec: Long,
    val lastOutgoing: Boolean,
    val hasMedia: Boolean,
    val unreadCount: Int,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isMuted: Boolean = false,
    val isSecretChat: Boolean = false,
    val draftText: String = "",
    val pinnedAt: Long = 0L,
    val isTrusted: Boolean = true,
    val spamReason: String = ""
)

data class ClassifiedDialogs(
    val trustedDialogs: List<DialogItem> = emptyList(),
    val messageRequests: List<DialogItem> = emptyList(),
    val blockedSpamDialogs: List<DialogItem> = emptyList(),
    val autoBlockedSpamCount: Int = 0
)

data class MapPin(
    val id: String,
    val title: String,
    val subtitle: String,
    val lat: Double,
    val lon: Double,
    val geohash: String,
    val isGroup: Boolean,
    val isChannel: Boolean = false,
    val memberCount: Int = 1,
    val pubkey: String? = null,
    val ownerPubkey: String? = null,
    val avatarJson: String? = null,
    val avatarUrl: String? = null,
    val dialogKey: String? = null,
    val groupRelay: String? = null,
    val groupId: String? = null,
    val tags: List<String> = emptyList(),
    val likeCount: Int = 0,
    val isLikedByMe: Boolean = false,
    val lastActiveSec: Long = 0L
)

data class PublicPostItem(
    val id: String,
    val text: String,
    val authorPubkey: String,
    val authorName: String,
    val authorHandle: String,
    val avatarJson: String? = null,
    val avatarUrl: String? = null,
    val sourceLabel: String,
    val dialogKey: String,
    val tags: List<String> = emptyList(),
    val createdAt: Long = 0L,
    val isStory: Boolean = false,
    val isChannelPost: Boolean = false
)

sealed class UsernameAvailability {
    data object Idle : UsernameAvailability()
    data object Checking : UsernameAvailability()
    data class Available(val handle: String) : UsernameAvailability()
    data class Taken(val handle: String, val ownerPubkey: String) : UsernameAvailability()
    data class Invalid(val message: String) : UsernameAvailability()
}

class NostrRepository(private val context: Context) : RelayPoolListener {

    companion object {
        val DEFAULT_RELAYS = listOf(
            "wss://nos.lol",
            "wss://relay.damus.io",
            "wss://relay.primal.net",
            "wss://relay.snort.social",
            "wss://relay.nostr.net",
            "wss://offchain.pub"
        )
        const val DEFAULT_BLOSSOM_SERVER = "https://nostr.download"
        const val DEFAULT_GROUP_RELAY = "wss://groups.0xchat.com"
        const val MARIAGRAM_NETWORK_TAG = "mariagram"
        const val MARIAGRAM_SAFETY_NAMESPACE = "mariagram-safety"
        const val MARIAGRAM_CLIENT = "mariagram"
        private const val ISOLATION_MIGRATION_KV = "mariagram_network_isolation_v2"
        private const val KV_DELETED_PUBKEYS = "deleted_account_pubkeys"
        private const val KV_NSEC_BACKED_UP = "nsec_backed_up"
        private const val KV_PENDING_BACKUP_PROMPT = "pending_new_account_backup"
        private const val USERNAME_TAG_PREFIX = "mariagram-id-"
        private const val GROUP_USERNAME_TAG_PREFIX = "mariagram-gid-"
        const val DIRECTORY_TAG = "mariagram-dir"
        private const val DIRECTORY_CHANNEL_TAG = "mariagram-channel"
        const val MAP_EVENT_TAG = "mariagram-event"
        const val DIRECTORY_KIND = 30078
        private const val DIRECTORY_PAGE_SIZE = 15
        private const val KV_STRICT_MARIAGRAM_ONLY = "strict_mariagram_only"
        private const val KV_SAFE_VISUAL_MODE = "safe_visual_mode"
        private const val KV_MAP_EVENTS = "map_events_json"
        private const val KV_AUTO_RELAY_FAILOVER = "auto_relay_failover"
        private const val KV_RELAY_HEALTH_JSON = "relay_health_json"
        private const val KV_RELAY_CANDIDATES_JSON = "relay_candidates_json"
        private const val KV_RELAY_LAST_DISCOVERY_SEC = "relay_last_discovery_sec"
        private const val KV_TURN_CONFIG = "turn_config_json"
        private val USERNAME_REGEX = Regex("^[a-z0-9_]{4,24}$")
        private const val GIFT_WRAP_BACKDATE_SECONDS = 3L * 24 * 60 * 60
        private const val MAX_PROFILE_AUTHORS = 500
        private const val STORY_WINDOW_SECONDS = 48L * 3600L
        const val MAP_INACTIVITY_FADE_1_DAYS = 14L
        const val MAP_INACTIVITY_FADE_2_DAYS = 45L
        const val MAP_INACTIVITY_EXPIRE_DAYS = 90L
        const val MAP_INACTIVITY_EXPIRE_SEC = MAP_INACTIVITY_EXPIRE_DAYS * 86_400L

        fun isMapPinExpired(lastActiveSec: Long, nowSec: Long): Boolean {
            if (lastActiveSec <= 0L || nowSec <= lastActiveSec) return false
            return (nowSec - lastActiveSec) > MAP_INACTIVITY_EXPIRE_SEC
        }

        fun mapPinOpacity(lastActiveSec: Long, nowSec: Long): Float {
            if (lastActiveSec <= 0L || nowSec <= lastActiveSec) return 1.0f
            val ageDays = (nowSec - lastActiveSec) / 86_400L
            return when {
                ageDays <= MAP_INACTIVITY_FADE_1_DAYS -> 1.0f
                ageDays <= MAP_INACTIVITY_FADE_2_DAYS -> 0.72f
                ageDays <= MAP_INACTIVITY_EXPIRE_DAYS -> 0.42f
                else -> 0.0f
            }
        }

        fun isDeletedAccountName(name: String?): Boolean {
            val clean = name?.trim().orEmpty()
            return clean.equals("Deleted Account", ignoreCase = true) ||
                clean.equals("Deleted User", ignoreCase = true)
        }

        fun isDeletedProfile(profile: ProfileEntity?): Boolean {
            if (profile == null) return false
            return isDeletedAccountName(profile.name)
        }

        fun normalizeUsername(raw: String?): String =
            raw.orEmpty().trim().removePrefix("@").lowercase(Locale.US)

        fun isValidUsername(raw: String?): Boolean {
            val clean = normalizeUsername(raw)
            return USERNAME_REGEX.matches(clean)
        }

        fun usernameTag(cleanHandle: String): String = "$USERNAME_TAG_PREFIX$cleanHandle"
        fun groupUsernameTag(cleanHandle: String): String = "$GROUP_USERNAME_TAG_PREFIX$cleanHandle"

        fun formatDisplayHandle(username: String?, pubkey: String, nip05: String? = null): String {
            val clean = normalizeUsername(username)
            return when {
                isValidUsername(clean) -> "@$clean"
                !nip05.isNullOrBlank() -> nip05
                else -> Bech32.shortNpub(pubkey)
            }
        }

        fun buildRecoveryBackupText(
            nsec: String,
            npub: String,
            username: String?,
            displayName: String?
        ): String {
            val cleanHandle = normalizeUsername(username).takeIf { isValidUsername(it) }
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).format(Date())
            return buildString {
                appendLine("==============================================")
                appendLine("       MARIAGRAM RECOVERY KEY VAULT (NOSTR)   ")
                appendLine("==============================================")
                appendLine("Created / Exported: $timestamp")
                if (!displayName.isNullOrBlank()) appendLine("Display Name: $displayName")
                if (cleanHandle != null) appendLine("Mariagram ID: @$cleanHandle")
                appendLine("Public ID (npub): $npub")
                appendLine()
                appendLine("SECRET RECOVERY KEY (nsec) — KEEP STRICTLY PRIVATE:")
                appendLine(nsec)
                appendLine()
                appendLine("CRITICAL SECURITY WARNING:")
                appendLine("• Mariagram has NO central server or password reset.")
                appendLine("• Anyone with your nsec has full control of your account.")
                appendLine("• If you lose this device or uninstall without this nsec,")
                appendLine("  your account is permanently unrecoverable.")
                appendLine("• Store this file in an encrypted vault or offline storage.")
                appendLine("==============================================")
            }
        }

        fun dmDialogKey(pubkey: String): String = "dm:$pubkey"
        fun groupChatKey(relay: String, groupId: String): String = "$relay'$groupId"
        fun groupDialogKey(chatKey: String): String = "group:$chatKey"
        fun isGroupDialog(dialogKey: String): Boolean = dialogKey.startsWith("group:")
        fun extractDmPubkey(dialogKey: String): String? =
            if (dialogKey.startsWith("dm:")) dialogKey.removePrefix("dm:") else null
        fun extractGroupChatKey(dialogKey: String): String? =
            if (dialogKey.startsWith("group:")) dialogKey.removePrefix("group:") else null

        fun userFlagKey(pubkey: String): String = "user:$pubkey"
        fun groupFlagKey(chatKey: String): String = "group:$chatKey"
        fun messageFlagKey(eventId: String): String = "msg:$eventId"
        fun storyFlagKey(eventId: String): String = "story:$eventId"
        fun botFlagKey(botId: String): String = "bot:$botId"

        internal fun isMariagramProfileEvent(event: NostrEvent, meta: JSONObject): Boolean {
            return MariagramEnvelope.verifyPublicProof(event) == EnvelopeVerification.VERIFIED
        }

        internal fun isMariagramReportEvent(event: NostrEvent): Boolean {
            return MariagramEnvelope.verifyPublicProof(event) == EnvelopeVerification.VERIFIED &&
                event.tags.any { it.size >= 2 && it[0] == "L" && it[1] == MARIAGRAM_SAFETY_NAMESPACE }
        }

        internal fun isMariagramAuditEvent(event: NostrEvent): Boolean {
            return MariagramEnvelope.verifyPublicProof(event) == EnvelopeVerification.VERIFIED &&
                event.tags.any { it.size >= 2 && it[0] == "L" && it[1] == "mariagram-audit" }
        }

        internal fun isMariagramStoryEvent(event: NostrEvent): Boolean {
            return MariagramEnvelope.verifyPublicProof(event) == EnvelopeVerification.VERIFIED &&
                event.tags.any { it.size >= 2 && it[0] == "t" && it[1] == "mariagram-story" }
        }

        internal fun isMariagramGeoEvent(event: NostrEvent): Boolean {
            return MariagramEnvelope.verifyPublicProof(event) == EnvelopeVerification.VERIFIED &&
                event.tags.any {
                    it.size >= 2 && (
                        it[0] == "t" && (it[1] == "mariagram-map" || it[1] == "mariagram-group" || it[1] == MARIAGRAM_NETWORK_TAG)
                        )
                }
        }

        internal fun isMariagramGroupDirectoryEvent(event: NostrEvent): Boolean {
            return MariagramEnvelope.verifyPublicProof(event) == EnvelopeVerification.VERIFIED
        }

        internal fun resolveGroupTargetRelays(groupRelay: String, activeRelays: List<String>): List<String> {
            return (listOf(groupRelay) + activeRelays)
                .mapNotNull { RelayPool.normalizeRelayUrl(it) }
                .distinct()
        }

        fun parseTagsInput(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(',', ' ', '\n', ';')
                .map { it.trim().removePrefix("#").lowercase(Locale.US).replace(Regex("[^a-z0-9_-]"), "") }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(15)
        }

        fun serializeTags(tags: List<String>): String =
            tags.map { it.trim().removePrefix("#").lowercase(Locale.US) }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(15)
                .joinToString(",")

        fun extractTagsFromEvent(text: String?, eventTags: List<List<String>>): List<String> {
            val fromT = eventTags
                .filter { it.size >= 2 && it[0] == "t" }
                .map { it[1] }
            val fromHash = if (!text.isNullOrBlank()) {
                Regex("#([a-zA-Z0-9_-]{2,32})").findAll(text).map { it.groupValues[1] }.toList()
            } else {
                emptyList()
            }
            return (fromT + fromHash)
                .map { it.trim().removePrefix("#").lowercase(Locale.US) }
                .filter {
                    it.isNotEmpty() &&
                        it != MARIAGRAM_NETWORK_TAG &&
                        it != MARIAGRAM_SAFETY_NAMESPACE &&
                        it != "mariagram-audit" &&
                        it != "mariagram-bot" &&
                        it != "mariagram-map" &&
                        it != "mariagram-group" &&
                        it != "mariagram-story" &&
                        it != DIRECTORY_TAG &&
                        it != DIRECTORY_CHANNEL_TAG &&
                        !it.startsWith(USERNAME_TAG_PREFIX) &&
                        !it.startsWith(GROUP_USERNAME_TAG_PREFIX)
                }
                .distinct()
                .take(15)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val db = MariagramDatabase.getInstance(context)
    private val keyStore = NostrKeyStore(context)
    private val accountVaultStore = com.example.nostr.AccountVaultStore(context)
    private val _savedAccounts = MutableStateFlow<List<com.example.nostr.SavedAccount>>(emptyList())
    val savedAccounts: StateFlow<List<com.example.nostr.SavedAccount>> = _savedAccounts.asStateFlow()
    private val _transportConfig = MutableStateFlow(ResilientTransportConfig())
    val transportConfig: StateFlow<ResilientTransportConfig> = _transportConfig.asStateFlow()

    @Volatile
    private var okHttp: OkHttpClient = ResilientHttpFactory.buildClient(_transportConfig.value)
    private val relayPool = RelayPool(okHttp, this)
    private val blossom = BlossomClient(okHttp)
    private val mediaCacheDir = File(context.cacheDir, "nostr_media").apply { mkdirs() }

    private val _meshRelayEnabled = MutableStateFlow(true)
    val meshRelayEnabled: StateFlow<Boolean> = _meshRelayEnabled.asStateFlow()

    private val _coverBridgeEnabled = MutableStateFlow(false)
    val coverBridgeEnabled: StateFlow<Boolean> = _coverBridgeEnabled.asStateFlow()

    private val _bleMeshEnabled = MutableStateFlow(false)
    val bleMeshEnabled: StateFlow<Boolean> = _bleMeshEnabled.asStateFlow()

    private val _meshServerStats = MutableStateFlow(MeshServerStats())
    val meshServerStats: StateFlow<MeshServerStats> = _meshServerStats.asStateFlow()

    private val meshDiscovery = MeshDiscoveryManager(context)
    val discoveredMeshPeers: StateFlow<List<DiscoveredMeshPeer>> = meshDiscovery.peers

    private val bleMesh = BleMeshTransport(context)
    val bleMeshStatus: StateFlow<String> = bleMesh.bleStatus
    val bleSyncCount: StateFlow<Int> = bleMesh.bleSyncCount

    private val meshServer = MeshMicroRelayServer(
        loadActiveIds = { db.meshCapsuleDao().getActiveIds(NostrEvent.unixNow()) },
        loadSyncCapsules = { limit -> db.meshCapsuleDao().getForSync(limit, NostrEvent.unixNow()) },
        loadCapsulesByIds = { ids -> ids.mapNotNull { db.meshCapsuleDao().getById(it) } },
        onBlindEventReceived = { ev, hop -> ingestBlindMeshEvent(ev, hop) },
        isBridgeModeEnabled = { _coverBridgeEnabled.value && hasConnectedUpstreamRelay() }
    )

    private val _selfPubkey = MutableStateFlow<String?>(null)
    val selfPubkey: StateFlow<String?> = _selfPubkey.asStateFlow()

    private val _initialized = MutableStateFlow(false)
    val initialized: StateFlow<Boolean> = _initialized.asStateFlow()

    private val _relays = MutableStateFlow(DEFAULT_RELAYS)
    val relays: StateFlow<List<String>> = _relays.asStateFlow()

    private val _blossomServer = MutableStateFlow(DEFAULT_BLOSSOM_SERVER)
    val blossomServer: StateFlow<String> = _blossomServer.asStateFlow()

    private val _groupRelay = MutableStateFlow(DEFAULT_GROUP_RELAY)
    val groupRelay: StateFlow<String> = _groupRelay.asStateFlow()

    private val _darkTheme = MutableStateFlow(true)
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val _passcode = MutableStateFlow<String?>(null)
    val passcode: StateFlow<String?> = _passcode.asStateFlow()

    private val _hideReportedContent = MutableStateFlow(true)
    val hideReportedContent: StateFlow<Boolean> = _hideReportedContent.asStateFlow()

    private val _dmSpamShield = MutableStateFlow(true)
    val dmSpamShield: StateFlow<Boolean> = _dmSpamShield.asStateFlow()

    private val _strictMariagramOnly = MutableStateFlow(true)
    val strictMariagramOnly: StateFlow<Boolean> = _strictMariagramOnly.asStateFlow()

    private val _directoryLoading = MutableStateFlow(false)
    val directoryLoading: StateFlow<Boolean> = _directoryLoading.asStateFlow()

    private val _directoryHasMore = MutableStateFlow(true)
    val directoryHasMore: StateFlow<Boolean> = _directoryHasMore.asStateFlow()

    @Volatile
    private var oldestDirectoryCursorSec: Long = 0L

    private val _appLanguage = MutableStateFlow(com.example.ui.theme.LocaleHelper.getSavedLanguage(context))
    val appLanguage: StateFlow<String> = _appLanguage.asStateFlow()

    private val _chatFolders = MutableStateFlow(ChatFolderDefaults.defaultFolders())
    val chatFolders: StateFlow<List<ChatFolderConfig>> = _chatFolders.asStateFlow()

    private val _safeVisualMode = MutableStateFlow(com.example.safety.SafeVisualMode.BALANCED)
    val safeVisualMode: StateFlow<com.example.safety.SafeVisualMode> = _safeVisualMode.asStateFlow()

    private val _mapEvents = MutableStateFlow<List<MapEventPin>>(emptyList())
    val mapEvents: StateFlow<List<MapEventPin>> = _mapEvents.asStateFlow()

    private val _relayFailoverStatus = MutableStateFlow(com.example.nostr.RelayFailoverStatus())
    val relayFailoverStatus: StateFlow<com.example.nostr.RelayFailoverStatus> = _relayFailoverStatus.asStateFlow()

    private val _turnConfig = MutableStateFlow(com.example.call.TurnConfig())
    val turnConfig: StateFlow<com.example.call.TurnConfig> = _turnConfig.asStateFlow()

    private val _turnProbeStatus = MutableStateFlow(com.example.call.TurnProbeStatus())
    val turnProbeStatus: StateFlow<com.example.call.TurnProbeStatus> = _turnProbeStatus.asStateFlow()

    private val _incomingCallSignals = kotlinx.coroutines.flow.MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 32)
    val incomingCallSignals: kotlinx.coroutines.flow.SharedFlow<Pair<String, String>> = _incomingCallSignals

    private val relayHealthMap = java.util.concurrent.ConcurrentHashMap<String, com.example.nostr.RelayHealthRecord>()
    private val discoveredRelayCandidates = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    @Volatile private var autoRelayFailoverEnabled: Boolean = true
    @Volatile private var lastRelayDiscoverySec: Long = 0L
    @Volatile private var lastRelayHealSec: Long = 0L
    @Volatile private var relayHealRunning: Boolean = false
    @Volatile private var networkCallbackRegistered: Boolean = false
    @Volatile private var lastKnownConnectedRelays: Int = 0
    @Volatile private var isAppInForeground: Boolean = true
    @Volatile private var activeDialogKey: String? = null
    @Volatile private var reactionLedgerLoaded: Boolean = false
    private val reactionLedger = java.util.concurrent.ConcurrentHashMap<String, java.util.concurrent.ConcurrentHashMap<String, MutableSet<String>>>()
    private val appliedLikeEventIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private var connectivityCallback: ConnectivityManager.NetworkCallback? = null
    private val pendingGroupEventRelays = ConcurrentHashMap<String, String>()
    private val acceptedGroupEvents = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private var relayWatchdogJob: kotlinx.coroutines.Job? = null

    private val _nsecBackedUp = MutableStateFlow(true)
    val nsecBackedUp: StateFlow<Boolean> = _nsecBackedUp.asStateFlow()

    private val _needsNsecBackupPrompt = MutableStateFlow(false)
    val needsNsecBackupPrompt: StateFlow<Boolean> = _needsNsecBackupPrompt.asStateFlow()

    private val _acceptedDmPubkeys = MutableStateFlow<Set<String>>(emptySet())
    private val _deletedPubkeys = MutableStateFlow<Set<String>>(emptySet())

    private val _discoveredGeoGroups = MutableStateFlow<Map<String, MapPin>>(emptyMap())
    private val _userLocation = MutableStateFlow<Pair<Double, Double>?>(null)
    val userLocation: StateFlow<Pair<Double, Double>?> = _userLocation.asStateFlow()

    private val _nowSec = MutableStateFlow(NostrEvent.unixNow())
    val nowSec: StateFlow<Long> = _nowSec.asStateFlow()

    private val _actionNotice = MutableStateFlow<String?>(null)
    val actionNotice: StateFlow<String?> = _actionNotice.asStateFlow()

    val relayStatuses: StateFlow<List<RelayStatus>> = relayPool.relayStatuses
    val meshCapsuleCount: Flow<Int> = db.meshCapsuleDao().observeCount()
    val pendingUpstreamCapsuleCount: Flow<Int> = db.meshCapsuleDao().observePendingUpstreamCount()

    private val lookupChannels = ConcurrentHashMap<String, Channel<NostrEvent>>()
    private val lookupEoseCounts = ConcurrentHashMap<String, AtomicInteger>()

    @Volatile
    private var latestCollectiveSnapshot: CollectiveSnapshot = CollectiveSnapshot()

    val collectiveSnapshot: Flow<CollectiveSnapshot> = combine(
        db.networkReportDao().observeAll(),
        db.communityAuditVoteDao().observeAll()
    ) { reports, votes ->
        CollectiveIntelligence.analyze(reports, votes).also { latestCollectiveSnapshot = it }
    }

    private val subscribedProfileAuthors = linkedSetOf<String>()

    @Volatile
    private var secretBytes: ByteArray? = null

    private val dialogBaseFlow: Flow<List<DialogItem>> = combine(
        db.messageDao().observeDialogSummaries(),
        db.profileDao().observeAll(),
        db.groupDao().observeAll(),
        db.dialogStateDao().observeAll(),
        _selfPubkey
    ) { summaries, profiles, groups, states, selfPub ->
        val profileMap = profiles.associateBy { it.pubkey }
        val groupMap = groups.associateBy { it.chatKey }
        val stateMap = states.associateBy { it.dialogKey }

        val fromMessages = summaries.map { row ->
            val st = stateMap[row.dialogKey]
            if (isGroupDialog(row.dialogKey)) {
                val chatKey = extractGroupChatKey(row.dialogKey).orEmpty()
                val grp = groupMap[chatKey]
                DialogItem(
                    dialogKey = row.dialogKey,
                    title = grp?.name?.takeIf { it.isNotBlank() } ?: grp?.groupId ?: chatKey,
                    subtitle = grp?.username?.takeIf { !grp.isPrivate && isValidUsername(it) }?.let { "@$it" }
                        ?: grp?.relay?.removePrefix("wss://") ?: "Group",
                    avatarUrl = grp?.picture,
                    isGroup = true,
                    isChannel = grp?.isChannel == true,
                    isSavedMessages = false,
                    pubkeyOrGroupId = chatKey,
                    lastText = row.lastText,
                    lastDateSec = row.lastDateSec,
                    lastOutgoing = row.lastOutgoing,
                    hasMedia = row.lastMediaId != null,
                    unreadCount = row.unreadCount,
                    isPinned = st?.isPinned == true,
                    isArchived = st?.isArchived == true,
                    isMuted = st?.isMuted == true,
                    isSecretChat = st?.isSecretChat == true,
                    draftText = st?.draftText.orEmpty(),
                    pinnedAt = st?.pinnedAt ?: 0L
                )
            } else {
                val pub = extractDmPubkey(row.dialogKey).orEmpty()
                val isSaved = selfPub != null && pub == selfPub
                val prof = profileMap[pub]
                DialogItem(
                    dialogKey = row.dialogKey,
                    title = if (isSaved) "Saved Messages" else (prof?.name?.takeIf { it.isNotBlank() } ?: formatDisplayHandle(prof?.username, pub)),
                    subtitle = if (isSaved) "Encrypted personal notes" else formatDisplayHandle(prof?.username, pub, prof?.nip05),
                    avatarUrl = if (isSaved) null else prof?.picture,
                    avatarJson = if (isSaved) null else prof?.avatarJson,
                    isGroup = false,
                    isChannel = false,
                    isSavedMessages = isSaved,
                    pubkeyOrGroupId = pub,
                    lastText = row.lastText,
                    lastDateSec = row.lastDateSec,
                    lastOutgoing = row.lastOutgoing,
                    hasMedia = row.lastMediaId != null,
                    unreadCount = row.unreadCount,
                    isPinned = st?.isPinned == true,
                    isArchived = st?.isArchived == true,
                    isMuted = st?.isMuted == true,
                    isSecretChat = st?.isSecretChat == true,
                    draftText = st?.draftText.orEmpty(),
                    pinnedAt = st?.pinnedAt ?: 0L
                )
            }
        }
        val existingKeys = fromMessages.map { it.dialogKey }.toSet()
        val emptyGroups = groups
            .filter { it.isJoined && groupDialogKey(it.chatKey) !in existingKeys }
            .map { grp ->
                val dKey = groupDialogKey(grp.chatKey)
                val st = stateMap[dKey]
                DialogItem(
                    dialogKey = dKey,
                    title = grp.name?.takeIf { it.isNotBlank() } ?: grp.groupId,
                    subtitle = grp.username?.takeIf { !grp.isPrivate && isValidUsername(it) }?.let { "@$it" }
                        ?: grp.relay.removePrefix("wss://"),
                    avatarUrl = grp.picture,
                    isGroup = true,
                    isChannel = grp.isChannel,
                    isSavedMessages = false,
                    pubkeyOrGroupId = grp.chatKey,
                    lastText = if (grp.isChannel) "Channel created" else "Joined group",
                    lastDateSec = 0L,
                    lastOutgoing = false,
                    hasMedia = false,
                    unreadCount = 0,
                    isPinned = st?.isPinned == true,
                    isArchived = st?.isArchived == true,
                    isMuted = st?.isMuted == true,
                    isSecretChat = st?.isSecretChat == true,
                    draftText = st?.draftText.orEmpty(),
                    pinnedAt = st?.pinnedAt ?: 0L
                )
            }
        (fromMessages + emptyGroups).sortedWith(
            compareByDescending<DialogItem> { it.isPinned }
                .thenByDescending { it.pinnedAt }
                .thenByDescending { it.lastDateSec }
        )
    }

    private fun isDmTrusted(
        pubkey: String,
        selfPub: String?,
        profile: ProfileEntity?,
        hasOutgoing: Boolean,
        item: DialogItem,
        acceptedPubkeys: Set<String>
    ): Boolean {
        if (selfPub != null && pubkey == selfPub) return true
        if (profile?.isContact == true) return true
        if (hasOutgoing) return true
        if (pubkey in acceptedPubkeys) return true
        if (item.isPinned || item.isSecretChat || item.draftText.isNotBlank()) return true
        return false
    }

    private data class ShieldConfig(
        val hideReported: Boolean,
        val spamShield: Boolean,
        val acceptedDms: Set<String>,
        val selfPub: String?
    )

    private val shieldConfigFlow = combine(
        _hideReportedContent,
        _dmSpamShield,
        _acceptedDmPubkeys,
        _selfPubkey
    ) { hideReported, spamShield, acceptedDms, selfPub ->
        ShieldConfig(hideReported, spamShield, acceptedDms, selfPub)
    }

    private val dialogClassificationFlow: Flow<ClassifiedDialogs> = combine(
        dialogBaseFlow,
        db.moderationDao().observeAll(),
        db.profileDao().observeAll(),
        db.messageDao().observeDialogsWithOutgoing(),
        shieldConfigFlow
    ) { items, flags, profiles, outgoingDialogs, cfg ->
        val (hideReported, spamShield, acceptedDms, selfPub) = cfg
        val flagMap = flags.associateBy { it.targetKey }
        val profileMap = profiles.associateBy { it.pubkey }
        val outgoingSet = outgoingDialogs.toSet()

        val trusted = mutableListOf<DialogItem>()
        val requests = mutableListOf<DialogItem>()
        val spamList = mutableListOf<DialogItem>()

        for (item in items) {
            if (item.isSavedMessages) {
                trusted.add(item.copy(isTrusted = true))
                continue
            }
            if (item.isGroup) {
                val flag = flagMap[groupFlagKey(item.pubkeyOrGroupId)]
                if (hideReported && flag?.isReported == true) continue
                trusted.add(item.copy(isTrusted = true))
                continue
            }

            val pub = item.pubkeyOrGroupId
            val flag = flagMap[userFlagKey(pub)]
            if (hideReported && flag?.isReported == true) continue

            val prof = profileMap[pub]
            val itemTrusted = isDmTrusted(
                pubkey = pub,
                selfPub = selfPub,
                profile = prof,
                hasOutgoing = item.dialogKey in outgoingSet,
                item = item,
                acceptedPubkeys = acceptedDms
            )

            if (!spamShield) {
                trusted.add(item.copy(isTrusted = itemTrusted))
            } else if (itemTrusted) {
                trusted.add(item.copy(isTrusted = true))
            } else {
                val verdict = DmSpamShield.classify(
                    text = item.lastText,
                    senderName = prof?.name,
                    senderAbout = prof?.about,
                    hasMedia = item.hasMedia
                )
                if (flag?.targetType == "SPAM_AUTO" || verdict.risk == DmSpamRisk.SPAM_SCAM) {
                    val reason = flag?.reportReason?.takeIf { it.isNotBlank() } ?: verdict.reason
                    spamList.add(item.copy(isTrusted = false, spamReason = reason))
                } else {
                    requests.add(item.copy(isTrusted = false))
                }
            }
        }

        val spamDialogKeys = spamList.map { it.dialogKey }.toSet()
        val droppedOnlyCount = flags.count {
            it.targetType == "SPAM_AUTO" && dmDialogKey(it.targetKey.removePrefix("user:")) !in spamDialogKeys
        }

        ClassifiedDialogs(
            trustedDialogs = trusted,
            messageRequests = requests,
            blockedSpamDialogs = spamList,
            autoBlockedSpamCount = spamList.size + droppedOnlyCount
        )
    }

    val dialogs: Flow<List<DialogItem>> = dialogClassificationFlow.map { it.trustedDialogs }
    val messageRequests: Flow<List<DialogItem>> = dialogClassificationFlow.map { it.messageRequests }
    val blockedSpamDialogs: Flow<List<DialogItem>> = dialogClassificationFlow.map { it.blockedSpamDialogs }
    val blockedSpamCount: Flow<Int> = dialogClassificationFlow.map { it.autoBlockedSpamCount }

    val mapPins: Flow<List<MapPin>> = combine(
        db.profileDao().observeAll(),
        db.groupDao().observeAll(),
        _discoveredGeoGroups,
        db.moderationDao().observeAll(),
        _hideReportedContent,
        db.messageDao().observeDialogSummaries(),
        _deletedPubkeys
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val profiles = arr[0] as List<ProfileEntity>
        @Suppress("UNCHECKED_CAST")
        val groups = arr[1] as List<GroupEntity>
        @Suppress("UNCHECKED_CAST")
        val geoRooms = arr[2] as Map<String, MapPin>
        @Suppress("UNCHECKED_CAST")
        val flags = arr[3] as List<ModerationFlagEntity>
        val hideReported = arr[4] as Boolean
        @Suppress("UNCHECKED_CAST")
        val summaries = arr[5] as List<DialogSummaryRow>
        @Suppress("UNCHECKED_CAST")
        val deletedSet = arr[6] as Set<String>

        val now = NostrEvent.unixNow()
        val flagMap = flags.associateBy { it.targetKey }
        val lastMsgByDialog = summaries.associate { it.dialogKey to it.lastDateSec }

        fun isBlocked(key: String): Boolean {
            val f = flagMap[key] ?: return false
            return f.isHidden || (hideReported && f.isReported)
        }
        val userPins = profiles.mapNotNull { p ->
            val lat = p.latitude
            val lon = p.longitude
            val gh = p.geohash
            if (lat != null && lon != null && gh != null &&
                p.pubkey !in deletedSet &&
                !isDeletedProfile(p) &&
                !isMapPinExpired(p.updatedAt, now) &&
                (p.isMariagramUser || p.isContact || p.pubkey == _selfPubkey.value) &&
                !isBlocked(userFlagKey(p.pubkey))
            ) {
                MapPin(
                    id = "user:${p.pubkey}",
                    title = p.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(p.pubkey),
                    subtitle = p.about?.takeIf { it.isNotBlank() } ?: p.nip05 ?: "Mariagram User",
                    lat = lat,
                    lon = lon,
                    geohash = gh,
                    isGroup = false,
                    pubkey = p.pubkey,
                    ownerPubkey = p.pubkey,
                    avatarJson = p.avatarJson,
                    avatarUrl = p.picture,
                    dialogKey = dmDialogKey(p.pubkey),
                    tags = parseTagsInput(p.tags),
                    likeCount = p.likeCount,
                    isLikedByMe = p.isLikedByMe,
                    lastActiveSec = p.updatedAt
                )
            } else {
                null
            }
        }
        val localGroupPins = groups.mapNotNull { g ->
            val lat = g.latitude
            val lon = g.longitude
            val gh = g.geohash
            val lastActive = lastMsgByDialog[groupDialogKey(g.chatKey)] ?: 0L
            if (lat != null && lon != null && gh != null &&
                !g.isPrivate &&
                !isMapPinExpired(lastActive, now) &&
                (g.isJoined || g.isMariagramGroup) &&
                !isBlocked(groupFlagKey(g.chatKey))
            ) {
                MapPin(
                    id = "group:${g.chatKey}",
                    title = g.name?.takeIf { it.isNotBlank() } ?: g.groupId,
                    subtitle = "${g.memberCount} members • ${g.relay.removePrefix("wss://")}",
                    lat = lat,
                    lon = lon,
                    geohash = gh,
                    isGroup = true,
                    isChannel = g.isChannel,
                    memberCount = g.memberCount,
                    ownerPubkey = g.ownerPubkey,
                    avatarUrl = g.picture,
                    dialogKey = groupDialogKey(g.chatKey),
                    groupRelay = g.relay,
                    groupId = g.groupId,
                    tags = parseTagsInput(g.tags),
                    likeCount = g.likeCount,
                    isLikedByMe = g.isLikedByMe,
                    lastActiveSec = lastActive
                )
            } else {
                null
            }
        }
        val remoteGeoPins = geoRooms.values.filter { pin ->
            val cKey = pin.groupRelay?.let { r -> pin.groupId?.let { id -> groupChatKey(r, id) } }
            val ownerDeleted = pin.ownerPubkey != null && pin.ownerPubkey in deletedSet
            !ownerDeleted &&
                !isMapPinExpired(pin.lastActiveSec, now) &&
                (cKey == null || !isBlocked(groupFlagKey(cKey)))
        }
        (localGroupPins + remoteGeoPins + userPins).distinctBy { it.id }
    }

    val publicPosts: Flow<List<PublicPostItem>> = combine(
        db.storyDao().observeRecent(0L),
        db.messageDao().observeGroupTextMessages(),
        db.groupDao().observeAll(),
        db.profileDao().observeAll(),
        _deletedPubkeys
    ) { stories, groupMsgs, groups, profiles, deletedSet ->
        val profileMap = profiles.associateBy { it.pubkey }
        val publicGroupMap = groups.filter { !it.isPrivate && (it.isJoined || it.isMariagramGroup) }.associateBy { it.chatKey }
        val items = mutableListOf<PublicPostItem>()

        stories.filter { it.pubkey !in deletedSet && !isDeletedProfile(profileMap[it.pubkey]) }.forEach { s ->
            val prof = profileMap[s.pubkey]
            if (!DmSpamShield.isExplicitOrUnsafe(s.text, prof?.name)) {
                items.add(
                    PublicPostItem(
                        id = "story:${s.eventId}",
                        text = s.text,
                        authorPubkey = s.pubkey,
                        authorName = prof?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(s.pubkey),
                        authorHandle = formatDisplayHandle(prof?.username, s.pubkey, prof?.nip05),
                        avatarJson = prof?.avatarJson,
                        avatarUrl = prof?.picture,
                        sourceLabel = "Story",
                        dialogKey = dmDialogKey(s.pubkey),
                        tags = extractTagsFromEvent(s.text, emptyList()),
                        createdAt = s.createdAt,
                        isStory = true
                    )
                )
            }
        }

        groupMsgs.forEach { m ->
            val chatKey = extractGroupChatKey(m.dialogKey) ?: return@forEach
            val grp = publicGroupMap[chatKey] ?: return@forEach
            if (m.senderPubkey in deletedSet || isDeletedProfile(profileMap[m.senderPubkey])) return@forEach
            if (DmSpamShield.isExplicitOrUnsafe(m.text, grp.name)) return@forEach
            val prof = profileMap[m.senderPubkey]
            items.add(
                PublicPostItem(
                    id = "post:${m.eventId}",
                    text = m.text,
                    authorPubkey = m.senderPubkey,
                    authorName = prof?.name?.takeIf { it.isNotBlank() } ?: grp.name ?: Bech32.shortNpub(m.senderPubkey),
                    authorHandle = grp.username?.takeIf { isValidUsername(it) }?.let { "@$it" } ?: formatDisplayHandle(prof?.username, m.senderPubkey),
                    avatarJson = if (grp.isChannel) null else prof?.avatarJson,
                    avatarUrl = if (grp.isChannel) grp.picture else prof?.picture,
                    sourceLabel = grp.name?.takeIf { it.isNotBlank() } ?: if (grp.isChannel) "Channel" else "Public Group",
                    dialogKey = m.dialogKey,
                    tags = (extractTagsFromEvent(m.text, emptyList()) + parseTagsInput(grp.tags)).distinct(),
                    createdAt = m.dateSec,
                    isChannelPost = grp.isChannel
                )
            )
        }

        items.sortedByDescending { it.createdAt }.take(120)
    }

    fun observeContacts(): Flow<List<ProfileEntity>> = combine(
        db.profileDao().observeContacts(),
        _deletedPubkeys
    ) { contacts, deletedSet ->
        contacts.filter { it.pubkey !in deletedSet && !isDeletedProfile(it) }
    }

    fun observeAllProfiles(): Flow<List<ProfileEntity>> = combine(
        db.profileDao().observeAll(),
        _deletedPubkeys
    ) { profiles, deletedSet ->
        profiles.filter { it.pubkey !in deletedSet && !isDeletedProfile(it) }
    }
    fun observeAllGroups(): Flow<List<GroupEntity>> = db.groupDao().observeAll()
    fun observeModerationFlags(): Flow<List<ModerationFlagEntity>> = db.moderationDao().observeAll()
    fun observeQuarantinedMessages(): Flow<List<MessageEntity>> = db.messageDao().observeQuarantinedMessages()
    fun observeQuarantinedCountForDialog(dialogKey: String): Flow<Int> =
        db.messageDao().observeQuarantinedCountForDialog(dialogKey)
    fun observeProfile(pubkey: String): Flow<ProfileEntity?> = db.profileDao().observeByPubkey(pubkey)
    fun observeGroup(chatKey: String): Flow<GroupEntity?> = db.groupDao().observeGroup(chatKey)
    fun observeGroupMembers(chatKey: String): Flow<List<String>> = db.groupDao().observeMembers(chatKey)
    fun observeGroupMemberEntities(chatKey: String): Flow<List<GroupMemberEntity>> = db.groupDao().observeMemberEntities(chatKey)
    fun observeBots(): Flow<List<BotAppEntity>> = db.botAppDao().observeAll()
    fun observeMessages(dialogKey: String): Flow<List<MessageEntity>> = combine(
        db.messageDao().observeMessages(dialogKey, NostrEvent.unixNow()),
        db.moderationDao().observeAll(),
        _hideReportedContent,
        _selfPubkey
    ) { msgs, flags, hideReported, selfPub ->
        if (!hideReported) {
            msgs
        } else {
            val reportedKeys = flags.filter { it.isReported }.map { it.targetKey }.toSet()
            msgs.filter { msg ->
                val msgKey = messageFlagKey(msg.eventId)
                val senderKey = userFlagKey(msg.senderPubkey)
                msgKey !in reportedKeys && (msg.senderPubkey == selfPub || senderKey !in reportedKeys)
            }
        }
    }
    fun observeDialogState(dialogKey: String): Flow<DialogStateEntity?> = db.dialogStateDao().observeOne(dialogKey)
    fun observeStories(): Flow<List<StoryEntity>> =
        db.storyDao().observeRecent(NostrEvent.unixNow() - STORY_WINDOW_SECONDS)
    fun observeMediaMap(): Flow<Map<String, MediaEntity>> =
        combine(db.mediaDao().observeAll(), _selfPubkey) { list, _ -> list.associateBy { it.mediaId } }

    fun clearActionNotice() {
        _actionNotice.value = null
    }

    fun start() {
        scope.launch {
            loadConfigFromDb()
            db.messageDao().purgeExpired(NostrEvent.unixNow())
            val savedSecret = keyStore.load()
            if (savedSecret != null) {
                val secBytes = Bech32.fromHex(savedSecret)
                val pubHex = NostrCrypto.derivePublicKeyHex(savedSecret)
                if (secBytes != null && pubHex != null) {
                    secretBytes = secBytes
                    relayPool.setIdentity(secBytes)
                    relayPool.setRelays(_relays.value)
                    _selfPubkey.value = pubHex
                    runOneTimeNetworkIsolationCleanup(pubHex)
                    ensureProfileExists(pubHex, markMariagram = true)
                    ensureStarterBots()
                    val activeProf = db.profileDao().getByPubkey(pubHex)
                    _savedAccounts.value = accountVaultStore.upsert(
                        com.example.nostr.SavedAccount(
                            pubkey = pubHex,
                            secretHex = savedSecret,
                            displayName = activeProf?.name.orEmpty(),
                            username = activeProf?.username.orEmpty(),
                            avatarJson = activeProf?.avatarJson
                        )
                    )
                    subscribeAll(pubHex)
                    registerNetworkCallback()
                    startRelayFailoverWatchdog()
                    startMeshSubsystems()
                    AuraStore.init(context)
                    AuraStore.recordAppActive(pubHex, NostrEvent.unixNow(), context)
                    refreshAuraSnapshots()
                }
            } else {
                _savedAccounts.value = accountVaultStore.loadAll()
            }
            _initialized.value = true
        }
        scope.launch {
            var tick = 0
            while (isActive) {
                delay(1000L)
                tick++
                val now = NostrEvent.unixNow()
                _nowSec.value = now
                if (_selfPubkey.value != null) {
                    runCatching {
                        db.messageDao().purgeExpired(now)
                        dispatchDueScheduledMessages(now)
                    }
                    if (tick % 12 == 0) {
                        runCatching {
                            refreshAuraSnapshots()
                        }
                    }
                    if (tick % 20 == 0) {
                        runCatching {
                            runPeriodicMeshMaintenance(now)
                        }
                    }
                }
            }
        }
    }

    suspend fun refreshAuraSnapshots() = withContext(Dispatchers.IO) {
        val selfPub = _selfPubkey.value ?: return@withContext
        val now = NostrEvent.unixNow()
        AuraStore.init(context)
        AuraStore.recordAppActive(selfPub, now, context)

        val profiles = db.profileDao().getAll()
        val msgStats = db.messageDao().getAuraMessageStats().associateBy { it.pubkey }
        val storyStats = db.storyDao().getAuraStoryStats().associateBy { it.pubkey }
        val groups = db.groupDao().getAll()
        val bots = db.botAppDao().getAll()

        val contactsCount = profiles.count { it.isContact && it.pubkey != selfPub }
        val joinedGroupsCount = groups.count { it.isJoined }
        val ownedGroupsByPub = groups
            .filter { !it.ownerPubkey.isNullOrBlank() }
            .groupBy { it.ownerPubkey!! }
        val groupLikesByOwner = ownedGroupsByPub.mapValues { (_, list) ->
            list.sumOf { it.likeCount.coerceAtLeast(0) }
        }
        val userBots = bots.filter { !it.botId.startsWith("preset_") }
        val selfBotsCount = userBots.size
        val selfBotLikes = userBots.sumOf { it.likeCount.coerceAtLeast(0) }

        val candidatePubkeys = linkedSetOf<String>()
        candidatePubkeys.add(selfPub)
        profiles.forEach { if (it.pubkey.length == 64) candidatePubkeys.add(it.pubkey) }
        msgStats.keys.forEach { if (it.length == 64) candidatePubkeys.add(it) }
        storyStats.keys.forEach { if (it.length == 64) candidatePubkeys.add(it) }

        val profilesByPub = profiles.associateBy { it.pubkey }
        val computed = HashMap<String, AuraSnapshot>(candidatePubkeys.size)

        for (pub in candidatePubkeys) {
            val isSelf = pub == selfPub
            val prof = profilesByPub[pub]
            val msgRow = msgStats[pub]
            val storyRow = storyStats[pub]

            val earliestCandidate = listOfNotNull(
                msgRow?.firstSec?.takeIf { it > 0L },
                storyRow?.firstSec?.takeIf { it > 0L },
                prof?.updatedAt?.takeIf { it > 0L }
            ).minOrNull() ?: now

            val firstSeenSec = if (isSelf) {
                AuraStore.getFirstSeenSec(pub, earliestCandidate)
            } else {
                earliestCandidate
            }
            val ageDays = (((now - firstSeenSec).coerceAtLeast(0L)) / 86_400L).toInt()
            val ownedGroups = ownedGroupsByPub[pub]?.size ?: 0
            val groupLikes = groupLikesByOwner[pub] ?: 0
            val defaultSeedAvatar = AvatarConfig.fromSeed(pub).toJsonString()
            val avatarStr = prof?.avatarJson
            val hasCustomAvatar = if (isSelf) {
                AuraStore.isAvatarCustomized(pub) || (!avatarStr.isNullOrBlank() && avatarStr != defaultSeedAvatar)
            } else {
                !avatarStr.isNullOrBlank() && avatarStr != defaultSeedAvatar
            }
            val hasMapPin = prof?.latitude != null && prof.longitude != null

            val input = AuraInput(
                hasName = !prof?.name.isNullOrBlank(),
                hasBio = !prof?.about.isNullOrBlank(),
                hasUsername = !prof?.username.isNullOrBlank(),
                hasCustomAvatar = hasCustomAvatar,
                hasNip05OrRelays = !prof?.nip05.isNullOrBlank(),
                hasMapPin = hasMapPin,
                messagesSent = msgRow?.cnt ?: 0,
                profileLikesReceived = prof?.likeCount?.coerceAtLeast(0) ?: 0,
                storyLikesReceived = storyRow?.totalLikes?.coerceAtLeast(0) ?: 0,
                groupLikesReceived = groupLikes,
                botLikesReceived = if (isSelf) selfBotLikes else 0,
                storiesPosted = storyRow?.cnt ?: 0,
                groupsJoined = if (isSelf) joinedGroupsCount else 0,
                groupsOwned = ownedGroups,
                contactsCount = if (isSelf) contactsCount else 0,
                botsCreated = if (isSelf) selfBotsCount else 0,
                accountAgeDays = ageDays,
                streakDays = if (isSelf) AuraStore.getStreakDays(pub) else 0,
                nsecBackedUp = if (isSelf) _nsecBackedUp.value else false
            )

            val display = prof?.name?.takeIf { it.isNotBlank() }
                ?: prof?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
                ?: (pub.take(6) + "…" + pub.takeLast(4))

            computed[pub] = AuraEngine.compute(
                pubkey = pub,
                input = input,
                displayName = display,
                avatarJson = prof?.avatarJson,
                imageUrl = prof?.picture,
                includeSelfQuests = isSelf
            )
        }

        AuraStore.updateAll(selfPub, computed)
    }

    suspend fun setDarkTheme(dark: Boolean) = withContext(Dispatchers.IO) {
        _darkTheme.value = dark
        db.kvDao().put(KvEntity("dark_theme", dark.toString()))
    }

    suspend fun setHideReportedContent(enabled: Boolean) = withContext(Dispatchers.IO) {
        _hideReportedContent.value = enabled
        db.kvDao().put(KvEntity("hide_reported", enabled.toString()))
    }

    suspend fun setDmSpamShield(enabled: Boolean) = withContext(Dispatchers.IO) {
        _dmSpamShield.value = enabled
        db.kvDao().put(KvEntity("dm_spam_shield", enabled.toString()))
    }

    suspend fun setStrictMariagramOnly(enabled: Boolean) = withContext(Dispatchers.IO) {
        _strictMariagramOnly.value = enabled
        db.kvDao().put(KvEntity(KV_STRICT_MARIAGRAM_ONLY, enabled.toString()))
    }

    suspend fun requestPeerProfileIfNeeded(dialogKey: String) = withContext(Dispatchers.IO) {
        val pub = extractDmPubkey(dialogKey) ?: return@withContext
        val existing = db.profileDao().getByPubkey(pub)
        if (existing == null || existing.updatedAt == 0L || existing.name.isNullOrBlank()) {
            requestProfiles(listOf(pub))
        }
    }

    fun setAppLanguageSync(lang: String): String {
        val clean = com.example.ui.theme.LocaleHelper.saveLanguage(context, lang)
        _appLanguage.value = clean
        return clean
    }

    suspend fun setAppLanguage(lang: String) = withContext(Dispatchers.IO) {
        val clean = setAppLanguageSync(lang)
        db.kvDao().put(KvEntity("app_language", clean))
    }

    suspend fun saveChatFolders(folders: List<ChatFolderConfig>) = withContext(Dispatchers.IO) {
        val sanitized = ChatFolderDefaults.sanitize(folders)
        _chatFolders.value = sanitized
        db.kvDao().put(KvEntity("chat_folders_config", ChatFolderDefaults.encode(sanitized)))
    }

    suspend fun setSafeVisualMode(mode: com.example.safety.SafeVisualMode) = withContext(Dispatchers.IO) {
        _safeVisualMode.value = mode
        com.example.safety.MediaSafetyShield.setMode(mode)
        db.kvDao().put(KvEntity(KV_SAFE_VISUAL_MODE, mode.name))
    }

    suspend fun setAutoRelayFailover(enabled: Boolean) = withContext(Dispatchers.IO) {
        autoRelayFailoverEnabled = enabled
        db.kvDao().put(KvEntity(KV_AUTO_RELAY_FAILOVER, enabled.toString()))
        emitRelayFailoverStatus(if (enabled) "Auto-heal active" else "Auto-heal paused")
        if (enabled) {
            triggerRelayHealNow(forceDirectoryRefresh = false)
        }
    }

    suspend fun setTurnConfig(config: com.example.call.TurnConfig) = withContext(Dispatchers.IO) {
        _turnConfig.value = config
        db.kvDao().put(KvEntity(KV_TURN_CONFIG, config.toJsonString()))
    }

    fun testTurnServersNow(configOverride: com.example.call.TurnConfig? = null) {
        val target = configOverride ?: _turnConfig.value
        scope.launch {
            _turnProbeStatus.value = _turnProbeStatus.value.copy(
                isProbing = true,
                summary = "Testing TURN relays…"
            )
            _turnProbeStatus.value = com.example.call.IceServerProvider.probeTurnServers(target)
        }
    }

    private fun registerNetworkCallback() {
        if (networkCallbackRegistered) return
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                onNetworkOrForegroundAvailable(reason = "network-available")
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                if (hasInternet) {
                    val connected = relayPool.relayStatuses.value.count { it.state == RelayState.CONNECTED }
                    if (connected == 0) {
                        onNetworkOrForegroundAvailable(reason = "network-restored")
                    }
                }
            }
        }
        runCatching {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(req, cb)
            connectivityCallback = cb
            networkCallbackRegistered = true
        }
    }

    /** Called when the activity returns to the foreground so sleeping relays wake and DMs sync immediately. */
    fun onAppResumed() {
        isAppInForeground = true
        if (_selfPubkey.value == null) return
        onNetworkOrForegroundAvailable(reason = "app-resume")
    }

    fun onAppPaused() {
        isAppInForeground = false
    }

    fun setActiveDialogKey(key: String?) {
        activeDialogKey = key
    }

    private fun onNetworkOrForegroundAvailable(reason: String) {
        scope.launch {
            val pub = _selfPubkey.value ?: return@launch
            val connectedBefore = relayPool.relayStatuses.value.count { it.state == RelayState.CONNECTED }
            val woken = relayPool.reconnectDisconnected(resetBackoff = true, staleConnectingMs = 10_000L)
            if (connectedBefore > 0) {
                relayPool.refreshSubscriptions()
            }
            if (connectedBefore == 0 && !relayHealRunning && autoRelayFailoverEnabled) {
                emitRelayFailoverStatus("Reconnecting ($reason)…")
                healAndDiscoverRelays(forceDirectoryRefresh = false)
            } else if (woken > 0) {
                emitRelayFailoverStatus("Woke $woken relays ($reason)")
            }
            // Ensure DM/group/reaction subscriptions exist even if a relay just came back
            if (reason == "app-resume") {
                subscribeGroups()
                subscribeReactions(pub)
                if (pub.isNotBlank() && connectedBefore > 0) {
                    relayPool.refreshSubscriptions()
                }
            }
        }
    }

    fun startRelayFailoverWatchdog() {
        if (relayWatchdogJob?.isActive == true) return
        relayWatchdogJob = scope.launch {
            // Brief grace period for initial connections before probing backups
            delay(4_000L)
            while (true) {
                var nextDelayMs = 35_000L
                if (autoRelayFailoverEnabled && _selfPubkey.value != null) {
                    val now = NostrEvent.unixNow()
                    val connected = relayPool.relayStatuses.value.count { it.state == RelayState.CONNECTED }
                    val needsDiscovery = (now - lastRelayDiscoverySec) >= com.example.nostr.RelayFailoverEngine.DISCOVERY_INTERVAL_SEC ||
                        discoveredRelayCandidates.size < 10
                    if (connected == 0) {
                        relayPool.reconnectDisconnected(resetBackoff = true, staleConnectingMs = 12_000L)
                        healAndDiscoverRelays(forceDirectoryRefresh = needsDiscovery)
                        nextDelayMs = 10_000L
                    } else if (connected < com.example.nostr.RelayFailoverEngine.MIN_HEALTHY_RELAYS || needsDiscovery) {
                        relayPool.reconnectDisconnected(resetBackoff = true, staleConnectingMs = 15_000L)
                        healAndDiscoverRelays(forceDirectoryRefresh = needsDiscovery)
                        nextDelayMs = 18_000L
                    } else {
                        // Still gently recycle any single stuck/disconnected relay without waiting for a tap.
                        relayPool.reconnectDisconnected(resetBackoff = false, staleConnectingMs = 20_000L)
                        emitRelayFailoverStatus("Healthy ($connected connected)")
                        nextDelayMs = 35_000L
                    }
                }
                delay(nextDelayMs)
            }
        }
    }

    fun triggerRelayHealNow(forceDirectoryRefresh: Boolean = true) {
        scope.launch {
            relayPool.reconnectDisconnected(resetBackoff = true, staleConnectingMs = 10_000L)
            healAndDiscoverRelays(forceDirectoryRefresh = forceDirectoryRefresh)
        }
    }

    internal suspend fun healAndDiscoverRelays(forceDirectoryRefresh: Boolean) = withContext(Dispatchers.IO) {
        if (relayHealRunning) return@withContext
        relayHealRunning = true
        emitRelayFailoverStatus("Checking free relay directories & probing live backups…")
        try {
            val now = NostrEvent.unixNow()
            if (forceDirectoryRefresh || (now - lastRelayDiscoverySec) >= com.example.nostr.RelayFailoverEngine.DISCOVERY_INTERVAL_SEC) {
                val fresh = com.example.nostr.RelayFailoverEngine.fetchDirectoryRelays(okHttp)
                if (fresh.isNotEmpty()) {
                    discoveredRelayCandidates.addAll(fresh)
                    lastRelayDiscoverySec = now
                    db.kvDao().put(KvEntity(KV_RELAY_LAST_DISCOVERY_SEC, now.toString()))
                    db.kvDao().put(
                        KvEntity(
                            KV_RELAY_CANDIDATES_JSON,
                            com.example.nostr.RelayFailoverEngine.encodeCandidateList(discoveredRelayCandidates)
                        )
                    )
                }
            }
            // Always ensure curated seeds remain in the candidate pool
            discoveredRelayCandidates.addAll(com.example.nostr.RelayFailoverEngine.CURATED_SEED_RELAYS)

            val active = _relays.value.toList()
            val connectedNow = relayPool.relayStatuses.value
                .filter { it.state == RelayState.CONNECTED }
                .map { it.url }
                .toSet()

            val toProbe = com.example.nostr.RelayFailoverEngine.selectProbeCandidates(
                currentActive = active.toSet(),
                candidatePool = discoveredRelayCandidates,
                healthMap = relayHealthMap,
                nowSec = now,
                limit = 12
            )
            val probeResults = com.example.nostr.RelayFailoverEngine.probeCandidatesParallel(
                urls = toProbe,
                httpClient = okHttp,
                timeoutMs = 4500L
            )
            val verifiedLive = mutableListOf<String>()
            probeResults.forEach { (url, rtt) ->
                if (rtt != null) {
                    verifiedLive.add(url)
                    recordRelayOutcome(url, connected = true, latencyMs = rtt, source = "directory")
                } else {
                    recordRelayOutcome(url, connected = false, latencyMs = null, source = "directory")
                }
            }

            val plan = com.example.nostr.RelayFailoverEngine.computeFailoverPlan(
                currentActive = active,
                connectedNow = connectedNow,
                healthMap = relayHealthMap,
                verifiedBackups = verifiedLive,
                nowSec = now
            )

            lastRelayHealSec = now
            persistRelayHealth()

            if (plan.nextActiveRelays != active && plan.nextActiveRelays.isNotEmpty()) {
                _relays.value = plan.nextActiveRelays
                val relaysJson = JSONArray().apply { plan.nextActiveRelays.forEach { put(it) } }.toString()
                db.kvDao().put(KvEntity("relays", relaysJson))
                relayPool.setRelays(plan.nextActiveRelays)
                _selfPubkey.value?.let { pub -> subscribeAll(pub) }
                val summary = "Healed: +${plan.promotedRelays.size} live, -${plan.evictedRelays.size} dead (${discoveredRelayCandidates.size} backups)"
                emitRelayFailoverStatus(summary)
            } else {
                if (connectedNow.size < active.size) {
                    relayPool.reconnectDisconnected(resetBackoff = true, staleConnectingMs = 12_000L)
                }
                val summary = "Verified ${verifiedLive.size}/${toProbe.size} live backups • ${connectedNow.size}/${active.size} active connected"
                emitRelayFailoverStatus(summary)
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            emitRelayFailoverStatus("Heal retry queued (${e.message?.take(36) ?: "offline"})")
        } finally {
            relayHealRunning = false
            emitRelayFailoverStatus()
        }
    }

    private fun recordRelayOutcome(
        url: String,
        connected: Boolean,
        latencyMs: Long?,
        source: String = "seed"
    ) {
        val norm = RelayPool.normalizeRelayUrl(url) ?: return
        val now = NostrEvent.unixNow()
        val prev = relayHealthMap[norm] ?: com.example.nostr.RelayHealthRecord(url = norm, source = source)
        val next = if (connected) {
            val nextLat = when {
                latencyMs == null || latencyMs <= 0L -> prev.avgLatencyMs
                prev.avgLatencyMs <= 0L -> latencyMs
                else -> (prev.avgLatencyMs * 2 + latencyMs) / 3
            }
            prev.copy(
                successCount = prev.successCount + 1,
                consecutiveFailures = 0,
                lastSuccessSec = now,
                avgLatencyMs = nextLat
            )
        } else {
            prev.copy(
                failureCount = prev.failureCount + 1,
                consecutiveFailures = prev.consecutiveFailures + 1,
                lastFailureSec = now
            )
        }
        relayHealthMap[norm] = next
    }

    private suspend fun persistRelayHealth() {
        db.kvDao().put(
            KvEntity(
                KV_RELAY_HEALTH_JSON,
                com.example.nostr.RelayFailoverEngine.encodeHealthMap(relayHealthMap)
            )
        )
    }

    private fun emitRelayFailoverStatus(summaryOverride: String? = null) {
        val statuses = relayPool.relayStatuses.value
        val connected = statuses.count { it.state == RelayState.CONNECTED }
        val prev = _relayFailoverStatus.value
        _relayFailoverStatus.value = prev.copy(
            autoFailoverEnabled = autoRelayFailoverEnabled,
            isHealing = relayHealRunning,
            connectedCount = connected,
            activeCount = _relays.value.size,
            candidatePoolSize = discoveredRelayCandidates.size,
            lastDiscoverySec = lastRelayDiscoverySec,
            lastHealSec = lastRelayHealSec,
            lastEventSummary = summaryOverride ?: prev.lastEventSummary
        )
    }

    suspend fun sendCallSignal(peerPubkey: String, signalJson: String): Boolean = withContext(Dispatchers.IO) {
        val sec = secretBytes ?: return@withContext false
        val selfPub = _selfPubkey.value ?: return@withContext false
        if (!peerPubkey.matches(Regex("[0-9a-f]{64}"))) return@withContext false
        val now = NostrEvent.unixNow()
        val tags = listOf(
            listOf("p", peerPubkey),
            listOf("mariagram_type", "CALL_SIGNAL", signalJson)
        )
        val signedTags = MariagramEnvelope.attachDmAuth(tags, sec, peerPubkey, 14, now, "[Call]")
        val rumor = Nip59.makeRumor(
            senderPublicHex = selfPub,
            kind = 14,
            tags = signedTags,
            content = "[Call]",
            createdAt = now
        )
        val wrap = Nip59.wrap(sec, rumor, peerPubkey, padToUniformBucket = false, powBits = 0) ?: return@withContext false
        val targets = (recipientRelays(peerPubkey) + _relays.value).distinct()
        if (relayPool.relayStatuses.value.none { it.state == RelayState.CONNECTED }) {
            relayPool.reconnectDisconnected(resetBackoff = true, staleConnectingMs = 8_000L)
        }
        relayPool.publish(wrap, targets)
        true
    }

    suspend fun createMapEvent(
        title: String,
        description: String,
        category: MapEventCategory,
        lat: Double,
        lon: Double,
        durationHours: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val sec = secretBytes ?: return@withContext false
        val selfPub = _selfPubkey.value ?: return@withContext false
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isEmpty()) return@withContext false
        val cleanDesc = description.trim().take(240)
        val hours = durationHours.coerceIn(1, 48)
        val now = NostrEvent.unixNow()
        val expiresAt = now + hours * 3600L
        val gh = Geohash.encode(lat, lon, precision = 6)
        val eventId = "evt_${selfPub.take(8)}_$now"
        val pin = MapEventPin(
            eventId = eventId,
            creatorPubkey = selfPub,
            title = cleanTitle,
            description = cleanDesc,
            category = category,
            lat = lat,
            lon = lon,
            geohash = gh,
            createdAt = now,
            expiresAt = expiresAt,
            rsvpPubkeys = setOf(selfPub)
        )
        upsertLocalMapEvent(pin, now)
        publishSignedMapEvent(pin, sec, selfPub, now)
        _actionNotice.value = "Live event pinned (${hours}h)"
        true
    }

    suspend fun toggleMapEventRsvp(eventId: String) = withContext(Dispatchers.IO) {
        val sec = secretBytes ?: return@withContext
        val selfPub = _selfPubkey.value ?: return@withContext
        val current = _mapEvents.value.firstOrNull { it.eventId == eventId } ?: return@withContext
        val now = NostrEvent.unixNow()
        if (current.isExpired(now)) {
            pruneExpiredMapEvents(now)
            return@withContext
        }
        val nextRsvps = if (selfPub in current.rsvpPubkeys) {
            current.rsvpPubkeys - selfPub
        } else {
            current.rsvpPubkeys + selfPub
        }
        val updated = current.copy(rsvpPubkeys = nextRsvps)
        upsertLocalMapEvent(updated, now)
        publishSignedMapEvent(updated, sec, selfPub, now)
    }

    private suspend fun upsertLocalMapEvent(pin: MapEventPin, nowSec: Long) {
        val active = (_mapEvents.value.filterNot { it.eventId == pin.eventId || it.isExpired(nowSec) } + pin)
            .sortedBy { it.expiresAt }
        _mapEvents.value = active
        db.kvDao().put(KvEntity(KV_MAP_EVENTS, MapEventCodec.encodeList(active)))
    }

    private suspend fun pruneExpiredMapEvents(nowSec: Long) {
        val active = _mapEvents.value.filterNot { it.isExpired(nowSec) }
        if (active.size != _mapEvents.value.size) {
            _mapEvents.value = active
            db.kvDao().put(KvEntity(KV_MAP_EVENTS, MapEventCodec.encodeList(active)))
        }
    }

    private fun publishSignedMapEvent(pin: MapEventPin, sec: ByteArray, selfPub: String, now: Long) {
        val dTag = "mg-event:${pin.eventId}"
        val payload = pin.toJson().toString()
        val tags = listOf(
            listOf("d", dTag),
            listOf("t", MARIAGRAM_NETWORK_TAG),
            listOf("t", MAP_EVENT_TAG),
            listOf("g", pin.geohash),
            listOf("expiration", pin.expiresAt.toString()),
            listOf("client", MARIAGRAM_CLIENT)
        )
        val signedTags = MariagramEnvelope.attachPublicProof(tags, selfPub, DIRECTORY_KIND, now, dTag, payload)
        val ev = NostrEvent(
            kind = DIRECTORY_KIND,
            createdAt = now,
            tags = signedTags,
            content = payload
        ).sign(sec)
        if (ev != null) relayPool.publish(ev, _relays.value)
    }

    private suspend fun applyMapEventCard(event: NostrEvent): Boolean {
        val dTag = event.firstTag("d").orEmpty()
        if (!dTag.startsWith("mg-event:")) return false
        if (MariagramEnvelope.verifyPublicProof(event, dTag) != EnvelopeVerification.VERIFIED) return false
        if (event.pubkey in _deletedPubkeys.value) return false
        val obj = runCatching { JSONObject(event.content) }.getOrNull() ?: return false
        val pin = MapEventPin.fromJson(obj) ?: return false
        val now = NostrEvent.unixNow()
        if (pin.isExpired(now)) return false
        if (DmSpamShield.isExplicitOrUnsafe(pin.title, pin.description, pin.category.label)) return false
        val existing = _mapEvents.value.firstOrNull { it.eventId == pin.eventId }
        val merged = if (existing != null) {
            // Preserve newer event metadata while merging unique RSVP participants
            val newer = if (pin.createdAt >= existing.createdAt) pin else existing
            newer.copy(rsvpPubkeys = existing.rsvpPubkeys + pin.rsvpPubkeys)
        } else {
            pin
        }
        upsertLocalMapEvent(merged, now)
        return true
    }

    suspend fun setMeshRelayEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        _meshRelayEnabled.value = enabled
        db.kvDao().put(KvEntity("mesh_relay_enabled", enabled.toString()))
        if (_selfPubkey.value != null) {
            if (enabled) startMeshSubsystems() else stopMeshSubsystems()
        }
    }

    suspend fun setCoverBridgeEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        _coverBridgeEnabled.value = enabled
        db.kvDao().put(KvEntity("cover_bridge_enabled", enabled.toString()))
        if (enabled && _meshRelayEnabled.value && _selfPubkey.value != null) {
            startMeshSubsystems()
            flushPendingCapsulesUpstream()
        }
    }

    suspend fun setBleMeshEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        _bleMeshEnabled.value = enabled
        db.kvDao().put(KvEntity("ble_mesh_enabled", enabled.toString()))
        if (_selfPubkey.value != null && enabled && _meshRelayEnabled.value) {
            bleMesh.start(
                loadSyncCapsules = { limit -> db.meshCapsuleDao().getForSync(limit, NostrEvent.unixNow()) },
                onBlindEventReceived = { ev, hop -> ingestBlindMeshEvent(ev, hop) }
            )
        } else {
            bleMesh.stop()
        }
    }

    fun refreshBleMeshIfPermitted() {
        if (_selfPubkey.value != null && _meshRelayEnabled.value && _bleMeshEnabled.value && bleMesh.hasBlePermissions()) {
            bleMesh.start(
                loadSyncCapsules = { limit -> db.meshCapsuleDao().getForSync(limit, NostrEvent.unixNow()) },
                onBlindEventReceived = { ev, hop -> ingestBlindMeshEvent(ev, hop) }
            )
        }
    }

    suspend fun setResilientTransportConfig(config: ResilientTransportConfig) = withContext(Dispatchers.IO) {
        _transportConfig.value = config
        val json = JSONObject()
            .put("doh", config.dohEnabled)
            .put("proxy", config.proxyEnabled)
            .put("proxyType", config.proxyType)
            .put("proxyHost", config.proxyHost)
            .put("proxyPort", config.proxyPort)
            .put("pad", config.coverPaddingEnabled)
            .toString()
        db.kvDao().put(KvEntity("transport_config", json))
        val rebuilt = ResilientHttpFactory.buildClient(config)
        okHttp = rebuilt
        relayPool.updateHttpClient(rebuilt)
        blossom.updateHttpClient(rebuilt)
        _actionNotice.value = "Network transport updated"
    }

    suspend fun addManualMeshPeer(rawUrl: String): Boolean = withContext(Dispatchers.IO) {
        val peer = meshDiscovery.addManualPeer(rawUrl, isBridge = true) ?: return@withContext false
        syncSinglePeer(peer)
        refreshEphemeralMeshRelays()
        _actionNotice.value = "Added local peer bridge ${peer.wsUrl}"
        true
    }

    suspend fun syncMeshNow(): Int = withContext(Dispatchers.IO) {
        var total = 0
        discoveredMeshPeers.value.take(6).forEach { peer ->
            total += syncSinglePeer(peer)
        }
        if (hasConnectedUpstreamRelay()) {
            flushPendingCapsulesUpstream()
        }
        _meshServerStats.value = meshServer.snapshotStats()
        total
    }

    suspend fun acceptMessageRequest(pubkey: String) = withContext(Dispatchers.IO) {
        val next = _acceptedDmPubkeys.value + pubkey
        _acceptedDmPubkeys.value = next
        persistAcceptedDms(next)
        db.moderationDao().deleteByKey(userFlagKey(pubkey))
        ensureProfileExists(pubkey)
        requestProfiles(listOf(pubkey))
        _actionNotice.value = "Accepted message request"
    }

    suspend fun blockAndReportSpammer(
        pubkey: String,
        displayName: String,
        dialogKey: String,
        reason: String = "DM spam / phishing scam"
    ) = withContext(Dispatchers.IO) {
        db.messageDao().deleteDialog(dialogKey)
        db.dialogStateDao().delete(dialogKey)
        reportTarget(
            targetKey = userFlagKey(pubkey),
            targetType = "USER",
            displayName = displayName,
            pubkeyOrEventId = pubkey,
            reason = reason,
            alsoHideFromSearch = true
        )
    }

    suspend fun purgeAllSpamDialogs(includeRequests: Boolean = false) = withContext(Dispatchers.IO) {
        val outgoing = db.messageDao().getDialogsWithOutgoing().toSet()
        val accepted = _acceptedDmPubkeys.value
        val selfPub = _selfPubkey.value
        val msgDialogs = db.profileDao().getAllPubkeys().map { pub ->
            val dKey = dmDialogKey(pub)
            Triple(pub, dKey, db.profileDao().getByPubkey(pub))
        }
        var purged = 0
        for ((pub, dKey, prof) in msgDialogs) {
            if (pub == selfPub || prof?.isContact == true || dKey in outgoing || pub in accepted) continue
            val flag = db.moderationDao().getByKey(userFlagKey(pub))
            val recent = db.messageDao().getRecentBySender(dKey, pub, 0L)
            if (recent.isEmpty()) continue
            val last = recent.first()
            val verdict = DmSpamShield.classify(last.text, prof?.name, prof?.about, last.mediaId != null)
            val isSpam = flag?.targetType == "SPAM_AUTO" || verdict.risk == DmSpamRisk.SPAM_SCAM
            if (isSpam || includeRequests) {
                db.messageDao().deleteDialog(dKey)
                db.dialogStateDao().delete(dKey)
                if (isSpam && flag == null) {
                    db.moderationDao().upsert(
                        ModerationFlagEntity(
                            targetKey = userFlagKey(pub),
                            targetType = "SPAM_AUTO",
                            displayName = prof?.name ?: Bech32.shortNpub(pub),
                            isHidden = true,
                            isReported = false,
                            reportReason = verdict.reason,
                            updatedAt = NostrEvent.unixNow()
                        )
                    )
                }
                purged++
            }
        }
        _actionNotice.value = if (purged > 0) "Cleared $purged spam / unwanted DM(s)" else "Inbox is already clean"
    }

    private suspend fun persistAcceptedDms(set: Set<String>) {
        val arr = JSONArray()
        set.forEach { arr.put(it) }
        db.kvDao().put(KvEntity("accepted_dms", arr.toString()))
    }

    suspend fun hideSearchResult(targetKey: String, targetType: String, displayName: String) = withContext(Dispatchers.IO) {
        val existing = db.moderationDao().getByKey(targetKey)
        db.moderationDao().upsert(
            (existing ?: ModerationFlagEntity(targetKey = targetKey, targetType = targetType)).copy(
                displayName = displayName.ifBlank { existing?.displayName.orEmpty() },
                isHidden = true,
                updatedAt = NostrEvent.unixNow()
            )
        )
        _actionNotice.value = "Hidden from search: $displayName"
    }

    suspend fun unhideOrClearModerationFlag(targetKey: String) = withContext(Dispatchers.IO) {
        db.moderationDao().deleteByKey(targetKey)
        _actionNotice.value = "Restored item to search & feeds"
    }

    suspend fun reportTarget(
        targetKey: String,
        targetType: String,
        displayName: String,
        pubkeyOrEventId: String,
        reason: String,
        alsoHideFromSearch: Boolean = true
    ) = withContext(Dispatchers.IO) {
        val existing = db.moderationDao().getByKey(targetKey)
        val now = NostrEvent.unixNow()
        val selfPub = _selfPubkey.value.orEmpty()
        db.moderationDao().upsert(
            (existing ?: ModerationFlagEntity(targetKey = targetKey, targetType = targetType)).copy(
                displayName = displayName.ifBlank { existing?.displayName.orEmpty() },
                isHidden = (existing?.isHidden == true) || alsoHideFromSearch,
                isReported = true,
                reportReason = reason,
                updatedAt = now
            )
        )
        val nip56Category = when {
            reason.contains("explicit", ignoreCase = true) || reason.contains("nsfw", ignoreCase = true) || reason.contains("inappropriate", ignoreCase = true) -> "explicit"
            reason.contains("violence", ignoreCase = true) || reason.contains("gore", ignoreCase = true) || reason.contains("graphic", ignoreCase = true) -> "violence"
            reason.contains("spam", ignoreCase = true) -> "spam"
            reason.contains("scam", ignoreCase = true) || reason.contains("phish", ignoreCase = true) -> "scam"
            reason.contains("malware", ignoreCase = true) -> "malware"
            reason.contains("harass", ignoreCase = true) || reason.contains("abuse", ignoreCase = true) -> "profanity"
            reason.contains("impersonat", ignoreCase = true) -> "impersonation"
            reason.contains("illegal", ignoreCase = true) -> "illegal"
            else -> "other"
        }
        if (selfPub.isNotBlank()) {
            db.networkReportDao().upsert(
                NetworkReportEntity(
                    reportId = "local_${targetKey}_${selfPub.take(8)}_$now",
                    targetKey = targetKey,
                    targetType = targetType,
                    targetRef = pubkeyOrEventId,
                    targetDisplayName = displayName,
                    reporterPubkey = selfPub,
                    category = nip56Category,
                    reason = reason,
                    createdAt = now,
                    isLocal = true
                )
            )
        }
        val sec = secretBytes
        if (sec != null) {
            val tags = when (targetType) {
                "MESSAGE", "STORY", "MAP_EVENT" -> mutableListOf(listOf("e", pubkeyOrEventId, nip56Category))
                "GROUP", "CHANNEL" -> mutableListOf(listOf("h", pubkeyOrEventId, nip56Category))
                "BOT" -> mutableListOf(listOf("p", pubkeyOrEventId, nip56Category), listOf("t", "mariagram-bot"))
                else -> mutableListOf(listOf("p", pubkeyOrEventId, nip56Category))
            }
            tags.add(listOf("L", MARIAGRAM_SAFETY_NAMESPACE))
            tags.add(listOf("l", nip56Category, MARIAGRAM_SAFETY_NAMESPACE))
            tags.add(listOf("t", MARIAGRAM_NETWORK_TAG))
            tags.add(listOf("client", MARIAGRAM_CLIENT))
            tags.add(listOf("target_key", targetKey))
            tags.add(listOf("target_type", targetType))
            tags.add(listOf("display_name", displayName.take(64)))
            val signedReportTags = MariagramEnvelope.attachPublicProof(tags, selfPub, 1984, now, targetKey, reason)
            val ev = NostrEvent(
                kind = 1984,
                createdAt = now,
                tags = signedReportTags,
                content = reason
            ).sign(sec)
            if (ev != null) {
                relayPool.publish(ev)
                db.networkReportDao().upsert(
                    NetworkReportEntity(
                        reportId = ev.id,
                        targetKey = targetKey,
                        targetType = targetType,
                        targetRef = pubkeyOrEventId,
                        targetDisplayName = displayName,
                        reporterPubkey = selfPub,
                        category = nip56Category,
                        reason = reason,
                        createdAt = now,
                        isLocal = true
                    )
                )
            }
        }
        _actionNotice.value = if (_hideReportedContent.value) {
            "Reported & hidden: $displayName"
        } else {
            "Report submitted for $displayName"
        }
    }

    suspend fun restoreQuarantinedMessage(
        eventId: String,
        alsoTrustSender: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val msg = db.messageDao().getByEventId(eventId) ?: return@withContext
        db.messageDao().restoreFromQuarantine(eventId)
        val senderFlagKey = userFlagKey(msg.senderPubkey)
        val senderFlag = db.moderationDao().getByKey(senderFlagKey)
        if (senderFlag?.targetType == "SPAM_AUTO" || senderFlag?.isReported == true) {
            db.moderationDao().deleteByKey(senderFlagKey)
        }
        db.moderationDao().deleteByKey(messageFlagKey(eventId))
        if (alsoTrustSender) {
            val next = _acceptedDmPubkeys.value + msg.senderPubkey
            _acceptedDmPubkeys.value = next
            persistAcceptedDms(next)
        }
        castReportAuditVote(
            targetKey = messageFlagKey(eventId),
            voteType = CollectiveIntelligence.VOTE_DISPUTE_REPORT,
            reason = "Restored from spam quarantine by user"
        )
        _actionNotice.value = "Message restored from spam"
    }

    suspend fun deleteQuarantinedMessage(eventId: String) = withContext(Dispatchers.IO) {
        db.messageDao().deleteByEventId(eventId)
        _actionNotice.value = "Quarantined message deleted"
    }

    suspend fun castReportAuditVote(
        targetKey: String,
        voteType: String,
        reason: String = ""
    ) = withContext(Dispatchers.IO) {
        val selfPub = _selfPubkey.value ?: return@withContext
        val now = NostrEvent.unixNow()
        val voteId = "report_${targetKey}_${selfPub.take(12)}"
        db.communityAuditVoteDao().upsert(
            CommunityAuditVoteEntity(
                voteId = voteId,
                subjectKey = targetKey,
                subjectType = "REPORT",
                voterPubkey = selfPub,
                voteType = voteType,
                weight = 1.0,
                reason = reason,
                createdAt = now
            )
        )
        val labelVal = if (voteType == CollectiveIntelligence.VOTE_CONFIRM_REPORT) "confirm-report" else "dispute-report"
        val sec = secretBytes
        if (sec != null) {
            val auditTags = MariagramEnvelope.attachPublicProof(
                listOf(
                    listOf("L", "mariagram-audit"),
                    listOf("l", labelVal, "mariagram-audit"),
                    listOf("subject", targetKey),
                    listOf("subject_type", "REPORT")
                ),
                selfPub,
                1985,
                now,
                "",
                reason
            )
            val ev = NostrEvent(
                kind = 1985,
                createdAt = now,
                tags = auditTags,
                content = reason
            ).sign(sec)
            if (ev != null) relayPool.publish(ev)
        }
        _actionNotice.value = if (voteType == CollectiveIntelligence.VOTE_CONFIRM_REPORT) {
            "Confirmed spam report to collective network"
        } else {
            "Disputed report & marked safe in collective network"
        }
    }

    suspend fun castReporterAuditVote(
        reporterPubkey: String,
        voteType: String,
        reason: String = ""
    ) = withContext(Dispatchers.IO) {
        val selfPub = _selfPubkey.value ?: return@withContext
        val now = NostrEvent.unixNow()
        val voteId = "reporter_${reporterPubkey}_${selfPub.take(12)}"
        db.communityAuditVoteDao().upsert(
            CommunityAuditVoteEntity(
                voteId = voteId,
                subjectKey = reporterPubkey,
                subjectType = "REPORTER",
                voterPubkey = selfPub,
                voteType = voteType,
                weight = 1.0,
                reason = reason,
                createdAt = now
            )
        )
        val labelVal = if (voteType == CollectiveIntelligence.VOTE_TRUST_REPORTER) "trust-reporter" else "flag-abusive"
        val sec = secretBytes
        if (sec != null) {
            val auditTags = MariagramEnvelope.attachPublicProof(
                listOf(
                    listOf("L", "mariagram-audit"),
                    listOf("l", labelVal, "mariagram-audit"),
                    listOf("p", reporterPubkey),
                    listOf("subject", reporterPubkey),
                    listOf("subject_type", "REPORTER")
                ),
                selfPub,
                1985,
                now,
                "",
                reason
            )
            val ev = NostrEvent(
                kind = 1985,
                createdAt = now,
                tags = auditTags,
                content = reason
            ).sign(sec)
            if (ev != null) relayPool.publish(ev)
        }
        _actionNotice.value = if (voteType == CollectiveIntelligence.VOTE_TRUST_REPORTER) {
            "Reporter marked trustworthy"
        } else {
            "Reporter flagged for false/abusive reporting"
        }
    }

    suspend fun setPasscode(pin: String?) = withContext(Dispatchers.IO) {
        val clean = pin?.trim()?.takeIf { it.length >= 4 }
        _passcode.value = clean
        db.kvDao().put(KvEntity("passcode", clean.orEmpty()))
    }

    suspend fun login(secretHexOrNull: String?, displayName: String, rawUsername: String = ""): Boolean = withContext(Dispatchers.IO) {
        val cleanHandle = normalizeUsername(rawUsername).takeIf { it.isNotEmpty() }
        if (cleanHandle != null && !isValidUsername(cleanHandle)) {
            return@withContext false
        }
        val secretHex = secretHexOrNull ?: NostrCrypto.generateSecretKeyHex()
        val secBytes = Bech32.fromHex(secretHex) ?: return@withContext false
        if (!NostrCrypto.isValidSecretKey(secBytes)) return@withContext false
        val pubHex = NostrCrypto.derivePublicKeyHex(secretHex) ?: return@withContext false

        if (cleanHandle != null) {
            val existingOwner = db.profileDao().findConflictingUsername(cleanHandle, pubHex)
            if (existingOwner != null) return@withContext false
            if (relayPool.relayStatuses.value.any { it.state == RelayState.CONNECTED }) {
                val remoteWinner = findEarliestUsernameClaimantOnRelays(cleanHandle)
                if (remoteWinner != null && remoteWinner.pubkey != pubHex) {
                    applyProfile(remoteWinner)
                    return@withContext false
                }
            }
        }

        if (!keyStore.save(secretHex)) return@withContext false

        val isNewIdentity = secretHexOrNull == null
        val savedTheme = _darkTheme.value
        val savedHideReported = _hideReportedContent.value
        val savedSpamShield = _dmSpamShield.value
        val savedStrictOnly = _strictMariagramOnly.value
        val savedLang = _appLanguage.value
        val savedFolders = _chatFolders.value
        wipeDatabase()
        db.kvDao().put(KvEntity("dark_theme", savedTheme.toString()))
        db.kvDao().put(KvEntity("hide_reported", savedHideReported.toString()))
        db.kvDao().put(KvEntity("dm_spam_shield", savedSpamShield.toString()))
        db.kvDao().put(KvEntity(KV_STRICT_MARIAGRAM_ONLY, savedStrictOnly.toString()))
        db.kvDao().put(KvEntity("app_language", savedLang))
        db.kvDao().put(KvEntity("chat_folders_config", ChatFolderDefaults.encode(savedFolders)))
        db.kvDao().put(KvEntity(ISOLATION_MIGRATION_KV, "1"))
        db.kvDao().put(KvEntity(KV_NSEC_BACKED_UP, if (isNewIdentity) "0" else "1"))
        db.kvDao().put(KvEntity(KV_PENDING_BACKUP_PROMPT, if (isNewIdentity) "1" else "0"))
        _nsecBackedUp.value = !isNewIdentity
        _needsNsecBackupPrompt.value = isNewIdentity
        _acceptedDmPubkeys.value = emptySet()
        synchronized(subscribedProfileAuthors) { subscribedProfileAuthors.clear() }
        secretBytes = secBytes
        relayPool.setIdentity(secBytes)
        _relays.value = DEFAULT_RELAYS
        _blossomServer.value = DEFAULT_BLOSSOM_SERVER
        _groupRelay.value = DEFAULT_GROUP_RELAY
        _passcode.value = null
        relayPool.setRelays(DEFAULT_RELAYS)
        _selfPubkey.value = pubHex

        val cleanName = displayName.trim()
        val defaultAvatar = AvatarConfig.fromSeed(pubHex).toJsonString()
        if (cleanName.isNotEmpty() || cleanHandle != null) {
            db.profileDao().upsert(
                ProfileEntity(
                    pubkey = pubHex,
                    name = cleanName.ifEmpty { cleanHandle },
                    username = cleanHandle,
                    avatarJson = defaultAvatar,
                    updatedAt = NostrEvent.unixNow(),
                    isMariagramUser = true
                )
            )
            publishProfile(cleanName.ifEmpty { cleanHandle }, null, defaultAvatar, username = cleanHandle)
        } else {
            db.profileDao().upsert(
                ProfileEntity(
                    pubkey = pubHex,
                    avatarJson = defaultAvatar,
                    isMariagramUser = true
                )
            )
        }
        publishInboxRelays()
        ensureStarterBots()
        val freshProf = db.profileDao().getByPubkey(pubHex)
        _savedAccounts.value = accountVaultStore.upsert(
            com.example.nostr.SavedAccount(
                pubkey = pubHex,
                secretHex = secretHex,
                displayName = freshProf?.name.orEmpty().ifBlank { cleanName },
                username = freshProf?.username.orEmpty().ifBlank { cleanHandle.orEmpty() },
                avatarJson = freshProf?.avatarJson ?: defaultAvatar
            )
        )
        subscribeAll(pubHex)
        startRelayFailoverWatchdog()
        startMeshSubsystems()
        AuraStore.init(context)
        AuraStore.recordAppActive(pubHex, NostrEvent.unixNow(), context)
        runCatching { refreshAuraSnapshots() }
        true
    }

    suspend fun switchAccount(targetPubkey: String): Boolean = withContext(Dispatchers.IO) {
        val currentPub = _selfPubkey.value
        val saved = accountVaultStore.loadAll()
        val target = saved.firstOrNull { it.pubkey.equals(targetPubkey, ignoreCase = true) }
            ?: return@withContext false
        if (currentPub.equals(target.pubkey, ignoreCase = true)) return@withContext true

        // Snapshot latest metadata for current account before switching
        val currentSec = secretBytes
        if (currentPub != null && currentSec != null) {
            val curProf = db.profileDao().getByPubkey(currentPub)
            accountVaultStore.upsert(
                com.example.nostr.SavedAccount(
                    pubkey = currentPub,
                    secretHex = Bech32.toHex(currentSec),
                    displayName = curProf?.name.orEmpty(),
                    username = curProf?.username.orEmpty(),
                    avatarJson = curProf?.avatarJson
                )
            )
        }
        stopMeshSubsystems()
        relayPool.shutdown()
        val ok = login(target.secretHex, target.displayName, target.username)
        _savedAccounts.value = accountVaultStore.loadAll()
        ok
    }

    suspend fun removeSavedAccount(pubkey: String) = withContext(Dispatchers.IO) {
        if (_selfPubkey.value.equals(pubkey, ignoreCase = true)) return@withContext
        _savedAccounts.value = accountVaultStore.remove(pubkey)
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        stopMeshSubsystems()
        relayPool.unsubscribe("dm")
        relayPool.unsubscribe("self")
        relayPool.unsubscribe("profiles")
        relayPool.unsubscribe("stories")
        relayPool.unsubscribe("geo")
        relayPool.unsubscribe("safety")
        relayPool.unsubscribe("directory")
        relayPool.shutdown()
        relayPool.setIdentity(null)
        secretBytes?.fill(0)
        secretBytes = null
        keyStore.clear()
        AuraStore.clearSession()
        val savedTheme = _darkTheme.value
        val savedLang = _appLanguage.value
        val savedFolders = _chatFolders.value
        val savedMesh = _meshRelayEnabled.value
        val savedBridge = _coverBridgeEnabled.value
        val savedBle = _bleMeshEnabled.value
        val savedTransport = _transportConfig.value
        wipeDatabase()
        runCatching {
            mediaCacheDir.listFiles()?.forEach { it.delete() }
        }
        db.kvDao().put(KvEntity("dark_theme", savedTheme.toString()))
        db.kvDao().put(KvEntity("hide_reported", "true"))
        db.kvDao().put(KvEntity("dm_spam_shield", "true"))
        db.kvDao().put(KvEntity(KV_STRICT_MARIAGRAM_ONLY, "true"))
        db.kvDao().put(KvEntity("app_language", savedLang))
        db.kvDao().put(KvEntity("chat_folders_config", ChatFolderDefaults.encode(savedFolders)))
        db.kvDao().put(KvEntity("mesh_relay_enabled", savedMesh.toString()))
        db.kvDao().put(KvEntity("cover_bridge_enabled", savedBridge.toString()))
        db.kvDao().put(KvEntity("ble_mesh_enabled", savedBle.toString()))
        val transportJson = JSONObject()
            .put("doh", savedTransport.dohEnabled)
            .put("proxy", savedTransport.proxyEnabled)
            .put("proxyType", savedTransport.proxyType)
            .put("proxyHost", savedTransport.proxyHost)
            .put("proxyPort", savedTransport.proxyPort)
            .put("pad", savedTransport.coverPaddingEnabled)
            .toString()
        db.kvDao().put(KvEntity("transport_config", transportJson))
        _hideReportedContent.value = true
        _dmSpamShield.value = true
        _strictMariagramOnly.value = true
        _nsecBackedUp.value = true
        _needsNsecBackupPrompt.value = false
        _acceptedDmPubkeys.value = emptySet()
        _deletedPubkeys.value = emptySet()
        synchronized(subscribedProfileAuthors) { subscribedProfileAuthors.clear() }
        _discoveredGeoGroups.value = emptyMap()
        _passcode.value = null
        _selfPubkey.value = null
    }

    /**
     * One-Click Right to Be Forgotten (NIP-62 Request to Vanish + NIP-09 Event Deletion + Account Tombstone + Full Local Wipe).
     */
    suspend fun forgetEverythingAndVanish() = withContext(Dispatchers.IO) {
        val sec = secretBytes
        val selfPub = _selfPubkey.value
        if (sec != null && selfPub != null) {
            val now = NostrEvent.unixNow()
            // 1. NIP-62 Request to Vanish across all relays
            val vanishEv = NostrEvent(
                kind = 62,
                createdAt = now,
                tags = listOf(listOf("relay", "ALL_RELAYS")),
                content = "Right to be forgotten — full account erasure"
            ).sign(sec)
            if (vanishEv != null) relayPool.publish(vanishEv)

            // 2. NIP-09 Deletion event referencing all self-authored messages & stories
            val msgIds = db.messageDao().getSelfEventIds(selfPub)
            val storyIds = db.storyDao().getEventIdsByPubkey(selfPub)
            val allIds = (msgIds + storyIds).distinct().take(150)
            if (allIds.isNotEmpty()) {
                val delTags = allIds.map { listOf("e", it) }
                val delEv = NostrEvent(
                    kind = 5,
                    createdAt = now,
                    tags = delTags,
                    content = "User vanished account"
                ).sign(sec)
                if (delEv != null) relayPool.publish(delEv)
            }

            // 3. Tombstone profile (Kind 0) & wipe contact list (Kind 3)
            val tombMeta = JSONObject()
                .put("name", "Deleted Account")
                .put("display_name", "Deleted Account")
                .put("about", "")
                .put("deleted", true)
            val tombContent = tombMeta.toString()
            val tombTags = MariagramEnvelope.attachPublicProof(emptyList(), selfPub, 0, now, "", tombContent)
            val tombEv = NostrEvent(
                kind = 0,
                createdAt = now,
                tags = tombTags,
                content = tombContent
            ).sign(sec)
            if (tombEv != null) relayPool.publish(tombEv)

            val clearFollowsTags = MariagramEnvelope.attachPublicProof(emptyList(), selfPub, 3, now, "", "")
            val clearFollows = NostrEvent(
                kind = 3,
                createdAt = now,
                tags = clearFollowsTags,
                content = ""
            ).sign(sec)
            if (clearFollows != null) relayPool.publish(clearFollows)

            // 4. Leave all joined NIP-29 groups (Kind 9022)
            val groups = db.groupDao().getJoined()
            groups.forEach { grp ->
                val leaveTags = MariagramEnvelope.attachPublicProof(listOf(listOf("h", grp.groupId)), selfPub, 9022, now, grp.groupId, "")
                val leaveEv = NostrEvent(
                    kind = 9022,
                    createdAt = now,
                    tags = leaveTags,
                    content = ""
                ).sign(sec)
                if (leaveEv != null) relayPool.publish(leaveEv, listOf(grp.relay))
            }
            delay(450L)
        }
        logout()
    }

    fun exportNsec(): String? {
        val sec = secretBytes ?: return null
        return Bech32.nsec(Bech32.toHex(sec))
    }

    suspend fun markNsecBackedUp() = withContext(Dispatchers.IO) {
        _nsecBackedUp.value = true
        _needsNsecBackupPrompt.value = false
        db.kvDao().put(KvEntity(KV_NSEC_BACKED_UP, "1"))
        db.kvDao().put(KvEntity(KV_PENDING_BACKUP_PROMPT, "0"))
        _selfPubkey.value?.let { AuraStore.markNsecBackedUp(it) }
        runCatching { refreshAuraSnapshots() }
    }

    suspend fun dismissNewAccountBackupPrompt() = withContext(Dispatchers.IO) {
        _needsNsecBackupPrompt.value = false
        db.kvDao().put(KvEntity(KV_PENDING_BACKUP_PROMPT, "0"))
    }

    suspend fun checkUsernameAvailability(rawUsername: String): UsernameAvailability = withContext(Dispatchers.IO) {
        val clean = normalizeUsername(rawUsername)
        if (clean.isEmpty()) {
            return@withContext UsernameAvailability.Invalid("Enter 4–24 characters (a-z, 0-9, _)")
        }
        if (!isValidUsername(clean)) {
            return@withContext UsernameAvailability.Invalid("Use 4–24 lowercase letters, digits, or _")
        }
        val selfPub = _selfPubkey.value
        val local = db.profileDao().findByUsername(clean)
        if (local != null && local.pubkey != selfPub) {
            return@withContext UsernameAvailability.Taken(clean, local.pubkey)
        }
        val localGroup = db.groupDao().findByUsername(clean)
        if (localGroup != null) {
            return@withContext UsernameAvailability.Taken(clean, localGroup.ownerPubkey ?: localGroup.chatKey)
        }
        if (relayPool.relayStatuses.value.isEmpty()) {
            relayPool.setRelays(_relays.value)
        }
        if (relayPool.relayStatuses.value.any { it.state == RelayState.CONNECTED }) {
            val winner = findEarliestUsernameClaimantOnRelays(clean)
            if (winner != null && winner.pubkey != selfPub) {
                val selfExistingAt = selfPub?.let { db.profileDao().getByPubkey(it)?.updatedAt } ?: 0L
                val selfAlreadyHeld = selfPub != null && local?.pubkey == selfPub && selfExistingAt in 1..winner.createdAt
                if (!selfAlreadyHeld) {
                    applyProfile(winner)
                    return@withContext UsernameAvailability.Taken(clean, winner.pubkey)
                }
            }
            val groupWinner = findPublicGroupByUsernameOnRelays(clean)
            if (groupWinner != null) {
                return@withContext UsernameAvailability.Taken(clean, groupWinner.ownerPubkey ?: groupWinner.chatKey)
            }
        }
        UsernameAvailability.Available(clean)
    }

    suspend fun checkGroupUsernameAvailability(
        rawUsername: String,
        excludeChatKey: String = ""
    ): UsernameAvailability = withContext(Dispatchers.IO) {
        val clean = normalizeUsername(rawUsername)
        if (clean.isEmpty()) return@withContext UsernameAvailability.Idle
        if (!isValidUsername(clean)) {
            return@withContext UsernameAvailability.Invalid("Use 4–24 lowercase letters, digits, or _")
        }
        val localUser = db.profileDao().findByUsername(clean)
        if (localUser != null) {
            return@withContext UsernameAvailability.Taken(clean, localUser.pubkey)
        }
        val localGroup = if (excludeChatKey.isBlank()) {
            db.groupDao().findByUsername(clean)
        } else {
            db.groupDao().findConflictingUsername(clean, excludeChatKey)
        }
        if (localGroup != null) {
            return@withContext UsernameAvailability.Taken(clean, localGroup.ownerPubkey ?: localGroup.chatKey)
        }
        if (relayPool.relayStatuses.value.any { it.state == RelayState.CONNECTED }) {
            val userWinner = findEarliestUsernameClaimantOnRelays(clean)
            if (userWinner != null) {
                applyProfile(userWinner)
                return@withContext UsernameAvailability.Taken(clean, userWinner.pubkey)
            }
            val groupWinner = findPublicGroupByUsernameOnRelays(clean)
            if (groupWinner != null && groupWinner.chatKey != excludeChatKey) {
                return@withContext UsernameAvailability.Taken(clean, groupWinner.ownerPubkey ?: groupWinner.chatKey)
            }
        }
        UsernameAvailability.Available(clean)
    }

    suspend fun updateSelfProfile(
        name: String,
        about: String,
        tagsRaw: String = "",
        usernameRaw: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val pub = _selfPubkey.value ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
        val existing = db.profileDao().getByPubkey(pub)
        val finalUsername: String? = if (usernameRaw == null) {
            existing?.username
        } else {
            val cleaned = normalizeUsername(usernameRaw)
            if (cleaned.isEmpty()) {
                null
            } else {
                when (val check = checkUsernameAvailability(cleaned)) {
                    is UsernameAvailability.Available -> check.handle
                    is UsernameAvailability.Taken -> {
                        val msg = "@$cleaned is already taken by another user"
                        _actionNotice.value = msg
                        return@withContext Result.failure(IllegalArgumentException(msg))
                    }
                    is UsernameAvailability.Invalid -> {
                        _actionNotice.value = check.message
                        return@withContext Result.failure(IllegalArgumentException(check.message))
                    }
                    else -> existing?.username
                }
            }
        }

        val cleanName = name.trim().take(64).ifEmpty { existing?.name }
        val cleanAbout = about.trim().take(1024)
        val tagList = parseTagsInput(tagsRaw)
        val serializedTags = serializeTags(tagList)
        db.profileDao().upsert(
            (existing ?: ProfileEntity(pubkey = pub)).copy(
                name = cleanName,
                username = finalUsername,
                about = cleanAbout,
                tags = serializedTags,
                updatedAt = NostrEvent.unixNow()
            )
        )
        publishProfile(cleanName, cleanAbout, existing?.avatarJson, tagList, finalUsername)
        runCatching { refreshAuraSnapshots() }
        Result.success(Unit)
    }

    suspend fun updateSelfAvatar(config: AvatarConfig) = withContext(Dispatchers.IO) {
        val pub = _selfPubkey.value ?: return@withContext
        val existing = db.profileDao().getByPubkey(pub)
        val jsonStr = config.toJsonString()
        db.profileDao().upsert(
            (existing ?: ProfileEntity(pubkey = pub)).copy(
                avatarJson = jsonStr,
                updatedAt = NostrEvent.unixNow()
            )
        )
        AuraStore.markAvatarCustomized(pub)
        publishProfile(
            existing?.name,
            existing?.about,
            jsonStr,
            parseTagsInput(existing?.tags),
            existing?.username
        )
        runCatching { refreshAuraSnapshots() }
    }

    suspend fun broadcastLocation(lat: Double, lon: Double, label: String = "", tagsRaw: String = "") = withContext(Dispatchers.IO) {
        _userLocation.value = lat to lon
        val selfPub = _selfPubkey.value ?: return@withContext
        val gh = Geohash.encode(lat, lon, precision = 5)
        ensureProfileExists(selfPub)
        val existing = db.profileDao().getByPubkey(selfPub)
        val mergedTags = (parseTagsInput(existing?.tags) + parseTagsInput(tagsRaw) + extractTagsFromEvent(label, emptyList())).distinct().take(15)
        if (mergedTags.isNotEmpty()) {
            db.profileDao().setTags(selfPub, serializeTags(mergedTags))
        }
        val now = NostrEvent.unixNow()
        db.profileDao().setLocation(selfPub, gh, lat, lon, now)
        subscribeGeo(gh)

        val sec = secretBytes ?: return@withContext
        val note = if (label.isNotBlank()) label else "Checked in near $gh on Mariagram"
        val evTags = mutableListOf(listOf("g", gh), listOf("t", "mariagram-map"))
        mergedTags.forEach { evTags.add(listOf("t", it)) }
        val signedTags = MariagramEnvelope.attachPublicProof(evTags, selfPub, 1, now, gh, note)
        val ev = NostrEvent(
            kind = 1,
            createdAt = now,
            tags = signedTags,
            content = note
        ).sign(sec) ?: return@withContext
        relayPool.publish(ev)
    }

    fun updateLocalViewportLocation(lat: Double, lon: Double) {
        _userLocation.value = lat to lon
        val gh = Geohash.encode(lat, lon, precision = 3)
        subscribeGeo(gh)
    }

    suspend fun setRelays(newRelays: List<String>) = withContext(Dispatchers.IO) {
        val clean = newRelays.mapNotNull { RelayPool.normalizeRelayUrl(it) }.distinct()
        if (clean.isEmpty()) return@withContext
        _relays.value = clean
        val arr = JSONArray()
        clean.forEach { arr.put(it) }
        db.kvDao().put(KvEntity("relays", arr.toString()))
        relayPool.setRelays(clean)
        if (_selfPubkey.value != null) {
            publishInboxRelays()
        }
    }

    suspend fun setBlossomServer(server: String) = withContext(Dispatchers.IO) {
        val trimmed = server.trim().trimEnd('/')
        if (trimmed.startsWith("https://")) {
            _blossomServer.value = trimmed
            db.kvDao().put(KvEntity("blossom", trimmed))
        }
    }

    suspend fun setGroupRelay(relay: String) = withContext(Dispatchers.IO) {
        val normalized = RelayPool.normalizeRelayUrl(relay) ?: return@withContext
        _groupRelay.value = normalized
        db.kvDao().put(KvEntity("group_relay", normalized))
    }

    suspend fun togglePin(dialogKey: String) = withContext(Dispatchers.IO) {
        val existing = db.dialogStateDao().getOne(dialogKey) ?: DialogStateEntity(dialogKey)
        val nextPinned = !existing.isPinned
        db.dialogStateDao().upsert(
            existing.copy(
                isPinned = nextPinned,
                pinnedAt = if (nextPinned) System.currentTimeMillis() else 0L
            )
        )
    }

    suspend fun toggleArchive(dialogKey: String) = withContext(Dispatchers.IO) {
        val existing = db.dialogStateDao().getOne(dialogKey) ?: DialogStateEntity(dialogKey)
        db.dialogStateDao().upsert(
            existing.copy(
                isArchived = !existing.isArchived,
                isPinned = if (!existing.isArchived) false else existing.isPinned
            )
        )
    }

    suspend fun toggleMute(dialogKey: String) = withContext(Dispatchers.IO) {
        val existing = db.dialogStateDao().getOne(dialogKey) ?: DialogStateEntity(dialogKey)
        db.dialogStateDao().upsert(existing.copy(isMuted = !existing.isMuted))
    }

    suspend fun saveDraft(dialogKey: String, text: String) = withContext(Dispatchers.IO) {
        val existing = db.dialogStateDao().getOne(dialogKey) ?: DialogStateEntity(dialogKey)
        if (existing.draftText != text) {
            db.dialogStateDao().upsert(existing.copy(draftText = text))
        }
    }

    suspend fun pinMessage(dialogKey: String, message: MessageEntity) = withContext(Dispatchers.IO) {
        val existing = db.dialogStateDao().getOne(dialogKey) ?: DialogStateEntity(dialogKey)
        db.dialogStateDao().upsert(
            existing.copy(
                pinnedEventId = message.eventId,
                pinnedPreview = message.text.ifBlank { message.messageType }.take(90)
            )
        )
    }

    suspend fun unpinMessage(dialogKey: String) = withContext(Dispatchers.IO) {
        val existing = db.dialogStateDao().getOne(dialogKey) ?: return@withContext
        db.dialogStateDao().upsert(existing.copy(pinnedEventId = null, pinnedPreview = null))
    }

    suspend fun setAutoDeleteTimer(dialogKey: String, seconds: Long) = withContext(Dispatchers.IO) {
        val existing = db.dialogStateDao().getOne(dialogKey) ?: DialogStateEntity(dialogKey)
        db.dialogStateDao().upsert(existing.copy(autoDeleteSec = seconds))
    }

    suspend fun startSecretChat(pubkey: String): String = withContext(Dispatchers.IO) {
        ensureProfileExists(pubkey)
        requestProfiles(listOf(pubkey))
        val dKey = dmDialogKey(pubkey)
        val existing = db.dialogStateDao().getOne(dKey) ?: DialogStateEntity(dKey)
        val timer = if (existing.autoDeleteSec > 0L) existing.autoDeleteSec else 30L
        db.dialogStateDao().upsert(
            existing.copy(
                isSecretChat = true,
                screenshotProtected = true,
                autoDeleteSec = timer
            )
        )
        val selfPub = _selfPubkey.value ?: pubkey
        val now = NostrEvent.unixNow()
        db.messageDao().insertIgnore(
            MessageEntity(
                eventId = "secret_init_${pubkey.take(10)}_$now",
                dialogKey = dKey,
                senderPubkey = selfPub,
                isOutgoing = true,
                dateSec = now,
                text = "Secret Chat active • Screenshots blocked • Auto-delete ${timer}s",
                messageType = "SYSTEM"
            )
        )
        dKey
    }

    suspend fun toggleSecretMode(dialogKey: String) = withContext(Dispatchers.IO) {
        val existing = db.dialogStateDao().getOne(dialogKey) ?: DialogStateEntity(dialogKey)
        val nextSecret = !existing.isSecretChat
        db.dialogStateDao().upsert(
            existing.copy(
                isSecretChat = nextSecret,
                screenshotProtected = nextSecret,
                autoDeleteSec = if (nextSecret && existing.autoDeleteSec == 0L) 30L else existing.autoDeleteSec
            )
        )
    }

    suspend fun setScreenshotProtection(dialogKey: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        val existing = db.dialogStateDao().getOne(dialogKey) ?: DialogStateEntity(dialogKey)
        db.dialogStateDao().upsert(existing.copy(screenshotProtected = enabled))
    }

    suspend fun nukeChatHistory(dialogKey: String) = withContext(Dispatchers.IO) {
        val sec = secretBytes
        val selfPub = _selfPubkey.value
        if (sec != null && selfPub != null && !isGroupDialog(dialogKey)) {
            val peerPub = extractDmPubkey(dialogKey)
            if (peerPub != null) {
                val rumor = Nip59.makeRumor(
                    senderPublicHex = selfPub,
                    kind = 14,
                    tags = listOf(listOf("p", peerPub), listOf("mariagram_type", "NUKE", "{}")),
                    content = "Secret chat history self-destructed",
                    createdAt = NostrEvent.unixNow()
                )
                val wrap = Nip59.wrap(sec, rumor, peerPub)
                if (wrap != null) relayPool.publish(wrap, recipientRelays(peerPub))
            }
        }
        db.messageDao().deleteDialog(dialogKey)
        val existing = db.dialogStateDao().getOne(dialogKey)
        if (existing != null) {
            db.dialogStateDao().upsert(existing.copy(pinnedEventId = null, pinnedPreview = null))
        }
        _actionNotice.value = "Chat history permanently shredded"
    }

    suspend fun updateGroupSettings(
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
        tagsRaw: String = "",
        isChannel: Boolean? = null,
        usernameRaw: String? = null,
        isPrivate: Boolean? = null
    ) = withContext(Dispatchers.IO) {
        val existing = db.groupDao().getByKey(chatKey) ?: return@withContext
        val selfPub = _selfPubkey.value
        val actorMember = selfPub?.let { db.groupDao().getMember(chatKey, it) }
        val isOwner = existing.ownerPubkey == selfPub || actorMember?.role == GroupRoles.OWNER
        if (!isOwner && !GroupRoles.hasAdminPermission(actorMember) { it.canChangeInfo }) {
            _actionNotice.value = "Missing permission to change info & rules"
            return@withContext
        }
        val finalPrivate = isPrivate ?: existing.isPrivate
        val finalUsername: String? = if (finalPrivate) {
            null
        } else if (usernameRaw != null) {
            val cleanHandle = normalizeUsername(usernameRaw)
            if (cleanHandle.isEmpty()) {
                null
            } else {
                when (val check = checkGroupUsernameAvailability(cleanHandle, excludeChatKey = chatKey)) {
                    is UsernameAvailability.Available -> check.handle
                    is UsernameAvailability.Taken -> {
                        _actionNotice.value = "@$cleanHandle is already taken"
                        return@withContext
                    }
                    is UsernameAvailability.Invalid -> {
                        _actionNotice.value = check.message
                        return@withContext
                    }
                    else -> existing.username
                }
            }
        } else {
            existing.username
        }
        val parsedTags = parseTagsInput(tagsRaw)
        val updated = existing.copy(
            name = name.trim().take(128).ifEmpty { existing.name },
            username = finalUsername,
            isPrivate = finalPrivate,
            about = about.trim().take(1024),
            isChannel = isChannel ?: existing.isChannel,
            isBroadcastOnly = isBroadcastOnly,
            slowModeSec = slowModeSec.coerceAtLeast(0),
            canSendMedia = canSendMedia,
            canSendLinks = canSendLinks,
            canAddMembers = canAddMembers,
            antiSpamEnabled = antiSpamEnabled,
            blockedWords = blockedWords.trim(),
            tags = serializeTags(parsedTags)
        )
        db.groupDao().upsert(updated)
        val sec = secretBytes ?: return@withContext
        val now = NostrEvent.unixNow()
        val tags = mutableListOf(
            listOf("h", existing.groupId),
            listOf("name", updated.name ?: existing.groupId),
            listOf("about", updated.about.orEmpty()),
            listOf("mariagram_perm", JSONObject().apply {
                put("broadcast", isBroadcastOnly)
                put("slow", slowModeSec)
                put("media", canSendMedia)
                put("links", canSendLinks)
                put("add", canAddMembers)
                put("antispam", antiSpamEnabled)
                put("private", finalPrivate)
            }.toString())
        )
        if (updated.isChannel) tags.add(listOf("t", "channel"))
        if (finalPrivate) {
            tags.add(listOf("private"))
        } else {
            tags.add(listOf("public"))
            if (finalUsername != null) {
                tags.add(listOf("username", finalUsername))
                tags.add(listOf("t", groupUsernameTag(finalUsername)))
            }
        }
        tags.add(listOf("t", MARIAGRAM_NETWORK_TAG))
        tags.add(listOf("t", "mariagram-group"))
        tags.add(listOf("client", MARIAGRAM_CLIENT))
        tags.add(listOf("mariagram_tags", JSONArray(parsedTags).toString()))
        parsedTags.forEach { t -> tags.add(listOf("t", t)) }
        if (isBroadcastOnly) tags.add(listOf("closed"))
        val signedTags = selfPub?.let {
            MariagramEnvelope.attachPublicProof(tags, it, 9002, now, existing.groupId, "")
        } ?: tags
        val ev = NostrEvent(
            kind = 9002,
            createdAt = now,
            tags = signedTags,
            content = ""
        ).sign(sec)
        if (ev != null) relayPool.publish(ev, resolveGroupTargetRelays(existing.relay, _relays.value))
        publishGroupDirectoryCard(updated)
        _actionNotice.value = if (finalPrivate) {
            "Saved as Private (removed from public directory & username cleared)"
        } else {
            "Group/channel settings updated"
        }
    }

    suspend fun setGroupMemberRole(chatKey: String, targetPubkey: String, newRole: String) = withContext(Dispatchers.IO) {
        val defaultPermsJson = when (newRole) {
            GroupRoles.OWNER -> AdminPermissions.ownerDefaults().toJson()
            GroupRoles.ADMIN -> AdminPermissions.adminDefaults().toJson()
            GroupRoles.MOD -> AdminPermissions.modDefaults().toJson()
            GroupRoles.MUTED, GroupRoles.BANNED -> MemberRestrictions.readOnly().toJson()
            else -> MemberRestrictions.defaultAllowed().toJson()
        }
        val existing = db.groupDao().getMember(chatKey, targetPubkey)
        updateMemberPermissionsAndRole(
            chatKey = chatKey,
            targetPubkey = targetPubkey,
            newRole = newRole,
            customTitle = existing?.customTitle.orEmpty(),
            permissionsJson = defaultPermsJson,
            mutedUntilSec = if (newRole == GroupRoles.MUTED) existing?.mutedUntilSec ?: 0L else 0L
        )
    }

    suspend fun updateMemberPermissionsAndRole(
        chatKey: String,
        targetPubkey: String,
        newRole: String,
        customTitle: String = "",
        permissionsJson: String = "",
        mutedUntilSec: Long = 0L
    ) = withContext(Dispatchers.IO) {
        val group = db.groupDao().getByKey(chatKey) ?: return@withContext
        val selfPub = _selfPubkey.value
        val actorMember = selfPub?.let { db.groupDao().getMember(chatKey, it) }
        val actorRole = if (group.ownerPubkey == selfPub) GroupRoles.OWNER else (actorMember?.role ?: GroupRoles.MEMBER)
        val targetExisting = db.groupDao().getMember(chatKey, targetPubkey)
        if (selfPub != targetPubkey && actorRole != GroupRoles.OWNER) {
            val needPromote = GroupRoles.isPrivileged(newRole) || GroupRoles.isPrivileged(targetExisting?.role)
            val allowed = if (needPromote) {
                GroupRoles.hasAdminPermission(actorMember) { it.canPromoteAdmins }
            } else {
                GroupRoles.hasAdminPermission(actorMember) { it.canBanUsers }
            }
            if (!allowed || !GroupRoles.canModerate(actorRole, targetExisting?.role)) {
                _actionNotice.value = "Insufficient admin permissions"
                return@withContext
            }
        }
        val cleanTitle = customTitle.trim().take(24)
        db.groupDao().upsertMember(
            GroupMemberEntity(
                chatKey = chatKey,
                pubkey = targetPubkey,
                role = newRole,
                mutedUntilSec = mutedUntilSec,
                customTitle = cleanTitle,
                permissionsJson = permissionsJson
            )
        )
        val activeCount = db.groupDao().getMembers(chatKey).size.coerceAtLeast(1)
        db.groupDao().updateMemberCount(chatKey, activeCount)

        val sec = secretBytes ?: return@withContext
        val ev = if (newRole == GroupRoles.BANNED) {
            NostrEvent(
                kind = 9001,
                createdAt = NostrEvent.unixNow(),
                tags = listOf(listOf("h", group.groupId), listOf("p", targetPubkey)),
                content = ""
            ).sign(sec)
        } else {
            val evTags = mutableListOf(
                listOf("h", group.groupId),
                listOf("p", targetPubkey),
                listOf("role", newRole)
            )
            if (cleanTitle.isNotEmpty()) evTags.add(listOf("title", cleanTitle))
            if (permissionsJson.isNotBlank()) evTags.add(listOf("mariagram_member_perm", permissionsJson))
            if (mutedUntilSec > 0L) evTags.add(listOf("muted_until", mutedUntilSec.toString()))
            NostrEvent(
                kind = 9000,
                createdAt = NostrEvent.unixNow(),
                tags = evTags,
                content = ""
            ).sign(sec)
        }
        if (ev != null) relayPool.publish(ev, listOf(group.relay))
        _actionNotice.value = "Updated member role & permissions"
    }

    suspend fun inviteMemberToGroup(
        chatKey: String,
        queryOrPubkey: String,
        role: String = GroupRoles.MEMBER
    ): Boolean = withContext(Dispatchers.IO) {
        val group = db.groupDao().getByKey(chatKey) ?: return@withContext false
        val selfPub = _selfPubkey.value
        val actorMember = selfPub?.let { db.groupDao().getMember(chatKey, it) }
        val isStaffInvite = group.ownerPubkey == selfPub || GroupRoles.hasAdminPermission(actorMember) { it.canInviteUsers }
        if (!group.canAddMembers && !isStaffInvite) {
            _actionNotice.value = "Adding members is restricted to admins"
            return@withContext false
        }
        val pubkey = resolvePubkey(queryOrPubkey) ?: return@withContext false
        ensureProfileExists(pubkey)
        requestProfiles(listOf(pubkey))
        db.groupDao().upsertMember(GroupMemberEntity(chatKey = chatKey, pubkey = pubkey, role = role))
        val activeCount = db.groupDao().getMembers(chatKey).size.coerceAtLeast(1)
        db.groupDao().updateMemberCount(chatKey, activeCount)
        val sec = secretBytes
        if (sec != null) {
            val ev = NostrEvent(
                kind = 9000,
                createdAt = NostrEvent.unixNow(),
                tags = listOf(listOf("h", group.groupId), listOf("p", pubkey), listOf("role", role)),
                content = ""
            ).sign(sec)
            if (ev != null) relayPool.publish(ev, listOf(group.relay))
        }
        _actionNotice.value = "Member added"
        true
    }

    suspend fun transferGroupOwnership(chatKey: String, newOwnerPubkey: String) = withContext(Dispatchers.IO) {
        val group = db.groupDao().getByKey(chatKey) ?: return@withContext
        val selfPub = _selfPubkey.value ?: return@withContext
        val selfMember = db.groupDao().getMember(chatKey, selfPub)
        if (group.ownerPubkey != selfPub && selfMember?.role != GroupRoles.OWNER) {
            _actionNotice.value = "Only the group/channel owner can transfer ownership"
            return@withContext
        }
        db.groupDao().upsert(group.copy(ownerPubkey = newOwnerPubkey))
        db.groupDao().upsertMember(
            GroupMemberEntity(
                chatKey = chatKey,
                pubkey = newOwnerPubkey,
                role = GroupRoles.OWNER,
                customTitle = "Owner",
                permissionsJson = AdminPermissions.ownerDefaults().toJson()
            )
        )
        if (selfPub != newOwnerPubkey) {
            db.groupDao().upsertMember(
                GroupMemberEntity(
                    chatKey = chatKey,
                    pubkey = selfPub,
                    role = GroupRoles.ADMIN,
                    permissionsJson = AdminPermissions.adminDefaults().toJson()
                )
            )
        }
        val sec = secretBytes
        if (sec != null) {
            val ev = NostrEvent(
                kind = 9000,
                createdAt = NostrEvent.unixNow(),
                tags = listOf(listOf("h", group.groupId), listOf("p", newOwnerPubkey), listOf("role", GroupRoles.OWNER)),
                content = "Ownership transferred"
            ).sign(sec)
            if (ev != null) relayPool.publish(ev, listOf(group.relay))
        }
        _actionNotice.value = "Ownership transferred"
    }

    suspend fun leaveGroupOrChannel(chatKey: String) = withContext(Dispatchers.IO) {
        val group = db.groupDao().getByKey(chatKey) ?: return@withContext
        val selfPub = _selfPubkey.value
        if (selfPub != null) {
            db.groupDao().removeMember(chatKey, selfPub)
        }
        db.groupDao().upsert(group.copy(isJoined = false))
        val dKey = groupDialogKey(chatKey)
        db.messageDao().deleteDialog(dKey)
        db.dialogStateDao().delete(dKey)
        val sec = secretBytes
        if (sec != null) {
            val leaveEv = NostrEvent(
                kind = 9022,
                createdAt = NostrEvent.unixNow(),
                tags = listOf(listOf("h", group.groupId)),
                content = ""
            ).sign(sec)
            if (leaveEv != null) relayPool.publish(leaveEv, listOf(group.relay))
        }
        _actionNotice.value = "Left ${group.name ?: group.groupId}"
    }

    suspend fun deleteGroupOrChannel(chatKey: String) = withContext(Dispatchers.IO) {
        val group = db.groupDao().getByKey(chatKey) ?: return@withContext
        val selfPub = _selfPubkey.value
        val selfMember = selfPub?.let { db.groupDao().getMember(chatKey, it) }
        val isOwner = group.ownerPubkey == selfPub || selfMember?.role == GroupRoles.OWNER
        if (!isOwner) {
            leaveGroupOrChannel(chatKey)
            return@withContext
        }
        val sec = secretBytes
        if (sec != null) {
            val delEv = NostrEvent(
                kind = 9008,
                createdAt = NostrEvent.unixNow(),
                tags = listOf(listOf("h", group.groupId)),
                content = "Group deleted by owner"
            ).sign(sec)
            if (delEv != null) relayPool.publish(delEv, listOf(group.relay))
        }
        val dKey = groupDialogKey(chatKey)
        db.messageDao().deleteDialog(dKey)
        db.dialogStateDao().delete(dKey)
        db.groupDao().clearMembers(chatKey)
        db.groupDao().deleteByKey(chatKey)
        _actionNotice.value = "Deleted ${group.name ?: group.groupId}"
    }

    suspend fun removeGroupMember(chatKey: String, targetPubkey: String) = withContext(Dispatchers.IO) {
        val group = db.groupDao().getByKey(chatKey) ?: return@withContext
        db.groupDao().removeMember(chatKey, targetPubkey)
        val activeCount = db.groupDao().getMembers(chatKey).size.coerceAtLeast(1)
        db.groupDao().updateMemberCount(chatKey, activeCount)
        val sec = secretBytes ?: return@withContext
        val ev = NostrEvent(
            kind = 9001,
            createdAt = NostrEvent.unixNow(),
            tags = listOf(listOf("h", group.groupId), listOf("p", targetPubkey)),
            content = ""
        ).sign(sec)
        if (ev != null) relayPool.publish(ev, listOf(group.relay))
    }

    suspend fun banAndDeleteSpamMessage(dialogKey: String, eventId: String, senderPubkey: String) = withContext(Dispatchers.IO) {
        db.messageDao().deleteByEventId(eventId)
        val chatKey = extractGroupChatKey(dialogKey)
        if (chatKey != null) {
            val group = db.groupDao().getByKey(chatKey)
            val sec = secretBytes
            if (group != null && sec != null) {
                val delEv = NostrEvent(
                    kind = 9005,
                    createdAt = NostrEvent.unixNow(),
                    tags = listOf(listOf("h", group.groupId), listOf("e", eventId)),
                    content = "Spam removed"
                ).sign(sec)
                if (delEv != null) relayPool.publish(delEv, listOf(group.relay))
            }
            setGroupMemberRole(chatKey, senderPubkey, GroupRoles.BANNED)
        }
        _actionNotice.value = "Spam deleted & user banned"
    }

    suspend fun toggleContact(pubkey: String) = withContext(Dispatchers.IO) {
        val current = db.profileDao().getContacts().map { it.pubkey }.toMutableList()
        val adding = !current.contains(pubkey)
        if (adding) current.add(pubkey) else current.remove(pubkey)

        ensureProfileExists(pubkey)
        db.profileDao().clearAllContacts()
        current.forEach { p ->
            ensureProfileExists(p)
            db.profileDao().setContact(p, true)
        }
        val sec = secretBytes ?: return@withContext
        val tags = current.map { listOf("p", it) }
        val event = NostrEvent(
            kind = 3,
            createdAt = NostrEvent.unixNow(),
            tags = tags,
            content = ""
        ).sign(sec) ?: return@withContext
        relayPool.publish(event)
        requestProfiles(current)
    }

    suspend fun resolveTarget(query: String): String? = withContext(Dispatchers.IO) {
        val groupAddr = parseGroupAddress(query)
        if (groupAddr != null) {
            val (relay, groupId) = groupAddr
            val chatKey = joinGroup(relay, groupId)
            return@withContext groupDialogKey(chatKey)
        }
        val trimmed = query.trim()
        if (trimmed.startsWith("@") || (isValidUsername(trimmed) && !trimmed.contains('.') && !trimmed.contains('\''))) {
            val cleanHandle = normalizeUsername(trimmed)
            if (isValidUsername(cleanHandle)) {
                val localGroup = db.groupDao().findByUsername(cleanHandle)
                if (localGroup != null && !localGroup.isPrivate) {
                    return@withContext joinPublicGroup(localGroup)
                }
            }
        }
        val pubkey = resolvePubkey(query)
        if (pubkey != null) {
            ensureProfileExists(pubkey)
            requestProfiles(listOf(pubkey))
            return@withContext dmDialogKey(pubkey)
        }
        if (trimmed.startsWith("@") || (isValidUsername(trimmed) && !trimmed.contains('.') && !trimmed.contains('\''))) {
            val cleanHandle = normalizeUsername(trimmed)
            if (isValidUsername(cleanHandle)) {
                val remoteGroup = findPublicGroupByUsernameOnRelays(cleanHandle)
                if (remoteGroup != null && !remoteGroup.isPrivate) {
                    return@withContext joinPublicGroup(remoteGroup)
                }
            }
        }
        null
    }

    suspend fun joinMapGroup(pin: MapPin): String? = withContext(Dispatchers.IO) {
        val relay = pin.groupRelay ?: _groupRelay.value
        val gid = pin.groupId ?: return@withContext null
        val chatKey = joinGroup(relay, gid, pin.title, pin.lat, pin.lon, pin.geohash, pin.isChannel, pin.tags)
        groupDialogKey(chatKey)
    }

    suspend fun joinPublicGroup(group: GroupEntity): String = withContext(Dispatchers.IO) {
        val chatKey = joinGroup(
            relay = group.relay,
            groupId = group.groupId,
            title = group.name,
            lat = group.latitude,
            lon = group.longitude,
            geohash = group.geohash,
            isChannel = group.isChannel,
            tags = parseTagsInput(group.tags)
        )
        groupDialogKey(chatKey)
    }

    suspend fun createGroup(
        title: String,
        memberPubkeys: List<String>,
        isChannel: Boolean = false,
        lat: Double? = null,
        lon: Double? = null,
        tagsRaw: String = "",
        usernameRaw: String = "",
        isPrivate: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        val sec = secretBytes ?: return@withContext null
        val selfPub = _selfPubkey.value ?: return@withContext null
        val relay = _groupRelay.value
        val groupId = Bech32.toHex(NostrCrypto.randomBytes(8))
        val target = listOf(relay)
        val effectiveIsPrivate = isPrivate
        val effectiveLat = if (effectiveIsPrivate) null else lat
        val effectiveLon = if (effectiveIsPrivate) null else lon
        val gh = if (effectiveLat != null && effectiveLon != null) Geohash.encode(effectiveLat, effectiveLon, precision = 5) else null
        val tagList = parseTagsInput(tagsRaw)
        val finalUsername: String? = if (effectiveIsPrivate) {
            null
        } else {
            val clean = normalizeUsername(usernameRaw)
            if (clean.isEmpty()) {
                null
            } else {
                when (val check = checkGroupUsernameAvailability(clean)) {
                    is UsernameAvailability.Available -> check.handle
                    is UsernameAvailability.Taken -> {
                        _actionNotice.value = "@$clean is already taken"
                        return@withContext null
                    }
                    is UsernameAvailability.Invalid -> {
                        _actionNotice.value = check.message
                        return@withContext null
                    }
                    else -> null
                }
            }
        }
        val now = NostrEvent.unixNow()

        val createEvent = NostrEvent(
            kind = 9007,
            createdAt = now,
            tags = listOf(listOf("h", groupId)),
            content = ""
        ).sign(sec) ?: return@withContext null
        relayPool.publish(createEvent, target)

        val metaTags = mutableListOf(
            listOf("h", groupId),
            listOf("name", title.trim()),
            listOf("t", MARIAGRAM_NETWORK_TAG),
            listOf("t", "mariagram-group"),
            listOf("client", MARIAGRAM_CLIENT)
        )
        if (effectiveIsPrivate) {
            metaTags.add(listOf("private"))
        } else {
            metaTags.add(listOf("public"))
            if (finalUsername != null) {
                metaTags.add(listOf("username", finalUsername))
                metaTags.add(listOf("t", groupUsernameTag(finalUsername)))
            }
        }
        if (gh != null) metaTags.add(listOf("g", gh))
        if (isChannel) metaTags.add(listOf("t", "channel"))
        tagList.forEach { t -> metaTags.add(listOf("t", t)) }

        val signedMetaTags = MariagramEnvelope.attachPublicProof(metaTags, selfPub, 9002, now, groupId, "")
        val metaEvent = NostrEvent(
            kind = 9002,
            createdAt = now,
            tags = signedMetaTags,
            content = ""
        ).sign(sec)
        if (metaEvent != null) relayPool.publish(metaEvent, target)

        if (!effectiveIsPrivate && (gh != null || tagList.isNotEmpty())) {
            val announceTags = mutableListOf(
                listOf("t", MARIAGRAM_NETWORK_TAG),
                listOf("t", "mariagram-group"),
                listOf("client", MARIAGRAM_CLIENT),
                listOf("r", "${relay.removePrefix("wss://")}'$groupId")
            )
            if (finalUsername != null) {
                announceTags.add(listOf("username", finalUsername))
                announceTags.add(listOf("t", groupUsernameTag(finalUsername)))
            }
            if (gh != null) announceTags.add(listOf("g", gh))
            if (isChannel) announceTags.add(listOf("t", "channel"))
            tagList.forEach { t -> announceTags.add(listOf("t", t)) }
            val announceContent = "Created local group: ${title.trim()}"
            val signedAnnounceTags = MariagramEnvelope.attachPublicProof(announceTags, selfPub, 1, now, gh.orEmpty(), announceContent)
            val announce = NostrEvent(
                kind = 1,
                createdAt = now,
                tags = signedAnnounceTags,
                content = announceContent
            ).sign(sec)
            if (announce != null) relayPool.publish(announce)
        }

        val chatKey = groupChatKey(relay, groupId)
        val members = (listOf(selfPub) + memberPubkeys).distinct()
        val groupEntity = GroupEntity(
            chatKey = chatKey,
            relay = relay,
            groupId = groupId,
            name = title.trim(),
            username = finalUsername,
            isPrivate = effectiveIsPrivate,
            memberCount = members.size,
            isChannel = isChannel,
            isJoined = true,
            geohash = gh,
            latitude = effectiveLat,
            longitude = effectiveLon,
            ownerPubkey = selfPub,
            isBroadcastOnly = isChannel,
            tags = serializeTags(tagList),
            isMariagramGroup = true
        )
        db.groupDao().upsert(groupEntity)
        if (!effectiveIsPrivate) {
            publishGroupDirectoryCard(groupEntity)
        }
        db.groupDao().clearMembers(chatKey)
        members.forEach { pub ->
            val role = if (pub == selfPub) GroupRoles.OWNER else GroupRoles.MEMBER
            val permsJson = if (pub == selfPub) AdminPermissions.ownerDefaults().toJson() else ""
            db.groupDao().upsertMember(
                GroupMemberEntity(
                    chatKey = chatKey,
                    pubkey = pub,
                    role = role,
                    customTitle = if (pub == selfPub) "Owner" else "",
                    permissionsJson = permsJson
                )
            )
            if (pub != selfPub) {
                val addEv = NostrEvent(
                    kind = 9000,
                    createdAt = NostrEvent.unixNow(),
                    tags = listOf(listOf("h", groupId), listOf("p", pub), listOf("role", role)),
                    content = ""
                ).sign(sec)
                if (addEv != null) relayPool.publish(addEv, target)
            }
        }
        subscribeGroups()
        groupDialogKey(chatKey)
    }

    suspend fun publishStory(text: String) = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isEmpty()) return@withContext
        val sec = secretBytes ?: return@withContext
        val selfPub = _selfPubkey.value ?: return@withContext
        val now = NostrEvent.unixNow()
        val signedStoryTags = MariagramEnvelope.attachPublicProof(listOf(listOf("t", "mariagram-story")), selfPub, 1, now, "", clean)
        val ev = NostrEvent(
            kind = 1,
            createdAt = now,
            tags = signedStoryTags,
            content = clean
        ).sign(sec) ?: return@withContext
        relayPool.publish(ev)
        db.storyDao().insertIgnore(
            StoryEntity(
                eventId = ev.id,
                pubkey = selfPub,
                text = clean,
                createdAt = now,
                viewed = true
            )
        )
    }

    suspend fun markStoryViewed(eventId: String) = withContext(Dispatchers.IO) {
        db.storyDao().markViewed(eventId)
    }

    suspend fun editStory(eventId: String, newText: String) = withContext(Dispatchers.IO) {
        val clean = newText.trim().take(400)
        if (clean.isEmpty()) return@withContext
        val existing = db.storyDao().getById(eventId) ?: return@withContext
        if (existing.pubkey != _selfPubkey.value) return@withContext
        db.storyDao().updateText(eventId, clean)
        val sec = secretBytes
        val selfPub = _selfPubkey.value
        if (sec != null && selfPub != null) {
            val now = NostrEvent.unixNow()
            val signedTags = MariagramEnvelope.attachPublicProof(
                listOf(listOf("t", "mariagram-story"), listOf("e", eventId, "", "edit")),
                selfPub,
                1,
                now,
                "",
                clean
            )
            val ev = NostrEvent(
                kind = 1,
                createdAt = now,
                tags = signedTags,
                content = clean
            ).sign(sec)
            if (ev != null) relayPool.publish(ev)
        }
        _actionNotice.value = "Story updated"
    }

    suspend fun deleteStory(eventId: String) = withContext(Dispatchers.IO) {
        db.storyDao().deleteById(eventId)
        val sec = secretBytes
        val selfPub = _selfPubkey.value
        if (sec != null && selfPub != null) {
            val now = NostrEvent.unixNow()
            val signedTags = MariagramEnvelope.attachPublicProof(listOf(listOf("e", eventId)), selfPub, 5, now, "", "Story deleted")
            val ev = NostrEvent(
                kind = 5,
                createdAt = now,
                tags = signedTags,
                content = "Story deleted"
            ).sign(sec)
            if (ev != null) relayPool.publish(ev)
        }
        _actionNotice.value = "Story deleted"
    }

    suspend fun toggleStoryLike(eventId: String) = withContext(Dispatchers.IO) {
        val story = db.storyDao().getById(eventId) ?: return@withContext
        val nextLiked = !story.isLikedByMe
        val nextCount = (story.likeCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
        db.storyDao().setLikeState(eventId, nextCount, nextLiked)
        publishLikeReaction(targetId = eventId, targetPubkey = story.pubkey, extraTag = null, isRemove = !nextLiked)
    }

    suspend fun toggleProfileLike(pubkey: String) = withContext(Dispatchers.IO) {
        ensureProfileExists(pubkey)
        val profile = db.profileDao().getByPubkey(pubkey) ?: return@withContext
        val nextLiked = !profile.isLikedByMe
        val nextCount = (profile.likeCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
        db.profileDao().setLikeState(pubkey, nextCount, nextLiked)
        publishLikeReaction(targetId = null, targetPubkey = pubkey, extraTag = null, isRemove = !nextLiked)
    }

    suspend fun toggleGroupLike(chatKey: String) = withContext(Dispatchers.IO) {
        val group = db.groupDao().getByKey(chatKey) ?: return@withContext
        val nextLiked = !group.isLikedByMe
        val nextCount = (group.likeCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
        db.groupDao().setLikeState(chatKey, nextCount, nextLiked)
        val sec = secretBytes ?: return@withContext
        val selfPub = _selfPubkey.value ?: return@withContext
        val now = NostrEvent.unixNow()
        val op = if (nextLiked) "add" else "remove"
        val content = if (nextLiked) "❤️" else ""
        val tags = MariagramEnvelope.attachPublicProof(
            listOf(
                listOf("h", group.groupId),
                listOf("a", "39000:${group.groupId}"),
                listOf("mariagram_op", op)
            ),
            selfPub,
            7,
            now,
            group.groupId,
            content
        )
        val ev = NostrEvent(
            kind = 7,
            createdAt = now,
            tags = tags,
            content = content
        ).sign(sec)
        if (ev != null) relayPool.publish(ev, resolveGroupTargetRelays(group.relay, _relays.value))
    }

    suspend fun clearOwnMapPin() = withContext(Dispatchers.IO) {
        val selfPub = _selfPubkey.value ?: return@withContext
        val existing = db.profileDao().getByPubkey(selfPub) ?: return@withContext
        db.profileDao().upsert(existing.copy(geohash = null, latitude = null, longitude = null))
        _actionNotice.value = "Map check-in removed"
    }

    private fun publishLikeReaction(
        targetId: String?,
        targetPubkey: String?,
        extraTag: List<String>?,
        isRemove: Boolean = false
    ) {
        val sec = secretBytes ?: return
        val selfPub = _selfPubkey.value ?: return
        val now = NostrEvent.unixNow()
        val op = if (isRemove) "remove" else "add"
        val content = if (isRemove) "" else "+"
        val tags = mutableListOf<List<String>>()
        if (!targetId.isNullOrBlank()) tags.add(listOf("e", targetId))
        if (!targetPubkey.isNullOrBlank()) tags.add(listOf("p", targetPubkey))
        tags.add(listOf("mariagram_op", op))
        if (extraTag != null) tags.add(extraTag)
        val signedTags = MariagramEnvelope.attachPublicProof(tags, selfPub, 7, now, "", content)
        val ev = NostrEvent(
            kind = 7,
            createdAt = now,
            tags = signedTags,
            content = content
        ).sign(sec) ?: return
        relayPool.publish(ev)
    }

    suspend fun sendTextMessage(
        dialogKey: String,
        text: String,
        replyTo: MessageEntity? = null,
        replySenderLabel: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isEmpty()) return@withContext false
        sendStructuredMessage(
            dialogKey = dialogKey,
            text = clean,
            messageType = "TEXT",
            extraJson = null,
            extraTags = emptyList(),
            replyTo = replyTo,
            replySenderLabel = replySenderLabel
        )
    }

    suspend fun sendPollMessage(
        dialogKey: String,
        question: String,
        options: List<String>
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanQ = question.trim()
        val cleanOpts = options.map { it.trim() }.filter { it.isNotEmpty() }.take(6)
        if (cleanQ.isEmpty() || cleanOpts.size < 2) return@withContext false

        val optsArray = JSONArray()
        cleanOpts.forEach { optsArray.put(JSONObject().put("text", it).put("votes", 0)) }
        val payload = JSONObject()
            .put("question", cleanQ)
            .put("options", optsArray)
            .put("votedIndex", -1)
        return@withContext sendStructuredMessage(
            dialogKey = dialogKey,
            text = "Poll: $cleanQ",
            messageType = "POLL",
            extraJson = payload.toString(),
            extraTags = listOf(listOf("t", "poll"))
        )
    }

    suspend fun votePoll(eventId: String, optionIndex: Int) = withContext(Dispatchers.IO) {
        val msg = db.messageDao().getByEventId(eventId) ?: return@withContext
        val raw = msg.extraJson ?: return@withContext
        try {
            val obj = JSONObject(raw)
            val arr = obj.getJSONArray("options")
            val prevIdx = obj.optInt("votedIndex", -1)
            if (prevIdx == optionIndex || optionIndex !in 0 until arr.length()) return@withContext
            if (prevIdx in 0 until arr.length()) {
                val prevOpt = arr.getJSONObject(prevIdx)
                prevOpt.put("votes", (prevOpt.optInt("votes", 0) - 1).coerceAtLeast(0))
            }
            val nextOpt = arr.getJSONObject(optionIndex)
            nextOpt.put("votes", nextOpt.optInt("votes", 0) + 1)
            obj.put("votedIndex", optionIndex)
            db.messageDao().updateExtraJson(eventId, obj.toString())
        } catch (_: Exception) {
        }
    }

    suspend fun sendLocationMessage(
        dialogKey: String,
        lat: Double,
        lon: Double,
        label: String
    ): Boolean = withContext(Dispatchers.IO) {
        val gh = Geohash.encode(lat, lon, precision = 6)
        val payload = JSONObject()
            .put("lat", lat)
            .put("lon", lon)
            .put("geohash", gh)
            .put("label", label.ifBlank { "Shared Location" })
        sendStructuredMessage(
            dialogKey = dialogKey,
            text = "Location: ${label.ifBlank { gh }}",
            messageType = "LOCATION",
            extraJson = payload.toString(),
            extraTags = listOf(listOf("g", gh))
        )
    }

    suspend fun sendAvatarSticker(
        dialogKey: String,
        pose: AvatarPose,
        animName: String = pose.name
    ): Boolean = withContext(Dispatchers.IO) {
        val selfPub = _selfPubkey.value ?: return@withContext false
        val selfProf = db.profileDao().getByPubkey(selfPub)
        val avatarJson = selfProf?.avatarJson ?: AvatarConfig.fromSeed(selfPub).toJsonString()
        val payload = JSONObject()
            .put("pose", pose.name)
            .put("anim", animName)
            .put("avatar", avatarJson)
        sendStructuredMessage(
            dialogKey = dialogKey,
            text = "[Sticker: ${animName.lowercase().replaceFirstChar { it.uppercase() }}]",
            messageType = "STICKER",
            extraJson = payload.toString(),
            extraTags = listOf(listOf("t", "mariagram-sticker"))
        )
    }

    private suspend fun sendStructuredMessage(
        dialogKey: String,
        text: String,
        messageType: String,
        extraJson: String?,
        extraTags: List<List<String>>,
        replyTo: MessageEntity? = null,
        replySenderLabel: String? = null
    ): Boolean {
        val sec = secretBytes ?: return false
        val selfPub = _selfPubkey.value ?: return false
        val now = NostrEvent.unixNow()
        val autoDel = db.dialogStateDao().getOne(dialogKey)?.autoDeleteSec ?: 0L
        val expiresAt = if (autoDel > 0L) now + autoDel else 0L

        val eventId: String
        if (!isGroupDialog(dialogKey)) {
            val peerPub = extractDmPubkey(dialogKey) ?: return false
            val tags = mutableListOf(listOf("p", peerPub))
            tags.addAll(extraTags)
            if (replyTo != null) {
                tags.add(listOf("e", replyTo.eventId, "", "reply"))
            }
            if (messageType != "TEXT" && extraJson != null) {
                tags.add(listOf("mariagram_type", messageType, extraJson))
            }
            val signedDmTags = MariagramEnvelope.attachDmAuth(tags, sec, peerPub, 14, now, text)
            val rumor = Nip59.makeRumor(
                senderPublicHex = selfPub,
                kind = 14,
                tags = signedDmTags,
                content = text,
                createdAt = now
            )
            val pad = _transportConfig.value.coverPaddingEnabled
            val peerWrap = Nip59.wrap(sec, rumor, peerPub, padToUniformBucket = pad, powBits = 4) ?: return false
            val dmTargets = (recipientRelays(peerPub) + _relays.value).distinct()
            if (relayPool.relayStatuses.value.none { it.state == RelayState.CONNECTED }) {
                relayPool.reconnectDisconnected(resetBackoff = true, staleConnectingMs = 10_000L)
            }
            relayPool.publish(peerWrap, dmTargets)
            storeOutgoingBlindCapsule(peerWrap, recipientPubkey = peerPub)
            if (peerPub != selfPub) {
                val selfWrap = Nip59.wrap(sec, rumor, selfPub, padToUniformBucket = pad, powBits = 4)
                if (selfWrap != null) relayPool.publish(selfWrap, _relays.value)
            }
            eventId = rumor.id
        } else {
            val chatKey = extractGroupChatKey(dialogKey) ?: return false
            val group = db.groupDao().getByKey(chatKey) ?: return false
            val senderMember = db.groupDao().getMember(chatKey, selfPub)
            val selfRole = senderMember?.role
                ?: if (group.ownerPubkey == selfPub) GroupRoles.OWNER else GroupRoles.MEMBER
            val recent = db.messageDao().getRecentBySender(dialogKey, selfPub, now - 300L)
            when (val verdict = SpamShield.evaluate(group, selfRole, text, recent, now, senderMember, messageType)) {
                is AntiSpamVerdict.Blocked -> {
                    _actionNotice.value = verdict.reason
                    if (verdict.autoMute) {
                        db.groupDao().upsertMember(
                            GroupMemberEntity(chatKey, selfPub, role = GroupRoles.MUTED, mutedUntilSec = now + 3600L)
                        )
                    }
                    return false
                }
                AntiSpamVerdict.Allowed -> Unit
            }

            val tags = mutableListOf(listOf("h", group.groupId))
            tags.addAll(extraTags)
            if (replyTo != null) {
                tags.add(listOf("e", replyTo.eventId, group.relay, "reply"))
            }
            if (messageType != "TEXT" && extraJson != null) {
                tags.add(listOf("mariagram_type", messageType, extraJson))
            }
            val signedGroupTags = MariagramEnvelope.attachPublicProof(tags, selfPub, 9, now, group.groupId, text)
            val event = NostrEvent(
                kind = 9,
                createdAt = now,
                tags = signedGroupTags,
                content = text
            ).sign(sec) ?: return false
            if (relayPool.relayStatuses.value.none { it.state == RelayState.CONNECTED }) {
                relayPool.reconnectDisconnected(resetBackoff = true, staleConnectingMs = 10_000L)
            }
            val groupTargets = resolveGroupTargetRelays(group.relay, _relays.value)
            pendingGroupEventRelays[event.id] = group.relay
            if (pendingGroupEventRelays.size > 200) pendingGroupEventRelays.clear()
            relayPool.publish(event, groupTargets)
            eventId = event.id
        }

        db.messageDao().insertIgnore(
            MessageEntity(
                eventId = eventId,
                dialogKey = dialogKey,
                senderPubkey = selfPub,
                isOutgoing = true,
                dateSec = now,
                text = text,
                unread = false,
                replyToEventId = replyTo?.eventId,
                replyToText = replyTo?.text?.ifBlank { "Attachment" }?.take(120),
                replyToSender = replySenderLabel,
                expiresAtSec = expiresAt,
                messageType = messageType,
                extraJson = extraJson
            )
        )
        saveDraft(dialogKey, "")
        if (messageType == "TEXT" && text.startsWith("/")) {
            evaluateChatSlashCommand(dialogKey, text, triggerEventId = eventId)
        }
        return true
    }

    suspend fun scheduleTextMessage(dialogKey: String, text: String, delaySec: Long) = withContext(Dispatchers.IO) {
        val clean = text.trim()
        val selfPub = _selfPubkey.value ?: return@withContext
        if (clean.isEmpty()) return@withContext
        val now = NostrEvent.unixNow()
        val schedAt = now + delaySec.coerceAtLeast(10L)
        db.messageDao().insertIgnore(
            MessageEntity(
                eventId = "sched_${now}_${System.nanoTime()}",
                dialogKey = dialogKey,
                senderPubkey = selfPub,
                isOutgoing = true,
                dateSec = schedAt,
                text = clean,
                scheduledAtSec = schedAt,
                messageType = "TEXT"
            )
        )
        _actionNotice.value = "Scheduled message for ${delaySec}s"
    }

    private suspend fun dispatchDueScheduledMessages(nowSec: Long) {
        val due = db.messageDao().getDueScheduledMessages(nowSec)
        due.forEach { msg ->
            db.messageDao().deleteByEventId(msg.eventId)
            sendTextMessage(msg.dialogKey, msg.text)
        }
    }

    // --- Bots, Mini-Apps & Games ---

    suspend fun ensureStarterBots() = withContext(Dispatchers.IO) {
        if (db.botAppDao().getAll().isEmpty()) {
            BotEngine.createBuiltInPresets(NostrEvent.unixNow()).forEach {
                db.botAppDao().upsert(it)
            }
        }
    }

    suspend fun createBotOrApp(
        name: String,
        username: String,
        description: String,
        appType: String,
        gameKind: String,
        commands: List<Pair<String, String>>
    ): BotAppEntity = withContext(Dispatchers.IO) {
        val secHex = NostrCrypto.generateSecretKeyHex()
        val pubHex = NostrCrypto.derivePublicKeyHex(secHex) ?: secHex
        val bot = BotAppEntity(
            botId = BotEngine.generateBotId(name),
            name = name.trim().take(48),
            username = username.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9_]"), "").ifEmpty { "my_app" },
            description = description.trim().take(240),
            botPubkey = pubHex,
            botSecretHex = secHex,
            appType = appType,
            gameKind = gameKind,
            commandsJson = BotEngine.buildCommandsJson(commands),
            highScore = 0,
            isActive = true,
            createdAt = NostrEvent.unixNow()
        )
        db.botAppDao().upsert(bot)
        runCatching { refreshAuraSnapshots() }
        bot
    }

    suspend fun editBotOrApp(
        botId: String,
        name: String,
        username: String,
        description: String,
        appType: String,
        gameKind: String,
        commands: List<Pair<String, String>>
    ) = withContext(Dispatchers.IO) {
        val existing = db.botAppDao().getById(botId) ?: return@withContext
        val updated = existing.copy(
            name = name.trim().take(48).ifEmpty { existing.name },
            username = username.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9_]"), "").ifEmpty { existing.username },
            description = description.trim().take(240),
            appType = appType,
            gameKind = gameKind,
            commandsJson = BotEngine.buildCommandsJson(commands)
        )
        db.botAppDao().upsert(updated)
        _actionNotice.value = "Updated ${updated.name}"
    }

    suspend fun createBotOrAppFlow(
        name: String,
        username: String,
        description: String,
        appType: String,
        gameKind: String,
        flowJson: String
    ): BotAppEntity = withContext(Dispatchers.IO) {
        val secHex = NostrCrypto.generateSecretKeyHex()
        val pubHex = NostrCrypto.derivePublicKeyHex(secHex) ?: secHex
        val bot = BotAppEntity(
            botId = BotEngine.generateBotId(name),
            name = name.trim().take(48),
            username = username.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9_]"), "").ifEmpty { "my_flow_bot" },
            description = description.trim().take(240),
            botPubkey = pubHex,
            botSecretHex = secHex,
            appType = appType,
            gameKind = gameKind,
            commandsJson = flowJson,
            highScore = 0,
            isActive = true,
            createdAt = NostrEvent.unixNow()
        )
        db.botAppDao().upsert(bot)
        _actionNotice.value = "Created flow bot ${bot.name}"
        runCatching { refreshAuraSnapshots() }
        bot
    }

    suspend fun editBotOrAppFlow(
        botId: String,
        name: String,
        username: String,
        description: String,
        appType: String,
        gameKind: String,
        flowJson: String
    ) = withContext(Dispatchers.IO) {
        val existing = db.botAppDao().getById(botId) ?: return@withContext
        val updated = existing.copy(
            name = name.trim().take(48).ifEmpty { existing.name },
            username = username.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9_]"), "").ifEmpty { existing.username },
            description = description.trim().take(240),
            appType = appType,
            gameKind = gameKind,
            commandsJson = flowJson
        )
        db.botAppDao().upsert(updated)
        _actionNotice.value = "Saved visual flow for ${updated.name}"
    }

    suspend fun duplicateBotOrApp(botId: String): BotAppEntity? = withContext(Dispatchers.IO) {
        val src = db.botAppDao().getById(botId) ?: return@withContext null
        val secHex = NostrCrypto.generateSecretKeyHex()
        val pubHex = NostrCrypto.derivePublicKeyHex(secHex) ?: secHex
        val copy = src.copy(
            botId = BotEngine.generateBotId("${src.name}_copy"),
            name = "${src.name} (Copy)".take(48),
            username = "${src.username}_copy".take(28),
            botPubkey = pubHex,
            botSecretHex = secHex,
            highScore = 0,
            likeCount = 0,
            isLikedByMe = false,
            createdAt = NostrEvent.unixNow()
        )
        db.botAppDao().upsert(copy)
        _actionNotice.value = "Cloned ${src.name} — edit its flow blocks to customize!"
        runCatching { refreshAuraSnapshots() }
        copy
    }

    suspend fun toggleBotLike(botId: String) = withContext(Dispatchers.IO) {
        val bot = db.botAppDao().getById(botId) ?: return@withContext
        val nextLiked = !bot.isLikedByMe
        val nextCount = (bot.likeCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
        db.botAppDao().setLikeState(botId, nextCount, nextLiked)
        if (nextLiked) {
            publishLikeReaction(targetId = null, targetPubkey = bot.botPubkey, extraTag = listOf("t", "mariagram-bot"))
        }
    }

    suspend fun deleteBotOrApp(botId: String) = withContext(Dispatchers.IO) {
        db.botAppDao().deleteById(botId)
        _actionNotice.value = "Bot / Mini-App deleted"
        runCatching { refreshAuraSnapshots() }
    }

    suspend fun updateBotHighScore(botId: String, score: Int) = withContext(Dispatchers.IO) {
        val existing = db.botAppDao().getById(botId) ?: return@withContext
        if (score > existing.highScore) {
            db.botAppDao().updateHighScore(botId, score)
        }
    }

    private suspend fun resolveSelfGroupRole(dialogKey: String): Pair<Boolean, String> {
        if (!isGroupDialog(dialogKey)) return false to GroupRoles.OWNER
        val selfPub = _selfPubkey.value ?: return true to GroupRoles.MEMBER
        val chatKey = extractGroupChatKey(dialogKey) ?: return true to GroupRoles.MEMBER
        val group = db.groupDao().getByKey(chatKey)
        val member = db.groupDao().getMember(chatKey, selfPub)
        val role = member?.role ?: if (group?.ownerPubkey == selfPub) GroupRoles.OWNER else GroupRoles.MEMBER
        return true to role
    }

    suspend fun sendMiniAppCard(dialogKey: String, bot: BotAppEntity): Boolean = withContext(Dispatchers.IO) {
        val (isGroup, role) = resolveSelfGroupRole(dialogKey)
        val flowDoc = com.example.bot.BotFlowDocument.decode(bot.commandsJson)
        if (isGroup && !GroupRoles.isPrivileged(role) && (flowDoc.adminOnlyInGroups || flowDoc.requiresAdminForAnyBlock())) {
            _actionNotice.value = "Only group admins or owners can deploy this bot in a group."
            return@withContext false
        }
        val payload = JSONObject()
            .put("botId", bot.botId)
            .put("name", bot.name)
            .put("username", bot.username)
            .put("description", bot.description)
            .put("appType", bot.appType)
            .put("gameKind", bot.gameKind)
            .put("highScore", bot.highScore)
            .put("botPubkey", bot.botPubkey)
            .put("commandsJson", bot.commandsJson)
        sendStructuredMessage(
            dialogKey = dialogKey,
            text = "${bot.name} (@${bot.username})",
            messageType = "MINIAPP",
            extraJson = payload.toString(),
            extraTags = listOf(listOf("t", "mariagram-miniapp"))
        )
    }

    private suspend fun applyEmittedBotActions(
        dialogKey: String,
        bot: BotAppEntity,
        actions: List<com.example.bot.BotEmittedAction>,
        triggerEventId: String? = null
    ): BotAppEntity? {
        val now = NostrEvent.unixNow()
        var launchTarget: BotAppEntity? = null
        val selfPub = _selfPubkey.value
        val senderName = selfPub?.let { db.profileDao().getByPubkey(it)?.name }?.takeIf { it.isNotBlank() } ?: "User"
        val groupChatKey = if (isGroupDialog(dialogKey)) extractGroupChatKey(dialogKey) else null
        val group = groupChatKey?.let { db.groupDao().getByKey(it) }

        actions.forEach { action ->
            when (action) {
                is com.example.bot.BotEmittedAction.ReplyText -> {
                    db.messageDao().insertIgnore(
                        MessageEntity(
                            eventId = "botreply_${now}_${System.nanoTime()}",
                            dialogKey = dialogKey,
                            senderPubkey = bot.botPubkey,
                            isOutgoing = false,
                            dateSec = now,
                            text = "[@${bot.username}] ${action.text}",
                            unread = false,
                            messageType = "TEXT"
                        )
                    )
                }
                is com.example.bot.BotEmittedAction.InteractiveCard -> {
                    val cardJson = action.payload.toJsonString()
                    // Publish inside group/channel only when allowed; always persist local chat card immediately.
                    if (isGroupDialog(dialogKey) && group != null && secretBytes != null) {
                        sendStructuredMessage(
                            dialogKey = dialogKey,
                            text = "${action.payload.title}\n${action.payload.body}",
                            messageType = "BOT_CARD",
                            extraJson = cardJson,
                            extraTags = listOf(listOf("t", "mariagram-bot-card"))
                        )
                    } else {
                        db.messageDao().insertIgnore(
                            MessageEntity(
                                eventId = "botcard_${now}_${System.nanoTime()}",
                                dialogKey = dialogKey,
                                senderPubkey = bot.botPubkey,
                                isOutgoing = false,
                                dateSec = now,
                                text = "${action.payload.title}\n${action.payload.body}",
                                unread = false,
                                messageType = "BOT_CARD",
                                extraJson = cardJson
                            )
                        )
                    }
                }
                is com.example.bot.BotEmittedAction.CreatePoll -> {
                    sendPollMessage(dialogKey, action.question, action.options)
                }
                is com.example.bot.BotEmittedAction.PinLatestMessage -> {
                    val latest = triggerEventId?.let { db.messageDao().getByEventId(it) }
                        ?: selfPub?.let { db.messageDao().getRecentBySender(dialogKey, it, now - 86_400L).firstOrNull() }
                    if (latest != null) pinMessage(dialogKey, latest)
                }
                is com.example.bot.BotEmittedAction.SetAutoDelete -> {
                    setAutoDeleteTimer(dialogKey, action.seconds)
                }
                is com.example.bot.BotEmittedAction.WarnMember -> {
                    db.messageDao().insertIgnore(
                        MessageEntity(
                            eventId = "botwarn_${now}_${System.nanoTime()}",
                            dialogKey = dialogKey,
                            senderPubkey = bot.botPubkey,
                            isOutgoing = false,
                            dateSec = now,
                            text = "⚠️ @${bot.username}: ${action.reason}",
                            unread = false,
                            messageType = "SYSTEM"
                        )
                    )
                }
                is com.example.bot.BotEmittedAction.DeleteTriggerMessage -> {
                    if (!triggerEventId.isNullOrBlank()) {
                        deleteMessage(triggerEventId)
                    }
                }
                is com.example.bot.BotEmittedAction.MuteMember -> {
                    _actionNotice.value = "@${bot.username}: muted rule applied for ${action.durationMinutes}m ($senderName)"
                }
                is com.example.bot.BotEmittedAction.LaunchGame -> {
                    launchTarget = bot.copy(gameKind = action.gameKind, appType = "GAME")
                }
                is com.example.bot.BotEmittedAction.Notice -> {
                    _actionNotice.value = action.text
                }
                is com.example.bot.BotEmittedAction.UpdateScore -> {
                    updateBotHighScore(bot.botId, action.newScore)
                }
            }
        }
        return launchTarget
    }

    private suspend fun evaluateChatSlashCommand(
        dialogKey: String,
        text: String,
        triggerEventId: String? = null
    ) {
        val (isGroup, role) = resolveSelfGroupRole(dialogKey)
        val chatKey = if (isGroup) extractGroupChatKey(dialogKey) else null
        val group = chatKey?.let { db.groupDao().getByKey(it) }
        val selfName = _selfPubkey.value?.let { db.profileDao().getByPubkey(it)?.name }?.takeIf { it.isNotBlank() } ?: "You"
        val bots = db.botAppDao().getAll().filter { it.isActive }
        if (bots.isEmpty()) return

        for (bot in bots) {
            val doc = com.example.bot.BotFlowDocument.decode(bot.commandsJson)
            val result = com.example.bot.BotFlowExecutor.execute(
                doc = doc,
                ctx = com.example.bot.BotExecutionContext(
                    bot = bot,
                    inputText = text,
                    senderName = selfName,
                    senderRole = role,
                    isGroup = isGroup,
                    isChannel = group?.isChannel == true,
                    chatName = group?.name ?: "Chat",
                    isButtonTapOnPostedCard = false,
                    dryRun = false
                )
            )
            if (!result.matched) continue
            if (!result.allowed) {
                _actionNotice.value = result.deniedReason ?: "Only group admins or owners can run this bot command."
                return
            }
            applyEmittedBotActions(dialogKey, bot, result.actions, triggerEventId)
            return
        }

        // Legacy fallback if no flow block matched a slash command
        val fallbackBot = bots.firstOrNull() ?: return
        val fallbackDoc = com.example.bot.BotFlowDocument.decode(fallbackBot.commandsJson)
        if (isGroup && !GroupRoles.isPrivileged(role) && fallbackDoc.adminOnlyInGroups) {
            _actionNotice.value = "Only group admins or owners can run bot commands in this group."
            return
        }
        val reply = BotEngine.evaluateSlashCommand(fallbackBot, text)
        val now = NostrEvent.unixNow()
        db.messageDao().insertIgnore(
            MessageEntity(
                eventId = "botreply_${now}_${System.nanoTime()}",
                dialogKey = dialogKey,
                senderPubkey = fallbackBot.botPubkey,
                isOutgoing = false,
                dateSec = now,
                text = "[@${fallbackBot.username}] $reply",
                unread = false,
                messageType = "TEXT"
            )
        )
    }

    suspend fun executeBotCardButton(
        dialogKey: String,
        card: com.example.bot.BotCardPayload,
        button: com.example.bot.BotCardButton
    ): BotAppEntity? = withContext(Dispatchers.IO) {
        val (isGroup, role) = resolveSelfGroupRole(dialogKey)
        if (isGroup && card.adminOnly && !GroupRoles.isPrivileged(role)) {
            _actionNotice.value = "Only group admins or owners can use this button."
            return@withContext null
        }
        val bot = db.botAppDao().getById(card.botId) ?: BotAppEntity(
            botId = card.botId,
            name = card.botName,
            username = card.botUsername,
            description = card.body,
            botPubkey = card.botPubkey,
            botSecretHex = "",
            appType = if (BotEngine.isDuelBot(card.gameKind)) "GAME" else "BOT",
            gameKind = card.gameKind,
            commandsJson = com.example.bot.BotFlowTemplates.forKind(card.gameKind).encode(),
            highScore = 0,
            isActive = true,
            createdAt = NostrEvent.unixNow()
        )
        val doc = com.example.bot.BotFlowDocument.decode(bot.commandsJson)
        val chatKey = if (isGroup) extractGroupChatKey(dialogKey) else null
        val group = chatKey?.let { db.groupDao().getByKey(it) }
        val selfName = _selfPubkey.value?.let { db.profileDao().getByPubkey(it)?.name }?.takeIf { it.isNotBlank() } ?: "You"
        val res = com.example.bot.BotFlowExecutor.execute(
            doc = doc,
            ctx = com.example.bot.BotExecutionContext(
                bot = bot,
                inputText = button.action,
                senderName = selfName,
                senderRole = role,
                isGroup = isGroup,
                isChannel = group?.isChannel == true,
                chatName = group?.name ?: "Chat",
                isButtonTapOnPostedCard = true,
                dryRun = false
            )
        )
        if (!res.allowed) {
            _actionNotice.value = res.deniedReason ?: "Only group admins or owners can use this action."
            return@withContext null
        }
        if (res.matched) {
            return@withContext applyEmittedBotActions(dialogKey, bot, res.actions)
        }
        null
    }

    suspend fun editMessage(eventId: String, newText: String) = withContext(Dispatchers.IO) {
        val clean = newText.trim()
        if (clean.isEmpty()) return@withContext
        val msg = db.messageDao().getByEventId(eventId) ?: return@withContext
        if (msg.messageType == "POLL" && !msg.extraJson.isNullOrBlank()) {
            runCatching {
                val obj = JSONObject(msg.extraJson)
                obj.put("question", clean)
                db.messageDao().updateExtraJson(eventId, obj.toString())
            }
            db.messageDao().updateText(eventId, "Poll: $clean")
        } else {
            db.messageDao().updateText(eventId, clean)
        }
        val chatKey = extractGroupChatKey(msg.dialogKey)
        val sec = secretBytes
        val selfPub = _selfPubkey.value
        if (sec != null && selfPub != null && chatKey != null) {
            val group = db.groupDao().getByKey(chatKey)
            if (group != null) {
                val now = NostrEvent.unixNow()
                val signedTags = MariagramEnvelope.attachPublicProof(
                    listOf(listOf("h", group.groupId), listOf("e", eventId, group.relay, "edit")),
                    selfPub,
                    9,
                    now,
                    group.groupId,
                    clean
                )
                val ev = NostrEvent(
                    kind = 9,
                    createdAt = now,
                    tags = signedTags,
                    content = clean
                ).sign(sec)
                if (ev != null) relayPool.publish(ev, resolveGroupTargetRelays(group.relay, _relays.value))
            }
        } else if (sec != null && selfPub != null) {
            val peerPub = extractDmPubkey(msg.dialogKey)
            if (peerPub != null && peerPub.matches(Regex("[0-9a-f]{64}"))) {
                val payload = JSONObject()
                    .put("eventId", eventId)
                    .put("text", clean)
                    .toString()
                sendDmControlSignal(peerPub, "EDIT", payload, "[Edit]")
            }
        }
    }

    suspend fun toggleReaction(dialogKey: String, eventId: String, emoji: String) = withContext(Dispatchers.IO) {
        val msg = db.messageDao().getByEventId(eventId) ?: return@withContext
        val selfPub = _selfPubkey.value ?: return@withContext
        ensureReactionLedgerLoaded()
        val normalizedEmoji = normalizeReactionEmoji(emoji)
        val existingSet = reactionLedger[eventId]?.get(normalizedEmoji)
        val legacyPresent = if (existingSet == null) {
            runCatching {
                val obj = if (msg.reactionsJson.isNullOrBlank()) JSONObject() else JSONObject(msg.reactionsJson)
                obj.optInt(normalizedEmoji, 0) > 0
            }.getOrDefault(false)
        } else false
        val isRemoving = (existingSet?.contains(selfPub) == true) || (existingSet == null && legacyPresent)
        applyReactionMutation(eventId, selfPub, normalizedEmoji, add = !isRemoving)

        val sec = secretBytes ?: return@withContext
        if (isGroupDialog(dialogKey)) {
            val chatKey = extractGroupChatKey(dialogKey)
            val group = chatKey?.let { db.groupDao().getByKey(it) }
            if (group != null) {
                val now = NostrEvent.unixNow()
                val op = if (isRemoving) "remove" else "add"
                val content = if (isRemoving) "" else normalizedEmoji
                val signedTags = MariagramEnvelope.attachPublicProof(
                    listOf(
                        listOf("e", eventId),
                        listOf("p", msg.senderPubkey),
                        listOf("h", group.groupId),
                        listOf("mariagram_op", op)
                    ),
                    selfPub,
                    7,
                    now,
                    group.groupId,
                    content
                )
                val reactEv = NostrEvent(
                    kind = 7,
                    createdAt = now,
                    tags = signedTags,
                    content = content
                ).sign(sec)
                if (reactEv != null) {
                    if (relayPool.relayStatuses.value.none { it.state == RelayState.CONNECTED }) {
                        relayPool.reconnectDisconnected(resetBackoff = true, staleConnectingMs = 10_000L)
                    }
                    relayPool.publish(reactEv, resolveGroupTargetRelays(group.relay, _relays.value))
                }
            }
        } else {
            val peerPub = extractDmPubkey(dialogKey) ?: return@withContext
            val payload = JSONObject()
                .put("eventId", eventId)
                .put("emoji", normalizedEmoji)
                .put("action", if (isRemoving) "remove" else "add")
                .toString()
            sendDmControlSignal(peerPub, "REACTION", payload, normalizedEmoji.ifBlank { "[Reaction]" })
        }
    }

    suspend fun forwardMessage(targetDialogKey: String, message: MessageEntity): Boolean = withContext(Dispatchers.IO) {
        val content = message.text.ifBlank { "[Forwarded attachment]" }
        sendTextMessage(targetDialogKey, content)
    }

    suspend fun deleteMessage(eventId: String) = withContext(Dispatchers.IO) {
        val msg = db.messageDao().getByEventId(eventId)
        db.messageDao().deleteByEventId(eventId)
        val sec = secretBytes ?: return@withContext
        val selfPub = _selfPubkey.value ?: return@withContext
        val now = NostrEvent.unixNow()
        if (msg != null) {
            val chatKey = extractGroupChatKey(msg.dialogKey)
            if (chatKey != null) {
                val group = db.groupDao().getByKey(chatKey)
                if (group != null) {
                    val signedTags = MariagramEnvelope.attachPublicProof(
                        listOf(listOf("h", group.groupId), listOf("e", eventId)),
                        selfPub,
                        9005,
                        now,
                        group.groupId,
                        "Deleted message"
                    )
                    val delEv = NostrEvent(
                        kind = 9005,
                        createdAt = now,
                        tags = signedTags,
                        content = "Deleted message"
                    ).sign(sec)
                    if (delEv != null) relayPool.publish(delEv, resolveGroupTargetRelays(group.relay, _relays.value))
                }
            } else {
                val peerPub = extractDmPubkey(msg.dialogKey)
                if (peerPub != null && peerPub.matches(Regex("[0-9a-f]{64}"))) {
                    val payload = JSONObject().put("eventId", eventId).toString()
                    sendDmControlSignal(peerPub, "DELETE", payload, "[Delete]")
                }
                val signedTags = MariagramEnvelope.attachPublicProof(
                    listOf(listOf("e", eventId)),
                    selfPub,
                    5,
                    now,
                    "",
                    "Deleted message"
                )
                val delEv = NostrEvent(
                    kind = 5,
                    createdAt = now,
                    tags = signedTags,
                    content = "Deleted message"
                ).sign(sec)
                if (delEv != null) relayPool.publish(delEv)
            }
        }
    }

    suspend fun sendVoiceMessage(
        dialogKey: String,
        bytes: ByteArray,
        durationSec: Int
    ): Boolean = sendMediaMessage(
        dialogKey = dialogKey,
        bytes = bytes,
        fileName = "voice_${durationSec}s.m4a",
        mimeType = "audio/mp4",
        caption = "",
        messageType = "VOICE",
        extraJson = JSONObject().put("durationSec", durationSec).toString()
    )

    suspend fun sendMediaMessage(
        dialogKey: String,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        caption: String,
        messageType: String = "MEDIA",
        extraJson: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val sec = secretBytes ?: return@withContext false
        val selfPub = _selfPubkey.value ?: return@withContext false
        val isPrivate = !isGroupDialog(dialogKey)
        if (!isPrivate) {
            val chatKey = extractGroupChatKey(dialogKey) ?: return@withContext false
            val group = db.groupDao().getByKey(chatKey)
            val senderMember = db.groupDao().getMember(chatKey, selfPub)
            val selfRole = senderMember?.role
                ?: if (group?.ownerPubkey == selfPub) GroupRoles.OWNER else GroupRoles.MEMBER
            if (group != null) {
                val recent = db.messageDao().getRecentBySender(dialogKey, selfPub, NostrEvent.unixNow() - 300L)
                when (val verdict = SpamShield.evaluate(group, selfRole, caption, recent, NostrEvent.unixNow(), senderMember, messageType)) {
                    is AntiSpamVerdict.Blocked -> {
                        _actionNotice.value = verdict.reason
                        return@withContext false
                    }
                    AntiSpamVerdict.Allowed -> Unit
                }
            }
        }

        var width = 0
        var height = 0
        if (mimeType.startsWith("image/")) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            width = opts.outWidth.coerceAtLeast(0)
            height = opts.outHeight.coerceAtLeast(0)
        }

        val uploaded = blossom.uploadBytes(
            secret = sec,
            server = _blossomServer.value,
            plain = bytes,
            mimeType = mimeType,
            encrypt = isPrivate
        ) ?: return@withContext false

        val mediaId = computeMediaId(uploaded.url, uploaded.sha256)
        val cachedFile = File(mediaCacheDir, "media_$mediaId")
        cachedFile.writeBytes(bytes)

        val mediaEntity = MediaEntity(
            mediaId = mediaId,
            url = uploaded.url,
            sha256 = uploaded.sha256,
            keyHex = uploaded.keyHex,
            nonceHex = uploaded.nonceHex,
            mime = mimeType,
            size = uploaded.size,
            name = fileName,
            width = width,
            height = height,
            localPath = cachedFile.absolutePath
        )
        db.mediaDao().upsert(mediaEntity)

        val now = NostrEvent.unixNow()
        val autoDel = db.dialogStateDao().getOne(dialogKey)?.autoDeleteSec ?: 0L
        val expiresAt = if (autoDel > 0L) now + autoDel else 0L
        val cleanCaption = caption.trim()
        val eventId: String
        if (isPrivate) {
            val peerPub = extractDmPubkey(dialogKey) ?: return@withContext false
            val tags = mutableListOf(
                listOf("p", peerPub),
                listOf("file-type", mimeType),
                listOf("encryption-algorithm", "aes-gcm"),
                listOf("decryption-key", uploaded.keyHex.orEmpty()),
                listOf("decryption-nonce", uploaded.nonceHex.orEmpty()),
                listOf("x", uploaded.sha256),
                listOf("ox", uploaded.originalSha256.orEmpty()),
                listOf("size", uploaded.size.toString()),
                listOf("name", fileName)
            )
            if (width > 0 && height > 0) tags.add(listOf("dim", "${width}x$height"))
            if (cleanCaption.isNotEmpty()) tags.add(listOf("alt", cleanCaption))
            if (messageType == "VOICE" && extraJson != null) {
                tags.add(listOf("mariagram_type", "VOICE", extraJson))
            }
            val signedDmTags = MariagramEnvelope.attachDmAuth(tags, sec, peerPub, 15, now, uploaded.url)
            val rumor = Nip59.makeRumor(
                senderPublicHex = selfPub,
                kind = 15,
                tags = signedDmTags,
                content = uploaded.url,
                createdAt = now
            )
            val pad = _transportConfig.value.coverPaddingEnabled
            val peerWrap = Nip59.wrap(sec, rumor, peerPub, padToUniformBucket = pad, powBits = 4) ?: return@withContext false
            relayPool.publish(peerWrap, recipientRelays(peerPub))
            storeOutgoingBlindCapsule(peerWrap, recipientPubkey = peerPub)
            if (peerPub != selfPub) {
                val selfWrap = Nip59.wrap(sec, rumor, selfPub, padToUniformBucket = pad, powBits = 4)
                if (selfWrap != null) relayPool.publish(selfWrap, _relays.value)
            }
            eventId = rumor.id
        } else {
            val chatKey = extractGroupChatKey(dialogKey) ?: return@withContext false
            val group = db.groupDao().getByKey(chatKey) ?: return@withContext false
            val imeta = mutableListOf("imeta", "url ${uploaded.url}", "m $mimeType", "x ${uploaded.sha256}")
            if (width > 0 && height > 0) imeta.add("dim ${width}x$height")
            val tags = mutableListOf(listOf("h", group.groupId), imeta)
            if (messageType == "VOICE" && extraJson != null) {
                tags.add(listOf("mariagram_type", "VOICE", extraJson))
            }
            val content = if (cleanCaption.isEmpty()) uploaded.url else "$cleanCaption\n${uploaded.url}"
            val signedGroupTags = MariagramEnvelope.attachPublicProof(tags, selfPub, 9, now, group.groupId, content)
            val event = NostrEvent(
                kind = 9,
                createdAt = now,
                tags = signedGroupTags,
                content = content
            ).sign(sec) ?: return@withContext false
            if (relayPool.relayStatuses.value.none { it.state == RelayState.CONNECTED }) {
                relayPool.reconnectDisconnected(resetBackoff = true, staleConnectingMs = 10_000L)
            }
            val groupTargets = resolveGroupTargetRelays(group.relay, _relays.value)
            pendingGroupEventRelays[event.id] = group.relay
            relayPool.publish(event, groupTargets)
            eventId = event.id
        }

        db.messageDao().insertIgnore(
            MessageEntity(
                eventId = eventId,
                dialogKey = dialogKey,
                senderPubkey = selfPub,
                isOutgoing = true,
                dateSec = now,
                text = cleanCaption,
                mediaId = mediaId,
                unread = false,
                expiresAtSec = expiresAt,
                messageType = messageType,
                extraJson = extraJson
            )
        )
        true
    }

    suspend fun ensureMediaDownloaded(media: MediaEntity): File? = withContext(Dispatchers.IO) {
        if (!media.localPath.isNullOrEmpty()) {
            val existing = File(media.localPath)
            if (existing.exists()) return@withContext existing
        }
        val target = File(mediaCacheDir, "media_${media.mediaId}")
        if (target.exists()) {
            db.mediaDao().setLocalPath(media.mediaId, target.absolutePath)
            return@withContext target
        }
        val ok = blossom.downloadToFile(
            url = media.url,
            expectedSha256 = media.sha256,
            keyHex = media.keyHex,
            nonceHex = media.nonceHex,
            outputFile = target
        )
        if (ok) {
            db.mediaDao().setLocalPath(media.mediaId, target.absolutePath)
            target
        } else {
            null
        }
    }

    suspend fun markDialogRead(dialogKey: String) = withContext(Dispatchers.IO) {
        db.messageDao().markRead(dialogKey)
    }

    suspend fun deleteDialog(dialogKey: String) = withContext(Dispatchers.IO) {
        db.messageDao().deleteDialog(dialogKey)
        db.dialogStateDao().delete(dialogKey)
    }

    // --- RelayPoolListener ---

    override fun onEvent(subscriptionId: String, event: NostrEvent, relay: String) {
        if (subscriptionId.startsWith("lookup:")) {
            lookupChannels[subscriptionId]?.trySend(event)
            return
        }
        scope.launch {
            processIncomingEvent(subscriptionId, event)
        }
    }

    internal suspend fun processIncomingEvent(subscriptionId: String, event: NostrEvent) {
        val selfPub = _selfPubkey.value
        when {
            event.kind == 0 -> applyProfile(event)
            event.kind == 3 && event.pubkey == selfPub -> applyFollowList(event)
            event.kind == 5 || event.kind == 9005 -> applyIncomingDeletion(event)
            event.kind == 7 -> applyIncomingReaction(event)
            event.kind == 10050 -> applyInboxRelays(event)
            event.kind == 1984 -> applyCollectiveReport(event)
            event.kind == 1985 -> applyCollectiveAudit(event)
            event.kind == 1 && subscriptionId == "stories" -> applyStory(event)
            event.kind == 1 -> applyGeoNote(event)
            event.kind == 9 && (subscriptionId.startsWith("groups:") || subscriptionId.startsWith("groups-mirror:")) ->
                applyGroupMessage(
                    relay = subscriptionId.removePrefix("groups-mirror:").removePrefix("groups:"),
                    event = event
                )
            (event.kind == 39000 || event.kind == 39002) && subscriptionId.startsWith("groups:") ->
                applyGroupState(subscriptionId.removePrefix("groups:"), event, defaultJoined = true)
            event.kind == 39000 && subscriptionId.startsWith("directory:") ->
                applyGroupState(subscriptionId.removePrefix("directory:"), event, defaultJoined = false)
            event.kind == 30166 -> {
                val url = com.example.nostr.RelayFailoverEngine.sanitizePublicRelayUrl(event.firstTag("d"))
                if (url != null) discoveredRelayCandidates.add(url)
            }
            event.kind == DIRECTORY_KIND && event.firstTag("d")?.startsWith("mg-event:") == true ->
                applyMapEventCard(event)
            event.kind == DIRECTORY_KIND ->
                applyDirectoryCard(event)
        }
    }

    override fun onPrivateRumor(rumor: NostrEvent, wrapId: String, relay: String) {
        scope.launch {
            if (rumor.kind != 14 && rumor.kind != 15) return@launch
            val selfPub = _selfPubkey.value ?: return@launch
            val peerTag = rumor.tags.firstOrNull {
                it.size >= 2 && it[0] == "p" && it[1] != selfPub
            }?.get(1)
            val isOutgoing = rumor.pubkey == selfPub
            val dialogPubkey = if (isOutgoing) (peerTag ?: selfPub) else rumor.pubkey
            if (!dialogPubkey.matches(Regex("[0-9a-f]{64}"))) return@launch

            val dKey = dmDialogKey(dialogPubkey)
            val existingFlag = db.moderationDao().getByKey(userFlagKey(dialogPubkey))
            val existingProf = db.profileDao().getByPubkey(dialogPubkey)
            val st = db.dialogStateDao().getOne(dKey)
            val outgoingDialogs = db.messageDao().getDialogsWithOutgoing()
            val isSenderTrusted = isOutgoing ||
                dialogPubkey == selfPub ||
                existingProf?.isContact == true ||
                dKey in outgoingDialogs ||
                dialogPubkey in _acceptedDmPubkeys.value ||
                st?.isPinned == true ||
                st?.isSecretChat == true ||
                !st?.draftText.isNullOrBlank()

            var isQuarantined = false
            var spamReason = ""
            var spamScore = 0
            var spamDetectedBy = ""

            val previewText = if (rumor.kind == 15) rumor.firstTag("alt").orEmpty() else rumor.content
            val localSec = secretBytes
            val dmAuthStatus = if (!isOutgoing && localSec != null) {
                MariagramEnvelope.verifyDmAuth(localSec, rumor.pubkey, rumor)
            } else {
                EnvelopeVerification.VERIFIED
            }

            if (!isOutgoing) {
                // Strict Mariagram-Only isolation: silently drop ANY external/unverified Nostr DM
                // so it never pollutes Chats, Contacts, Quarantine, or notifications.
                if (_strictMariagramOnly.value && dmAuthStatus != EnvelopeVerification.VERIFIED) {
                    return@launch
                }
                if (dmAuthStatus == EnvelopeVerification.INVALID) {
                    return@launch
                }
                if (dialogPubkey in _deletedPubkeys.value) {
                    return@launch
                }
                if (existingFlag?.targetType == "SPAM_AUTO" || existingFlag?.isReported == true) {
                    isQuarantined = true
                    spamReason = existingFlag.reportReason.ifBlank { "Previously flagged as spam/scam" }
                    spamScore = 80
                    spamDetectedBy = "LOCAL_SHIELD"
                } else {
                    val collectiveUser = latestCollectiveSnapshot.verdictFor(userFlagKey(dialogPubkey))
                    if (collectiveUser?.verdict == CollectiveVerdict.COLLECTIVE_QUARANTINE && !isSenderTrusted) {
                        isQuarantined = true
                        spamReason = "Collective shield: ${collectiveUser.topReason}"
                        spamScore = (collectiveUser.weightedScore * 25).toInt().coerceIn(60, 100)
                        spamDetectedBy = "COLLECTIVE"
                    }
                }
                if (!isQuarantined && !isSenderTrusted &&
                    DmSpamShield.isExplicitOrUnsafe(previewText, existingProf?.name, existingProf?.about)
                ) {
                    // Completely drop unsolicited explicit/unsafe content from inbox & notifications
                    return@launch
                }
                if (!isQuarantined && _dmSpamShield.value && !isSenderTrusted) {
                    val verdict = DmSpamShield.classify(
                        text = previewText,
                        senderName = existingProf?.name,
                        senderAbout = existingProf?.about,
                        hasMedia = rumor.kind == 15
                    )
                    if (verdict.risk == DmSpamRisk.SPAM_SCAM) {
                        isQuarantined = true
                        spamReason = verdict.reason
                        spamScore = verdict.score
                        spamDetectedBy = "LOCAL_SHIELD"
                        db.moderationDao().upsert(
                            ModerationFlagEntity(
                                targetKey = userFlagKey(dialogPubkey),
                                targetType = "SPAM_AUTO",
                                displayName = existingProf?.name ?: Bech32.shortNpub(dialogPubkey),
                                isHidden = true,
                                isReported = false,
                                reportReason = verdict.reason,
                                updatedAt = NostrEvent.unixNow()
                            )
                        )
                    }
                }
            }

            val verifiedMariagram = dmAuthStatus == EnvelopeVerification.VERIFIED || isOutgoing
            ensureProfileExists(dialogPubkey, markMariagram = verifiedMariagram)
            ensureProfileExists(rumor.pubkey, markMariagram = verifiedMariagram)

            val date = rumor.createdAt.coerceAtMost(NostrEvent.unixNow() + 60)
            var text = rumor.content
            var mediaId: String? = null
            var msgType = "TEXT"
            if (rumor.kind == 15) {
                mediaId = storeIncomingPrivateFile(rumor.content, rumor.tags)
                text = rumor.firstTag("alt").orEmpty()
                msgType = if (rumor.firstTag("file-type")?.startsWith("audio/") == true) "VOICE" else "MEDIA"
            }
            val mariagramTypeTag = rumor.tags.firstOrNull { it.size >= 3 && it[0] == "mariagram_type" }
            val extraJson = mariagramTypeTag?.get(2)
            if (mariagramTypeTag != null) {
                msgType = mariagramTypeTag[1]
            }
            if (msgType == "NUKE") {
                db.messageDao().deleteDialog(dmDialogKey(dialogPubkey))
                return@launch
            }
            if (msgType == "CALL_SIGNAL") {
                if (!isOutgoing && !extraJson.isNullOrBlank()) {
                    _incomingCallSignals.tryEmit(dialogPubkey to extraJson)
                }
                return@launch
            }
            if (msgType == "REACTION") {
                if (!extraJson.isNullOrBlank()) {
                    runCatching {
                        val obj = JSONObject(extraJson)
                        val targetId = obj.optString("eventId", "")
                        val emoji = normalizeReactionEmoji(obj.optString("emoji", "❤️"))
                        val add = obj.optString("action", "add") != "remove"
                        if (targetId.isNotBlank()) {
                            val changed = applyReactionMutation(targetId, rumor.pubkey, emoji, add)
                            if (changed && add && !isOutgoing && !isQuarantined) {
                                val targetMsg = db.messageDao().getByEventId(targetId)
                                postIncomingReactionNotification(
                                    dialogKey = dKey,
                                    isMuted = st?.isMuted == true,
                                    senderPubkey = rumor.pubkey,
                                    emoji = emoji,
                                    previewText = targetMsg?.text.orEmpty(),
                                    eventTimestampSec = date
                                )
                            }
                        }
                    }
                }
                return@launch
            }
            if (msgType == "EDIT") {
                if (!extraJson.isNullOrBlank()) {
                    runCatching {
                        val obj = JSONObject(extraJson)
                        val targetId = obj.optString("eventId", "")
                        val newText = obj.optString("text", "").trim()
                        if (targetId.isNotBlank() && newText.isNotEmpty()) {
                            val existing = db.messageDao().getByEventId(targetId)
                            if (existing != null && existing.senderPubkey == rumor.pubkey) {
                                db.messageDao().updateText(targetId, newText)
                            }
                        }
                    }
                }
                return@launch
            }
            if (msgType == "DELETE") {
                if (!extraJson.isNullOrBlank()) {
                    runCatching {
                        val targetId = JSONObject(extraJson).optString("eventId", "")
                        if (targetId.isNotBlank()) {
                            val existing = db.messageDao().getByEventId(targetId)
                            if (existing != null && existing.senderPubkey == rumor.pubkey) {
                                db.messageDao().deleteByEventId(targetId)
                            }
                        }
                    }
                }
                return@launch
            }

            val replyId = rumor.firstTag("e")
            val replyMsg = replyId?.let { db.messageDao().getByEventId(it) }
            val replySender = replyMsg?.let {
                db.profileDao().getByPubkey(it.senderPubkey)?.name ?: Bech32.shortNpub(it.senderPubkey)
            }

            val autoDel = st?.autoDeleteSec ?: 0L
            val expiresAt = if (autoDel > 0L) NostrEvent.unixNow() + autoDel else 0L

            val inserted = db.messageDao().insertIgnore(
                MessageEntity(
                    eventId = rumor.id,
                    dialogKey = dKey,
                    senderPubkey = rumor.pubkey,
                    isOutgoing = isOutgoing,
                    dateSec = date,
                    text = text,
                    mediaId = mediaId,
                    unread = !isOutgoing && !isQuarantined,
                    replyToEventId = replyId,
                    replyToText = replyMsg?.text?.ifBlank { "Attachment" }?.take(120),
                    replyToSender = replySender,
                    expiresAtSec = expiresAt,
                    messageType = msgType,
                    extraJson = extraJson,
                    isSpamQuarantined = isQuarantined,
                    spamReason = spamReason,
                    spamScore = spamScore,
                    spamDetectedBy = spamDetectedBy
                )
            )
            db.kvDao().put(KvEntity("dm_since", NostrEvent.unixNow().toString()))
            if (inserted > 0L) {
                requestProfiles(listOf(dialogPubkey))
                if (!isOutgoing && !isQuarantined) {
                    val senderLabel = existingProf?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(dialogPubkey)
                    val notifyBody = when {
                        msgType == "VOICE" -> "Voice message"
                        msgType == "MEDIA" -> text.ifBlank { "Photo / attachment" }
                        msgType == "POLL" -> text.ifBlank { "New poll" }
                        msgType == "LOCATION" -> "Shared a location"
                        else -> text.ifBlank { "New message" }
                    }
                    postIncomingChatNotification(
                        category = com.example.notify.NotifyCategory.PRIVATE_DM,
                        dialogKey = dKey,
                        isMuted = st?.isMuted == true,
                        title = senderLabel,
                        body = notifyBody.take(160),
                        eventTimestampSec = date
                    )
                }
            }
        }
    }

    override fun onEose(subscriptionId: String, relay: String) {
        if (subscriptionId.startsWith("lookup:")) {
            lookupEoseCounts[subscriptionId]?.incrementAndGet()
        }
    }
    override fun onOk(eventId: String, accepted: Boolean, message: String, relay: String) {
        val groupRelay = pendingGroupEventRelays[eventId]
        if (groupRelay != null) {
            if (accepted) {
                acceptedGroupEvents.add(eventId)
                if (acceptedGroupEvents.size > 400) acceptedGroupEvents.clear()
                pendingGroupEventRelays.remove(eventId)
            } else if (
                !message.startsWith("auth-required:", ignoreCase = true) &&
                !message.startsWith("duplicate:", ignoreCase = true) &&
                eventId !in acceptedGroupEvents &&
                RelayPool.normalizeRelayUrl(relay) == RelayPool.normalizeRelayUrl(groupRelay)
            ) {
                val connectedFallback = relayPool.relayStatuses.value.any {
                    it.state == RelayState.CONNECTED &&
                        RelayPool.normalizeRelayUrl(it.url) != RelayPool.normalizeRelayUrl(groupRelay)
                }
                if (!connectedFallback) {
                    val cleanMsg = message.ifBlank { "rejected by relay" }.take(96)
                    _actionNotice.value = "Group relay rejected message: $cleanMsg"
                }
            }
        }
    }
    override fun onNotice(relay: String, message: String) {}
    override fun onRelayConnectionResult(relay: String, connected: Boolean, latencyMs: Long?) {
        recordRelayOutcome(relay, connected, latencyMs, source = "active")
        val connectedCount = relayPool.relayStatuses.value.count { it.state == RelayState.CONNECTED }
        val prevConnected = lastKnownConnectedRelays
        lastKnownConnectedRelays = connectedCount
        if (connected && prevConnected == 0 && connectedCount > 0 && _selfPubkey.value != null) {
            relayPool.refreshSubscriptions()
            val pub = _selfPubkey.value
            scope.launch {
                subscribeGroups()
                if (pub != null) subscribeReactions(pub)
            }
        }
        emitRelayFailoverStatus()
        if (!connected && autoRelayFailoverEnabled && !relayHealRunning) {
            val rec = relayHealthMap[RelayPool.normalizeRelayUrl(relay)]
            if (connectedCount < com.example.nostr.RelayFailoverEngine.MIN_HEALTHY_RELAYS && (rec?.consecutiveFailures ?: 0) >= 2) {
                triggerRelayHealNow(forceDirectoryRefresh = false)
            }
        }
    }

    // --- Internal helpers ---

    private suspend fun loadConfigFromDb() {
        db.kvDao().get("relays")?.let { json ->
            try {
                val arr = JSONArray(json)
                val list = (0 until arr.length()).mapNotNull { RelayPool.normalizeRelayUrl(arr.getString(it)) }
                if (list.isNotEmpty()) _relays.value = list
            } catch (_: Exception) {
            }
        }
        db.kvDao().get("blossom")?.let { if (it.startsWith("https://")) _blossomServer.value = it }
        db.kvDao().get("group_relay")?.let { RelayPool.normalizeRelayUrl(it)?.let { r -> _groupRelay.value = r } }
        db.kvDao().get("dark_theme")?.let { _darkTheme.value = it != "false" }
        db.kvDao().get("hide_reported")?.let { _hideReportedContent.value = it != "false" }
        db.kvDao().get("dm_spam_shield")?.let { _dmSpamShield.value = it != "false" }
        db.kvDao().get(KV_STRICT_MARIAGRAM_ONLY)?.let { _strictMariagramOnly.value = it != "false" }
        if (!com.example.ui.theme.LocaleHelper.hasSavedLanguage(context)) {
            db.kvDao().get("app_language")?.let { stored ->
                val clean = com.example.ui.theme.LocaleHelper.saveLanguage(context, stored)
                _appLanguage.value = clean
            }
        } else {
            val saved = com.example.ui.theme.LocaleHelper.getSavedLanguage(context)
            _appLanguage.value = saved
            db.kvDao().put(KvEntity("app_language", saved))
        }
        db.kvDao().get("chat_folders_config")?.let { _chatFolders.value = ChatFolderDefaults.decode(it) }
        db.kvDao().get(KV_SAFE_VISUAL_MODE)?.let {
            val mode = com.example.safety.MediaSafetyShield.parseMode(it)
            _safeVisualMode.value = mode
            com.example.safety.MediaSafetyShield.setMode(mode)
        }
        db.kvDao().get(KV_MAP_EVENTS)?.let {
            _mapEvents.value = MapEventCodec.decodeList(it, NostrEvent.unixNow())
        }
        discoveredRelayCandidates.addAll(com.example.nostr.RelayFailoverEngine.CURATED_SEED_RELAYS)
        db.kvDao().get(KV_AUTO_RELAY_FAILOVER)?.let { autoRelayFailoverEnabled = it != "false" }
        db.kvDao().get(KV_RELAY_LAST_DISCOVERY_SEC)?.toLongOrNull()?.let { lastRelayDiscoverySec = it }
        db.kvDao().get(KV_RELAY_CANDIDATES_JSON)?.let {
            discoveredRelayCandidates.addAll(com.example.nostr.RelayFailoverEngine.decodeCandidateList(it))
        }
        db.kvDao().get(KV_RELAY_HEALTH_JSON)?.let {
            relayHealthMap.putAll(com.example.nostr.RelayFailoverEngine.decodeHealthMap(it))
        }
        emitRelayFailoverStatus()
        db.kvDao().get(KV_TURN_CONFIG)?.let {
            _turnConfig.value = com.example.call.TurnConfig.fromJsonString(it)
        }
        db.kvDao().get(KV_NSEC_BACKED_UP)?.let { _nsecBackedUp.value = it == "1" }
        db.kvDao().get(KV_PENDING_BACKUP_PROMPT)?.let { _needsNsecBackupPrompt.value = it == "1" }
        db.kvDao().get("accepted_dms")?.let { json ->
            runCatching {
                val arr = JSONArray(json)
                val set = (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }.toSet()
                _acceptedDmPubkeys.value = set
            }
        }
        db.kvDao().get(KV_DELETED_PUBKEYS)?.let { json ->
            runCatching {
                val arr = JSONArray(json)
                val set = (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }.toSet()
                _deletedPubkeys.value = set
            }
        }
        db.kvDao().get("passcode")?.let { _passcode.value = it.takeIf { p -> p.length >= 4 } }
        db.kvDao().get("mesh_relay_enabled")?.let { _meshRelayEnabled.value = it != "false" }
        db.kvDao().get("cover_bridge_enabled")?.let { _coverBridgeEnabled.value = it == "true" }
        db.kvDao().get("ble_mesh_enabled")?.let { _bleMeshEnabled.value = it == "true" }
        db.kvDao().get("transport_config")?.let { jsonStr ->
            runCatching {
                val obj = JSONObject(jsonStr)
                val cfg = ResilientTransportConfig(
                    dohEnabled = obj.optBoolean("doh", true),
                    proxyEnabled = obj.optBoolean("proxy", false),
                    proxyType = obj.optString("proxyType", "SOCKS"),
                    proxyHost = obj.optString("proxyHost", "127.0.0.1"),
                    proxyPort = obj.optInt("proxyPort", 9050),
                    coverPaddingEnabled = obj.optBoolean("pad", true)
                )
                _transportConfig.value = cfg
                val rebuilt = ResilientHttpFactory.buildClient(cfg)
                okHttp = rebuilt
                relayPool.updateHttpClient(rebuilt)
                blossom.updateHttpClient(rebuilt)
            }
        }
    }

    private suspend fun wipeDatabase() {
        db.messageDao().deleteAll()
        db.dialogStateDao().deleteAll()
        db.storyDao().deleteAll()
        db.botAppDao().deleteAll()
        db.moderationDao().deleteAll()
        db.networkReportDao().deleteAll()
        db.communityAuditVoteDao().deleteAll()
        db.meshCapsuleDao().deleteAll()
        db.profileDao().deleteAll()
        db.groupDao().deleteAll()
        db.groupDao().deleteAllMembers()
        db.mediaDao().deleteAll()
        db.kvDao().deleteAll()
    }

    internal suspend fun runOneTimeNetworkIsolationCleanup(selfPub: String) {
        if (db.kvDao().get(ISOLATION_MIGRATION_KV) == "2") return
        db.networkReportDao().deleteRemoteReports()
        db.communityAuditVoteDao().deleteRemoteVotes(selfPub)
        db.messageDao().deleteUnverifiedEnvelopeQuarantined()
        db.moderationDao().deleteEnvelopeShieldFlags()
        db.moderationDao().deleteAutoSpamFlags()
        db.messageDao().restoreCollectiveQuarantined()
        db.groupDao().deleteUnjoinedNonMariagram()
        db.profileDao().deleteTombstoneProfiles()
        db.profileDao().deleteNonMariagramStrangers(selfPub)
        db.kvDao().put(KvEntity(ISOLATION_MIGRATION_KV, "2"))
    }

    private suspend fun markPubkeyDeleted(pubkey: String) {
        val next = _deletedPubkeys.value + pubkey
        _deletedPubkeys.value = next
        val arr = JSONArray()
        next.forEach { arr.put(it) }
        db.kvDao().put(KvEntity(KV_DELETED_PUBKEYS, arr.toString()))
        db.profileDao().deleteByPubkey(pubkey)
        db.storyDao().deleteByPubkey(pubkey)
        _discoveredGeoGroups.value = _discoveredGeoGroups.value.filterValues { it.ownerPubkey != pubkey }
    }

    private suspend fun ensureProfileExists(pubkey: String, markMariagram: Boolean = false) {
        val existing = db.profileDao().getByPubkey(pubkey)
        if (existing == null) {
            db.profileDao().upsert(ProfileEntity(pubkey = pubkey, isMariagramUser = markMariagram))
        } else if (markMariagram && !existing.isMariagramUser) {
            db.profileDao().setMariagramUser(pubkey, true)
        }
    }

    private suspend fun subscribeAll(selfPub: String) {
        val since = db.kvDao().get("dm_since")?.toLongOrNull() ?: 0L
        val dmFilter = JSONObject()
            .put("kinds", JSONArray().put(1059))
            .put("#p", JSONArray().put(selfPub))
        if (since > 0L) {
            dmFilter.put("since", (since - GIFT_WRAP_BACKDATE_SECONDS).coerceAtLeast(0L))
        }
        relayPool.subscribe("dm", JSONArray().put(dmFilter).toString())

        val selfFilter = JSONObject()
            .put("kinds", JSONArray().put(0).put(3).put(10050))
            .put("authors", JSONArray().put(selfPub))
        relayPool.subscribe("self", JSONArray().put(selfFilter).toString())

        val contacts = db.profileDao().getContacts().map { it.pubkey }
        val storyAuthors = JSONArray().apply {
            put(selfPub)
            contacts.take(40).forEach { put(it) }
        }
        val storyFilter = JSONObject()
            .put("kinds", JSONArray().put(1))
            .put("authors", storyAuthors)
            .put("#t", JSONArray().put("mariagram-story"))
            .put("since", NostrEvent.unixNow() - STORY_WINDOW_SECONDS)
            .put("limit", 40)
        relayPool.subscribe("stories", JSONArray().put(storyFilter).toString())

        val safetyFilterReports = JSONObject()
            .put("kinds", JSONArray().put(1984))
            .put("#L", JSONArray().put(MARIAGRAM_SAFETY_NAMESPACE))
            .put("limit", 80)
        val safetyFilterAudits = JSONObject()
            .put("kinds", JSONArray().put(1985))
            .put("#L", JSONArray().put("mariagram-audit"))
            .put("limit", 150)
        relayPool.subscribe("safety", JSONArray().put(safetyFilterReports).put(safetyFilterAudits).toString())

        // Subscribe strictly to Mariagram-scoped map notes & public directory
        subscribeGeo(null)
        subscribePublicDirectory()

        requestProfiles(db.profileDao().getAllPubkeys())
        subscribeReactions(selfPub)
        subscribeGroups()
    }

    private fun subscribeGeo(geohashPrefix: String?) {
        val filter = JSONObject()
            .put("kinds", JSONArray().put(1))
            .put("#t", JSONArray().put("mariagram-map").put("mariagram-group"))
            .put("limit", 120)
        val filters = JSONArray().put(filter)
        if (!geohashPrefix.isNullOrBlank()) {
            filters.put(
                JSONObject()
                    .put("kinds", JSONArray().put(1))
                    .put("#g", JSONArray().put(geohashPrefix))
                    .put("#t", JSONArray().put("mariagram-map").put("mariagram-group").put(MARIAGRAM_NETWORK_TAG))
                    .put("limit", 60)
            )
        }
        relayPool.subscribe("geo", filters.toString())
    }

    private fun subscribePublicDirectory() {
        val grpRelay = _groupRelay.value
        val dirFilter = JSONObject()
            .put("kinds", JSONArray().put(39000))
            .put("#t", JSONArray().put(MARIAGRAM_NETWORK_TAG).put("mariagram-group"))
            .put("limit", 40)
        relayPool.subscribe(
            id = "directory:$grpRelay",
            filtersJsonArray = JSONArray().put(dirFilter).toString(),
            targetRelays = listOf(grpRelay)
        )
        // Cross-relay Mariagram public directory (non-location groups & channels, small initial page)
        val crossRelayDirFilter = JSONObject()
            .put("kinds", JSONArray().put(DIRECTORY_KIND))
            .put("#t", JSONArray().put(DIRECTORY_TAG))
            .put("limit", DIRECTORY_PAGE_SIZE)
        relayPool.subscribe(
            id = "directory:global",
            filtersJsonArray = JSONArray().put(crossRelayDirFilter).toString()
        )
        // Live timed map events (strictly Mariagram envelope-verified)
        val liveEventFilter = JSONObject()
            .put("kinds", JSONArray().put(DIRECTORY_KIND))
            .put("#t", JSONArray().put(MAP_EVENT_TAG))
            .put("since", NostrEvent.unixNow() - 48L * 3600L)
            .put("limit", 40)
        relayPool.subscribe(
            id = "directory:events",
            filtersJsonArray = JSONArray().put(liveEventFilter).toString()
        )
        // Passive NIP-66 relay discovery (URLs only — never enters chats/directory)
        val nip66Filter = JSONObject()
            .put("kinds", JSONArray().put(30166))
            .put("since", NostrEvent.unixNow() - 24L * 3600L)
            .put("limit", 30)
        relayPool.subscribe(
            id = "directory:nip66",
            filtersJsonArray = JSONArray().put(nip66Filter).toString()
        )
    }

    suspend fun refreshPublicDirectory() = withContext(Dispatchers.IO) {
        if (_directoryLoading.value) return@withContext
        _directoryLoading.value = true
        try {
            oldestDirectoryCursorSec = 0L
            _directoryHasMore.value = true
            val filter = JSONObject()
                .put("kinds", JSONArray().put(DIRECTORY_KIND))
                .put("#t", JSONArray().put(DIRECTORY_TAG))
                .put("limit", DIRECTORY_PAGE_SIZE)
            val events = queryRelaysOnce(JSONArray().put(filter).toString(), timeoutMs = 3000L)
            events.forEach { applyDirectoryCard(it) }
            val minTs = events.minOfOrNull { it.createdAt } ?: 0L
            if (minTs > 0L) oldestDirectoryCursorSec = minTs
            _directoryHasMore.value = events.size >= DIRECTORY_PAGE_SIZE
        } finally {
            _directoryLoading.value = false
        }
    }

    suspend fun loadMorePublicDirectory(): Int = withContext(Dispatchers.IO) {
        if (_directoryLoading.value || !_directoryHasMore.value) return@withContext 0
        _directoryLoading.value = true
        try {
            val cursor = oldestDirectoryCursorSec
            val filter = JSONObject()
                .put("kinds", JSONArray().put(DIRECTORY_KIND))
                .put("#t", JSONArray().put(DIRECTORY_TAG))
                .put("limit", DIRECTORY_PAGE_SIZE)
            if (cursor > 1L) {
                filter.put("until", cursor - 1L)
            }
            val events = queryRelaysOnce(JSONArray().put(filter).toString(), timeoutMs = 3000L)
            var added = 0
            events.forEach { ev ->
                if (applyDirectoryCard(ev)) added++
            }
            val minTs = events.minOfOrNull { it.createdAt } ?: 0L
            if (minTs > 0L && (oldestDirectoryCursorSec == 0L || minTs < oldestDirectoryCursorSec)) {
                oldestDirectoryCursorSec = minTs
            }
            if (events.size < DIRECTORY_PAGE_SIZE || (cursor > 0L && minTs >= cursor)) {
                _directoryHasMore.value = false
            }
            added
        } finally {
            _directoryLoading.value = false
        }
    }

    private fun publishGroupDirectoryCard(group: GroupEntity) {
        val sec = secretBytes ?: return
        val selfPub = _selfPubkey.value ?: return
        val now = NostrEvent.unixNow()
        val dTag = "mariagram:dir:${group.groupId}"
        val cleanHandle = group.username?.takeIf { !group.isPrivate && isValidUsername(it) }
        val payload = JSONObject().apply {
            put("name", group.name ?: group.groupId)
            put("about", group.about.orEmpty())
            put("relay", group.relay)
            put("groupId", group.groupId)
            put("isChannel", group.isChannel)
            put("isPrivate", group.isPrivate)
            put("memberCount", group.memberCount)
            if (!group.picture.isNullOrBlank()) put("picture", group.picture)
            if (cleanHandle != null) put("username", cleanHandle)
            if (!group.geohash.isNullOrBlank()) put("geohash", group.geohash)
            val tagArr = JSONArray(parseTagsInput(group.tags))
            put("tags", tagArr)
        }.toString()
        val evTags = mutableListOf(
            listOf("d", dTag),
            listOf("client", MARIAGRAM_CLIENT),
            listOf("t", MARIAGRAM_NETWORK_TAG)
        )
        if (!group.isPrivate) {
            evTags.add(listOf("t", DIRECTORY_TAG))
            evTags.add(listOf("t", if (group.isChannel) DIRECTORY_CHANNEL_TAG else "mariagram-group"))
            if (cleanHandle != null) {
                evTags.add(listOf("username", cleanHandle))
                evTags.add(listOf("t", groupUsernameTag(cleanHandle)))
            }
            parseTagsInput(group.tags).forEach { evTags.add(listOf("t", it)) }
        }
        val signedTags = MariagramEnvelope.attachPublicProof(evTags, selfPub, DIRECTORY_KIND, now, dTag, payload)
        val ev = NostrEvent(
            kind = DIRECTORY_KIND,
            createdAt = now,
            tags = signedTags,
            content = payload
        ).sign(sec) ?: return
        relayPool.publish(ev)
    }

    private suspend fun applyDirectoryCard(event: NostrEvent): Boolean {
        if (!isMariagramGroupDirectoryEvent(event)) return false
        val obj = runCatching { JSONObject(event.content) }.getOrNull() ?: return false
        val relay = RelayPool.normalizeRelayUrl(obj.optString("relay", "")) ?: _groupRelay.value
        val groupId = obj.optString("groupId", "").trim()
        if (groupId.isEmpty() || groupId.length > 64) return false
        val chatKey = groupChatKey(relay, groupId)
        val existing = db.groupDao().getByKey(chatKey)
        val isPrivate = obj.optBoolean("isPrivate", false)
        if (isPrivate) {
            if (existing != null && !existing.isJoined && existing.ownerPubkey == event.pubkey) {
                db.groupDao().deleteByKey(chatKey)
            }
            return false
        }
        val name = obj.optString("name", groupId).trim().take(128).ifBlank { groupId }
        val about = obj.optString("about", "").trim().take(1024)
        val tagList = obj.optJSONArray("tags")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        }.orEmpty()
        if (DmSpamShield.isExplicitOrUnsafe(name, about, tagList.joinToString(" "))) {
            return false
        }
        val candidateHandle = normalizeUsername(obj.optString("username", event.firstTag("username").orEmpty()))
            .takeIf { isValidUsername(it) }
        val resolvedHandle = if (candidateHandle != null) {
            val conflict = db.groupDao().findConflictingUsername(candidateHandle, chatKey)
            if (conflict == null) candidateHandle else existing?.username
        } else {
            null
        }
        val isChannel = obj.optBoolean("isChannel", existing?.isChannel ?: false)
        val picture = obj.optString("picture", "").takeIf { it.startsWith("https://") } ?: existing?.picture
        val gh = obj.optString("geohash", "").takeIf { it.isNotBlank() } ?: existing?.geohash
        val pt = gh?.let { Geohash.decode(it) }
        val memberCount = obj.optInt("memberCount", existing?.memberCount ?: 1).coerceAtLeast(1)
        if (event.createdAt > 0L && (oldestDirectoryCursorSec == 0L || event.createdAt < oldestDirectoryCursorSec)) {
            oldestDirectoryCursorSec = event.createdAt
        }
        val entity = (existing ?: GroupEntity(
            chatKey = chatKey,
            relay = relay,
            groupId = groupId,
            isJoined = false,
            isMariagramGroup = true
        )).copy(
            name = name,
            username = resolvedHandle,
            isPrivate = false,
            about = about,
            picture = picture,
            isChannel = isChannel,
            memberCount = maxOf(existing?.memberCount ?: 1, memberCount),
            ownerPubkey = existing?.ownerPubkey ?: event.pubkey,
            geohash = gh,
            latitude = pt?.lat ?: existing?.latitude,
            longitude = pt?.lon ?: existing?.longitude,
            tags = if (obj.has("tags")) serializeTags(tagList) else if (tagList.isNotEmpty()) serializeTags(tagList) else existing?.tags.orEmpty(),
            isMariagramGroup = true
        )
        db.groupDao().upsert(entity)
        return existing == null
    }

    private fun requestProfiles(pubkeys: List<String>) {
        var changed = false
        synchronized(subscribedProfileAuthors) {
            for (p in pubkeys) {
                if (subscribedProfileAuthors.size >= MAX_PROFILE_AUTHORS) break
                if (subscribedProfileAuthors.add(p)) changed = true
            }
            if (!changed) return
            val authors = JSONArray()
            subscribedProfileAuthors.forEach { authors.put(it) }
            val filter = JSONObject()
                .put("kinds", JSONArray().put(0).put(10050))
                .put("authors", authors)
            relayPool.subscribe("profiles", JSONArray().put(filter).toString())
        }
    }

    private suspend fun subscribeReactions(selfPub: String) {
        val contacts = db.profileDao().getContacts().map { it.pubkey }
        val authors = JSONArray().apply {
            put(selfPub)
            contacts.take(40).forEach { put(it) }
        }
        val toSelfFilter = JSONObject()
            .put("kinds", JSONArray().put(7))
            .put("#p", JSONArray().put(selfPub))
            .put("limit", 200)
        val authorSyncFilter = JSONObject()
            .put("kinds", JSONArray().put(7).put(5))
            .put("authors", authors)
            .put("limit", 200)
        relayPool.subscribe(
            id = "reactions",
            filtersJsonArray = JSONArray().put(toSelfFilter).put(authorSyncFilter).toString()
        )
    }

    private suspend fun subscribeGroups() {
        val groups = db.groupDao().getJoined()
        val byRelay = groups.groupBy { it.relay }
        val activeFallback = _relays.value.filter { it.isNotBlank() }.distinct()
        byRelay.forEach { (relay, relayGroups) ->
            val ids = JSONArray()
            relayGroups.forEach { ids.put(it.groupId) }
            val messagesFilter = JSONObject()
                .put("kinds", JSONArray().put(9))
                .put("#h", ids)
                .put("limit", 200)
            val rxnAndDelFilter = JSONObject()
                .put("kinds", JSONArray().put(7).put(5).put(9005))
                .put("#h", ids)
                .put("limit", 200)
            val metaFilter = JSONObject()
                .put("kinds", JSONArray().put(39000).put(39002))
                .put("#d", ids)
            relayPool.subscribe(
                id = "groups:$relay",
                filtersJsonArray = JSONArray().put(messagesFilter).put(rxnAndDelFilter).put(metaFilter).toString(),
                targetRelays = listOf(relay)
            )
            // Mirror subscription on general relays so Mariagram-verified group messages, reactions,
            // and deletions still arrive even when the dedicated NIP-29 group relay is blocked or slow.
            val mirrorTargets = activeFallback.filter {
                RelayPool.normalizeRelayUrl(it) != RelayPool.normalizeRelayUrl(relay)
            }
            if (mirrorTargets.isNotEmpty()) {
                relayPool.subscribe(
                    id = "groups-mirror:$relay",
                    filtersJsonArray = JSONArray().put(messagesFilter).put(rxnAndDelFilter).toString(),
                    targetRelays = mirrorTargets
                )
            }
        }
    }

    private fun publishProfile(
        name: String?,
        about: String?,
        avatarJson: String?,
        tags: List<String> = emptyList(),
        username: String? = null
    ) {
        val sec = secretBytes ?: return
        val cleanHandle = normalizeUsername(username).takeIf { isValidUsername(it) }
        val meta = JSONObject()
        if (!name.isNullOrBlank()) {
            meta.put("name", name)
            meta.put("display_name", name)
        }
        if (cleanHandle != null) {
            meta.put("mariagram_username", cleanHandle)
        }
        if (about != null) {
            meta.put("about", about)
        }
        if (!avatarJson.isNullOrBlank()) {
            try {
                meta.put("mariagram_avatar", JSONObject(avatarJson))
            } catch (_: Exception) {
            }
        }
        // Always emit mariagram_tags (including empty array []) so tag removals sync across relays & peers.
        meta.put("mariagram_tags", JSONArray(tags))
        meta.put("mariagram_network", true)
        val evTags = mutableListOf(
            listOf("t", MARIAGRAM_NETWORK_TAG),
            listOf("client", MARIAGRAM_CLIENT)
        )
        if (cleanHandle != null) {
            evTags.add(listOf("username", cleanHandle))
            evTags.add(listOf("t", usernameTag(cleanHandle)))
        }
        tags.forEach { evTags.add(listOf("t", it)) }
        val selfPub = _selfPubkey.value
        val now = NostrEvent.unixNow()
        val contentJson = meta.toString()
        val signedTags = selfPub?.let {
            MariagramEnvelope.attachPublicProof(evTags, it, 0, now, cleanHandle.orEmpty(), contentJson)
        } ?: evTags
        val ev = NostrEvent(
            kind = 0,
            createdAt = now,
            tags = signedTags,
            content = contentJson
        ).sign(sec) ?: return
        relayPool.publish(ev)
    }

    private fun publishInboxRelays() {
        val sec = secretBytes ?: return
        val selfPub = _selfPubkey.value ?: return
        val now = NostrEvent.unixNow()
        val tags = MariagramEnvelope.attachPublicProof(
            _relays.value.map { listOf("relay", it) },
            selfPub,
            10050,
            now,
            "",
            ""
        )
        val ev = NostrEvent(
            kind = 10050,
            createdAt = now,
            tags = tags,
            content = ""
        ).sign(sec) ?: return
        relayPool.publish(ev)
    }

    private suspend fun recipientRelays(pubkey: String): List<String> {
        val saved = db.profileDao().getByPubkey(pubkey)?.inboxRelaysJson
        if (!saved.isNullOrBlank()) {
            try {
                val arr = JSONArray(saved)
                val list = (0 until arr.length()).mapNotNull { RelayPool.normalizeRelayUrl(arr.getString(it)) }
                if (list.isNotEmpty()) return list
            } catch (_: Exception) {
            }
        }
        return _relays.value
    }

    private fun extractUsernameFromEvent(event: NostrEvent, meta: JSONObject): String? {
        val raw = meta.optString("mariagram_username", "").ifBlank {
            event.firstTag("username").orEmpty().ifBlank {
                event.tags.firstOrNull { it.size >= 2 && it[0] == "t" && it[1].startsWith(USERNAME_TAG_PREFIX) }
                    ?.get(1)?.removePrefix(USERNAME_TAG_PREFIX).orEmpty()
            }
        }
        return normalizeUsername(raw).takeIf { isValidUsername(it) }
    }

    private suspend fun applyProfile(event: NostrEvent) {
        val existing = db.profileDao().getByPubkey(event.pubkey)
        if (existing != null && existing.updatedAt >= event.createdAt) return
        val meta = try {
            JSONObject(event.content.ifBlank { "{}" })
        } catch (_: Exception) {
            return
        }
        val rawName = meta.optString("display_name", "").ifBlank { meta.optString("name", "") }
        val isTombstone = meta.optBoolean("deleted", false) || isDeletedAccountName(rawName)
        if (isTombstone) {
            markPubkeyDeleted(event.pubkey)
            return
        }
        if (event.pubkey in _deletedPubkeys.value) return
        val detectedMariagram = isMariagramProfileEvent(event, meta)
        // Strict Mariagram-Only Mode: ignore ANY profile without a verified Mariagram cryptographic proof
        if (!detectedMariagram && event.pubkey != _selfPubkey.value) {
            return
        }
        val name = rawName.take(64).ifBlank { existing?.name }
        val about = meta.optString("about", "").take(1024).ifBlank { existing?.about }
        val nip05 = meta.optString("nip05", "").ifBlank { existing?.nip05 }
        val isExplicit = DmSpamShield.isExplicitOrUnsafe(name, about, nip05)
        if (isExplicit && existing?.isContact != true) {
            return
        }
        val candidateHandle = extractUsernameFromEvent(event, meta)
        val resolvedUsername = if (candidateHandle != null) {
            val conflicting = db.profileDao().findConflictingUsername(candidateHandle, event.pubkey)
            if (conflicting != null && conflicting.updatedAt > 0L && conflicting.updatedAt <= event.createdAt) {
                existing?.username
            } else {
                candidateHandle
            }
        } else {
            existing?.username
        }
        val safePicture = if (isExplicit) null else (meta.optString("picture", "").takeIf { it.startsWith("https://") } ?: existing?.picture)
        val avatarJson = meta.optJSONObject("mariagram_avatar")?.toString() ?: existing?.avatarJson
        val hasExplicitTags = meta.has("mariagram_tags")
        val jsonTags = meta.optJSONArray("mariagram_tags")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        }.orEmpty()
        val parsedTags = (jsonTags + extractTagsFromEvent(about, event.tags)).distinct()
        val finalTags = if (hasExplicitTags) {
            serializeTags(parsedTags)
        } else if (parsedTags.isNotEmpty()) {
            serializeTags(parsedTags)
        } else {
            existing?.tags.orEmpty()
        }
        db.profileDao().upsert(
            (existing ?: ProfileEntity(pubkey = event.pubkey)).copy(
                name = name,
                username = resolvedUsername,
                about = about,
                picture = safePicture,
                nip05 = nip05,
                avatarJson = avatarJson,
                tags = finalTags,
                updatedAt = event.createdAt,
                isMariagramUser = true
            )
        )
    }

    private suspend fun applyStory(event: NostrEvent) {
        if (event.content.isBlank()) return
        if (event.pubkey in _deletedPubkeys.value) return
        if (!isMariagramStoryEvent(event)) return
        ensureProfileExists(event.pubkey, markMariagram = true)
        db.storyDao().insertIgnore(
            StoryEntity(
                eventId = event.id,
                pubkey = event.pubkey,
                text = event.content.take(400),
                createdAt = event.createdAt
            )
        )
    }

    private suspend fun applyGeoNote(event: NostrEvent) {
        if (!isMariagramGeoEvent(event)) return
        if (event.pubkey in _deletedPubkeys.value) return
        if (isMapPinExpired(event.createdAt, NostrEvent.unixNow())) return
        val gh = event.firstTag("g") ?: return
        val pt = Geohash.decode(gh) ?: return
        val noteTags = extractTagsFromEvent(event.content, event.tags)
        val groupRef = event.firstTag("r")
        if (groupRef != null && groupRef.contains('\'')) {
            val parts = groupRef.split('\'', limit = 2)
            val relay = "wss://${parts[0]}"
            val gid = parts[1]
            val chatKey = groupChatKey(relay, gid)
            val isChannel = event.tags.any { it.size >= 2 && it[0] == "t" && it[1].equals("channel", ignoreCase = true) }
            val pin = MapPin(
                id = "geo_group:$chatKey",
                title = event.content.removePrefix("Created local group: ").take(48).ifBlank { gid },
                subtitle = "Local NIP-29 ${if (isChannel) "channel" else "group"} • $gh",
                lat = pt.lat,
                lon = pt.lon,
                geohash = gh,
                isGroup = true,
                isChannel = isChannel,
                ownerPubkey = event.pubkey,
                groupRelay = relay,
                groupId = gid,
                dialogKey = groupDialogKey(chatKey),
                tags = noteTags.filter { it != "channel" },
                lastActiveSec = event.createdAt
            )
            val existingPin = _discoveredGeoGroups.value[pin.id]
            if (existingPin == null || event.createdAt >= existingPin.lastActiveSec) {
                _discoveredGeoGroups.value = _discoveredGeoGroups.value + (pin.id to pin)
            }
        } else {
            ensureProfileExists(event.pubkey, markMariagram = true)
            db.profileDao().setLocation(event.pubkey, gh, pt.lat, pt.lon, event.createdAt)
            if (noteTags.isNotEmpty()) {
                val existing = db.profileDao().getByPubkey(event.pubkey)
                val merged = (parseTagsInput(existing?.tags) + noteTags).distinct()
                db.profileDao().setTags(event.pubkey, serializeTags(merged))
            }
            requestProfiles(listOf(event.pubkey))
        }
    }

    private suspend fun applyFollowList(event: NostrEvent) {
        if (MariagramEnvelope.verifyPublicProof(event) != EnvelopeVerification.VERIFIED && event.pubkey != _selfPubkey.value) return
        val prevAt = db.kvDao().get("contacts_at")?.toLongOrNull() ?: 0L
        if (event.createdAt <= prevAt) return
        db.kvDao().put(KvEntity("contacts_at", event.createdAt.toString()))
        val follows = event.tags
            .filter { it.size >= 2 && it[0] == "p" && it[1].matches(Regex("[0-9a-f]{64}")) && it[1] !in _deletedPubkeys.value }
            .map { it[1] }
            .distinct()
        db.profileDao().clearAllContacts()
        follows.forEach { pub ->
            ensureProfileExists(pub)
            db.profileDao().setContact(pub, true)
        }
        requestProfiles(follows)
    }

    private suspend fun applyInboxRelays(event: NostrEvent) {
        if (MariagramEnvelope.verifyPublicProof(event) != EnvelopeVerification.VERIFIED && event.pubkey != _selfPubkey.value) return
        if (event.pubkey in _deletedPubkeys.value) return
        ensureProfileExists(event.pubkey, markMariagram = true)
        val arr = JSONArray()
        event.tags
            .filter { it.size >= 2 && it[0] == "relay" && it[1].startsWith("wss://") }
            .take(8)
            .forEach { arr.put(it[1]) }
        db.profileDao().setInboxRelays(event.pubkey, arr.toString())
    }

    private suspend fun storeIncomingPrivateFile(url: String, tags: List<List<String>>): String? {
        if (!url.startsWith("https://")) return null
        fun tag(name: String): String? = tags.firstOrNull { it.size >= 2 && it[0] == name }?.get(1)
        val cleanUrl = url.trim()
        val sha = tag("x")
        val isGcm = tag("encryption-algorithm") == "aes-gcm"
        val dim = tag("dim")
        var w = 0
        var h = 0
        if (dim != null && dim.matches(Regex("[0-9]{1,5}x[0-9]{1,5}"))) {
            val parts = dim.split('x')
            w = parts[0].toIntOrNull() ?: 0
            h = parts[1].toIntOrNull() ?: 0
        }
        val mediaId = computeMediaId(cleanUrl, sha.orEmpty())
        db.mediaDao().upsert(
            MediaEntity(
                mediaId = mediaId,
                url = cleanUrl,
                sha256 = sha,
                keyHex = if (isGcm) tag("decryption-key") else null,
                nonceHex = if (isGcm) tag("decryption-nonce") else null,
                mime = tag("file-type"),
                size = tag("size")?.toLongOrNull() ?: 0L,
                name = tag("name"),
                width = w,
                height = h
            )
        )
        return mediaId
    }

    private suspend fun applyGroupMessage(relay: String, event: NostrEvent) {
        if (MariagramEnvelope.verifyPublicProof(event) != EnvelopeVerification.VERIFIED && event.pubkey != _selfPubkey.value) return
        if (event.pubkey in _deletedPubkeys.value) return
        val groupId = event.firstTag("h") ?: return
        val primaryChatKey = groupChatKey(relay, groupId)
        val existingGroup = db.groupDao().getByKey(primaryChatKey)
            ?: db.groupDao().getJoined().firstOrNull { it.groupId == groupId }
        val chatKey = existingGroup?.chatKey ?: primaryChatKey
        if (existingGroup == null) {
            db.groupDao().upsert(GroupEntity(chatKey = chatKey, relay = relay, groupId = groupId, isMariagramGroup = true))
        }
        ensureProfileExists(event.pubkey, markMariagram = existingGroup?.isMariagramGroup ?: true)
        db.groupDao().insertMember(GroupMemberEntity(chatKey, event.pubkey))
        val count = db.groupDao().getMembers(chatKey).size.coerceAtLeast(1)
        db.groupDao().updateMemberCount(chatKey, count)

        val selfPub = _selfPubkey.value
        val isOutgoing = event.pubkey == selfPub
        val editTargetId = event.tags.firstOrNull {
            it.size >= 4 && it[0] == "e" && it[3] == "edit"
        }?.get(1)
        if (!editTargetId.isNullOrBlank()) {
            val existingMsg = db.messageDao().getByEventId(editTargetId)
            if (existingMsg != null && existingMsg.senderPubkey == event.pubkey && event.content.isNotBlank()) {
                db.messageDao().updateText(editTargetId, event.content.trim())
            }
            return
        }
        val date = event.createdAt.coerceAtMost(NostrEvent.unixNow() + 60)
        var content = event.content
        var mediaId: String? = null
        var msgType = "TEXT"
        val imeta = event.tags.firstOrNull { it.isNotEmpty() && it[0] == "imeta" }
        if (imeta != null) {
            var url: String? = null
            var mime: String? = null
            var sha: String? = null
            var w = 0
            var h = 0
            for (i in 1 until imeta.size) {
                val entry = imeta[i]
                when {
                    entry.startsWith("url ") -> url = entry.substring(4).trim()
                    entry.startsWith("m ") -> mime = entry.substring(2).trim()
                    entry.startsWith("x ") -> sha = entry.substring(2).trim()
                    entry.startsWith("dim ") && entry.substring(4).matches(Regex("[0-9]{1,5}x[0-9]{1,5}")) -> {
                        val parts = entry.substring(4).split('x')
                        w = parts[0].toIntOrNull() ?: 0
                        h = parts[1].toIntOrNull() ?: 0
                    }
                }
            }
            if (url != null && url.startsWith("https://")) {
                val mId = computeMediaId(url, sha.orEmpty())
                db.mediaDao().upsert(
                    MediaEntity(
                        mediaId = mId,
                        url = url,
                        sha256 = sha,
                        mime = mime,
                        width = w,
                        height = h
                    )
                )
                mediaId = mId
                msgType = if (mime?.startsWith("audio/") == true) "VOICE" else "MEDIA"
                content = content.replace(url, "").trim()
            }
        }
        val mariagramTypeTag = event.tags.firstOrNull { it.size >= 3 && it[0] == "mariagram_type" }
        val extraJson = mariagramTypeTag?.get(2)
        if (mariagramTypeTag != null) {
            msgType = mariagramTypeTag[1]
        }

        val replyId = event.firstTag("e")
        val replyMsg = replyId?.let { db.messageDao().getByEventId(it) }
        val replySender = replyMsg?.let {
            db.profileDao().getByPubkey(it.senderPubkey)?.name ?: Bech32.shortNpub(it.senderPubkey)
        }
        val dKey = groupDialogKey(chatKey)
        val group = db.groupDao().getByKey(chatKey)
        var isQuarantined = false
        var spamReason = ""
        var spamScore = 0
        var spamDetectedBy = ""
        if (group != null && !isOutgoing) {
            val senderMember = db.groupDao().getMember(chatKey, event.pubkey)
            val senderRole = senderMember?.role ?: GroupRoles.MEMBER
            val recent = db.messageDao().getRecentBySender(dKey, event.pubkey, date - 60L)
            when (val verdict = SpamShield.evaluate(group, senderRole, content, recent, date, senderMember, msgType)) {
                is AntiSpamVerdict.Blocked -> {
                    if (verdict.autoMute) {
                        db.groupDao().upsertMember(
                            GroupMemberEntity(chatKey, event.pubkey, role = GroupRoles.MUTED, mutedUntilSec = date + 3600L)
                        )
                    }
                    isQuarantined = true
                    spamReason = verdict.reason
                    spamScore = if (verdict.isModerationRule) 65 else 85
                    spamDetectedBy = "GROUP_RULES"
                }
                AntiSpamVerdict.Allowed -> {
                    val collectiveUser = latestCollectiveSnapshot.verdictFor(userFlagKey(event.pubkey))
                    if (collectiveUser?.verdict == CollectiveVerdict.COLLECTIVE_QUARANTINE) {
                        isQuarantined = true
                        spamReason = "Collective shield: ${collectiveUser.topReason}"
                        spamScore = (collectiveUser.weightedScore * 25).toInt().coerceIn(60, 100)
                        spamDetectedBy = "COLLECTIVE"
                    }
                }
            }
        }
        val autoDel = db.dialogStateDao().getOne(dKey)?.autoDeleteSec ?: 0L
        val expiresAt = if (autoDel > 0L) NostrEvent.unixNow() + autoDel else 0L

        val inserted = db.messageDao().insertIgnore(
            MessageEntity(
                eventId = event.id,
                dialogKey = dKey,
                senderPubkey = event.pubkey,
                isOutgoing = isOutgoing,
                dateSec = date,
                text = content,
                mediaId = mediaId,
                unread = !isOutgoing && !isQuarantined,
                replyToEventId = replyId,
                replyToText = replyMsg?.text?.ifBlank { "Attachment" }?.take(120),
                replyToSender = replySender,
                expiresAtSec = expiresAt,
                messageType = msgType,
                extraJson = extraJson,
                isSpamQuarantined = isQuarantined,
                spamReason = spamReason,
                spamScore = spamScore,
                spamDetectedBy = spamDetectedBy
            )
        )
        if (inserted > 0L) {
            requestProfiles(listOf(event.pubkey))
            if (!isOutgoing && !isQuarantined) {
                val st = db.dialogStateDao().getOne(dKey)
                val senderProf = db.profileDao().getByPubkey(event.pubkey)
                val selfHandle = selfPub?.let { db.profileDao().getByPubkey(it)?.username }?.takeIf { it.isNotBlank() }
                val isMention = selfHandle != null && content.contains("@$selfHandle", ignoreCase = true)
                val groupTitle = group?.name?.takeIf { it.isNotBlank() } ?: groupId
                val senderTitle = senderProf?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(event.pubkey)
                val preview = when {
                    msgType == "VOICE" -> "$senderTitle: Voice message"
                    msgType == "MEDIA" -> "$senderTitle: ${content.ifBlank { "Attachment" }}"
                    msgType == "POLL" -> "$senderTitle: ${content.ifBlank { "New poll" }}"
                    else -> "$senderTitle: ${content.ifBlank { "New message" }}"
                }
                postIncomingChatNotification(
                    category = if (isMention) com.example.notify.NotifyCategory.NEW_TAG else com.example.notify.NotifyCategory.GROUP_CHAT,
                    dialogKey = dKey,
                    isMuted = st?.isMuted == true,
                    title = groupTitle,
                    body = preview.take(160),
                    eventTimestampSec = date
                )
            }
        }
    }

    private suspend fun applyIncomingDeletion(event: NostrEvent) {
        if (MariagramEnvelope.verifyPublicProof(event) != EnvelopeVerification.VERIFIED && event.pubkey != _selfPubkey.value) return
        val targetIds = event.tags.filter { it.size >= 2 && it[0] == "e" }.map { it[1] }
        targetIds.forEach { eid ->
            val msg = db.messageDao().getByEventId(eid)
            if (msg != null && (msg.senderPubkey == event.pubkey || event.kind == 9005)) {
                db.messageDao().deleteByEventId(eid)
            }
            val story = db.storyDao().getById(eid)
            if (story != null && story.pubkey == event.pubkey) {
                db.storyDao().deleteById(eid)
            }
        }
    }

    private suspend fun applyIncomingReaction(event: NostrEvent) {
        if (MariagramEnvelope.verifyPublicProof(event) != EnvelopeVerification.VERIFIED && event.pubkey != _selfPubkey.value) return
        val selfPub = _selfPubkey.value
        val isFromSelf = event.pubkey == selfPub
        val op = event.firstTag("mariagram_op")?.lowercase()
        val isRemove = op == "remove" || (op == null && event.content.isBlank())
        val emoji = normalizeReactionEmoji(event.content.ifBlank { "❤️" })
        val eTag = event.firstTag("e")
        if (!eTag.isNullOrBlank()) {
            val msg = db.messageDao().getByEventId(eTag)
            if (msg != null) {
                val changed = applyReactionMutation(eTag, event.pubkey, emoji, add = !isRemove)
                if (changed && !isRemove && !isFromSelf) {
                    val st = db.dialogStateDao().getOne(msg.dialogKey)
                    postIncomingReactionNotification(
                        dialogKey = msg.dialogKey,
                        isMuted = st?.isMuted == true,
                        senderPubkey = event.pubkey,
                        emoji = emoji,
                        previewText = msg.text,
                        eventTimestampSec = event.createdAt
                    )
                }
            }
            val story = db.storyDao().getById(eTag)
            if (story != null && !isFromSelf) {
                val baseKey = "story:$eTag:${event.pubkey}"
                val dedupeKey = "$baseKey:${if (isRemove) "rm" else "add"}"
                val oppositeKey = "$baseKey:${if (isRemove) "add" else "rm"}"
                if (appliedLikeEventIds.add(dedupeKey)) {
                    appliedLikeEventIds.remove(oppositeKey)
                    val nextCount = (story.likeCount + if (isRemove) -1 else 1).coerceAtLeast(0)
                    db.storyDao().setLikeState(eTag, nextCount, story.isLikedByMe)
                }
            }
            return
        }
        val hTag = event.firstTag("h")
        if (!hTag.isNullOrBlank() && !isFromSelf) {
            val grp = db.groupDao().getJoined().firstOrNull { it.groupId == hTag }
            if (grp != null) {
                val baseKey = "grp:${grp.chatKey}:${event.pubkey}"
                val dedupeKey = "$baseKey:${if (isRemove) "rm" else "add"}"
                val oppositeKey = "$baseKey:${if (isRemove) "add" else "rm"}"
                if (appliedLikeEventIds.add(dedupeKey)) {
                    appliedLikeEventIds.remove(oppositeKey)
                    val nextCount = (grp.likeCount + if (isRemove) -1 else 1).coerceAtLeast(0)
                    db.groupDao().setLikeState(grp.chatKey, nextCount, grp.isLikedByMe)
                }
            }
            return
        }
        val pTag = event.firstTag("p")
        if (!pTag.isNullOrBlank() && !isFromSelf) {
            val prof = db.profileDao().getByPubkey(pTag)
            if (prof != null) {
                val baseKey = "prof:$pTag:${event.pubkey}"
                val dedupeKey = "$baseKey:${if (isRemove) "rm" else "add"}"
                val oppositeKey = "$baseKey:${if (isRemove) "add" else "rm"}"
                if (appliedLikeEventIds.add(dedupeKey)) {
                    appliedLikeEventIds.remove(oppositeKey)
                    val nextCount = (prof.likeCount + if (isRemove) -1 else 1).coerceAtLeast(0)
                    db.profileDao().setLikeState(pTag, nextCount, prof.isLikedByMe)
                }
            }
        }
    }

    private fun normalizeReactionEmoji(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() || trimmed == "+" -> "❤️"
            trimmed == "-" -> "👎"
            else -> trimmed.take(8)
        }
    }

    private suspend fun sendDmControlSignal(
        peerPubkey: String,
        mariagramType: String,
        payloadJson: String,
        fallbackContent: String
    ): Boolean {
        val sec = secretBytes ?: return false
        val selfPub = _selfPubkey.value ?: return false
        if (!peerPubkey.matches(Regex("[0-9a-f]{64}"))) return false
        val now = NostrEvent.unixNow()
        val tags = listOf(
            listOf("p", peerPubkey),
            listOf("mariagram_type", mariagramType, payloadJson)
        )
        val signedTags = MariagramEnvelope.attachDmAuth(tags, sec, peerPubkey, 14, now, fallbackContent)
        val rumor = Nip59.makeRumor(
            senderPublicHex = selfPub,
            kind = 14,
            tags = signedTags,
            content = fallbackContent,
            createdAt = now
        )
        val targets = (recipientRelays(peerPubkey) + _relays.value).distinct()
        if (relayPool.relayStatuses.value.none { it.state == RelayState.CONNECTED }) {
            relayPool.reconnectDisconnected(resetBackoff = true, staleConnectingMs = 10_000L)
        }
        val wrap = Nip59.wrap(sec, rumor, peerPubkey, padToUniformBucket = false, powBits = 0) ?: return false
        relayPool.publish(wrap, targets)
        if (peerPubkey != selfPub) {
            val selfWrap = Nip59.wrap(sec, rumor, selfPub, padToUniformBucket = false, powBits = 0)
            if (selfWrap != null) relayPool.publish(selfWrap, _relays.value)
        }
        return true
    }

    private suspend fun ensureReactionLedgerLoaded() {
        if (reactionLedgerLoaded) return
        reactionLedgerLoaded = true
        val raw = runCatching { db.kvDao().get("rxn_ledger_v1") }.getOrNull() ?: return
        runCatching {
            val root = JSONObject(raw)
            root.keys().forEach { targetId ->
                val emojiObj = root.optJSONObject(targetId) ?: return@forEach
                val byEmoji = reactionLedger.getOrPut(targetId) { java.util.concurrent.ConcurrentHashMap() }
                emojiObj.keys().forEach { emoji ->
                    val arr = emojiObj.optJSONArray(emoji) ?: return@forEach
                    val set = byEmoji.getOrPut(emoji) { java.util.Collections.synchronizedSet(mutableSetOf()) }
                    for (i in 0 until arr.length()) {
                        val pub = arr.optString(i)
                        if (pub.isNotBlank()) set.add(pub)
                    }
                }
            }
        }
    }

    private suspend fun persistReactionLedger() {
        runCatching {
            val root = JSONObject()
            reactionLedger.entries.take(600).forEach { (targetId, byEmoji) ->
                val emojiObj = JSONObject()
                byEmoji.forEach { (emoji, pubs) ->
                    if (pubs.isNotEmpty()) {
                        emojiObj.put(emoji, JSONArray(pubs.toList()))
                    }
                }
                if (emojiObj.length() > 0) {
                    root.put(targetId, emojiObj)
                }
            }
            db.kvDao().put(KvEntity("rxn_ledger_v1", root.toString()))
        }
    }

    /**
     * Applies a deduplicated per-sender reaction change and updates messages.reactionsJson.
     * Returns true if the effective reaction state changed.
     */
    internal suspend fun applyReactionMutation(
        targetEventId: String,
        senderPubkey: String,
        emoji: String,
        add: Boolean
    ): Boolean {
        ensureReactionLedgerLoaded()
        val byEmoji = reactionLedger.getOrPut(targetEventId) { java.util.concurrent.ConcurrentHashMap() }
        val set = byEmoji.getOrPut(emoji) { java.util.Collections.synchronizedSet(mutableSetOf()) }
        val changed = if (add) set.add(senderPubkey) else set.remove(senderPubkey)
        if (!changed) return false
        if (set.isEmpty()) byEmoji.remove(emoji)
        if (byEmoji.isEmpty()) reactionLedger.remove(targetEventId)
        val out = JSONObject()
        reactionLedger[targetEventId]?.forEach { (em, pubs) ->
            if (pubs.isNotEmpty()) out.put(em, pubs.size)
        }
        val json = if (out.length() == 0) null else out.toString()
        db.messageDao().updateReactions(targetEventId, json)
        persistReactionLedger()
        return true
    }

    private fun postIncomingChatNotification(
        category: com.example.notify.NotifyCategory,
        dialogKey: String,
        isMuted: Boolean,
        title: String,
        body: String,
        eventTimestampSec: Long
    ) {
        val should = com.example.notify.MariagramNotificationManager.shouldNotifyIncomingEvent(
            isOutgoing = false,
            isQuarantined = false,
            isMuted = isMuted,
            isForeground = isAppInForeground,
            activeDialogKey = activeDialogKey,
            dialogKey = dialogKey,
            eventTimestampSec = eventTimestampSec,
            nowSec = NostrEvent.unixNow()
        )
        if (!should) return
        com.example.notify.MariagramNotificationManager.postNotification(
            context = context,
            category = category,
            title = title,
            body = body,
            notificationId = com.example.notify.MariagramNotificationManager.dialogNotificationId(dialogKey),
            dialogKey = dialogKey
        )
    }

    private suspend fun postIncomingReactionNotification(
        dialogKey: String,
        isMuted: Boolean,
        senderPubkey: String,
        emoji: String,
        previewText: String,
        eventTimestampSec: Long
    ) {
        val should = com.example.notify.MariagramNotificationManager.shouldNotifyIncomingEvent(
            isOutgoing = false,
            isQuarantined = false,
            isMuted = isMuted,
            isForeground = isAppInForeground,
            activeDialogKey = activeDialogKey,
            dialogKey = dialogKey,
            eventTimestampSec = eventTimestampSec,
            nowSec = NostrEvent.unixNow()
        )
        if (!should) return
        val senderName = db.profileDao().getByPubkey(senderPubkey)?.name?.takeIf { it.isNotBlank() }
            ?: Bech32.shortNpub(senderPubkey)
        val snippet = previewText.trim().take(60)
        val body = if (snippet.isNotEmpty()) "$senderName reacted $emoji to \"$snippet\"" else "$senderName reacted $emoji"
        com.example.notify.MariagramNotificationManager.postNotification(
            context = context,
            category = com.example.notify.NotifyCategory.NEW_TAG,
            title = senderName,
            body = body,
            notificationId = com.example.notify.MariagramNotificationManager.dialogNotificationId("rxn:$dialogKey"),
            dialogKey = dialogKey
        )
    }

    private suspend fun applyCollectiveReport(event: NostrEvent) {
        if (!isMariagramReportEvent(event)) return
        val eTag = event.tags.firstOrNull { it.size >= 2 && it[0] == "e" }
        val hTag = event.tags.firstOrNull { it.size >= 2 && it[0] == "h" }
        val pTag = event.tags.firstOrNull { it.size >= 2 && it[0] == "p" }
        val explicitKey = event.firstTag("target_key")
        val explicitType = event.firstTag("target_type")
        val displayName = event.firstTag("display_name").orEmpty()

        val targetType: String
        val targetRef: String
        val targetKey: String
        when {
            !explicitKey.isNullOrBlank() && !explicitType.isNullOrBlank() -> {
                targetKey = explicitKey
                targetType = explicitType
                targetRef = eTag?.getOrNull(1) ?: hTag?.getOrNull(1) ?: pTag?.getOrNull(1) ?: explicitKey
            }
            eTag != null -> {
                targetType = "MESSAGE"
                targetRef = eTag[1]
                targetKey = messageFlagKey(targetRef)
            }
            hTag != null -> {
                targetType = "GROUP"
                targetRef = hTag[1]
                targetKey = groupFlagKey(targetRef)
            }
            pTag != null -> {
                targetType = "USER"
                targetRef = pTag[1]
                targetKey = userFlagKey(targetRef)
            }
            else -> return
        }
        val category = eTag?.getOrNull(2) ?: hTag?.getOrNull(2) ?: pTag?.getOrNull(2) ?: "spam"
        db.networkReportDao().upsert(
            NetworkReportEntity(
                reportId = event.id,
                targetKey = targetKey,
                targetType = targetType,
                targetRef = targetRef,
                targetDisplayName = displayName.ifBlank { targetRef.take(12) },
                reporterPubkey = event.pubkey,
                category = category,
                reason = event.content.take(280),
                createdAt = event.createdAt,
                isLocal = event.pubkey == _selfPubkey.value
            )
        )
    }

    private suspend fun applyCollectiveAudit(event: NostrEvent) {
        if (!isMariagramAuditEvent(event)) return
        val label = event.firstTag("l") ?: return
        val subjectKey = event.firstTag("subject") ?: event.firstTag("p") ?: return
        val subjectType = event.firstTag("subject_type") ?: when (label) {
            "trust-reporter", "flag-abusive" -> "REPORTER"
            else -> "REPORT"
        }
        val voteType = when (label) {
            "confirm-report" -> CollectiveIntelligence.VOTE_CONFIRM_REPORT
            "dispute-report" -> CollectiveIntelligence.VOTE_DISPUTE_REPORT
            "trust-reporter" -> CollectiveIntelligence.VOTE_TRUST_REPORTER
            "flag-abusive" -> CollectiveIntelligence.VOTE_FLAG_ABUSIVE
            else -> return
        }
        db.communityAuditVoteDao().upsert(
            CommunityAuditVoteEntity(
                voteId = "${subjectType.lowercase()}_${subjectKey}_${event.pubkey.take(12)}",
                subjectKey = subjectKey,
                subjectType = subjectType,
                voterPubkey = event.pubkey,
                voteType = voteType,
                weight = 1.0,
                reason = event.content.take(240),
                createdAt = event.createdAt
            )
        )
    }

    private suspend fun applyGroupState(relay: String, event: NostrEvent, defaultJoined: Boolean = true) {
        val groupId = event.firstTag("d") ?: return
        val chatKey = groupChatKey(relay, groupId)
        val existing = db.groupDao().getByKey(chatKey)
        val isMariagramEvt = isMariagramGroupDirectoryEvent(event)
        if (!defaultJoined && existing == null && !isMariagramEvt) return
        val baseGroup = existing ?: GroupEntity(
            chatKey = chatKey,
            relay = relay,
            groupId = groupId,
            isJoined = defaultJoined,
            isMariagramGroup = defaultJoined || isMariagramEvt
        )
        if (event.kind == 39000) {
            val gh = event.firstTag("g")
            val pt = gh?.let { Geohash.decode(it) }
            val permTag = event.firstTag("mariagram_perm")
            val permObj = permTag?.let { runCatching { JSONObject(it) }.getOrNull() }
            val aboutText = event.firstTag("about")?.take(1024) ?: baseGroup.about
            val groupName = event.firstTag("name")?.take(128) ?: baseGroup.name
            val isPrivateTag = event.tags.any { it.isNotEmpty() && it[0] == "private" } || (permObj?.optBoolean("private", false) == true)
            if (!defaultJoined && (isPrivateTag || DmSpamShield.isExplicitOrUnsafe(groupName, aboutText))) {
                return
            }
            val rawGroupHandle = if (isPrivateTag) {
                null
            } else {
                normalizeUsername(
                    event.firstTag("username")
                        ?: event.tags.firstOrNull { it.size >= 2 && it[0] == "t" && it[1].startsWith(GROUP_USERNAME_TAG_PREFIX) }
                            ?.get(1)?.removePrefix(GROUP_USERNAME_TAG_PREFIX)
                ).takeIf { isValidUsername(it) } ?: baseGroup.username
            }
            val isChannelTag = event.tags.any { it.size >= 2 && it[0] == "t" && it[1].equals("channel", ignoreCase = true) }
            val explicitGroupTagsJson = event.firstTag("mariagram_tags")
            val explicitGroupTags = explicitGroupTagsJson?.let { raw ->
                runCatching {
                    val arr = JSONArray(raw)
                    (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
                }.getOrNull()
            }
            val parsedTags = if (explicitGroupTags != null) {
                parseTagsInput(explicitGroupTags.joinToString(","))
            } else {
                extractTagsFromEvent(aboutText, event.tags).filter { it != "channel" }
            }
            val finalTags = when {
                explicitGroupTags != null -> serializeTags(parsedTags)
                permObj != null -> serializeTags(parsedTags)
                parsedTags.isNotEmpty() -> serializeTags(parsedTags)
                else -> baseGroup.tags
            }
            db.groupDao().upsert(
                baseGroup.copy(
                    name = groupName,
                    username = rawGroupHandle,
                    isPrivate = isPrivateTag,
                    about = aboutText,
                    picture = event.firstTag("picture")?.takeIf { it.startsWith("https://") } ?: baseGroup.picture,
                    isChannel = baseGroup.isChannel || isChannelTag || (permObj?.optBoolean("broadcast", false) == true),
                    geohash = gh ?: baseGroup.geohash,
                    latitude = pt?.lat ?: baseGroup.latitude,
                    longitude = pt?.lon ?: baseGroup.longitude,
                    isBroadcastOnly = permObj?.optBoolean("broadcast", baseGroup.isBroadcastOnly) ?: baseGroup.isBroadcastOnly,
                    slowModeSec = permObj?.optInt("slow", baseGroup.slowModeSec) ?: baseGroup.slowModeSec,
                    canSendMedia = permObj?.optBoolean("media", baseGroup.canSendMedia) ?: baseGroup.canSendMedia,
                    canSendLinks = permObj?.optBoolean("links", baseGroup.canSendLinks) ?: baseGroup.canSendLinks,
                    canAddMembers = permObj?.optBoolean("add", baseGroup.canAddMembers) ?: baseGroup.canAddMembers,
                    antiSpamEnabled = permObj?.optBoolean("antispam", baseGroup.antiSpamEnabled) ?: baseGroup.antiSpamEnabled,
                    tags = finalTags,
                    isMariagramGroup = baseGroup.isMariagramGroup || isMariagramEvt
                )
            )
        } else if (event.kind == 39002) {
            val prevEntities = db.groupDao().getMemberEntities(chatKey).associateBy { it.pubkey }
            val members = event.tags
                .filter { it.size >= 2 && it[0] == "p" && it[1].matches(Regex("[0-9a-f]{64}")) }
                .map { it[1] to (it.getOrNull(2) ?: prevEntities[it[1]]?.role ?: GroupRoles.MEMBER) }
                .distinctBy { it.first }
            db.groupDao().clearMembers(chatKey)
            members.forEach { (pub, role) ->
                ensureProfileExists(pub)
                val prev = prevEntities[pub]
                db.groupDao().upsertMember(
                    GroupMemberEntity(
                        chatKey = chatKey,
                        pubkey = pub,
                        role = role,
                        mutedUntilSec = prev?.mutedUntilSec ?: 0L,
                        customTitle = prev?.customTitle.orEmpty(),
                        permissionsJson = prev?.permissionsJson.orEmpty()
                    )
                )
            }
            val detectedOwner = members.firstOrNull { it.second == GroupRoles.OWNER }?.first ?: baseGroup.ownerPubkey
            db.groupDao().upsert(
                baseGroup.copy(
                    memberCount = members.size.coerceAtLeast(1),
                    ownerPubkey = detectedOwner
                )
            )
            requestProfiles(members.map { it.first })
        }
    }

    private suspend fun joinGroup(
        relay: String,
        groupId: String,
        title: String? = null,
        lat: Double? = null,
        lon: Double? = null,
        geohash: String? = null,
        isChannel: Boolean = false,
        tags: List<String> = emptyList()
    ): String {
        val chatKey = groupChatKey(relay, groupId)
        val existing = db.groupDao().getByKey(chatKey)
        if (existing == null) {
            db.groupDao().upsert(
                GroupEntity(
                    chatKey = chatKey,
                    relay = relay,
                    groupId = groupId,
                    name = title,
                    isChannel = isChannel,
                    isJoined = true,
                    geohash = geohash,
                    latitude = lat,
                    longitude = lon,
                    tags = serializeTags(tags)
                )
            )
        } else if (!existing.isJoined) {
            db.groupDao().upsert(existing.copy(isJoined = true))
        }
        val sec = secretBytes
        if (sec != null) {
            val joinEv = NostrEvent(
                kind = 9021,
                createdAt = NostrEvent.unixNow(),
                tags = listOf(listOf("h", groupId)),
                content = ""
            ).sign(sec)
            if (joinEv != null) {
                relayPool.publish(joinEv, listOf(relay))
            }
        }
        subscribeGroups()
        return chatKey
    }

    private fun parseGroupAddress(query: String): Pair<String, String>? {
        val trimmed = query.trim()
        val quote = trimmed.indexOf('\'')
        if (quote <= 0 || quote == trimmed.length - 1) return null
        val host = trimmed.substring(0, quote).replaceFirst(Regex("^wss?://"), "")
        val id = trimmed.substring(quote + 1)
        if (!host.matches(Regex("(?i)[a-z0-9.-]+(:[0-9]+)?")) || !id.matches(Regex("[a-zA-Z0-9_-]{1,64}"))) {
            return null
        }
        return "wss://${host.lowercase(Locale.US)}" to id
    }

    private suspend fun queryRelaysOnce(filtersJsonArray: String, timeoutMs: Long = 1500L): List<NostrEvent> {
        val connectedCount = relayPool.relayStatuses.value.count { it.state == RelayState.CONNECTED }
        if (connectedCount == 0) return emptyList()
        val subId = "lookup:${UUID.randomUUID().toString().take(8)}"
        val channel = Channel<NostrEvent>(Channel.UNLIMITED)
        val eoseCounter = AtomicInteger(0)
        lookupChannels[subId] = channel
        lookupEoseCounts[subId] = eoseCounter
        val collected = linkedMapOf<String, NostrEvent>()
        try {
            relayPool.subscribe(subId, filtersJsonArray)
            withTimeoutOrNull(timeoutMs) {
                val startMs = System.currentTimeMillis()
                while (System.currentTimeMillis() - startMs < timeoutMs) {
                    while (true) {
                        val ev = channel.tryReceive().getOrNull() ?: break
                        collected[ev.id] = ev
                    }
                    if (eoseCounter.get() >= connectedCount) break
                    if (eoseCounter.get() > 0 && System.currentTimeMillis() - startMs > 450L) break
                    delay(60L)
                }
            }
            while (true) {
                val ev = channel.tryReceive().getOrNull() ?: break
                collected[ev.id] = ev
            }
        } finally {
            relayPool.unsubscribe(subId)
            lookupChannels.remove(subId)
            lookupEoseCounts.remove(subId)
            channel.close()
        }
        return collected.values.toList()
    }

    private suspend fun findEarliestUsernameClaimantOnRelays(cleanHandle: String): NostrEvent? {
        val filter = JSONObject()
            .put("kinds", JSONArray().put(0))
            .put("#t", JSONArray().put(usernameTag(cleanHandle)))
            .put("limit", 15)
        val events = queryRelaysOnce(JSONArray().put(filter).toString())
        return events
            .filter { ev ->
                val meta = runCatching { JSONObject(ev.content.ifBlank { "{}" }) }.getOrNull() ?: return@filter false
                extractUsernameFromEvent(ev, meta) == cleanHandle
            }
            .sortedWith(compareBy<NostrEvent> { it.createdAt }.thenBy { it.pubkey })
            .firstOrNull()
    }

    private suspend fun findPublicGroupByUsernameOnRelays(cleanHandle: String): GroupEntity? {
        val filter = JSONObject()
            .put("kinds", JSONArray().put(DIRECTORY_KIND))
            .put("#t", JSONArray().put(groupUsernameTag(cleanHandle)))
            .put("limit", 10)
        val events = queryRelaysOnce(JSONArray().put(filter).toString())
        events.sortedWith(compareBy<NostrEvent> { it.createdAt }.thenBy { it.pubkey })
            .forEach { ev -> applyDirectoryCard(ev) }
        return db.groupDao().findByUsername(cleanHandle)
    }

    private suspend fun resolvePubkey(query: String): String? {
        val trimmed = query.trim()
        val hex = Bech32.parsePublicKey(trimmed)
        if (hex != null) {
            return if (NostrCrypto.isValidPublicKeyHex(hex)) hex else null
        }
        if (trimmed.matches(Regex("(?i)([a-z0-9._-]+@)?[a-z0-9-]+(\\.[a-z0-9-]+)+"))) {
            return resolveNip05(trimmed.lowercase(Locale.US))
        }
        if (trimmed.startsWith("@") || (isValidUsername(trimmed) && !trimmed.contains('.') && !trimmed.contains('\''))) {
            val cleanHandle = normalizeUsername(trimmed)
            if (!isValidUsername(cleanHandle)) return null
            db.profileDao().findByUsername(cleanHandle)?.let { return it.pubkey }
            val winner = findEarliestUsernameClaimantOnRelays(cleanHandle)
            if (winner != null) {
                applyProfile(winner)
                return winner.pubkey
            }
        }
        return null
    }

    private suspend fun resolveNip05(identifier: String): String? {
        val at = identifier.indexOf('@')
        val local = if (at >= 0) identifier.substring(0, at) else "_"
        val domain = if (at >= 0) identifier.substring(at + 1) else identifier
        val url = "https://$domain/.well-known/nostr.json?name=${URLEncoder.encode(local, "UTF-8")}"
        val req = Request.Builder().url(url).get().build()
        return try {
            okHttp.newCall(req).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string() ?: return null
                val names = JSONObject(body).optJSONObject("names") ?: return null
                val pubkey = names.optString(local, "")
                if (!pubkey.matches(Regex("[0-9a-f]{64}")) || !NostrCrypto.isValidPublicKeyHex(pubkey)) {
                    return null
                }
                val existing = db.profileDao().getByPubkey(pubkey)
                db.profileDao().upsert(
                    (existing ?: ProfileEntity(pubkey = pubkey)).copy(nip05 = identifier)
                )
                pubkey
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun computeMediaId(url: String, sha256: String): String =
        Bech32.toHex(NostrCrypto.sha256("$url|$sha256")).take(24)

    // --- Decentralized Zero-Knowledge Mesh Micro-Relay & Blind Bridge Engine ---

    private fun startMeshSubsystems() {
        if (!_meshRelayEnabled.value) return
        val port = runCatching { meshServer.start() }.getOrDefault(0)
        _meshServerStats.value = meshServer.snapshotStats()
        if (port > 0) {
            meshDiscovery.start(
                localPort = port,
                isBridgeProvider = { _coverBridgeEnabled.value && hasConnectedUpstreamRelay() },
                capsuleCountProvider = { _meshServerStats.value.relayedEvents },
                onPeerDiscovered = { peer ->
                    scope.launch {
                        syncSinglePeer(peer)
                        refreshEphemeralMeshRelays()
                    }
                }
            )
        }
        if (_bleMeshEnabled.value && bleMesh.hasBlePermissions()) {
            bleMesh.start(
                loadSyncCapsules = { limit -> db.meshCapsuleDao().getForSync(limit, NostrEvent.unixNow()) },
                onBlindEventReceived = { ev, hop -> ingestBlindMeshEvent(ev, hop) }
            )
        }
    }

    private fun stopMeshSubsystems() {
        meshDiscovery.stop()
        meshServer.stop()
        bleMesh.stop()
        relayPool.setEphemeralMeshRelays(emptyList())
        _meshServerStats.value = MeshServerStats()
    }

    private fun hasConnectedUpstreamRelay(): Boolean {
        val upstreamSet = _relays.value.toSet()
        return relayPool.relayStatuses.value.any { it.state == RelayState.CONNECTED && it.url in upstreamSet }
    }

    private suspend fun storeOutgoingBlindCapsule(
        event: NostrEvent,
        recipientPubkey: String = ""
    ) {
        if (!_meshRelayEnabled.value) return
        val now = NostrEvent.unixNow()
        val forwardedAlready = hasConnectedUpstreamRelay()
        db.meshCapsuleDao().insertIgnore(
            MeshCapsuleEntity(
                eventId = event.id,
                kind = event.kind,
                recipientPubkey = recipientPubkey,
                eventJson = event.toJsonString(includeSignature = true),
                hopCount = 0,
                maxHops = MeshMicroRelayServer.MAX_HOPS,
                powBits = event.leadingZeroBits(),
                receivedAtSec = now,
                expiresAtSec = now + 7L * 24 * 60 * 60,
                forwardedUpstream = forwardedAlready
            )
        )
        meshServer.broadcastLiveEvent(event)
        _meshServerStats.value = meshServer.snapshotStats()
    }

    internal suspend fun ingestBlindMeshEvent(event: NostrEvent, incomingHop: Int): Boolean {
        if (!event.verify()) return false
        if (db.meshCapsuleDao().getById(event.id) != null) return false

        val now = NostrEvent.unixNow()
        val selfPub = _selfPubkey.value
        val sec = secretBytes
        val nextHop = (incomingHop + 1).coerceAtMost(MeshMicroRelayServer.MAX_HOPS)
        val recipientHint = if (event.kind == 1059) event.firstTag("p").orEmpty() else ""
        val upstreamLive = hasConnectedUpstreamRelay()
        val canForwardUpstream = _coverBridgeEnabled.value && upstreamLive

        val capsule = MeshCapsuleEntity(
            eventId = event.id,
            kind = event.kind,
            recipientPubkey = recipientHint,
            eventJson = event.toJsonString(includeSignature = true),
            hopCount = nextHop,
            maxHops = MeshMicroRelayServer.MAX_HOPS,
            powBits = event.leadingZeroBits(),
            receivedAtSec = now,
            expiresAtSec = now + 7L * 24 * 60 * 60,
            forwardedUpstream = canForwardUpstream
        )
        val inserted = db.meshCapsuleDao().insertIgnore(capsule)
        if (inserted <= 0L) return false

        db.meshCapsuleDao().trimToCapacity(1500)

        // Check if this opaque NIP-59 gift wrap is addressed to this user; never expose other peers' content
        if (event.kind == 1059 && sec != null && (recipientHint.isBlank() || recipientHint == selfPub)) {
            val rumor = Nip59.unwrap(sec, event)
            if (rumor != null) {
                onPrivateRumor(rumor, event.id, "mesh:local")
            }
        } else if (event.kind in setOf(0, 1, 10050, 1984, 1985, 39000)) {
            val subHint = when (event.kind) {
                1 -> if (event.tags.any { it.size >= 2 && it[0] == "t" && it[1] == "mariagram-story" }) "stories" else "geo"
                1984, 1985 -> "safety"
                else -> "mesh"
            }
            processIncomingEvent(subHint, event)
        }

        if (canForwardUpstream) {
            relayPool.publish(event, _relays.value)
        }
        _meshServerStats.value = meshServer.snapshotStats()
        return true
    }

    private suspend fun runPeriodicMeshMaintenance(now: Long) {
        db.meshCapsuleDao().purgeExpired(now)
        if (!_meshRelayEnabled.value) return

        _meshServerStats.value = meshServer.snapshotStats()
        refreshEphemeralMeshRelays()

        val peers = discoveredMeshPeers.value.take(3)
        peers.forEach { peer -> syncSinglePeer(peer) }

        if (hasConnectedUpstreamRelay()) {
            flushPendingCapsulesUpstream()
        }
    }

    private suspend fun syncSinglePeer(peer: DiscoveredMeshPeer): Int {
        val now = NostrEvent.unixNow()
        val caps = db.meshCapsuleDao().getForSync(200, now)
        val ids = db.meshCapsuleDao().getActiveIds(now)
        return MeshPeerSyncClient.syncWithPeer(
            peerWsUrl = peer.wsUrl,
            localCapsules = caps,
            localActiveIds = ids,
            onEventFromPeer = { ev, hop -> ingestBlindMeshEvent(ev, hop) }
        )
    }

    private suspend fun flushPendingCapsulesUpstream() {
        val upstream = _relays.value
        if (upstream.isEmpty() || !hasConnectedUpstreamRelay()) return
        val now = NostrEvent.unixNow()
        val pending = if (_coverBridgeEnabled.value) {
            db.meshCapsuleDao().getPendingUpstream(30, now)
        } else {
            db.meshCapsuleDao().getOwnPendingUpstream(30, now)
        }
        pending.forEach { cap ->
            val ev = NostrEvent.fromJsonString(cap.eventJson) ?: return@forEach
            if (ev.verify()) {
                relayPool.publish(ev, upstream)
                db.meshCapsuleDao().markForwardedUpstream(cap.eventId)
            }
        }
    }

    private fun refreshEphemeralMeshRelays() {
        val urls = discoveredMeshPeers.value
            .filter { it.isBridge || it.transport != "BLE" }
            .take(4)
            .map { it.wsUrl }
        relayPool.setEphemeralMeshRelays(urls)
    }
}
