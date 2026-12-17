package com.example.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Collections
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

/**
 * Web Mercator (EPSG:3857) projection + real keyless slippy map tile cache & fetcher.
 * Uses OpenStreetMap / HOT OSM / ArcGIS public tile servers (zero API keys required),
 * disk persistence, and parent-tile fallback while streaming.
 */
object MapProjection {
    const val MIN_LAT = -85.0511
    const val MAX_LAT = 85.0511
    const val BASE_TILE_PX = 256f

    fun lonToNormX(lon: Double): Double = ((lon.coerceIn(-180.0, 180.0) + 180.0) / 360.0)

    fun latToNormY(lat: Double): Double {
        val clamped = lat.coerceIn(MIN_LAT, MAX_LAT)
        val rad = Math.toRadians(clamped)
        val merc = ln(tan(rad) + 1.0 / cos(rad))
        return (1.0 - merc / PI) / 2.0
    }

    fun normXToLon(normX: Double): Double = (normX * 360.0 - 180.0).coerceIn(-180.0, 180.0)

    fun normYToLat(normY: Double): Double {
        val n = PI - 2.0 * PI * normY.coerceIn(0.0, 1.0)
        return Math.toDegrees(atan(sinh(n))).coerceIn(MIN_LAT, MAX_LAT)
    }

    fun worldSizePx(tileSizePx: Float, zoomLevel: Float): Float {
        return tileSizePx * 2f.pow(zoomLevel)
    }

    fun projectX(
        lon: Double,
        centerLon: Double,
        mapW: Float,
        worldSizePx: Float
    ): Float {
        val norm = lonToNormX(lon)
        val cNorm = lonToNormX(centerLon)
        var dx = (norm - cNorm)
        // Wrap around antimeridian for smooth horizontal display
        if (dx > 0.5) dx -= 1.0
        if (dx < -0.5) dx += 1.0
        return mapW / 2f + (dx * worldSizePx).toFloat()
    }

    fun projectY(
        lat: Double,
        centerLat: Double,
        mapH: Float,
        worldSizePx: Float
    ): Float {
        val norm = latToNormY(lat)
        val cNorm = latToNormY(centerLat)
        return mapH / 2f + ((norm - cNorm) * worldSizePx).toFloat()
    }

    fun unproject(
        px: Float,
        py: Float,
        centerLat: Double,
        centerLon: Double,
        mapW: Float,
        mapH: Float,
        worldSizePx: Float
    ): Pair<Double, Double> {
        val cNormX = lonToNormX(centerLon)
        val cNormY = latToNormY(centerLat)
        var normX = cNormX + (px - mapW / 2f) / worldSizePx
        while (normX < 0.0) normX += 1.0
        while (normX >= 1.0) normX -= 1.0
        val normY = (cNormY + (py - mapH / 2f) / worldSizePx).coerceIn(0.0, 1.0)
        return normYToLat(normY) to normXToLon(normX)
    }
}

data class TileKey(val style: String, val z: Int, val x: Int, val y: Int) {
    fun cacheId(): String = "$style/$z/$x/$y"
}

class MapTileManager(context: Context) {
    private val cacheDir = File(context.cacheDir, "map_tiles_v2").apply { mkdirs() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val semaphore = Semaphore(6)
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val memoryCache = object : LruCache<String, ImageBitmap>(180) {}
    private val inFlight: MutableSet<String> = Collections.synchronizedSet(HashSet())
    private val failedTimestamps = Collections.synchronizedMap(HashMap<String, Long>())

    private val _tileTick = MutableStateFlow(0L)
    val tileTick: StateFlow<Long> = _tileTick.asStateFlow()

    init {
        // Purge any legacy CartoDB "API KEY REQUIRED" cached tiles from previous builds
        scope.launch {
            runCatching {
                val legacyDir = File(context.cacheDir, "map_tiles")
                if (legacyDir.exists()) legacyDir.deleteRecursively()
            }
        }
    }

    fun getOrRequestTile(style: String, z: Int, x: Int, y: Int): ImageBitmap? {
        val maxIdx = 1 shl z
        if (z < 0 || z > 18 || y < 0 || y >= maxIdx) return null
        val wrappedX = ((x % maxIdx) + maxIdx) % maxIdx
        val key = TileKey("osm", z, wrappedX, y)
        val id = key.cacheId()

        memoryCache.get(id)?.let { return it }

        // Avoid tight retry loops on offline/broken tiles
        val lastFail = failedTimestamps[id]
        if (lastFail != null && System.currentTimeMillis() - lastFail < 20_000L) {
            return null
        }

        if (inFlight.add(id)) {
            scope.launch {
                try {
                    val bmp = loadFromDiskOrNetwork(key)
                    if (bmp != null) {
                        memoryCache.put(id, bmp)
                        _tileTick.value = _tileTick.value + 1L
                    } else {
                        failedTimestamps[id] = System.currentTimeMillis()
                    }
                } finally {
                    inFlight.remove(id)
                }
            }
        }
        return null
    }

    /**
     * Looks up a cached ancestor tile so zooming/panning never flashes blank squares while new tiles load.
     */
    fun findCachedAncestor(style: String, z: Int, x: Int, y: Int): CachedAncestor? {
        var pz = z - 1
        var px = x
        var py = y
        val maxIdx = 1 shl z
        px = ((px % maxIdx) + maxIdx) % maxIdx
        var steps = 0
        while (pz >= 0 && steps < 4) {
            px /= 2
            py /= 2
            steps++
            val pMax = 1 shl pz
            val wx = ((px % pMax) + pMax) % pMax
            val id = "osm/$pz/$wx/$py"
            val bmp = memoryCache.get(id)
            if (bmp != null) {
                return CachedAncestor(bitmap = bmp, dz = steps, origX = x, origY = y)
            }
            pz--
        }
        return null
    }

    private suspend fun loadFromDiskOrNetwork(key: TileKey): ImageBitmap? {
        val diskFile = File(cacheDir, "osm_${key.z}_${key.x}_${key.y}.png")
        if (diskFile.exists() && diskFile.length() > 150L) {
            decodePng(diskFile.readBytes())?.let { return it }
        }
        return semaphore.withPermit {
            val urls = buildTileUrls(key)
            for (url in urls) {
                val bytes = fetchBytes(url) ?: continue
                val bmp = decodePng(bytes)
                if (bmp != null && bmp.width >= 64 && bmp.height >= 64) {
                    runCatching { diskFile.writeBytes(bytes) }
                    return@withPermit bmp
                }
            }
            null
        }
    }

    private fun buildTileUrls(key: TileKey): List<String> {
        val hotSub = listOf("a", "b", "c")[((key.x + key.y) and 3) % 3]
        return listOf(
            "https://tile.openstreetmap.org/${key.z}/${key.x}/${key.y}.png",
            "https://$hotSub.tile.openstreetmap.fr/hot/${key.z}/${key.x}/${key.y}.png",
            "https://tile.openstreetmap.de/${key.z}/${key.x}/${key.y}.png",
            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/${key.z}/${key.y}/${key.x}"
        )
    }

    private fun fetchBytes(url: String): ByteArray? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mariagram/1.0 (+https://github.com/mablue/mariagram; Android)")
            .header("Accept", "image/png,image/jpeg,image/*")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val bytes = resp.body?.bytes() ?: return@use null
            if (bytes.size < 150) return@use null
            bytes
        }
    }.getOrNull()

    private fun decodePng(bytes: ByteArray): ImageBitmap? = runCatching {
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()

    data class CachedAncestor(
        val bitmap: ImageBitmap,
        val dz: Int,
        val origX: Int,
        val origY: Int
    )
}
