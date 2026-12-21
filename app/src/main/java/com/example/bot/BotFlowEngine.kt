package com.example.bot

import com.example.data.BotAppEntity
import com.example.data.BotEngine
import com.example.data.GroupRoles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.random.Random

enum class BotBlockCategory(val label: String) {
    TRIGGER("Trigger"),
    GUARD("Guard"),
    LOGIC("Logic & API"),
    ACTION("App Action")
}

enum class BotBlockType(
    val category: BotBlockCategory,
    val title: String,
    val shortBadge: String,
    val paramLabel: String,
    val paramPlaceholder: String,
    val secondaryLabel: String? = null,
    val secondaryPlaceholder: String? = null,
    val requiresAdminInGroup: Boolean = false
) {
    // --- TRIGGERS ---
    ON_COMMAND(
        category = BotBlockCategory.TRIGGER,
        title = "When /command",
        shortBadge = "CMD",
        paramLabel = "Slash command",
        paramPlaceholder = "/welcome"
    ),
    ON_KEYWORD(
        category = BotBlockCategory.TRIGGER,
        title = "When text contains",
        shortBadge = "WORD",
        paramLabel = "Keyword (comma-separated)",
        paramPlaceholder = "hello, hi, salam"
    ),
    ON_BUTTON_TAP(
        category = BotBlockCategory.TRIGGER,
        title = "When card button tapped",
        shortBadge = "BTN",
        paramLabel = "Button action id",
        paramPlaceholder = "play_rock"
    ),
    ON_MEMBER_JOIN(
        category = BotBlockCategory.TRIGGER,
        title = "When member joins",
        shortBadge = "JOIN",
        paramLabel = "Label",
        paramPlaceholder = "New member"
    ),

    // --- GUARDS / CONDITIONS ---
    REQUIRE_ADMIN(
        category = BotBlockCategory.GUARD,
        title = "Require Admin / Owner",
        shortBadge = "ADMIN",
        paramLabel = "Denied message",
        paramPlaceholder = "Only group admins or owners can run this command.",
        requiresAdminInGroup = true
    ),
    CHECK_LINK_BLOCK(
        category = BotBlockCategory.GUARD,
        title = "If message has link",
        shortBadge = "LINK",
        paramLabel = "Action hint",
        paramPlaceholder = "Stop & block external links"
    ),
    CHECK_WORD_BLOCK(
        category = BotBlockCategory.GUARD,
        title = "If forbidden word",
        shortBadge = "FILTER",
        paramLabel = "Words (comma-separated)",
        paramPlaceholder = "spam, scam, airdrop"
    ),
    CHECK_CONTAINS(
        category = BotBlockCategory.GUARD,
        title = "If text contains",
        shortBadge = "IF",
        paramLabel = "Required phrase",
        paramPlaceholder = "help"
    ),
    CHECK_SCORE_MIN(
        category = BotBlockCategory.GUARD,
        title = "If score ≥ value",
        shortBadge = "SCORE?",
        paramLabel = "Minimum score",
        paramPlaceholder = "5"
    ),

    // --- LOGIC & SAFE EXTERNAL API ---
    SET_VAR(
        category = BotBlockCategory.LOGIC,
        title = "Set variable",
        shortBadge = "VAR",
        paramLabel = "Variable name",
        paramPlaceholder = "topic",
        secondaryLabel = "Value",
        secondaryPlaceholder = "Announcements"
    ),
    INCREMENT_SCORE(
        category = BotBlockCategory.LOGIC,
        title = "Add score / counter",
        shortBadge = "+PTS",
        paramLabel = "Points delta",
        paramPlaceholder = "10"
    ),
    RANDOM_PICK(
        category = BotBlockCategory.LOGIC,
        title = "Pick random item",
        shortBadge = "PICK",
        paramLabel = "Choices (comma-separated)",
        paramPlaceholder = "Rock, Paper, Scissors"
    ),
    RANDOM_NUMBER(
        category = BotBlockCategory.LOGIC,
        title = "Roll random number",
        shortBadge = "ROLL",
        paramLabel = "Min",
        paramPlaceholder = "1",
        secondaryLabel = "Max",
        secondaryPlaceholder = "6"
    ),
    HTTPS_API_GET(
        category = BotBlockCategory.LOGIC,
        title = "Safe HTTPS JSON API",
        shortBadge = "API",
        paramLabel = "HTTPS URL",
        paramPlaceholder = "https://api.coinbase.com/v2/prices/BTC-USD/spot",
        secondaryLabel = "JSON field path (optional)",
        secondaryPlaceholder = "data.amount"
    ),

    // --- KNOWN BUILT-IN APP ACTIONS ---
    SEND_REPLY(
        category = BotBlockCategory.ACTION,
        title = "Send Reply Message",
        shortBadge = "REPLY",
        paramLabel = "Reply text ({{user}}, {{text}}, {{args}}, {{roll}}, {{pick}}, {{score}}, {{api_result}})",
        paramPlaceholder = "Hello {{user}}!"
    ),
    SEND_CARD(
        category = BotBlockCategory.ACTION,
        title = "Send Interactive Chat Card",
        shortBadge = "CARD",
        paramLabel = "Card title",
        paramPlaceholder = "Welcome!",
        secondaryLabel = "Body & buttons (format: Body text || Btn1:/cmd1, Btn2:/cmd2)",
        secondaryPlaceholder = "Tap a button below || Rules:/rules, Help:/help"
    ),
    SEND_POLL(
        category = BotBlockCategory.ACTION,
        title = "Create Chat Poll",
        shortBadge = "POLL",
        paramLabel = "Poll question",
        paramPlaceholder = "What topic is next?",
        secondaryLabel = "Options (comma-separated)",
        secondaryPlaceholder = "Android, Security, Games",
        requiresAdminInGroup = true
    ),
    PIN_MESSAGE(
        category = BotBlockCategory.ACTION,
        title = "Pin Latest Message",
        shortBadge = "PIN",
        paramLabel = "Note (optional)",
        paramPlaceholder = "Pinned by bot",
        requiresAdminInGroup = true
    ),
    SET_AUTO_DELETE(
        category = BotBlockCategory.ACTION,
        title = "Set Auto-Delete Timer",
        shortBadge = "TIMER",
        paramLabel = "Seconds (0 = off)",
        paramPlaceholder = "3600",
        requiresAdminInGroup = true
    ),
    WARN_MEMBER(
        category = BotBlockCategory.ACTION,
        title = "Warn Member",
        shortBadge = "WARN",
        paramLabel = "Warning reason",
        paramPlaceholder = "Please follow group rules.",
        requiresAdminInGroup = true
    ),
    DELETE_TRIGGER_MSG(
        category = BotBlockCategory.ACTION,
        title = "Delete Trigger Message",
        shortBadge = "DEL",
        paramLabel = "Log note",
        paramPlaceholder = "Removed by moderation rule",
        requiresAdminInGroup = true
    ),
    MUTE_MEMBER(
        category = BotBlockCategory.ACTION,
        title = "Mute Member",
        shortBadge = "MUTE",
        paramLabel = "Duration (minutes)",
        paramPlaceholder = "60",
        requiresAdminInGroup = true
    ),
    LAUNCH_GAME(
        category = BotBlockCategory.ACTION,
        title = "Open Game Duel Card",
        shortBadge = "GAME",
        paramLabel = "Game (DUEL_RPS, TICTACTOE, QUIZ, DICE, TAPPER)",
        paramPlaceholder = "DUEL_RPS"
    ),
    SHOW_ALERT(
        category = BotBlockCategory.ACTION,
        title = "Show Notice Banner",
        shortBadge = "ALERT",
        paramLabel = "Notice text",
        paramPlaceholder = "Action completed"
    );

    companion object {
        fun fromName(raw: String?): BotBlockType? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

data class BotFlowBlock(
    val id: String = "blk_${UUID.randomUUID().toString().take(8)}",
    val type: BotBlockType,
    val param: String = "",
    val secondary: String = "",
    val enabled: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("type", type.name)
        put("param", param)
        if (secondary.isNotBlank()) put("secondary", secondary)
        put("enabled", enabled)
    }

    companion object {
        fun fromJson(obj: JSONObject?): BotFlowBlock? {
            if (obj == null) return null
            val type = BotBlockType.fromName(obj.optString("type")) ?: return null
            return BotFlowBlock(
                id = obj.optString("id").ifBlank { "blk_${UUID.randomUUID().toString().take(8)}" },
                type = type,
                param = obj.optString("param", ""),
                secondary = obj.optString("secondary", ""),
                enabled = obj.optBoolean("enabled", true)
            )
        }
    }
}

data class BotCardButton(
    val label: String,
    val action: String
)

data class BotCardPayload(
    val botId: String,
    val botName: String,
    val botUsername: String,
    val botPubkey: String,
    val title: String,
    val body: String,
    val buttons: List<BotCardButton> = emptyList(),
    val adminOnly: Boolean = false,
    val allowMembersToInteract: Boolean = true,
    val badge: String = "BOT",
    val gameKind: String = BotEngine.KIND_CUSTOM_APP
) {
    fun toJsonString(): String = JSONObject().apply {
        put("botId", botId)
        put("botName", botName)
        put("botUsername", botUsername)
        put("botPubkey", botPubkey)
        put("title", title)
        put("body", body)
        put("adminOnly", adminOnly)
        put("allowMembers", allowMembersToInteract)
        put("badge", badge)
        put("gameKind", gameKind)
        val arr = JSONArray()
        buttons.forEach { b ->
            arr.put(JSONObject().put("label", b.label).put("action", b.action))
        }
        put("buttons", arr)
    }.toString()

    companion object {
        fun fromJsonString(raw: String?): BotCardPayload? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val obj = JSONObject(raw)
                val btnArr = obj.optJSONArray("buttons") ?: JSONArray()
                val buttons = (0 until btnArr.length()).mapNotNull { i ->
                    val b = btnArr.optJSONObject(i) ?: return@mapNotNull null
                    val label = b.optString("label").trim()
                    val action = b.optString("action").trim()
                    if (label.isNotEmpty() && action.isNotEmpty()) BotCardButton(label, action) else null
                }
                BotCardPayload(
                    botId = obj.optString("botId"),
                    botName = obj.optString("botName", "Bot"),
                    botUsername = obj.optString("botUsername", "bot"),
                    botPubkey = obj.optString("botPubkey", ""),
                    title = obj.optString("title", "Bot Action"),
                    body = obj.optString("body", ""),
                    buttons = buttons,
                    adminOnly = obj.optBoolean("adminOnly", false),
                    allowMembersToInteract = obj.optBoolean("allowMembers", true),
                    badge = obj.optString("badge", "BOT"),
                    gameKind = obj.optString("gameKind", BotEngine.KIND_CUSTOM_APP)
                )
            }.getOrNull()
        }
    }
}

