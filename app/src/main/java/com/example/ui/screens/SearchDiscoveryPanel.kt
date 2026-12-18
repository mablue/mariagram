package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DmSpamShield
import com.example.data.GroupEntity
import com.example.data.MapPin
import com.example.data.ModerationFlagEntity
import com.example.data.NostrRepository
import com.example.data.ProfileEntity
import com.example.nostr.Bech32
import com.example.ui.components.NostrAvatar
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportRequest
import com.example.ui.components.TagPillRow
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError
import java.util.Locale

enum class SearchFilterType(val label: String) {
    ALL("All"),
    USERS("Users"),
    GROUPS("Public Groups"),
    CHANNELS("Channels")
}

private sealed class DiscoveryItem {
    abstract val flagKey: String
    abstract val typeLabel: String
    abstract val filterType: SearchFilterType
    abstract val title: String
    abstract val subtitle: String
    abstract val tags: List<String>
    abstract val isReported: Boolean

    data class UserItem(
        val profile: ProfileEntity,
        override val title: String,
        override val subtitle: String,
        override val tags: List<String>,
        override val isReported: Boolean
    ) : DiscoveryItem() {
        override val flagKey: String = NostrRepository.userFlagKey(profile.pubkey)
        override val typeLabel: String = "User"
        override val filterType: SearchFilterType = SearchFilterType.USERS
    }

    data class GroupItem(
        val group: GroupEntity,
        override val title: String,
        override val subtitle: String,
        override val tags: List<String>,
        override val isReported: Boolean
    ) : DiscoveryItem() {
        override val flagKey: String = NostrRepository.groupFlagKey(group.chatKey)
        override val typeLabel: String = if (group.isChannel) "Channel" else "Public Group"
        override val filterType: SearchFilterType = if (group.isChannel) SearchFilterType.CHANNELS else SearchFilterType.GROUPS
    }

    data class GeoRoomItem(
        val pin: MapPin,
        val chatKey: String,
        override val title: String,
        override val subtitle: String,
        override val tags: List<String>,
        override val isReported: Boolean
    ) : DiscoveryItem() {
        override val flagKey: String = NostrRepository.groupFlagKey(chatKey)
        override val typeLabel: String = if (pin.isChannel) "Channel" else "Public Group"
        override val filterType: SearchFilterType = if (pin.isChannel) SearchFilterType.CHANNELS else SearchFilterType.GROUPS
    }
}

