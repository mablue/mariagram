package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val pubkey: String,
    val name: String? = null,
    val about: String? = null,
    val picture: String? = null,
    val nip05: String? = null,
    val updatedAt: Long = 0L,
    val isContact: Boolean = false,
    val inboxRelaysJson: String? = null,
    val avatarJson: String? = null,
    val geohash: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val tags: String = ""
)

@Entity(tableName = "groups_")
data class GroupEntity(
    @PrimaryKey val chatKey: String,
    val relay: String,
    val groupId: String,
    val name: String? = null,
    val about: String? = null,
    val picture: String? = null,
    val memberCount: Int = 1,
    val isChannel: Boolean = false,
    val isJoined: Boolean = true,
    val geohash: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val ownerPubkey: String? = null,
    val isBroadcastOnly: Boolean = false,
    val slowModeSec: Int = 0,
    val canSendMedia: Boolean = true,
    val canSendLinks: Boolean = true,
    val canAddMembers: Boolean = true,
    val antiSpamEnabled: Boolean = true,
    val blockedWords: String = "",
    val tags: String = ""
)

@Entity(
    tableName = "group_members",
    primaryKeys = ["chatKey", "pubkey"]
)
data class GroupMemberEntity(
    val chatKey: String,
    val pubkey: String,
    val role: String = "MEMBER", // OWNER, ADMIN, MOD, MEMBER, MUTED, BANNED
    val mutedUntilSec: Long = 0L
)

@Entity(tableName = "media")
data class MediaEntity(
    @PrimaryKey val mediaId: String,
    val url: String,
    val sha256: String? = null,
    val keyHex: String? = null,
    val nonceHex: String? = null,
    val mime: String? = null,
    val size: Long = 0L,
    val name: String? = null,
    val width: Int = 0,
    val height: Int = 0,
    val localPath: String? = null
)

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["eventId"], unique = true),
        Index(value = ["dialogKey", "dateSec", "id"])
    ]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val eventId: String,
    val dialogKey: String,
    val senderPubkey: String,
    val isOutgoing: Boolean,
    val dateSec: Long,
    val text: String,
    val mediaId: String? = null,
    val unread: Boolean = false,
    val replyToEventId: String? = null,
    val replyToText: String? = null,
    val replyToSender: String? = null,
    val reactionsJson: String? = null,
    val isEdited: Boolean = false,
    val expiresAtSec: Long = 0L,
    val scheduledAtSec: Long = 0L,
    val messageType: String = "TEXT", // TEXT, MEDIA, VOICE, POLL, LOCATION, STICKER, MINIAPP, SYSTEM
    val extraJson: String? = null
)

@Entity(tableName = "dialog_states")
data class DialogStateEntity(
    @PrimaryKey val dialogKey: String,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isMuted: Boolean = false,
    val draftText: String = "",
    val pinnedAt: Long = 0L,
    val pinnedEventId: String? = null,
    val pinnedPreview: String? = null,
    val autoDeleteSec: Long = 0L,
    val isSecretChat: Boolean = false,
    val screenshotProtected: Boolean = false,
    val lastSentAtSec: Long = 0L
)

@Entity(tableName = "stories")
data class StoryEntity(
    @PrimaryKey val eventId: String,
    val pubkey: String,
    val text: String,
    val imageUrl: String? = null,
    val createdAt: Long,
    val viewed: Boolean = false
)

@Entity(tableName = "bots_apps")
data class BotAppEntity(
    @PrimaryKey val botId: String,
    val name: String,
    val username: String,
    val description: String,
    val botPubkey: String,
    val botSecretHex: String,
    val appType: String, // BOT, GAME, MINIAPP
    val gameKind: String, // TICTACTOE, TAPPER, QUIZ, DICE, CUSTOM_APP
    val commandsJson: String, // JSON array of {cmd, reply}
    val highScore: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long
)

@Entity(tableName = "moderation_flags")
data class ModerationFlagEntity(
    @PrimaryKey val targetKey: String, // user:<pubkey>, group:<chatKey>, msg:<eventId>
    val targetType: String, // USER, GROUP, CHANNEL, MESSAGE
    val displayName: String = "",
    val isHidden: Boolean = false,
    val isReported: Boolean = false,
    val reportReason: String = "",
    val updatedAt: Long = 0L
)

@Entity(tableName = "kv")
data class KvEntity(
    @PrimaryKey val k: String,
    val v: String
)

data class DialogSummaryRow(
    val dialogKey: String,
    val lastText: String,
    val lastDateSec: Long,
    val lastOutgoing: Boolean,
    val lastMediaId: String?,
    val unreadCount: Int
)
