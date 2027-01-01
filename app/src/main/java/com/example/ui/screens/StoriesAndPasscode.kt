package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ProfileEntity
import com.example.data.StoryEntity
import com.example.nostr.Bech32
import com.example.ui.components.MariagramBrandLogo
import com.example.ui.components.NostrAvatar
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBlueDeep
import com.example.ui.theme.TgRoseError
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TelegramStoriesRow(
    selfPubkey: String,
    selfProfile: ProfileEntity?,
    stories: List<StoryEntity>,
    profilesByPubkey: Map<String, ProfileEntity>,
    onPublishStory: (String) -> Unit,
    onMarkViewed: (String) -> Unit,
    onEditStory: (String, String) -> Unit = { _, _ -> },
    onDeleteStory: (String) -> Unit = {},
    onLikeStory: (String) -> Unit = {},
    onReportStory: (StoryEntity) -> Unit = {}
) {
    val tg = LocalTelegramColors.current
    var showAddStory by remember { mutableStateOf(false) }
    var viewingGroupPubkey by remember { mutableStateOf<String?>(null) }

    val groupedStories = remember(stories) {
        stories.groupBy { it.pubkey }.entries.sortedByDescending { entry ->
            entry.value.maxOfOrNull { it.createdAt } ?: 0L
        }
    }
    val myStories = remember(stories, selfPubkey) {
        stories.filter { it.pubkey == selfPubkey }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "my_story") {
                val hasMyStories = myStories.isNotEmpty()
                val ringBrush = if (hasMyStories) {
                    Brush.sweepGradient(listOf(TgBlue, Color(0xFF00E5FF), Color(0xFFA855F7), TgBlueDeep, TgBlue))
                } else {
                    Brush.linearGradient(listOf(tg.accent.copy(alpha = 0.55f), Color(0xFF6366F1).copy(alpha = 0.45f)))
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(68.dp)
                        .clickable {
                            if (hasMyStories) viewingGroupPubkey = selfPubkey else showAddStory = true
                        }
                        .testTag("my_story_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .border(2.4.dp, ringBrush, CircleShape)
                                .padding(4.dp)
                        ) {
                            NostrAvatar(
                                title = selfProfile?.name ?: "Me",
                                imageUrl = selfProfile?.picture,
                                isGroup = false,
                                seed = selfPubkey,
                                avatarJson = selfProfile?.avatarJson,
                                size = 56.dp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(23.dp)
                                .clip(CircleShape)
                                .background(tg.windowBg)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(TgBlue, TgBlueDeep)))
                                .clickable { showAddStory = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.story_add_story),
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (hasMyStories) {
                            androidx.compose.ui.res.stringResource(com.example.R.string.story_my_story)
                        } else {
                            androidx.compose.ui.res.stringResource(com.example.R.string.story_add_story)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = tg.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            items(groupedStories.filter { it.key != selfPubkey }, key = { "story_${it.key}" }) { (pubkey, list) ->
                val prof = profilesByPubkey[pubkey]
                val name = prof?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(pubkey)
                val allViewed = list.all { it.viewed }
                val ringBrush = if (allViewed) {
                    Brush.linearGradient(listOf(tg.textSecondary.copy(alpha = 0.40f), tg.textSecondary.copy(alpha = 0.40f)))
                } else {
                    Brush.sweepGradient(listOf(TgBlue, TgBlueDeep, Color(0xFFFFB703), Color(0xFF00E5FF), Color(0xFF9333EA), TgBlue))
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(68.dp)
                        .clickable { viewingGroupPubkey = pubkey }
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .border(2.6.dp, ringBrush, CircleShape)
                            .padding(4.dp)
                    ) {
                        NostrAvatar(
                            title = name,
                            imageUrl = prof?.picture,
                            isGroup = false,
                            seed = pubkey,
                            avatarJson = prof?.avatarJson,
                            size = 56.dp
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (allViewed) tg.textSecondary else tg.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        HorizontalDivider(color = tg.divider, thickness = 0.6.dp)
    }

    if (showAddStory) {
        AddStoryDialog(
            onDismiss = { showAddStory = false },
            onPublish = { text ->
                onPublishStory(text)
                showAddStory = false
            }
        )
    }

    viewingGroupPubkey?.let { pub ->
        val list = groupedStories.firstOrNull { it.key == pub }?.value.orEmpty()
        if (list.isNotEmpty()) {
            StoryViewerDialog(
                stories = list,
                profile = if (pub == selfPubkey) selfProfile else profilesByPubkey[pub],
                pubkey = pub,
                isSelf = pub == selfPubkey,
                onMarkViewed = onMarkViewed,
                onEditStory = onEditStory,
                onDeleteStory = onDeleteStory,
                onLikeStory = onLikeStory,
                onReportStory = { st ->
                    viewingGroupPubkey = null
                    onReportStory(st)
                },
                onAddAnother = {
                    viewingGroupPubkey = null
                    showAddStory = true
                },
                onDismiss = { viewingGroupPubkey = null }
            )
        } else {
            viewingGroupPubkey = null
        }
    }
}

@Composable
fun AddStoryDialog(
    initialText: String = "",
    isEdit: Boolean = false,
    onDismiss: () -> Unit,
    onPublish: (String) -> Unit
) {
    var storyText by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = TgBlue)
                Text(
                    if (isEdit) {
                        androidx.compose.ui.res.stringResource(com.example.R.string.story_edit_title)
                    } else {
                        androidx.compose.ui.res.stringResource(com.example.R.string.story_add_title)
                    }
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    androidx.compose.ui.res.stringResource(com.example.R.string.story_subtitle),
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = storyText,
                    onValueChange = { storyText = it },
                    label = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.story_hint)) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onPublish(storyText) },
                enabled = storyText.isNotBlank()
            ) {
                Text(
                    if (isEdit) {
                        androidx.compose.ui.res.stringResource(com.example.R.string.action_save)
                    } else {
                        androidx.compose.ui.res.stringResource(com.example.R.string.story_publish)
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(androidx.compose.ui.res.stringResource(com.example.R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun StoryViewerDialog(
    stories: List<StoryEntity>,
    profile: ProfileEntity?,
    pubkey: String,
    isSelf: Boolean,
    onMarkViewed: (String) -> Unit,
    onEditStory: (String, String) -> Unit,
    onDeleteStory: (String) -> Unit,
    onLikeStory: (String) -> Unit,
    onReportStory: (StoryEntity) -> Unit,
    onAddAnother: () -> Unit,
    onDismiss: () -> Unit
) {
    var index by remember(pubkey) { mutableIntStateOf(0) }
    val safeIndex = index.coerceIn(0, (stories.size - 1).coerceAtLeast(0))
    val current = stories.getOrNull(safeIndex)
    var editingStory by remember { mutableStateOf<StoryEntity?>(null) }

    LaunchedEffect(current?.eventId) {
        current?.let { onMarkViewed(it.eventId) }
    }

    val authorName = profile?.name?.takeIf { it.isNotBlank() } ?: Bech32.shortNpub(pubkey)
    val gradColors = remember(pubkey) {
        listOf(Color(0xFF1E1B54), Color(0xFF4B1E5C), Color(0xFFDF196C).copy(alpha = 0.85f))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(gradColors))
                .clickable {
                    if (safeIndex + 1 < stories.size) index = safeIndex + 1 else onDismiss()
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    stories.forEachIndexed { idx, _ ->
                        LinearProgressIndicator(
                            progress = { if (idx <= safeIndex) 1f else 0f },
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.28f),
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NostrAvatar(
                        title = authorName,
                        imageUrl = profile?.picture,
                        isGroup = false,
                        seed = pubkey,
                        avatarJson = profile?.avatarJson,
                        size = 42.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = authorName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        current?.let {
                            val timeText = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
                                .format(Date(it.createdAt * 1000L))
                            Text(
                                text = if (it.isEdited) {
                                    androidx.compose.ui.res.stringResource(com.example.R.string.story_edited_fmt, timeText)
                                } else {
                                    timeText
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                    if (isSelf) {
                        TextButton(
                            onClick = onAddAnother,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = androidx.compose.ui.res.stringResource(com.example.R.string.story_new_btn),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.story_close_cd),
                            tint = Color.White
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.34f),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Text(
                            text = current?.text.orEmpty(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }

                current?.let { st ->
                    Surface(
                        onClick = {},
                        color = Color.Black.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { onLikeStory(st.eventId) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = if (st.isLikedByMe) "❤️ ${st.likeCount}" else "🤍 ${st.likeCount}",
                                    color = if (st.isLikedByMe) Color(0xFFFF6B8B) else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (isSelf) {
                                TextButton(
                                    onClick = { editingStory = st },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = "✏️ ${androidx.compose.ui.res.stringResource(com.example.R.string.action_edit)}",
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        onDeleteStory(st.eventId)
                                        if (stories.size <= 1) onDismiss() else index = 0
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = "🗑️ ${androidx.compose.ui.res.stringResource(com.example.R.string.action_delete)}",
                                        color = Color(0xFFFF8A80),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                TextButton(
                                    onClick = { onReportStory(st) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = "🚩 ${androidx.compose.ui.res.stringResource(com.example.R.string.action_report)}",
                                        color = Color(0xFFFF8A80),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = if (safeIndex + 1 < stories.size) {
                        androidx.compose.ui.res.stringResource(com.example.R.string.story_tap_next_fmt, safeIndex + 1, stories.size)
                    } else {
                        androidx.compose.ui.res.stringResource(com.example.R.string.story_tap_close)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    editingStory?.let { target ->
        AddStoryDialog(
            initialText = target.text,
            isEdit = true,
            onDismiss = { editingStory = null },
            onPublish = { updated ->
                onEditStory(target.eventId, updated)
                editingStory = null
            }
        )
    }
}

@Composable
fun CreatePollDialog(
    onDismiss: () -> Unit,
    onCreate: (String, List<String>) -> Unit
) {
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.poll_create_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.poll_question_label)) },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    androidx.compose.ui.res.stringResource(com.example.R.string.poll_options_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = TgBlue
                )
                options.forEachIndexed { idx, value ->
                    OutlinedTextField(
                        value = value,
                        onValueChange = { options[idx] = it },
                        label = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.poll_option_fmt, idx + 1)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (options.size < 6) {
                    OutlinedButton(
                        onClick = { options.add("") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(androidx.compose.ui.res.stringResource(com.example.R.string.poll_add_option))
                    }
                }
            }
        },
        confirmButton = {
            val validOpts = options.map { it.trim() }.filter { it.isNotEmpty() }
            Button(
                onClick = { onCreate(question.trim(), validOpts) },
                enabled = question.isNotBlank() && validOpts.size >= 2
            ) {
                Text(androidx.compose.ui.res.stringResource(com.example.R.string.poll_send))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(androidx.compose.ui.res.stringResource(com.example.R.string.action_cancel)) }
        }
    )
}

@Composable
fun PasscodeLockScreen(
    onVerifyPin: (String) -> Boolean,
    onLogout: () -> Unit
) {
    val tg = LocalTelegramColors.current
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val incorrectText = androidx.compose.ui.res.stringResource(com.example.R.string.passcode_incorrect)

    fun pushDigit(d: String) {
        if (entered.length >= 4) return
        errorMsg = null
        val next = entered + d
        entered = next
        if (next.length == 4) {
            if (!onVerifyPin(next)) {
                errorMsg = incorrectText
                entered = ""
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tg.windowBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            MariagramBrandLogo(
                size = 76.dp,
                showRing = true
            )
            Text(
                text = androidx.compose.ui.res.stringResource(com.example.R.string.passcode_enter_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = tg.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(4) { i ->
                    val filled = i < entered.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (filled) tg.accent else tg.divider)
                    )
                }
            }
            val currentError = errorMsg
            if (currentError != null) {
                Text(currentError, color = TgRoseError, style = MaterialTheme.typography.labelMedium)
            } else {
                Spacer(Modifier.height(16.dp))
            }

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "DEL")
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        row.forEach { key ->
                            when (key) {
                                "" -> Spacer(Modifier.size(68.dp))
                                "DEL" -> Surface(
                                    onClick = {
                                        if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                    },
                                    shape = CircleShape,
                                    color = Color.Transparent,
                                    modifier = Modifier.size(68.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = "Delete digit",
                                            tint = tg.textPrimary
                                        )
                                    }
                                }
                                else -> Surface(
                                    onClick = { pushDigit(key) },
                                    shape = CircleShape,
                                    color = tg.composerFieldBg,
                                    modifier = Modifier.size(68.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tg.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            TextButton(onClick = onLogout) {
                Text(androidx.compose.ui.res.stringResource(com.example.R.string.passcode_forgot_logout), color = TgRoseError)
            }
        }
    }
}

@Composable
fun SetPasscodeDialog(
    hasPasscode: Boolean,
    onDismiss: () -> Unit,
    onSavePasscode: (String?) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (hasPasscode) {
                    androidx.compose.ui.res.stringResource(com.example.R.string.passcode_manage_title)
                } else {
                    androidx.compose.ui.res.stringResource(com.example.R.string.passcode_set_title)
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    androidx.compose.ui.res.stringResource(com.example.R.string.passcode_desc),
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin = it },
                    label = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.passcode_pin_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSavePasscode(pin)
                    onDismiss()
                },
                enabled = pin.length == 4
            ) {
                Text(androidx.compose.ui.res.stringResource(com.example.R.string.passcode_enable))
            }
        },
        dismissButton = {
            Row {
                if (hasPasscode) {
                    TextButton(
                        onClick = {
                            onSavePasscode(null)
                            onDismiss()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = TgRoseError)
                    ) {
                        Text(androidx.compose.ui.res.stringResource(com.example.R.string.passcode_turn_off))
                    }
                }
                TextButton(onClick = onDismiss) { Text(androidx.compose.ui.res.stringResource(com.example.R.string.action_cancel)) }
            }
        }
    )
}
