package com.example.mesh

import com.example.data.MeshCapsuleEntity
import com.example.nostr.NostrEvent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class ResilientTransportConfig(
    val dohEnabled: Boolean = true,
    val proxyEnabled: Boolean = false,
    val proxyType: String = "SOCKS", // SOCKS or HTTP
    val proxyHost: String = "127.0.0.1",
    val proxyPort: Int = 9050,
    val coverPaddingEnabled: Boolean = true
)

/**
 * Fault-tolerant DNS resolver with DNS-over-HTTPS (DoH) fallback.
 * Detects local DNS sinkholes (private/loopback answers on public relay domains)
 * while leaving LAN/Hotspot IP literals untouched for local peer micro-relays.
 */
class ResilientDns(
    private val enableDoh: () -> Boolean,
    private val bootstrapClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .build()
) : Dns {

    private data class CacheEntry(val addresses: List<InetAddress>, val expiresAtMs: Long)
    private val cache = ConcurrentHashMap<String, CacheEntry>()
    @Volatile
    private var dohCooldownUntilMs: Long = 0L

    override fun lookup(hostname: String): List<InetAddress> {
        val clean = hostname.trim().lowercase()
        if (isIpLiteral(clean) || clean == "localhost" || clean.endsWith(".local") || clean.endsWith(".onion")) {
            return Dns.SYSTEM.lookup(hostname)
        }

        val systemResult = runCatching { Dns.SYSTEM.lookup(hostname) }.getOrNull()

        if (!enableDoh()) {
            if (systemResult != null && systemResult.isNotEmpty()) return systemResult
            throw UnknownHostException("Unable to resolve $hostname")
        }

        if (systemResult != null && systemResult.isNotEmpty() && systemResult.none { isSinkholeOrPrivate(it) }) {
            return systemResult
        }

        // System DNS failed or returned a private sinkhole IP for a public hostname -> query DoH endpoints
        val cached = cache[clean]
        if (cached != null && System.currentTimeMillis() < cached.expiresAtMs) {
            return cached.addresses
        }

        val nowMs = System.currentTimeMillis()
        if (nowMs >= dohCooldownUntilMs) {
            val dohAddresses = queryDohProviders(clean)
            if (dohAddresses.isNotEmpty()) {
                dohCooldownUntilMs = 0L
                cache[clean] = CacheEntry(dohAddresses, nowMs + 300_000L)
                return dohAddresses
            }
            // Circuit breaker: avoid repeatedly stalling threads when DoH endpoints are unreachable
            dohCooldownUntilMs = nowMs + 60_000L
        }

        if (systemResult != null && systemResult.isNotEmpty()) {
            return systemResult
        }
        throw UnknownHostException("DoH and system DNS failed for $hostname")
    }

    private fun queryDohProviders(hostname: String): List<InetAddress> {
        val endpoints = listOf(
            "https://1.1.1.1/dns-query?name=$hostname&type=A",
            "https://8.8.8.8/resolve?name=$hostname&type=A",
            "https://9.9.9.9:5053/dns-query?name=$hostname&type=A"
        )
        for (url in endpoints) {
            val found = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("Accept", "application/dns-json")
                    .get()
                    .build()
                bootstrapClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList<InetAddress>()
                    val body = resp.body?.string() ?: return@use emptyList<InetAddress>()
                    parseDohJson(body)
                }
            }.getOrDefault(emptyList())
            if (found.isNotEmpty()) return found
        }
        return emptyList()
    }

    companion object {
        fun parseDohJson(jsonStr: String): List<InetAddress> {
            val out = mutableListOf<InetAddress>()
            val obj = JSONObject(jsonStr)
            val answers = obj.optJSONArray("Answer") ?: return out
            for (i in 0 until answers.length()) {
                val ans = answers.optJSONObject(i) ?: continue
                if (ans.optInt("type", 1) != 1) continue
                val ip = ans.optString("data", "").trim()
                if (ip.isNotEmpty() && isIpLiteral(ip)) {
                    runCatching { InetAddress.getByName(ip) }.getOrNull()?.let { addr ->
                        if (!isSinkholeOrPrivate(addr)) out.add(addr)
                    }
                }
            }
            return out
        }

        fun isIpLiteral(host: String): Boolean {
            val parts = host.split('.')
            if (parts.size == 4 && parts.all { p -> p.isNotEmpty() && p.length <= 3 && p.all { it in '0'..'9' } && p.toInt() in 0..255 }) {
                return true
            }
            return host.contains(":")
        }

        fun isSinkholeOrPrivate(addr: InetAddress): Boolean {
            if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress || addr.isSiteLocalAddress) {
                return true
            }
            if (addr is Inet4Address) {
                val b = addr.address
                val b0 = b[0].toInt() and 0xFF
                val b1 = b[1].toInt() and 0xFF
                if (b0 == 10) return true
                if (b0 == 100 && b1 in 64..127) return true // CGNAT sinkhole range
                if (b0 == 192 && b1 == 0 && (b[2].toInt() and 0xFF) == 2) return true
            }
            return false
        }
    }
}

