package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BotAppEntity
import com.example.data.BotEngine
import com.example.data.MessageEntity
import com.example.nostr.Bech32
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBlueDeep
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError
import kotlinx.coroutines.delay
import org.json.JSONObject
import kotlin.random.Random

fun parseMiniAppFromExtraJson(extraJson: String?): BotAppEntity? {
    if (extraJson.isNullOrBlank()) return null
    return runCatching {
        val obj = JSONObject(extraJson)
        val botId = obj.optString("botId")
        if (botId.isBlank()) return null
        BotAppEntity(
            botId = botId,
            name = obj.optString("name", "Mini-App"),
            username = obj.optString("username", "mini_app"),
            description = obj.optString("description", ""),
            botPubkey = obj.optString("botPubkey", ""),
            botSecretHex = "",
            appType = obj.optString("appType", "MINIAPP"),
            gameKind = obj.optString("gameKind", "CUSTOM_APP"),
            commandsJson = obj.optString("commandsJson", "[]"),
            highScore = obj.optInt("highScore", 0),
            isActive = true,
            createdAt = 0L
        )
    }.getOrNull()
}

@Composable
fun MiniAppBubbleContent(
    message: MessageEntity,
    textColor: Color,
    metaColor: Color,
    onLaunch: (BotAppEntity) -> Unit
) {
    val tg = LocalTelegramColors.current
    val parsed = remember(message.extraJson) { parseMiniAppFromExtraJson(message.extraJson) }
    val name = parsed?.name ?: message.text
    val username = parsed?.username ?: "app"
    val appType = parsed?.appType ?: "MINIAPP"
    val desc = parsed?.description?.ifBlank { "Interactive Nostr Mini-App & Game" } ?: "Interactive Nostr Mini-App"

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(TgBlueDeep, TgBlue)))
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = Color.White.copy(alpha = 0.20f),
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (appType) {
                                "GAME" -> Icons.Filled.SportsEsports
                                "BOT" -> Icons.Filled.SmartToy
                                else -> Icons.Filled.Apps
                            },
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@$username • $appType",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }
        Text(text = desc, style = MaterialTheme.typography.bodySmall, color = textColor)
        if (parsed != null) {
            Button(
                onClick = { onLaunch(parsed) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TgBlue,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (appType == "GAME") "Play Game" else "Open Mini-App", fontWeight = FontWeight.SemiBold)
            }
        } else {
            Text("Shared via Mariagram Bot Engine", style = MaterialTheme.typography.labelSmall, color = metaColor)
        }
    }
}

