package com.example.data

import com.example.nostr.Bech32
import com.example.nostr.NostrCrypto
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.random.Random

data class AdminPermissions(
    val canChangeInfo: Boolean = false,
    val canDeleteMessages: Boolean = false,
    val canBanUsers: Boolean = false,
    val canInviteUsers: Boolean = true,
    val canPinMessages: Boolean = false,
    val canManagePolls: Boolean = true,
    val canPromoteAdmins: Boolean = false,
    val canEditMessages: Boolean = false
) {
    fun toJson(): String = JSONObject()
        .put("type", "ADMIN")
        .put("canChangeInfo", canChangeInfo)
        .put("canDeleteMessages", canDeleteMessages)
        .put("canBanUsers", canBanUsers)
        .put("canInviteUsers", canInviteUsers)
        .put("canPinMessages", canPinMessages)
        .put("canManagePolls", canManagePolls)
        .put("canPromoteAdmins", canPromoteAdmins)
        .put("canEditMessages", canEditMessages)
        .toString()

    companion object {
        fun ownerDefaults() = AdminPermissions(
            canChangeInfo = true,
            canDeleteMessages = true,
            canBanUsers = true,
            canInviteUsers = true,
            canPinMessages = true,
            canManagePolls = true,
            canPromoteAdmins = true,
            canEditMessages = true
        )

        fun adminDefaults() = AdminPermissions(
            canChangeInfo = true,
            canDeleteMessages = true,
            canBanUsers = true,
            canInviteUsers = true,
            canPinMessages = true,
            canManagePolls = true,
            canPromoteAdmins = false,
            canEditMessages = true
        )

        fun modDefaults() = AdminPermissions(
            canChangeInfo = false,
            canDeleteMessages = true,
            canBanUsers = true,
            canInviteUsers = true,
            canPinMessages = true,
            canManagePolls = true,
            canPromoteAdmins = false,
            canEditMessages = false
        )

        fun fromMember(member: GroupMemberEntity?): AdminPermissions {
            val role = member?.role ?: GroupRoles.MEMBER
            if (role == GroupRoles.OWNER) return ownerDefaults()
            if (!GroupRoles.isPrivileged(role)) return AdminPermissions(canInviteUsers = false, canManagePolls = false)
            val fallback = if (role == GroupRoles.ADMIN) adminDefaults() else modDefaults()
            val raw = member?.permissionsJson.orEmpty()
            if (raw.isBlank()) return fallback
            return runCatching {
                val obj = JSONObject(raw)
                AdminPermissions(
                    canChangeInfo = obj.optBoolean("canChangeInfo", fallback.canChangeInfo),
                    canDeleteMessages = obj.optBoolean("canDeleteMessages", fallback.canDeleteMessages),
                    canBanUsers = obj.optBoolean("canBanUsers", fallback.canBanUsers),
                    canInviteUsers = obj.optBoolean("canInviteUsers", fallback.canInviteUsers),
                    canPinMessages = obj.optBoolean("canPinMessages", fallback.canPinMessages),
                    canManagePolls = obj.optBoolean("canManagePolls", fallback.canManagePolls),
                    canPromoteAdmins = obj.optBoolean("canPromoteAdmins", fallback.canPromoteAdmins),
                    canEditMessages = obj.optBoolean("canEditMessages", fallback.canEditMessages)
                )
            }.getOrDefault(fallback)
        }
    }
}

data class MemberRestrictions(
    val canSendText: Boolean = true,
    val canSendMedia: Boolean = true,
    val canSendLinks: Boolean = true,
    val canSendPolls: Boolean = true,
    val canSendStickers: Boolean = true
) {
    fun toJson(): String = JSONObject()
        .put("type", "MEMBER")
        .put("canSendText", canSendText)
        .put("canSendMedia", canSendMedia)
        .put("canSendLinks", canSendLinks)
        .put("canSendPolls", canSendPolls)
        .put("canSendStickers", canSendStickers)
        .toString()

    companion object {
        fun defaultAllowed() = MemberRestrictions()
        fun readOnly() = MemberRestrictions(
            canSendText = false,
            canSendMedia = false,
            canSendLinks = false,
            canSendPolls = false,
            canSendStickers = false
        )

        fun fromMember(member: GroupMemberEntity?): MemberRestrictions {
            if (member == null) return defaultAllowed()
            if (member.role == GroupRoles.BANNED || member.role == GroupRoles.MUTED) {
                return readOnly()
            }
            if (GroupRoles.isPrivileged(member.role)) return defaultAllowed()
            val raw = member.permissionsJson
            if (raw.isBlank()) return defaultAllowed()
            return runCatching {
                val obj = JSONObject(raw)
                if (obj.optString("type") == "ADMIN") return defaultAllowed()
                MemberRestrictions(
                    canSendText = obj.optBoolean("canSendText", true),
                    canSendMedia = obj.optBoolean("canSendMedia", true),
                    canSendLinks = obj.optBoolean("canSendLinks", true),
                    canSendPolls = obj.optBoolean("canSendPolls", true),
                    canSendStickers = obj.optBoolean("canSendStickers", true)
                )
            }.getOrDefault(defaultAllowed())
        }
    }
}

