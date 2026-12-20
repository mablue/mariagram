package com.example.data

import org.json.JSONArray
import org.json.JSONObject

enum class MapEventCategory(val label: String, val emoji: String) {
    HANGOUT("Hangout", "🎉"),
    GAMING("Gaming", "🎮"),
    COFFEE("Coffee", "☕"),
    STUDY("Study", "📚"),
    SPORTS("Sports", "⚽"),
    MUSIC("Music", "🎵");

    companion object {
        fun fromName(raw: String?): MapEventCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: HANGOUT
    }
}

data class MapEventPin(
    val eventId: String,
    val creatorPubkey: String,
    val title: String,
    val description: String = "",
    val category: MapEventCategory = MapEventCategory.HANGOUT,
    val lat: Double,
    val lon: Double,
    val geohash: String = "",
    val createdAt: Long,
    val expiresAt: Long,
    val rsvpPubkeys: Set<String> = emptySet()
) {
    fun isExpired(nowSec: Long = System.currentTimeMillis() / 1000L): Boolean = expiresAt <= nowSec

    fun remainingLabel(nowSec: Long = System.currentTimeMillis() / 1000L): String {
        val left = (expiresAt - nowSec).coerceAtLeast(0L)
        if (left == 0L) return "Expired"
        val hours = left / 3600L
        val mins = (left % 3600L) / 60L
        return when {
            hours >= 24L -> "${hours / 24L}d ${hours % 24L}h left"
            hours > 0L -> "${hours}h ${mins}m left"
            mins > 0L -> "${mins}m left"
            else -> "${left}s left"
        }
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", eventId)
        put("creator", creatorPubkey)
        put("title", title)
        put("desc", description)
        put("cat", category.name)
        put("lat", lat)
        put("lon", lon)
        put("gh", geohash)
        put("createdAt", createdAt)
        put("expiresAt", expiresAt)
        put("rsvps", JSONArray().apply { rsvpPubkeys.forEach { put(it) } })
    }

    companion object {
        fun fromJson(obj: JSONObject?): MapEventPin? {
            if (obj == null) return null
            val id = obj.optString("id").trim()
            val creator = obj.optString("creator").trim()
            val title = obj.optString("title").trim()
            val expiresAt = obj.optLong("expiresAt", 0L)
            if (id.isEmpty() || creator.isEmpty() || title.isEmpty() || expiresAt <= 0L) return null
            val lat = obj.optDouble("lat", Double.NaN)
            val lon = obj.optDouble("lon", Double.NaN)
            if (lat.isNaN() || lon.isNaN() || lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
            val rsvps = buildSet {
                val arr = obj.optJSONArray("rsvps")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let { add(it) }
                    }
                }
            }
            return MapEventPin(
                eventId = id,
                creatorPubkey = creator,
                title = title.take(80),
                description = obj.optString("desc", "").trim().take(240),
                category = MapEventCategory.fromName(obj.optString("cat")),
                lat = lat,
                lon = lon,
                geohash = obj.optString("gh", "").trim(),
                createdAt = obj.optLong("createdAt", 0L),
                expiresAt = expiresAt,
                rsvpPubkeys = rsvps
            )
        }
    }
}

object MapEventCodec {
    fun encodeList(events: List<MapEventPin>): String {
        val arr = JSONArray()
        events.forEach { arr.put(it.toJson()) }
        return arr.toString()
    }

    fun decodeList(raw: String?, nowSec: Long = System.currentTimeMillis() / 1000L): List<MapEventPin> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val item = MapEventPin.fromJson(arr.optJSONObject(i))
                    if (item != null && !item.isExpired(nowSec)) {
                        add(item)
                    }
                }
            }.distinctBy { it.eventId }
        }.getOrDefault(emptyList())
    }
}
