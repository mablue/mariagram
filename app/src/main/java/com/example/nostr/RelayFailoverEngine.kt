package com.example.nostr

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class RelayHealthRecord(
    val url: String,
    val successCount: Int = 0,
    val failureCount: Int = 0,
    val consecutiveFailures: Int = 0,
    val lastSuccessSec: Long = 0L,
    val lastFailureSec: Long = 0L,
    val avgLatencyMs: Long = 0L,
    val source: String = "seed", // seed, directory, nip66, user
    val isPinnedByUser: Boolean = false
) {
    /**
     * Higher score means a more reliable, faster relay candidate.
     * Unseen relays get a neutral baseline so they still get probed.
     */
    fun reliabilityScore(nowSec: Long = System.currentTimeMillis() / 1000L): Double {
        val total = successCount.coerceAtLeast(0).toLong() + failureCount.coerceAtLeast(0).toLong()
        val baseRate = if (total == 0L) 0.55 else (successCount.coerceAtLeast(0).toDouble() + 1.0) / (total.toDouble() + 2.0)
        val latencyBonus = when {
            avgLatencyMs <= 0L -> 0.0
            avgLatencyMs < 400L -> 0.25
            avgLatencyMs < 900L -> 0.15
            avgLatencyMs < 2000L -> 0.05
            else -> -0.10
        }
        val failurePenalty = (consecutiveFailures * 0.22).coerceAtMost(0.95)
        val recencyBonus = if (lastSuccessSec > 0L && (nowSec - lastSuccessSec) < 3600L) 0.15 else 0.0
        val pinBonus = if (isPinnedByUser) 0.5 else 0.0
        return baseRate + latencyBonus + recencyBonus + pinBonus - failurePenalty
    }

    fun isRecentlyHealthy(nowSec: Long, maxAgeSec: Long = 1800L): Boolean =
        consecutiveFailures == 0 && lastSuccessSec > 0L && (nowSec - lastSuccessSec) <= maxAgeSec

    fun toJson(): JSONObject = JSONObject().apply {
        put("url", url)
        put("ok", successCount)
        put("fail", failureCount)
        put("cfail", consecutiveFailures)
        put("lastOk", lastSuccessSec)
        put("lastFail", lastFailureSec)
        put("lat", avgLatencyMs)
        put("src", source)
        put("pin", isPinnedByUser)
    }

    companion object {
        fun fromJson(obj: JSONObject?): RelayHealthRecord? {
            if (obj == null) return null
            val url = RelayPool.normalizeRelayUrl(obj.optString("url")) ?: return null
            return RelayHealthRecord(
                url = url,
                successCount = obj.optInt("ok", 0).coerceAtLeast(0),
                failureCount = obj.optInt("fail", 0).coerceAtLeast(0),
                consecutiveFailures = obj.optInt("cfail", 0).coerceAtLeast(0),
                lastSuccessSec = obj.optLong("lastOk", 0L).coerceAtLeast(0L),
                lastFailureSec = obj.optLong("lastFail", 0L).coerceAtLeast(0L),
                avgLatencyMs = obj.optLong("lat", 0L).coerceAtLeast(0L),
                source = obj.optString("src", "seed").ifBlank { "seed" },
                isPinnedByUser = obj.optBoolean("pin", false)
            )
        }
    }
}

data class RelayFailoverStatus(
    val autoFailoverEnabled: Boolean = true,
    val isHealing: Boolean = false,
    val connectedCount: Int = 0,
    val activeCount: Int = 0,
    val candidatePoolSize: Int = 0,
    val lastDiscoverySec: Long = 0L,
    val lastHealSec: Long = 0L,
    val lastEventSummary: String = "Standing by"
)

data class FailoverPlan(
    val nextActiveRelays: List<String>,
    val evictedRelays: List<String>,
    val promotedRelays: List<String>
)

/**
 * Pure, testable relay directory parser & self-healing failover planner.
 */
