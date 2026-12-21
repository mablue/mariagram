package com.example.ui.screens

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.avatar.AvatarConfig
import com.example.avatar.AvatarPose
import com.example.avatar.FunnyAvatarCanvas
import com.example.data.MediaEntity
import com.example.data.MessageEntity
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBlueDeep
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.io.File
import java.util.Locale

class VoiceRecorderSession(context: Context) {
    private val appContext = context.applicationContext
    private var recorder: MediaRecorder? = null
    val outputFile = File(appContext.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
    var startedAtMs: Long = 0L
        private set

    fun start(): Boolean {
        return runCatching {
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(64_000)
            r.setAudioSamplingRate(32_000)
            r.setOutputFile(outputFile.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            startedAtMs = System.currentTimeMillis()
        }.isSuccess
    }

    fun stopAndFinish(): Pair<File, Int>? {
        return runCatching {
            recorder?.stop()
            recorder?.release()
            recorder = null
            val sec = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(1)
            if (outputFile.exists() && outputFile.length() > 0L) outputFile to sec else null
        }.getOrElse {
            cancel()
            null
        }
    }

    fun cancel() {
        runCatching {
            recorder?.stop()
        }
        runCatching {
            recorder?.release()
        }
        recorder = null
        runCatching { outputFile.delete() }
    }
}

@Composable
fun VoiceMessageBubbleContent(
    message: MessageEntity,
    media: MediaEntity?,
    textColor: Color,
    metaColor: Color,
    onDownloadMedia: (MediaEntity) -> Unit
) {
    val tg = LocalTelegramColors.current
    val durationSec = remember(message.extraJson) {
        runCatching { JSONObject(message.extraJson ?: "{}").optInt("durationSec", 4) }.getOrDefault(4)
    }
    val localFile = media?.localPath?.let { File(it) }?.takeIf { it.exists() }
    var isPlaying by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(message.eventId) {
        onDispose {
            runCatching {
                player?.stop()
                player?.release()
            }
            player = null
        }
    }

    LaunchedEffect(isPlaying, player) {
        while (isPlaying) {
            val mp = player
            if (mp != null && mp.isPlaying) {
                val dur = mp.duration.coerceAtLeast(1)
                progress = (mp.currentPosition.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            }
            delay(100L)
        }
    }

    fun togglePlay() {
        if (localFile == null) {
            media?.let(onDownloadMedia)
            return
        }
        val current = player
        if (isPlaying && current != null) {
            runCatching { current.pause() }
            isPlaying = false
            return
        }
        if (current != null) {
            runCatching { current.start() }
            isPlaying = true
            return
        }
        runCatching {
            MediaPlayer().apply {
                setDataSource(localFile.absolutePath)
                prepare()
                setOnCompletionListener {
                    isPlaying = false
                    progress = 0f
                    release()
                    player = null
                }
                start()
                player = this
                isPlaying = true
            }
        }
    }

    val waveformHeights = remember(message.eventId) {
        val h = message.eventId.hashCode()
        List(22) { idx ->
            val v = ((h ushr (idx % 16)) xor (idx * 17)) and 0x7
            0.25f + (v / 8f) * 0.75f
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            onClick = { togglePlay() },
            shape = CircleShape,
            color = if (message.isOutgoing) com.example.ui.theme.TgBlue.copy(alpha = 0.88f) else com.example.ui.theme.TgBlue,
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = when {
                        localFile == null && media != null -> Icons.Filled.Download
                        isPlaying -> Icons.Filled.Pause
                        else -> Icons.Filled.PlayArrow
                    },
                    contentDescription = if (isPlaying) "Pause voice message" else "Play voice message",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
            ) {
                val barCount = waveformHeights.size
                val gap = 3.dp.toPx()
                val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2.dp.toPx())
                waveformHeights.forEachIndexed { idx, frac ->
                    val ratio = idx.toFloat() / barCount.toFloat()
                    val active = ratio <= progress && (isPlaying || progress > 0f)
                    val barH = size.height * frac
                    drawRoundRect(
                        color = if (active) textColor else textColor.copy(alpha = 0.36f),
                        topLeft = Offset(idx * (barW + gap), (size.height - barH) / 2f),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = String.format(Locale.US, "%d:%02d", durationSec / 60, durationSec % 60),
                style = MaterialTheme.typography.labelSmall,
                color = metaColor
            )
        }
    }
}

@Composable
fun PollBubbleContent(
    message: MessageEntity,
    textColor: Color,
    metaColor: Color,
    onVotePoll: (Int) -> Unit
) {
    val tg = LocalTelegramColors.current
    val parsed = remember(message.extraJson) {
        runCatching {
            val obj = JSONObject(message.extraJson ?: "{}")
            val q = obj.optString("question", message.text)
            val voted = obj.optInt("votedIndex", -1)
            val arr = obj.optJSONArray("options")
            val opts = mutableListOf<Pair<String, Int>>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    opts.add(o.optString("text") to o.optInt("votes", 0))
                }
            }
            Triple(q, voted, opts.toList())
        }.getOrDefault(Triple(message.text, -1, emptyList()))
    }
    val (question, votedIdx, options) = parsed
    val totalVotes = options.sumOf { it.second }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Poll, contentDescription = null, tint = if (message.isOutgoing) textColor else tg.accent, modifier = Modifier.size(18.dp))
            Text(
                text = question,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
        options.forEachIndexed { idx, (label, votes) ->
            val pct = if (totalVotes > 0) (votes.toFloat() / totalVotes.toFloat()) else 0f
            val isChosen = idx == votedIdx
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(textColor.copy(alpha = 0.08f))
                    .border(
                        width = if (isChosen) 1.5.dp else 0.6.dp,
                        color = if (isChosen) tg.accent else textColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onVotePoll(idx) }
                    .padding(horizontal = 10.dp, vertical = 9.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isChosen) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = "Selected",
                            tint = if (message.isOutgoing) textColor else tg.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor,
                        modifier = Modifier.weight(1f)
                    )
                    if (totalVotes > 0) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${(pct * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = metaColor
                        )
                    }
                }
            }
        }
        Text(
            text = if (totalVotes == 0) "Tap an option to vote" else "$totalVotes vote(s)",
            style = MaterialTheme.typography.labelSmall,
            color = metaColor
        )
    }
}

