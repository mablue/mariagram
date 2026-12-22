package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FrontHand
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.call.CallParticipant
import com.example.call.ConnectionQuality
import com.example.call.FloatingCallReaction
import com.example.data.ProfileEntity
import com.example.nostr.Bech32
import com.example.ui.components.NostrAvatar
import com.example.ui.theme.LocaleHelper
import com.example.ui.theme.MariagramLightPink
import com.example.ui.theme.MariagramMagenta
import com.example.ui.theme.ProvideLocalizedContent
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError
import org.webrtc.EglBase
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoTrack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal val ConferenceDeepBase = Color(0xFF0B081D)
internal val ConferencePlum = Color(0xFF28124A)
internal val ConferenceRose = Color(0xFF511245)
internal val ConferenceIndigo = Color(0xFF172257)
internal val ConferenceAmber = Color(0xFFF5B749)

/** Animated multi-orb aurora mesh backdrop tuned for high-contrast video & audio conferences. */
@Composable
fun AuroraConferenceBackdrop(
    isActiveSpeakerPulsing: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "aurora_mesh")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase"
    )
    val glowPulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = if (isActiveSpeakerPulsing) 1.25f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_glow"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(ConferenceDeepBase, ConferencePlum, Color(0xFF1A0D32))
            )
        )
        val w = size.width
        val h = size.height

        val orb1Center = Offset(
            x = w * (0.28f + 0.14f * cos(phase)),
            y = h * (0.24f + 0.08f * sin(phase * 0.9f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(MariagramMagenta.copy(alpha = 0.34f * glowPulse.coerceAtMost(1.2f)), Color.Transparent),
                center = orb1Center,
                radius = w * 0.68f
            ),
            radius = w * 0.68f,
            center = orb1Center
        )

        val orb2Center = Offset(
            x = w * (0.78f - 0.15f * sin(phase * 0.8f)),
            y = h * (0.42f + 0.11f * cos(phase))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ConferenceIndigo.copy(alpha = 0.56f), Color.Transparent),
                center = orb2Center,
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = orb2Center
        )

        val orb3Center = Offset(
            x = w * (0.50f + 0.18f * sin(phase * 1.1f)),
            y = h * (0.82f + 0.06f * cos(phase * 1.2f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ConferenceRose.copy(alpha = 0.48f), Color.Transparent),
                center = orb3Center,
                radius = w * 0.76f
            ),
            radius = w * 0.76f,
            center = orb3Center
        )
    }
}

/** Hardware-accelerated WebRTC SurfaceViewRenderer wrapper with safe disposal. */
@Composable
fun WebRtcVideoSurface(
    videoTrack: VideoTrack?,
    eglBaseContext: EglBase.Context?,
    mirror: Boolean,
    modifier: Modifier = Modifier,
    isOverlay: Boolean = false
) {
    if (videoTrack == null || eglBaseContext == null) return
    val rendererHolder = remember { arrayOfNulls<SurfaceViewRenderer>(1) }

    DisposableEffect(videoTrack, eglBaseContext) {
        onDispose {
            runCatching {
                val r = rendererHolder[0]
                if (r != null) {
                    videoTrack.removeSink(r)
                    r.release()
                }
                rendererHolder[0] = null
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            SurfaceViewRenderer(ctx).apply {
                runCatching {
                    init(eglBaseContext, null)
                    setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                    setEnableHardwareScaler(true)
                    setMirror(mirror)
                    setZOrderMediaOverlay(isOverlay)
                    videoTrack.addSink(this)
                }
                rendererHolder[0] = this
            }
        },
        update = { view ->
            runCatching {
                view.setMirror(mirror)
                view.setZOrderMediaOverlay(isOverlay)
            }
        }
    )
}

/** Animated concentric speaking glow rings + equalizer bars behind the featured speaker. */
@Composable
fun AudioWaveformHalo(
    isSpeaking: Boolean,
    isRinging: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "voice_halo")
    val ring1 by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isSpeaking || isRinging) 1.38f else 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSpeaking) 750 else 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_ring1"
    )
    val ring2 by transition.animateFloat(
        initialValue = 1.04f,
        targetValue = if (isSpeaking || isRinging) 1.60f else 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSpeaking) 950 else 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_ring2"
    )
    val haloColor = if (isSpeaking) TgOnlineGreen else MariagramMagenta

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (isSpeaking || isRinging) {
            Box(
                modifier = Modifier
                    .size(142.dp)
                    .graphicsLayer {
                        scaleX = ring2
                        scaleY = ring2
                        alpha = 0.22f
                    }
                    .background(haloColor, CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(134.dp)
                    .graphicsLayer {
                        scaleX = ring1
                        scaleY = ring1
                        alpha = 0.34f
                    }
                    .background(haloColor, CircleShape)
            )
        }
        content()
    }
}

