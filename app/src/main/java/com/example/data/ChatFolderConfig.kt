package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Telegram-style customizable chat folder (tab) configuration.
 * Persisted locally in Key-Value storage so users can create, rename,
 * reorder, hide, delete, and configure include/exclude rules freely.
 */
data class ChatFolderConfig(
    val id: String,
    val title: String,
    val isBuiltIn: Boolean = false,
    val isAllChats: Boolean = false,
    val isVisible: Boolean = true,
    val includeContacts: Boolean = true,
    val includeNonContacts: Boolean = true,
    val includeGroups: Boolean = true,
    val includeChannels: Boolean = true,
    val includeSavedMessages: Boolean = true,
    val excludeMuted: Boolean = false,
    val excludeRead: Boolean = false,
    val excludeArchived: Boolean = true,
    val includedDialogKeys: Set<String> = emptySet(),
    val excludedDialogKeys: Set<String> = emptySet()
)

object ChatFolderDefaults {
    const val ID_ALL = "all"
    const val ID_UNREAD = "unread"
    const val ID_PERSONAL = "personal"
    const val ID_GROUPS = "groups"
    const val ID_CHANNELS = "channels"

    fun isDefaultTitleForId(folder: ChatFolderConfig): Boolean = when (folder.id) {
        ID_ALL -> folder.title.equals("All", ignoreCase = true)
        ID_UNREAD -> folder.title.equals("Unread", ignoreCase = true)
        ID_PERSONAL -> folder.title.equals("Personal", ignoreCase = true)
        ID_GROUPS -> folder.title.equals("Groups", ignoreCase = true)
        ID_CHANNELS -> folder.title.equals("Channels", ignoreCase = true)
        "preset_contacts" -> folder.title.equals("Contacts", ignoreCase = true)
        "preset_work" -> folder.title.equals("Work", ignoreCase = true)
        "preset_news" -> folder.title.equals("News", ignoreCase = true)
        "preset_unmuted" -> folder.title.equals("Important", ignoreCase = true)
        "preset_family" -> folder.title.equals("Family", ignoreCase = true)
        else -> false
    }

    fun defaultFolders(): List<ChatFolderConfig> = listOf(
        ChatFolderConfig(
            id = ID_ALL,
            title = "All",
            isBuiltIn = true,
            isAllChats = true,
            isVisible = true,
            excludeArchived = true
        ),
        ChatFolderConfig(
            id = ID_UNREAD,
            title = "Unread",
            isBuiltIn = true,
            isVisible = true,
            excludeRead = true,
            excludeArchived = true
        ),
        ChatFolderConfig(
            id = ID_PERSONAL,
            title = "Personal",
            isBuiltIn = true,
            isVisible = true,
            includeContacts = true,
            includeNonContacts = true,
            includeGroups = false,
            includeChannels = false,
            includeSavedMessages = true,
            excludeArchived = true
        ),
        ChatFolderConfig(
            id = ID_GROUPS,
            title = "Groups",
            isBuiltIn = true,
            isVisible = true,
            includeContacts = false,
            includeNonContacts = false,
            includeGroups = true,
            includeChannels = false,
            includeSavedMessages = false,
            excludeArchived = true
        ),
        ChatFolderConfig(
            id = ID_CHANNELS,
            title = "Channels",
            isBuiltIn = true,
            isVisible = true,
            includeContacts = false,
            includeNonContacts = false,
            includeGroups = false,
            includeChannels = true,
            includeSavedMessages = false,
            excludeArchived = true
        )
    )

    fun recommendedPresets(): List<ChatFolderConfig> = listOf(
        ChatFolderConfig(
            id = "preset_contacts",
            title = "Contacts",
            includeContacts = true,
            includeNonContacts = false,
            includeGroups = false,
            includeChannels = false,
            includeSavedMessages = true
        ),
        ChatFolderConfig(
            id = "preset_work",
            title = "Work",
            includeContacts = true,
            includeNonContacts = false,
            includeGroups = true,
            includeChannels = true,
            includeSavedMessages = false
        ),
        ChatFolderConfig(
            id = "preset_news",
            title = "News",
            includeContacts = false,
            includeNonContacts = false,
            includeGroups = false,
            includeChannels = true,
            includeSavedMessages = false
        ),
        ChatFolderConfig(
            id = "preset_unmuted",
            title = "Important",
            includeContacts = true,
            includeNonContacts = true,
            includeGroups = true,
            includeChannels = true,
            includeSavedMessages = true,
            excludeMuted = true
        ),
        ChatFolderConfig(
            id = "preset_family",
            title = "Family",
            includeContacts = true,
            includeNonContacts = false,
            includeGroups = true,
            includeChannels = false,
            includeSavedMessages = false
        )
    )

    fun newCustomFolder(title: String = "New Folder"): ChatFolderConfig = ChatFolderConfig(
        id = "custom_${UUID.randomUUID().toString().take(8)}",
        title = title.trim().ifBlank { "New Folder" }.take(24),
        isBuiltIn = false,
        isAllChats = false,
        isVisible = true,
        includeContacts = true,
        includeNonContacts = false,
        includeGroups = true,
        includeChannels = false,
        includeSavedMessages = false,
        excludeMuted = false,
        excludeRead = false,
        excludeArchived = true
    )

    fun sanitize(folders: List<ChatFolderConfig>): List<ChatFolderConfig> {
        val cleaned = folders
            .distinctBy { it.id }
            .map { f ->
                f.copy(
                    title = f.title.trim().ifBlank { if (f.isAllChats) "All" else "Folder" }.take(24)
                )
            }
        if (cleaned.isEmpty()) return defaultFolders()
        return if (cleaned.any { it.isVisible }) {
            cleaned
        } else {
            val firstIdx = cleaned.indexOfFirst { it.isAllChats }.takeIf { it >= 0 } ?: 0
            cleaned.mapIndexed { idx, f -> if (idx == firstIdx) f.copy(isVisible = true) else f }
        }
    }