data class BotFlowDocument(
    val version: Int = 2,
    val adminOnlyInGroups: Boolean = true,
    val allowMembersToInteract: Boolean = false,
    val showInChatAsCard: Boolean = true,
    val blocks: List<BotFlowBlock> = emptyList()
) {
    fun requiresAdminForAnyBlock(): Boolean =
        blocks.any { it.enabled && it.type.requiresAdminInGroup }

    fun encode(): String = JSONObject().apply {
        put("v", version)
        put("adminOnly", adminOnlyInGroups)
        put("allowMembers", allowMembersToInteract)
        put("showAsCard", showInChatAsCard)
        val blockArr = JSONArray()
        blocks.forEach { blockArr.put(it.toJson()) }
        put("blocks", blockArr)
        // Also mirror derived command pairs so legacy parsers stay compatible.
        val cmdArr = JSONArray()
        toLegacyCommandPairs().forEach { (cmd, reply) ->
            cmdArr.put(JSONObject().put("cmd", cmd).put("reply", reply))
        }
        put("commands", cmdArr)
    }.toString()

    fun toLegacyCommandPairs(): List<Pair<String, String>> {
        val pairs = mutableListOf<Pair<String, String>>()
        val enabled = blocks.filter { it.enabled }
        enabled.forEachIndexed { idx, block ->
            if (block.type == BotBlockType.ON_COMMAND && block.param.isNotBlank()) {
                val cmd = if (block.param.trim().startsWith("/")) block.param.trim() else "/${block.param.trim()}"
                // Look ahead for first reply or card until next trigger
                var desc = "Runs flow"
                for (j in idx + 1 until enabled.size) {
                    val next = enabled[j]
                    if (next.type.category == BotBlockCategory.TRIGGER) break
                    if (next.type == BotBlockType.SEND_REPLY && next.param.isNotBlank()) {
                        desc = next.param
                        break
                    }
                    if (next.type == BotBlockType.SEND_CARD && next.param.isNotBlank()) {
                        desc = next.param
                        break
                    }
                    if (next.type == BotBlockType.SEND_POLL && next.param.isNotBlank()) {
                        desc = "Poll: ${next.param}"
                        break
                    }
                }
                pairs.add(cmd to desc.take(120))
            }
        }
        return pairs.distinctBy { it.first.lowercase(Locale.US) }
    }

    fun moveBlock(fromIndex: Int, toIndex: Int): BotFlowDocument {
        if (fromIndex !in blocks.indices || toIndex !in blocks.indices || fromIndex == toIndex) return this
        val mutable = blocks.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return copy(blocks = mutable)
    }

    companion object {
        fun decode(raw: String?): BotFlowDocument {
            if (raw.isNullOrBlank()) return BotFlowDocument()
            val trimmed = raw.trim()
            if (trimmed.startsWith("{")) {
                return runCatching {
                    val obj = JSONObject(trimmed)
                    val arr = obj.optJSONArray("blocks") ?: JSONArray()
                    val blocks = (0 until arr.length()).mapNotNull { i ->
                        BotFlowBlock.fromJson(arr.optJSONObject(i))
                    }
                    BotFlowDocument(
                        version = obj.optInt("v", 2),
                        adminOnlyInGroups = obj.optBoolean("adminOnly", true),
                        allowMembersToInteract = obj.optBoolean("allowMembers", false),
                        showInChatAsCard = obj.optBoolean("showAsCard", true),
                        blocks = blocks
                    )
                }.getOrDefault(BotFlowDocument())
            }
            // Legacy JSONArray [{"cmd":"/hi","reply":"Hello"}] -> upgrade transparently to blocks
            return runCatching {
                val arr = JSONArray(trimmed)
                val blocks = mutableListOf<BotFlowBlock>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val cmd = obj.optString("cmd").trim()
                    val reply = obj.optString("reply").trim()
                    if (cmd.isNotEmpty()) {
                        blocks.add(BotFlowBlock(type = BotBlockType.ON_COMMAND, param = cmd))
                        blocks.add(BotFlowBlock(type = BotBlockType.SEND_REPLY, param = reply.ifEmpty { "Executed $cmd" }))
                    }
                }
                BotFlowDocument(
                    adminOnlyInGroups = true,
                    allowMembersToInteract = false,
                    showInChatAsCard = true,
                    blocks = blocks
                )
            }.getOrDefault(BotFlowDocument())
        }
    }
}