object RelayFailoverEngine {
    const val MIN_HEALTHY_RELAYS = 3
    const val TARGET_ACTIVE_RELAYS = 6
    const val MAX_ACTIVE_RELAYS = 8
    const val EVICT_CONSECUTIVE_FAILURES = 3
    const val DISCOVERY_INTERVAL_SEC = 6L * 3600L // Check public directories every 6h
    const val MAX_CANDIDATE_POOL = 180

    val DIRECTORY_ENDPOINTS = listOf(
        "https://api.nostr.watch/v2/relays.list",
        "https://nostr.watch/relays/data.json",
        "https://nostr.watch/data.json"
    )

    val CURATED_SEED_RELAYS = listOf(
        "wss://nos.lol",
        "wss://relay.damus.io",
        "wss://relay.primal.net",
        "wss://relay.snort.social",
        "wss://relay.nostr.net",
        "wss://offchain.pub",
        "wss://nostr.mom",
        "wss://nostr.oxtr.dev",
        "wss://nostr.bitcoiner.social",
        "wss://purplepag.es",
        "wss://relay.nostr.band",
        "wss://eden.nostr.land",
        "wss://relay.noswhere.com",
        "wss://nostr.fmt.wiz.biz",
        "wss://relay.current.fyi"
    )

    fun sanitizePublicRelayUrl(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim().trim('"', '\'', ',', ';')
        if (!trimmed.startsWith("wss://", ignoreCase = true)) return null
        val normalized = RelayPool.normalizeRelayUrl(trimmed) ?: return null
        val lower = normalized.lowercase(Locale.US)
        if (lower.length < 10 || lower.length > 140) return null
        if (lower.contains(' ') || lower.contains('\n') || lower.contains('\t')) return null
        if (lower.contains(".onion") || lower.contains(".i2p")) return null
        val host = lower.removePrefix("wss://").substringBefore('/').substringBefore(':')
        if (host.isBlank() || !host.contains('.') || host == "localhost") return null
        if (host.matches(Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$"))) return null
        return normalized
    }

    /**
     * Parses relay URLs from diverse public directory formats:
     * - JSON array of strings: ["wss://nos.lol", ...]
     * - JSON array of objects: [{"url":"wss://...", "online":true}, ...]
     * - JSON object containing "relays" / "online" / "data" / "list"
     * - JSON object keyed directly by relay URLs
     * - Plain text fallback (one wss:// URL per line)
     */
    fun parseDirectoryPayload(raw: String, maxItems: Int = MAX_CANDIDATE_POOL): List<String> {
        if (raw.isBlank()) return emptyList()
        val found = linkedSetOf<String>()
        val trimmed = raw.trim()

        fun collectFromJsonArray(arr: JSONArray?) {
            if (arr == null) return
            for (i in 0 until arr.length()) {
                if (found.size >= maxItems) return
                val el = arr.opt(i) ?: continue
                when (el) {
                    is String -> sanitizePublicRelayUrl(el)?.let { found.add(it) }
                    is JSONObject -> {
                        val isOnline = if (el.has("online")) el.optBoolean("online", true) else true
                        val isReachable = if (el.has("reachable")) el.optBoolean("reachable", true) else true
                        if (isOnline && isReachable) {
                            val candidate = el.optString("url").ifBlank { el.optString("relay") }
                            sanitizePublicRelayUrl(candidate)?.let { found.add(it) }
                        }
                    }
                }
            }
        }

        fun collectFromJsonObject(obj: JSONObject?, depth: Int = 0) {
            if (obj == null || depth > 4 || found.size >= maxItems) return
            listOf("online", "relays", "data", "list", "items").forEach { key ->
                val v = obj.opt(key)
                when (v) {
                    is JSONArray -> collectFromJsonArray(v)
                    is JSONObject -> collectFromJsonObject(v, depth + 1)
                }
            }
            val keys = obj.keys()
            while (keys.hasNext() && found.size < maxItems) {
                val k = keys.next()
                if (k.startsWith("wss://", ignoreCase = true)) {
                    val v = obj.opt(k)
                    val ok = when (v) {
                        is JSONObject -> (!v.has("online") || v.optBoolean("online", true))
                        is Boolean -> v
                        else -> true
                    }
                    if (ok) sanitizePublicRelayUrl(k)?.let { found.add(it) }
                }
            }
        }

        val parsedJson = runCatching {
            when {
                trimmed.startsWith("[") -> collectFromJsonArray(JSONArray(trimmed))
                trimmed.startsWith("{") -> collectFromJsonObject(JSONObject(trimmed))
            }
        }.isSuccess

        if (!parsedJson || found.isEmpty()) {
            // Regex fallback for plain text lists or unusual JSON wrappers
            val regex = Regex("wss://[a-zA-Z0-9._-]+(?::\\d{2,5})?(?:/[a-zA-Z0-9._~:/?#@!$&'()*+,;=-]*)?")
            for (match in regex.findAll(trimmed)) {
                if (found.size >= maxItems) break
                sanitizePublicRelayUrl(match.value)?.let { found.add(it) }
            }
        }
        return found.toList()
    }

    /**
     * Pure planner deciding which failing relays to evict and which verified live backups
     * to promote so the active relay pool remains healthy for novice users.
     */
    fun computeFailoverPlan(
        currentActive: List<String>,
        connectedNow: Set<String>,
        healthMap: Map<String, RelayHealthRecord>,
        verifiedBackups: List<String>,
        nowSec: Long,
        minHealthy: Int = MIN_HEALTHY_RELAYS,
        targetActive: Int = TARGET_ACTIVE_RELAYS,
        maxActive: Int = MAX_ACTIVE_RELAYS
    ): FailoverPlan {
        val activeNorm = currentActive.mapNotNull { RelayPool.normalizeRelayUrl(it) }.distinct()
        val kept = linkedSetOf<String>()
        val evicted = mutableListOf<String>()

        for (url in activeNorm) {
            val rec = healthMap[url]
            val isConnected = url in connectedNow
            val isPinned = rec?.isPinnedByUser == true
            val isDead = !isConnected && !isPinned && (rec?.consecutiveFailures ?: 0) >= EVICT_CONSECUTIVE_FAILURES
            if (isDead && verifiedBackups.isNotEmpty()) {
                evicted.add(url)
            } else {
                kept.add(url)
            }
        }

        val healthyCount = kept.count { it in connectedNow }
        val desiredTotal = if (healthyCount < minHealthy) maxActive else targetActive
        val promoted = mutableListOf<String>()

        val rankedBackups = verifiedBackups
            .mapNotNull { RelayPool.normalizeRelayUrl(it) }
            .filter { it !in kept }
            .distinct()
            .sortedByDescending { healthMap[it]?.reliabilityScore(nowSec) ?: 0.55 }

        for (candidate in rankedBackups) {
            if (kept.size >= desiredTotal) break
            kept.add(candidate)
            promoted.add(candidate)
        }

        // Never allow the active list to shrink to zero if backups were exhausted.
        if (kept.isEmpty() && activeNorm.isNotEmpty()) {
            kept.addAll(activeNorm.take(minHealthy))
            evicted.clear()
        }

        return FailoverPlan(
            nextActiveRelays = kept.toList(),
            evictedRelays = evicted,
            promotedRelays = promoted
        )
    }

    fun selectProbeCandidates(
        currentActive: Set<String>,
        candidatePool: Collection<String>,
        healthMap: Map<String, RelayHealthRecord>,
        nowSec: Long,
        limit: Int = 12
    ): List<String> {
        val pool = (CURATED_SEED_RELAYS + candidatePool)
            .mapNotNull { sanitizePublicRelayUrl(it) }
            .filter { it !in currentActive }
            .distinct()

        return pool.sortedWith(
            compareBy<String> { url ->
                val rec = healthMap[url]
                when {
                    rec == null -> 1 // Unseen candidate — worth probing
                    rec.consecutiveFailures == 0 && rec.lastSuccessSec > 0L -> 0 // Previously live
                    rec.consecutiveFailures in 1..2 -> 2
                    else -> 3
                }
            }.thenByDescending { url ->
                healthMap[url]?.reliabilityScore(nowSec) ?: 0.55
            }
        ).take(limit)
    }

    fun encodeHealthMap(map: Map<String, RelayHealthRecord>): String {
        val arr = JSONArray()
        map.values
            .sortedByDescending { it.reliabilityScore() }
            .take(MAX_CANDIDATE_POOL)
            .forEach { arr.put(it.toJson()) }
        return arr.toString()
    }

    fun decodeHealthMap(raw: String?): Map<String, RelayHealthRecord> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            buildMap {
                for (i in 0 until arr.length()) {
                    val rec = RelayHealthRecord.fromJson(arr.optJSONObject(i))
                    if (rec != null) put(rec.url, rec)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun encodeCandidateList(urls: Collection<String>): String {
        val arr = JSONArray()
        urls.mapNotNull { sanitizePublicRelayUrl(it) }
            .distinct()
            .take(MAX_CANDIDATE_POOL)
            .forEach { arr.put(it) }
        return arr.toString()
    }

    fun decodeCandidateList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length())
                .mapNotNull { sanitizePublicRelayUrl(arr.optString(it)) }
                .distinct()
        }.getOrDefault(emptyList())
    }

    suspend fun fetchDirectoryRelays(
        httpClient: OkHttpClient,
        endpoints: List<String> = DIRECTORY_ENDPOINTS
    ): List<String> = withContext(Dispatchers.IO) {
        val probeClient = httpClient.newBuilder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
        val discovered = linkedSetOf<String>()
        for (endpoint in endpoints) {
            val fetched = runCatching {
                val req = Request.Builder()
                    .url(endpoint)
                    .header("Accept", "application/json, text/plain;q=0.9")
                    .header("User-Agent", "Mariagram/1.0")
                    .build()
                probeClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val body = resp.body?.string().orEmpty()
                    if (body.length > 2_500_000) parseDirectoryPayload(body.take(2_500_000))
                    else parseDirectoryPayload(body)
                }
            }.getOrDefault(emptyList())
            discovered.addAll(fetched)
            if (discovered.size >= 40) break
        }
        discovered.toList().take(MAX_CANDIDATE_POOL)
    }

