package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FrontHand
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.call.ActiveCallState
import com.example.call.CallParticipant
import com.example.call.CallPhase
import com.example.call.ConferenceLayoutMode
import com.example.data.ProfileEntity
import com.example.ui.components.NostrAvatar
import com.example.ui.theme.LocaleHelper
import com.example.ui.theme.MariagramLightPink
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError
import org.webrtc.EglBase
import org.webrtc.VideoTrack
import java.util.Locale

private val QUICK_CALL_REACTIONS = listOf("❤️", "👏", "🔥", "😂", "👍", "🎉")

@Composable
fun AudioCallOverlay(
    callState: ActiveCallState,
    nowSec: Long,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onHangup: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    appLanguage: String = "system",
    eglBaseContext: EglBase.Context? = null,
    localVideoTrack: VideoTrack? = null,
    remoteVideoTrack: VideoTrack? = null,
    inviteableContacts: List<ProfileEntity> = emptyList(),
    onToggleCamera: () -> Unit = {},
    onSwitchCamera: () -> Unit = {},
    onToggleHandRaise: () -> Unit = {},
    onToggleLayoutMode: () -> Unit = {},
    onSendReaction: (String) -> Unit = {},
    onInviteParticipant: (String) -> Unit = {}
) {
    if (!callState.isVisible) return

    val context = LocalContext.current
    var showReactionBar by remember { mutableStateOf(false) }
    var showParticipantsSheet by remember { mutableStateOf(false) }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onToggleCamera()
    }

    val handleCameraToggle: () -> Unit = {
        if (callState.isCameraOn) {
            onToggleCamera()
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) onToggleCamera() else cameraPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val elapsedSec = if (callState.phase == CallPhase.ACTIVE && callState.connectedAtSec > 0L) {
        (nowSec - callState.connectedAtSec).coerceAtLeast(0L)
    } else 0L
    val elapsedText = String.format(Locale.US, "%d:%02d", elapsedSec / 60L, elapsedSec % 60L)

    val displayParticipants = remember(callState) {
        if (callState.participants.isNotEmpty()) callState.participants
        else listOf(
            CallParticipant(
                pubkey = callState.peerPubkey.ifBlank { "peer" },
                displayName = callState.peerName.ifBlank { callState.peerPubkey.take(12) },
                avatarUrl = callState.peerAvatarUrl,
                avatarJson = callState.peerAvatarJson,
                isSelf = false,
                isCameraOn = callState.remoteVideoAvailable,
                isConnected = callState.phase == CallPhase.ACTIVE,
                quality = callState.connectionQuality
            )
        )
    }

    val showConferenceStage = callState.isGroupConference || displayParticipants.size > 2
    val hasActiveSpeaker = displayParticipants.any { it.isSpeaking }
    val remoteVideoLive = callState.remoteVideoAvailable && remoteVideoTrack != null && eglBaseContext != null
    val localVideoLive = callState.isCameraOn && localVideoTrack != null && eglBaseContext != null

    Dialog(
        onDismissRequest = { /* Keep active call screen open until user hangs up/declines */ },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("audio_call_overlay")
        ) {
            // 1. Live animated Aurora Mesh Backdrop
            AuroraConferenceBackdrop(isActiveSpeakerPulsing = hasActiveSpeaker)

            // 2. Full-bleed remote video for 1-on-1 video calls
            if (!showConferenceStage && remoteVideoLive) {
                WebRtcVideoSurface(
                    videoTrack = remoteVideoTrack,
                    eglBaseContext = eglBaseContext,
                    mirror = false,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.45f),
                                    Color.Transparent,
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.65f)
                                )
                            )
                        )
                )
            }

            // 3. Center Stage (1-on-1 Hero OR Adaptive Conference Grid / Spotlight)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(top = 74.dp, bottom = 128.dp, start = 16.dp, end = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (showConferenceStage) {
                    ConferenceStage(
                        participants = displayParticipants,
                        layoutMode = callState.layoutMode,
                        activeSpeakerPubkey = callState.activeSpeakerPubkey,
                        eglBaseContext = eglBaseContext,
                        localVideoTrack = localVideoTrack,
                        remoteVideoTrack = remoteVideoTrack,
                        isFrontCamera = callState.isFrontCamera,
                        peerPubkey = callState.peerPubkey
                    )
                } else if (!remoteVideoLive) {
                    OneOnOneHeroStage(
                        callState = callState,
                        elapsedText = elapsedText,
                        isSpeaking = hasActiveSpeaker
                    )
                }
            }

            // 4. Draggable Self-Camera PiP card (when camera on in 1-on-1 or spotlight)
            if (localVideoLive && (!showConferenceStage || callState.layoutMode == ConferenceLayoutMode.SPOTLIGHT)) {
                SelfCameraPipCard(
                    videoTrack = localVideoTrack,
                    eglBaseContext = eglBaseContext,
                    mirror = callState.isFrontCamera,
                    onFlipCamera = onSwitchCamera,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 76.dp, end = 16.dp)
                )
            }

            // 5. Floating Emoji Reactions Stream
            FloatingReactionsLayer(
                reactions = callState.activeReactions,
                modifier = Modifier.fillMaxSize()
            )

            // 6. Top Frosted-Glass Control Header
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.36f),
                        modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MariagramLightPink,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = when {
                                    callState.isGroupConference -> stringResource(R.string.call_conference_encrypted_badge)
                                    callState.isVideoCall || remoteVideoLive -> stringResource(R.string.call_video_encrypted_badge)
                                    else -> stringResource(R.string.call_encrypted_badge)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (showConferenceStage) {
                            IconButton(
                                onClick = onToggleLayoutMode,
                                modifier = Modifier.testTag("call_layout_toggle_button")
                            ) {
                                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.38f)) {
                                    Icon(
                                        imageVector = if (callState.layoutMode == ConferenceLayoutMode.GRID) {
                                            Icons.Filled.ViewAgenda
                                        } else {
                                            Icons.Filled.GridView
                                        },
                                        contentDescription = if (callState.layoutMode == ConferenceLayoutMode.GRID) {
                                            stringResource(R.string.call_layout_spotlight)
                                        } else {
                                            stringResource(R.string.call_layout_grid)
                                        },
                                        tint = Color.White,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .size(20.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { showParticipantsSheet = true },
                            modifier = Modifier.testTag("call_participants_button")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.38f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Groups,
                                        contentDescription = stringResource(R.string.call_participants),
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = LocaleHelper.ltrIsolate(displayParticipants.size.toString()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Second row: Live speed/quality pill + timer (when active/connecting)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (callState.phase == CallPhase.ACTIVE || callState.phase == CallPhase.CONNECTING) {
                        ConnectionQualityPill(
                            quality = callState.connectionQuality,
                            latencyMs = callState.latencyMs,
                            routeLabel = callState.relayRouteLabel
                        )
                    }
                    if (callState.phase == CallPhase.ACTIVE && (remoteVideoLive || showConferenceStage)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = TgOnlineGreen.copy(alpha = 0.22f),
                            modifier = Modifier.border(1.dp, TgOnlineGreen.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                        ) {
                            Text(
                                text = LocaleHelper.ltrIsolate(elapsedText),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // 7. Quick Reactions Picker Strip (expandable above bottom dock)
            AnimatedVisibility(
                visible = showReactionBar && callState.phase == CallPhase.ACTIVE,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 114.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF1E133D).copy(alpha = 0.92f),
                    shadowElevation = 12.dp,
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        QUICK_CALL_REACTIONS.forEach { emoji ->
                            IconButton(
                                onClick = {
                                    onSendReaction(emoji)
                                    showReactionBar = false
                                },
                                modifier = Modifier.testTag("call_react_$emoji")
                            ) {
                                Text(text = emoji, fontSize = 24.sp)
                            }
                        }
                    }
                }
            }

            // 8. Frosted-Glass Floating Bottom Control Dock
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = Color(0xFF140C2B).copy(alpha = 0.78f),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(30.dp))
                ) {
                    if (callState.phase == CallPhase.INCOMING_RINGING) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DockActionButton(
                                icon = Icons.Filled.CallEnd,
                                label = stringResource(R.string.call_decline),
                                bgColor = TgRoseError,
                                onClick = onDecline,
                                tag = "call_decline_button",
                                buttonSize = 62
                            )
                            DockActionButton(
                                icon = if (callState.isVideoCall) Icons.Filled.Videocam else Icons.Filled.Call,
                                label = stringResource(R.string.call_accept),
                                bgColor = TgOnlineGreen,
                                onClick = onAccept,
                                tag = "call_accept_button",
                                buttonSize = 62
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DockActionButton(
                                icon = if (callState.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                label = if (callState.isMuted) stringResource(R.string.call_unmute) else stringResource(R.string.call_mute),
                                bgColor = if (callState.isMuted) Color.White else Color.White.copy(alpha = 0.14f),
                                tint = if (callState.isMuted) ConferenceDeepBase else Color.White,
                                onClick = onToggleMute,
                                tag = "call_mute_button"
                            )
                            DockActionButton(
                                icon = if (callState.isCameraOn) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                                label = if (callState.isCameraOn) stringResource(R.string.call_camera_off) else stringResource(R.string.call_camera_on),
                                bgColor = if (callState.isCameraOn) Color.White else Color.White.copy(alpha = 0.14f),
                                tint = if (callState.isCameraOn) ConferenceDeepBase else Color.White,
                                onClick = handleCameraToggle,
                                tag = "call_camera_button"
                            )
                            DockActionButton(
                                icon = if (callState.isCameraOn) Icons.Filled.Cameraswitch else Icons.AutoMirrored.Filled.VolumeUp,
                                label = if (callState.isCameraOn) stringResource(R.string.call_flip_camera)
                                else if (callState.isSpeakerOn) stringResource(R.string.call_earpiece)
                                else stringResource(R.string.call_speaker),
                                bgColor = if (!callState.isCameraOn && callState.isSpeakerOn) Color.White else Color.White.copy(alpha = 0.14f),
                                tint = if (!callState.isCameraOn && callState.isSpeakerOn) ConferenceDeepBase else Color.White,
                                onClick = { if (callState.isCameraOn) onSwitchCamera() else onToggleSpeaker() },
                                tag = if (callState.isCameraOn) "call_flip_button" else "call_speaker_button"
                            )
                            DockActionButton(
                                icon = Icons.Filled.FrontHand,
                                label = if (callState.isHandRaised) stringResource(R.string.call_hand_lower) else stringResource(R.string.call_hand_raise),
                                bgColor = if (callState.isHandRaised) ConferenceAmber else Color.White.copy(alpha = 0.14f),
                                tint = if (callState.isHandRaised) ConferenceDeepBase else Color.White,
                                onClick = onToggleHandRaise,
                                tag = "call_hand_button"
                            )
                            DockActionButton(
                                icon = Icons.Filled.SentimentSatisfiedAlt,
                                label = stringResource(R.string.call_reactions),
                                bgColor = if (showReactionBar) MariagramLightPink else Color.White.copy(alpha = 0.14f),
                                tint = if (showReactionBar) ConferenceDeepBase else Color.White,
                                onClick = { showReactionBar = !showReactionBar },
                                tag = "call_reactions_button"
                            )
                            DockActionButton(
                                icon = Icons.Filled.CallEnd,
                                label = if (callState.phase == CallPhase.ENDED) stringResource(R.string.call_close) else stringResource(R.string.call_end),
                                bgColor = TgRoseError,
                                onClick = onHangup,
                                tag = "call_hangup_button",
                                buttonSize = 56
                            )
                        }
                    }
                }
            }
        }
    }

    if (showParticipantsSheet) {
        ConferenceParticipantsSheet(
            appLanguage = appLanguage,
            participants = displayParticipants,
            inviteableContacts = inviteableContacts,
            onInviteContact = onInviteParticipant,
            onDismiss = { showParticipantsSheet = false }
        )
    }
}