sealed class BotEmittedAction {
    data class ReplyText(val text: String) : BotEmittedAction()
    data class InteractiveCard(val payload: BotCardPayload) : BotEmittedAction()
    data class CreatePoll(val question: String, val options: List<String>) : BotEmittedAction()
    data class PinLatestMessage(val note: String) : BotEmittedAction()
    data class SetAutoDelete(val seconds: Long) : BotEmittedAction()
    data class WarnMember(val reason: String) : BotEmittedAction()
    data class DeleteTriggerMessage(val reason: String) : BotEmittedAction()
    data class MuteMember(val durationMinutes: Int) : BotEmittedAction()
    data class LaunchGame(val gameKind: String) : BotEmittedAction()
    data class Notice(val text: String) : BotEmittedAction()
    data class UpdateScore(val newScore: Int) : BotEmittedAction()
}

data class BotExecutionContext(
    val bot: BotAppEntity,
    val inputText: String,
    val senderName: String = "User",
    val senderRole: String = GroupRoles.OWNER,
    val isGroup: Boolean = false,
    val isChannel: Boolean = false,
    val chatName: String = "Chat",
    val isButtonTapOnPostedCard: Boolean = false,
    val existingVars: Map<String, String> = emptyMap(),
    val dryRun: Boolean = false,
    val randomSeed: Int? = null
)

data class BotFlowRunResult(
    val matched: Boolean,
    val allowed: Boolean,
    val deniedReason: String? = null,
    val trace: List<String> = emptyList(),
    val actions: List<BotEmittedAction> = emptyList(),
    val updatedVars: Map<String, String> = emptyMap()
)

object BotSafeHttp {
    private const val MAX_BODY_BYTES = 16 * 1024
    private const val TIMEOUT_MS = 4000

    fun isAllowedPublicHttpsUrl(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        val trimmed = rawUrl.trim()
        val parsed = runCatching { URL(trimmed) }.getOrNull() ?: return false
        if (!parsed.protocol.equals("https", ignoreCase = true)) return false
        val host = parsed.host.lowercase(Locale.US).trim()
        if (host.isBlank() || !host.contains('.')) return false
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal") || host.endsWith(".onion")) return false
        if (isBlockedLiteralIp(host)) return false
        return true
    }

