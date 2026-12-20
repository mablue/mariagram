package com.example.safety

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

enum class SafeVisualMode(val label: String, val subtitle: String) {
    STRICT(
        label = "Strict (Child-Safe)",
        subtitle = "Replaces external avatars with safe characters and blurs external photos until tapped"
    ),
    BALANCED(
        label = "Balanced",
        subtitle = "Screens photos offline for explicit/violent cues and blurs reported or flagged media"
    ),
    OFF(
        label = "Off",
        subtitle = "Displays all external photos without offline screening (community reports still apply)"
    )
}

enum class MediaRiskLevel {
    SAFE,
    SENSITIVE,
    HIGH_RISK
}

data class MediaSafetyResult(
    val level: MediaRiskLevel,
    val skinRatio: Float = 0f,
    val centralSkinRatio: Float = 0f,
    val crimsonRatio: Float = 0f,
    val reason: String = ""
) {
    val isFlagged: Boolean get() = level != MediaRiskLevel.SAFE
}

/**
 * Lightweight, 100% offline on-device media safety screener.
 *
 * Uses downscaled YCbCr skin-exposure heuristics, central cluster density, high-saturation
 * crimson/gore ratio checks, and optional community report consensus — with zero server calls
 * and zero heavy ML binaries. This is a best-effort local guard, not a neural classifier.
 */
object MediaSafetyShield {
    private const val SAMPLE_SIZE = 64

    private val _mode = MutableStateFlow(SafeVisualMode.BALANCED)
    val mode: StateFlow<SafeVisualMode> = _mode.asStateFlow()

    private val cache = ConcurrentHashMap<String, MediaSafetyResult>()
    private val _verdicts = MutableStateFlow<Map<String, MediaSafetyResult>>(emptyMap())
    val verdicts: StateFlow<Map<String, MediaSafetyResult>> = _verdicts.asStateFlow()

    private val _revealedKeys = MutableStateFlow<Set<String>>(emptySet())
    val revealedKeys: StateFlow<Set<String>> = _revealedKeys.asStateFlow()

    private val suspiciousPathTokens = listOf(
        "nsfw", "porn", "xxx", "nude", "naked", "hentai", "gore", "blood",
        "explicit", "18plus", "adult", "sex", "violence", "brutal", "behead"
    )

    fun setMode(newMode: SafeVisualMode) {
        _mode.value = newMode
    }

    fun parseMode(raw: String?): SafeVisualMode =
        SafeVisualMode.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
            ?: SafeVisualMode.BALANCED

    fun verdictFor(key: String?): MediaSafetyResult? {
        if (key.isNullOrBlank()) return null
        return cache[key]
    }

    fun recordVerdict(key: String, result: MediaSafetyResult) {
        if (key.isBlank()) return
        cache[key] = result
        _verdicts.value = cache.toMap()
    }

    fun isRevealed(key: String): Boolean = key in _revealedKeys.value

    fun reveal(key: String) {
        _revealedKeys.value = _revealedKeys.value + key
    }

    fun hideAgain(key: String) {
        _revealedKeys.value = _revealedKeys.value - key
    }

    fun clearSessionReveals() {
        _revealedKeys.value = emptySet()
    }

    fun checkMetadata(urlOrName: String?): MediaSafetyResult? {
        if (urlOrName.isNullOrBlank()) return null
        val lower = urlOrName.lowercase()
        val matched = suspiciousPathTokens.firstOrNull { token ->
            Regex("(^|[^a-z0-9])${Regex.escape(token)}([^a-z0-9]|$)").containsMatchIn(lower)
        }
        return if (matched != null) {
            MediaSafetyResult(
                level = MediaRiskLevel.SENSITIVE,
                reason = "Filename/URL flagged ($matched)"
            )
        } else {
            null
        }
    }