object ResilientHttpFactory {
    fun buildClient(config: ResilientTransportConfig): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.SECONDS)
            .pingInterval(25, TimeUnit.SECONDS)

        if (config.dohEnabled && !config.proxyEnabled) {
            builder.dns(ResilientDns(enableDoh = { true }))
        }

        if (config.proxyEnabled && config.proxyHost.isNotBlank() && config.proxyPort in 1..65535) {
            val type = if (config.proxyType.equals("HTTP", ignoreCase = true)) {
                Proxy.Type.HTTP
            } else {
                Proxy.Type.SOCKS
            }
            builder.proxy(Proxy(type, InetSocketAddress(config.proxyHost.trim(), config.proxyPort)))
        }
        return builder.build()
    }
}

/**
 * Performs 1-round-trip MESH_INV set-reconciliation sync against a discovered peer micro-relay
 * directly over plain LAN/Hotspot WebSocket (bypassing any external proxy).
 */
object MeshPeerSyncClient {
    private val lanClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .build()

    suspend fun syncWithPeer(
        peerWsUrl: String,
        localCapsules: List<MeshCapsuleEntity>,
        localActiveIds: List<String>,
        onEventFromPeer: suspend (NostrEvent, Int) -> Boolean
    ): Int {
        val req = try {
            Request.Builder().url(peerWsUrl).build()
        } catch (_: Exception) {
            return 0
        }

        val done = CompletableDeferred<Int>()
        val receivedCount = java.util.concurrent.atomic.AtomicInteger(0)
        val pendingJobs = java.util.concurrent.ConcurrentLinkedQueue<Job>()
        val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val byId = localCapsules.associateBy { it.eventId }

        val ws = lanClient.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val idsArr = JSONArray(localActiveIds.take(400))
                webSocket.send("[\"MESH_INV\",$idsArr]")
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val arr = JSONArray(text)
                    when (arr.optString(0)) {
                        "MESH_EVENT" -> {
                            val evObj = arr.optJSONObject(1) ?: return
                            val event = NostrEvent.fromJson(evObj) ?: return
                            val hop = arr.optInt(2, 0)
                            val job = syncScope.launch {
                                if (event.verify() && onEventFromPeer(event, hop)) {
                                    receivedCount.incrementAndGet()
                                }
                            }
                            pendingJobs.add(job)
                        }
                        "MESH_WANT" -> {
                            val wantArr = arr.optJSONArray(1)
                            if (wantArr != null) {
                                for (i in 0 until wantArr.length()) {
                                    val id = wantArr.optString(i)
                                    val cap = byId[id] ?: continue
                                    if (cap.hopCount < cap.maxHops) {
                                        webSocket.send("[\"MESH_EVENT\",${cap.eventJson},${cap.hopCount}]")
                                    }
                                }
                            }
                            webSocket.close(1000, "synced")
                            if (!done.isCompleted) done.complete(receivedCount.get())
                        }
                    }
                } catch (_: Exception) {
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (!done.isCompleted) done.complete(receivedCount.get())
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (!done.isCompleted) done.complete(receivedCount.get())
            }
        })

        withTimeoutOrNull(6_000L) { done.await() }
        runCatching { ws.close(1000, "done") }
        withTimeoutOrNull(3_000L) {
            while (true) {
                val job = pendingJobs.poll() ?: break
                job.join()
            }
        }
        syncScope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        return receivedCount.get()
    }
}
