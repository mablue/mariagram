package com.example.nostr

import java.security.MessageDigest

enum class EnvelopeVerification {
    VERIFIED,
    INVALID,
    ABSENT
}

/**
 * Cryptographic domain-separation and client envelope authentication for Mariagram.
 *
 * - For public events (profiles, public groups/channels directory, stories, map pins, safety events),
 *   attaches a domain-separated SHA-256 commitment (`mg_v`, `mg_proof`) inside the Schnorr-signed tags.
 *   This separates Mariagram-native records from arbitrary public Nostr traffic so unverified events
 *   are ignored before entering local storage.
 * - For private NIP-59/NIP-17 direct messages (kinds 14/15), attaches a pairwise HMAC-SHA256 tag
 *   (`mg_v`, `mg_auth`) derived from the NIP-44 ECDH conversation key between sender and recipient,
 *   requiring no hardcoded secret in the app binary.
 */
object MariagramEnvelope {
    const val VERSION = "2"
    const val TAG_VERSION = "mg_v"
    const val TAG_PUBLIC_PROOF = "mg_proof"
    const val TAG_DM_AUTH = "mg_auth"

    private const val PUBLIC_DOMAIN = "mariagram:envelope:v2"
    private const val DM_DOMAIN = "mariagram:dm-auth:v2"

    fun computePublicProof(
        pubkey: String,
        kind: Int,
        createdAt: Long,
        scopeKey: String,
        content: String
    ): String {
        val material = "$PUBLIC_DOMAIN|$pubkey|$kind|$createdAt|$scopeKey|$content"
        return Bech32.toHex(NostrCrypto.sha256(material)).take(32)
    }

    fun attachPublicProof(
        tags: List<List<String>>,
        pubkey: String,
        kind: Int,
        createdAt: Long,
        scopeKey: String,
        content: String
    ): List<List<String>> {
        val cleaned = tags.filterNot { it.isNotEmpty() && (it[0] == TAG_VERSION || it[0] == TAG_PUBLIC_PROOF) }
        val proof = computePublicProof(pubkey, kind, createdAt, scopeKey, content)
        return cleaned + listOf(
            listOf(TAG_VERSION, VERSION),
            listOf(TAG_PUBLIC_PROOF, proof)
        )
    }

    fun verifyPublicProof(event: NostrEvent, scopeKey: String = ""): EnvelopeVerification {
        val version = event.firstTag(TAG_VERSION)
        val proof = event.firstTag(TAG_PUBLIC_PROOF)
        if (version == null && proof == null) return EnvelopeVerification.ABSENT
        if (version != VERSION || proof.isNullOrBlank() || proof.length != 32) {
            return EnvelopeVerification.INVALID
        }
        val candidates = buildList {
            if (scopeKey.isNotBlank()) add(scopeKey)
            event.firstTag("d")?.takeIf { it.isNotBlank() }?.let { add(it) }
            event.firstTag("h")?.takeIf { it.isNotBlank() }?.let { add(it) }
            event.firstTag("g")?.takeIf { it.isNotBlank() }?.let { add(it) }
            event.firstTag("username")?.takeIf { it.isNotBlank() }?.let { add(it) }
            add("")
        }.distinct()
        val proofBytes = proof.lowercase().toByteArray(Charsets.UTF_8)
        for (candidate in candidates) {
            val expected = computePublicProof(event.pubkey, event.kind, event.createdAt, candidate, event.content)
                .lowercase()
                .toByteArray(Charsets.UTF_8)
            if (MessageDigest.isEqual(proofBytes, expected)) {
                return EnvelopeVerification.VERIFIED
            }
        }
        return EnvelopeVerification.INVALID
    }

    private fun deriveDmAuthKey(secret: ByteArray, peerPublicHex: String): ByteArray? {
        val peerBytes = Bech32.fromHex(peerPublicHex) ?: return null
        if (peerBytes.size != 32) return null
        val convKey = Nip44.conversationKey(secret, peerBytes) ?: return null
        return try {
            val domainBytes = "$DM_DOMAIN|".toByteArray(Charsets.UTF_8)
            val combined = ByteArray(domainBytes.size + convKey.size)
            System.arraycopy(domainBytes, 0, combined, 0, domainBytes.size)
            System.arraycopy(convKey, 0, combined, domainBytes.size, convKey.size)
            NostrCrypto.sha256(combined).also { combined.fill(0) }
        } finally {
            convKey.fill(0)
        }
    }

    fun computeDmAuthTag(
        secret: ByteArray,
        peerPublicHex: String,
        kind: Int,
        createdAt: Long,
        content: String
    ): String? {
        val authKey = deriveDmAuthKey(secret, peerPublicHex) ?: return null
        return try {
            val payload = "$DM_DOMAIN|$kind|$createdAt|$content".toByteArray(Charsets.UTF_8)
            Bech32.toHex(NostrCrypto.hmacSha256(authKey, payload)).take(32)
        } finally {
            authKey.fill(0)
        }
    }

    fun attachDmAuth(
        tags: List<List<String>>,
        senderSecret: ByteArray,
        recipientPublicHex: String,
        kind: Int,
        createdAt: Long,
        content: String
    ): List<List<String>> {
        val cleaned = tags.filterNot { it.isNotEmpty() && (it[0] == TAG_VERSION || it[0] == TAG_DM_AUTH) }
        val mac = computeDmAuthTag(senderSecret, recipientPublicHex, kind, createdAt, content)
            ?: return cleaned
        return cleaned + listOf(
            listOf(TAG_VERSION, VERSION),
            listOf(TAG_DM_AUTH, mac)
        )
    }

    fun verifyDmAuth(
        localSecret: ByteArray,
        peerPublicHex: String,
        rumor: NostrEvent
    ): EnvelopeVerification {
        val version = rumor.firstTag(TAG_VERSION)
        val tag = rumor.firstTag(TAG_DM_AUTH)
        if (version == null && tag == null) return EnvelopeVerification.ABSENT
        if (version != VERSION || tag.isNullOrBlank() || tag.length != 32) {
            return EnvelopeVerification.INVALID
        }
        val expected = computeDmAuthTag(
            secret = localSecret,
            peerPublicHex = peerPublicHex,
            kind = rumor.kind,
            createdAt = rumor.createdAt,
            content = rumor.content
        ) ?: return EnvelopeVerification.INVALID
        val ok = MessageDigest.isEqual(
            tag.lowercase().toByteArray(Charsets.UTF_8),
            expected.lowercase().toByteArray(Charsets.UTF_8)
        )
        return if (ok) EnvelopeVerification.VERIFIED else EnvelopeVerification.INVALID
    }
}
