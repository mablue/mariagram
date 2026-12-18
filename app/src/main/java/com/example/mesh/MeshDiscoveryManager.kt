package com.example.mesh

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class DiscoveredMeshPeer(
    val peerId: String,
    val wsUrl: String,
    val isBridge: Boolean,
    val transport: String, // LAN_UDP, MDNS, BLE, MANUAL
    val capsuleCount: Int = 0,
    val lastSeenMs: Long = System.currentTimeMillis()
)

/**
 * Dynamic-IP Local & Hotspot Peer Discovery Engine.
 * Combines Android NsdManager (mDNS) and UDP Multicast/Broadcast beacons so nearby devices on any
 * Wi-Fi, campus/office LAN, or Mobile Hotspot discover each other's rotating local IPs with zero DNS or servers.
 */
class MeshDiscoveryManager(context: Context) {

    private val appContext = context.applicationContext
    private val nodeId = UUID.randomUUID().toString().replace("-", "").take(12)

    private val peerMap = ConcurrentHashMap<String, DiscoveredMeshPeer>()
    private val _peers = MutableStateFlow<List<DiscoveredMeshPeer>>(emptyList())
    val peers: StateFlow<List<DiscoveredMeshPeer>> = _peers.asStateFlow()

    private var scope: CoroutineScope? = null
    private var beaconJob: Job? = null
    private var listenJob: Job? = null
    private var nsdManager: NsdManager? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var udpSocket: MulticastSocket? = null

    fun start(
        localPort: Int,
        isBridgeProvider: () -> Boolean,
        capsuleCountProvider: () -> Int,
        onPeerDiscovered: (DiscoveredMeshPeer) -> Unit
    ) {
        stop()
        if (localPort <= 0) return

        val mgrScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = mgrScope

        runCatching {
            val wifi = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            multicastLock = wifi?.createMulticastLock("mariagram_mesh_lock")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }

        startNsd(localPort, isBridgeProvider(), onPeerDiscovered)
        startUdpBeacon(mgrScope, localPort, isBridgeProvider, capsuleCountProvider, onPeerDiscovered)
    }

    fun addManualPeer(rawUrl: String, isBridge: Boolean = true): DiscoveredMeshPeer? {
        val trimmed = rawUrl.trim().removeSuffix("/")
        if (trimmed.isBlank()) return null
        val normalized = if (trimmed.startsWith("ws://") || trimmed.startsWith("wss://")) {
            trimmed
        } else {
            "ws://$trimmed"
        }
        val peer = DiscoveredMeshPeer(
            peerId = "manual_${normalized.hashCode()}",
            wsUrl = normalized,
            isBridge = isBridge,
            transport = "MANUAL"
        )
        peerMap[peer.wsUrl] = peer
        emitPeers()
        return peer
    }

    fun stop() {
        beaconJob?.cancel()
        beaconJob = null
        listenJob?.cancel()
        listenJob = null
        runCatching { udpSocket?.close() }
        udpSocket = null

        val mgr = nsdManager
        registrationListener?.let { listener ->
            runCatching { mgr?.unregisterService(listener) }
        }
        discoveryListener?.let { listener ->
            runCatching { mgr?.stopServiceDiscovery(listener) }
        }
        registrationListener = null
        discoveryListener = null
        nsdManager = null

        runCatching {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        }
        multicastLock = null
        scope?.cancel()
        scope = null
        if (peerMap.entries.removeIf { it.value.transport != "MANUAL" }) {
            emitPeers()
        }
    }

    private fun startNsd(
        localPort: Int,
        isBridge: Boolean,
        onPeerDiscovered: (DiscoveredMeshPeer) -> Unit
    ) {
        runCatching {
            val mgr = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = mgr

            val serviceInfo = NsdServiceInfo().apply {
                serviceName = "mg-$nodeId"
                serviceType = NSD_SERVICE_TYPE
                port = localPort
                runCatching {
                    setAttribute("id", nodeId)
                    setAttribute("br", if (isBridge) "1" else "0")
                }
            }
            val reg = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(info: NsdServiceInfo) {}
                override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
                override fun onServiceUnregistered(info: NsdServiceInfo) {}
                override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
            }
            registrationListener = reg
            mgr.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, reg)