@Composable
fun BotMiniAppStudioDialog(
    bots: List<BotAppEntity>,
    canShareToActiveChat: Boolean,
    onDismiss: () -> Unit,
    onCreateBot: (
        name: String,
        username: String,
        description: String,
        appType: String,
        gameKind: String,
        commands: List<Pair<String, String>>
    ) -> Unit,
    onEditBot: (
        botId: String,
        name: String,
        username: String,
        description: String,
        appType: String,
        gameKind: String,
        commands: List<Pair<String, String>>
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onCreateBotFlow: ((
        name: String,
        username: String,
        description: String,
        appType: String,
        gameKind: String,
        flowJson: String
    ) -> Unit)? = null,
    onEditBotFlow: ((
        botId: String,
        name: String,
        username: String,
        description: String,
        appType: String,
        gameKind: String,
        flowJson: String
    ) -> Unit)? = null,
    onDuplicateBot: ((BotAppEntity) -> Unit)? = null,
    isGroupContext: Boolean = false,
    isGroupStaff: Boolean = true,
    onLikeBot: (String) -> Unit = {},
    onReportBot: (BotAppEntity) -> Unit = {},
    onDeleteBot: (String) -> Unit,
    onUpdateHighScore: (String, Int) -> Unit,
    onShareToChat: ((BotAppEntity) -> Unit)?
) {
    val tg = LocalTelegramColors.current
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var runningApp by remember { mutableStateOf<BotAppEntity?>(null) }
    var editingBot by remember { mutableStateOf<BotAppEntity?>(null) }
    var revealedKeyBotId by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = tg.groupedBg,
            topBar = {
                Surface(color = tg.topBarBg) {
                    Column(modifier = Modifier.statusBarsPadding()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Filled.Close, contentDescription = "Close Bot Studio", tint = tg.textPrimary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Bot Studio & Group Duels",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = tg.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Channel managers, group admins & duel bots",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tg.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        TabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = tg.cardBg,
                            contentColor = tg.accent
                        ) {
                            Tab(
                                selected = selectedTab == 0,
                                onClick = {
                                    selectedTab = 0
                                    editingBot = null
                                },
                                text = {
                                    Text(
                                        text = "Bots & Arcade (${bots.size})",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                text = {
                                    Text(
                                        text = if (editingBot != null) "Edit App" else "Create New",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
            ) {
                if (selectedTab == 0) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isGroupContext && !isGroupStaff) {
                            item {
                                Surface(
                                    color = TgRoseError.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("bot_admin_only_banner")
                                ) {
                                    Text(
                                        text = "Group Admin & Owner Only: Only admins or owners can deploy bots or run management commands in this group. You can still build & clone bots for your own chats.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TgRoseError,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                        items(bots, key = { it.botId }) { bot ->
                            val npub = remember(bot.botPubkey) { Bech32.npub(bot.botPubkey) ?: bot.botPubkey }
                            val cmds = remember(bot.commandsJson) { BotEngine.parseCommands(bot.commandsJson) }
                            val flowDoc = remember(bot.commandsJson) { com.example.bot.BotFlowDocument.decode(bot.commandsJson) }
                            val blockedInGroup = isGroupContext && !isGroupStaff && (flowDoc.adminOnlyInGroups || flowDoc.requiresAdminForAnyBlock())
                            var menuExpanded by remember(bot.botId) { mutableStateOf(false) }
                            val badgeText = remember(bot.appType, bot.gameKind) {
                                BotEngine.roleBadge(bot.appType, bot.gameKind)
                            }
                            val accentColor = when (bot.gameKind) {
                                BotEngine.KIND_CHANNEL_MANAGER -> Color(0xFF8E44AD)
                                BotEngine.KIND_GROUP_ADMIN -> TgOnlineGreen
                                BotEngine.KIND_DUEL_RPS, BotEngine.KIND_TICTACTOE, BotEngine.KIND_QUIZ, BotEngine.KIND_DICE -> Color(0xFFE65100)
                                else -> TgBlue
                            }
                            Surface(
                                color = tg.cardBg,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            color = accentColor.copy(alpha = 0.16f),
                                            shape = CircleShape,
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = when (bot.gameKind) {
                                                        BotEngine.KIND_CHANNEL_MANAGER -> Icons.Filled.Campaign
                                                        BotEngine.KIND_GROUP_ADMIN -> Icons.Filled.Shield
                                                        else -> if (bot.appType == "GAME") Icons.Filled.SportsEsports else Icons.Filled.SmartToy
                                                    },
                                                    contentDescription = null,
                                                    tint = accentColor
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = bot.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = tg.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Surface(
                                                    color = accentColor.copy(alpha = 0.14f),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = badgeText,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = accentColor,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "@${bot.username} • ${BotEngine.engineLabel(bot.gameKind)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tg.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box {
                                            IconButton(
                                                onClick = { menuExpanded = true },
                                                modifier = Modifier.testTag("bot_menu_${bot.botId}")
                                            ) {
                                                Icon(Icons.Filled.MoreVert, contentDescription = "Bot options", tint = tg.textSecondary)
                                            }
                                            DropdownMenu(
                                                expanded = menuExpanded,
                                                onDismissRequest = { menuExpanded = false }
                                            ) {
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null, tint = tg.accent) },
                                                    text = { Text("Edit Visual Flow") },
                                                    onClick = {
                                                        menuExpanded = false
                                                        editingBot = bot
                                                        selectedTab = 1
                                                    }
                                                )
                                                if (onDuplicateBot != null) {
                                                    DropdownMenuItem(
                                                        leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = tg.accent) },
                                                        text = { Text("Clone & Customize") },
                                                        onClick = {
                                                            menuExpanded = false
                                                            onDuplicateBot(bot)
                                                        }
                                                    )
                                                }
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null, tint = tg.textSecondary) },
                                                    text = { Text("Report") },
                                                    onClick = {
                                                        menuExpanded = false
                                                        onReportBot(bot)
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = TgRoseError) },
                                                    text = { Text("Delete", color = TgRoseError) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        onDeleteBot(bot.botId)
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    Text(bot.description, style = MaterialTheme.typography.bodyMedium, color = tg.textPrimary)

                                    if (bot.highScore > 0) {
                                        Text(
                                            text = "🏆 High Score: ${bot.highScore}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFD97706)
                                        )
                                    }
                                    Text(
                                        text = "${flowDoc.blocks.size} flow block(s) • " +
                                            (if (flowDoc.adminOnlyInGroups || flowDoc.requiresAdminForAnyBlock()) "Admin/Owner Only" else "Interactive") +
                                            (if (cmds.isNotEmpty()) " • ${cmds.joinToString(", ") { it.first }}" else ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tg.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Surface(color = tg.composerFieldBg, shape = RoundedCornerShape(10.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (revealedKeyBotId == bot.botId) {
                                                    "Token: ${Bech32.nsec(bot.botSecretHex) ?: bot.botSecretHex}"
                                                } else {
                                                    "Bot ID: ${npub.take(22)}…"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = tg.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(onClick = {
                                                revealedKeyBotId = if (revealedKeyBotId == bot.botId) null else bot.botId
                                            }) {
                                                Icon(Icons.Filled.Visibility, contentDescription = "Toggle bot token", tint = tg.accent, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = {
                                                clipboard.setText(AnnotatedString(Bech32.nsec(bot.botSecretHex) ?: npub))
                                            }) {
                                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy bot token", tint = tg.accent, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { runningApp = bot },
                                            colors = ButtonDefaults.buttonColors(containerColor = TgBlue, contentColor = Color.White),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                when {
                                                    BotEngine.isDuelBot(bot.gameKind) -> "Start Duel"
                                                    bot.appType == "GAME" -> "Play"
                                                    else -> "Open Console"
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (canShareToActiveChat && onShareToChat != null) {
                                            OutlinedButton(
                                                onClick = {
                                                    onShareToChat(bot)
                                                    onDismiss()
                                                },
                                                enabled = !blockedInGroup,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    when {
                                                        blockedInGroup -> "Admins Only"
                                                        BotEngine.isDuelBot(bot.gameKind) -> "Challenge"
                                                        else -> "Send to Chat"
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    CreateBotBuilderTab(
                        editingBot = editingBot,
                        onCreate = { name, username, desc, type, gameKind, flowJson, legacyCmds ->
                            val target = editingBot
                            if (target != null) {
                                if (onEditBotFlow != null) {
                                    onEditBotFlow(target.botId, name, username, desc, type, gameKind, flowJson)
                                } else {
                                    onEditBot(target.botId, name, username, desc, type, gameKind, legacyCmds)
                                }
                                editingBot = null
                            } else {
                                if (onCreateBotFlow != null) {
                                    onCreateBotFlow(name, username, desc, type, gameKind, flowJson)
                                } else {
                                    onCreateBot(name, username, desc, type, gameKind, legacyCmds)
                                }
                            }
                            selectedTab = 0
                        }
                    )
                }
            }
        }
    }

    runningApp?.let { app ->
        BotAppRunnerDialog(
            bot = app,
            onDismiss = { runningApp = null },
            onUpdateHighScore = { score ->
                onUpdateHighScore(app.botId, score)
                if (score > app.highScore) runningApp = app.copy(highScore = score)
            }
        )
    }
}

@Composable
private fun CreateBotBuilderTab(
    editingBot: BotAppEntity? = null,
    onCreate: (
        name: String,
        username: String,
        description: String,
        appType: String,
        gameKind: String,
        flowJson: String,
        legacyCommands: List<Pair<String, String>>
    ) -> Unit
) {
    val tg = LocalTelegramColors.current
    var name by remember(editingBot?.botId) { mutableStateOf(editingBot?.name.orEmpty()) }
    var username by remember(editingBot?.botId) { mutableStateOf(editingBot?.username.orEmpty()) }
    var description by remember(editingBot?.botId) { mutableStateOf(editingBot?.description.orEmpty()) }
    var appType by remember(editingBot?.botId) { mutableStateOf(editingBot?.appType ?: "BOT") }
    var gameKind by remember(editingBot?.botId) { mutableStateOf(editingBot?.gameKind ?: BotEngine.KIND_CHANNEL_MANAGER) }
    var flowDoc by remember(editingBot?.botId) {
        mutableStateOf(
            if (editingBot != null) {
                com.example.bot.BotFlowDocument.decode(editingBot.commandsJson)
            } else {
                com.example.bot.BotFlowTemplates.channelManagerFlow()
            }
        )
    }

    fun applyTemplate(kind: String, type: String, defaultName: String, defaultHandle: String, defaultDesc: String) {
        gameKind = kind
        appType = type
        name = defaultName
        username = defaultHandle
        description = defaultDesc
        flowDoc = com.example.bot.BotFlowTemplates.forKind(kind)
    }

    val previewBot = remember(name, username, description, appType, gameKind, editingBot?.botId) {
        BotAppEntity(
            botId = editingBot?.botId ?: "preview_bot",
            name = name.ifBlank { "My Flow Bot" },
            username = username.ifBlank { "my_flow_bot" },
            description = description.ifBlank { "Built with Visual Bot Studio" },
            botPubkey = editingBot?.botPubkey.orEmpty(),
            botSecretHex = "",
            appType = appType,
            gameKind = gameKind,
            commandsJson = flowDoc.encode(),
            highScore = editingBot?.highScore ?: 0,
            isActive = true,
            createdAt = 0L
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (editingBot == null) {
            Surface(color = tg.cardBg, shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "READY-MADE EDITABLE TEMPLATES",
                        style = MaterialTheme.typography.labelMedium,
                        color = tg.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Pick a template to load its real drag-and-drop flow blocks, then customize it to learn.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tg.textSecondary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = gameKind == BotEngine.KIND_CHANNEL_MANAGER,
                            onClick = {
                                applyTemplate(
                                    BotEngine.KIND_CHANNEL_MANAGER,
                                    "BOT",
                                    "Channel Manager Bot",
                                    "channel_mgr_bot",
                                    "Admin-only broadcast flow with announcement cards, auto-pin & quick polls."
                                )
                            },
                            label = { Text("Channel Mgr", maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = gameKind == BotEngine.KIND_GROUP_ADMIN,
                            onClick = {
                                applyTemplate(
                                    BotEngine.KIND_GROUP_ADMIN,
                                    "BOT",
                                    "Group Guardian Bot",
                                    "group_admin_bot",
                                    "Admin-protected moderator flow: welcome card, link blocker, warn & mute."
                                )
                            },
                            label = { Text("Group Admin", maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = gameKind == BotEngine.KIND_DUEL_RPS,
                            onClick = {
                                applyTemplate(
                                    BotEngine.KIND_DUEL_RPS,
                                    "GAME",
                                    "RPS Duel Arena",
                                    "rps_duel_bot",
                                    "Interactive Rock-Paper-Scissors group card with live streak score."
                                )
                            },
                            label = { Text("RPS Duel", maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = gameKind == BotEngine.KIND_TICTACTOE,
                            onClick = {
                                applyTemplate(
                                    BotEngine.KIND_TICTACTOE,
                                    "GAME",
                                    "Tic-Tac-Toe Duel",
                                    "xo_duel_bot",
                                    "Post XO duel cards straight into groups."
                                )
                            },
                            label = { Text("XO Duel", maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = gameKind == BotEngine.KIND_QUIZ,
                            onClick = {
                                applyTemplate(
                                    BotEngine.KIND_QUIZ,
                                    "GAME",
                                    "Trivia Quiz Master",
                                    "quiz_master_bot",
                                    "Multiple-choice quiz card with scoring & instant reply."
                                )
                            },
                            label = { Text("Quiz Game", maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = gameKind == BotEngine.KIND_DICE,
                            onClick = {
                                applyTemplate(
                                    BotEngine.KIND_DICE,
                                    "GAME",
                                    "Dice & Coin Arena",
                                    "dice_coin_bot",
                                    "Random dice rolls & coin flips inside interactive chat cards."
                                )
                            },
                            label = { Text("Dice & Coin", maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = gameKind == BotEngine.KIND_CUSTOM_APP,
                            onClick = {
                                applyTemplate(
                                    BotEngine.KIND_CUSTOM_APP,
                                    "BOT",
                                    "Live HTTPS API Reader",
                                    "api_bridge_bot",
                                    "Safe public HTTPS JSON API reader outputting formatted chat cards."
                                )
                            },
                            label = { Text("HTTPS API", maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }
        }

        Surface(color = tg.cardBg, shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("APP IDENTITY & KEYPAIR", style = MaterialTheme.typography.labelMedium, color = tg.accent, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Bot / Duel Name") },
                    placeholder = { Text("e.g. Channel Manager Pro") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("bot_name_input")
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("@username") },
                    placeholder = { Text("my_channel_bot") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium, color = tg.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("BOT" to "Bot", "GAME" to "Group Duel", "MINIAPP" to "Mini-App").forEach { (id, label) ->
                        FilterChip(
                            selected = appType == id,
                            onClick = {
                                appType = id
                                if (id == "GAME" && !BotEngine.isDuelBot(gameKind)) gameKind = BotEngine.KIND_DUEL_RPS
                            },
                            label = { Text(label, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }
        }

        VisualBotFlowBuilderSection(
            flowDoc = flowDoc,
            previewBot = previewBot,
            onFlowChange = { flowDoc = it }
        )

        Button(
            onClick = {
                if (name.isNotBlank()) {
                    onCreate(
                        name,
                        username.ifBlank { name },
                        description.ifBlank { "Built with Visual Bot Studio" },
                        appType,
                        gameKind,
                        flowDoc.encode(),
                        flowDoc.toLegacyCommandPairs()
                    )
                }
            },
            enabled = name.isNotBlank(),
            colors = ButtonDefaults.buttonColors(
                containerColor = tg.accent,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("create_bot_submit_button")
        ) {
            Text(
                if (editingBot != null) "Save Visual Flow" else "Generate Keypair & Save Flow",
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BotAppRunnerDialog(
    bot: BotAppEntity,
    onDismiss: () -> Unit,
    onUpdateHighScore: (Int) -> Unit
) {
    val tg = LocalTelegramColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = if (bot.appType == "GAME") Icons.Filled.SportsEsports else Icons.Filled.SmartToy,
                    contentDescription = null,
                    tint = tg.accent
                )
                Column {
                    Text(bot.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("@${bot.username}", style = MaterialTheme.typography.labelSmall, color = tg.textSecondary)
                }
            }
        },
        text = {
            when (bot.gameKind) {
                BotEngine.KIND_DUEL_RPS -> RockPaperScissorsDuelGame(onWin = { score -> onUpdateHighScore(bot.highScore + score) })
                BotEngine.KIND_TICTACTOE -> TicTacToeMiniGame(onWin = { score -> onUpdateHighScore(bot.highScore + score) })
                BotEngine.KIND_TAPPER -> LightningTapperGame(bestScore = bot.highScore, onFinishScore = onUpdateHighScore)
                BotEngine.KIND_QUIZ -> NostrTriviaQuizGame(onFinishScore = onUpdateHighScore)
                BotEngine.KIND_DICE -> LuckyDiceGame(onFinishScore = onUpdateHighScore)
                else -> BotCommandConsole(bot = bot)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun RockPaperScissorsDuelGame(onWin: (Int) -> Unit) {
    val choices = listOf("✊ Rock", "✋ Paper", "✌️ Scissors")
    var resultText by remember { mutableStateOf("Pick your move to duel the Arena Bot!") }
    var lastPair by remember { mutableStateOf("") }
    var wins by remember { mutableIntStateOf(0) }

    fun play(playerIdx: Int) {
        val botIdx = Random.nextInt(3)
        lastPair = "You: ${choices[playerIdx]}  vs  Bot: ${choices[botIdx]}"
        resultText = when {
            playerIdx == botIdx -> "🤝 Draw! Rematch?"
            (playerIdx == 0 && botIdx == 2) || (playerIdx == 1 && botIdx == 0) || (playerIdx == 2 && botIdx == 1) -> {
                wins += 1
                onWin(10)
                "🎉 You won the duel! (+10 pts)"
            }
            else -> "🤖 Bot won this round!"
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Duel Wins: $wins", style = MaterialTheme.typography.labelLarge, color = TgBlue, fontWeight = FontWeight.Bold)
        if (lastPair.isNotEmpty()) {
            Text(lastPair, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
        Text(resultText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            choices.forEachIndexed { idx, label ->
                OutlinedButton(
                    onClick = { play(idx) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(label, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun TicTacToeMiniGame(onWin: (Int) -> Unit) {
    var board by remember { mutableStateOf(List(9) { "" }) }
    var status by remember { mutableStateOf("Your turn (X)") }
    var ended by remember { mutableStateOf(false) }

    fun checkWinner(b: List<String>): String? {
        val lines = listOf(
            listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
            listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
            listOf(0, 4, 8), listOf(2, 4, 6)
        )
        for (line in lines) {
            val a = b[line[0]]
            if (a.isNotEmpty() && a == b[line[1]] && a == b[line[2]]) return a
        }
        return if (b.all { it.isNotEmpty() }) "DRAW" else null
    }

    fun playMove(idx: Int) {
        if (ended || board[idx].isNotEmpty()) return
        val next = board.toMutableList().apply { this[idx] = "X" }
        val w1 = checkWinner(next)
        if (w1 != null) {
            board = next
            ended = true
            status = when (w1) {
                "X" -> {
                    onWin(10)
                    "🎉 You win! (+10 pts)"
                }
                "DRAW" -> "🤝 Draw!"
                else -> "🤖 AI wins!"
            }
            return
        }
        val empty = next.indices.filter { next[it].isEmpty() }
        if (empty.isNotEmpty()) {
            val aiIdx = empty.random()
            next[aiIdx] = "O"
            val w2 = checkWinner(next)
            if (w2 != null) {
                ended = true
                status = when (w2) {
                    "O" -> "🤖 AI wins!"
                    "DRAW" -> "🤝 Draw!"
                    else -> "🎉 You win!"
                }
            }
        }
        board = next
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(status, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        Surface(
                            onClick = { playMove(idx) },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(66.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = board[idx],
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (board[idx] == "X") TgBlue else TgRoseError
                                )
                            }
                        }
                    }
                }
            }
        }
        OutlinedButton(onClick = {
            board = List(9) { "" }
            status = "Your turn (X)"
            ended = false
        }) {
            Text("Restart Match")
        }
    }
}

@Composable
private fun LightningTapperGame(bestScore: Int, onFinishScore: (Int) -> Unit) {
    var running by remember { mutableStateOf(false) }
    var timeLeft by remember { mutableIntStateOf(10) }
    var taps by remember { mutableIntStateOf(0) }

    LaunchedEffect(running) {
        if (running) {
            timeLeft = 10
            taps = 0
            while (timeLeft > 0) {
                delay(1000L)
                timeLeft--
            }
            running = false
            onFinishScore(taps)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Best Score: $bestScore", style = MaterialTheme.typography.labelLarge, color = Color(0xFFD97706), fontWeight = FontWeight.Bold)
        Text(
            text = if (running) "⏱️ ${timeLeft}s left • Taps: $taps" else "Taps: $taps",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Surface(
            onClick = { if (running) taps++ else running = true },
            shape = CircleShape,
            color = if (running) TgBlue else TgOnlineGreen,
            modifier = Modifier.size(120.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Filled.Bolt, contentDescription = "Tap", tint = Color.White, modifier = Modifier.size(36.dp))
                Text(if (running) "TAP!" else "START", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun NostrTriviaQuizGame(onFinishScore: (Int) -> Unit) {
    val questions = remember {
        listOf(
            Triple("Which NIP defines Gift-Wrapped Private DMs?", listOf("NIP-01", "NIP-17 / NIP-59", "NIP-29"), 1),
            Triple("Which elliptic curve signs Nostr events?", listOf("secp256k1", "Ed448", "RSA-2048"), 0),
            Triple("Which NIP handles Request to Vanish?", listOf("NIP-62", "NIP-05", "NIP-98"), 0),
            Triple("What prefix encodes public keys in Nostr?", listOf("nsec1", "npub1", "note1"), 1)
        )
    }
    var qIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var done by remember { mutableStateOf(false) }

    if (done) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Text("🎓 Quiz Complete!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Final Score: $score / ${questions.size * 25}", style = MaterialTheme.typography.bodyLarge)
            Button(onClick = {
                qIndex = 0
                score = 0
                done = false
            }) { Text("Play Again") }
        }
    } else {
        val (q, opts, correct) = questions[qIndex]
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Question ${qIndex + 1}/${questions.size} • Score: $score", style = MaterialTheme.typography.labelMedium, color = TgBlue)
            Text(q, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            opts.forEachIndexed { idx, opt ->
                OutlinedButton(
                    onClick = {
                        val nextScore = if (idx == correct) score + 25 else score
                        score = nextScore
                        if (qIndex + 1 >= questions.size) {
                            done = true
                            onFinishScore(nextScore)
                        } else {
                            qIndex++
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(opt, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun LuckyDiceGame(onFinishScore: (Int) -> Unit) {
    var roll by remember { mutableIntStateOf(6) }
    var points by remember { mutableIntStateOf(0) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("🎲 Rolled: $roll", fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text("Total Lucky Points: $points", style = MaterialTheme.typography.titleSmall)
        Button(onClick = {
            roll = Random.nextInt(1, 7)
            points += roll
            onFinishScore(points)
        }) {
            Text("Roll Dice")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BotCommandConsole(bot: BotAppEntity) {
    var input by remember { mutableStateOf("") }
    val transcript = remember {
        mutableStateListOf("🤖 ${BotEngine.evaluateSlashCommand(bot, "/start")}")
    }
    val quickCmds = remember(bot.commandsJson) {
        (BotEngine.parseCommands(bot.commandsJson).map { it.first } + listOf("/help", "/roll", "/flip")).distinct()
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            quickCmds.forEach { cmd ->
                FilterChip(
                    selected = false,
                    onClick = {
                        transcript.add("You: $cmd")
                        transcript.add("🤖 ${BotEngine.evaluateSlashCommand(bot, cmd)}")
                    },
                    label = { Text(cmd) }
                )
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                transcript.forEach { line ->
                    Text(line, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("/command or text") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    val q = input.trim()
                    if (q.isNotEmpty()) {
                        transcript.add("You: $q")
                        transcript.add("🤖 ${BotEngine.evaluateSlashCommand(bot, q)}")
                        input = ""
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send command", tint = TgBlue)
            }
        }
    }
}
