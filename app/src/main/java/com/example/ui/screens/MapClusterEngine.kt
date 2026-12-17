package com.example.ui.screens

import com.example.data.MapPin
import kotlin.math.floor
import kotlin.math.max

data class MapCluster(
    val id: String,
    val pins: List<MapPin>,
    val screenX: Float,
    val screenY: Float,
    val centroidLat: Double,
    val centroidLon: Double,
    val userCount: Int,
    val groupCount: Int,
    val channelCount: Int,
    val topTags: List<Pair<String, Int>>
)

object MapClusterEngine {

    /**
     * O(N) spatial grid clustering over visible Web Mercator pins.
     * - Culls off-screen pins before clustering for fast rendering on large datasets.
     * - Merges overlapping user & group tags at low zoom into rich clusters showing count & merged tags.
     * - Automatically shrinks the merge radius as zoom increases so clusters split smoothly into individual pins.
     */
    fun computeClusters(
        pins: List<MapPin>,
        mapW: Float,
        mapH: Float,
        worldSizePx: Float,
        zoomLevel: Float,
        centerLat: Double,
        centerLon: Double,
        baseCellPx: Float
    ): List<MapCluster> {
        if (pins.isEmpty() || mapW <= 1f || mapH <= 1f || worldSizePx <= 1f) return emptyList()

        val pad = baseCellPx * 1.4f

        // Adaptive clustering radius: tighter at street/city zoom so merged tags split apart smoothly
        val adaptiveCellPx = when {
            zoomLevel >= 15f -> (baseCellPx * 0.25f).coerceAtLeast(18f)
            zoomLevel >= 11f -> (baseCellPx * 0.48f).coerceAtLeast(28f)
            zoomLevel >= 6f -> (baseCellPx * 0.78f).coerceAtLeast(44f)
            else -> baseCellPx.coerceAtLeast(52f)
        }

        val buckets = LinkedHashMap<Long, MutableList<ProjectedPin>>(64)
        for (pin in pins) {
            val px = MapProjection.projectX(pin.lon, centerLon, mapW, worldSizePx)
            if (px < -pad || px > mapW + pad) continue
            val py = MapProjection.projectY(pin.lat, centerLat, mapH, worldSizePx)
            if (py < -pad || py > mapH + pad) continue

            val gx = floor(px / adaptiveCellPx).toInt()
            val gy = floor(py / adaptiveCellPx).toInt()
            val cellKey = ((gx.toLong() and 0xFFFFFFFFL) shl 32) or (gy.toLong() and 0xFFFFFFFFL)
            buckets.getOrPut(cellKey) { ArrayList(4) }.add(ProjectedPin(pin, px, py))
        }

        if (buckets.isEmpty()) return emptyList()

        // Coarser 2nd-pass merge when > 90 visible clusters on large datasets
        val resolvedBuckets: Collection<List<ProjectedPin>> = if (buckets.size > 90) {
            val coarseCell = adaptiveCellPx * 1.75f
            val coarse = LinkedHashMap<Long, MutableList<ProjectedPin>>(64)
            for (list in buckets.values) {
                for (pp in list) {
                    val gx = floor(pp.px / coarseCell).toInt()
                    val gy = floor(pp.py / coarseCell).toInt()
                    val cellKey = ((gx.toLong() and 0xFFFFFFFFL) shl 32) or (gy.toLong() and 0xFFFFFFFFL)
                    coarse.getOrPut(cellKey) { ArrayList(4) }.add(pp)
                }
            }
            coarse.values
        } else {
            buckets.values
        }

        return resolvedBuckets.map { list ->
            var sumX = 0f
            var sumY = 0f
            var sumLat = 0.0
            var sumLon = 0.0
            var users = 0
            var groups = 0
            var channels = 0
            val tagFreq = LinkedHashMap<String, Int>()
            val rawPins = ArrayList<MapPin>(list.size)

            for (item in list) {
                val p = item.pin
                rawPins.add(p)
                sumX += item.px
                sumY += item.py
                sumLat += p.lat
                sumLon += p.lon
                when {
                    p.isChannel -> channels++
                    p.isGroup -> groups++
                    else -> users++
                }
                for (t in p.tags) {
                    tagFreq[t] = (tagFreq[t] ?: 0) + 1
                }
            }

            val n = max(1, list.size)
            val topTags = tagFreq.entries
                .sortedByDescending { it.value }
                .take(4)
                .map { it.key to it.value }

            val clusterId = if (rawPins.size == 1) {
                rawPins[0].id
            } else {
                "cluster_${rawPins.first().id}_${rawPins.size}"
            }

            MapCluster(
                id = clusterId,
                pins = rawPins,
                screenX = sumX / n,
                screenY = sumY / n,
                centroidLat = sumLat / n,
                centroidLon = sumLon / n,
                userCount = users,
                groupCount = groups,
                channelCount = channels,
                topTags = topTags
            )
        }
    }

    fun formatCompactCount(count: Int): String = when {
        count >= 1_000_000 -> "${"%.1f".format(count / 1_000_000f)}M"
        count >= 1_000 -> "${"%.1f".format(count / 1_000f)}k"
        else -> count.toString()
    }

    private data class ProjectedPin(
        val pin: MapPin,
        val px: Float,
        val py: Float
    )
}
