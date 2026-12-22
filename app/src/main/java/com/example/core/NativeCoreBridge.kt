package com.example.core

import com.example.call.ConnectionQuality
import java.security.MessageDigest
import java.util.Locale

/**
 * Bridge to the shared cross-platform C++17 core (`libmariagram_core.so`).
 * When built with Android NDK (`-PenableNativeCore=true`), all hot-path operations execute
 * natively in C++. In environments without the native library (JVM unit tests or NDK-less
 * builds), identical pure-Kotlin implementations run transparently.
 */
object NativeCoreBridge {
    val isNativeLoaded: Boolean by lazy {
        runCatching {
            System.loadLibrary("mariagram_core")
            true
        }.getOrDefault(false)
    }

    private external fun nativeVersion(): String
    private external fun nativeIsValidHexPubkey(hex: String): Boolean
    private external fun nativeFastHash(text: String): Long
    private external fun nativeSha256Hex(data: ByteArray): String
    private external fun nativeComputeRelayScore(
        latencyMs: Int,
        successCount: Int,
        failureCount: Int,
        isPinned: Boolean
    ): Int
    private external fun nativeComputeCallQuality(rttMs: Int, packetLossPct: Double): Int
    private external fun nativeValidateIceUrl(url: String): Boolean
    private external fun nativeNormalizeText(input: String): String

    fun version(): String = if (isNativeLoaded) {
        runCatching { nativeVersion() }.getOrDefault("1.0.0")
    } else "1.0.0-kotlin-fallback"

    fun isValidHexPubkey(hex: String): Boolean = if (isNativeLoaded) {
        runCatching { nativeIsValidHexPubkey(hex) }.getOrElse { kotlinIsValidHexPubkey(hex) }
    } else kotlinIsValidHexPubkey(hex)

    fun fastHash64(text: String): Long = if (isNativeLoaded) {
        runCatching { nativeFastHash(text) }.getOrElse { kotlinFnv1a64(text) }
    } else kotlinFnv1a64(text)

    fun sha256Hex(data: ByteArray): String = if (isNativeLoaded) {
        runCatching { nativeSha256Hex(data) }.getOrElse { kotlinSha256Hex(data) }
    } else kotlinSha256Hex(data)

    fun computeRelayScore(
        latencyMs: Int,
        successCount: Int,
        failureCount: Int,
        isPinned: Boolean
    ): Int = if (isNativeLoaded) {
        runCatching { nativeComputeRelayScore(latencyMs, successCount, failureCount, isPinned) }
            .getOrElse { kotlinComputeRelayScore(latencyMs, successCount, failureCount, isPinned) }
    } else kotlinComputeRelayScore(latencyMs, successCount, failureCount, isPinned)

    fun computeCallQuality(rttMs: Int, packetLossPct: Double = 0.0): ConnectionQuality {
        val code = if (isNativeLoaded) {
            runCatching { nativeComputeCallQuality(rttMs, packetLossPct) }
                .getOrElse { kotlinComputeCallQualityCode(rttMs, packetLossPct) }
        } else kotlinComputeCallQualityCode(rttMs, packetLossPct)
        return when (code) {
            0 -> ConnectionQuality.EXCELLENT
            1 -> ConnectionQuality.GOOD
            2 -> ConnectionQuality.WEAK
            else -> ConnectionQuality.RECONNECTING
        }
    }

    fun validateIceUrl(url: String): Boolean = if (isNativeLoaded) {
        runCatching { nativeValidateIceUrl(url) }.getOrElse { kotlinValidateIceUrl(url) }
    } else kotlinValidateIceUrl(url)

    fun normalizePersianArabic(input: String): String = if (isNativeLoaded) {
        runCatching { nativeNormalizeText(input) }.getOrElse { kotlinNormalizeText(input) }
    } else kotlinNormalizeText(input)

