package com.example

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSavedStateRegistryOwner
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.MariagramDatabase
import com.example.data.MeshCapsuleEntity
import com.example.mesh.BleMeshTransport
import com.example.mesh.DiscoveredMeshPeer
import com.example.mesh.MeshMicroRelayServer
import com.example.mesh.MeshPeerSyncClient
import com.example.mesh.MeshServerStats
import com.example.mesh.ResilientDns
import com.example.mesh.ResilientHttpFactory
import com.example.mesh.ResilientTransportConfig
import com.example.nostr.Bech32
import com.example.nostr.Nip59
import com.example.nostr.NostrCrypto
import com.example.nostr.NostrEvent
import com.example.nostr.RelayState
import com.example.nostr.RelayStatus
import com.example.ui.screens.RelaysTab
import com.example.ui.theme.MariagramTheme
import com.example.ui.theme.rememberLocalizedContextAndConfig
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetAddress
import java.util.concurrent.ConcurrentHashMap

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MariagramMeshTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun uniformPaddingAndPowGiftWrapHideMetadataAndVerifyBlindly() {
        val aliceSec = Bech32.fromHex(NostrCrypto.generateSecretKeyHex())!!
        val alicePub = Bech32.toHex(NostrCrypto.derivePublicKey(aliceSec)!!)
        val bobSec = Bech32.fromHex(NostrCrypto.generateSecretKeyHex())!!
        val bobPub = Bech32.toHex(NostrCrypto.derivePublicKey(bobSec)!!)
        val charlieSec = Bech32.fromHex(NostrCrypto.generateSecretKeyHex())!!

        val shortRumor = Nip59.makeRumor(
            senderPublicHex = alicePub,
            kind = 14,
            tags = listOf(listOf("p", bobPub)),
            content = "ok"
        )
        val mediumRumor = Nip59.makeRumor(
            senderPublicHex = alicePub,
            kind = 14,
            tags = listOf(listOf("p", bobPub)),
            content = "meet at the north gate at 18:30 sharp with backup battery"
        )

        val paddedShort = Nip59.padRumorToBucket(shortRumor)
        val paddedMedium = Nip59.padRumorToBucket(mediumRumor)
        val shortLen = paddedShort.toJsonString(includeSignature = false).toByteArray().size
        val medLen = paddedMedium.toJsonString(includeSignature = false).toByteArray().size
        assertTrue("Expected padded rumors in same uniform bucket: $shortLen vs $medLen", kotlin.math.abs(shortLen - medLen) <= 16)

        val wrap = Nip59.wrap(
            senderSecret = aliceSec,
            rumor = shortRumor,
            recipientPublicHex = bobPub,
            padToUniformBucket = true,
            powBits = 4
        )
        assertNotNull(wrap)
        assertTrue(wrap!!.verify())
        assertTrue("Expected >= 4 PoW bits", wrap.leadingZeroBits() >= 4)
        assertFalse("GiftWrap pubkey must be ephemeral, not sender Alice", wrap.pubkey == alicePub)

        val mediumWrap = Nip59.wrap(
            senderSecret = aliceSec,
            rumor = mediumRumor,
            recipientPublicHex = bobPub,
            padToUniformBucket = true,
            powBits = 4
        )
        assertNotNull(mediumWrap)
        assertFalse(
            "GiftWrap wire JSON must not expose plaintext",
            mediumWrap!!.toJsonString().contains("north gate") || mediumWrap.content.contains("north gate")
        )

        // Blind relay / third party (Charlie) cannot decrypt
        assertNull(Nip59.unwrap(charlieSec, wrap))

        // Recipient Bob unwraps exact rumor with canonical unpadded ID
        val unwrapped = Nip59.unwrap(bobSec, wrap)
        assertNotNull(unwrapped)
        assertEquals("ok", unwrapped!!.content)
        assertEquals(alicePub, unwrapped.pubkey)
        assertEquals("Unwrapped ID must match unpadded rumor ID", shortRumor.id, unwrapped.id)
        assertFalse("Pad tag must be stripped on unwrap", unwrapped.tags.any { it.firstOrNull() == "pad" })
    }

    @Test
    fun microRelayServerAndPeerSyncReconcileCapsulesOverRealLoopbackWebSocket() = runBlocking {
        val aliceSec = Bech32.fromHex(NostrCrypto.generateSecretKeyHex())!!
        val alicePub = Bech32.toHex(NostrCrypto.derivePublicKey(aliceSec)!!)
        val bobSec = Bech32.fromHex(NostrCrypto.generateSecretKeyHex())!!
        val bobPub = Bech32.toHex(NostrCrypto.derivePublicKey(bobSec)!!)

        val wrap1 = Nip59.wrap(
            senderSecret = aliceSec,
            rumor = Nip59.makeRumor(alicePub, 14, listOf(listOf("p", bobPub)), "courier packet one"),
            recipientPublicHex = bobPub,
            padToUniformBucket = true,
            powBits = 4
        )!!
        val wrap2 = Nip59.wrap(
            senderSecret = aliceSec,
            rumor = Nip59.makeRumor(alicePub, 14, listOf(listOf("p", bobPub)), "courier packet two"),
            recipientPublicHex = bobPub,
            padToUniformBucket = true,
            powBits = 4
        )!!

        val now = NostrEvent.unixNow()
        val storeA = ConcurrentHashMap<String, MeshCapsuleEntity>()
        val storeB = ConcurrentHashMap<String, MeshCapsuleEntity>()

        // Node A already holds wrap1 and wrap2; Node B already holds wrap1 (so sync must fetch ONLY wrap2)
        storeA[wrap1.id] = MeshCapsuleEntity(wrap1.id, wrap1.kind, bobPub, wrap1.toJsonString(), 0, 8, wrap1.leadingZeroBits(), now, now + 3600, false)
        storeA[wrap2.id] = MeshCapsuleEntity(wrap2.id, wrap2.kind, bobPub, wrap2.toJsonString(), 0, 8, wrap2.leadingZeroBits(), now, now + 3600, false)
        storeB[wrap1.id] = MeshCapsuleEntity(wrap1.id, wrap1.kind, bobPub, wrap1.toJsonString(), 1, 8, wrap1.leadingZeroBits(), now, now + 3600, false)

        val serverA = MeshMicroRelayServer(
            loadActiveIds = { storeA.keys.toList() },
            loadSyncCapsules = { limit -> storeA.values.take(limit) },
            loadCapsulesByIds = { ids -> ids.mapNotNull { storeA[it] } },
            onBlindEventReceived = { _, _ -> false },
            isBridgeModeEnabled = { true }
        )

        val portA = serverA.start(preferredPort = 0)
        try {
            assertTrue(portA > 0)

            val startMs = System.currentTimeMillis()
            val receivedByB = mutableListOf<Pair<NostrEvent, Int>>()
            val count = MeshPeerSyncClient.syncWithPeer(
                peerWsUrl = "ws://127.0.0.1:$portA",
                localCapsules = storeB.values.toList(),
                localActiveIds = storeB.keys.toList(),
                onEventFromPeer = { ev, hop ->
                    if (!storeB.containsKey(ev.id) && ev.verify()) {
                        storeB[ev.id] = MeshCapsuleEntity(
                            eventId = ev.id,
                            kind = ev.kind,
                            recipientPubkey = bobPub,
                            eventJson = ev.toJsonString(),
                            hopCount = hop + 1,
                            maxHops = 8,
                            powBits = ev.leadingZeroBits(),
                            receivedAtSec = now,
                            expiresAtSec = now + 3600,
                            forwardedUpstream = false
                        )
                        receivedByB.add(ev to hop)
                        true
                    } else {
                        false
                    }
                }
            )

            val elapsedMs = System.currentTimeMillis() - startMs
            assertTrue("Sync with empty MESH_WANT must finish fast instead of timing out (took ${elapsedMs}ms)", elapsedMs < 4_000L)
            assertEquals("Set reconciliation must only pull missing capsule wrap2", 1, count)
            assertEquals(1, receivedByB.size)
            assertEquals(wrap2.id, receivedByB.first().first.id)
            assertEquals(1, storeB[wrap2.id]?.hopCount)

            val bobPlaintext = Nip59.unwrap(bobSec, receivedByB.first().first)
            assertEquals("courier packet two", bobPlaintext?.content)
        } finally {
            serverA.stop()
        }
    }

    @Test
    fun databaseAntiSybilPowEvictionAndUpstreamBridgeQueue() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            MariagramDatabase::class.java
        ).allowMainThreadQueries().build()
        try {
            val dao = db.meshCapsuleDao()
            val now = NostrEvent.unixNow()

            // Insert 3 high-PoW legitimate capsules and 4 zero-PoW flood capsules
            repeat(3) { idx ->
                dao.insertIgnore(
                    MeshCapsuleEntity(
                        eventId = "legit_$idx",
                        kind = 1059,
                        recipientPubkey = "b".repeat(64),
                        eventJson = "{}",
                        hopCount = 1,
                        maxHops = 8,
                        powBits = 8,
                        receivedAtSec = now - 50,
                        expiresAtSec = now + 3600,
                        forwardedUpstream = false
                    )
                )
            }
            repeat(4) { idx ->
                dao.insertIgnore(
                    MeshCapsuleEntity(
                        eventId = "spam_$idx",
                        kind = 1059,
                        recipientPubkey = "c".repeat(64),
                        eventJson = "{}",
                        hopCount = 6,
                        maxHops = 8,
                        powBits = 0,
                        receivedAtSec = now - 10,
                        expiresAtSec = now + 3600,
                        forwardedUpstream = false
                    )
                )
            }

            // Trim capacity to 4: all 3 high-PoW legit capsules MUST survive ahead of low-PoW flood
            dao.trimToCapacity(4)
            val remainingIds = dao.getActiveIds(now).toSet()
            assertEquals(4, remainingIds.size)
            assertTrue(remainingIds.contains("legit_0"))
            assertTrue(remainingIds.contains("legit_1"))
            assertTrue(remainingIds.contains("legit_2"))

            // Upstream cover bridge queue marks forwarded capsules done
            val pendingBefore = dao.getPendingUpstream(10, now)
            assertEquals(4, pendingBefore.size)
            assertEquals(0, dao.getOwnPendingUpstream(10, now).size)
            dao.insertIgnore(
                MeshCapsuleEntity(
                    eventId = "own_0",
                    kind = 1059,
                    recipientPubkey = "d".repeat(64),
                    eventJson = "{}",
                    hopCount = 0,
                    maxHops = 8,
                    powBits = 4,
                    receivedAtSec = now,
                    expiresAtSec = now + 3600,
                    forwardedUpstream = false
                )
            )
            assertEquals(listOf("own_0"), dao.getOwnPendingUpstream(10, now).map { it.eventId })
            dao.markForwardedUpstream("legit_0")
            val pendingAfter = dao.getPendingUpstream(10, now)
            assertEquals(4, pendingAfter.size)
            assertFalse(pendingAfter.any { it.eventId == "legit_0" })
        } finally {
            db.close()
        }
    }

    @Test
    fun bleBatchTransportRejectsForgedEventsAndAcceptsValidBlindCapsules() = runBlocking {
        val aliceSec = Bech32.fromHex(NostrCrypto.generateSecretKeyHex())!!
        val alicePub = Bech32.toHex(NostrCrypto.derivePublicKey(aliceSec)!!)
        val bobSec = Bech32.fromHex(NostrCrypto.generateSecretKeyHex())!!
        val bobPub = Bech32.toHex(NostrCrypto.derivePublicKey(bobSec)!!)

        val validWrap = Nip59.wrap(
            senderSecret = aliceSec,
            rumor = Nip59.makeRumor(alicePub, 14, listOf(listOf("p", bobPub)), "ble proximity hi"),
            recipientPublicHex = bobPub,
            padToUniformBucket = true,
            powBits = 2
        )!!
        val tamperedWrap = validWrap.copy(content = validWrap.content + "tamper")

        val now = NostrEvent.unixNow()
        val payload = BleMeshTransport.buildBatchPayload(
            listOf(
                MeshCapsuleEntity(validWrap.id, 1059, bobPub, validWrap.toJsonString(), 0, 8, 2, now, now + 3600, false),
                MeshCapsuleEntity(tamperedWrap.id, 1059, bobPub, tamperedWrap.toJsonString(), 0, 8, 0, now, now + 3600, false)
            )
        )

        val accepted = mutableListOf<NostrEvent>()
        val imported = BleMeshTransport.ingestBatchPayload(payload) { ev, _ ->
            accepted.add(ev)
            true
        }
        assertEquals(1, imported)
        assertEquals(validWrap.id, accepted.single().id)
        assertEquals("ble proximity hi", Nip59.unwrap(bobSec, accepted.single())?.content)
    }

    @Test
    fun resilientDnsDetectsSinkholesParsesDohAndConfiguresProxyClient() {
        assertTrue(ResilientDns.isSinkholeOrPrivate(InetAddress.getByName("10.10.34.34")))
        assertTrue(ResilientDns.isSinkholeOrPrivate(InetAddress.getByName("192.168.1.1")))
        assertTrue(ResilientDns.isSinkholeOrPrivate(InetAddress.getByName("100.64.0.1")))
        assertTrue(ResilientDns.isSinkholeOrPrivate(InetAddress.getByName("127.0.0.1")))
        assertFalse(ResilientDns.isSinkholeOrPrivate(InetAddress.getByName("104.18.22.10")))

        val dohJson = """
            {
              "Status": 0,
              "Answer": [
                {"name": "relay.damus.io.", "type": 1, "TTL": 60, "data": "10.10.34.34"},
                {"name": "relay.damus.io.", "type": 1, "TTL": 60, "data": "142.250.72.46"}
              ]
            }
        """.trimIndent()
        val parsed = ResilientDns.parseDohJson(dohJson)
        assertEquals(listOf(InetAddress.getByName("142.250.72.46")), parsed)

        val proxyClient = ResilientHttpFactory.buildClient(
            ResilientTransportConfig(
                dohEnabled = true,
                proxyEnabled = true,
                proxyType = "SOCKS",
                proxyHost = "127.0.0.1",
                proxyPort = 9050,
                coverPaddingEnabled = true
            )
        )
        assertNotNull(proxyClient.proxy)

        assertTrue(com.example.nostr.RelayPool.isLocalLanWsUrl("ws://192.168.43.1:18080"))
        assertTrue(com.example.nostr.RelayPool.isLocalLanWsUrl("ws://10.0.0.5:18080"))
        assertTrue(com.example.nostr.RelayPool.isLocalLanWsUrl("ws://172.16.12.4:18080"))
        assertTrue(com.example.nostr.RelayPool.isLocalLanWsUrl("ws://172.31.255.1:18080"))
        assertTrue(com.example.nostr.RelayPool.isLocalLanWsUrl("ws://127.0.0.1:18080"))
        assertFalse(com.example.nostr.RelayPool.isLocalLanWsUrl("ws://172.64.155.10:80"))
        assertFalse(com.example.nostr.RelayPool.isLocalLanWsUrl("wss://192.168.1.1:8080"))
        assertFalse(com.example.nostr.RelayPool.isLocalLanWsUrl("wss://relay.damus.io"))
    }

    @Test
    fun relaysTabMeshBridgeAndResilientTransportControlsComposeAndTriggerCallbacks() {
        val activity = composeRule.activity
        var syncTriggered = false
        var addedPeer = ""
        var savedConfig: ResilientTransportConfig? = null

        composeRule.setContent {
            val (locCtx, locCfg, layoutDir) = rememberLocalizedContextAndConfig("en")
            CompositionLocalProvider(
                LocalContext provides locCtx,
                LocalConfiguration provides locCfg,
                LocalLayoutDirection provides layoutDir,
                LocalLifecycleOwner provides activity,
                LocalSavedStateRegistryOwner provides activity,
                LocalActivityResultRegistryOwner provides activity,
                LocalOnBackPressedDispatcherOwner provides activity
            ) {
                MariagramTheme(darkTheme = true) {
                    RelaysTab(
                        relayStatuses = listOf(RelayStatus("wss://nos.lol", RelayState.CONNECTED)),
                        relays = listOf("wss://nos.lol"),
                        blossomServer = "https://nostr.download",
                        groupRelay = "wss://groups.0xchat.com",
                        onAddRelay = {},
                        onRemoveRelay = {},
                        onUpdateBlossomServer = {},
                        onUpdateGroupRelay = {},
                        meshRelayEnabled = true,
                        coverBridgeEnabled = true,
                        bleMeshEnabled = false,
                        transportConfig = ResilientTransportConfig(),
                        meshServerStats = MeshServerStats(
                            running = true,
                            port = 18080,
                            localUrls = listOf("ws://192.168.43.1:18080"),
                            connectedClients = 2,
                            relayedEvents = 14
                        ),
                        discoveredMeshPeers = listOf(
                            DiscoveredMeshPeer(
                                peerId = "peer1",
                                wsUrl = "ws://192.168.43.22:18080",
                                isBridge = true,
                                transport = "LAN_UDP",
                                capsuleCount = 5
                            )
                        ),
                        bleMeshStatus = "Off",
                        bleSyncCount = 0,
                        meshCapsuleCount = 12,
                        pendingUpstreamCapsuleCount = 2,
                        onSaveTransportConfig = { savedConfig = it },
                        onAddManualMeshPeer = { addedPeer = it },
                        onSyncMeshNow = { syncTriggered = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("relays_tab_list")
            .performScrollToNode(hasTestTag("mesh_sync_now_button"))
        composeRule.onNodeWithTag("mesh_sync_now_button")
            .assertIsDisplayed()
            .performClick()
        assertTrue(syncTriggered)

        composeRule.onNodeWithTag("relays_tab_list")
            .performScrollToNode(hasTestTag("mesh_add_peer_input"))
        composeRule.onNodeWithTag("mesh_add_peer_input")
            .performTextInput("192.168.43.99:18080")
        assertEquals("", addedPeer) // submitted only on Add button click; confirm input works cleanly

        composeRule.onNodeWithTag("relays_tab_list")
            .performScrollToNode(hasTestTag("transport_save_button"))
        composeRule.onNodeWithTag("transport_save_button")
            .assertIsDisplayed()
            .performClick()
        val finalConfig = savedConfig
        assertNotNull(finalConfig)
        assertTrue(finalConfig!!.dohEnabled)
        assertTrue(finalConfig.coverPaddingEnabled)
    }
}
