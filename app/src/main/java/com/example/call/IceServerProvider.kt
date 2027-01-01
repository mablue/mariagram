package com.example.call

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Locale

data class IceServerSpec(
    val url: String,
    val username: String? = null,
    val credential: String? = null,
    val isTurn: Boolean = false,
    val source: String = "builtin" // builtin | custom
)

data class TurnConfig(
    val useBuiltInPublicTurn: Boolean = true,
    val relayOnlyMode: Boolean = false,
    val customUrlsRaw: String = "",
    val customUsername: String = "",
    val customCredential: String = ""
) {
    val customUrls: List<String>
        get() = IceServerProvider.parseUrlList(customUrlsRaw)

    val hasCustomTurn: Boolean
        get() = customUrls.any { it.startsWith("turn:", ignoreCase = true) || it.startsWith("turns:", ignoreCase = true) }

    fun toJsonString(): String = JSONObject().apply {
        put("useBuiltIn", useBuiltInPublicTurn)
        put("relayOnly", relayOnlyMode)
        put("customUrls", customUrlsRaw.trim())
        put("customUser", customUsername.trim())
        put("customCred", customCredential)
    }.toString()

    companion object {
        fun fromJsonString(raw: String?): TurnConfig {
            if (raw.isNullOrBlank()) return TurnConfig()
            return runCatching {
                val obj = JSONObject(raw)
                TurnConfig(
                    useBuiltInPublicTurn = obj.optBoolean("useBuiltIn", true),
                    relayOnlyMode = obj.optBoolean("relayOnly", false),
                    customUrlsRaw = obj.optString("customUrls", ""),
                    customUsername = obj.optString("customUser", ""),
                    customCredential = obj.optString("customCred", "")
                )
            }.getOrDefault(TurnConfig())
        }
    }
}

data class TurnProbeStatus(
    val isProbing: Boolean = false,
    val reachableCount: Int = 0,
    val totalCount: Int = 0,
    val fastestLatencyMs: Long? = null,
    val summary: String = "Not tested yet"
)

object IceServerProvider {
    private const val OPEN_RELAY_USER = "openrelayproject"
    private const val OPEN_RELAY_CRED = "openrelayproject"

    val DEFAULT_STUN_URLS = listOf(
        "stun:stun.l.google.com:19302",
        "stun:stun1.l.google.com:19302",
        "stun:stun2.l.google.com:19302",
        "stun:stun.cloudflare.com:3478",
        "stun:global.stun.twilio.com:3478",
        "stun:stun.relay.metered.ca:80",
        "stun:stun.nextcloud.com:443",
        "stun:stun.sipgate.net:3478",
        "stun:stun.voip.blackberry.com:3478",
        "stun:openrelay.metered.ca:80"
    )

    val BUILT_IN_PUBLIC_TURN_SPECS = listOf(
        // Prioritize TLS/TCP on port 443 first so restrictive firewalls/DPI cannot drop UDP-only signaling.
        IceServerSpec(
            url = "turns:openrelay.metered.ca:443?transport=tcp",
            username = OPEN_RELAY_USER,
            credential = OPEN_RELAY_CRED,
            isTurn = true,
            source = "builtin"
        ),
        IceServerSpec(
            url = "turn:openrelay.metered.ca:443?transport=tcp",
            username = OPEN_RELAY_USER,
            credential = OPEN_RELAY_CRED,
            isTurn = true,
            source = "builtin"
        ),
        IceServerSpec(
            url = "turn:openrelay.metered.ca:80?transport=tcp",
            username = OPEN_RELAY_USER,
            credential = OPEN_RELAY_CRED,
            isTurn = true,
            source = "builtin"
        ),
        IceServerSpec(
            url = "turn:openrelay.metered.ca:443",
            username = OPEN_RELAY_USER,
            credential = OPEN_RELAY_CRED,
            isTurn = true,
            source = "builtin"
        ),
        IceServerSpec(
            url = "turn:openrelay.metered.ca:80",
            username = OPEN_RELAY_USER,
            credential = OPEN_RELAY_CRED,
            isTurn = true,
            source = "builtin"
        ),
        IceServerSpec(
            url = "turns:openrelay.metered.ca:443",
            username = OPEN_RELAY_USER,
            credential = OPEN_RELAY_CRED,
            isTurn = true,
            source = "builtin"
        )
    )

    fun sanitizeIceServerUrl(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim().trim('"', '\'', ',', ';')
        if (trimmed.contains(' ') || trimmed.contains('\n') || trimmed.contains('\t')) return null
        val lower = trimmed.lowercase(Locale.US)
        val prefix = listOf("turns:", "turn:", "stuns:", "stun:").firstOrNull { lower.startsWith(it) }
            ?: return null
        val remainder = trimmed.substring(prefix.length).trim()
        if (remainder.isBlank()) return null
        val hostPort = remainder.substringBefore('?').substringBefore('/')
        val host = hostPort.substringBefore(':').trim()
        if (host.isBlank() || !host.contains('.')) return null
        val portPart = hostPort.substringAfter(':', "")
        if (portPart.isNotEmpty()) {
            val port = portPart.toIntOrNull() ?: return null
            if (port !in 1..65535) return null
        }
        return prefix + remainder
    }

