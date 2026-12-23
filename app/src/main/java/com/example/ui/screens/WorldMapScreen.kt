package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonPinCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShareLocation
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.avatar.AvatarConfig
import com.example.avatar.FunnyAvatarCanvas
import com.example.data.MapPin
import com.example.data.NostrRepository
import com.example.data.ProfileEntity
import com.example.nostr.Geohash
import com.example.nostr.NostrEvent
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportRequest
import com.example.ui.components.SnugPillButton
import com.example.ui.components.TagPillRow
import com.example.ui.components.localizedDistance
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.LocaleHelper
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.roundToInt

private enum class MapFilter(val labelRes: Int, val icon: ImageVector) {
    ALL(R.string.map_filter_all, Icons.Filled.Public),
    USERS(R.string.map_filter_people, Icons.Filled.Person),
    GROUPS(R.string.map_filter_groups, Icons.Filled.Group),
    CHANNELS(R.string.map_filter_channels, Icons.Filled.Campaign)
}

private const val MAX_FULL_AVATAR_PINS = 28
private const val MAX_NEARBY_STRIP_ITEMS = 60

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldMapScreen(
    selfProfile: ProfileEntity?,
    selfPubkey: String = selfProfile?.pubkey.orEmpty(),
    mapPins: List<MapPin>,
    userLocation: Pair<Double, Double>?,
    pendingFocus: Pair<Double, Double>?,
    hideReportedDefault: Boolean,
    mapSearchQuery: String = "",
    onClearFocus: () -> Unit,
    onUpdateViewportLocation: (Double, Double) -> Unit,
    onBroadcastLocation: (Double, Double, String, String) -> Unit,
    onCreateLocalGroup: (String, Double, Double, String) -> Unit,
    onOpenMapPin: (MapPin) -> Unit,
    onToggleProfileLike: (String) -> Unit = {},
    onToggleGroupLike: (String) -> Unit = {},
    onClearOwnPin: () -> Unit = {},
    onDeleteGroup: (String) -> Unit = {},
    mapEvents: List<com.example.data.MapEventPin> = emptyList(),
    onCreateMapEvent: (String, String, com.example.data.MapEventCategory, Double, Double, Int) -> Unit = { _, _, _, _, _, _ -> },
    onToggleMapEventRsvp: (String) -> Unit = {},
    onReportTarget: (String, String, String, String, String, Boolean) -> Unit,
    appLanguage: String = "en",
    onCreatePrivateGroup: (String, String) -> Unit = { _, _ -> },
    onNotify: (String) -> Unit = {}
) {
    val tg = LocalTelegramColors.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val tileManager = remember(context) { MapTileManager(context) }
    val tileTick by tileManager.tileTick.collectAsStateWithLifecycle()
    val tileStyle = if (tg.isDark) "dark" else "light"
    val nightBlueMatrix = remember {
        ColorMatrix(
            floatArrayOf(
                0.356f, -0.361f, -0.608f, 0f, 163f,
                0.446f, -0.452f, -0.760f, 0f, 211f,
                0.535f, -0.542f, -0.912f, 0f, 263f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }
    val tileColorFilter = remember(tg.isDark) {
        if (tg.isDark) ColorFilter.colorMatrix(nightBlueMatrix) else null
    }

    var zoomLevel by remember { mutableFloatStateOf(2.6f) }
    var centerLon by remember { mutableDoubleStateOf(userLocation?.second ?: 14.0) }
    var centerLat by remember { mutableDoubleStateOf(userLocation?.first ?: 26.0) }
    var activeFilter by remember { mutableStateOf(MapFilter.ALL) }
    var selectedTagFilter by remember { mutableStateOf<String?>(null) }
    var showTagBar by remember { mutableStateOf(false) }
    var nearbyExpanded by remember { mutableStateOf(true) }
    var selectedPin by remember { mutableStateOf<MapPin?>(null) }
    var selectedCluster by remember { mutableStateOf<MapCluster?>(null) }
    var reportRequest by remember { mutableStateOf<ReportRequest?>(null) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showBroadcastDialog by remember { mutableStateOf(false) }
    var showEventsSheet by remember { mutableStateOf(false) }
    var showCreateEventDialog by remember { mutableStateOf(false) }
    var locationDeniedHint by remember { mutableStateOf(false) }

    LaunchedEffect(pendingFocus) {
        if (pendingFocus != null) {
            centerLat = pendingFocus.first.coerceIn(MapProjection.MIN_LAT, MapProjection.MAX_LAT)
            centerLon = pendingFocus.second.coerceIn(-180.0, 180.0)
            zoomLevel = 11.5f
            onClearFocus()
        }
    }

    // Also support jumping directly if user types a valid geohash in map search
    LaunchedEffect(mapSearchQuery) {
        val clean = mapSearchQuery.trim()
        if (clean.length in 3..8 && clean.all { it in '0'..'9' || it in 'b'..'z' }) {
            Geohash.decode(clean)?.let { pt ->
                centerLat = pt.lat.coerceIn(MapProjection.MIN_LAT, MapProjection.MAX_LAT)
                centerLon = pt.lon.coerceIn(-180.0, 180.0)
                zoomLevel = 10.5f
            }
        }
    }

    fun fetchLastKnownGps() {
        val loc = readLastKnownLocation(context)
        if (loc != null) {
            centerLat = loc.latitude.coerceIn(MapProjection.MIN_LAT, MapProjection.MAX_LAT)
            centerLon = loc.longitude.coerceIn(-180.0, 180.0)
            zoomLevel = 12.0f
            onUpdateViewportLocation(loc.latitude, loc.longitude)
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            locationDeniedHint = false
            fetchLastKnownGps()
        } else {
            locationDeniedHint = true
        }
    }

    fun requestOrCenterGps() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            fetchLastKnownGps()
        } else {
            locationLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
            )
        }
    }

    val nowSec = remember(mapPins) { NostrEvent.unixNow() }

    val activePins = remember(mapPins, nowSec) {
        mapPins.filter { pin ->
            !NostrRepository.isDeletedAccountName(pin.title) &&
                !NostrRepository.isMapPinExpired(pin.lastActiveSec, nowSec)
        }
    }

    val availableMapTags = remember(activePins) {
        val counts = LinkedHashMap<String, Int>()
        activePins.forEach { p ->
            p.tags.forEach { t ->
                counts[t] = (counts[t] ?: 0) + 1
            }
        }
        counts.entries.sortedByDescending { it.value }.take(18).map { it.key to it.value }
    }

    val filteredPins = remember(activePins, activeFilter, selectedTagFilter, mapSearchQuery) {
        val byType = when (activeFilter) {
            MapFilter.ALL -> activePins
            MapFilter.USERS -> activePins.filter { !it.isGroup }
            MapFilter.GROUPS -> activePins.filter { it.isGroup && !it.isChannel }
            MapFilter.CHANNELS -> activePins.filter { it.isChannel }
        }
        val tag = selectedTagFilter
        val byTag = if (tag.isNullOrBlank()) byType
        else byType.filter { pin -> pin.tags.any { it.equals(tag, ignoreCase = true) } }

        val q = mapSearchQuery.trim().removePrefix("#")
        if (q.isBlank()) byTag
        else byTag.filter { pin ->
            pin.title.contains(q, ignoreCase = true) ||
                pin.subtitle.contains(q, ignoreCase = true) ||
                pin.geohash.startsWith(q, ignoreCase = true) ||
                pin.tags.any { it.contains(q, ignoreCase = true) }
        }
    }

    val sortedNearby = remember(filteredPins, userLocation, centerLat, centerLon) {
        val refLat = userLocation?.first ?: centerLat
        val refLon = userLocation?.second ?: centerLon
        filteredPins.sortedBy { Geohash.distanceKm(refLat, refLon, it.lat, it.lon) }
    }

    val pulse = rememberInfiniteTransition(label = "radar")
    val radarScale by pulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Restart),
        label = "radarScale"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(if (tg.isDark) Color(0xFF0A1420) else Color(0xFFCDE6F5))
    ) {
        val useRail = maxWidth >= 700.dp
        val bottomNavClearance = if (useRail) 14.dp else 88.dp
        val mapW = with(density) { maxWidth.toPx() }
        val mapH = with(density) { maxHeight.toPx() }
        val tileSizePx = with(density) { MapProjection.BASE_TILE_PX.dp.toPx() }
        val worldPx = MapProjection.worldSizePx(tileSizePx, zoomLevel)
        val baseCellPx = with(density) { 68.dp.toPx() }

        val clusters = remember(filteredPins, mapW, mapH, worldPx, zoomLevel, centerLat, centerLon, baseCellPx) {
            MapClusterEngine.computeClusters(
                pins = filteredPins,
                mapW = mapW,
                mapH = mapH,
                worldSizePx = worldPx,
                zoomLevel = zoomLevel,
                centerLat = centerLat,
                centerLon = centerLon,
                baseCellPx = baseCellPx
            )
        }

        val oceanColors = if (tg.isDark) {
            listOf(Color(0xFF091320), Color(0xFF0F2034))
        } else {
            listOf(Color(0xFFD5EAF8), Color(0xFFBBDCEE))
        }
        val gridColor = if (tg.isDark) Color(0xFF1A2E44) else Color(0xFFA7CBE1)

        // Full-Bleed Real Slippy Tile Map Canvas
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(oceanColors))
                .pointerInput(tileSizePx) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val nextZoom = (zoomLevel + (ln(gestureZoom.toDouble()) / ln(2.0)).toFloat()).coerceIn(1.2f, 17.5f)
                        val nextWorldPx = MapProjection.worldSizePx(tileSizePx, nextZoom)
                        val cNormX = MapProjection.lonToNormX(centerLon) - pan.x / nextWorldPx
                        val cNormY = MapProjection.latToNormY(centerLat) - pan.y / nextWorldPx
                        var wrappedX = cNormX
                        while (wrappedX < 0.0) wrappedX += 1.0
                        while (wrappedX >= 1.0) wrappedX -= 1.0
                        zoomLevel = nextZoom
                        centerLon = MapProjection.normXToLon(wrappedX)
                        centerLat = MapProjection.normYToLat(cNormY.coerceIn(0.02, 0.98))
                    }
                }
                .pointerInput(zoomLevel, centerLat, centerLon, mapW, mapH, tileSizePx) {
                    detectTapGestures(
                        onDoubleTap = { offset ->
                            val curWorldPx = MapProjection.worldSizePx(tileSizePx, zoomLevel)
                            val (tLat, tLon) = MapProjection.unproject(
                                offset.x, offset.y, centerLat, centerLon, mapW, mapH, curWorldPx
                            )
                            centerLat = tLat
                            centerLon = tLon
                            zoomLevel = (zoomLevel + 1.5f).coerceAtMost(17.5f)
                            onUpdateViewportLocation(tLat, tLon)
                        },
                        onTap = { offset ->
                            val curWorldPx = MapProjection.worldSizePx(tileSizePx, zoomLevel)
                            val (tLat, tLon) = MapProjection.unproject(
                                offset.x, offset.y, centerLat, centerLon, mapW, mapH, curWorldPx
                            )
                            onUpdateViewportLocation(tLat, tLon)
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Touch tileTick so Compose redraws smoothly whenever a network/disk tile completes decoding
                @Suppress("UNUSED_VARIABLE")
                val tick = tileTick

                val intZoom = floor(zoomLevel).toInt().coerceIn(1, 17)
                val tileCount = 1 shl intZoom
                val singleTilePx = worldPx / tileCount
                val cNormX = MapProjection.lonToNormX(centerLon)
                val cNormY = MapProjection.latToNormY(centerLat)

                // Subtle graticule lines underneath while tiles stream
                for (lon in -150..150 step 30) {
                    val gx = MapProjection.projectX(lon.toDouble(), centerLon, size.width, worldPx)
                    if (gx in -10f..(size.width + 10f)) {
                        drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), 1f)
                    }
                }
                for (lat in -60..60 step 30) {
                    val gy = MapProjection.projectY(lat.toDouble(), centerLat, size.height, worldPx)
                    if (gy in -10f..(size.height + 10f)) {
                        drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), 1f)
                    }
                }

                // Compute visible tile indices
                val leftNorm = cNormX - (size.width / 2f) / worldPx
                val rightNorm = cNormX + (size.width / 2f) / worldPx
                val topNorm = cNormY - (size.height / 2f) / worldPx
                val bottomNorm = cNormY + (size.height / 2f) / worldPx

                val minTx = floor(leftNorm * tileCount).toInt()
                val maxTx = floor(rightNorm * tileCount).toInt()
                val minTy = floor(topNorm * tileCount).toInt().coerceIn(0, tileCount - 1)
                val maxTy = floor(bottomNorm * tileCount).toInt().coerceIn(0, tileCount - 1)

                for (ty in minTy..maxTy) {
                    val dstY = size.height / 2f + (ty.toDouble() / tileCount - cNormY).toFloat() * worldPx
                    val tileH = ceil(singleTilePx + 1f).toInt()
                    for (tx in minTx..maxTx) {
                        val dstX = size.width / 2f + (tx.toDouble() / tileCount - cNormX).toFloat() * worldPx
                        val dstOffset = IntOffset(floor(dstX).toInt(), floor(dstY).toInt())
                        val dstSize = IntSize(ceil(singleTilePx + 1f).toInt(), tileH)

                        val bmp = tileManager.getOrRequestTile(tileStyle, intZoom, tx, ty)
                        if (bmp != null) {
                            drawImage(
                                image = bmp,
                                dstOffset = dstOffset,
                                dstSize = dstSize,
                                colorFilter = tileColorFilter
                            )
                        } else {
                            val anc = tileManager.findCachedAncestor(tileStyle, intZoom, tx, ty)
                            if (anc != null) {
                                val factor = 1 shl anc.dz
                                val wrappedX = ((tx % tileCount) + tileCount) % tileCount
                                val subX = wrappedX % factor
                                val subY = ty % factor
                                val srcW = (anc.bitmap.width / factor).coerceAtLeast(1)
                                val srcH = (anc.bitmap.height / factor).coerceAtLeast(1)
                                drawImage(
                                    image = anc.bitmap,
                                    srcOffset = IntOffset(subX * srcW, subY * srcH),
                                    srcSize = IntSize(srcW, srcH),
                                    dstOffset = dstOffset,
                                    dstSize = dstSize,
                                    colorFilter = tileColorFilter
                                )
                            }
                        }
                    }
                }

                // Pulsing GPS / Viewport Radar Halo
                val activeLat = userLocation?.first ?: centerLat
                val activeLon = userLocation?.second ?: centerLon
                val ux = MapProjection.projectX(activeLon, centerLon, size.width, worldPx)
                val uy = MapProjection.projectY(activeLat, centerLat, size.height, worldPx)
                if (ux in -80f..(size.width + 80f) && uy in -80f..(size.height + 80f)) {
                    drawCircle(
                        color = TgBlue.copy(alpha = (1f - radarScale) * 0.42f),
                        radius = 44.dp.toPx() * radarScale,
                        center = Offset(ux, uy)
                    )
                    drawCircle(
                        color = TgBlue.copy(alpha = 0.22f),
                        radius = 16.dp.toPx(),
                        center = Offset(ux, uy)
                    )
                    drawCircle(
                        color = TgBlue,
                        radius = 6.5.dp.toPx(),
                        center = Offset(ux, uy)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 6.5.dp.toPx(),
                        center = Offset(ux, uy),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            // Clustered & Individual Map Markers
            var fullAvatarRendered = 0
            clusters.forEach { cluster ->
                if (cluster.pins.size > 1) {
                    val px = cluster.screenX
                    val py = cluster.screenY
                    val countLabel = MapClusterEngine.formatCompactCount(cluster.pins.size)
                    val tagSummary = cluster.topTags.take(2).joinToString(" ") { "#${it.first}" }
                    val hasSpread = cluster.pins.any {
                        abs(it.lat - cluster.centroidLat) > 0.004 || abs(it.lon - cluster.centroidLon) > 0.004
                    }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (px - with(density) { 40.dp.toPx() }).roundToInt(),
                                    (py - with(density) { 32.dp.toPx() }).roundToInt()
                                )
                            }
                            .clickable {
                                if (zoomLevel < 13.5f && hasSpread) {
                                    centerLat = cluster.centroidLat
                                    centerLon = cluster.centroidLon
                                    zoomLevel = (zoomLevel + 2.2f).coerceAtMost(17.5f)
                                    onUpdateViewportLocation(cluster.centroidLat, cluster.centroidLon)
                                } else {
                                    selectedCluster = cluster
                                }
                            }
                            .testTag("map_cluster_${cluster.id}")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(TgBlue.copy(alpha = 0.22f))
                                )
                                Surface(
                                    color = TgBlue,
                                    shape = RoundedCornerShape(999.dp),
                                    shadowElevation = 8.dp,
                                    modifier = Modifier.border(2.dp, Color.White, RoundedCornerShape(999.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (cluster.groupCount + cluster.channelCount > cluster.userCount) {
                                                Icons.Filled.Group
                                            } else {
                                                Icons.Filled.ZoomIn
                                            },
                                            contentDescription = "Merged cluster",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = countLabel,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = tg.glassNavBg,
                                shape = RoundedCornerShape(8.dp),
                                shadowElevation = 3.dp,
                                modifier = Modifier.border(0.7.dp, tg.glassNavBorder, RoundedCornerShape(8.dp))
                            ) {
                                Text(
                                    text = if (tagSummary.isNotBlank()) {
                                        tagSummary
                                    } else {
                                        buildString {
                                            if (cluster.userCount > 0) append("${cluster.userCount}p")
                                            if (cluster.groupCount + cluster.channelCount > 0) {
                                                if (isNotEmpty()) append(" • ")
                                                append("${cluster.groupCount + cluster.channelCount}g")
                                            }
                                        }
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tg.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                } else {
                    val pin = cluster.pins.first()
                    val px = cluster.screenX
                    val py = cluster.screenY
                    val renderFullAvatar = !pin.isGroup && fullAvatarRendered < MAX_FULL_AVATAR_PINS
                    if (renderFullAvatar) fullAvatarRendered++

                    val pinOpacity = NostrRepository.mapPinOpacity(pin.lastActiveSec, nowSec)
                    val ageDays = if (pin.lastActiveSec > 0L && nowSec > pin.lastActiveSec) {
                        (nowSec - pin.lastActiveSec) / 86_400L
                    } else 0L
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (px - with(density) { 28.dp.toPx() }).roundToInt(),
                                    (py - with(density) { 48.dp.toPx() }).roundToInt()
                                )
                            }
                            .alpha(pinOpacity)
                            .clickable { selectedPin = pin }
                            .testTag("map_pin_${pin.id}")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            when {
                                pin.isChannel -> {
                                    Surface(
                                        color = Color(0xFF8E44AD),
                                        shape = CircleShape,
                                        shadowElevation = 6.dp,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .border(2.dp, Color.White, CircleShape)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Campaign, contentDescription = pin.title, tint = Color.White, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                                pin.isGroup -> {
                                    Surface(
                                        color = TgBlue,
                                        shape = CircleShape,
                                        shadowElevation = 6.dp,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .border(2.dp, Color.White, CircleShape)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Group, contentDescription = pin.title, tint = Color.White, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                                renderFullAvatar -> {
                                    val cfg = remember(pin.avatarJson, pin.pubkey) {
                                        AvatarConfig.fromJsonString(pin.avatarJson) ?: AvatarConfig.fromSeed(pin.pubkey ?: pin.id)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tg.cardBg.copy(alpha = 0.92f))
                                            .border(1.8.dp, TgOnlineGreen, RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        FunnyAvatarCanvas(
                                            config = cfg,
                                            headOnly = false,
                                            modifier = Modifier.size(42.dp)
                                        )
                                    }
                                }
                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(TgOnlineGreen)
                                            .border(2.dp, Color.White, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = pin.title.take(1).uppercase(),
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            // Pointer stem triangle
                            Canvas(modifier = Modifier.size(width = 10.dp, height = 5.dp)) {
                                val stemColor = when {
                                    pin.isChannel -> Color(0xFF8E44AD)
                                    pin.isGroup -> TgBlue
                                    else -> TgOnlineGreen
                                }
                                val path = Path().apply {
                                    moveTo(0f, 0f)
                                    lineTo(size.width, 0f)
                                    lineTo(size.width / 2f, size.height)
                                    close()
                                }
                                drawPath(path, stemColor)
                            }
                            Surface(
                                color = tg.glassNavBg,
                                shape = RoundedCornerShape(8.dp),
                                shadowElevation = 3.dp,
                                modifier = Modifier.border(0.7.dp, tg.glassNavBorder, RoundedCornerShape(8.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = pin.title,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tg.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (pin.tags.isNotEmpty() || ageDays > NostrRepository.MAP_INACTIVITY_FADE_1_DAYS) {
                                        val tagPart = pin.tags.take(2).joinToString(" ") { "#$it" }
                                        val agePart = if (ageDays > NostrRepository.MAP_INACTIVITY_FADE_1_DAYS) "${ageDays}d" else ""
                                        Text(
                                            text = listOf(tagPart, agePart).filter { it.isNotEmpty() }.joinToString(" • "),
                                            fontSize = 9.sp,
                                            color = if (ageDays > NostrRepository.MAP_INACTIVITY_FADE_2_DAYS) tg.textSecondary else tg.accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top Floating Glass Filter Bar + Tag Strip + Coordinate Badge
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MapFilter.entries.forEach { f ->
                    val selected = activeFilter == f
                    SnugPillButton(
                        onClick = { activeFilter = f },
                        color = if (selected) TgBlue else tg.glassNavBg,
                        shadowElevation = 3.dp,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) TgBlue else tg.glassNavBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = f.icon,
                                contentDescription = null,
                                tint = if (selected) Color.White else tg.textPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(f.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else tg.textPrimary
                            )
                        }
                    }
                }

                val hasActiveTag = selectedTagFilter != null
                SnugPillButton(
                    onClick = { showTagBar = !showTagBar },
                    color = if (hasActiveTag || showTagBar) TgBlue else tg.glassNavBg,
                    shadowElevation = 3.dp,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (hasActiveTag || showTagBar) TgBlue else tg.glassNavBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tag,
                            contentDescription = "Filter by #tags",
                            tint = if (hasActiveTag || showTagBar) Color.White else tg.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = selectedTagFilter?.let { "#$it" } ?: stringResource(R.string.map_tags),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasActiveTag || showTagBar) Color.White else tg.textPrimary
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showTagBar && (availableMapTags.isNotEmpty() || selectedTagFilter != null)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedTagFilter != null) {
                        SnugPillButton(
                            onClick = { selectedTagFilter = null },
                            color = TgBlue,
                            shadowElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear tag", tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("#$selectedTagFilter", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    availableMapTags.forEach { (tag, count) ->
                        if (!selectedTagFilter.equals(tag, ignoreCase = true)) {
                            SnugPillButton(
                                onClick = { selectedTagFilter = tag },
                                color = tg.glassNavBg,
                                shadowElevation = 2.dp,
                                border = BorderStroke(0.8.dp, tg.glassNavBorder)
                            ) {
                                Text(
                                    text = "#$tag ($count)",
                                    color = tg.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            val currentGh = remember(centerLat, centerLon) {
                Geohash.encode(centerLat, centerLon, precision = 5)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    color = tg.glassNavBg,
                    shape = RoundedCornerShape(999.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier.border(1.dp, tg.glassNavBorder, RoundedCornerShape(999.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Explore, contentDescription = null, tint = tg.accent, modifier = Modifier.size(15.dp))
                        Text(
                            text = stringResource(
                                R.string.map_coords_fmt,
                                LocaleHelper.ltrIsolate(currentGh),
                                zoomLevel.roundToInt(),
                                filteredPins.size
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tg.textPrimary
                        )
                    }
                }

                // Right-side Floating Map Controls: Zoom, GPS, Drop Pin, Local Room
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Surface(
                        color = tg.glassNavBg,
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 6.dp,
                        modifier = Modifier.border(1.dp, tg.glassNavBorder, RoundedCornerShape(16.dp))
                    ) {
                        Column {
                            IconButton(
                                onClick = { zoomLevel = (zoomLevel + 1.2f).coerceAtMost(17.5f) },
                                modifier = Modifier.testTag("map_zoom_in")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = tg.textPrimary)
                            }
                            HorizontalDivider(color = tg.glassNavBorder, modifier = Modifier.width(40.dp).align(Alignment.CenterHorizontally))
                            IconButton(
                                onClick = { zoomLevel = (zoomLevel - 1.2f).coerceAtLeast(1.2f) },
                                modifier = Modifier.testTag("map_zoom_out")
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = tg.textPrimary)
                            }
                        }
                    }

                    Surface(
                        onClick = { requestOrCenterGps() },
                        color = TgBlue,
                        shape = CircleShape,
                        shadowElevation = 6.dp
                    ) {
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.MyLocation, contentDescription = "My GPS location", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }

                    Surface(
                        onClick = { showBroadcastDialog = true },
                        color = tg.glassNavBg,
                        shape = CircleShape,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .border(1.dp, tg.glassNavBorder, CircleShape)
                            .testTag("map_share_pin_fab")
                    ) {
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.ShareLocation, contentDescription = "Share my pin", tint = TgOnlineGreen, modifier = Modifier.size(22.dp))
                        }
                    }

                    Surface(
                        onClick = { showCreateGroupDialog = true },
                        color = tg.glassNavBg,
                        shape = CircleShape,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .border(1.dp, tg.glassNavBorder, CircleShape)
                            .testTag("map_local_group_fab")
                    ) {
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.AddLocationAlt, contentDescription = "Create local group", tint = tg.accent, modifier = Modifier.size(22.dp))
                        }
                    }

                    val activeEventsCount = remember(mapEvents) {
                        val now = System.currentTimeMillis() / 1000L
                        mapEvents.count { !it.isExpired(now) }
                    }
                    Surface(
                        onClick = { showEventsSheet = true },
                        color = if (activeEventsCount > 0) TgBlue else tg.glassNavBg,
                        shape = CircleShape,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .border(1.dp, if (activeEventsCount > 0) TgBlue else tg.glassNavBorder, CircleShape)
                            .testTag("map_live_events_fab")
                    ) {
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (activeEventsCount > 0) "🎉$activeEventsCount" else "🎉",
                                fontSize = if (activeEventsCount > 0) 14.sp else 19.sp,
                                color = if (activeEventsCount > 0) Color.White else tg.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (locationDeniedHint) {
                Surface(
                    color = tg.glassNavBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .border(1.dp, tg.accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = stringResource(R.string.map_gps_denied),
                        style = MaterialTheme.typography.labelSmall,
                        color = tg.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Sleek Floating Glass Bottom Nearby Card (hidden while a cluster or pin sheet is open)
        if (selectedCluster == null && selectedPin == null) {
            Surface(
                color = tg.glassNavBg,
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, bottom = bottomNavClearance)
                    .border(1.dp, tg.glassNavBorder, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    val stripPins = remember(sortedNearby) { sortedNearby.take(MAX_NEARBY_STRIP_ITEMS) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (sortedNearby.size > MAX_NEARBY_STRIP_ITEMS) {
                                stringResource(R.string.map_nearby_top_fmt, MAX_NEARBY_STRIP_ITEMS, sortedNearby.size)
                            } else {
                                stringResource(R.string.map_nearby_fmt, sortedNearby.size)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tg.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (stripPins.isEmpty()) {
                            SnugPillButton(
                                onClick = { showBroadcastDialog = true },
                                color = TgBlue.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Filled.ShareLocation, contentDescription = null, tint = TgBlue, modifier = Modifier.size(15.dp))
                                    Text(stringResource(R.string.map_drop_pin), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TgBlue)
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            SnugPillButton(
                                onClick = { showCreateGroupDialog = true },
                                color = TgOnlineGreen.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Filled.AddLocationAlt, contentDescription = null, tint = TgOnlineGreen, modifier = Modifier.size(15.dp))
                                    Text(stringResource(R.string.map_local_group), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TgOnlineGreen)
                                }
                            }
                        } else {
                            IconButton(onClick = { nearbyExpanded = !nearbyExpanded }) {
                                Icon(
                                    imageVector = if (nearbyExpanded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                                    contentDescription = stringResource(
                                        if (nearbyExpanded) R.string.map_collapse_nearby else R.string.map_expand_nearby
                                    ),
                                    tint = tg.textSecondary
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = nearbyExpanded && stripPins.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(top = 6.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(stripPins, key = { it.id }) { pin ->
                                val refLat = userLocation?.first ?: centerLat
                                val refLon = userLocation?.second ?: centerLon
                                val dist = localizedDistance(Geohash.distanceKm(refLat, refLon, pin.lat, pin.lon))
                                val cardAlpha = NostrRepository.mapPinOpacity(pin.lastActiveSec, nowSec)
                                Surface(
                                    onClick = {
                                        centerLat = pin.lat
                                        centerLon = pin.lon
                                        if (zoomLevel < 9f) zoomLevel = 11.0f
                                        selectedPin = pin
                                    },
                                    color = tg.cardBg,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .width(208.dp)
                                        .alpha(cardAlpha)
                                        .border(1.dp, tg.divider, RoundedCornerShape(14.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        when {
                                            pin.isChannel -> {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFF8E44AD)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = Color.White)
                                                }
                                            }
                                            pin.isGroup -> {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(TgBlue),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Filled.Group, contentDescription = null, tint = Color.White)
                                                }
                                            }
                                            else -> {
                                                val cfg = remember(pin.avatarJson, pin.pubkey) {
                                                    AvatarConfig.fromJsonString(pin.avatarJson) ?: AvatarConfig.fromSeed(pin.pubkey ?: pin.id)
                                                }
                                                FunnyAvatarCanvas(config = cfg, headOnly = false, modifier = Modifier.size(42.dp))
                                            }
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pin.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = tg.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (pin.tags.isNotEmpty()) {
                                                    "$dist • ${pin.tags.take(2).joinToString(" ") { "#$it" }}"
                                                } else {
                                                    dist
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tg.accent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Cluster Inspector Sheet
    selectedCluster?.let { cluster ->
        ModalBottomSheet(
            onDismissRequest = { selectedCluster = null },
            containerColor = tg.cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .heightIn(max = 540.dp)
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.map_cluster_title_fmt, cluster.pins.size),
                            style = MaterialTheme.typography.titleLarge,
                            color = tg.textPrimary
                        )
                        Text(
                            text = stringResource(
                                R.string.map_cluster_breakdown_fmt,
                                cluster.userCount,
                                cluster.groupCount,
                                cluster.channelCount
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            centerLat = cluster.centroidLat
                            centerLon = cluster.centroidLon
                            zoomLevel = (zoomLevel + 2.0f).coerceAtMost(17.5f)
                            selectedCluster = null
                        }
                    ) {
                        Icon(Icons.Filled.ZoomIn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.map_zoom_in))
                    }
                }
                if (cluster.topTags.isNotEmpty()) {
                    TagPillRow(
                        tags = cluster.topTags.map { it.first },
                        selectedTag = selectedTagFilter,
                        onTagClick = { t ->
                            selectedTagFilter = if (selectedTagFilter == t) null else t
                            selectedCluster = null
                        },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
                HorizontalDivider(color = tg.divider, modifier = Modifier.padding(top = 6.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(cluster.pins, key = { it.id }) { pin ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCluster = null
                                    selectedPin = pin
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when {
                                pin.isChannel -> {
                                    Box(
                                        modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF8E44AD)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = Color.White)
                                    }
                                }
                                pin.isGroup -> {
                                    Box(
                                        modifier = Modifier.size(40.dp).clip(CircleShape).background(TgBlue),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Group, contentDescription = null, tint = Color.White)
                                    }
                                }
                                else -> {
                                    val cfg = remember(pin.avatarJson, pin.pubkey) {
                                        AvatarConfig.fromJsonString(pin.avatarJson) ?: AvatarConfig.fromSeed(pin.pubkey ?: pin.id)
                                    }
                                    FunnyAvatarCanvas(config = cfg, headOnly = false, modifier = Modifier.size(40.dp))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pin.title, style = MaterialTheme.typography.titleMedium, color = tg.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (pin.tags.isNotEmpty()) pin.tags.joinToString(" ") { "#$it" } else pin.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (pin.tags.isNotEmpty()) tg.accent else tg.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = {
                                selectedCluster = null
                                reportRequest = buildPinReportRequest(pin)
                            }) {
                                Icon(Icons.Filled.Flag, contentDescription = "Report pin", tint = TgRoseError)
                            }
                        }
                        HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 72.dp))
                    }
                }
            }
        }
    }

    // Selected Map Pin Sheet
    selectedPin?.let { pin ->
        val refLat = userLocation?.first ?: centerLat
        val refLon = userLocation?.second ?: centerLon
        val dist = localizedDistance(Geohash.distanceKm(refLat, refLon, pin.lat, pin.lon))
        ModalBottomSheet(
            onDismissRequest = { selectedPin = null },
            containerColor = tg.cardBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when {
                    pin.isChannel -> {
                        Box(
                            modifier = Modifier.size(72.dp).clip(CircleShape).background(Color(0xFF8E44AD)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Campaign, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
                        }
                    }
                    pin.isGroup -> {
                        Box(
                            modifier = Modifier.size(72.dp).clip(CircleShape).background(TgBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Group, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
                        }
                    }
                    else -> {
                        val cfg = remember(pin.avatarJson, pin.pubkey) {
                            AvatarConfig.fromJsonString(pin.avatarJson) ?: AvatarConfig.fromSeed(pin.pubkey ?: pin.id)
                        }
                        FunnyAvatarCanvas(config = cfg, headOnly = false, modifier = Modifier.size(120.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(pin.title, style = MaterialTheme.typography.headlineSmall, color = tg.textPrimary)
                Text(pin.subtitle, style = MaterialTheme.typography.bodyMedium, color = tg.textSecondary)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        R.string.map_geohash_fmt,
                        dist,
                        LocaleHelper.ltrIsolate(pin.geohash)
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = tg.accent
                )
                if (pin.tags.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    TagPillRow(
                        tags = pin.tags,
                        selectedTag = selectedTagFilter,
                        onTagClick = { t ->
                            selectedTagFilter = if (selectedTagFilter == t) null else t
                            selectedPin = null
                        }
                    )
                }
                Spacer(Modifier.height(10.dp))
                val canLike = pin.isGroup || !pin.pubkey.isNullOrBlank()
                val isOwnPin = (!pin.isGroup && pin.pubkey == selfPubkey && selfPubkey.isNotBlank()) ||
                    (pin.isGroup && pin.ownerPubkey == selfPubkey && selfPubkey.isNotBlank())
                if (canLike) {
                    OutlinedButton(
                        onClick = {
                            if (pin.isGroup) {
                                val relay = pin.groupRelay ?: NostrRepository.DEFAULT_GROUP_RELAY
                                val gid = pin.groupId ?: pin.id
                                onToggleGroupLike(NostrRepository.groupChatKey(relay, gid))
                            } else {
                                pin.pubkey?.let(onToggleProfileLike)
                            }
                            selectedPin = pin.copy(
                                isLikedByMe = !pin.isLikedByMe,
                                likeCount = if (pin.isLikedByMe) (pin.likeCount - 1).coerceAtLeast(0) else pin.likeCount + 1
                            )
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (pin.isLikedByMe) TgRoseError else tg.textPrimary
                        ),
                        modifier = Modifier.testTag("map_pin_like_button")
                    ) {
                        Icon(
                            imageVector = if (pin.isLikedByMe) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Like pin",
                            tint = if (pin.isLikedByMe) TgRoseError else tg.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (pin.likeCount > 0) stringResource(R.string.map_like_count_fmt, pin.likeCount)
                            else stringResource(R.string.action_like)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                } else {
                    Spacer(Modifier.height(6.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onOpenMapPin(pin)
                            selectedPin = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TgBlue, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                pin.isChannel -> Icons.Filled.Campaign
                                pin.isGroup -> Icons.Filled.Group
                                else -> Icons.Filled.PersonPinCircle
                            },
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(
                                when {
                                    pin.isChannel -> R.string.map_join_channel
                                    pin.isGroup -> R.string.map_join_group
                                    else -> R.string.map_message
                                }
                            )
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            reportRequest = buildPinReportRequest(pin)
                            selectedPin = null
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TgRoseError),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Filled.Flag, contentDescription = stringResource(R.string.action_report), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_report))
                    }
                }
                if (isOwnPin) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!pin.isGroup) {
                            OutlinedButton(
                                onClick = {
                                    selectedPin = null
                                    showBroadcastDialog = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.map_update_pin))
                            }
                            OutlinedButton(
                                onClick = {
                                    onClearOwnPin()
                                    selectedPin = null
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TgRoseError),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.map_remove_pin))
                            }
                        } else if (pin.groupId != null) {
                            val relay = pin.groupRelay ?: NostrRepository.DEFAULT_GROUP_RELAY
                            val chatKey = NostrRepository.groupChatKey(relay, pin.groupId)
                            OutlinedButton(
                                onClick = {
                                    onDeleteGroup(chatKey)
                                    selectedPin = null
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TgRoseError),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(if (pin.isChannel) R.string.delete_channel else R.string.delete_group))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    reportRequest?.let { req ->
        ReportContentDialog(
            request = req,
            hideReportedDefault = hideReportedDefault,
            onDismiss = { reportRequest = null },
            onSubmitReport = { reason, alsoHide ->
                onReportTarget(req.targetKey, req.targetType, req.displayName, req.pubkeyOrEventId, reason, alsoHide)
                reportRequest = null
            }
        )
    }

    if (showBroadcastDialog) {
        var note by remember { mutableStateOf("") }
        var tagsInput by remember { mutableStateOf(selfProfile?.tags.orEmpty()) }
        val lat = userLocation?.first ?: centerLat
        val lon = userLocation?.second ?: centerLon
        val gh = Geohash.encode(lat, lon, 5)
        AlertDialog(
            onDismissRequest = { showBroadcastDialog = false },
            title = { Text(stringResource(R.string.map_share_pin_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.map_share_pin_body_fmt, LocaleHelper.ltrIsolate(gh)),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(stringResource(R.string.map_share_pin_status_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tagsInput,
                        onValueChange = { tagsInput = it },
                        label = { Text(stringResource(R.string.map_share_pin_tags_label)) },
                        placeholder = { Text(LocaleHelper.ltrIsolate("#nostr, #coffee, #dev")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onBroadcastLocation(lat, lon, note, tagsInput)
                    showBroadcastDialog = false
                }) {
                    Text(stringResource(R.string.map_broadcast))
                }
            },
            dismissButton = {
                TextButton(onClick = { showBroadcastDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (showCreateGroupDialog) {
        var title by remember { mutableStateOf("") }
        var tagsInput by remember { mutableStateOf("") }
        val lat = userLocation?.first ?: centerLat
        val lon = userLocation?.second ?: centerLon
        val gh = Geohash.encode(lat, lon, 5)
        AlertDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            title = { Text(stringResource(R.string.map_create_group_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(
                            R.string.map_create_group_body_fmt,
                            LocaleHelper.ltrIsolate(gh),
                            LocaleHelper.ltrIsolate("%.2f".format(lat)),
                            LocaleHelper.ltrIsolate("%.2f".format(lon))
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(stringResource(R.string.map_create_group_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tagsInput,
                        onValueChange = { tagsInput = it },
                        label = { Text(stringResource(R.string.map_create_group_tags_label)) },
                        placeholder = { Text(LocaleHelper.ltrIsolate("#meetup, #local, #gaming")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        onCreateLocalGroup(title, lat, lon, tagsInput)
                        showCreateGroupDialog = false
                    }
                ) {
                    Text(stringResource(R.string.map_create_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateGroupDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (showEventsSheet) {
        LiveMapEventsSheet(
            events = mapEvents,
            selfPubkey = selfPubkey,
            nowSec = System.currentTimeMillis() / 1000L,
            onDismiss = { showEventsSheet = false },
            onCreateClick = {
                showEventsSheet = false
                showCreateEventDialog = true
            },
            onFocusEvent = { ev ->
                centerLat = ev.lat.coerceIn(MapProjection.MIN_LAT, MapProjection.MAX_LAT)
                centerLon = ev.lon.coerceIn(-180.0, 180.0)
                zoomLevel = 12.5f
                showEventsSheet = false
            },
            onToggleRsvp = onToggleMapEventRsvp,
            onReportEvent = { ev ->
                showEventsSheet = false
                reportRequest = ReportRequest(
                    targetKey = "map_event:${ev.eventId}",
                    targetType = "MAP_EVENT",
                    displayName = ev.title,
                    pubkeyOrEventId = ev.eventId
                )
            }
        )
    }

    if (showCreateEventDialog) {
        val targetLat = userLocation?.first ?: centerLat
        val targetLon = userLocation?.second ?: centerLon
        CreateMapEventDialog(
            lat = targetLat,
            lon = targetLon,
            onDismiss = { showCreateEventDialog = false },
            onCreate = { title, desc, cat, hours ->
                onCreateMapEvent(title, desc, cat, targetLat, targetLon, hours)
                showCreateEventDialog = false
            }
        )
    }
}

private fun buildPinReportRequest(pin: MapPin): ReportRequest {
    return if (pin.isGroup) {
        val relay = pin.groupRelay ?: NostrRepository.DEFAULT_GROUP_RELAY
        val gid = pin.groupId ?: pin.id
        val chatKey = NostrRepository.groupChatKey(relay, gid)
        ReportRequest(
            targetKey = NostrRepository.groupFlagKey(chatKey),
            targetType = if (pin.isChannel) "CHANNEL" else "GROUP",
            displayName = pin.title,
            pubkeyOrEventId = gid
        )
    } else {
        val pub = pin.pubkey ?: pin.id.removePrefix("user:")
        ReportRequest(
            targetKey = NostrRepository.userFlagKey(pub),
            targetType = "USER",
            displayName = pin.title,
            pubkeyOrEventId = pub
        )
    }
}

@SuppressLint("MissingPermission")
private fun readLastKnownLocation(context: Context): Location? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
    for (p in providers) {
        runCatching {
            lm.getLastKnownLocation(p)?.let { return it }
        }
    }
    return null
}
