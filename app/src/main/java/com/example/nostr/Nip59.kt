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

    fun padRumorToBucket(rumor: NostrEvent): NostrEvent {
        val cleanTags = rumor.tags.filterNot { it.isNotEmpty() && it[0] == "pad" }
        val base = rumor.copy(tags = cleanTags).toJsonString(includeSignature = false)
        val rawLen = base.toByteArray(Charsets.UTF_8).size
        val targetBucket = when {
            rawLen <= 460 -> 512
            rawLen <= 960 -> 1024
            rawLen <= 1980 -> 2048
            else -> ((rawLen + 64 + 1023) / 1024) * 1024
        }
        val padLen = (targetBucket - rawLen - 12).coerceAtLeast(16)
        val padChars = CharArray(padLen) { 'a' + random.nextInt(26) }
        val paddedTags = cleanTags + listOf(listOf("pad", String(padChars)))
        return rumor.copy(tags = paddedTags).withAssignedId()
    }

    fun wrap(
        senderSecret: ByteArray,
        rumor: NostrEvent,
        recipientPublicHex: String,
        padToUniformBucket: Boolean = false,
        powBits: Int = 0
    ): NostrEvent? {
        val finalRumor = if (padToUniformBucket) padRumorToBucket(rumor) else rumor
        val sealContent = Nip44.encrypt(senderSecret, recipientPublicHex, finalRumor.toJsonString(includeSignature = false))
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
            val wrapBase = NostrEvent(
                kind = 1059,
                createdAt = randomizedTimestamp(),
                tags = listOf(listOf("p", recipientPublicHex)),
                content = wrapContent
            )
            if (powBits > 0) wrapBase.minePow(ephemeral, powBits) else wrapBase.sign(ephemeral)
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
        val canonicalTags = rumor.tags.filterNot { it.isNotEmpty() && it[0] == "pad" }
        return rumor.copy(tags = canonicalTags, sig = "").withAssignedId()
    }
}
