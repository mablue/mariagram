package com.example.call

import org.json.JSONObject

enum class CallPhase {
    IDLE,
    OUTGOING_RINGING,
    INCOMING_RINGING,
    CONNECTING,
    ACTIVE,
    ENDED
}

enum class CallSignalType {
    INVITE,
    ANSWER,
    ICE,
    REJECT,
    HANGUP,
    BUSY;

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
                CallSignal(
                    callId = id,
                    type = type,
                    sdp = obj.optString("sdp").takeIf { it.isNotBlank() },
                    candidate = obj.optString("cand").takeIf { it.isNotBlank() },
                    sdpMid = obj.optString("mid").takeIf { it.isNotBlank() },
                    sdpMLineIndex = obj.optInt("mline", 0),
                    reason = obj.optString("reason").takeIf { it.isNotBlank() },
                    sentAtSec = obj.optLong("ts", 0L)
                )
            }.getOrNull()
        }
    }
}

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
    val statusText: String = "",
    val errorText: String? = null
) {
    val isVisible: Boolean get() = phase != CallPhase.IDLE
}
