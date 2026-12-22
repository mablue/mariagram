package com.example.mesh

import com.example.data.MeshCapsuleEntity
import com.example.nostr.NostrEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

data class MeshServerStats(
    val running: Boolean = false,
    val port: Int = 0,
    val localUrls: List<String> = emptyList(),
    val connectedClients: Int = 0,
    val relayedEvents: Int = 0
) {
    val webUrls: List<String>
        get() = localUrls.map { com.example.web.CrossPlatformLinks.wsToHttpBaseUrl(it).trimEnd('/') + "/" }
}

/**
 * Embedded zero-knowledge Nostr Micro-Relay (RFC 6455 WebSocket + HTTP /health).
 * Every client can serve as a dynamic-IP relay node without inspecting encrypted NIP-59 payloads,
 * supporting both standard Nostr EVENT/REQ/CLOSE and bandwidth-saving MESH_INV set-reconciliation.
 */
class MeshMicroRelayServer(
    private val loadActiveIds: suspend () -> List<String>,
    private val loadSyncCapsules: suspend (Int) -> List<MeshCapsuleEntity>,
    private val loadCapsulesByIds: suspend (List<String>) -> List<MeshCapsuleEntity>,
    private val onBlindEventReceived: suspend (NostrEvent, Int) -> Boolean,
    private val isBridgeModeEnabled: () -> Boolean
) {
    private var scope: CoroutineScope? = null
    private var acceptJob: Job? = null
    private var serverSocket: ServerSocket? = null
    private val running = AtomicBoolean(false)
    private val relayedCounter = AtomicInteger(0)
    private val sessions = ConcurrentHashMap<String, ClientSession>()

    @Volatile
    var boundPort: Int = 0
        private set

    fun start(preferredPort: Int = DEFAULT_PORT): Int {
        if (running.get() && serverSocket?.isClosed == false) {
            return boundPort
        }
        stop()
        val ss = runCatching {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(preferredPort))
            }
        }.getOrElse {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(0))
            }
        }
        serverSocket = ss
        boundPort = ss.localPort
        running.set(true)
        val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = serverScope
        acceptJob = serverScope.launch {
            while (isActive && running.get()) {
                try {
                    val client = ss.accept()
                    client.soTimeout = 60_000
                    serverScope.launch { handleClient(client) }
                } catch (_: Exception) {
                    if (!running.get()) break
                }
            }
        }
        return boundPort
    }

    fun stop() {
        running.set(false)
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        sessions.values.forEach { it.close() }
        sessions.clear()
        scope?.cancel()
        scope = null
        boundPort = 0
    }

    fun snapshotStats(): MeshServerStats = MeshServerStats(
        running = running.get(),
        port = boundPort,
        localUrls = if (running.get() && boundPort > 0) {
            resolveLocalLanAddresses().map { "ws://$it:$boundPort" }
        } else {
            emptyList()
        },
        connectedClients = sessions.size,
        relayedEvents = relayedCounter.get()
    )

    fun broadcastLiveEvent(event: NostrEvent) {
        if (!running.get() || sessions.isEmpty()) return
        val eventJson = event.toJsonString(includeSignature = true)
        sessions.values.forEach { session ->
            session.deliverIfMatches(event, eventJson)
        }
    }

    private suspend fun handleClient(socket: Socket) {
        val sessionId = "${socket.inetAddress?.hostAddress ?: "peer"}:${socket.port}:${System.nanoTime()}"
        try {
            val input = BufferedInputStream(socket.getInputStream())
            val output = BufferedOutputStream(socket.getOutputStream())
            val requestLine = readHttpLine(input) ?: return
            val headers = mutableMapOf<String, String>()
            while (true) {
                val line = readHttpLine(input) ?: break
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon > 0) {
                    headers[line.substring(0, colon).trim().lowercase()] =
                        line.substring(colon + 1).trim()
                }
            }

            val wsKey = headers["sec-websocket-key"]
            if (wsKey == null) {
                val requestTarget = requestLine.split(Regex("\\s+")).getOrNull(1)?.trim().orEmpty().ifEmpty { "/" }
                val path = requestTarget.substringBefore('?').lowercase()
                val query = requestTarget.substringAfter('?', "")
                val queryParams = parseQueryParams(query)
                val acceptHeader = headers["accept"].orEmpty().lowercase()
                val response = resolveHttpResponse(
                    path = path,
                    queryParams = queryParams,
                    hostHeader = headers["host"].orEmpty(),
                    acceptHeader = acceptHeader,
                    capsulesCount = runCatching { loadActiveIds().size }.getOrDefault(0),
                    bridgeEnabled = isBridgeModeEnabled()
                )
                val bodyBytes = response.body.toByteArray(Charsets.UTF_8)
                val resp = buildString {
                    append("HTTP/1.1 200 OK\r\n")
                    append("Content-Type: ").append(response.contentType).append("\r\n")
                    append("Cache-Control: no-store\r\n")
                    append("Content-Length: ").append(bodyBytes.size).append("\r\n")
                    append("Connection: close\r\n\r\n")
                }
                output.write(resp.toByteArray(Charsets.UTF_8))
                output.write(bodyBytes)
                output.flush()
                return
            }

            val accept = computeWebSocketAccept(wsKey)
            val handshake = buildString {
                append("HTTP/1.1 101 Switching Protocols\r\n")
                append("Upgrade: websocket\r\n")
                append("Connection: Upgrade\r\n")
                append("Sec-WebSocket-Accept: ").append(accept).append("\r\n\r\n")
            }
            output.write(handshake.toByteArray(Charsets.UTF_8))
            output.flush()

            val session = ClientSession(socket, output)
            sessions[sessionId] = session

            val fragBuffer = java.io.ByteArrayOutputStream()
            var fragActive = false
            while (running.get() && !socket.isClosed) {
                val frame = readWebSocketFrame(input) ?: break
                when (frame.opcode) {
                    0x8 -> { // Close
                        session.sendControlFrame(0x8, ByteArray(0))
                        break
                    }
                    0x9 -> { // Ping -> Pong
                        session.sendControlFrame(0xA, frame.payload)
                    }
                    0x1 -> { // Text frame (single or start of fragmented message)
                        if (frame.fin && !fragActive) {
                            processNostrOrMeshFrame(String(frame.payload, Charsets.UTF_8), session)
                        } else {
                            fragBuffer.reset()
                            if (frame.payload.size <= MAX_FRAME_BYTES) {
                                fragBuffer.write(frame.payload)
                                fragActive = true
                            } else {
                                fragActive = false
                            }
                        }
                    }
                    0x0 -> { // Continuation frame
                        if (fragActive) {
                            if (fragBuffer.size() + frame.payload.size > MAX_FRAME_BYTES) {
                                fragBuffer.reset()
                                fragActive = false
                            } else {
                                fragBuffer.write(frame.payload)
                                if (frame.fin) {
                                    val text = String(fragBuffer.toByteArray(), Charsets.UTF_8)
                                    fragBuffer.reset()
                                    fragActive = false
                                    processNostrOrMeshFrame(text, session)
                                }
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            sessions.remove(sessionId)?.close()
            runCatching { socket.close() }
        }
    }

    private suspend fun processNostrOrMeshFrame(text: String, session: ClientSession) {
        val arr = try {
            JSONArray(text)
        } catch (_: Exception) {
            return
        }
        if (arr.length() < 1) return
        when (arr.optString(0)) {
            "EVENT" -> {
                val evObj = arr.optJSONObject(1) ?: return
                val event = NostrEvent.fromJson(evObj) ?: return
                if (!event.verify()) {
                    session.sendText("[\"OK\",${JSONObject.quote(event.id)},false,\"invalid signature\"]")
                    return
                }
                val hop = arr.optInt(2, 0).coerceIn(0, MAX_HOPS)
                val accepted = onBlindEventReceived(event, hop)
                if (accepted) {
                    relayedCounter.incrementAndGet()
                    broadcastLiveEvent(event)
                }
                session.sendText("[\"OK\",${JSONObject.quote(event.id)},true,\"\"]")
            }
            "REQ" -> {
                if (arr.length() < 3) return
                val subId = arr.optString(1)
                val filters = mutableListOf<JSONObject>()
                for (i in 2 until arr.length()) {
                    arr.optJSONObject(i)?.let { filters.add(it) }
                }
                session.setSubscription(subId, filters)
                val maxLimit = filters.mapNotNull { f -> f.optInt("limit", 0).takeIf { it > 0 } }
                    .maxOrNull()?.coerceIn(1, 220) ?: 220
                val capsules = loadSyncCapsules(maxLimit)
                capsules.forEach { cap ->
                    val ev = NostrEvent.fromJsonString(cap.eventJson) ?: return@forEach
                    if (filters.any { matchesFilter(ev, it) }) {
                        session.sendText("[\"EVENT\",${JSONObject.quote(subId)},${cap.eventJson}]")
                    }
                }
                session.sendText("[\"EOSE\",${JSONObject.quote(subId)}]")
            }
            "CLOSE" -> {
                val subId = arr.optString(1)
                session.removeSubscription(subId)
            }
            "MESH_INV" -> {
                // Set-Reconciliation: peer sends IDs it already holds; we ask only for what we miss
                // and push only what peer lacks.
                val peerIdsArr = arr.optJSONArray(1) ?: JSONArray()
                val peerSet = HashSet<String>(peerIdsArr.length())
                for (i in 0 until peerIdsArr.length()) {
                    val id = peerIdsArr.optString(i)
                    if (id.isNotBlank()) peerSet.add(id)
                }
                val localCaps = loadSyncCapsules(160)
                val missingAtPeer = localCaps
                    .filter { it.eventId !in peerSet && it.hopCount < it.maxHops && it.eventJson.isNotBlank() }
                    .take(28)
                missingAtPeer.forEach { cap ->
                    session.sendText("[\"MESH_EVENT\",${cap.eventJson},${cap.hopCount}]")
                }
                val ourSet = loadActiveIds().toSet()
                val wantFromPeer = peerSet.filter { it !in ourSet }.take(28)
                val wantArr = JSONArray(wantFromPeer)
                session.sendText("[\"MESH_WANT\",$wantArr]")
            }
            "MESH_WANT" -> {
                val wantArr = arr.optJSONArray(1) ?: return
                val wantIds = (0 until wantArr.length()).mapNotNull {
                    wantArr.optString(it).takeIf { id -> id.isNotBlank() }
                }.take(32)
                if (wantIds.isNotEmpty()) {
                    loadCapsulesByIds(wantIds).forEach { cap ->
                        if (cap.eventJson.isNotBlank()) {
                            session.sendText("[\"MESH_EVENT\",${cap.eventJson},${cap.hopCount}]")
                        }
                    }
                }
            }
            "MESH_EVENT" -> {
                val evObj = arr.optJSONObject(1) ?: return
                val event = NostrEvent.fromJson(evObj) ?: return
                if (!event.verify()) return
                val hop = arr.optInt(2, 0).coerceIn(0, MAX_HOPS)
                if (onBlindEventReceived(event, hop)) {
                    relayedCounter.incrementAndGet()
                    broadcastLiveEvent(event)
                }
            }
        }
    }

    private inner class ClientSession(
        private val socket: Socket,
        private val output: OutputStream
    ) {
        private val subs = ConcurrentHashMap<String, List<JSONObject>>()
        private val writeLock = Any()

        fun setSubscription(id: String, filters: List<JSONObject>) {
            subs[id] = filters
        }

        fun removeSubscription(id: String) {
            subs.remove(id)
        }

        fun deliverIfMatches(event: NostrEvent, eventJson: String) {
            subs.forEach { (subId, filters) ->
                if (filters.any { matchesFilter(event, it) }) {
                    sendText("[\"EVENT\",${JSONObject.quote(subId)},$eventJson]")
                }
            }
        }

        fun sendText(text: String) {
            val bytes = text.toByteArray(Charsets.UTF_8)
            sendFrame(0x1, bytes)
        }

        fun sendControlFrame(opcode: Int, payload: ByteArray) {
            sendFrame(opcode, payload)
        }

        private fun sendFrame(opcode: Int, payload: ByteArray) {
            synchronized(writeLock) {
                if (socket.isClosed) return
                try {
                    output.write(0x80 or (opcode and 0x0F))
                    val len = payload.size
                    when {
                        len <= 125 -> output.write(len)
                        len <= 65535 -> {
                            output.write(126)
                            output.write((len shr 8) and 0xFF)
                            output.write(len and 0xFF)
                        }
                        else -> {
                            output.write(127)
                            val longLen = len.toLong()
                            for (shift in 56 downTo 0 step 8) {
                                output.write(((longLen ushr shift) and 0xFFL).toInt())
                            }
                        }
                    }
                    output.write(payload)
                    output.flush()
                } catch (_: Exception) {
                }
            }
        }

        fun close() {
            runCatching { socket.close() }
        }
    }

    private class WsFrame(val opcode: Int, val payload: ByteArray, val fin: Boolean)

    private fun readWebSocketFrame(input: InputStream): WsFrame? {
        val b1 = input.read()
        if (b1 < 0) return null
        val b2 = input.read()
        if (b2 < 0) return null
        val fin = (b1 and 0x80) != 0
        val opcode = b1 and 0x0F
        val masked = (b2 and 0x80) != 0
        var len = (b2 and 0x7F).toLong()
        if (len == 126L) {
            val hi = input.read()
            val lo = input.read()
            if (hi < 0 || lo < 0) return null
            len = ((hi shl 8) or lo).toLong()
        } else if (len == 127L) {
            len = 0L
            for (i in 0 until 8) {
                val b = input.read()
                if (b < 0) return null
                len = (len shl 8) or b.toLong()
            }
        }
        if (len < 0 || len > MAX_FRAME_BYTES) return null
        val mask = if (masked) {
            ByteArray(4).also { readFully(input, it) }
        } else {
            null
        }
        val payload = ByteArray(len.toInt())
        readFully(input, payload)
        if (mask != null) {
            for (i in payload.indices) {
                payload[i] = (payload[i].toInt() xor mask[i and 3].toInt()).toByte()
            }
        }
        return WsFrame(opcode, payload, fin)
    }

    private fun readFully(input: InputStream, dest: ByteArray) {
        var offset = 0
        while (offset < dest.size) {
            val r = input.read(dest, offset, dest.size - offset)
            if (r < 0) throw EOFException()
            offset += r
        }
    }

    private fun readHttpLine(input: InputStream): String? {
        val sb = StringBuilder()
        while (sb.length < 4096) {
            val ch = input.read()
            if (ch < 0) return if (sb.isEmpty()) null else sb.toString()
            if (ch == '\n'.code) break
            if (ch != '\r'.code) sb.append(ch.toChar())
        }
        return sb.toString()
    }

    companion object {
        const val DEFAULT_PORT = 18080
        const val MAX_HOPS = 8
        private const val MAX_FRAME_BYTES = 512 * 1024
        private const val WS_MAGIC = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"

        fun computeWebSocketAccept(key: String): String {
            val sha1 = MessageDigest.getInstance("SHA-1")
                .digest((key.trim() + WS_MAGIC).toByteArray(Charsets.US_ASCII))
            return Base64.getEncoder().encodeToString(sha1)
        }

        data class HttpResponsePayload(val contentType: String, val body: String)

        fun parseQueryParams(rawQuery: String): Map<String, String> {
            if (rawQuery.isBlank()) return emptyMap()
            val map = linkedMapOf<String, String>()
            rawQuery.split('&').forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) {
                    val k = runCatching { java.net.URLDecoder.decode(pair.substring(0, idx), "UTF-8") }.getOrDefault(pair.substring(0, idx))
                    val v = runCatching { java.net.URLDecoder.decode(pair.substring(idx + 1), "UTF-8") }.getOrDefault(pair.substring(idx + 1))
                    map[k] = v
                }
            }
            return map
        }

        fun resolveHttpResponse(
            path: String,
            queryParams: Map<String, String>,
            hostHeader: String,
            acceptHeader: String,
            capsulesCount: Int,
            bridgeEnabled: Boolean
        ): HttpResponsePayload {
            val cleanPath = path.trim().lowercase().ifEmpty { "/" }
            if (cleanPath == "/manifest.json") {
                return HttpResponsePayload(
                    contentType = "application/manifest+json; charset=utf-8",
                    body = com.example.web.MariagramWebClient.buildManifestJson()
                )
            }
            val wantsWeb = (cleanPath == "/" || cleanPath == "/web" || cleanPath == "/conf" || cleanPath == "/index.html")
                && !acceptHeader.startsWith("application/json")
            if (wantsWeb) {
                val safeHost = hostHeader.trim().takeIf {
                    it.isNotEmpty() && it.length <= 120 && it.all { c ->
                        c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c == '.' || c == ':' || c == '-' || c == '[' || c == ']'
                    }
                }.orEmpty()
                val wsUrl = if (safeHost.isNotEmpty()) "ws://$safeHost" else ""
                val lang = queryParams["lang"]?.takeIf { it in setOf("fa", "ar", "en") } ?: "en"
                val room = queryParams["room"].orEmpty().ifBlank { "main" }
                val title = queryParams["title"].orEmpty().ifBlank { "Mariagram Conference" }
                return HttpResponsePayload(
                    contentType = "text/html; charset=utf-8",
                    body = com.example.web.MariagramWebClient.buildHtml(
                        relayWsUrl = wsUrl,
                        language = lang,
                        defaultRoom = room,
                        defaultTitle = title,
                        isConferencePath = cleanPath == "/conf"
                    )
                )
            }
            val healthBody = JSONObject()
                .put("service", "mariagram-micro-relay")
                .put("v", 2)
                .put("bridge", bridgeEnabled)
                .put("capsules", capsulesCount)
                .put("web_ui", true)
                .put("platforms", JSONArray(listOf("android", "web", "ios-safari", "windows", "macos", "linux")))
                .toString()
            return HttpResponsePayload(
                contentType = "application/json; charset=utf-8",
                body = healthBody
            )
        }

        fun matchesFilter(event: NostrEvent, filter: JSONObject): Boolean {
            filter.optJSONArray("ids")?.let { ids ->
                var found = false
                for (i in 0 until ids.length()) {
                    if (event.id == ids.optString(i)) {
                        found = true
                        break
                    }
                }
                if (!found) return false
            }
            filter.optJSONArray("kinds")?.let { kinds ->
                var found = false
                for (i in 0 until kinds.length()) {
                    if (event.kind == kinds.optInt(i, -1)) {
                        found = true
                        break
                    }
                }
                if (!found) return false
            }
            filter.optJSONArray("authors")?.let { authors ->
                var found = false
                for (i in 0 until authors.length()) {
                    if (event.pubkey == authors.optString(i)) {
                        found = true
                        break
                    }
                }
                if (!found) return false
            }
            val since = filter.optLong("since", 0L)
            if (since > 0L && event.createdAt < since) return false
            val until = filter.optLong("until", 0L)
            if (until > 0L && event.createdAt > until) return false

            val keys = filter.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (k.startsWith("#") && k.length == 2) {
                    val tagName = k.substring(1)
                    val allowed = filter.optJSONArray(k) ?: continue
                    val values = event.tags.filter { it.size >= 2 && it[0] == tagName }.map { it[1] }.toSet()
                    var matched = false
                    for (i in 0 until allowed.length()) {
                        if (allowed.optString(i) in values) {
                            matched = true
                            break
                        }
                    }
                    if (!matched) return false
                }
            }
            return true
        }

        fun resolveLocalLanAddresses(): List<String> {
            return runCatching {
                val out = linkedSetOf<String>()
                val ifaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
                for (iface in ifaces) {
                    if (!iface.isUp || iface.isLoopback) continue
                    val addrs = iface.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            addr.hostAddress?.let { out.add(it) }
                        }
                    }
                }
                out.toList()
            }.getOrDefault(emptyList())
        }
    }
}