    private fun isBlockedLiteralIp(host: String): Boolean {
        val clean = host.trim('[', ']')
        if (clean == "::1" || clean == "0:0:0:0:0:0:0:1") return true
        val parts = clean.split('.')
        if (parts.size == 4 && parts.all { it.toIntOrNull() in 0..255 }) {
            val a = parts[0].toInt()
            val b = parts[1].toInt()
            if (a == 0 || a == 10 || a == 127) return true
            if (a == 169 && b == 254) return true
            if (a == 172 && b in 16..31) return true
            if (a == 192 && b == 168) return true
            if (a >= 224) return true
        }
        return false
    }

    private fun isBlockedResolvedAddress(addr: InetAddress): Boolean {
        return addr.isAnyLocalAddress ||
            addr.isLoopbackAddress ||
            addr.isLinkLocalAddress ||
            addr.isSiteLocalAddress ||
            addr.isMulticastAddress
    }

    fun extractJsonPath(rawJson: String, path: String?): String {
        val cleanPath = path?.trim().orEmpty()
        if (cleanPath.isEmpty()) return rawJson.take(220)
        return runCatching {
            var current: Any? = JSONObject(rawJson)
            for (segment in cleanPath.split('.').map { it.trim() }.filter { it.isNotEmpty() }) {
                current = when (current) {
                    is JSONObject -> if (current.has(segment)) current.opt(segment) else return@runCatching ""
                    is JSONArray -> segment.toIntOrNull()?.let { idx -> current.opt(idx) } ?: return@runCatching ""
                    else -> return@runCatching ""
                }
            }
            current?.toString()?.take(220).orEmpty()
        }.getOrDefault(rawJson.take(180))
    }

    suspend fun safeGetJson(rawUrl: String, jsonPath: String? = null): Result<String> = withContext(Dispatchers.IO) {
        if (!isAllowedPublicHttpsUrl(rawUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Only public https:// URLs are allowed."))
        }
        runCatching {
            val url = URL(rawUrl.trim())
            val resolved = InetAddress.getAllByName(url.host)
            if (resolved.isEmpty() || resolved.any { isBlockedResolvedAddress(it) }) {
                throw SecurityException("Destination address is not permitted.")
            }
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/json, text/plain;q=0.8")
                setRequestProperty("User-Agent", "MariagramBotSandbox/2.0")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("HTTP $code")
                }
                val buf = ByteArray(MAX_BODY_BYTES)
                var total = 0
                BufferedInputStream(conn.inputStream).use { input ->
                    while (total < MAX_BODY_BYTES) {
                        val read = input.read(buf, total, MAX_BODY_BYTES - total)
                        if (read <= 0) break
                        total += read
                    }
                }
                val body = String(buf, 0, total, Charsets.UTF_8)
                extractJsonPath(body, jsonPath).ifBlank { "No matching field" }
            } finally {
                conn.disconnect()
            }
        }
    }
}

object BotFlowExecutor {
    private const val MAX_STEPS = 24
    private val LINK_REGEX = Regex("(?i)(https?://\\S+|t\\.me/\\S+|wss?://\\S+)")

    fun interpolate(template: String, vars: Map<String, String>): String {
        var result = template
        vars.forEach { (k, v) ->
            result = result.replace("{{$k}}", v)
        }
        return result
    }

    fun parseCardBodyAndButtons(rawSecondary: String): Pair<String, List<BotCardButton>> {
        val parts = rawSecondary.split("||", limit = 2)
        val body = parts[0].trim()
        val rawButtons = parts.getOrNull(1)?.trim().orEmpty()
        if (rawButtons.isBlank()) return body to emptyList()
        val buttons = rawButtons.split(',')
            .mapNotNull { entry ->
                val pair = entry.split(':', limit = 2)
                val label = pair.getOrNull(0)?.trim().orEmpty()
                val action = pair.getOrNull(1)?.trim().orEmpty()
                if (label.isNotEmpty() && action.isNotEmpty()) BotCardButton(label, action) else null
            }
            .take(6)
        return body to buttons
    }

    /**
     * Checks whether a given actor can deploy/run this bot flow in the active chat.
     */
    fun checkPermission(
        doc: BotFlowDocument,
        isGroup: Boolean,
        actorRole: String,
        isButtonTapOnPostedCard: Boolean,
        sectionBlocks: List<BotFlowBlock>
    ): String? {
        if (!isGroup) return null
        val isStaff = GroupRoles.isPrivileged(actorRole)
        if (isStaff) return null

        val hasAdminBlock = sectionBlocks.any { it.type.requiresAdminInGroup }
        if (hasAdminBlock) {
            return "Only group admins and owners can run moderation or management bot actions."
        }
        if (isButtonTapOnPostedCard && doc.allowMembersToInteract) {
            return null
        }
        if (doc.adminOnlyInGroups) {
            return "Only group admins and owners can trigger this bot."
        }
        return null
    }

