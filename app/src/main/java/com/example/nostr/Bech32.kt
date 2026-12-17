package com.example.nostr

import java.io.ByteArrayOutputStream
import java.util.Locale

/** NIP-19 Bech32 encoding and decoding for npub / nsec keys. */
object Bech32 {

    private const val CHARSET = "qpzry9x8gf2tvdw0s3jn54khce6mua7l"
    private val GENERATOR = intArrayOf(0x3b6a57b2, 0x26508e6d, 0x1ea119fa, 0x3d4233dd, 0x2a1462b3)

    data class Decoded(val hrp: String, val data: ByteArray) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Decoded) return false
            return hrp == other.hrp && data.contentEquals(other.data)
        }

        override fun hashCode(): Int = 31 * hrp.hashCode() + data.contentHashCode()
    }

    private fun polymod(values: ByteArray): Int {
        var chk = 1
        for (v in values) {
            val top = chk ushr 25
            chk = ((chk and 0x1ffffff) shl 5) xor (v.toInt() and 0xff)
            for (i in 0 until 5) {
                if (((top ushr i) and 1) != 0) {
                    chk = chk xor GENERATOR[i]
                }
            }
        }
        return chk
    }

    private fun expandHrp(hrp: String): ByteArray {
        val out = ByteArray(hrp.length * 2 + 1)
        for (i in hrp.indices) {
            out[i] = (hrp[i].code shr 5).toByte()
            out[i + hrp.length + 1] = (hrp[i].code and 31).toByte()
        }
        return out
    }

    private fun convertBits(data: ByteArray, from: Int, to: Int, pad: Boolean): ByteArray? {
        var acc = 0
        var bits = 0
        val maxv = (1 shl to) - 1
        val out = ByteArrayOutputStream()
        for (b in data) {
            val value = b.toInt() and 0xff
            if ((value ushr from) != 0) return null
            acc = (acc shl from) or value
            bits += from
            while (bits >= to) {
                bits -= to
                out.write((acc ushr bits) and maxv)
            }
        }
        if (pad) {
            if (bits > 0) out.write((acc shl (to - bits)) and maxv)
        } else if (bits >= from || ((acc shl (to - bits)) and maxv) != 0) {
            return null
        }
        return out.toByteArray()
    }

    fun encode(hrp: String, payload: ByteArray): String {
        val data = convertBits(payload, 8, 5, true) ?: return ""
        val hrpExpanded = expandHrp(hrp)
        val values = ByteArray(hrpExpanded.size + data.size + 6)
        System.arraycopy(hrpExpanded, 0, values, 0, hrpExpanded.size)
        System.arraycopy(data, 0, values, hrpExpanded.size, data.size)
        val mod = polymod(values) xor 1
        val sb = StringBuilder(hrp).append('1')
        for (b in data) {
            sb.append(CHARSET[b.toInt()])
        }
        for (i in 0 until 6) {
            sb.append(CHARSET[(mod ushr (5 * (5 - i))) and 31])
        }
        return sb.toString()
    }

    fun decode(text: String?): Decoded? {
        if (text == null) return null
        var lower = text.trim().lowercase(Locale.US)
        if (lower.startsWith("nostr:")) {
            lower = lower.substring(6)
        }
        val separator = lower.lastIndexOf('1')
        if (separator < 1 || separator + 7 > lower.length || lower.length > 1000) return null
        val hrp = lower.substring(0, separator)
        val values = ByteArray(lower.length - separator - 1)
        for (i in values.indices) {
            val index = CHARSET.indexOf(lower[separator + 1 + i])
            if (index < 0) return null
            values[i] = index.toByte()
        }
        val hrpExpanded = expandHrp(hrp)
        val check = ByteArray(hrpExpanded.size + values.size)
        System.arraycopy(hrpExpanded, 0, check, 0, hrpExpanded.size)
        System.arraycopy(values, 0, check, hrpExpanded.size, values.size)
        if (polymod(check) != 1) return null
        val data = values.copyOfRange(0, values.size - 6)
        val payload = convertBits(data, 5, 8, false) ?: return null
        return Decoded(hrp, payload)
    }

    fun toHex(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xff
            sb.append(Character.forDigit(v ushr 4, 16)).append(Character.forDigit(v and 0xF, 16))
        }
        return sb.toString()
    }

    fun fromHex(hex: String?): ByteArray? {
        if (hex == null || hex.length % 2 != 0) return null
        val out = ByteArray(hex.length / 2)
        for (i in out.indices) {
            val hi = Character.digit(hex[i * 2], 16)
            val lo = Character.digit(hex[i * 2 + 1], 16)
            if (hi < 0 || lo < 0) return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }

    fun npub(publicHex: String): String? {
        val bytes = fromHex(publicHex) ?: return null
        if (bytes.size != 32) return null
        return encode("npub", bytes)
    }

    fun nsec(secretHex: String): String? {
        val bytes = fromHex(secretHex) ?: return null
        if (bytes.size != 32) return null
        return encode("nsec", bytes)
    }

    fun shortNpub(publicHex: String): String {
        val npub = npub(publicHex) ?: return publicHex.take(8)
        return npub.take(12) + "\u2026" + npub.takeLast(4)
    }

    /** Accepts npub1..., nostr:npub1... or 64-char hex; returns lowercase hex or null. */
    fun parsePublicKey(input: String?): String? {
        if (input == null) return null
        val trimmed = input.trim()
        if (trimmed.matches(Regex("(?i)[0-9a-f]{64}"))) {
            return trimmed.lowercase(Locale.US)
        }
        val decoded = decode(trimmed)
        if (decoded != null && decoded.hrp == "npub" && decoded.data.size == 32) {
            return toHex(decoded.data)
        }
        return null
    }

    /** Accepts nsec1... or 64-char hex; returns lowercase hex or null. */
    fun parseSecretKey(input: String?): String? {
        if (input == null) return null
        val trimmed = input.trim()
        if (trimmed.matches(Regex("(?i)[0-9a-f]{64}"))) {
            return trimmed.lowercase(Locale.US)
        }
        val decoded = decode(trimmed)
        if (decoded != null && decoded.hrp == "nsec" && decoded.data.size == 32) {
            return toHex(decoded.data)
        }
        return null
    }
}
