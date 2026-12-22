package com.example.avatar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalTelegramColors

@Composable
fun SmartComposerSuggestionStrip(
    queryText: String,
    selfAvatar: AvatarConfig,
    onInsertEmoji: (String) -> Unit,
    onSendTwinEmoji: (String) -> Unit,
    onSendSticker: (AnimatedStickerId) -> Unit,
    modifier: Modifier = Modifier
) {
    val tg = LocalTelegramColors.current
    val suggestion = remember(queryText) {
        SmartEmojiStickerEngine.suggest(queryText, maxEmojis = 6, maxStickers = 4)
    }

    AnimatedVisibility(
        visible = !suggestion.isEmpty,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            color = tg.cardBg.copy(alpha = 0.96f),
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("smart_suggestion_strip")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = stringResource(R.string.picker_smart_suggestions),
                    tint = tg.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    items(suggestion.suggestedEmojis, key = { "twin_$it" }) { emoji ->
                        @OptIn(ExperimentalFoundationApi::class)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = { onSendTwinEmoji(emoji) },
                                    onLongClick = { onInsertEmoji(emoji) }
                                )
                                .testTag("suggest_twin_$emoji")
                        ) {
                            AvatarEmojiTwinSticker(
                                config = selfAvatar,
                                emoji = emoji,
                                size = 50.dp,
                                animate = true,
                                showReferenceBadge = true
                            )
                        }
                    }
                    items(suggestion.suggestedStickers, key = { "stk_${it.name}" }) { sticker ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSendSticker(sticker) }
                                .testTag("suggest_sticker_${sticker.name.lowercase()}")
                        ) {
                            AnimatedAvatarSticker(
                                config = selfAvatar,
                                sticker = sticker,
                                size = 50.dp,
                                showBadge = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatEmojiStickerTray(
    selfAvatar: AvatarConfig,
    trayTabIndex: Int,
    onSelectTab: (Int) -> Unit,
    onInsertEmoji: (String) -> Unit,
    onSendTwinEmoji: (String) -> Unit,
    onSendSticker: (AnimatedStickerId) -> Unit,
    modifier: Modifier = Modifier
) {
    val tg = LocalTelegramColors.current
    var searchQuery by remember { mutableStateOf("") }
    var emojiCategory by remember { mutableStateOf(EmojiTwinCategory.ALL) }
    var stickerCategory by remember { mutableStateOf(StickerCategory.ALL) }

    val filteredEmojis = remember(searchQuery, emojiCategory) {
        SmartEmojiStickerEngine.filterEmojis(searchQuery, emojiCategory)
    }
    val filteredStickers = remember(searchQuery, stickerCategory) {
        val base = if (stickerCategory == StickerCategory.ALL) {
            AnimatedStickerId.entries
        } else {
            AnimatedStickerId.entries.filter { it.category == stickerCategory }
        }
        if (searchQuery.isBlank()) base
        else {
            val smart = SmartEmojiStickerEngine.suggest(
                searchQuery,
                maxEmojis = 0,
                maxStickers = AnimatedStickerId.entries.size
            ).suggestedStickers
            if (smart.isNotEmpty()) smart else base
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(328.dp)
            .background(tg.groupedBg)
            .testTag("chat_emoji_sticker_tray")
    ) {
        // Tab switcher + subtle usage hint
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = trayTabIndex == 0,
                onClick = { onSelectTab(0) },
                label = { Text(stringResource(R.string.picker_tab_twin_emojis), maxLines = 1) },
                modifier = Modifier.testTag("picker_tab_emojis")
            )
            FilterChip(
                selected = trayTabIndex == 1,
                onClick = { onSelectTab(1) },
                label = { Text(stringResource(R.string.picker_tab_stickers), maxLines = 1) },
                modifier = Modifier.testTag("picker_tab_stickers")
            )
        }

        // Smart mood search / live arbitrary emoji-twin generator input
        Surface(
            color = tg.composerFieldBg,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = tg.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp)
                ) {
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = tg.textPrimary),
                        cursorBrush = SolidColor(tg.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("picker_search_input")
                    ) { inner ->
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.picker_search_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tg.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        inner()
                    }
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = tg.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Category strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (trayTabIndex == 0) {
                EmojiTwinCategory.entries.forEach { cat ->
                    val labelRes = when (cat) {
                        EmojiTwinCategory.ALL -> R.string.twin_cat_all
                        EmojiTwinCategory.CLASSIC -> R.string.twin_cat_classic
                        EmojiTwinCategory.FACES -> R.string.twin_cat_faces
                        EmojiTwinCategory.LOVE -> R.string.twin_cat_love
                        EmojiTwinCategory.HANDS -> R.string.twin_cat_hands
                        EmojiTwinCategory.PARTY -> R.string.twin_cat_party
                        EmojiTwinCategory.MOOD -> R.string.twin_cat_mood
                        EmojiTwinCategory.ENERGY -> R.string.twin_cat_energy
                    }
                    FilterChip(
                        selected = emojiCategory == cat,
                        onClick = { emojiCategory = cat },
                        label = { Text(stringResource(labelRes), fontSize = 12.sp, maxLines = 1) }
                    )
                }
            } else {
                StickerCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = stickerCategory == cat,
                        onClick = { stickerCategory = cat },
                        label = { Text(stringResource(cat.labelRes), fontSize = 12.sp, maxLines = 1) }
                    )
                }
            }
        }

        if (trayTabIndex == 0) {
            Text(
                text = stringResource(R.string.picker_twin_tap_hint),
                style = MaterialTheme.typography.labelSmall,
                color = tg.textSecondary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
            )
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 66.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("twin_emojis_vertical_grid")
            ) {
                items(filteredEmojis, key = { it.emoji }) { entry ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = { onInsertEmoji(entry.emoji) },
                                onLongClick = { onSendTwinEmoji(entry.emoji) }
                            )
                            .padding(2.dp)
                            .testTag("twin_emoji_item_${entry.emoji}")
                    ) {
                        AvatarEmojiTwinSticker(
                            config = selfAvatar,
                            emoji = entry.emoji,
                            size = 62.dp,
                            animate = searchQuery.isNotBlank(),
                            showReferenceBadge = true
                        )
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 86.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("animated_stickers_vertical_grid")
            ) {
                items(filteredStickers, key = { it.name }) { sticker ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSendSticker(sticker) }
                            .padding(2.dp)
                            .testTag("chat_sticker_${sticker.name.lowercase()}")
                    ) {
                        AnimatedAvatarSticker(
                            config = selfAvatar,
                            sticker = sticker,
                            size = 80.dp,
                            showBadge = false
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = stringResource(sticker.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = tg.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