@Composable
fun SearchDiscoveryPanel(
    selfPubkey: String,
    searchQuery: String,
    resolveBusy: Boolean,
    allProfiles: List<ProfileEntity>,
    allGroups: List<GroupEntity>,
    mapPins: List<MapPin>,
    moderationFlags: List<ModerationFlagEntity>,
    hideReportedContent: Boolean,
    directoryLoading: Boolean = false,
    directoryHasMore: Boolean = true,
    initialFilter: SearchFilterType = SearchFilterType.ALL,
    onRefreshDirectory: () -> Unit = {},
    onLoadMoreDirectory: () -> Unit = {},
    onOpenDialog: (String) -> Unit,
    onJoinPublicGroup: (GroupEntity) -> Unit,
    onOpenMapPin: (MapPin) -> Unit,
    onResolveQuery: (String) -> Unit,
    onHideSearchResult: (targetKey: String, targetType: String, displayName: String) -> Unit,
    onReportTarget: (targetKey: String, targetType: String, displayName: String, pubkeyOrId: String, reason: String, alsoHide: Boolean) -> Unit,
    onToggleProfileLike: (String) -> Unit = {},
    onToggleGroupLike: (String) -> Unit = {},
    onDeleteGroup: (String) -> Unit = {},
    activePeerPubkeys: Set<String> = emptySet(),
    trustedPeerPubkeys: Set<String> = emptySet()
) {
    val tg = LocalTelegramColors.current
    var filterType by remember(initialFilter) { mutableStateOf(initialFilter) }
    var tagFilterInput by remember { mutableStateOf("") }
    var reportRequest by remember { mutableStateOf<ReportRequest?>(null) }
    var visibleLimit by remember { mutableIntStateOf(15) }
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        if (allGroups.none { !it.isPrivate && it.isMariagramGroup }) {
            onRefreshDirectory()
        }
    }

    LaunchedEffect(searchQuery, filterType, tagFilterInput) {
        visibleLimit = 15
    }

    val flagMap = remember(moderationFlags) { moderationFlags.associateBy { it.targetKey } }

    val allItems = remember(allProfiles, allGroups, mapPins, selfPubkey, flagMap, hideReportedContent, activePeerPubkeys) {
        val list = mutableListOf<DiscoveryItem>()
        val seenGroupKeys = HashSet<String>()

        // 1. Public non-private Mariagram Groups & Channels from Room (non-location directory)
        allGroups.filter { !it.isPrivate && (it.isJoined || it.isMariagramGroup) }.forEach { g ->
            val fKey = NostrRepository.groupFlagKey(g.chatKey)
            val flag = flagMap[fKey]
            val hidden = flag?.isHidden == true || (hideReportedContent && flag?.isReported == true)
            val unsafe = DmSpamShield.isExplicitOrUnsafe(g.name, g.about, g.username, g.tags)
            if (!hidden && !unsafe) {
                seenGroupKeys.add(g.chatKey)
                val title = g.name?.takeIf { it.isNotBlank() } ?: g.groupId
                val handlePart = g.username?.takeIf { NostrRepository.isValidUsername(it) }?.let { "@$it" }
                val sub = buildString {
                    if (handlePart != null) append("$handlePart • ")
                    if (g.isJoined) append("Joined • ")
                    append("${g.memberCount} members")
                    if (!g.about.isNullOrBlank()) append(" • ${g.about}")
                    else append(" • ${g.relay.removePrefix("wss://")}")
                }
                list.add(
                    DiscoveryItem.GroupItem(
                        group = g,
                        title = title,
                        subtitle = sub,
                        tags = NostrRepository.parseTagsInput(g.tags),
                        isReported = flag?.isReported == true
                    )
                )
            }
        }

        // 2. Geo-discovered public groups/channels not yet in Room
        mapPins.filter { it.isGroup }.forEach { pin ->
            val relay = pin.groupRelay ?: return@forEach
            val gid = pin.groupId ?: return@forEach
            val chatKey = NostrRepository.groupChatKey(relay, gid)
            if (chatKey !in seenGroupKeys) {
                val fKey = NostrRepository.groupFlagKey(chatKey)
                val flag = flagMap[fKey]
                val hidden = flag?.isHidden == true || (hideReportedContent && flag?.isReported == true)
                if (!hidden) {
                    seenGroupKeys.add(chatKey)
                    list.add(
                        DiscoveryItem.GeoRoomItem(
                            pin = pin,
                            chatKey = chatKey,
                            title = pin.title,
                            subtitle = pin.subtitle,
                            tags = pin.tags,
                            isReported = flag?.isReported == true
                        )
                    )
                }
            }
        }

        // 3. Mariagram Users, contacts, and active chat peers
        allProfiles.filter {
            it.pubkey != selfPubkey && (it.isContact || it.isMariagramUser || it.pubkey in activePeerPubkeys)
        }.forEach { p ->
            val fKey = NostrRepository.userFlagKey(p.pubkey)
            val flag = flagMap[fKey]
            val hidden = flag?.isHidden == true || (hideReportedContent && flag?.isReported == true)
            if (!hidden) {
                val title = p.name?.takeIf { it.isNotBlank() } ?: NostrRepository.formatDisplayHandle(p.username, p.pubkey)
                val handlePrefix = p.username?.takeIf { NostrRepository.isValidUsername(it) }?.let { "@$it" }
                val sub = listOfNotNull(
                    handlePrefix,
                    p.about?.takeIf { it.isNotBlank() },
                    p.nip05?.takeIf { it.isNotBlank() }
                ).joinToString(" • ").ifBlank { Bech32.shortNpub(p.pubkey) }
                list.add(
                    DiscoveryItem.UserItem(
                        profile = p,
                        title = title,
                        subtitle = sub,
                        tags = NostrRepository.parseTagsInput(p.tags),
                        isReported = flag?.isReported == true
                    )
                )
            }
        }

        list
    }

    val popularTags = remember(allItems, filterType) {
        val counts = LinkedHashMap<String, Int>()
        allItems
            .filter { filterType == SearchFilterType.ALL || it.filterType == filterType }
            .forEach { item ->
                item.tags.forEach { t -> counts[t] = (counts[t] ?: 0) + 1 }
            }
        counts.entries.sortedByDescending { it.value }.take(18).map { it.key to it.value }
    }

    val cleanTagFilter = remember(tagFilterInput, searchQuery) {
        val explicit = tagFilterInput.trim().removePrefix("#").lowercase(Locale.US)
        if (explicit.isNotEmpty()) explicit
        else {
            val q = searchQuery.trim()
            if (q.startsWith("#") && q.length > 1) q.removePrefix("#").lowercase(Locale.US) else ""
        }
    }

    val filteredResults = remember(allItems, filterType, searchQuery, cleanTagFilter) {
        val q = searchQuery.trim().let { raw ->
            if (raw.startsWith("#")) "" else raw.lowercase(Locale.US)
        }
        allItems.filter { item ->
            val matchesType = filterType == SearchFilterType.ALL || item.filterType == filterType
            if (!matchesType) return@filter false

            val matchesTag = cleanTagFilter.isEmpty() || item.tags.any { it.contains(cleanTagFilter) }
            if (!matchesTag) return@filter false

            if (q.isEmpty()) true
            else {
                val qHandle = q.removePrefix("@")
                item.title.lowercase(Locale.US).contains(q) ||
                    item.subtitle.lowercase(Locale.US).contains(q) ||
                    (item is DiscoveryItem.UserItem && item.profile.username?.contains(qHandle, ignoreCase = true) == true) ||
                    (item is DiscoveryItem.GroupItem && !item.group.isPrivate && item.group.username?.contains(qHandle, ignoreCase = true) == true) ||
                    item.tags.any { it.contains(q) } ||
                    item.flagKey.lowercase(Locale.US).contains(q)
            }
        }
    }

    val pagedResults by remember(filteredResults, visibleLimit) {
        derivedStateOf { filteredResults.take(visibleLimit) }
    }
    val hasMoreLocal = filteredResults.size > pagedResults.size
    val canLoadMore = hasMoreLocal || directoryHasMore

    LaunchedEffect(listState, filteredResults.size, visibleLimit, directoryHasMore, directoryLoading) {
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = info.totalItemsCount
            total > 0 && lastVisible >= (total - 3)
        }.collect { nearBottom ->
            if (nearBottom) {
                if (visibleLimit < filteredResults.size) {
                    visibleLimit += 15
                } else if (directoryHasMore && !directoryLoading) {
                    onLoadMoreDirectory()
                }
            }
        }
    }

    val looksResolvable = remember(searchQuery) {
        val q = searchQuery.trim()
        q.startsWith("npub1") ||
            (q.startsWith("@") && NostrRepository.isValidUsername(q)) ||
            q.contains("@") ||
            q.contains("'") ||
            q.matches(Regex("[0-9a-fA-F]{64}"))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tg.windowBg)
    ) {
        // Type Filter Chips: All / Users / Public Groups / Channels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SearchFilterType.entries.forEach { f ->
                FilterChip(
                    selected = filterType == f,
                    onClick = { filterType = f },
                    label = { Text(f.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TgBlue,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("search_filter_${f.name.lowercase()}")
                )
            }
            IconButton(
                onClick = onRefreshDirectory,
                enabled = !directoryLoading,
                modifier = Modifier.testTag("search_refresh_directory_button")
            ) {
                if (directoryLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = tg.accent)
                } else {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh public directory", tint = tg.accent)
                }
            }
        }

        // Tag Filter Input + Clickable Tag Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tg.composerFieldBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Tag, contentDescription = null, tint = tg.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        BasicTextField(
                            value = tagFilterInput,
                            onValueChange = { tagFilterInput = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = tg.textPrimary),
                            cursorBrush = SolidColor(tg.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_tag_filter_input")
                        ) { inner ->
                            if (tagFilterInput.isEmpty()) {
                                Text(
                                    text = "Filter by #tag (e.g. nostr, music, dev)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tg.textSecondary
                                )
                            }
                            inner()
                        }
                    }
                    if (tagFilterInput.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear tag filter",
                            tint = tg.textSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { tagFilterInput = "" }
                        )
                    }
                }
            }
        }

        if (popularTags.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                popularTags.forEach { (tag, count) ->
                    val selected = cleanTagFilter == tag
                    FilterChip(
                        selected = selected,
                        onClick = {
                            tagFilterInput = if (selected) "" else tag
                        },
                        leadingIcon = { Icon(Icons.Filled.Tag, contentDescription = null, modifier = Modifier.size(14.dp)) },
                        label = { Text("$tag ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TgBlue,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        HorizontalDivider(color = tg.divider, thickness = 0.7.dp)

        AnimatedVisibility(visible = looksResolvable) {
            Surface(
                color = tg.accent.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !resolveBusy) { onResolveQuery(searchQuery) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = tg.accent)
                    Text(
                        text = if (resolveBusy) "Resolving…" else "Open Nostr target: ${searchQuery.trim()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = tg.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (filteredResults.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = tg.textSecondary, modifier = Modifier.size(40.dp))
                    Text(
                        text = "No matching users, groups, or channels",
                        style = MaterialTheme.typography.titleMedium,
                        color = tg.textPrimary
                    )
                    Text(
                        text = "Try clearing a filter or enter @username, npub1…, user@domain, or relay'groupId above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tg.textSecondary
                    )
                    OutlinedButton(
                        onClick = onRefreshDirectory,
                        enabled = !directoryLoading
                    ) {
                        if (directoryLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Load public directory")
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 112.dp)
            ) {
                item(key = "results_header") {
                    Text(
                        text = "RESULTS (${pagedResults.size}/${filteredResults.size})${if (cleanTagFilter.isNotEmpty()) " • #$cleanTagFilter" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = tg.accent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                items(pagedResults, key = { it.flagKey }) { item ->
                    var menuOpen by remember { mutableStateOf(false) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when (item) {
                                    is DiscoveryItem.UserItem -> onOpenDialog(NostrRepository.dmDialogKey(item.profile.pubkey))
                                    is DiscoveryItem.GroupItem -> {
                                        if (item.group.isJoined) {
                                            onOpenDialog(NostrRepository.groupDialogKey(item.group.chatKey))
                                        } else {
                                            onJoinPublicGroup(item.group)
                                        }
                                    }
                                    is DiscoveryItem.GeoRoomItem -> onOpenMapPin(item.pin)
                                }
                            }
                            .testTag("search_result_${item.flagKey}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when (item) {
                                is DiscoveryItem.UserItem -> {
                                    NostrAvatar(
                                        title = item.title,
                                        imageUrl = item.profile.picture,
                                        isGroup = false,
                                        seed = item.profile.pubkey,
                                        avatarJson = item.profile.avatarJson,
                                        size = 48.dp,
                                        allowExternalPhoto = item.profile.isContact || item.profile.pubkey in trustedPeerPubkeys
                                    )
                                }
                                is DiscoveryItem.GroupItem -> {
                                    NostrAvatar(
                                        title = item.title,
                                        imageUrl = item.group.picture,
                                        isGroup = true,
                                        isChannel = item.group.isChannel,
                                        seed = item.group.chatKey,
                                        size = 48.dp,
                                        allowExternalPhoto = !item.isReported && (item.group.isJoined || item.group.isMariagramGroup)
                                    )
                                }
                                is DiscoveryItem.GeoRoomItem -> {
                                    NostrAvatar(
                                        title = item.title,
                                        imageUrl = item.pin.avatarUrl,
                                        isGroup = true,
                                        isChannel = item.pin.isChannel,
                                        seed = item.chatKey,
                                        size = 48.dp,
                                        allowExternalPhoto = false
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = when (item.filterType) {
                                            SearchFilterType.CHANNELS -> Icons.Filled.Campaign
                                            SearchFilterType.GROUPS -> Icons.Filled.Group
                                            else -> Icons.Filled.Person
                                        },
                                        contentDescription = null,
                                        tint = tg.accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tg.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        color = if (item.isReported) TgRoseError.copy(alpha = 0.16f) else tg.accent.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (item.isReported) "${item.typeLabel} • Reported" else item.typeLabel,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (item.isReported) TgRoseError else tg.accent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tg.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.tags.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    TagPillRow(
                                        tags = item.tags,
                                        selectedTag = cleanTagFilter.ifEmpty { null },
                                        onTagClick = { clicked ->
                                            tagFilterInput = if (cleanTagFilter == clicked) "" else clicked
                                        }
                                    )
                                }
                            }
                            val (likeCount, isLiked) = when (item) {
                                is DiscoveryItem.UserItem -> item.profile.likeCount to item.profile.isLikedByMe
                                is DiscoveryItem.GroupItem -> item.group.likeCount to item.group.isLikedByMe
                                is DiscoveryItem.GeoRoomItem -> item.pin.likeCount to item.pin.isLikedByMe
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        when (item) {
                                            is DiscoveryItem.UserItem -> onToggleProfileLike(item.profile.pubkey)
                                            is DiscoveryItem.GroupItem -> onToggleGroupLike(item.group.chatKey)
                                            is DiscoveryItem.GeoRoomItem -> onToggleGroupLike(item.chatKey)
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("search_like_${item.flagKey}")
                            ) {
                                Icon(
                                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Like ${item.title}",
                                    tint = if (isLiked) TgRoseError else tg.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                if (likeCount > 0) {
                                    Text(
                                        text = likeCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isLiked) TgRoseError else tg.textSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Box {
                                IconButton(
                                    onClick = { menuOpen = true },
                                    modifier = Modifier.testTag("search_item_menu_${item.flagKey}")
                                ) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = "Result options", tint = tg.textSecondary)
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false }
                                ) {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Filled.VisibilityOff, contentDescription = null) },
                                        text = { Text("Hide from search") },
                                        onClick = {
                                            menuOpen = false
                                            val tType = when (item.filterType) {
                                                SearchFilterType.CHANNELS -> "CHANNEL"
                                                SearchFilterType.GROUPS -> "GROUP"
                                                else -> "USER"
                                            }
                                            onHideSearchResult(item.flagKey, tType, item.title)
                                        }
                                    )
                                    if (item is DiscoveryItem.GroupItem && item.group.ownerPubkey == selfPubkey) {
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = TgRoseError) },
                                            text = {
                                                Text(
                                                    if (item.group.isChannel) "Delete Channel" else "Delete Group",
                                                    color = TgRoseError
                                                )
                                            },
                                            onClick = {
                                                menuOpen = false
                                                onDeleteGroup(item.group.chatKey)
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null, tint = TgRoseError) },
                                        text = { Text("Report", color = TgRoseError) },
                                        onClick = {
                                            menuOpen = false
                                            reportRequest = buildReportRequest(item)
                                        }
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = tg.divider, modifier = Modifier.padding(start = 74.dp))
                    }
                }
                if (directoryLoading || canLoadMore) {
                    item(key = "directory_load_more_footer") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (directoryLoading) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = tg.accent)
                                    Text("Loading more…", style = MaterialTheme.typography.bodySmall, color = tg.textSecondary)
                                }
                            } else {
                                TextButton(
                                    onClick = {
                                        if (visibleLimit < filteredResults.size) {
                                            visibleLimit += 15
                                        } else {
                                            onLoadMoreDirectory()
                                        }
                                    },
                                    modifier = Modifier.testTag("search_load_more_button")
                                ) {
                                    Text("Load more", color = tg.accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reportRequest?.let { req ->
        ReportContentDialog(
            request = req,
            hideReportedDefault = hideReportedContent,
            onDismiss = { reportRequest = null },
            onSubmitReport = { reason, alsoHide ->
                onReportTarget(req.targetKey, req.targetType, req.displayName, req.pubkeyOrEventId, reason, alsoHide)
                reportRequest = null
            }
        )
    }
}

private fun buildReportRequest(item: DiscoveryItem): ReportRequest {
    return when (item) {
        is DiscoveryItem.UserItem -> ReportRequest(
            targetKey = item.flagKey,
            targetType = "USER",
            displayName = item.title,
            pubkeyOrEventId = item.profile.pubkey
        )
        is DiscoveryItem.GroupItem -> ReportRequest(
            targetKey = item.flagKey,
            targetType = if (item.group.isChannel) "CHANNEL" else "GROUP",
            displayName = item.title,
            pubkeyOrEventId = item.group.groupId
        )
        is DiscoveryItem.GeoRoomItem -> ReportRequest(
            targetKey = item.flagKey,
            targetType = if (item.pin.isChannel) "CHANNEL" else "GROUP",
            displayName = item.title,
            pubkeyOrEventId = item.pin.groupId ?: item.chatKey
        )
    }
}