@Composable
private fun OneOnOneHeroStage(
    callState: ActiveCallState,
    elapsedText: String,
    isSpeaking: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AudioWaveformHalo(
            isSpeaking = isSpeaking && callState.phase == CallPhase.ACTIVE,
            isRinging = callState.phase == CallPhase.INCOMING_RINGING || callState.phase == CallPhase.OUTGOING_RINGING
        ) {
            NostrAvatar(
                title = callState.peerName.ifBlank { stringResource(R.string.call_peer_default) },
                imageUrl = callState.peerAvatarUrl,
                isGroup = callState.isGroupConference,
                seed = callState.peerPubkey,
                size = 128.dp,
                avatarJson = callState.peerAvatarJson
            )
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = callState.roomTitle.ifBlank {
                callState.peerName.ifBlank { callState.peerPubkey.take(12) }
            },
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = when (callState.phase) {
                CallPhase.INCOMING_RINGING -> when {
                    callState.isGroupConference -> stringResource(R.string.call_incoming_conference)
                    callState.isVideoCall -> stringResource(R.string.call_incoming_video)
                    else -> stringResource(R.string.call_incoming)
                }
                CallPhase.OUTGOING_RINGING -> stringResource(R.string.call_ringing)
                CallPhase.CONNECTING -> if (callState.isVideoCall) {
                    stringResource(R.string.call_connecting_video)
                } else {
                    stringResource(R.string.call_connecting)
                }
                CallPhase.ACTIVE -> LocaleHelper.ltrIsolate(elapsedText)
                CallPhase.ENDED -> callState.statusText.ifBlank { stringResource(R.string.call_ended) }
                CallPhase.IDLE -> ""
            },
            style = MaterialTheme.typography.titleMedium,
            color = if (callState.phase == CallPhase.ACTIVE) TgOnlineGreen else MariagramLightPink,
            fontWeight = FontWeight.SemiBold
        )

        if (callState.phase == CallPhase.ACTIVE) {
            VoiceEqualizerBars(active = isSpeaking)
        }

        if (!callState.errorText.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TgRoseError.copy(alpha = 0.25f),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Text(
                    text = callState.errorText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun ConferenceStage(
    participants: List<CallParticipant>,
    layoutMode: ConferenceLayoutMode,
    activeSpeakerPubkey: String?,
    eglBaseContext: EglBase.Context?,
    localVideoTrack: VideoTrack?,
    remoteVideoTrack: VideoTrack?,
    isFrontCamera: Boolean,
    peerPubkey: String
) {
    if (layoutMode == ConferenceLayoutMode.SPOTLIGHT && participants.isNotEmpty()) {
        val hero = participants.firstOrNull { it.pubkey == activeSpeakerPubkey }
            ?: participants.firstOrNull { !it.isSelf && it.isSpeaking }
            ?: participants.firstOrNull { !it.isSelf }
            ?: participants.first()
        val others = participants.filter { it.pubkey != hero.pubkey }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ConferenceParticipantTile(
                participant = hero,
                videoTrack = when {
                    hero.isSelf -> localVideoTrack
                    hero.pubkey == peerPubkey -> remoteVideoTrack
                    else -> null
                },
                eglBaseContext = eglBaseContext,
                mirrorVideo = hero.isSelf && isFrontCamera,
                isSpotlightHero = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
            if (others.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(others, key = { "strip_${it.pubkey}" }) { p ->
                        ConferenceParticipantTile(
                            participant = p,
                            videoTrack = when {
                                p.isSelf -> localVideoTrack
                                p.pubkey == peerPubkey -> remoteVideoTrack
                                else -> null
                            },
                            eglBaseContext = eglBaseContext,
                            mirrorVideo = p.isSelf && isFrontCamera,
                            modifier = Modifier
                                .size(width = 112.dp, height = 124.dp)
                        )
                    }
                }
            }
        }
    } else {
        val cols = if (participants.size <= 2) 1 else 2
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(participants, key = { "grid_${it.pubkey}" }) { p ->
                ConferenceParticipantTile(
                    participant = p,
                    videoTrack = when {
                        p.isSelf -> localVideoTrack
                        p.pubkey == peerPubkey -> remoteVideoTrack
                        else -> null
                    },
                    eglBaseContext = eglBaseContext,
                    mirrorVideo = p.isSelf && isFrontCamera,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (participants.size <= 2) 260.dp else 184.dp)
                )
            }
        }
    }
}

@Composable
private fun DockActionButton(
    icon: ImageVector,
    label: String,
    bgColor: Color,
    tint: Color = Color.White,
    buttonSize: Int = 48,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = bgColor,
            modifier = Modifier
                .size(buttonSize.dp)
                .testTag(tag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.92f),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