    fun parseUrlList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        val results = linkedSetOf<String>()
        raw.split(',', '\n', ';')
            .mapNotNull { sanitizeIceServerUrl(it) }
            .forEach { results.add(it) }
        return results.toList()
    }

    /**
     * Builds the ordered ICE server list:
     * 1) Custom TURN/STUN servers first (so private/dedicated relays always take priority).
     * 2) Built-in public TURN fallback pool across UDP/TCP/TLS on ports 80 & 443.
     * 3) Fast global STUN servers (omitted when relayOnlyMode is enabled).
     */
    fun buildIceServerSpecs(config: TurnConfig): List<IceServerSpec> {
        val out = mutableListOf<IceServerSpec>()
        val seenUrls = mutableSetOf<String>()

        fun addUnique(spec: IceServerSpec) {
            val key = spec.url.lowercase(Locale.US)
            if (seenUrls.add(key)) out.add(spec)
        }

        val customUser = config.customUsername.trim().takeIf { it.isNotEmpty() }
        val customCred = config.customCredential.takeIf { it.isNotEmpty() }

        for (url in config.customUrls) {
            val lower = url.lowercase(Locale.US)
            val isTurn = lower.startsWith("turn:") || lower.startsWith("turns:")
            if (config.relayOnlyMode && !isTurn) continue
            addUnique(
                IceServerSpec(
                    url = url,
                    username = if (isTurn) customUser else null,
                    credential = if (isTurn) customCred else null,
                    isTurn = isTurn,
                    source = "custom"
                )
            )
        }

        if (config.useBuiltInPublicTurn) {
            BUILT_IN_PUBLIC_TURN_SPECS.forEach { addUnique(it) }
        }

        if (!config.relayOnlyMode) {
            DEFAULT_STUN_URLS.forEach { url ->
                addUnique(IceServerSpec(url = url, isTurn = false, source = "builtin"))
            }
        }

        return out
    }

    fun extractHostAndPort(iceUrl: String): Pair<String, Int>? {
        val clean = sanitizeIceServerUrl(iceUrl) ?: return null
        val lower = clean.lowercase(Locale.US)
        val defaultPort = when {
            lower.startsWith("turns:") || lower.startsWith("stuns:") -> 5349
            else -> 3478
        }
        val afterScheme = clean.substringAfter(':').substringBefore('?').substringBefore('/')
        val host = afterScheme.substringBefore(':').trim()
        if (host.isBlank()) return null
        val port = afterScheme.substringAfter(':', "").toIntOrNull() ?: defaultPort
        return host to port
    }

    suspend fun probeTurnServers(
        config: TurnConfig,
        timeoutMs: Int = 3500
    ): TurnProbeStatus = withContext(Dispatchers.IO) {
        val turnEndpoints = buildIceServerSpecs(config)
            .filter { it.isTurn }
            .mapNotNull { extractHostAndPort(it.url) }
            .distinct()

        if (turnEndpoints.isEmpty()) {
            return@withContext TurnProbeStatus(
                isProbing = false,
                reachableCount = 0,
                totalCount = 0,
                summary = "No TURN servers configured"
            )
        }

        val results = coroutineScope {
            turnEndpoints.map { (host, port) ->
                async {
                    val start = System.currentTimeMillis()
                    val ok = runCatching {
                        Socket().use { socket ->
                            socket.connect(InetSocketAddress(host, port), timeoutMs)
                            true
                        }
                    }.getOrDefault(false)
                    if (ok) (System.currentTimeMillis() - start).coerceAtLeast(1L) else null
                }
            }.awaitAll()
        }

        val liveLatencies = results.filterNotNull()
        val fastest = liveLatencies.minOrNull()
        val summary = when {
            liveLatencies.isNotEmpty() ->
                "TURN ready: ${liveLatencies.size}/${turnEndpoints.size} reachable (fastest ${fastest} ms)"
            else ->
                "TURN unreachable right now (${turnEndpoints.size} tested). Check network or add a custom TURN server."
        }

        TurnProbeStatus(
            isProbing = false,
            reachableCount = liveLatencies.size,
            totalCount = turnEndpoints.size,
            fastestLatencyMs = fastest,
            summary = summary
        )
    }

    fun encodeSpecsSummaryJson(specs: List<IceServerSpec>): String {
        val arr = JSONArray()
        specs.forEach { arr.put(it.url) }
        return arr.toString()
    }
}
