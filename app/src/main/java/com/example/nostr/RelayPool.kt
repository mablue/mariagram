package com.example.nostr

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.Collections
import java.util.LinkedHashMap
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class RelayState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

data class RelayStatus(
    val url: String,
    val state: RelayState
)

interface RelayPoolListener {
    fun onEvent(subscriptionId: String, event: NostrEvent, relay: String)
    fun onPrivateRumor(rumor: NostrEvent, wrapId: String, relay: String)
    fun onEose(subscriptionId: String, relay: String)
    fun onOk(eventId: String, accepted: Boolean, message: String, relay: String)
    fun onNotice(relay: String, message: String)
    fun onRelayConnectionResult(relay: String, connected: Boolean, latencyMs: Long? = null) {}
}

/**
 * Multi-relay WebSocket pool built on OkHttp with exponential backoff reconnect,
 * event deduplication, NIP-42 AUTH support, and transparent NIP-59 gift-wrap unwrapping.
 */
class RelayPool(
    @Volatile
    private var okHttpClient: OkHttpClient,
    private val listener: RelayPoolListener
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var secretBytes: ByteArray? = null

    @Volatile
    private var lanDirectClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private val defaultRelays = linkedSetOf<String>()
    private val ephemeralMeshRelays = linkedSetOf<String>()
    private val relays = ConcurrentHashMap<String, RelayConnection>()
    private val subscriptions = ConcurrentHashMap<String, Pair<String, Set<String>>>()

    private val seenMutex = Any()
    private val seen = object : LinkedHashMap<String, Boolean>(20000, 0.75f, false) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean =
            size > 20000
    }

    private val _relayStatuses = MutableStateFlow<List<RelayStatus>>(emptyList())
    val relayStatuses: StateFlow<List<RelayStatus>> = _relayStatuses.asStateFlow()

    fun setIdentity(secret: ByteArray?) {
        secretBytes = secret?.copyOf()
    }

    fun updateHttpClient(newClient: OkHttpClient) {
        okHttpClient = newClient
        synchronized(this) {
            val active = (defaultRelays + ephemeralMeshRelays).toList()
            relays.values.forEach { it.stop() }
            relays.clear()
            active.forEach { ensureRelayLocked(it) }
        }
        emitStatuses()
    }

    fun setEphemeralMeshRelays(urls: List<String>) {
        val normalized = urls.mapNotNull { normalizeRelayUrl(it) }.toSet()
        synchronized(this) {
            val removed = ephemeralMeshRelays - normalized
            removed.forEach { url ->
                if (url !in defaultRelays) {
                    relays.remove(url)?.stop()
                }
            }
            ephemeralMeshRelays.clear()
            ephemeralMeshRelays.addAll(normalized)
            normalized.forEach { ensureRelayLocked(it) }
        }
        emitStatuses()
    }

    fun setRelays(urls: List<String>) {
        val normalized = urls.mapNotNull { normalizeRelayUrl(it) }.toSet()
        synchronized(this) {
            val removed = defaultRelays - normalized
            removed.forEach { url ->
                if (url !in ephemeralMeshRelays) {
                    relays.remove(url)?.stop()
                }
            }
            defaultRelays.clear()
            defaultRelays.addAll(normalized)
            (defaultRelays + ephemeralMeshRelays).forEach { ensureRelayLocked(it) }
        }
        emitStatuses()
    }

    fun subscribe(id: String, filtersJsonArray: String, targetRelays: List<String> = emptyList()) {
        val targets = targetRelays.mapNotNull { normalizeRelayUrl(it) }.toSet()
        subscriptions[id] = filtersJsonArray to targets
        val requestMsg = buildReqMessage(id, filtersJsonArray)
        synchronized(this) {
            if (targets.isEmpty()) {
                relays.values.forEach { it.setSubscription(id, requestMsg) }
            } else {
                targets.forEach { url ->
                    ensureRelayLocked(url).setSubscription(id, requestMsg)
                }
            }
        }
    }

    fun unsubscribe(id: String) {
        subscriptions.remove(id)
        relays.values.forEach { it.removeSubscription(id) }
    }

    fun publish(event: NostrEvent, targetRelays: List<String> = emptyList()) {
        val payload = "[\"EVENT\",${event.toJsonString(includeSignature = true)}]"
        synchronized(this) {
            val targets = if (targetRelays.isEmpty()) {
                (defaultRelays + ephemeralMeshRelays).toList()
            } else {
                targetRelays.mapNotNull { normalizeRelayUrl(it) }.distinct()
            }
            targets.forEach { url ->
                ensureRelayLocked(url).send(payload, eventId = event.id)
            }
        }
    }

    /**
     * Immediately wakes up disconnected relays and recycles sockets stuck in CONNECTING
     * beyond [staleConnectingMs] (common on DPI/NAT-dropped connections).
     */
    fun reconnectDisconnected(resetBackoff: Boolean = true, staleConnectingMs: Long = 15_000L): Int {
        val targets: List<RelayConnection>
        synchronized(this) {
            (defaultRelays + ephemeralMeshRelays).forEach { ensureRelayLocked(it) }
            targets = relays.values.toList()
        }
        val now = System.currentTimeMillis()
        var woken = 0
        targets.forEach { conn ->
            if (conn.wakeIfNeeded(now, resetBackoff, staleConnectingMs)) {
                woken++
            }
        }
        emitStatuses()
        return woken
    }

    /**
     * Re-sends active REQ subscriptions on every currently connected relay socket.
     * Useful right after network recovery or returning from background.
     */
    fun refreshSubscriptions() {
        relays.values.forEach { it.resendSubscriptionsIfConnected() }
    }

    fun shutdown() {
        synchronized(this) {
            relays.values.forEach { it.stop() }
            relays.clear()
            defaultRelays.clear()
            ephemeralMeshRelays.clear()
            subscriptions.clear()
        }
        emitStatuses()
    }

    private fun ensureRelayLocked(url: String): RelayConnection {
        return relays.getOrPut(url) {
            RelayConnection(url).also { conn ->
                subscriptions.forEach { (subId, pair) ->
                    val (filtersJson, targets) = pair
                    if (targets.isEmpty() || targets.contains(url)) {
                        conn.setSubscription(subId, buildReqMessage(subId, filtersJson))
                    }
                }
                conn.start()
            }
        }
    }

    private fun buildReqMessage(id: String, filtersJsonArray: String): String {
        val req = JSONArray()
        req.put("REQ")
        req.put(id)
        try {
            val parsed = JSONArray(filtersJsonArray)
            for (i in 0 until parsed.length()) {
                req.put(parsed.get(i))
            }
        } catch (_: Exception) {
            try {
                req.put(JSONObject(filtersJsonArray))
            } catch (_: Exception) {
            }
        }
        return req.toString()
    }

    private fun emitStatuses() {
        val list = relays.values
            .map { RelayStatus(it.url, it.state) }
            .sortedBy { it.url }
        _relayStatuses.value = list
    }

    private fun deliverEvent(subscriptionId: String, event: NostrEvent, relay: String) {
        val key = "$subscriptionId:${event.id}"
        synchronized(seenMutex) {
            if (seen.containsKey(key)) return
            seen[key] = true
        }
        if (event.kind == 1059) {
            val sec = secretBytes ?: return
            val rumor = Nip59.unwrap(sec, event) ?: return
            listener.onPrivateRumor(rumor, event.id, relay)
        } else {
            listener.onEvent(subscriptionId, event, relay)
        }
    }

    private inner class RelayConnection(val url: String) {
        @Volatile
        var state: RelayState = RelayState.DISCONNECTED
            private set

        private var socket: WebSocket? = null
        private var connectJob: Job? = null
        @Volatile
        private var stopped = false
        @Volatile
        private var failures = 0
        @Volatile
        private var connectStartMs = 0L
        @Volatile
        private var pendingAuthEventId: String? = null
        @Volatile
        private var isAuthenticated = false
        private val outbox = Collections.synchronizedList(mutableListOf<String>())
        private val recentOutgoing = object : LinkedHashMap<String, String>(64, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
                size > 64
        }
        private val localSubs = ConcurrentHashMap<String, String>()

        fun start() {
            stopped = false
            connect()
        }

        fun stop() {
            stopped = true
            isAuthenticated = false
            connectJob?.cancel()
            socket?.close(1000, "closed")
            socket = null
            state = RelayState.DISCONNECTED
        }

        fun wakeIfNeeded(nowMs: Long, resetBackoff: Boolean, staleConnectingMs: Long): Boolean {
            if (stopped) return false
            val st = state
            val stalledConnecting = st == RelayState.CONNECTING &&
                connectStartMs > 0L &&
                (nowMs - connectStartMs) >= staleConnectingMs
            if (st == RelayState.CONNECTED) {
                return false
            }
            if (st == RelayState.CONNECTING && !stalledConnecting) {
                return false
            }
            if (resetBackoff) failures = 0
            connectJob?.cancel()
            if (stalledConnecting) {
                val old = socket
                socket = null
                runCatching { old?.cancel() }
            }
            connect()
            return true
        }

        fun resendSubscriptionsIfConnected() {
            val ws = socket
            if (state == RelayState.CONNECTED && ws != null) {
                flushSubscriptions(ws)
            }
        }

        fun send(message: String, eventId: String? = null) {
            if (!eventId.isNullOrBlank()) {
                synchronized(recentOutgoing) {
                    recentOutgoing[eventId] = message
                }
            }
            val ws = socket
            if (state == RelayState.CONNECTED && ws != null) {
                if (!ws.send(message)) {
                    queueOutbox(message)
                }
            } else {
                queueOutbox(message)
                if (state == RelayState.DISCONNECTED && !stopped) {
                    failures = failures.coerceAtMost(2)
                    connectJob?.cancel()
                    connect()
                }
            }
        }

        private fun queueOutbox(message: String) {
            synchronized(outbox) {
                if (outbox.contains(message)) return
                if (outbox.size >= 512) outbox.removeAt(0)
                outbox.add(message)
            }
        }

        fun setSubscription(id: String, requestMsg: String) {
            localSubs[id] = requestMsg
            val ws = socket
            if (state == RelayState.CONNECTED && ws != null) {
                ws.send(requestMsg)
            }
        }

        fun removeSubscription(id: String) {
            if (localSubs.remove(id) != null) {
                val ws = socket
                if (state == RelayState.CONNECTED && ws != null) {
                    val closeMsg = JSONArray().put("CLOSE").put(id).toString()
                    ws.send(closeMsg)
                }
            }
        }

        private fun connect() {
            if (stopped) return
            state = RelayState.CONNECTING
            emitStatuses()
            val req = try {
                Request.Builder().url(url).build()
            } catch (_: Exception) {
                state = RelayState.DISCONNECTED
                emitStatuses()
                return
            }
            val client = if (isLocalLanWsUrl(url)) {
                lanDirectClient
            } else {
                okHttpClient
            }
            connectStartMs = System.currentTimeMillis()
            socket = client.newWebSocket(req, object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    if (stopped) {
                        webSocket.close(1000, "stopped")
                        return
                    }
                    val rtt = (System.currentTimeMillis() - connectStartMs).coerceAtLeast(1L)
                    failures = 0
                    state = RelayState.CONNECTED
                    emitStatuses()
                    listener.onRelayConnectionResult(url, connected = true, latencyMs = rtt)
                    flushSubscriptions(webSocket)
                    flushOutbox(webSocket)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    handleMessage(webSocket, text)
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    webSocket.close(code, reason)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    onDisconnected()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    onDisconnected()
                }
            })
        }

        private fun onDisconnected() {
            if (stopped) return
            socket = null
            isAuthenticated = false
            state = RelayState.DISCONNECTED
            emitStatuses()
            listener.onRelayConnectionResult(url, connected = false, latencyMs = null)
            failures = (failures + 1).coerceAtMost(5)
            val delayMs = computeReconnectDelayMs(failures)
            connectJob?.cancel()
            connectJob = scope.launch {
                delay(delayMs)
                connect()
            }
        }

        private fun flushSubscriptions(ws: WebSocket) {
            localSubs.values.forEach { ws.send(it) }
        }

        private fun flushOutbox(ws: WebSocket) {
            val copy: List<String>
            synchronized(outbox) {
                copy = outbox.toList()
                outbox.clear()
            }
            copy.forEach { msg ->
                if (!ws.send(msg)) {
                    queueOutbox(msg)
                }
            }
        }

        private fun handleMessage(ws: WebSocket, message: String) {
            try {
                val json = JSONArray(message)
                if (json.length() < 2) return
                val type = json.optString(0)
                when (type) {
                    "EVENT" -> {
                        if (json.length() < 3) return
                        val subId = json.optString(1)
                        val eventObj = json.optJSONObject(2) ?: return
                        val event = NostrEvent.fromJson(eventObj) ?: return
                        if (!event.verify()) return
                        deliverEvent(subId, event, url)
                    }
                    "EOSE" -> listener.onEose(json.optString(1), url)
                    "OK" -> {
                        if (json.length() < 3) return
                        val eventId = json.optString(1)
                        val accepted = json.optBoolean(2)
                        val reason = json.optString(3, "")
                        if (eventId == pendingAuthEventId) {
                            pendingAuthEventId = null
                            if (accepted) {
                                isAuthenticated = true
                                flushSubscriptions(ws)
                                flushOutbox(ws)
                            }
                        } else {
                            if (accepted) {
                                synchronized(recentOutgoing) { recentOutgoing.remove(eventId) }
                            } else if (reason.startsWith("auth-required:", ignoreCase = true)) {
                                val retryPayload = synchronized(recentOutgoing) { recentOutgoing[eventId] }
                                if (retryPayload != null) {
                                    queueOutbox(retryPayload)
                                    if (isAuthenticated) {
                                        flushOutbox(ws)
                                    }
                                }
                            }
                            listener.onOk(eventId, accepted, reason, url)
                        }
                    }
                    "AUTH" -> {
                        val challenge = json.optString(1)
                        val sec = secretBytes ?: return
                        val auth = NostrEvent(
                            kind = 22242,
                            createdAt = NostrEvent.unixNow(),
                            tags = listOf(listOf("relay", url), listOf("challenge", challenge))
                        ).sign(sec) ?: return
                        pendingAuthEventId = auth.id
                        ws.send("[\"AUTH\",${auth.toJsonString(true)}]")
                    }
                    "CLOSED" -> {
                        val reason = json.optString(2, "")
                        if (!reason.startsWith("auth-required:")) {
                            listener.onEose(json.optString(1), url)
                        }
                    }
                    "NOTICE" -> listener.onNotice(url, json.optString(1))
                }
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        fun normalizeRelayUrl(input: String): String? {
            var url = input.trim()
            if (url.isEmpty()) return null
            if (!url.startsWith("wss://", ignoreCase = true) && !url.startsWith("ws://", ignoreCase = true)) {
                url = "wss://$url"
            }
            val schemeEnd = url.indexOf("://")
            if (schemeEnd > 0) {
                val authorityEnd = url.indexOf('/', schemeEnd + 3).let { if (it < 0) url.length else it }
                url = url.substring(0, authorityEnd).lowercase(Locale.US) + url.substring(authorityEnd)
            }
            while (url.length > 6 && url.endsWith('/')) {
                url = url.dropLast(1)
            }
            return url
        }

        fun isLocalLanWsUrl(url: String): Boolean {
            if (!url.startsWith("ws://", ignoreCase = true)) return false
            val host = url.removePrefix("ws://").removePrefix("WS://")
                .substringBefore('/')
                .substringBefore(':')
            if (host == "localhost" || host.endsWith(".local")) return true
            val parts = host.split('.')
            if (parts.size != 4) return false
            val b0 = parts[0].toIntOrNull() ?: return false
            val b1 = parts[1].toIntOrNull() ?: return false
            return b0 == 127 || b0 == 10 || (b0 == 192 && b1 == 168) || (b0 == 172 && b1 in 16..31)
        }

        const val MAX_BACKOFF_SECONDS = 12L

        /**
         * Fast, capped exponential backoff suitable for flaky/filtered mobile links.
         * Avoids sleeping 32-64s at 0 connected relays.
         */
        fun computeReconnectDelayMs(failures: Int, jitterMs: Long = (Math.random() * 1200.0).toLong()): Long {
            val capped = failures.coerceIn(1, 5)
            val baseSec = (1L shl capped).coerceAtMost(MAX_BACKOFF_SECONDS)
            return baseSec * 1000L + jitterMs.coerceAtLeast(0L)
        }

        fun createDefaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.SECONDS)
            .pingInterval(15, TimeUnit.SECONDS)
            .build()
    }
}