    suspend fun execute(
        doc: BotFlowDocument,
        ctx: BotExecutionContext
    ): BotFlowRunResult {
        val enabled = doc.blocks.filter { it.enabled }
        val trace = mutableListOf<String>()
        val actions = mutableListOf<BotEmittedAction>()
        val input = ctx.inputText.trim()
        val rng = ctx.randomSeed?.let { Random(it) } ?: Random.Default

        // Split into trigger sections: [TRIGGER, ...steps until next TRIGGER]
        val sections = mutableListOf<Pair<BotFlowBlock?, List<BotFlowBlock>>>()
        var currentTrigger: BotFlowBlock? = null
        var currentSteps = mutableListOf<BotFlowBlock>()
        for (block in enabled) {
            if (block.type.category == BotBlockCategory.TRIGGER) {
                if (currentTrigger != null || currentSteps.isNotEmpty()) {
                    sections.add(currentTrigger to currentSteps)
                }
                currentTrigger = block
                currentSteps = mutableListOf()
            } else {
                currentSteps.add(block)
            }
        }
        if (currentTrigger != null || currentSteps.isNotEmpty()) {
            sections.add(currentTrigger to currentSteps)
        }

        val matchingSection = sections.firstOrNull { (trigger, _) ->
            when (trigger?.type) {
                BotBlockType.ON_COMMAND -> {
                    val cmd = trigger.param.trim().let { if (it.startsWith("/")) it else "/$it" }
                    cmd.length > 1 && (input.equals(cmd, ignoreCase = true) || input.startsWith("$cmd ", ignoreCase = true))
                }
                BotBlockType.ON_KEYWORD -> {
                    val keywords = trigger.param.split(',').map { it.trim().lowercase(Locale.US) }.filter { it.isNotEmpty() }
                    val lower = input.lowercase(Locale.US)
                    keywords.any { lower.contains(it) }
                }
                BotBlockType.ON_BUTTON_TAP -> {
                    val actionId = trigger.param.trim()
                    ctx.isButtonTapOnPostedCard && actionId.isNotEmpty() &&
                        (input.equals(actionId, ignoreCase = true) || input.equals("/$actionId", ignoreCase = true))
                }
                BotBlockType.ON_MEMBER_JOIN -> input.equals("__MEMBER_JOIN__", ignoreCase = true)
                null -> true
                else -> false
            }
        }

        if (matchingSection == null) {
            return BotFlowRunResult(
                matched = false,
                allowed = true,
                trace = listOf("No matching trigger block for \"$input\"")
            )
        }

        val (trigger, steps) = matchingSection
        if (trigger != null) {
            trace.add("Matched trigger: ${trigger.type.title} (${trigger.param})")
        }

        val deniedMsg = checkPermission(
            doc = doc,
            isGroup = ctx.isGroup,
            actorRole = ctx.senderRole,
            isButtonTapOnPostedCard = ctx.isButtonTapOnPostedCard,
            sectionBlocks = steps
        )
        if (deniedMsg != null) {
            trace.add("BLOCKED by role guard (role=${ctx.senderRole}): $deniedMsg")
            return BotFlowRunResult(
                matched = true,
                allowed = false,
                deniedReason = deniedMsg,
                trace = trace
            )
        }

        val args = if (trigger?.type == BotBlockType.ON_COMMAND) {
            val cmd = trigger.param.trim().let { if (it.startsWith("/")) it else "/$it" }
            input.removePrefix(cmd).trim()
        } else {
            input
        }
        val nowTime = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        val vars = ctx.existingVars.toMutableMap().apply {
            put("user", ctx.senderName)
            put("role", GroupRoles.label(ctx.senderRole))
            put("text", input)
            put("args", args)
            put("chat", ctx.chatName)
            put("time", nowTime)
            putIfAbsent("score", ctx.bot.highScore.toString())
            putIfAbsent("roll", "")
            putIfAbsent("pick", "")
            putIfAbsent("api_result", "")
        }
        var currentScore = vars["score"]?.toIntOrNull() ?: ctx.bot.highScore
        var executed = 0

        for (step in steps) {
            if (executed >= MAX_STEPS) {
                trace.add("Stopped at safety step limit ($MAX_STEPS)")
                break
            }
            executed++
            when (step.type) {
                BotBlockType.REQUIRE_ADMIN -> {
                    val isStaff = !ctx.isGroup || GroupRoles.isPrivileged(ctx.senderRole)
                    if (!isStaff) {
                        val msg = step.param.ifBlank { "Only group admins or owners can run this." }
                        trace.add("Guard REQUIRE_ADMIN failed for ${ctx.senderRole}")
                        return BotFlowRunResult(matched = true, allowed = false, deniedReason = msg, trace = trace, updatedVars = vars)
                    }
                    trace.add("Guard REQUIRE_ADMIN passed (${ctx.senderRole})")
                }
                BotBlockType.CHECK_LINK_BLOCK -> {
                    val hasLink = LINK_REGEX.containsMatchIn(input)
                    if (!hasLink) {
                        trace.add("Guard CHECK_LINK_BLOCK: no link found — stopping branch")
                        break
                    }
                    trace.add("Guard CHECK_LINK_BLOCK: link detected")
                }
                BotBlockType.CHECK_WORD_BLOCK -> {
                    val badWords = step.param.split(',').map { it.trim().lowercase(Locale.US) }.filter { it.isNotEmpty() }
                    val hit = badWords.firstOrNull { input.lowercase(Locale.US).contains(it) }
                    if (hit == null) {
                        trace.add("Guard CHECK_WORD_BLOCK: clean message — stopping branch")
                        break
                    }
                    vars["matched_word"] = hit
                    trace.add("Guard CHECK_WORD_BLOCK: matched '$hit'")
                }
                BotBlockType.CHECK_CONTAINS -> {
                    val phrase = step.param.trim()
                    if (phrase.isNotEmpty() && !input.contains(phrase, ignoreCase = true)) {
                        trace.add("Guard CHECK_CONTAINS failed ('$phrase')")
                        break
                    }
                    trace.add("Guard CHECK_CONTAINS passed")
                }
                BotBlockType.CHECK_SCORE_MIN -> {
                    val min = step.param.trim().toIntOrNull() ?: 0
                    if (currentScore < min) {
                        trace.add("Guard CHECK_SCORE_MIN failed ($currentScore < $min)")
                        break
                    }
                    trace.add("Guard CHECK_SCORE_MIN passed ($currentScore >= $min)")
                }
                BotBlockType.SET_VAR -> {
                    val key = step.param.trim().replace(Regex("[^a-zA-Z0-9_]"), "")
                    if (key.isNotEmpty()) {
                        val value = interpolate(step.secondary, vars)
                        vars[key] = value
                        trace.add("Set {{$key}} = \"$value\"")
                    }
                }
                BotBlockType.INCREMENT_SCORE -> {
                    val delta = step.param.trim().toIntOrNull() ?: 1
                    currentScore += delta
                    vars["score"] = currentScore.toString()
                    actions.add(BotEmittedAction.UpdateScore(currentScore))
                    trace.add("Score updated: $currentScore (+$delta)")
                }
                BotBlockType.RANDOM_PICK -> {
                    val choices = step.param.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    val picked = if (choices.isNotEmpty()) choices[rng.nextInt(choices.size)] else "Option"
                    vars["pick"] = picked
                    trace.add("Random pick: $picked")
                }
                BotBlockType.RANDOM_NUMBER -> {
                    val min = step.param.trim().toIntOrNull() ?: 1
                    val max = (step.secondary.trim().toIntOrNull() ?: 6).coerceAtLeast(min)
                    val roll = rng.nextInt(min, max + 1)
                    vars["roll"] = roll.toString()
                    trace.add("Rolled $roll ($min..$max)")
                }
                BotBlockType.HTTPS_API_GET -> {
                    val url = interpolate(step.param, vars).trim()
                    if (ctx.dryRun) {
                        vars["api_result"] = if (BotSafeHttp.isAllowedPublicHttpsUrl(url)) "[Live HTTPS OK]" else "[Blocked URL]"
                        trace.add("Dry-run API check: ${vars["api_result"]} ($url)")
                    } else {
                        val res = BotSafeHttp.safeGetJson(url, step.secondary)
                        res.onSuccess { value ->
                            vars["api_result"] = value
                            trace.add("HTTPS API returned: ${value.take(60)}")
                        }.onFailure { err ->
                            vars["api_result"] = "API error: ${err.message?.take(48) ?: "unreachable"}"
                            trace.add("HTTPS API blocked/failed: ${err.message}")
                        }
                    }
                }
                BotBlockType.SEND_REPLY -> {
                    val text = interpolate(step.param, vars).trim()
                    if (text.isNotEmpty()) {
                        actions.add(BotEmittedAction.ReplyText(text))
                        trace.add("Emit reply: \"${text.take(60)}\"")
                    }
                }
                BotBlockType.SEND_CARD -> {
                    val title = interpolate(step.param, vars).ifBlank { ctx.bot.name }
                    val (bodyTemplate, buttons) = parseCardBodyAndButtons(step.secondary)
                    val body = interpolate(bodyTemplate, vars).ifBlank { ctx.bot.description }
                    val card = BotCardPayload(
                        botId = ctx.bot.botId,
                        botName = ctx.bot.name,
                        botUsername = ctx.bot.username,
                        botPubkey = ctx.bot.botPubkey,
                        title = title,
                        body = body,
                        buttons = buttons.map { b -> BotCardButton(interpolate(b.label, vars), interpolate(b.action, vars)) },
                        adminOnly = doc.adminOnlyInGroups && !doc.allowMembersToInteract,
                        allowMembersToInteract = doc.allowMembersToInteract,
                        badge = BotEngine.roleBadge(ctx.bot.appType, ctx.bot.gameKind),
                        gameKind = ctx.bot.gameKind
                    )
                    actions.add(BotEmittedAction.InteractiveCard(card))
                    trace.add("Emit interactive chat card: \"$title\" (${buttons.size} buttons)")
                }
                BotBlockType.SEND_POLL -> {
                    val question = interpolate(step.param, vars).ifBlank { "Quick Poll" }
                    val options = step.secondary.split(',').map { interpolate(it.trim(), vars) }.filter { it.isNotEmpty() }
                    if (options.size >= 2) {
                        actions.add(BotEmittedAction.CreatePoll(question, options.take(6)))
                        trace.add("Create poll: \"$question\" (${options.size} options)")
                    }
                }
                BotBlockType.PIN_MESSAGE -> {
                    val note = interpolate(step.param, vars).ifBlank { "Pinned by @${ctx.bot.username}" }
                    actions.add(BotEmittedAction.PinLatestMessage(note))
                    trace.add("Pin latest message")
                }
                BotBlockType.SET_AUTO_DELETE -> {
                    val secs = step.param.trim().toLongOrNull()?.coerceAtLeast(0L) ?: 3600L
                    actions.add(BotEmittedAction.SetAutoDelete(secs))
                    trace.add("Set auto-delete timer: ${secs}s")
                }
                BotBlockType.WARN_MEMBER -> {
                    val reason = interpolate(step.param, vars).ifBlank { "Rule violation" }
                    actions.add(BotEmittedAction.WarnMember(reason))
                    trace.add("Warn member: $reason")
                }
                BotBlockType.DELETE_TRIGGER_MSG -> {
                    val reason = interpolate(step.param, vars).ifBlank { "Filtered by bot" }
                    actions.add(BotEmittedAction.DeleteTriggerMessage(reason))
                    trace.add("Delete trigger message: $reason")
                }
                BotBlockType.MUTE_MEMBER -> {
                    val mins = step.param.trim().toIntOrNull()?.coerceIn(1, 10080) ?: 60
                    actions.add(BotEmittedAction.MuteMember(mins))
                    trace.add("Mute member for ${mins}m")
                }
                BotBlockType.LAUNCH_GAME -> {
                    val kind = step.param.trim().uppercase(Locale.US).ifEmpty { ctx.bot.gameKind }
                    actions.add(BotEmittedAction.LaunchGame(kind))
                    trace.add("Open game duel: $kind")
                }
                BotBlockType.SHOW_ALERT -> {
                    val note = interpolate(step.param, vars).ifBlank { "Done" }
                    actions.add(BotEmittedAction.Notice(note))
                    trace.add("Show notice: \"$note\"")
                }
                else -> Unit
            }
        }

        return BotFlowRunResult(
            matched = true,
            allowed = true,
            trace = trace,
            actions = actions,
            updatedVars = vars
        )
    }
}

