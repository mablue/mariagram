package com.example.call

import org.json.JSONArray
import org.json.JSONObject

enum class CallPhase {
    IDLE,
    OUTGOING_RINGING,
    INCOMING_RINGING,
    CONNECTING,
    ACTIVE,
    ENDED
}

enum class ConnectionQuality {
    EXCELLENT,
    GOOD,
    WEAK,
    RECONNECTING
}

enum class ConferenceLayoutMode {
    GRID,
    SPOTLIGHT
}

enum class CallSignalType {
    INVITE,
    ANSWER,
    ICE,
    REJECT,
    HANGUP,
    BUSY,
    MEDIA_STATE,
    REACT,
    HAND_RAISE,
    CONF_INVITE,
    CONF_JOIN,
    CONF_LEAVE,
    OFFER;

    companion object {
        fun fromName(raw: String?): CallSignalType? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

data class CallSignal(
    val callId: String,
    val type: CallSignalType,
    val sdp: String? = null,
    val candidate: String? = null,
    val sdpMid: String? = null,
    val sdpMLineIndex: Int = 0,
    val reason: String? = null,
    val isVideo: Boolean = false,
    val isMuted: Boolean = false,
    val isCameraOn: Boolean = false,
    val handRaised: Boolean = false,
    val reaction: String? = null,
    val roomId: String? = null,
    val roomTitle: String? = null,
    val members: List<String> = emptyList(),
    val sentAtSec: Long = System.currentTimeMillis() / 1000L
) {
    fun toJsonString(): String = JSONObject().apply {
        put("id", callId)
        put("type", type.name)
        if (!sdp.isNullOrBlank()) put("sdp", sdp)
        if (!candidate.isNullOrBlank()) put("cand", candidate)
        if (!sdpMid.isNullOrBlank()) put("mid", sdpMid)
        if (!candidate.isNullOrBlank()) put("mline", sdpMLineIndex)
        if (!reason.isNullOrBlank()) put("reason", reason)
        if (isVideo) put("vid", true)
        if (isMuted) put("muted", true)
        if (isCameraOn) put("cam", true)
        if (handRaised) put("hand", true)
        if (!reaction.isNullOrBlank()) put("react", reaction)
        if (!roomId.isNullOrBlank()) put("room", roomId)
        if (!roomTitle.isNullOrBlank()) put("title", roomTitle)
        if (members.isNotEmpty()) put("members", JSONArray(members))
        put("ts", sentAtSec)
    }.toString()

    companion object {
        fun fromJsonString(raw: String?): CallSignal? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val obj = JSONObject(raw)
                val id = obj.optString("id").trim()
                val type = CallSignalType.fromName(obj.optString("type")) ?: return@runCatching null
                if (id.isEmpty()) return@runCatching null
                val membersArr = obj.optJSONArray("members")
                val parsedMembers = buildList {
                    if (membersArr != null) {
                        for (i in 0 until membersArr.length()) {
                            val pub = membersArr.optString(i).trim()
                            if (pub.isNotEmpty()) add(pub)
                        }
                    }
                }
                CallSignal(
                    callId = id,
                    type = type,
                    sdp = obj.optString("sdp").takeIf { it.isNotBlank() },
                    candidate = obj.optString("cand").takeIf { it.isNotBlank() },
                    sdpMid = obj.optString("mid").takeIf { it.isNotBlank() },
                    sdpMLineIndex = obj.optInt("mline", 0),
                    reason = obj.optString("reason").takeIf { it.isNotBlank() },
                    isVideo = obj.optBoolean("vid", false),
                    isMuted = obj.optBoolean("muted", false),
                    isCameraOn = obj.optBoolean("cam", false),
                    handRaised = obj.optBoolean("hand", false),
                    reaction = obj.optString("react").takeIf { it.isNotBlank() },
                    roomId = obj.optString("room").takeIf { it.isNotBlank() },
                    roomTitle = obj.optString("title").takeIf { it.isNotBlank() },
                    members = parsedMembers,
                    sentAtSec = obj.optLong("ts", 0L)
                )
            }.getOrNull()
        }
    }
}

data class CallParticipant(
    val pubkey: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val avatarJson: String? = null,
    val isSelf: Boolean = false,
    val isMuted: Boolean = false,
    val isCameraOn: Boolean = false,
    val isHandRaised: Boolean = false,
    val isSpeaking: Boolean = false,
    val isConnected: Boolean = false,
    val quality: ConnectionQuality = ConnectionQuality.EXCELLENT
)

data class FloatingCallReaction(
    val id: Long,
    val emoji: String,
    val senderName: String,
    val xFraction: Float = 0.5f,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class ActiveCallState(
    val callId: String = "",
    val peerPubkey: String = "",
    val peerName: String = "",
    val peerAvatarUrl: String? = null,
    val peerAvatarJson: String? = null,
    val isOutgoing: Boolean = false,
    val phase: CallPhase = CallPhase.IDLE,
    val startedAtSec: Long = 0L,
    val connectedAtSec: Long = 0L,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isVideoCall: Boolean = false,
    val isCameraOn: Boolean = false,
    val isFrontCamera: Boolean = true,
    val isHandRaised: Boolean = false,
    val isGroupConference: Boolean = false,
    val roomId: String = "",
    val roomTitle: String = "",
    val layoutMode: ConferenceLayoutMode = ConferenceLayoutMode.SPOTLIGHT,
    val connectionQuality: ConnectionQuality = ConnectionQuality.GOOD,
    val latencyMs: Int? = null,
    val relayRouteLabel: String = "",
    val participants: List<CallParticipant> = emptyList(),
    val activeSpeakerPubkey: String? = null,
    val activeReactions: List<FloatingCallReaction> = emptyList(),
    val localVideoAvailable: Boolean = false,
    val remoteVideoAvailable: Boolean = false,
    val statusText: String = "",
    val errorText: String? = null
) {
    val isVisible: Boolean get() = phase != CallPhase.IDLE
}