    /**
     * Pure JVM pixel-buffer screening function (safe for Robolectric/JUnit tests).
     * Expects ARGB_8888 integers.
     */
    fun analyzePixels(pixels: IntArray, width: Int, height: Int): MediaSafetyResult {
        if (pixels.isEmpty() || width <= 0 || height <= 0) {
            return MediaSafetyResult(MediaRiskLevel.SAFE)
        }

        val cxStart = (width * 0.25f).toInt()
        val cxEnd = (width * 0.75f).toInt()
        val cyStart = (height * 0.22f).toInt()
        val cyEnd = (height * 0.78f).toInt()

        var opaqueCount = 0
        var skinCount = 0
        var centralTotal = 0
        var centralSkin = 0
        var crimsonCount = 0
        var darkCount = 0

        for (y in 0 until height) {
            val rowOffset = y * width
            val inCenterY = y in cyStart..cyEnd
            for (x in 0 until width) {
                val idx = rowOffset + x
                if (idx >= pixels.size) break
                val color = pixels[idx]
                val a = (color ushr 24) and 0xFF
                if (a < 180) continue
                opaqueCount++

                val r = (color ushr 16) and 0xFF
                val g = (color ushr 8) and 0xFF
                val b = color and 0xFF

                // BT.601 YCbCr conversion
                val yVal = 0.299 * r + 0.587 * g + 0.114 * b
                val cb = 128.0 - 0.168736 * r - 0.331264 * g + 0.5 * b
                val cr = 128.0 + 0.5 * r - 0.418688 * g - 0.081312 * b

                if (yVal < 48.0) darkCount++

                val isSkin = yVal > 55.0 &&
                    cb in 77.0..127.0 &&
                    cr in 133.0..173.0 &&
                    r > g && r > b &&
                    (r - g) >= 12 &&
                    (r - b) >= 22

                if (isSkin) skinCount++

                val inCenter = inCenterY && (x in cxStart..cxEnd)
                if (inCenter) {
                    centralTotal++
                    if (isSkin) centralSkin++
                }

                // High-saturation dark/bright crimson hue heuristic for blood/gore scenes
                val isCrimson = r >= 120 && r > (g * 1.95f) && r > (b * 1.95f) && (r - g) >= 55
                if (isCrimson) crimsonCount++
            }
        }

        if (opaqueCount < 25) return MediaSafetyResult(MediaRiskLevel.SAFE)

        val skinRatio = skinCount.toFloat() / opaqueCount.toFloat()
        val centralSkinRatio = if (centralTotal > 0) centralSkin.toFloat() / centralTotal.toFloat() else 0f
        val crimsonRatio = crimsonCount.toFloat() / opaqueCount.toFloat()
        val darkRatio = darkCount.toFloat() / opaqueCount.toFloat()

        return when {
            crimsonRatio >= 0.34f || (crimsonRatio >= 0.22f && darkRatio >= 0.25f) -> MediaSafetyResult(
                level = MediaRiskLevel.HIGH_RISK,
                skinRatio = skinRatio,
                centralSkinRatio = centralSkinRatio,
                crimsonRatio = crimsonRatio,
                reason = "High graphic/crimson intensity detected offline"
            )
            skinRatio >= 0.56f && centralSkinRatio >= 0.62f -> MediaSafetyResult(
                level = MediaRiskLevel.HIGH_RISK,
                skinRatio = skinRatio,
                centralSkinRatio = centralSkinRatio,
                crimsonRatio = crimsonRatio,
                reason = "High skin-exposure region detected offline"
            )
            crimsonRatio >= 0.18f -> MediaSafetyResult(
                level = MediaRiskLevel.SENSITIVE,
                skinRatio = skinRatio,
                centralSkinRatio = centralSkinRatio,
                crimsonRatio = crimsonRatio,
                reason = "Possible graphic/intense imagery detected offline"
            )
            skinRatio >= 0.38f && centralSkinRatio >= 0.44f -> MediaSafetyResult(
                level = MediaRiskLevel.SENSITIVE,
                skinRatio = skinRatio,
                centralSkinRatio = centralSkinRatio,
                crimsonRatio = crimsonRatio,
                reason = "Possible sensitive exposure detected offline"
            )
            else -> MediaSafetyResult(
                level = MediaRiskLevel.SAFE,
                skinRatio = skinRatio,
                centralSkinRatio = centralSkinRatio,
                crimsonRatio = crimsonRatio
            )
        }
    }

    fun analyzeBitmap(bitmap: Bitmap): MediaSafetyResult {
        return runCatching {
            val scale = minOf(
                SAMPLE_SIZE.toFloat() / bitmap.width.coerceAtLeast(1),
                SAMPLE_SIZE.toFloat() / bitmap.height.coerceAtLeast(1),
                1f
            )
            val tw = (bitmap.width * scale).toInt().coerceAtLeast(1)
            val th = (bitmap.height * scale).toInt().coerceAtLeast(1)
            val working = if (bitmap.config == Bitmap.Config.HARDWARE) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                bitmap
            }
            val scaled = if (tw != working.width || th != working.height) {
                Bitmap.createScaledBitmap(working, tw, th, true)
            } else {
                working
            }
            val pixels = IntArray(tw * th)
            scaled.getPixels(pixels, 0, tw, 0, 0, tw, th)
            if (scaled !== working && scaled !== bitmap) scaled.recycle()
            if (working !== bitmap) working.recycle()
            analyzePixels(pixels, tw, th)
        }.getOrElse { MediaSafetyResult(MediaRiskLevel.SAFE) }
    }

    suspend fun screenUriOffline(context: Context, uri: Uri): MediaSafetyResult = withContext(Dispatchers.IO) {
        val meta = checkMetadata(uri.toString())
        val bitmapResult = runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            var sample = 1
            while (opts.outWidth / sample > SAMPLE_SIZE * 2 || opts.outHeight / sample > SAMPLE_SIZE * 2) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@runCatching MediaSafetyResult(MediaRiskLevel.SAFE)
            try {
                analyzeBitmap(bmp)
            } finally {
                bmp.recycle()
            }
        }.getOrElse { MediaSafetyResult(MediaRiskLevel.SAFE) }

        if (bitmapResult.isFlagged) bitmapResult else (meta ?: bitmapResult)
    }

    fun shouldBlurExternalImage(
        key: String,
        isCommunityFlagged: Boolean,
        activeMode: SafeVisualMode = _mode.value,
        revealed: Set<String> = _revealedKeys.value
    ): Boolean {
        if (key in revealed) return false
        if (isCommunityFlagged) return true
        return when (activeMode) {
            SafeVisualMode.STRICT -> true
            SafeVisualMode.BALANCED -> {
                val verdict = cache[key] ?: checkMetadata(key)
                verdict?.isFlagged == true
            }
            SafeVisualMode.OFF -> false
        }
    }

    fun shouldReplaceExternalAvatar(
        imageUrl: String?,
        isCommunityFlagged: Boolean,
        activeMode: SafeVisualMode = _mode.value
    ): Boolean {
        if (imageUrl.isNullOrBlank()) return false
        if (isCommunityFlagged) return true
        return when (activeMode) {
            SafeVisualMode.STRICT -> true
            SafeVisualMode.BALANCED -> {
                val verdict = cache[imageUrl] ?: checkMetadata(imageUrl)
                verdict?.isFlagged == true
            }
            SafeVisualMode.OFF -> false
        }
    }
}