            val disc = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(serviceType: String) {}
                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    if (serviceInfo.serviceName.contains(nodeId)) return
                    runCatching {
                        @Suppress("DEPRECATION")
                        mgr.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                            override fun onServiceResolved(resolved: NsdServiceInfo) {
                                @Suppress("DEPRECATION")
                                val host = resolved.host?.hostAddress ?: return
                                if (host.startsWith("127.")) return
                                val peer = DiscoveredMeshPeer(
                                    peerId = resolved.serviceName,
                                    wsUrl = "ws://$host:${resolved.port}",
                                    isBridge = runCatching {
                                        resolved.attributes["br"]?.decodeToString() == "1"
                                    }.getOrDefault(false),
                                    transport = "MDNS"
                                )
                                recordPeer(peer, onPeerDiscovered)
                            }
                        })
                    }
                }
                override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            discoveryListener = disc
            mgr.discoverServices(NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, disc)
        }
    }

    private fun startUdpBeacon(
        mgrScope: CoroutineScope,
        localPort: Int,
        isBridgeProvider: () -> Boolean,
        capsuleCountProvider: () -> Int,
        onPeerDiscovered: (DiscoveredMeshPeer) -> Unit
    ) {
        listenJob = mgrScope.launch {
            runCatching {
                val sock = MulticastSocket(null).apply {
                    reuseAddress = true
                    bind(InetSocketAddress(BEACON_PORT))
                    soTimeout = 3000
                }
                runCatching {
                    sock.joinGroup(InetAddress.getByName(MULTICAST_GROUP))
                }
                udpSocket = sock
                val buf = ByteArray(1024)
                while (isActive) {
                    try {
                        val packet = DatagramPacket(buf, buf.size)
                        sock.receive(packet)
                        val senderIp = packet.address?.hostAddress ?: continue
                        if (senderIp.startsWith("127.")) continue
                        val payload = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        val json = JSONObject(payload)
                        val remoteId = json.optString("id", "")
                        if (remoteId.isBlank() || remoteId == nodeId) continue
                        val remotePort = json.optInt("port", 0)
                        if (remotePort !in 1..65535) continue
                        val peer = DiscoveredMeshPeer(
                            peerId = remoteId,
                            wsUrl = "ws://$senderIp:$remotePort",
                            isBridge = json.optBoolean("br", false),
                            transport = "LAN_UDP",
                            capsuleCount = json.optInt("caps", 0)
                        )
                        recordPeer(peer, onPeerDiscovered)
                    } catch (_: Exception) {
                    }
                }
            }
        }

        beaconJob = mgrScope.launch {
            val senderSock = runCatching { DatagramSocket().apply { broadcast = true } }.getOrNull() ?: return@launch
            try {
                while (isActive) {
                    val payload = JSONObject()
                        .put("id", nodeId)
                        .put("port", localPort)
                        .put("br", isBridgeProvider())
                        .put("caps", capsuleCountProvider())
                        .toString()
                        .toByteArray(Charsets.UTF_8)
                    runCatching {
                        val mcast = InetAddress.getByName(MULTICAST_GROUP)
                        senderSock.send(DatagramPacket(payload, payload.size, mcast, BEACON_PORT))
                    }
                    runCatching {
                        val bcast = InetAddress.getByName("255.255.255.255")
                        senderSock.send(DatagramPacket(payload, payload.size, bcast, BEACON_PORT))
                    }
                    pruneStalePeers()
                    delay(10_000L)
                }
            } finally {
                runCatching { senderSock.close() }
            }
        }
    }

    private fun recordPeer(peer: DiscoveredMeshPeer, onPeerDiscovered: (DiscoveredMeshPeer) -> Unit) {
        val isNew = !peerMap.containsKey(peer.wsUrl)
        peerMap[peer.wsUrl] = peer.copy(lastSeenMs = System.currentTimeMillis())
        emitPeers()
        if (isNew) {
            onPeerDiscovered(peer)
        }
    }

    private fun pruneStalePeers() {
        val cutoff = System.currentTimeMillis() - 95_000L
        val removed = peerMap.entries.removeIf { it.value.transport != "MANUAL" && it.value.lastSeenMs < cutoff }
        if (removed) emitPeers()
    }

    private fun emitPeers() {
        _peers.value = peerMap.values
            .sortedWith(compareByDescending<DiscoveredMeshPeer> { it.isBridge }.thenByDescending { it.lastSeenMs })
    }

    companion object {
        private const val NSD_SERVICE_TYPE = "_mariagram._tcp."
        private const val MULTICAST_GROUP = "239.255.77.77"
        private const val BEACON_PORT = 18081
    }
}
