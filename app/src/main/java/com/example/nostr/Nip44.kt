package com.example.nostr

import android.util.Base64

/** NIP-44 v2 payload encryption and decryption. */
object Nip44 {

    private const val VERSION: Byte = 2
    private const val MIN_PLAINTEXT = 1
    private const val MAX_PLAINTEXT = 65535
    private val SALT = "nip44-v2".toByteArray(Charsets.UTF_8)

    fun conversationKey(secret: ByteArray, peerPublic: ByteArray): ByteArray? {
        val shared = NostrCrypto.sharedSecretX(secret, peerPublic) ?: return null
        return NostrCrypto.hkdfExtract(SALT, shared).also {
            shared.fill(0)
        }
    }

    fun paddedLength(unpaddedLength: Int): Int {
        if (unpaddedLength <= 32) return 32
        var nextPower = 1
        while (nextPower < unpaddedLength) nextPower = nextPower shl 1
        val chunk = if (nextPower <= 256) 32 else nextPower / 8
        return chunk * ((unpaddedLength - 1) / chunk + 1)
    }

    private data class MessageKeys(
        val chachaKey: ByteArray,
        val chachaNonce: ByteArray,
        val hmacKey: ByteArray
    )

    private fun deriveMessageKeys(conversationKey: ByteArray, nonce32: ByteArray): MessageKeys {
        val expanded = NostrCrypto.hkdfExpand(conversationKey, nonce32, 76)
        return MessageKeys(
            chachaKey = expanded.copyOfRange(0, 32),
            chachaNonce = expanded.copyOfRange(32, 44),
            hmacKey = expanded.copyOfRange(44, 76)
        )
    }

    private fun macWithAad(hmacKey: ByteArray, nonce32: ByteArray, ciphertext: ByteArray): ByteArray {
        val input = ByteArray(32 + ciphertext.size)
        System.arraycopy(nonce32, 0, input, 0, 32)
        System.arraycopy(ciphertext, 0, input, 32, ciphertext.size)
        return NostrCrypto.hmacSha256(hmacKey, input)
    }

    fun encryptWithNonce(conversationKey: ByteArray, plaintext: String, nonce32: ByteArray): String? {
        val plainBytes = plaintext.toByteArray(Charsets.UTF_8)
        if (plainBytes.size < MIN_PLAINTEXT || plainBytes.size > MAX_PLAINTEXT || nonce32.size != 32) return null
        val keys = deriveMessageKeys(conversationKey, nonce32)
        val padded = paddedLength(plainBytes.size)
        val buffer = ByteArray(2 + padded)
        buffer[0] = (plainBytes.size ushr 8).toByte()
        buffer[1] = (plainBytes.size and 0xff).toByte()
        System.arraycopy(plainBytes, 0, buffer, 2, plainBytes.size)
        val cipher = NostrCrypto.chacha20(keys.chachaKey, keys.chachaNonce, buffer)
        val mac = macWithAad(keys.hmacKey, nonce32, cipher)
        val out = ByteArray(1 + 32 + cipher.size + 32)
        out[0] = VERSION
        System.arraycopy(nonce32, 0, out, 1, 32)
        System.arraycopy(cipher, 0, out, 33, cipher.size)
        System.arraycopy(mac, 0, out, 33 + cipher.size, 32)
        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    fun encrypt(secret: ByteArray, peerPublicHex: String, plaintext: String): String? {
        val peer = Bech32.fromHex(peerPublicHex) ?: return null
        if (peer.size != 32) return null
        val key = conversationKey(secret, peer) ?: return null
        return try {
            encryptWithNonce(key, plaintext, NostrCrypto.randomBytes(32))
        } finally {
            key.fill(0)
        }
    }

    fun decrypt(conversationKey: ByteArray, payload: String): String? {
        if (payload.isEmpty() || payload[0] == '#') return null
        if (payload.length < 132 || payload.length > 87472) return null
        val data = try {
            Base64.decode(payload, Base64.DEFAULT)
        } catch (_: Exception) {
            return null
        }
        if (data.size < 99 || data.size > 65603) return null
        if (data[0] != VERSION) return null

        val nonce = data.copyOfRange(1, 33)
        val ciphertext = data.copyOfRange(33, data.size - 32)
        val mac = data.copyOfRange(data.size - 32, data.size)

        val keys = deriveMessageKeys(conversationKey, nonce)
        val expected = macWithAad(keys.hmacKey, nonce, ciphertext)
        if (!NostrCrypto.constantTimeEquals(expected, mac)) return null

        val padded = NostrCrypto.chacha20(keys.chachaKey, keys.chachaNonce, ciphertext)
        if (padded.size < 2) return null
        val length = ((padded[0].toInt() and 0xff) shl 8) or (padded[1].toInt() and 0xff)
        if (length < MIN_PLAINTEXT || length > MAX_PLAINTEXT) return null
        if (padded.size != 2 + paddedLength(length)) return null
        return String(padded, 2, length, Charsets.UTF_8)
    }

    fun decrypt(secret: ByteArray, peerPublicHex: String, payload: String): String? {
        val peer = Bech32.fromHex(peerPublicHex) ?: return null
        if (peer.size != 32) return null
        val key = conversationKey(secret, peer) ?: return null
        return try {
            decrypt(key, payload)
        } finally {
            key.fill(0)
        }
    }
}