    private fun kotlinIsValidHexPubkey(hex: String): Boolean =
        hex.length == 64 && hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }

    private fun kotlinFnv1a64(text: String): Long {
        var hash = -3750763034362895579L // 14695981039346656037ULL
        for (b in text.toByteArray(Charsets.UTF_8)) {
            hash = hash xor (b.toLong() and 0xFFL)
            hash *= 1099511628211L
        }
        return hash
    }

    private fun kotlinSha256Hex(data: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(data)
        return buildString(64) {
            for (b in digest) {
                val v = b.toInt() and 0xFF
                append("0123456789abcdef"[v ushr 4])
                append("0123456789abcdef"[v and 0x0F])
            }
        }
    }

    private fun kotlinComputeRelayScore(
        latencyMs: Int,
        successCount: Int,
        failureCount: Int,
        isPinned: Boolean
    ): Int {
        val ok = successCount.coerceAtLeast(0).toLong()
        val fail = failureCount.coerceAtLeast(0).toLong()
        val total = ok + fail
        val reliability = if (total > 0L) (ok * 100L) / total else 60L
        val safeLat = if (latencyMs > 0) latencyMs.coerceAtMost(10000).toLong() else 1200L
        val failPenalty = (fail * 8L).coerceAtMost(100000L)
        val score = reliability * 2L - (safeLat / 40L) - failPenalty + if (isPinned) 150L else 0L
        return score.coerceIn(-1_000_000L, 1_000_000L).toInt()
    }

    private fun kotlinComputeCallQualityCode(rttMs: Int, packetLossPct: Double): Int {
        if (rttMs < 0 || packetLossPct.isNaN()) return 3
        val safeLoss = packetLossPct.coerceAtLeast(0.0)
        return when {
            rttMs <= 120 && safeLoss < 1.5 -> 0
            rttMs <= 280 && safeLoss < 4.5 -> 1
            else -> 2
        }
    }

    private fun kotlinValidateIceUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return false
        val lower = trimmed.lowercase(Locale.US)
        val prefix = listOf("turns:", "stuns:", "turn:", "stun:").firstOrNull { lower.startsWith(it) }
            ?: return false
        val hostPort = trimmed.substring(prefix.length).substringBefore('?').substringBefore('/')
        if (hostPort.isEmpty()) return false

        val hasPort: Boolean
        val portPart: String
        if (hostPort.startsWith('[')) {
            val closeBr = hostPort.indexOf(']')
            if (closeBr <= 1) return false
            val ipv6 = hostPort.substring(1, closeBr)
            if (!ipv6.contains(':') || ipv6.any { !(it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' || it == ':' || it == '.') }) {
                return false
            }
            val rest = hostPort.substring(closeBr + 1)
            if (rest.isEmpty()) {
                hasPort = false
                portPart = ""
            } else {
                if (!rest.startsWith(':')) return false
                hasPort = true
                portPart = rest.substring(1)
            }
        } else {
            val colon = hostPort.indexOf(':')
            val host = if (colon < 0) hostPort else hostPort.substring(0, colon)
            if (host.isEmpty() || !host.contains('.') || host.startsWith('.') || host.endsWith('.') || host.contains("..")) {
                return false
            }
            if (colon < 0) {
                hasPort = false
                portPart = ""
            } else {
                hasPort = true
                portPart = hostPort.substring(colon + 1)
            }
        }

        if (hasPort) {
            if (portPart.isEmpty() || portPart.any { it !in '0'..'9' }) return false
            val port = portPart.toIntOrNull() ?: return false
            if (port !in 1..65535) return false
        }
        return true
    }

    private fun kotlinNormalizeText(input: String): String {
        val sb = StringBuilder(input.length)
        var prevSpace = true
        for (ch in input) {
            val code = ch.code
            if (code in 0x064B..0x065F || code == 0x0670 || code == 0x0640) continue
            val mapped = when (code) {
                0x064A, 0x0649 -> '\u06CC' // ي / ى -> ی
                0x0643 -> '\u06A9' // ك -> ک
                0x0629 -> '\u0647' // ة -> ه
                else -> ch
            }
            if (mapped == ' ' || mapped == '\t' || mapped == '\n' || mapped == '\r') {
                if (!prevSpace) {
                    sb.append(' ')
                    prevSpace = true
                }
            } else {
                sb.append(if (mapped.code < 128) mapped.lowercaseChar() else mapped)
                prevSpace = false
            }
        }
        if (sb.isNotEmpty() && sb[sb.length - 1] == ' ') sb.deleteCharAt(sb.length - 1)
        return sb.toString()
    }
}