    fun matches(
        folder: ChatFolderConfig,
        dialog: DialogItem,
        contactPubkeys: Set<String>,
        trustedPubkeys: Set<String>
    ): Boolean {
        if (dialog.dialogKey in folder.excludedDialogKeys) return false
        if (dialog.dialogKey in folder.includedDialogKeys) return true
        if (folder.excludeArchived && dialog.isArchived) return false
        if (folder.excludeMuted && dialog.isMuted) return false
        if (folder.excludeRead && dialog.unreadCount <= 0) return false
        if (folder.isAllChats) return true

        return when {
            dialog.isSavedMessages -> folder.includeSavedMessages
            dialog.isChannel -> folder.includeChannels
            dialog.isGroup -> folder.includeGroups
            dialog.pubkeyOrGroupId in contactPubkeys || dialog.pubkeyOrGroupId in trustedPubkeys -> folder.includeContacts
            else -> folder.includeNonContacts
        }
    }

    fun filterDialogs(
        folder: ChatFolderConfig,
        dialogs: List<DialogItem>,
        contactPubkeys: Set<String>,
        trustedPubkeys: Set<String>,
        searchQuery: String = ""
    ): List<DialogItem> {
        val base = dialogs.filter { matches(folder, it, contactPubkeys, trustedPubkeys) }
        if (searchQuery.isBlank()) return base
        return base.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.lastText.contains(searchQuery, ignoreCase = true) ||
                it.subtitle.contains(searchQuery, ignoreCase = true)
        }
    }

    fun unreadCount(
        folder: ChatFolderConfig,
        dialogs: List<DialogItem>,
        contactPubkeys: Set<String>,
        trustedPubkeys: Set<String>
    ): Int = dialogs.count {
        !it.isArchived && it.unreadCount > 0 && matches(folder, it, contactPubkeys, trustedPubkeys)
    }

    fun summarizeRules(folder: ChatFolderConfig): String {
        if (folder.isAllChats && folder.excludedDialogKeys.isEmpty() && !folder.excludeMuted && !folder.excludeRead) {
            return if (folder.excludeArchived) "All active chats" else "All chats including archived"
        }
        val parts = buildList {
            if (folder.isAllChats) {
                add("All types")
            } else {
                if (folder.includeContacts) add("Contacts")
                if (folder.includeNonContacts) add("Non-Contacts")
                if (folder.includeGroups) add("Groups")
                if (folder.includeChannels) add("Channels")
                if (folder.includeSavedMessages) add("Saved")
            }
            if (folder.excludeRead) add("Unread only")
            if (folder.excludeMuted) add("No muted")
            if (!folder.excludeArchived) add("+Archived")
            if (folder.includedDialogKeys.isNotEmpty()) add("+${folder.includedDialogKeys.size} pinned")
            if (folder.excludedDialogKeys.isNotEmpty()) add("-${folder.excludedDialogKeys.size} hidden")
        }
        return if (parts.isEmpty()) "Manual chats only" else parts.joinToString(" • ")
    }

    fun encode(folders: List<ChatFolderConfig>): String {
        val arr = JSONArray()
        sanitize(folders).forEach { f ->
            arr.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("title", f.title)
                    put("builtIn", f.isBuiltIn)
                    put("all", f.isAllChats)
                    put("visible", f.isVisible)
                    put("c", f.includeContacts)
                    put("nc", f.includeNonContacts)
                    put("g", f.includeGroups)
                    put("ch", f.includeChannels)
                    put("sv", f.includeSavedMessages)
                    put("exMuted", f.excludeMuted)
                    put("exRead", f.excludeRead)
                    put("exArch", f.excludeArchived)
                    put("inc", JSONArray(f.includedDialogKeys.toList()))
                    put("exc", JSONArray(f.excludedDialogKeys.toList()))
                }
            )
        }
        return arr.toString()
    }

    fun decode(raw: String?): List<ChatFolderConfig> {
        if (raw.isNullOrBlank()) return defaultFolders()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<ChatFolderConfig>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { continue }
                val incArr = obj.optJSONArray("inc")
                val excArr = obj.optJSONArray("exc")
                val incSet = buildSet {
                    if (incArr != null) {
                        for (j in 0 until incArr.length()) {
                            incArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                }
                val excSet = buildSet {
                    if (excArr != null) {
                        for (j in 0 until excArr.length()) {
                            excArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                }
                list.add(
                    ChatFolderConfig(
                        id = id,
                        title = obj.optString("title", "Folder"),
                        isBuiltIn = obj.optBoolean("builtIn", false),
                        isAllChats = obj.optBoolean("all", false),
                        isVisible = obj.optBoolean("visible", true),
                        includeContacts = obj.optBoolean("c", true),
                        includeNonContacts = obj.optBoolean("nc", true),
                        includeGroups = obj.optBoolean("g", true),
                        includeChannels = obj.optBoolean("ch", true),
                        includeSavedMessages = obj.optBoolean("sv", true),
                        excludeMuted = obj.optBoolean("exMuted", false),
                        excludeRead = obj.optBoolean("exRead", false),
                        excludeArchived = obj.optBoolean("exArch", true),
                        includedDialogKeys = incSet,
                        excludedDialogKeys = excSet
                    )
                )
            }
            sanitize(list)
        }.getOrElse { defaultFolders() }
    }
}