object GroupRoles {
    const val OWNER = "OWNER"
    const val ADMIN = "ADMIN"
    const val MOD = "MOD"
    const val MEMBER = "MEMBER"
    const val MUTED = "MUTED"
    const val BANNED = "BANNED"

    fun isPrivileged(role: String?): Boolean =
        role == OWNER || role == ADMIN || role == MOD

    fun hasAdminPermission(
        member: GroupMemberEntity?,
        check: (AdminPermissions) -> Boolean
    ): Boolean {
        val role = member?.role ?: return false
        if (role == OWNER) return true
        if (!isPrivileged(role)) return false
        return check(AdminPermissions.fromMember(member))
    }

    fun canModerate(actorRole: String?, targetRole: String?): Boolean {
        val actorRank = rank(actorRole)
        val targetRank = rank(targetRole)
        return actorRank >= 3 && actorRank > targetRank
    }

    fun rank(role: String?): Int = when (role) {
        OWNER -> 5
        ADMIN -> 4
        MOD -> 3
        MEMBER -> 2
        MUTED -> 1
        BANNED -> 0
        else -> 2
    }

    fun label(role: String?): String = when (role) {
        OWNER -> "Owner"
        ADMIN -> "Admin"
        MOD -> "Moderator"
        MUTED -> "Muted"
        BANNED -> "Banned"
        else -> "Member"
    }
}

sealed class AntiSpamVerdict {
    data object Allowed : AntiSpamVerdict()
    data class Blocked(
        val reason: String,
        val autoMute: Boolean = false,
        val isModerationRule: Boolean = false
    ) : AntiSpamVerdict()
}

object SpamShield {
    private val LINK_REGEX = Regex("(?i)(https?://|t\\.me/|wss?://|[a-z0-9-]+\\.(com|org|net|io|xyz|top|ru|cc)/\\S*)")

    fun evaluate(
        group: GroupEntity,
        senderRole: String,
        text: String,
        recentBySender: List<MessageEntity>,
        nowSec: Long,
        senderMember: GroupMemberEntity? = null,
        messageType: String = "TEXT"
    ): AntiSpamVerdict {
        val effectiveRole = if (
            senderRole == GroupRoles.MUTED &&
            senderMember != null &&
            senderMember.mutedUntilSec > 0L &&
            nowSec > senderMember.mutedUntilSec
        ) {
            GroupRoles.MEMBER
        } else {
            senderRole
        }

        if (effectiveRole == GroupRoles.BANNED) {
            return AntiSpamVerdict.Blocked("User is banned from this group.", isModerationRule = true)
        }
        if (effectiveRole == GroupRoles.MUTED) {
            return AntiSpamVerdict.Blocked("Member is currently muted.", isModerationRule = true)
        }
        val isStaff = GroupRoles.isPrivileged(effectiveRole)
        if (group.isBroadcastOnly && !isStaff) {
            return AntiSpamVerdict.Blocked("Only owners and admins can post in this broadcast channel.", isModerationRule = true)
        }
        if (isStaff) return AntiSpamVerdict.Allowed

        val restrictions = MemberRestrictions.fromMember(senderMember)
        when (messageType) {
            "MEDIA", "VOICE" -> if (!restrictions.canSendMedia || !group.canSendMedia) {
                return AntiSpamVerdict.Blocked("Media sending is restricted for this member.", isModerationRule = true)
            }
            "POLL" -> if (!restrictions.canSendPolls) {
                return AntiSpamVerdict.Blocked("Creating polls is restricted for this member.", isModerationRule = true)
            }
            "STICKER" -> if (!restrictions.canSendStickers) {
                return AntiSpamVerdict.Blocked("Sending stickers is restricted for this member.", isModerationRule = true)
            }
            else -> if (!restrictions.canSendText) {
                return AntiSpamVerdict.Blocked("Text messaging is restricted for this member.", isModerationRule = true)
            }
        }

        if (group.slowModeSec > 0) {
            val last = recentBySender.firstOrNull()?.dateSec ?: 0L
            val wait = group.slowModeSec - (nowSec - last)
            if (last > 0L && wait > 0L) {
                return AntiSpamVerdict.Blocked("Slow mode active: wait ${wait}s before sending again.", isModerationRule = true)
            }
        }

        if ((!group.canSendLinks || !restrictions.canSendLinks) && LINK_REGEX.containsMatchIn(text)) {
            return AntiSpamVerdict.Blocked("Links are disabled by group anti-spam rules.")
        }

        val words = group.blockedWords.split(',').map { it.trim().lowercase(Locale.US) }.filter { it.isNotEmpty() }
        val lower = text.lowercase(Locale.US)
        val matchedWord = words.firstOrNull { lower.contains(it) }
        if (matchedWord != null) {
            return AntiSpamVerdict.Blocked("Blocked by word filter.")
        }

        if (group.antiSpamEnabled) {
            val last10s = recentBySender.count { nowSec - it.dateSec <= 10L }
            if (last10s >= 4) {
                return AntiSpamVerdict.Blocked("Anti-spam flood protection triggered. Auto-muted.", autoMute = true)
            }
            val dupes = recentBySender.count {
                nowSec - it.dateSec <= 25L && it.text.trim().equals(text.trim(), ignoreCase = true)
            }
            if (dupes >= 2 && text.isNotBlank()) {
                return AntiSpamVerdict.Blocked("Duplicate spam message blocked.", autoMute = false)
            }
        }
        return AntiSpamVerdict.Allowed
    }
}

