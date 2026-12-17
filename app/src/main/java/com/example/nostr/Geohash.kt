package com.example.nostr

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoPoint(val lat: Double, val lon: Double)

object Geohash {
    private const val BASE32 = "0123456789bcdefghjkmnpqrstuvwxyz"

    fun encode(lat: Double, lon: Double, precision: Int = 6): String {
        val clampedLat = lat.coerceIn(-90.0, 90.0)
        val clampedLon = lon.coerceIn(-180.0, 180.0)
        var minLat = -90.0
        var maxLat = 90.0
        var minLon = -180.0
        var maxLon = 180.0
        var isEven = true
        var bit = 0
        var ch = 0
        val out = StringBuilder(precision)

        while (out.length < precision) {
            if (isEven) {
                val mid = (minLon + maxLon) / 2.0
                if (clampedLon >= mid) {
                    ch = ch or (1 shl (4 - bit))
                    minLon = mid
                } else {
                    maxLon = mid
                }
            } else {
                val mid = (minLat + maxLat) / 2.0
                if (clampedLat >= mid) {
                    ch = ch or (1 shl (4 - bit))
                    minLat = mid
                } else {
                    maxLat = mid
                }
            }
            isEven = !isEven
            if (bit < 4) {
                bit++
            } else {
                out.append(BASE32[ch])
                bit = 0
                ch = 0
            }
        }
        return out.toString()
    }

    fun decode(geohash: String): GeoPoint? {
        val clean = geohash.trim().lowercase()
        if (clean.isEmpty()) return null
        var minLat = -90.0
        var maxLat = 90.0
        var minLon = -180.0
        var maxLon = 180.0
        var isEven = true

        for (c in clean) {
            val cd = BASE32.indexOf(c)
            if (cd < 0) return null
            for (mask in intArrayOf(16, 8, 4, 2, 1)) {
                if (isEven) {
                    val mid = (minLon + maxLon) / 2.0
                    if ((cd and mask) != 0) minLon = mid else maxLon = mid
                } else {
                    val mid = (minLat + maxLat) / 2.0
                    if ((cd and mask) != 0) minLat = mid else maxLat = mid
                }
                isEven = !isEven
            }
        }
        return GeoPoint((minLat + maxLat) / 2.0, (minLon + maxLon) / 2.0)
    }

    fun distanceKm(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(bLat - aLat)
        val dLon = Math.toRadians(bLon - aLon)
        val s1 = sin(dLat / 2.0)
        val s2 = sin(dLon / 2.0)
        val h = s1 * s1 + cos(Math.toRadians(aLat)) * cos(Math.toRadians(bLat)) * s2 * s2
        return 2.0 * r * atan2(sqrt(h), sqrt((1.0 - h).coerceAtLeast(0.0)))
    }

    fun formatDistance(km: Double): String {
        return when {
            km < 1.0 -> "${(km * 1000).toInt().coerceAtLeast(10)} m away"
            km < 100.0 -> "${"%.1f".format(km)} km away"
            else -> "${km.toInt()} km away"
        }
    }
}