object BotFlowTemplates {
    fun quickApiShortcuts(): List<BotBlockType> = listOf(
        BotBlockType.ON_COMMAND,
        BotBlockType.ON_BUTTON_TAP,
        BotBlockType.REQUIRE_ADMIN,
        BotBlockType.SEND_CARD,
        BotBlockType.SEND_REPLY,
        BotBlockType.SEND_POLL,
        BotBlockType.PIN_MESSAGE,
        BotBlockType.DELETE_TRIGGER_MSG,
        BotBlockType.MUTE_MEMBER,
        BotBlockType.WARN_MEMBER,
        BotBlockType.SET_AUTO_DELETE,
        BotBlockType.CHECK_LINK_BLOCK,
        BotBlockType.CHECK_WORD_BLOCK,
        BotBlockType.RANDOM_NUMBER,
        BotBlockType.RANDOM_PICK,
        BotBlockType.INCREMENT_SCORE,
        BotBlockType.HTTPS_API_GET,
        BotBlockType.LAUNCH_GAME
    )

    fun forKind(gameKind: String): BotFlowDocument = when (gameKind) {
        BotEngine.KIND_CHANNEL_MANAGER -> channelManagerFlow()
        BotEngine.KIND_GROUP_ADMIN -> groupGuardianFlow()
        BotEngine.KIND_DUEL_RPS -> rpsDuelFlow()
        BotEngine.KIND_TICTACTOE -> ticTacToeFlow()
        BotEngine.KIND_QUIZ -> triviaQuizFlow()
        BotEngine.KIND_DICE -> diceDuelFlow()
        else -> apiBridgeFlow()
    }