enum class DmSpamRisk {
    CLEAN,
    UNKNOWN_STRANGER,
    SPAM_SCAM
}

data class DmSpamVerdict(
    val risk: DmSpamRisk,
    val reason: String = "",
    val score: Int = 0
)

object DmSpamShield {
    private val SCAM_PHRASES = listOf(
        "bet you won't dare",
        "bet you wont dare",
        "won't dare to open",
        "wont dare to open",
        "dare to open it",
        "copy it and",
        "delete this soon",
        "open it before i change",
        "before i change my mind",
        "something i want to share only with",
        "share only with",
        "sent you a private",
        "check this out before",
        "click here before",
        "seed phrase",
        "recovery phrase",
        "mnemonic phrase",
        "secret phrase",
        "double your btc",
        "double your bitcoin",
        "claim your reward",
        "claim your airdrop",
        "crypto giveaway",
        "guaranteed profit",
        "passive income",
        "investment opportunity",
        "whatsapp me",
        "telegram me",
        "onlyfans.com"
    )

    private val SUSPICIOUS_SHORTENER_OR_TLD = Regex(
        "(?i)(t\\.me/\\S+|telegram\\.me/\\S+|wa\\.me/\\S+|bit\\.ly/\\S+|tinyurl\\.com/\\S+|rb\\.gy/\\S+|goo\\.su/\\S+|clck\\.ru/\\S+|cutt\\.ly/\\S+|is\\.gd/\\S+|[a-z0-9-]+\\.(xyz|top|ru|cc|click|link|vip|club|icu|buzz)/\\S*)"
    )

    private val GENERAL_LINK = Regex("(?i)(https?://\\S+|www\\.\\S+)")

    private val EXPLICIT_DOMAINS_OR_KEYWORDS = Regex(
        "(?i)(\\b(porn|porno|pornhub|pornographic|onlyfans|xvideos|xnxx|xhamster|chaturbate|stripchat|camgirl|cam4|bongacams|fansly|escort|nsfw|xxx|nude|nudes|sexting|hookup|sugar\\s*daddy|sugar\\s*baby|adult\\s*video|live\\s*cam|hentai|brazzers|erotica)\\b|سکس|پورن|شهوتی|لختی|صیغه|اسکورت|عکس\\s*لخت|فیلم\\s*سکسی)"
    )

    private val BOT_HANDLE_REGEX = Regex("^[A-Za-z]{4,14}[0-9][A-Za-z0-9]{2,6}$")
    private val ZERO_WIDTH_REGEX = Regex("[\\u200B-\\u200D\\u2060\\uFEFF]")

    fun isExplicitOrUnsafe(vararg fields: String?): Boolean {
        return fields.any { raw ->
            !raw.isNullOrBlank() && EXPLICIT_DOMAINS_OR_KEYWORDS.containsMatchIn(raw)
        }
    }

