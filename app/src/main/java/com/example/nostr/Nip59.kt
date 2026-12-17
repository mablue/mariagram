package com.example.nostr

import java.security.SecureRandom

/** NIP-59 Gift Wrap (kind 1059) and Seal (kind 13) over NIP-17 rumors (kind 14/15). */
object Nip59 {

    private const val TIMESTAMP_JITTER_SECONDS = 2L * 24 * 60 * 60
    private val random = SecureRandom()

    private fun randomizedTimestamp(): Long {
        val offset = (random.nextLong() and Long.MAX_VALUE) % TIMESTAMP_JITTER_SECONDS
        return NostrEvent.unixNow() - offset
    }

    fun makeRumor(
        senderPublicHex: String,
        kind: Int,
        tags: List<List<String>>,
        content: String,
        createdAt: Long = 0L
    ): NostrEvent {
        return NostrEvent(
            pubkey = senderPublicHex,
            kind = kind,
            tags = tags,
            content = content,
            createdAt = if (createdAt > 0L) createdAt else NostrEvent.unixNow()
        ).withAssignedId()
    }

    fun wrap(senderSecret: ByteArray, rumor: NostrEvent, recipientPublicHex: String): NostrEvent? {
        val sealContent = Nip44.encrypt(senderSecret, recipientPublicHex, rumor.toJsonString(includeSignature = false))
            ?: return null
        val seal = NostrEvent(
            kind = 13,
            createdAt = randomizedTimestamp(),
            content = sealContent
        ).sign(senderSecret) ?: return null

        val ephemeralHex = NostrCrypto.generateSecretKeyHex()
        val ephemeral = Bech32.fromHex(ephemeralHex) ?: return null
        return try {
            val wrapContent = Nip44.encrypt(ephemeral, recipientPublicHex, seal.toJsonString(includeSignature = true))
                ?: return null
            NostrEvent(
                kind = 1059,
                createdAt = randomizedTimestamp(),
                tags = listOf(listOf("p", recipientPublicHex)),
                content = wrapContent
            ).sign(ephemeral)
        } finally {
            ephemeral.fill(0)
        }
    }

    fun unwrap(recipientSecret: ByteArray, giftWrap: NostrEvent): NostrEvent? {
        if (giftWrap.kind != 1059 || !giftWrap.verify()) return null
        val sealJson = Nip44.decrypt(recipientSecret, giftWrap.pubkey, giftWrap.content) ?: return null
        val seal = NostrEvent.fromJsonString(sealJson) ?: return null
        if (seal.kind != 13 || !seal.verify()) return null
        val rumorJson = Nip44.decrypt(recipientSecret, seal.pubkey, seal.content) ?: return null
        val rumor = NostrEvent.fromJsonString(rumorJson) ?: return null
        if (rumor.pubkey != seal.pubkey) return null
        return rumor.copy(sig = "").withAssignedId()
    }
}