    fun channelManagerFlow() = BotFlowDocument(
        adminOnlyInGroups = true,
        allowMembersToInteract = false,
        showInChatAsCard = true,
        blocks = listOf(
            BotFlowBlock(type = BotBlockType.ON_COMMAND, param = "/post"),
            BotFlowBlock(type = BotBlockType.REQUIRE_ADMIN, param = "Only channel admins or owners can publish."),
            BotFlowBlock(
                type = BotBlockType.SEND_CARD,
                param = "Channel Update",
                secondary = "{{args}} — Published via @channel_mgr_bot at {{time}} || Pin:/autopin, Poll:/poll"
            ),
            BotFlowBlock(type = BotBlockType.ON_COMMAND, param = "/autopin"),
            BotFlowBlock(type = BotBlockType.REQUIRE_ADMIN, param = "Admin only."),
            BotFlowBlock(type = BotBlockType.PIN_MESSAGE, param = "Announcement pinned"),
            BotFlowBlock(type = BotBlockType.SHOW_ALERT, param = "Latest announcement pinned"),
            BotFlowBlock(type = BotBlockType.ON_COMMAND, param = "/poll"),
            BotFlowBlock(type = BotBlockType.REQUIRE_ADMIN, param = "Admin only."),
            BotFlowBlock(type = BotBlockType.SEND_POLL, param = "What should we cover next?", secondary = "Guides, Live Q&A, Polls, Tips")
        )
    )

    fun groupGuardianFlow() = BotFlowDocument(
        adminOnlyInGroups = true,
        allowMembersToInteract = true,
        showInChatAsCard = true,
        blocks = listOf(
            BotFlowBlock(type = BotBlockType.ON_COMMAND, param = "/welcome"),
            BotFlowBlock(type = BotBlockType.REQUIRE_ADMIN, param = "Only group staff can post welcome cards."),
            BotFlowBlock(
                type = BotBlockType.SEND_CARD,
                param = "Welcome to {{chat}}!",
                secondary = "Please stay respectful, avoid spam links, and read the group rules. || I Agree:agree_rules, Rules:/rules"
            ),
            BotFlowBlock(type = BotBlockType.ON_BUTTON_TAP, param = "agree_rules"),
            BotFlowBlock(type = BotBlockType.SEND_REPLY, param = "✅ {{user}} accepted the group rules."),
            BotFlowBlock(type = BotBlockType.ON_COMMAND, param = "/rules"),
            BotFlowBlock(type = BotBlockType.SEND_REPLY, param = "📜 Rules: 1) No spam 2) No unsolicited links 3) Respect all members."),
            BotFlowBlock(type = BotBlockType.ON_KEYWORD, param = "http://,https://,t.me/"),
            BotFlowBlock(type = BotBlockType.CHECK_LINK_BLOCK, param = "Block links"),
            BotFlowBlock(type = BotBlockType.DELETE_TRIGGER_MSG, param = "External link blocked"),
            BotFlowBlock(type = BotBlockType.WARN_MEMBER, param = "External links are blocked in {{chat}}."),
            BotFlowBlock(type = BotBlockType.ON_COMMAND, param = "/mute"),
            BotFlowBlock(type = BotBlockType.REQUIRE_ADMIN, param = "Only admins can mute members."),
            BotFlowBlock(type = BotBlockType.MUTE_MEMBER, param = "60"),
            BotFlowBlock(type = BotBlockType.SEND_REPLY, param = "🔇 Member muted for 60 minutes.")
        )
    )

