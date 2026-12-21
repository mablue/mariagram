package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.call.ActiveCallState
import com.example.call.CallPhase
import com.example.ui.components.NostrAvatar
import com.example.ui.theme.MariagramBeakNavy
import com.example.ui.theme.MariagramLightPink
import com.example.ui.theme.MariagramMagenta
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError
import java.util.Locale

@Composable
fun AudioCallOverlay(
    callState: ActiveCallState,
    nowSec: Long,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onHangup: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit
) {
    if (!callState.isVisible) return

    val pulse = rememberInfiniteTransition(label = "call_pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )

    val elapsedSec = if (callState.phase == CallPhase.ACTIVE && callState.connectedAtSec > 0L) {
        (nowSec - callState.connectedAtSec).coerceAtLeast(0L)
    } else 0L
    val elapsedText = String.format(Locale.US, "%d:%02d", elapsedSec / 60L, elapsedSec % 60L)

    Dialog(
        onDismissRequest = { /* Keep active call screen open until user hangs up/declines */ },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MariagramBeakNavy,
                            Color(0xFF2D164D),
                            Color(0xFF4A1942)
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .testTag("audio_call_overlay")
        ) {
            // Top encrypted badge
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.14f),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = MariagramLightPink, modifier = Modifier.size(14.dp))
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.call_encrypted_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Center peer avatar + name + status
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (callState.phase == CallPhase.INCOMING_RINGING || callState.phase == CallPhase.OUTGOING_RINGING) {
                        Box(
                            modifier = Modifier
                                .size(136.dp)
                                .scale(ringScale)
                                .background(MariagramMagenta.copy(alpha = 0.28f), CircleShape)
                        )
                    }
                    NostrAvatar(
                        title = callState.peerName.ifBlank { androidx.compose.ui.res.stringResource(com.example.R.string.call_peer_default) },
                        imageUrl = callState.peerAvatarUrl,
                        isGroup = false,
                        seed = callState.peerPubkey,
                        size = 116.dp,
                        avatarJson = callState.peerAvatarJson
                    )
                }

                Text(
                    text = callState.peerName.ifBlank { callState.peerPubkey.take(12) },
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = when (callState.phase) {
                        CallPhase.INCOMING_RINGING -> androidx.compose.ui.res.stringResource(com.example.R.string.call_incoming)
                        CallPhase.OUTGOING_RINGING -> androidx.compose.ui.res.stringResource(com.example.R.string.call_ringing)
                        CallPhase.CONNECTING -> androidx.compose.ui.res.stringResource(com.example.R.string.call_connecting)
                        CallPhase.ACTIVE -> com.example.ui.theme.LocaleHelper.ltrIsolate(elapsedText)
                        CallPhase.ENDED -> callState.statusText.ifBlank { androidx.compose.ui.res.stringResource(com.example.R.string.call_ended) }
                        CallPhase.IDLE -> ""
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (callState.phase == CallPhase.ACTIVE) TgOnlineGreen else MariagramLightPink,
                    fontWeight = FontWeight.Medium
                )

                if (!callState.errorText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TgRoseError.copy(alpha = 0.25f),
                        modifier = Modifier.padding(top = 8.dp)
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

            // Bottom action buttons
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (callState.phase == CallPhase.INCOMING_RINGING) {
                    CallActionButton(
                        icon = Icons.Filled.CallEnd,
                        label = "Decline",
                        bgColor = TgRoseError,
                        onClick = onDecline,
                        tag = "call_decline_button"
                    )
                    CallActionButton(
                        icon = Icons.Filled.Call,
                        label = "Accept",
                        bgColor = TgOnlineGreen,
                        onClick = onAccept,
                        tag = "call_accept_button"
                    )
                } else {
                    CallActionButton(
                        icon = if (callState.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        label = if (callState.isMuted) "Unmute" else "Mute",
                        bgColor = if (callState.isMuted) Color.White else Color.White.copy(alpha = 0.18f),
                        tint = if (callState.isMuted) MariagramBeakNavy else Color.White,
                        onClick = onToggleMute,
                        tag = "call_mute_button"
                    )
                    CallActionButton(
                        icon = Icons.Filled.CallEnd,
                        label = if (callState.phase == CallPhase.ENDED) "Close" else "End",
                        bgColor = TgRoseError,
                        onClick = onHangup,
                        tag = "call_hangup_button",
                        buttonSize = 68
                    )
                    CallActionButton(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        label = "Speaker",
                        bgColor = if (callState.isSpeakerOn) Color.White else Color.White.copy(alpha = 0.18f),
                        tint = if (callState.isSpeakerOn) MariagramBeakNavy else Color.White,
                        onClick = onToggleSpeaker,
                        tag = "call_speaker_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun CallActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    bgColor: Color,
    tint: Color = Color.White,
    buttonSize: Int = 58,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(28.dp))
            }
        }
        Text(text = label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