@Composable
fun LocationBubbleContent(
    message: MessageEntity,
    textColor: Color,
    metaColor: Color,
    onOpenOnMap: (Double, Double) -> Unit
) {
    val tg = LocalTelegramColors.current
    val locData = remember(message.extraJson) {
        runCatching {
            val obj = JSONObject(message.extraJson ?: "{}")
            val lat = obj.optDouble("lat", 0.0)
            val lon = obj.optDouble("lon", 0.0)
            val gh = obj.optString("geohash", "")
            val label = obj.optString("label", "Shared Location")
            listOf(lat, lon, gh, label)
        }.getOrNull()
    }
    val lat = (locData?.get(0) as? Double) ?: 0.0
    val lon = (locData?.get(1) as? Double) ?: 0.0
    val gh = (locData?.get(2) as? String).orEmpty()
    val label = (locData?.get(3) as? String) ?: "Location Pin"

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF0E2942), Color(0xFF1D4E7A))))
                .clickable { onOpenOnMap(lat, lon) },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = "Location pin",
                    tint = Color(0xFFFF5252),
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = String.format(Locale.US, "%.4f, %.4f", lat, lon),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "Geohash #$gh • Tap to view on World Map",
            style = MaterialTheme.typography.labelSmall,
            color = metaColor
        )
    }
}

@Composable
fun AvatarStickerContent(message: MessageEntity) {
    val parsed = remember(message.extraJson, message.senderPubkey) {
        runCatching {
            val obj = JSONObject(message.extraJson ?: "{}")
            val poseName = obj.optString("pose", AvatarPose.WAVE.name)
            val pose = AvatarPose.entries.firstOrNull { it.name == poseName } ?: AvatarPose.WAVE
            val animRaw = obj.optString("anim")
            val cfg = AvatarConfig.fromJsonString(obj.optString("avatar"))
                ?: AvatarConfig.fromSeed(message.senderPubkey)
            Triple(cfg.copy(pose = pose), animRaw, pose)
        }.getOrElse { Triple(AvatarConfig.fromSeed(message.senderPubkey), "", AvatarPose.WAVE) }
    }

    val twinEmoji = com.example.avatar.AvatarEmojiTwinEngine.decodeTwinEmoji(parsed.second)
    if (twinEmoji != null) {
        com.example.avatar.AvatarEmojiTwinSticker(
            config = parsed.first,
            emoji = twinEmoji,
            size = 152.dp,
            animate = true,
            showReferenceBadge = true
        )
    } else {
        val anim = com.example.avatar.AnimatedStickerId.fromName(parsed.second, parsed.third)
        com.example.avatar.AnimatedAvatarSticker(
            config = parsed.first,
            sticker = anim,
            size = 152.dp,
            showBadge = false
        )
    }
}

@Composable
fun SendLocationDialog(
    initialLocation: Pair<Double, Double>?,
    onDismiss: () -> Unit,
    onSend: (Double, Double, String) -> Unit
) {
    var label by remember { mutableStateOf("My Location") }
    var latText by remember(initialLocation) {
        mutableStateOf(String.format(Locale.US, "%.4f", initialLocation?.first ?: 48.8566))
    }
    var lonText by remember(initialLocation) {
        mutableStateOf(String.format(Locale.US, "%.4f", initialLocation?.second ?: 2.3522))
    }
    val lat = latText.toDoubleOrNull()
    val lon = lonText.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share Location Pin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Place label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Latitude") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lonText,
                        onValueChange = { lonText = it },
                        label = { Text("Longitude") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (initialLocation != null) {
                    Text(
                        "Prefilled from your GPS coordinates",
                        style = MaterialTheme.typography.labelSmall,
                        color = TgBlue
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (lat != null && lon != null) onSend(lat, lon, label)
                },
                enabled = lat != null && lon != null
            ) {
                Text("Send Pin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(androidx.compose.ui.res.stringResource(com.example.R.string.common_cancel)) }
        }
    )
}
