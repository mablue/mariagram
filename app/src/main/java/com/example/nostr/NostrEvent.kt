package com.example.nostr

import org.json.JSONArray
import org.json.JSONObject

/**
 * NIP-01 Nostr Event with canonical serialization, SHA-256 id computation, and BIP-340 Schnorr signing/verification.
 */
data class NostrEvent(
    val id: String = "",
    val pubkey: String = "",
    val createdAt: Long = 0L,
    val kind: Int = 1,
    val tags: List<List<String>> = emptyList(),
    val content: String = "",
    val sig: String = ""
) {
    fun firstTag(name: String): String? =
        tags.firstOrNull { it.size >= 2 && it[0] == name }?.get(1)

    fun serializeForId(): String {
        val sb = StringBuilder()
        sb.append("[0,")
        appendJsonString(sb, pubkey)
        sb.append(',').append(createdAt)
        sb.append(',').append(kind)
        sb.append(',')
        appendTagsJson(sb, tags)
        sb.append(',')
        appendJsonString(sb, content)
        sb.append(']')
        return sb.toString()
    }

    fun computeIdBytes(): ByteArray = NostrCrypto.sha256(serializeForId())

    fun computeIdHex(): String = Bech32.toHex(computeIdBytes())

    fun withAssignedId(): NostrEvent = copy(id = computeIdHex())

    fun sign(secret: ByteArray): NostrEvent? {
        val pubBytes = NostrCrypto.derivePublicKey(secret) ?: return null
        val pubHex = Bech32.toHex(pubBytes)
        val withPub = copy(pubkey = pubHex)
        val hash = withPub.computeIdBytes()
        val idHex = Bech32.toHex(hash)
        val signature = NostrCrypto.schnorrSign(secret, hash) ?: return null
        return withPub.copy(id = idHex, sig = Bech32.toHex(signature))
    }

    fun leadingZeroBits(): Int {
        val bytes = Bech32.fromHex(id) ?: return 0
        var bits = 0
        for (b in bytes) {
            val unsigned = b.toInt() and 0xFF
            if (unsigned == 0) {
                bits += 8
            } else {
                bits += Integer.numberOfLeadingZeros(unsigned) - 24
                break
            }
        }
        return bits
    }

    fun minePow(secret: ByteArray, targetBits: Int, maxAttempts: Int = 8192): NostrEvent? {
        if (targetBits <= 0) return sign(secret)
        val pubBytes = NostrCrypto.derivePublicKey(secret) ?: return null
        val pubHex = Bech32.toHex(pubBytes)
        val baseTags = tags.filterNot { it.isNotEmpty() && it[0] == "nonce" }
        for (nonce in 0 until maxAttempts) {
            val candidate = copy(
                pubkey = pubHex,
                tags = baseTags + listOf(listOf("nonce", nonce.toString(), targetBits.toString()))
            ).withAssignedId()
            if (candidate.leadingZeroBits() >= targetBits) {
                return candidate.sign(secret)
            }
        }
        return sign(secret)
    }

    fun verify(): Boolean {
        val pubBytes = Bech32.fromHex(pubkey) ?: return false
        val claimedId = Bech32.fromHex(id) ?: return false
        val sigBytes = Bech32.fromHex(sig) ?: return false
        if (pubBytes.size != 32 || claimedId.size != 32 || sigBytes.size != 64) return false
        val actualId = computeIdBytes()
        if (!NostrCrypto.constantTimeEquals(actualId, claimedId)) return false
        return NostrCrypto.schnorrVerify(pubBytes, actualId, sigBytes)
    }

    fun toJsonString(includeSignature: Boolean = true): String {
        val sb = StringBuilder()
        sb.append("{\"id\":")
        appendJsonString(sb, id)
        sb.append(",\"pubkey\":")
        appendJsonString(sb, pubkey)
        sb.append(",\"created_at\":").append(createdAt)
        sb.append(",\"kind\":").append(kind)
        sb.append(",\"tags\":")
        appendTagsJson(sb, tags)
        sb.append(",\"content\":")
        appendJsonString(sb, content)
        if (includeSignature) {
            sb.append(",\"sig\":")
            appendJsonString(sb, sig)
        }
        sb.append('}')
        return sb.toString()
    }

    companion object {
        fun unixNow(): Long = System.currentTimeMillis() / 1000L

        fun fromJsonString(text: String): NostrEvent? = try {
            fromJson(JSONObject(text))
        } catch (_: Exception) {
            null
        }

        fun fromJson(json: JSONObject): NostrEvent? {
            if (!json.has("pubkey") || !json.has("created_at") || !json.has("kind") || !json.has("content")) {
                return null
            }
            val pubkey = json.optString("pubkey", "")
            if (!pubkey.matches(Regex("[0-9a-f]{64}"))) return null
            val tagsArr = json.optJSONArray("tags") ?: JSONArray()
            val tags = ArrayList<List<String>>(tagsArr.length())
            for (i in 0 until tagsArr.length()) {
                val item = tagsArr.optJSONArray(i) ?: return null
                val row = ArrayList<String>(item.length())
                for (j in 0 until item.length()) {
                    row.add(item.optString(j, ""))
                }
                tags.add(row)
            }
            return NostrEvent(
                id = json.optString("id", ""),
                pubkey = pubkey,
                createdAt = json.optLong("created_at"),
                kind = json.optInt("kind"),
                tags = tags,
                content = json.optString("content", ""),
                sig = json.optString("sig", "")
            )
        }

        fun tagsToJsonString(tags: List<List<String>>): String {
            val sb = StringBuilder()
            appendTagsJson(sb, tags)
            return sb.toString()
        }

        private fun appendTagsJson(sb: StringBuilder, tags: List<List<String>>) {
            sb.append('[')
            tags.forEachIndexed { idx, tag ->
                if (idx > 0) sb.append(',')
                sb.append('[')
                tag.forEachIndexed { tIdx, value ->
                    if (tIdx > 0) sb.append(',')
                    appendJsonString(sb, value)
                }
                sb.append(']')
            }
            sb.append(']')
        }

        fun appendJsonString(sb: StringBuilder, value: String) {
            sb.append('"')
            for (ch in value) {
                when (ch) {
                    '"' -> sb.append("\\\"")
                    '\\' -> sb.append("\\\\")
                    '\b' -> sb.append("\\b")
                    '\u000C' -> sb.append("\\f")
                    '\n' -> sb.append("\\n")
                    '\r' -> sb.append("\\r")
                    '\t' -> sb.append("\\t")
                    else -> {
                        if (ch.code < 0x20) {
                            sb.append(String.format("\\u%04x", ch.code))
                        } else {
                            sb.append(ch)
                        }
                    }
                }
            }
            sb.append('"')
        }
    }
}