    /**
     * Opens a short-lived WebSocket handshake against [url] to measure reachability and RTT latency.
     * Returns latency in ms when reachable, or null on timeout/failure.
     */
    suspend fun probeRelayLatencyMs(
        url: String,
        httpClient: OkHttpClient,
        timeoutMs: Long = 4500L
    ): Long? = withContext(Dispatchers.IO) {
        val norm = sanitizePublicRelayUrl(url) ?: return@withContext null
        val startMs = System.currentTimeMillis()
        withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<Long?> { cont ->
                val req = Request.Builder().url(norm).build()
                val ws = httpClient.newWebSocket(req, object : WebSocketListener() {
                    override fun onOpen(webSocket: WebSocket, response: Response) {
                        val rtt = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                        webSocket.close(1000, "probe")
                        if (cont.isActive) cont.resume(rtt)
                    }

                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                        if (cont.isActive) cont.resume(null)
                    }
                })
                cont.invokeOnCancellation {
                    runCatching { ws.cancel() }
                }
            }
        }
    }

    suspend fun probeCandidatesParallel(
        urls: List<String>,
        httpClient: OkHttpClient,
        timeoutMs: Long = 4500L
    ): Map<String, Long?> = coroutineScope {
        urls.map { url ->
            async(Dispatchers.IO) {
                url to probeRelayLatencyMs(url, httpClient, timeoutMs)
            }
        }.awaitAll().toMap()
    }
}