/** Compact 7-bar animated equalizer shown below the speaker name while active. */
@Composable
fun VoiceEqualizerBars(
    active: Boolean,
    modifier: Modifier = Modifier,
    barColor: Color = TgOnlineGreen
) {
    val transition = rememberInfiniteTransition(label = "eq_bars")
    val heights = listOf(0.35f, 0.72f, 0.48f, 0.96f, 0.54f, 0.80f, 0.38f)
    val wave by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_wave"
    )
    Row(
        modifier = modifier.height(22.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        heights.forEachIndexed { idx, base ->
            val factor = if (active) {
                (0.35f + 0.65f * ((sin(wave + idx * 0.9f) + 1f) * 0.5f)) * base + 0.16f
            } else 0.18f
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((20f * factor.coerceIn(0.18f, 1f)).dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (active) barColor else Color.White.copy(alpha = 0.35f))
            )
        }
    }
}

/** Live signal strength + RTT latency + direct/TURN route pill. */
@Composable
fun ConnectionQualityPill(
    quality: ConnectionQuality,
    latencyMs: Int?,
    routeLabel: String,
    modifier: Modifier = Modifier
) {
    val (color, activeBars, labelRes) = when (quality) {
        ConnectionQuality.EXCELLENT -> Triple(TgOnlineGreen, 3, R.string.call_quality_excellent)
        ConnectionQuality.GOOD -> Triple(TgOnlineGreen.copy(alpha = 0.85f), 2, R.string.call_quality_good)
        ConnectionQuality.WEAK -> Triple(ConferenceAmber, 1, R.string.call_quality_weak)
        ConnectionQuality.RECONNECTING -> Triple(TgRoseError, 0, R.string.call_quality_reconnecting)
    }
    val routeText = when (routeLabel.lowercase()) {
        "turn" -> stringResource(R.string.call_route_turn)
        "direct" -> stringResource(R.string.call_route_direct)
        else -> ""
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Black.copy(alpha = 0.36f),
        modifier = modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf(5.dp, 8.dp, 12.dp).forEachIndexed { idx, h ->
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(h)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (idx < activeBars) color else Color.White.copy(alpha = 0.25f))
                    )
                }
            }
            Text(
                text = buildString {
                    append(stringResource(labelRes))
                    if (latencyMs != null && latencyMs > 0) {
                        append(" · ")
                        append(LocaleHelper.ltrIsolate("${latencyMs}ms"))
                    }
                    if (routeText.isNotEmpty()) {
                        append(" · ")
                        append(routeText)
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Adaptive glassmorphic participant tile for Grid and Spotlight conference layouts. */
@Composable
fun ConferenceParticipantTile(
    participant: CallParticipant,
    videoTrack: VideoTrack?,
    eglBaseContext: EglBase.Context?,
    mirrorVideo: Boolean,
    modifier: Modifier = Modifier,
    isSpotlightHero: Boolean = false
) {
    val borderColor by animateColorAsState(
        targetValue = when {
            participant.isSpeaking -> TgOnlineGreen
            participant.isHandRaised -> ConferenceAmber
            else -> Color.White.copy(alpha = 0.14f)
        },
        animationSpec = tween(260),
        label = "tile_border"
    )
    val borderWidth = if (participant.isSpeaking || participant.isHandRaised) 2.5.dp else 1.dp

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .border(borderWidth, borderColor, RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF1A1136).copy(alpha = 0.78f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (participant.isCameraOn && videoTrack != null && eglBaseContext != null) {
                WebRtcVideoSurface(
                    videoTrack = videoTrack,
                    eglBaseContext = eglBaseContext,
                    mirror = mirrorVideo,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    (if (participant.isSpeaking) TgOnlineGreen else MariagramMagenta).copy(alpha = 0.22f),
                                    Color(0xFF170F30)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    NostrAvatar(
                        title = participant.displayName,
                        imageUrl = participant.avatarUrl,
                        isGroup = false,
                        seed = participant.pubkey,
                        size = if (isSpotlightHero) 104.dp else 62.dp,
                        avatarJson = participant.avatarJson
                    )
                }
            }

            // Bottom scrim for crisp readability
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)))
                    )
            )

            // Top-end hand raise badge
            if (participant.isHandRaised) {
                Surface(
                    shape = CircleShape,
                    color = ConferenceAmber,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.FrontHand,
                            contentDescription = stringResource(R.string.call_hand_raised_label),
                            tint = ConferenceDeepBase,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Bottom identity + mute/speaking chip
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (participant.isSelf) {
                        "${participant.displayName} (${stringResource(R.string.call_you_label)})"
                    } else {
                        participant.displayName
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (participant.isSpeaking && !participant.isMuted) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = stringResource(R.string.call_speaking_label),
                            tint = TgOnlineGreen,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (participant.isMuted) {
                        Surface(shape = CircleShape, color = TgRoseError.copy(alpha = 0.9f)) {
                            Icon(
                                imageVector = Icons.Filled.MicOff,
                                contentDescription = stringResource(R.string.call_muted_label),
                                tint = Color.White,
                                modifier = Modifier
                                    .padding(3.dp)
                                    .size(12.dp)
                            )
                        }
                    }
                    if (!participant.isCameraOn) {
                        Icon(
                            imageVector = Icons.Filled.VideocamOff,
                            contentDescription = stringResource(R.string.call_camera_off),
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Draggable rounded-corner self-camera preview card with quick flip button. */
@Composable
fun SelfCameraPipCard(
    videoTrack: VideoTrack?,
    eglBaseContext: EglBase.Context?,
    mirror: Boolean,
    onFlipCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Surface(
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX = (offsetX + dragAmount.x).coerceIn(-480f, 160f)
                    offsetY = (offsetY + dragAmount.y).coerceIn(-220f, 520f)
                }
            }
            .size(width = 104.dp, height = 148.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.5.dp, Color.White.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
            .testTag("call_self_pip"),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF1A1038),
        shadowElevation = 10.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (videoTrack != null && eglBaseContext != null) {
                WebRtcVideoSurface(
                    videoTrack = videoTrack,
                    eglBaseContext = eglBaseContext,
                    mirror = mirror,
                    isOverlay = true,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.VideocamOff,
                        contentDescription = stringResource(R.string.call_camera_off),
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            IconButton(
                onClick = onFlipCamera,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .testTag("call_pip_flip_button")
            ) {
                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                    Icon(
                        imageVector = Icons.Filled.Cameraswitch,
                        contentDescription = stringResource(R.string.call_flip_camera),
                        tint = Color.White,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp)
                    )
                }
            }
        }
    }
}

/** Spring-animated rising emoji reactions stream overlay. */
@Composable
fun FloatingReactionsLayer(
    reactions: List<FloatingCallReaction>,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        reactions.forEach { reaction ->
            FloatingReactionItem(reaction = reaction)
        }
    }
}

@Composable
private fun FloatingReactionItem(reaction: FloatingCallReaction) {
    val progress = remember(reaction.id) { Animatable(0f) }
    LaunchedEffect(reaction.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2400, easing = FastOutSlowInEasing)
        )
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .graphicsLayer {
                    val p = progress.value
                    translationX = (reaction.xFraction - 0.5f) * 520f + sin(p * 6f) * 28f
                    translationY = -180f - p * 980f
                    alpha = if (p < 0.7f) 1f else ((1f - p) / 0.3f).coerceIn(0f, 1f)
                    val s = if (p < 0.15f) 0.5f + (p / 0.15f) * 0.75f else 1.25f - p * 0.25f
                    scaleX = s
                    scaleY = s
                }
        ) {
            Text(text = reaction.emoji, fontSize = 36.sp)
            if (reaction.senderName.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = reaction.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

/** Modal sheet displaying active conference members and inviting additional contacts. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConferenceParticipantsSheet(
    appLanguage: String,
    participants: List<CallParticipant>,
    inviteableContacts: List<ProfileEntity>,
    onInviteContact: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF170F30),
        contentColor = Color.White
    ) {
        ProvideLocalizedContent(appLanguage = appLanguage) {
            val activeKeys = remember(participants) { participants.map { it.pubkey }.toSet() }
            val candidates = remember(inviteableContacts, activeKeys) {
                inviteableContacts.filter { it.pubkey !in activeKeys }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = stringResource(R.string.call_participants_title, participants.size),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(participants, key = { "p_${it.pubkey}" }) { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NostrAvatar(
                                title = p.displayName,
                                imageUrl = p.avatarUrl,
                                isGroup = false,
                                seed = p.pubkey,
                                size = 40.dp,
                                avatarJson = p.avatarJson
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (p.isSelf) {
                                        "${p.displayName} (${stringResource(R.string.call_you_label)})"
                                    } else p.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        p.isHandRaised -> stringResource(R.string.call_hand_raised_label)
                                        p.isSpeaking -> stringResource(R.string.call_speaking_label)
                                        p.isMuted -> stringResource(R.string.call_muted_label)
                                        else -> stringResource(R.string.call_quality_excellent)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        p.isHandRaised -> ConferenceAmber
                                        p.isSpeaking -> TgOnlineGreen
                                        else -> MariagramLightPink
                                    }
                                )
                            }
                            if (p.isHandRaised) {
                                Icon(
                                    imageVector = Icons.Filled.FrontHand,
                                    contentDescription = stringResource(R.string.call_hand_raised_label),
                                    tint = ConferenceAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (p.isMuted) {
                                Icon(
                                    imageVector = Icons.Filled.MicOff,
                                    contentDescription = stringResource(R.string.call_muted_label),
                                    tint = TgRoseError,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(6.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.call_invite_more),
                            style = MaterialTheme.typography.titleMedium,
                            color = MariagramLightPink,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (candidates.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.call_no_more_contacts),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    } else {
                        items(candidates, key = { "c_${it.pubkey}" }) { contact ->
                            val cName = contact.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(contact.pubkey)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                NostrAvatar(
                                    title = cName,
                                    imageUrl = contact.picture,
                                    isGroup = false,
                                    seed = contact.pubkey,
                                    size = 38.dp,
                                    avatarJson = contact.avatarJson
                                )
                                Text(
                                    text = cName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                FilledTonalButton(
                                    onClick = { onInviteContact(contact.pubkey) },
                                    modifier = Modifier.testTag("conf_invite_${contact.pubkey.take(8)}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PersonAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.call_invite_action))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
