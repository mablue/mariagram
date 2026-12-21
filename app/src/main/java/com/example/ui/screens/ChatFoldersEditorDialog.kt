package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ChatFolderConfig
import com.example.data.ChatFolderDefaults
import com.example.data.DialogItem
import com.example.ui.components.localizedFolderTitle
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgRoseError

@Composable
fun ChatFoldersEditorDialog(
    initialFolders: List<ChatFolderConfig>,
    allDialogs: List<DialogItem>,
    contactPubkeys: Set<String>,
    trustedPubkeys: Set<String>,
    focusFolderId: String? = null,
    onDismiss: () -> Unit,
    onSaveFolders: (List<ChatFolderConfig>) -> Unit
) {
    val tg = LocalTelegramColors.current
    var draftFolders by remember(initialFolders) {
        mutableStateOf(ChatFolderDefaults.sanitize(initialFolders))
    }
    var editingFolder by remember(focusFolderId) {
        mutableStateOf(focusFolderId?.let { id -> draftFolders.firstOrNull { it.id == id } })
    }
    var isCreatingNew by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = {
            if (editingFolder != null) {
                editingFolder = null
                isCreatingNew = false
            } else {
                onSaveFolders(ChatFolderDefaults.sanitize(draftFolders))
                onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = tg.groupedBg,
            modifier = Modifier
                .fillMaxSize()
                .testTag("chat_folders_editor_dialog")
        ) {
            val activeEditing = editingFolder
            if (activeEditing != null) {
                BackHandler {
                    editingFolder = null
                    isCreatingNew = false
                }
                FolderRuleEditorPane(
                    folder = activeEditing,
                    isNew = isCreatingNew,
                    canDelete = !activeEditing.isAllChats && draftFolders.size > 1,
                    allDialogs = allDialogs,
                    onCancel = {
                        editingFolder = null
                        isCreatingNew = false
                    },
                    onSave = { updated ->
                        val next = if (isCreatingNew) {
                            draftFolders + updated
                        } else {
                            draftFolders.map { if (it.id == updated.id) updated else it }
                        }
                        draftFolders = ChatFolderDefaults.sanitize(next)
                        onSaveFolders(draftFolders)
                        editingFolder = null
                        isCreatingNew = false
                    },
                    onDelete = { toDelete ->
                        draftFolders = ChatFolderDefaults.sanitize(draftFolders.filterNot { it.id == toDelete.id })
                        onSaveFolders(draftFolders)
                        editingFolder = null
                        isCreatingNew = false
                    }
                )
            } else {
                val visibleCount = remember(draftFolders) { draftFolders.count { it.isVisible } }
                val existingTitles = remember(draftFolders) {
                    draftFolders.map { it.title.lowercase() }.toSet()
                }
                val recommended = remember(existingTitles) {
                    ChatFolderDefaults.recommendedPresets().filterNot { it.title.lowercase() in existingTitles }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Surface(color = tg.topBarBg, shadowElevation = 0.dp) {
                        Column(modifier = Modifier.statusBarsPadding()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        onSaveFolders(ChatFolderDefaults.sanitize(draftFolders))
                                        onDismiss()
                                    },
                                    modifier = Modifier.testTag("folders_editor_close")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_close), tint = tg.textPrimary)
                                }
                                Text(
                                    text = stringResource(R.string.folder_editor_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = tg.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        draftFolders = ChatFolderDefaults.defaultFolders()
                                        onSaveFolders(draftFolders)
                                    },
                                    modifier = Modifier.testTag("folders_editor_reset")
                                ) {
                                    Icon(Icons.Filled.RestartAlt, contentDescription = stringResource(R.string.folder_reset_cd), tint = tg.accent)
                                }
                                TextButton(
                                    onClick = {
                                        onSaveFolders(ChatFolderDefaults.sanitize(draftFolders))
                                        onDismiss()
                                    },
                                    modifier = Modifier.testTag("folders_editor_done")
                                ) {
                                    Text(stringResource(R.string.action_done), color = tg.accent, fontWeight = FontWeight.Bold)
                                }
                            }
                            HorizontalDivider(color = tg.divider, thickness = 0.7.dp)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "intro") {
                            Surface(
                                color = tg.cardBg,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(tg.accent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Folder, contentDescription = null, tint = tg.accent)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.folder_editor_intro_title),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = tg.textPrimary
                                        )
                                        Text(
                                            text = stringResource(R.string.folder_editor_intro_body),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tg.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "create_btn") {
                            Button(
                                onClick = {
                                    isCreatingNew = true
                                    editingFolder = ChatFolderDefaults.newCustomFolder()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TgBlue, contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("create_folder_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Create New Folder", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        item(key = "folders_label") {
                            Text(
                                text = "YOUR FOLDERS ($visibleCount visible / ${draftFolders.size} total)",
                                style = MaterialTheme.typography.labelMedium,
                                color = tg.accent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }

                        itemsIndexed(draftFolders, key = { _, f -> f.id }) { idx, folder ->
                            val count = remember(folder, allDialogs, contactPubkeys, trustedPubkeys) {
                                allDialogs.count {
                                    ChatFolderDefaults.matches(folder, it, contactPubkeys, trustedPubkeys)
                                }
                            }
                            val canHide = !folder.isVisible || visibleCount > 1
                            Surface(
                                color = tg.cardBg,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (folder.isVisible) 1f else 0.6f)
                                    .clickable {
                                        isCreatingNew = false
                                        editingFolder = folder
                                    }
                                    .testTag("folder_row_${folder.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = localizedFolderTitle(folder),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = tg.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Surface(
                                                color = tg.accent.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "$count",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tg.accent,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                            if (!folder.isVisible) {
                                                Surface(
                                                    color = tg.divider,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.folder_hidden_tab),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = tg.textSecondary,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = ChatFolderDefaults.summarizeRules(folder),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tg.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (idx > 0) {
                                                val mutable = draftFolders.toMutableList()
                                                val item = mutable.removeAt(idx)
                                                mutable.add(idx - 1, item)
                                                draftFolders = mutable
                                            }
                                        },
                                        enabled = idx > 0,
                                        modifier = Modifier.testTag("folder_move_up_${folder.id}")
                                    ) {
                                        Icon(
                                            Icons.Filled.ArrowUpward,
                                            contentDescription = "Move ${folder.title} up",
                                            tint = if (idx > 0) tg.textPrimary else tg.divider,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (idx < draftFolders.lastIndex) {
                                                val mutable = draftFolders.toMutableList()
                                                val item = mutable.removeAt(idx)
                                                mutable.add(idx + 1, item)
                                                draftFolders = mutable
                                            }
                                        },
                                        enabled = idx < draftFolders.lastIndex,
                                        modifier = Modifier.testTag("folder_move_down_${folder.id}")
                                    ) {
                                        Icon(
                                            Icons.Filled.ArrowDownward,
                                            contentDescription = "Move ${folder.title} down",
                                            tint = if (idx < draftFolders.lastIndex) tg.textPrimary else tg.divider,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (canHide) {
                                                draftFolders = draftFolders.map {
                                                    if (it.id == folder.id) it.copy(isVisible = !it.isVisible) else it
                                                }
                                            }
                                        },
                                        enabled = canHide,
                                        modifier = Modifier.testTag("folder_toggle_visibility_${folder.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (folder.isVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                            contentDescription = if (folder.isVisible) "Hide ${folder.title}" else "Show ${folder.title}",
                                            tint = if (folder.isVisible) tg.accent else tg.textSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            isCreatingNew = false
                                            editingFolder = folder
                                        },
                                        modifier = Modifier.testTag("folder_edit_${folder.id}")
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "Edit ${folder.title}",
                                            tint = tg.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (recommended.isNotEmpty()) {
                            item(key = "recommended_section") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "RECOMMENDED FOLDERS",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tg.textSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        recommended.forEach { preset ->
                                            AssistChip(
                                                onClick = {
                                                    val created = preset.copy(
                                                        id = ChatFolderDefaults.newCustomFolder(preset.title).id
                                                    )
                                                    draftFolders = ChatFolderDefaults.sanitize(draftFolders + created)
                                                    onSaveFolders(draftFolders)
                                                },
                                                leadingIcon = {
                                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                },
                                                label = { Text(localizedFolderTitle(preset)) },
                                                modifier = Modifier.testTag("folder_preset_${preset.id}")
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
}

@Composable
private fun FolderRuleEditorPane(
    folder: ChatFolderConfig,
    isNew: Boolean,
    canDelete: Boolean,
    allDialogs: List<DialogItem>,
    onCancel: () -> Unit,
    onSave: (ChatFolderConfig) -> Unit,
    onDelete: (ChatFolderConfig) -> Unit
) {
    val tg = LocalTelegramColors.current
    var title by remember(folder.id) { mutableStateOf(folder.title) }
    var isVisible by remember(folder.id) { mutableStateOf(folder.isVisible) }
    var includeContacts by remember(folder.id) { mutableStateOf(folder.includeContacts) }
    var includeNonContacts by remember(folder.id) { mutableStateOf(folder.includeNonContacts) }
    var includeGroups by remember(folder.id) { mutableStateOf(folder.includeGroups) }
    var includeChannels by remember(folder.id) { mutableStateOf(folder.includeChannels) }
    var includeSavedMessages by remember(folder.id) { mutableStateOf(folder.includeSavedMessages) }
    var excludeMuted by remember(folder.id) { mutableStateOf(folder.excludeMuted) }
    var excludeRead by remember(folder.id) { mutableStateOf(folder.excludeRead) }
    var excludeArchived by remember(folder.id) { mutableStateOf(folder.excludeArchived) }
    var includedKeys by remember(folder.id) { mutableStateOf(folder.includedDialogKeys) }
    var excludedKeys by remember(folder.id) { mutableStateOf(folder.excludedDialogKeys) }
    var dialogFilterQuery by remember { mutableStateOf("") }
    var showChatPickerMode by remember { mutableStateOf<String?>(null) } // "include" | "exclude" | null

    val buildUpdated = {
        folder.copy(
            title = title.trim().ifBlank { if (folder.isAllChats) "All" else "Folder" }.take(24),
            isVisible = isVisible,
            includeContacts = includeContacts,
            includeNonContacts = includeNonContacts,
            includeGroups = includeGroups,
            includeChannels = includeChannels,
            includeSavedMessages = includeSavedMessages,
            excludeMuted = excludeMuted,
            excludeRead = excludeRead,
            excludeArchived = excludeArchived,
            includedDialogKeys = includedKeys,
            excludedDialogKeys = excludedKeys
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = tg.topBarBg, shadowElevation = 0.dp) {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tg.textPrimary)
                    }
                    Text(
                        text = if (isNew) "New Folder" else "Edit Folder",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tg.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { onSave(buildUpdated()) },
                        modifier = Modifier.testTag("folder_rule_save_button")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = tg.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_save), color = tg.accent, fontWeight = FontWeight.Bold)
                    }
                }
                HorizontalDivider(color = tg.divider, thickness = 0.7.dp)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "name_card") {
                Surface(color = tg.cardBg, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { if (it.length <= 24) title = it },
                            label = { Text("Folder Name") },
                            placeholder = { Text("e.g. Work, Family, News") },
                            singleLine = true,
                            trailingIcon = {
                                if (title.isNotEmpty()) {
                                    IconButton(onClick = { title = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear name")
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("folder_name_input")
                        )
                        FolderToggleRow(
                            title = "Show tab in Chats bar",
                            checked = isVisible,
                            onCheckedChange = { isVisible = it }
                        )
                    }
                }
            }

            if (!folder.isAllChats) {
                item(key = "include_types") {
                    Surface(color = tg.cardBg, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "INCLUDED CHAT TYPES",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tg.accent,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            FolderToggleRow(androidx.compose.ui.res.stringResource(com.example.R.string.folder_cat_contacts), includeContacts) { includeContacts = it }
                            HorizontalDivider(color = tg.divider)
                            FolderToggleRow(androidx.compose.ui.res.stringResource(com.example.R.string.folder_cat_non_contacts), includeNonContacts) { includeNonContacts = it }
                            HorizontalDivider(color = tg.divider)
                            FolderToggleRow(androidx.compose.ui.res.stringResource(com.example.R.string.folder_cat_groups), includeGroups) { includeGroups = it }
                            HorizontalDivider(color = tg.divider)
                            FolderToggleRow(androidx.compose.ui.res.stringResource(com.example.R.string.folder_cat_channels), includeChannels) { includeChannels = it }
                            HorizontalDivider(color = tg.divider)
                            FolderToggleRow(androidx.compose.ui.res.stringResource(com.example.R.string.saved_messages), includeSavedMessages) { includeSavedMessages = it }
                        }
                    }
                }
            }

            item(key = "exclude_types") {
                Surface(color = tg.cardBg, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = androidx.compose.ui.res.stringResource(com.example.R.string.folder_excluded_categories),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tg.accent,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        FolderToggleRow("Muted chats", excludeMuted) { excludeMuted = it }
                        HorizontalDivider(color = tg.divider)
                        FolderToggleRow("Read chats (show unread only)", excludeRead) { excludeRead = it }
                        HorizontalDivider(color = tg.divider)
                        FolderToggleRow("Archived chats", excludeArchived) { excludeArchived = it }
                    }
                }
            }

            item(key = "manual_chats") {
                Surface(color = tg.cardBg, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "GROUP SPECIFIC CHATS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tg.accent
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    showChatPickerMode = if (showChatPickerMode == "include") null else "include"
                                    dialogFilterQuery = ""
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Always Include (${includedKeys.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    showChatPickerMode = if (showChatPickerMode == "exclude") null else "exclude"
                                    dialogFilterQuery = ""
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Exclude (${excludedKeys.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        if (showChatPickerMode != null) {
                            OutlinedTextField(
                                value = dialogFilterQuery,
                                onValueChange = { dialogFilterQuery = it },
                                label = { Text("Filter chats") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val filtered = allDialogs.filter {
                                dialogFilterQuery.isBlank() || it.title.contains(dialogFilterQuery, ignoreCase = true)
                            }.take(40)
                            if (filtered.isEmpty()) {
                                Text(
                                    text = "No matching chats yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tg.textSecondary
                                )
                            } else {
                                filtered.forEach { d ->
                                    val isIncludeMode = showChatPickerMode == "include"
                                    val checked = if (isIncludeMode) d.dialogKey in includedKeys else d.dialogKey in excludedKeys
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                if (isIncludeMode) {
                                                    includedKeys = if (checked) includedKeys - d.dialogKey else includedKeys + d.dialogKey
                                                    if (!checked) excludedKeys = excludedKeys - d.dialogKey
                                                } else {
                                                    excludedKeys = if (checked) excludedKeys - d.dialogKey else excludedKeys + d.dialogKey
                                                    if (!checked) includedKeys = includedKeys - d.dialogKey
                                                }
                                            }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = null
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = d.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = tg.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = when {
                                                    d.isSavedMessages -> androidx.compose.ui.res.stringResource(com.example.R.string.saved_messages)
                                                    d.isChannel -> androidx.compose.ui.res.stringResource(com.example.R.string.folder_cat_channels)
                                                    d.isGroup -> androidx.compose.ui.res.stringResource(com.example.R.string.folder_cat_groups)
                                                    else -> androidx.compose.ui.res.stringResource(com.example.R.string.folder_cat_dm)
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tg.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (canDelete && !isNew) {
                item(key = "delete_btn") {
                    OutlinedButton(
                        onClick = { onDelete(folder) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TgRoseError),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("folder_rule_delete_button")
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete Folder")
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tg = LocalTelegramColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = tg.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
