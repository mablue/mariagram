package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PersonPinCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShareLocation
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.avatar.AvatarConfig
import com.example.avatar.FunnyAvatarCanvas
import com.example.data.MapPin
import com.example.data.NostrRepository
import com.example.data.ProfileEntity
import com.example.nostr.Geohash
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportRequest
import com.example.ui.components.TagPillRow
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class MapFilter(val label: String) {
    ALL("All"),
    USERS("People"),
    GROUPS("Groups"),
    CHANNELS("Channels")
}

private const val MAX_FULL_AVATAR_PINS = 28
private const val MAX_NEARBY_STRIP_ITEMS = 60

// Simplified realistic world continent outlines as (lon, lat) lists
private val WORLD_LANDMASSES: List<List<Pair<Double, Double>>> = listOf(
    // North America
    listOf(
        -168.0 to 65.5, -158.0 to 71.0, -135.0 to 69.5, -110.0 to 72.0, -82.0 to 70.0,
        -64.0 to 62.0, -55.0 to 52.0, -66.0 to 44.0, -75.0 to 35.0, -81.0 to 25.0,
        -83.0 to 30.0, -97.0 to 26.0, -90.0 to 21.0, -84.0 to 10.0, -78.0 to 8.0,
        -85.0 to 11.0, -93.0 to 15.0, -105.0 to 20.0, -112.0 to 30.0, -122.0 to 37.0,
        -125.0 to 49.0, -138.0 to 59.0, -155.0 to 58.0, -165.0 to 60.0
    ),
    // Greenland
    listOf(
        -52.0 to 60.0, -42.0 to 60.0, -22.0 to 70.0, -18.0 to 81.0, -48.0 to 83.0,
        -68.0 to 77.0, -54.0 to 68.0
    ),
    // South America
    listOf(
        -78.0 to 9.0, -71.0 to 12.0, -60.0 to 8.0, -50.0 to 1.0, -35.0 to -6.0,
        -38.0 to -14.0, -41.0 to -22.0, -52.0 to -33.0, -62.0 to -40.0, -67.0 to -55.0,
        -74.0 to -53.0, -73.0 to -42.0, -71.0 to -30.0, -70.0 to -18.0, -81.0 to -5.0,
        -79.0 to 2.0
    ),
    // Europe
    listOf(
        -9.5 to 37.0, -9.0 to 43.0, -2.0 to 43.5, -5.0 to 48.5, 2.0 to 51.0,
        8.5 to 54.0, 10.0 to 58.0, 5.0 to 61.0, 15.0 to 69.0, 28.0 to 71.0,
        42.0 to 67.0, 58.0 to 69.0, 60.0 to 55.0, 46.0 to 46.0, 38.0 to 45.0,
        29.0 to 41.0, 23.0 to 37.0, 16.0 to 38.0, 12.0 to 43.0, 5.0 to 43.5,
        -5.0 to 36.0
    ),
    // UK & Ireland
    listOf(-6.0 to 50.0, 1.5 to 51.2, 1.0 to 53.0, -2.0 to 57.5, -6.0 to 58.0, -6.5 to 54.0),
    // Africa
    listOf(
        -17.0 to 15.0, -13.0 to 28.0, -5.5 to 35.8, 10.0 to 37.0, 25.0 to 31.5,
        32.5 to 31.2, 43.0 to 12.5, 51.2 to 11.8, 45.0 to 2.0, 40.5 to -10.5,
        35.0 to -24.0, 28.0 to -33.0, 18.4 to -34.4, 15.0 to -26.0, 12.0 to -15.0,
        9.0 to 4.0, 2.0 to 6.0, -8.0 to 4.5, -15.0 to 10.5
    ),
    // Madagascar
    listOf(44.0 to -25.0, 47.0 to -25.0, 50.0 to -15.0, 49.0 to -12.0, 44.5 to -17.0),
    // Asia
    listOf(
        29.0 to 41.0, 46.0 to 46.0, 60.0 to 55.0, 60.0 to 69.0, 90.0 to 74.0,
        135.0 to 71.0, 175.0 to 66.0, 162.0 to 55.0, 142.0 to 53.0, 132.0 to 42.5,
        127.0 to 35.0, 121.0 to 31.0, 114.0 to 22.2, 109.0 to 13.0, 103.8 to 1.3,
        98.0 to 8.0, 92.0 to 21.0, 80.0 to 10.0, 77.5 to 8.1, 72.8 to 19.0,
        67.0 to 24.8, 56.0 to 26.0, 58.0 to 22.0, 44.0 to 13.0, 35.0 to 29.5,
        35.5 to 36.8
    ),
    // Japan
    listOf(130.5 to 31.5, 135.0 to 34.5, 141.0 to 38.0, 145.0 to 44.0, 140.0 to 43.0, 137.0 to 37.0, 131.0 to 34.0),
    // Indonesia / Borneo / Sumatra
    listOf(95.5 to 5.5, 105.5 to -6.0, 114.0 to -8.0, 118.0 to 1.0, 111.0 to 2.0, 103.5 to 1.0),
    // Australia
    listOf(
        114.0 to -22.0, 122.0 to -17.0, 131.0 to -12.0, 136.5 to -12.5, 142.5 to -10.8,
        149.0 to -20.0, 153.5 to -28.0, 150.0 to -37.5, 141.0 to -38.4, 131.0 to -31.8,
        121.0 to -34.0, 115.0 to -34.2, 113.5 to -26.0
    ),
    // New Zealand
    listOf(166.5 to -46.0, 173.0 to -41.0, 178.0 to -37.5, 174.5 to -35.0, 170.0 to -42.5)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldMapScreen(
    selfProfile: ProfileEntity?,
    mapPins: List<MapPin>,
    userLocation: Pair<Double, Double>?,
    pendingFocus: Pair<Double, Double>?,
    hideReportedDefault: Boolean,
    onClearFocus: () -> Unit,
    onUpdateViewportLocation: (Double, Double) -> Unit,
    onBroadcastLocation: (Double, Double, String, String) -> Unit,
    onCreateLocalGroup: (String, Double, Double, String) -> Unit,
    onOpenMapPin: (MapPin) -> Unit,
    onReportTarget: (String, String, String, String, String, Boolean) -> Unit
) {
    val tg = LocalTelegramColors.current
    val context = LocalContext.current
    val density = LocalDensity.current

    var zoom by remember { mutableFloatStateOf(1.6f) }
    var centerLon by remember { mutableFloatStateOf(userLocation?.second?.toFloat() ?: 12f) }
    var centerLat by remember { mutableFloatStateOf(userLocation?.first?.toFloat() ?: 26f) }
    var activeFilter by remember { mutableStateOf(MapFilter.ALL) }
    var selectedTagFilter by remember { mutableStateOf<String?>(null) }
    var selectedPin by remember { mutableStateOf<MapPin?>(null) }
    var selectedCluster by remember { mutableStateOf<MapCluster?>(null) }
    var reportRequest by remember { mutableStateOf<ReportRequest?>(null) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showBroadcastDialog by remember { mutableStateOf(false) }
    var locationDeniedHint by remember { mutableStateOf(false) }

    LaunchedEffect(pendingFocus) {
        if (pendingFocus != null) {
            centerLat = pendingFocus.first.toFloat()
            centerLon = pendingFocus.second.toFloat()
            zoom = 6.5f
            onClearFocus()
        }
    }

    fun fetchLastKnownGps() {
        val loc = readLastKnownLocation(context)
        if (loc != null) {
            centerLat = loc.latitude.toFloat()
            centerLon = loc.longitude.toFloat()
            zoom = 5.5f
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

    val availableMapTags = remember(mapPins) {
        val counts = LinkedHashMap<String, Int>()
        mapPins.forEach { p ->
            p.tags.forEach { t ->
                counts[t] = (counts[t] ?: 0) + 1
            }
        }
        counts.entries.sortedByDescending { it.value }.take(16).map { it.key to it.value }
    }

    val filteredPins = remember(mapPins, activeFilter, selectedTagFilter) {
        val byType = when (activeFilter) {
            MapFilter.ALL -> mapPins
            MapFilter.USERS -> mapPins.filter { !it.isGroup }
            MapFilter.GROUPS -> mapPins.filter { it.isGroup && !it.isChannel }
            MapFilter.CHANNELS -> mapPins.filter { it.isChannel }
        }
        val tag = selectedTagFilter
        if (tag.isNullOrBlank()) byType
        else byType.filter { pin -> pin.tags.any { it.equals(tag, ignoreCase = true) } }
    }

    val sortedNearby = remember(filteredPins, userLocation, centerLat, centerLon) {
        val refLat = userLocation?.first ?: centerLat.toDouble()
        val refLon = userLocation?.second ?: centerLon.toDouble()
        filteredPins.sortedBy { Geohash.distanceKm(refLat, refLon, it.lat, it.lon) }
    }

    val pulse = rememberInfiniteTransition(label = "radar")
    val radarScale by pulse.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Restart),
        label = "radarScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tg.groupedBg)
    ) {
        // Filter Chips + Broadcast / New Local Group Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(tg.windowBg)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MapFilter.entries.forEach { f ->
                FilterChip(
                    selected = activeFilter == f,
                    onClick = { activeFilter = f },
                    label = { Text(f.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TgBlue,
                        selectedLabelColor = Color.White
                    )
                )
            }
            FilterChip(
                selected = false,
                onClick = { showBroadcastDialog = true },
                leadingIcon = { Icon(Icons.Filled.ShareLocation, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Share My Pin") }
            )
            FilterChip(
                selected = false,
                onClick = { showCreateGroupDialog = true },
                leadingIcon = { Icon(Icons.Filled.AddLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Local Group Here") }
            )
        }

        // Dynamic #Tag Filter Strip on Map
        if (availableMapTags.isNotEmpty() || selectedTagFilter != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tg.windowBg)
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectedTagFilter != null) {
                    FilterChip(
                        selected = true,
                        onClick = { selectedTagFilter = null },
                        leadingIcon = { Icon(Icons.Filled.Close, contentDescription = "Clear tag", modifier = Modifier.size(14.dp)) },
                        label = { Text("#$selectedTagFilter") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TgBlue,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                availableMapTags.forEach { (tag, count) ->
                    val isSelected = selectedTagFilter.equals(tag, ignoreCase = true)
                    if (!isSelected) {
                        FilterChip(
                            selected = false,
                            onClick = { selectedTagFilter = tag },
                            leadingIcon = { Icon(Icons.Filled.Tag, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            label = { Text("$tag ($count)") }
                        )
                    }
                }
            }
        }

        if (locationDeniedHint) {
            Surface(
                color = tg.accent.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "GPS permission declined — pan & tap anywhere on the map to set your position.",
                    style = MaterialTheme.typography.labelSmall,
                    color = tg.accent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // Interactive World Map Canvas with Big-Data Spatial Grid Clustering
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val mapW = with(density) { maxWidth.toPx() }
            val mapH = with(density) { maxHeight.toPx() }
            val baseCellPx = with(density) { 68.dp.toPx() }

            fun projectX(lon: Double): Float {
                val baseW = mapW * zoom
                val norm = ((lon + 180.0) / 360.0).toFloat()
                val centerNorm = ((centerLon + 180.0) / 360.0).toFloat()
                return mapW / 2f + (norm - centerNorm) * baseW
            }

            fun projectY(lat: Double): Float {
                val baseH = mapH * zoom
                val norm = ((90.0 - lat) / 180.0).toFloat()
                val centerNorm = ((90.0 - centerLat) / 180.0).toFloat()
                return mapH / 2f + (norm - centerNorm) * baseH
            }

            fun unproject(px: Float, py: Float): Pair<Double, Double> {
                val baseW = mapW * zoom
                val baseH = mapH * zoom
                val centerNormX = ((centerLon + 180.0) / 360.0)
                val centerNormY = ((90.0 - centerLat) / 180.0)
                val normX = centerNormX + (px - mapW / 2f) / baseW
                val normY = centerNormY + (py - mapH / 2f) / baseH
                val lon = (normX * 360.0 - 180.0).coerceIn(-180.0, 180.0)
                val lat = (90.0 - normY * 180.0).coerceIn(-85.0, 85.0)
                return lat to lon
            }

            val clusters = remember(filteredPins, mapW, mapH, zoom, centerLat, centerLon, baseCellPx) {
                MapClusterEngine.computeClusters(
                    pins = filteredPins,
                    mapW = mapW,
                    mapH = mapH,
                    zoom = zoom,
                    centerLat = centerLat,
                    centerLon = centerLon,
                    baseCellPx = baseCellPx
                )
            }

            val oceanColors = if (tg.isDark) {
                listOf(Color(0xFF0A1626), Color(0xFF10243C))
            } else {
                listOf(Color(0xFFCDE6F5), Color(0xFFB5D8EF))
            }
            val landColor = if (tg.isDark) Color(0xFF1F3852) else Color(0xFFE7F0DA)
            val landStroke = if (tg.isDark) Color(0xFF34597E) else Color(0xFF9AB98B)
            val gridColor = if (tg.isDark) Color(0xFF1B3049) else Color(0xFFA2CAE3)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(oceanColors))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val nextZoom = (zoom * gestureZoom).coerceIn(1.0f, 22.0f)
                            val degPerPxLon = 360.0f / (mapW * nextZoom)
                            val degPerPxLat = 180.0f / (mapH * nextZoom)
                            zoom = nextZoom
                            centerLon = (centerLon - pan.x * degPerPxLon).coerceIn(-180f, 180f)
                            centerLat = (centerLat + pan.y * degPerPxLat).coerceIn(-75f, 75f)
                        }
                    }
                    .pointerInput(zoom, centerLat, centerLon) {
                        detectTapGestures { offset ->
                            val (tLat, tLon) = unproject(offset.x, offset.y)
                            onUpdateViewportLocation(tLat, tLon)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Lat/Lon Graticule
                    val step = if (zoom >= 6f) 10 else 30
                    for (lon in -150..150 step step) {
                        val x = projectX(lon.toDouble())
                        if (x in -20f..(size.width + 20f)) {
                            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1f)
                        }
                    }
                    for (lat in -60..60 step step) {
                        val y = projectY(lat.toDouble())
                        if (y in -20f..(size.height + 20f)) {
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
                        }
                    }

                    // Continents
                    WORLD_LANDMASSES.forEach { poly ->
                        val path = Path()
                        poly.forEachIndexed { idx, (lon, lat) ->
                            val x = projectX(lon)
                            val y = projectY(lat)
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        path.close()
                        drawPath(path, color = landColor)
                        drawPath(path, color = landStroke, style = Stroke(width = 1.5f))
                    }

                    // Radar Pulse on User / Focus Location
                    val activeLat = userLocation?.first ?: centerLat.toDouble()
                    val activeLon = userLocation?.second ?: centerLon.toDouble()
                    val ux = projectX(activeLon)
                    val uy = projectY(activeLat)
                    drawCircle(
                        color = TgBlue.copy(alpha = (1f - radarScale) * 0.45f),
                        radius = 48.dp.toPx() * radarScale,
                        center = Offset(ux, uy)
                    )
                    drawCircle(
                        color = TgBlue,
                        radius = 6.dp.toPx(),
                        center = Offset(ux, uy)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 6.dp.toPx(),
                        center = Offset(ux, uy),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                // Render Clustered & Individual Map Markers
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
                                        (px - with(density) { 36.dp.toPx() }).roundToInt(),
                                        (py - with(density) { 30.dp.toPx() }).roundToInt()
                                    )
                                }
                                .clickable {
                                    if (zoom < 14f && hasSpread) {
                                        centerLat = cluster.centroidLat.toFloat()
                                        centerLon = cluster.centroidLon.toFloat()
                                        zoom = (zoom * 1.95f).coerceAtMost(20f)
                                        onUpdateViewportLocation(cluster.centroidLat, cluster.centroidLon)
                                    } else {
                                        selectedCluster = cluster
                                    }
                                }
                                .testTag("map_cluster_${cluster.id}")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Surface(
                                    color = TgBlue,
                                    shape = RoundedCornerShape(999.dp),
                                    shadowElevation = 6.dp,
                                    modifier = Modifier
                                        .border(2.dp, Color.White, RoundedCornerShape(999.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                                Surface(
                                    color = tg.cardBg.copy(alpha = 0.94f),
                                    shape = RoundedCornerShape(8.dp),
                                    shadowElevation = 2.dp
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
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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

                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (px - with(density) { 28.dp.toPx() }).roundToInt(),
                                        (py - with(density) { 46.dp.toPx() }).roundToInt()
                                    )
                                }
                                .clickable { selectedPin = pin }
                                .testTag("map_pin_${pin.id}")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                when {
                                    pin.isChannel -> {
                                        Surface(
                                            color = Color(0xFF8E44AD),
                                            shape = CircleShape,
                                            shadowElevation = 4.dp,
                                            modifier = Modifier
                                                .size(38.dp)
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
                                            shadowElevation = 4.dp,
                                            modifier = Modifier
                                                .size(38.dp)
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
                                                .background(tg.cardBg.copy(alpha = 0.85f))
                                                .border(1.5.dp, TgOnlineGreen, RoundedCornerShape(14.dp)),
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
                                        // Lightweight marker when > MAX_FULL_AVATAR_PINS unclustered avatars are simultaneously visible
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
                                Surface(
                                    color = tg.cardBg.copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(8.dp),
                                    shadowElevation = 2.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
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
                                        if (pin.tags.isNotEmpty()) {
                                            Text(
                                                text = pin.tags.take(2).joinToString(" ") { "#$it" },
                                                fontSize = 9.sp,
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

                // Current Center Coordinates, Zoom & Visible Cluster Stats Pill
                val currentGh = remember(centerLat, centerLon) {
                    Geohash.encode(centerLat.toDouble(), centerLon.toDouble(), precision = 5)
                }
                Surface(
                    color = tg.cardBg.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Explore, contentDescription = null, tint = tg.accent, modifier = Modifier.size(16.dp))
                        Text(
                            text = "$currentGh • ${"%.1f".format(zoom)}x • ${filteredPins.size} pins",
                            style = MaterialTheme.typography.labelSmall,
                            color = tg.textPrimary
                        )
                    }
                }

                // Zoom & GPS Controls
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = tg.cardBg.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(14.dp),
                        shadowElevation = 4.dp
                    ) {
                        Column {
                            IconButton(
                                onClick = { zoom = (zoom * 1.45f).coerceAtMost(22f) },
                                modifier = Modifier.testTag("map_zoom_in")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = tg.textPrimary)
                            }
                            IconButton(
                                onClick = { zoom = (zoom / 1.45f).coerceAtLeast(1f) },
                                modifier = Modifier.testTag("map_zoom_out")
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = tg.textPrimary)
                            }
                        }
                    }
                    Surface(
                        color = TgBlue,
                        shape = CircleShape,
                        shadowElevation = 4.dp
                    ) {
                        IconButton(onClick = { requestOrCenterGps() }) {
                            Icon(Icons.Filled.MyLocation, contentDescription = "My GPS location", tint = Color.White)
                        }
                    }
                }
            }
        }

        // Bottom Strip: Nearby & Active Map Rooms / People (Bounded for Big Data)
        Surface(
            color = tg.windowBg,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 86.dp)
        ) {
            Column(modifier = Modifier.padding(vertical = 10.dp)) {
                val stripPins = remember(sortedNearby) { sortedNearby.take(MAX_NEARBY_STRIP_ITEMS) }
                Text(
                    text = when {
                        sortedNearby.isEmpty() -> "TAP MAP OR SHARE PIN TO DISCOVER NEARBY"
                        sortedNearby.size > MAX_NEARBY_STRIP_ITEMS -> "NEARBY TOP $MAX_NEARBY_STRIP_ITEMS OF ${sortedNearby.size} PINS"
                        else -> "NEARBY GROUPS & PEOPLE (${sortedNearby.size})"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = tg.accent,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
                if (stripPins.isEmpty()) {
                    Text(
                        text = "No geohash users or local groups match the current filter. Tap 'Local Group Here' or 'Share My Pin' above!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tg.textSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(stripPins, key = { it.id }) { pin ->
                            val refLat = userLocation?.first ?: centerLat.toDouble()
                            val refLon = userLocation?.second ?: centerLon.toDouble()
                            val dist = Geohash.formatDistance(Geohash.distanceKm(refLat, refLon, pin.lat, pin.lon))
                            Surface(
                                onClick = { selectedPin = pin },
                                color = tg.cardBg,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .width(205.dp)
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

    // Cluster Inspector Sheet (shows all merged users/groups/tags when tapped at high zoom or co-located)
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
                            text = "${cluster.pins.size} Merged Pins in Area",
                            style = MaterialTheme.typography.titleLarge,
                            color = tg.textPrimary
                        )
                        Text(
                            text = "${cluster.userCount} people • ${cluster.groupCount} groups • ${cluster.channelCount} channels",
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            centerLat = cluster.centroidLat.toFloat()
                            centerLon = cluster.centroidLon.toFloat()
                            zoom = (zoom * 1.8f).coerceAtMost(22f)
                            selectedCluster = null
                        }
                    ) {
                        Icon(Icons.Filled.ZoomIn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Zoom In")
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
        val refLat = userLocation?.first ?: centerLat.toDouble()
        val refLon = userLocation?.second ?: centerLon.toDouble()
        val dist = Geohash.formatDistance(Geohash.distanceKm(refLat, refLon, pin.lat, pin.lon))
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
                    text = "$dist • Geohash ${pin.geohash}",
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
                Spacer(Modifier.height(16.dp))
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
                            when {
                                pin.isChannel -> "Join Channel"
                                pin.isGroup -> "Join Group"
                                else -> "Message"
                            }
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
                        Icon(Icons.Filled.Flag, contentDescription = "Report", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Report")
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
        val lat = userLocation?.first ?: centerLat.toDouble()
        val lon = userLocation?.second ?: centerLon.toDouble()
        val gh = Geohash.encode(lat, lon, 5)
        AlertDialog(
            onDismissRequest = { showBroadcastDialog = false },
            title = { Text("Share Pin on World Map") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Publishes your geohash ($gh) and full-body avatar to Nostr relays so nearby users can see you.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Status / greeting (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tagsInput,
                        onValueChange = { tagsInput = it },
                        label = { Text("Your tags (optional)") },
                        placeholder = { Text("#nostr, #coffee, #dev") },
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
                    Text("Broadcast")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBroadcastDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCreateGroupDialog) {
        var title by remember { mutableStateOf("") }
        var tagsInput by remember { mutableStateOf("") }
        val lat = userLocation?.first ?: centerLat.toDouble()
        val lon = userLocation?.second ?: centerLon.toDouble()
        val gh = Geohash.encode(lat, lon, 5)
        AlertDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            title = { Text("Create Location-Based Group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Pins a public NIP-29 group at geohash $gh (${"%.2f".format(lat)}, ${"%.2f".format(lon)}).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Local group name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tagsInput,
                        onValueChange = { tagsInput = it },
                        label = { Text("Group tags (optional)") },
                        placeholder = { Text("#meetup, #local, #gaming") },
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
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateGroupDialog = false }) { Text("Cancel") }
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