    fun classify(
        text: String,
        senderName: String? = null,
        senderAbout: String? = null,
        hasMedia: Boolean = false
    ): DmSpamVerdict {
        val raw = text.trim()
        val normalized = raw
            .replace('\u2019', '\'')
            .replace('\u2018', '\'')
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale.US)
        val normalizedAbout = (senderAbout ?: "").lowercase(Locale.US)

        var score = 0
        val reasons = mutableListOf<String>()

        if (isExplicitOrUnsafe(raw, senderName, senderAbout)) {
            score += 95
            reasons.add("Blocked unsafe/explicit content")
        }

        val matchedScam = SCAM_PHRASES.firstOrNull { normalized.contains(it) }
        if (matchedScam != null) {
            score += 85
            reasons.add("Phishing / scam lure")
        }

        val zeroWidthCount = ZERO_WIDTH_REGEX.findAll(raw).count()
        if (zeroWidthCount >= 2) {
            score += 75
            reasons.add("Invisible Unicode obfuscation")
        }

        val hasSuspiciousLink = SUSPICIOUS_SHORTENER_OR_TLD.containsMatchIn(normalized)
        val hasGeneralLink = GENERAL_LINK.containsMatchIn(normalized)
        if (hasSuspiciousLink) {
            score += 45
            reasons.add("Suspicious shortener or promo link")
        } else if (hasGeneralLink) {
            score += 20
            reasons.add("Unsolicited link from unknown sender")
        }

        val cleanName = senderName?.trim().orEmpty()
        val looksLikeBotName = cleanName.isNotEmpty() && BOT_HANDLE_REGEX.matches(cleanName)
        val curiosityLure = normalized.contains("open it") ||
            normalized.contains("delete this") ||
            normalized.contains("only with you") ||
            normalized.contains("claim") ||
            normalized.contains("crypto") ||
            normalized.contains("wallet") ||
            normalized.contains("airdrop")
        if (curiosityLure && (hasSuspiciousLink || hasGeneralLink || looksLikeBotName)) {
            score += 25
            reasons.add("Suspicious lure phrasing")
        }
        if (looksLikeBotName && (curiosityLure || hasSuspiciousLink)) {
            score += 45
            reasons.add("Automated bot profile lure")
        }

        if (normalizedAbout.contains("onlyfans") ||
            normalizedAbout.contains("crypto signals") ||
            normalizedAbout.contains("dm for profit") ||
            normalizedAbout.contains("whatsapp me")
        ) {
            score += 70
            reasons.add("Spam bio keywords")
        }

        return when {
            score >= 60 -> DmSpamVerdict(
                risk = DmSpamRisk.SPAM_SCAM,
                reason = reasons.firstOrNull() ?: "Suspected DM spam / scam",
                score = score
            )
            else -> DmSpamVerdict(
                risk = DmSpamRisk.UNKNOWN_STRANGER,
                reason = "Message from unknown non-contact",
                score = score
            )
        }
    }
}

object SecretChatSecurity {
    private val EMOJI_POOL = listOf(
        "🔐", "🛡️", "⚡", "🦊", "🌊", "🔥", "🌙", "💎",
        "🛰️", "🧭", "🐉", "🗝️", "🎯", "🌈", "🪐", "🦉"
    )

    fun fingerprintEmojis(selfPubkey: String, peerPubkey: String): String {
        val sorted = listOf(selfPubkey, peerPubkey).sorted()
        val digest = NostrCrypto.sha256("mariagram-secret:${sorted[0]}:${sorted[1]}")
        return (0 until 4).joinToString(" ") { idx ->
            val byteVal = digest[idx].toInt() and 0xFF
            EMOJI_POOL[byteVal % EMOJI_POOL.size]
        }
    }

    fun fingerprintHex(selfPubkey: String, peerPubkey: String): String {
        val sorted = listOf(selfPubkey, peerPubkey).sorted()
        val digest = NostrCrypto.sha256("mariagram-secret:${sorted[0]}:${sorted[1]}")
        return Bech32.toHex(digest).take(16).uppercase(Locale.US).chunked(4).joinToString(" ")
    }
}

object BotEngine {
    const val KIND_CHANNEL_MANAGER = "CHANNEL_MANAGER"
    const val KIND_GROUP_ADMIN = "GROUP_ADMIN"
    const val KIND_DUEL_RPS = "DUEL_RPS"
    const val KIND_TICTACTOE = "TICTACTOE"
    const val KIND_QUIZ = "QUIZ"
    const val KIND_TAPPER = "TAPPER"
    const val KIND_DICE = "DICE"
    const val KIND_CUSTOM_APP = "CUSTOM_APP"