    fun rpsDuelFlow() = BotFlowDocument(
        adminOnlyInGroups = false,
        allowMembersToInteract = true,
        showInChatAsCard = true,
        blocks = listOf(
            BotFlowBlock(type = BotBlockType.ON_COMMAND, param = "/duel"),
            BotFlowBlock(
                type = BotBlockType.SEND_CARD,
                param = "⚔️ Group RPS Duel",
                secondary = "Choose your move to challenge the bot! || Rock:rps_rock, Paper:rps_paper, Scissors:rps_scissors, Arena:open_arena"
            ),
            BotFlowBlock(type = BotBlockType.ON_BUTTON_TAP, param = "rps_rock"),
            BotFlowBlock(type = BotBlockType.RANDOM_PICK, param = "Rock, Paper, Scissors"),
            BotFlowBlock(type = BotBlockType.INCREMENT_SCORE, param = "5"),
            BotFlowBlock(type = BotBlockType.SEND_REPLY, param = "🪨 {{user}} played Rock vs {{pick}}! Streak score: {{score}}"),
            BotFlowBlock(type = BotBlockType.ON_BUTTON_TAP, param = "rps_paper"),
            BotFlowBlock(type = BotBlockType.RANDOM_PICK, param = "Rock, Paper, Scissors"),
            BotFlowBlock(type = BotBlockType.INCREMENT_SCORE, param = "5"),
            BotFlowBlock(type = BotBlockType.SEND_REPLY, param = "📄 {{user}} played Paper vs {{pick}}! Streak score: {{score}}"),
            BotFlowBlock(type = BotBlockType.ON_BUTTON_TAP, param = "rps_scissors"),
            BotFlowBlock(type = BotBlockType.RANDOM_PICK, param = "Rock, Paper, Scissors"),
            BotFlowBlock(type = BotBlockType.INCREMENT_SCORE, param = "5"),
            BotFlowBlock(type = BotBlockType.SEND_REPLY, param = "✂️ {{user}} played Scissors vs {{pick}}! Streak score: {{score}}"),
            BotFlowBlock(type = BotBlockType.ON_BUTTON_TAP, param = "open_arena"),
            BotFlowBlock(type = BotBlockType.LAUNCH_GAME, param = BotEngine.KIND_DUEL_RPS)
        )
    )

    fun ticTacToeFlow() = BotFlowDocument(
        adminOnlyInGroups = false,
        allowMembersToInteract = true,
        showInChatAsCard = true,
        blocks = listOf(
            BotFlowBlock(type = BotBlockType.ON_COMMAND, param = "/duel"),
            BotFlowBlock(
                type = BotBlockType.SEND_CARD,
                param = "🎮 Tic-Tac-Toe Duel",
                secondary = "Launch an instant XO duel inside {{chat}}. || Play XO:play_xo"
            ),
            BotFlowBlock(type = BotBlockType.ON_BUTTON_TAP, param = "play_xo"),
            BotFlowBlock(type = BotBlockType.LAUNCH_GAME, param = BotEngine.KIND_TICTACTOE)
        )
    )

    fun triviaQuizFlow() = BotFlowDocument(
        adminOnlyInGroups = false,
        allowMembersToInteract = true,
        showInChatAsCard = true,
        blocks = listOf(
            BotFlowBlock(type = BotBlockType.ON_COMMAND, param = "/quiz"),
            BotFlowBlock(
                type = BotBlockType.SEND_CARD,
                param = "🧠 Quick Trivia Challenge",
                secondary = "Which protocol signs decentralized events with Schnorr keys? || Nostr:quiz_ok, SMTP:quiz_no, FTP:quiz_no"
            ),
            BotFlowBlock(type = BotBlockType.ON_BUTTON_TAP, param = "quiz_ok"),
            BotFlowBlock(type = BotBlockType.INCREMENT_SCORE, param = "10"),
            BotFlowBlock(type = BotBlockType.SEND_REPLY, param = "🎉 Correct {{user}}! +10 pts (Total: {{score}})"),
            BotFlowBlock(type = BotBlockType.ON_BUTTON_TAP, param = "quiz_no"),
            BotFlowBlock(type = BotBlockType.SEND_REPLY, param = "❌ Nice try {{user}}! Try tapping Nostr or send /quiz again.")
        )
    )

    fun diceDuelFlow() = BotFlowDocument(
        adminOnlyInGroups = false,
        allowMembersToInteract = true,
        showInChatAsCard = true,
        blocks = listOf(
            BotFlowBlock(type = BotBlockType.ON_COMMAND, param = "/roll"),
            BotFlowBlock(type = BotBlockType.RANDOM_NUMBER, param = "1", secondary = "6"),
            BotFlowBlock(type = BotBlockType.INCREMENT_SCORE, param = "1"),
            BotFlowBlock(
                type = BotBlockType.SEND_CARD,
                param = "🎲 Dice Roll: {{roll}}",
                secondary = "{{user}} rolled a {{roll}} on a 6-sided die! (Rolls: {{score}}) || Roll Again:/roll, Flip Coin:/flip"
            ),
            BotFlowBlock(type = BotBlockType.ON_COMMAND, param = "/flip"),
            BotFlowBlock(type = BotBlockType.RANDOM_PICK, param = "Heads, Tails"),
            BotFlowBlock(type = BotBlockType.SEND_REPLY, param = "🪙 {{user}} flipped: {{pick}}!")
        )
    )

    fun apiBridgeFlow() = BotFlowDocument(
        adminOnlyInGroups = true,
        allowMembersToInteract = true,
        showInChatAsCard = true,
        blocks = listOf(
            BotFlowBlock(type = BotBlockType.ON_COMMAND, param = "/price"),
            BotFlowBlock(
                type = BotBlockType.HTTPS_API_GET,
                param = "https://api.coinbase.com/v2/prices/BTC-USD/spot",
                secondary = "data.amount"
            ),
            BotFlowBlock(
                type = BotBlockType.SEND_CARD,
                param = "📡 Live HTTPS API Response",
                secondary = "BTC/USD Spot: ${'$'}{{api_result}} (fetched at {{time}}) || Refresh:/price"
            ),
            BotFlowBlock(type = BotBlockType.ON_COMMAND, param = "/help"),
            BotFlowBlock(
                type = BotBlockType.SEND_CARD,
                param = "🤖 Bot Help",
                secondary = "Edit this flow in Bot Studio to plug in any public HTTPS JSON API. || Try /price:/price"
            )
        )
    )
}