    fun engineLabel(gameKind: String): String = when (gameKind) {
        KIND_CHANNEL_MANAGER -> "Channel Manager"
        KIND_GROUP_ADMIN -> "Group Admin"
        KIND_DUEL_RPS -> "RPS Group Duel"
        KIND_TICTACTOE -> "XO Group Duel"
        KIND_QUIZ -> "Quiz Duel"
        KIND_TAPPER -> "10s Tapper"
        KIND_DICE -> "Dice Duel"
        else -> "Command Bot"
    }

    fun roleBadge(appType: String, gameKind: String): String = when (gameKind) {
        KIND_CHANNEL_MANAGER -> "CHANNEL MGR"
        KIND_GROUP_ADMIN -> "GROUP ADMIN"
        KIND_DUEL_RPS, KIND_TICTACTOE, KIND_QUIZ, KIND_DICE -> "GROUP DUEL"
        KIND_TAPPER -> "ARCADE"
        else -> appType
    }

    fun isDuelBot(gameKind: String): Boolean =
        gameKind in setOf(KIND_DUEL_RPS, KIND_TICTACTOE, KIND_QUIZ, KIND_DICE)

    fun buildCommandsJson(pairs: List<Pair<String, String>>): String {
        val arr = JSONArray()
        pairs.forEach { (cmd, reply) ->
            if (cmd.isNotBlank()) {
                arr.put(JSONObject().put("cmd", cmd.trim()).put("reply", reply.trim()))
            }
        }
        return arr.toString()
    }

    fun parseCommands(commandsJson: String): List<Pair<String, String>> {
        val trimmed = commandsJson.trim()
        if (trimmed.startsWith("{")) {
            val doc = com.example.bot.BotFlowDocument.decode(trimmed)
            return doc.toLegacyCommandPairs()
        }
        return runCatching {
            val arr = JSONArray(trimmed)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                val cmd = obj.optString("cmd")
                val reply = obj.optString("reply")
                if (cmd.isNotBlank()) cmd to reply else null
            }
        }.getOrDefault(emptyList())
    }

    fun templateCommandsFor(gameKind: String): List<Pair<String, String>> =
        com.example.bot.BotFlowTemplates.forKind(gameKind).toLegacyCommandPairs()

    fun evaluateSlashCommand(bot: BotAppEntity, rawInput: String): String {
        val clean = rawInput.trim()
        val cmds = parseCommands(bot.commandsJson)
        val matched = cmds.firstOrNull { (c, _) ->
            clean.equals(c, ignoreCase = true) || clean.startsWith("$c ", ignoreCase = true)
        }
        if (matched != null) return matched.second

        return when {
            clean.startsWith("/start", ignoreCase = true) ->
                "Welcome to ${bot.name} (@${bot.username}) — ${engineLabel(bot.gameKind)}.\n${bot.description}\nCommands: ${cmds.joinToString(", ") { it.first }.ifEmpty { "/help, /duel, /score" }}"
            clean.startsWith("/help", ignoreCase = true) ->
                "Available commands for ${bot.name}:\n" +
                    (cmds.map { "• ${it.first} — ${it.second.take(48)}" } +
                        listOf("• /duel — Launch group challenge", "• /roll — Roll 1..100", "• /score — Best score"))
                        .joinToString("\n")
            clean.startsWith("/duel", ignoreCase = true) || clean.startsWith("/challenge", ignoreCase = true) ->
                "⚔️ ${bot.name} duel invite ready! Tap 'Send to Chat' inside any group to start a match."
            clean.startsWith("/roll", ignoreCase = true) ->
                "🎲 ${bot.name} rolled: ${Random.nextInt(1, 101)}"
            clean.startsWith("/flip", ignoreCase = true) ->
                if (Random.nextBoolean()) "🪙 Heads!" else "🪙 Tails!"
            clean.startsWith("/score", ignoreCase = true) ->
                "🏆 High score in ${bot.name}: ${bot.highScore}"
            else ->
                "🤖 ${bot.name} received \"$clean\". Try /help or tap Launch."
        }
    }

    fun createBuiltInPresets(nowSec: Long): List<BotAppEntity> {
        fun makePair(): Pair<String, String> {
            val secHex = NostrCrypto.generateSecretKeyHex()
            val pubHex = NostrCrypto.derivePublicKeyHex(secHex) ?: secHex
            return pubHex to secHex
        }
        val (p1, s1) = makePair()
        val (p2, s2) = makePair()
        val (p3, s3) = makePair()
        val (p4, s4) = makePair()
        val (p5, s5) = makePair()
        val (p6, s6) = makePair()
        val (p7, s7) = makePair()
        return listOf(
            BotAppEntity(
                botId = "preset_channel_manager",
                name = "Channel Manager Pro",
                username = "channel_mgr_bot",
                description = "Admin-only visual flow: /post announcement card with buttons, /autopin & /poll creator.",
                botPubkey = p1,
                botSecretHex = s1,
                appType = "BOT",
                gameKind = KIND_CHANNEL_MANAGER,
                commandsJson = com.example.bot.BotFlowTemplates.channelManagerFlow().encode(),
                highScore = 0,
                isActive = true,
                createdAt = nowSec
            ),
            BotAppEntity(
                botId = "preset_group_guardian",
                name = "Group Guardian Admin",
                username = "group_admin_bot",
                description = "Admin-protected moderator flow: welcome card with Agree button, link blocker, delete, warn & mute.",
                botPubkey = p2,
                botSecretHex = s2,
                appType = "BOT",
                gameKind = KIND_GROUP_ADMIN,
                commandsJson = com.example.bot.BotFlowTemplates.groupGuardianFlow().encode(),
                highScore = 0,
                isActive = true,
                createdAt = nowSec - 1
            ),
            BotAppEntity(
                botId = "preset_game_rps_duel",
                name = "Group Duel Arena",
                username = "duel_arena_bot",
                description = "Interactive chat card game: challenge group members with Rock / Paper / Scissors buttons & streak score.",
                botPubkey = p3,
                botSecretHex = s3,
                appType = "GAME",
                gameKind = KIND_DUEL_RPS,
                commandsJson = com.example.bot.BotFlowTemplates.rpsDuelFlow().encode(),
                highScore = 0,
                isActive = true,
                createdAt = nowSec - 2
            ),
            BotAppEntity(
                botId = "preset_game_tictactoe",
                name = "Tic-Tac-Toe Duel",
                username = "xo_duel_bot",
                description = "Share interactive XO duel cards right inside any group chat.",
                botPubkey = p4,
                botSecretHex = s4,
                appType = "GAME",
                gameKind = KIND_TICTACTOE,
                commandsJson = com.example.bot.BotFlowTemplates.ticTacToeFlow().encode(),
                highScore = 0,
                isActive = true,
                createdAt = nowSec - 3
            ),
            BotAppEntity(
                botId = "preset_game_quiz",
                name = "Trivia Quiz Master",
                username = "quiz_master_bot",
                description = "Editable quiz card flow with multiple-choice buttons, instant feedback & point scoring.",
                botPubkey = p5,
                botSecretHex = s5,
                appType = "GAME",
                gameKind = KIND_QUIZ,
                commandsJson = com.example.bot.BotFlowTemplates.triviaQuizFlow().encode(),
                highScore = 0,
                isActive = true,
                createdAt = nowSec - 4
            ),
            BotAppEntity(
                botId = "preset_game_dice",
                name = "Dice & Coin Arena",
                username = "dice_coin_bot",
                description = "Random number & coin flip card flow with live roll counter and replay buttons.",
                botPubkey = p6,
                botSecretHex = s6,
                appType = "GAME",
                gameKind = KIND_DICE,
                commandsJson = com.example.bot.BotFlowTemplates.diceDuelFlow().encode(),
                highScore = 0,
                isActive = true,
                createdAt = nowSec - 5
            ),
            BotAppEntity(
                botId = "preset_api_reader",
                name = "Live HTTPS API Reader",
                username = "api_bridge_bot",
                description = "Example safe JSON API flow fetching live public HTTPS data into an interactive chat card.",
                botPubkey = p7,
                botSecretHex = s7,
                appType = "BOT",
                gameKind = KIND_CUSTOM_APP,
                commandsJson = com.example.bot.BotFlowTemplates.apiBridgeFlow().encode(),
                highScore = 0,
                isActive = true,
                createdAt = nowSec - 6
            )
        )
    }

    fun generateBotId(name: String): String {
        val slug = name.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "").take(12).ifEmpty { "app" }
        val suffix = ((System.currentTimeMillis().hashCode() and 0x7FFFFFFF) % 99999).toString()
        return "bot_${slug}_$suffix"
    }
}
