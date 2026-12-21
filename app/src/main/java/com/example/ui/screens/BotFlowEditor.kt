package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.bot.BotBlockCategory
import com.example.bot.BotBlockType
import com.example.bot.BotCardButton
import com.example.bot.BotCardPayload
import com.example.bot.BotEmittedAction
import com.example.bot.BotExecutionContext
import com.example.bot.BotFlowBlock
import com.example.bot.BotFlowDocument
import com.example.bot.BotFlowExecutor
import com.example.bot.BotFlowRunResult
import com.example.bot.BotFlowTemplates
import com.example.data.BotAppEntity
import com.example.data.GroupRoles
import com.example.data.MessageEntity
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgBlueDeep
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError
import kotlinx.coroutines.launch

private fun categoryAccentColor(category: BotBlockCategory): Color = when (category) {
    BotBlockCategory.TRIGGER -> Color(0xFF0284C7)
    BotBlockCategory.GUARD -> Color(0xFFD97706)
    BotBlockCategory.LOGIC -> Color(0xFF7C3AED)
    BotBlockCategory.ACTION -> Color(0xFF059669)
}

@Composable
fun VisualBotFlowBuilderSection(
    flowDoc: BotFlowDocument,
    previewBot: BotAppEntity,
    onFlowChange: (BotFlowDocument) -> Unit
) {
    val tg = LocalTelegramColors.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var expandedBlockId by remember { mutableStateOf<String?>(flowDoc.blocks.firstOrNull()?.id) }
    var draggingBlockId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    // Live Dry-Run Simulator state
    var simInput by remember(previewBot.botId) {
        mutableStateOf(
            flowDoc.blocks.firstOrNull { it.type == BotBlockType.ON_COMMAND }?.param?.ifBlank { "/start" }
                ?: "/help"
        )
    }
    var simAsAdmin by remember { mutableStateOf(true) }
    var simResult by remember { mutableStateOf<BotFlowRunResult?>(null) }

    val swapThresholdPx = with(density) { 82.dp.toPx() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Group Permission & Chat Appearance Controls
        Surface(color = tg.cardBg, shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "ACCESS & CHAT DISPLAY RULES",
                    style = MaterialTheme.typography.labelMedium,
                    color = tg.accent,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Admin & Owner Only in Groups",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tg.textPrimary
                        )
                        Text(
                            "Blocks regular members from running or deploying this bot in groups/channels",
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textSecondary
                        )
                    }
                    Switch(
                        checked = flowDoc.adminOnlyInGroups,
                        onCheckedChange = { onFlowChange(flowDoc.copy(adminOnlyInGroups = it)) },
                        colors = SwitchDefaults.colors(checkedTrackColor = tg.accent),
                        modifier = Modifier.testTag("bot_admin_only_switch")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Allow Members to Tap Card Buttons",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tg.textPrimary
                        )
                        Text(
                            "Useful for games, quizzes & rules cards posted by an admin (admin API blocks stay locked)",
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textSecondary
                        )
                    }
                    Switch(
                        checked = flowDoc.allowMembersToInteract,
                        onCheckedChange = { onFlowChange(flowDoc.copy(allowMembersToInteract = it)) },
                        colors = SwitchDefaults.colors(checkedTrackColor = tg.accent),
                        modifier = Modifier.testTag("bot_allow_member_tap_switch")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Appear as Interactive Chat Card",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tg.textPrimary
                        )
                        Text(
                            "Show bot output and buttons directly inside chat messages",
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textSecondary
                        )
                    }
                    Switch(
                        checked = flowDoc.showInChatAsCard,
                        onCheckedChange = { onFlowChange(flowDoc.copy(showInChatAsCard = it)) },
                        colors = SwitchDefaults.colors(checkedTrackColor = tg.accent)
                    )
                }
            }
        }

        // Known Safe App API Direct Shortcut Palette
        Surface(color = tg.cardBg, shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "ADD SAFE COMMAND / APP API BLOCK",
                    style = MaterialTheme.typography.labelMedium,
                    color = tg.accent,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Tap any shortcut to append it, then long-press the handle to drag & reorder blocks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tg.textSecondary
                )
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .testTag("bot_api_palette_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BotFlowTemplates.quickApiShortcuts().forEach { blockType ->
                        val color = categoryAccentColor(blockType.category)
                        Surface(
                            color = color.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .clickable {
                                    val newBlock = BotFlowBlock(
                                        type = blockType,
                                        param = defaultParamFor(blockType),
                                        secondary = defaultSecondaryFor(blockType)
                                    )
                                    onFlowChange(flowDoc.copy(blocks = flowDoc.blocks + newBlock))
                                    expandedBlockId = newBlock.id
                                }
                                .testTag("add_block_${blockType.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = color,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = blockType.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = color,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // Visual Drag-and-Drop Block Canvas
        Surface(color = tg.cardBg, shape = RoundedCornerShape(16.dp)) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .testTag("bot_flow_canvas"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "VISUAL FLOW (${flowDoc.blocks.size} BLOCKS)",
                        style = MaterialTheme.typography.labelMedium,
                        color = tg.accent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Long-press ≡ to drag",
                        style = MaterialTheme.typography.labelSmall,
                        color = tg.textSecondary
                    )
                }

                if (flowDoc.blocks.isEmpty()) {
                    Text(
                        "No blocks yet. Tap any shortcut above to build your bot visually.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tg.textSecondary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                flowDoc.blocks.forEachIndexed { idx, block ->
                    val accent = categoryAccentColor(block.type.category)
                    val isExpanded = expandedBlockId == block.id
                    val isDragging = draggingBlockId == block.id
                    val visualOffset = if (isDragging) dragOffsetY else 0f

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 10f else 0f)
                            .graphicsLayer {
                                translationY = visualOffset
                                scaleX = if (isDragging) 1.02f else 1f
                                scaleY = if (isDragging) 1.02f else 1f
                                shadowElevation = if (isDragging) 14f else 0f
                            },
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left vertical connector rail
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(20.dp).padding(top = 18.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (block.enabled) accent else tg.textSecondary.copy(alpha = 0.35f))
                            )
                            if (idx < flowDoc.blocks.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(if (isExpanded) 120.dp else 38.dp)
                                        .background(tg.divider)
                                )
                            }
                        }

                        Surface(
                            color = tg.composerFieldBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    width = if (isDragging) 2.dp else 1.dp,
                                    color = if (isDragging) accent else accent.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .testTag("flow_block_$idx")
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // True Drag Handle (long-press & drag vertically to swap blocks)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .pointerInput(block.id, flowDoc.blocks.size) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        draggingBlockId = block.id
                                                        dragOffsetY = 0f
                                                    },
                                                    onDragEnd = {
                                                        draggingBlockId = null
                                                        dragOffsetY = 0f
                                                    },
                                                    onDragCancel = {
                                                        draggingBlockId = null
                                                        dragOffsetY = 0f
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragOffsetY += dragAmount.y
                                                        val currentIdx = flowDoc.blocks.indexOfFirst { it.id == block.id }
                                                        if (currentIdx != -1) {
                                                            if (dragOffsetY > swapThresholdPx && currentIdx < flowDoc.blocks.lastIndex) {
                                                                onFlowChange(flowDoc.moveBlock(currentIdx, currentIdx + 1))
                                                                dragOffsetY -= swapThresholdPx
                                                            } else if (dragOffsetY < -swapThresholdPx && currentIdx > 0) {
                                                                onFlowChange(flowDoc.moveBlock(currentIdx, currentIdx - 1))
                                                                dragOffsetY += swapThresholdPx
                                                            }
                                                        }
                                                    }
                                                )
                                            }
                                            .testTag("drag_handle_$idx")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DragIndicator,
                                            contentDescription = "Drag to reorder block",
                                            tint = if (isDragging) accent else tg.textSecondary
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { expandedBlockId = if (isExpanded) null else block.id }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                color = accent.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = block.type.shortBadge,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = block.type.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = tg.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (block.type.requiresAdminInGroup) {
                                                Icon(
                                                    imageVector = Icons.Filled.Lock,
                                                    contentDescription = "Admin only",
                                                    tint = Color(0xFFD97706),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = block.param.ifBlank { block.type.paramPlaceholder },
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = tg.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    IconButton(
                                        onClick = { expandedBlockId = if (isExpanded) null else block.id }
                                    ) {
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = "Edit block parameters",
                                            tint = tg.textSecondary
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = block.param,
                                            onValueChange = { updated ->
                                                val list = flowDoc.blocks.toMutableList()
                                                list[idx] = block.copy(param = updated)
                                                onFlowChange(flowDoc.copy(blocks = list))
                                            },
                                            label = { Text(block.type.paramLabel, maxLines = 2) },
                                            placeholder = { Text(block.type.paramPlaceholder) },
                                            maxLines = 3,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (block.type.secondaryLabel != null) {
                                            OutlinedTextField(
                                                value = block.secondary,
                                                onValueChange = { updated ->
                                                    val list = flowDoc.blocks.toMutableList()
                                                    list[idx] = block.copy(secondary = updated)
                                                    onFlowChange(flowDoc.copy(blocks = list))
                                                },
                                                label = { Text(block.type.secondaryLabel, maxLines = 2) },
                                                placeholder = { Text(block.type.secondaryPlaceholder.orEmpty()) },
                                                maxLines = 3,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = { onFlowChange(flowDoc.moveBlock(idx, idx - 1)) },
                                                    enabled = idx > 0,
                                                    modifier = Modifier.testTag("move_up_block_$idx")
                                                ) {
                                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Move block up")
                                                }
                                                IconButton(
                                                    onClick = { onFlowChange(flowDoc.moveBlock(idx, idx + 1)) },
                                                    enabled = idx < flowDoc.blocks.lastIndex,
                                                    modifier = Modifier.testTag("move_down_block_$idx")
                                                ) {
                                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Move block down")
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Switch(
                                                    checked = block.enabled,
                                                    onCheckedChange = { on ->
                                                        val list = flowDoc.blocks.toMutableList()
                                                        list[idx] = block.copy(enabled = on)
                                                        onFlowChange(flowDoc.copy(blocks = list))
                                                    }
                                                )
                                                IconButton(
                                                    onClick = {
                                                        val list = flowDoc.blocks.toMutableList()
                                                        list.removeAt(idx)
                                                        onFlowChange(flowDoc.copy(blocks = list))
                                                    }
                                                ) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "Delete block", tint = TgRoseError)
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

        // Live Dry-Run Flow Simulator
        Surface(color = tg.cardBg, shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "LIVE SIMULATOR (TEST AS ADMIN OR MEMBER)",
                    style = MaterialTheme.typography.labelMedium,
                    color = tg.accent,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = simAsAdmin,
                        onClick = { simAsAdmin = true },
                        leadingIcon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Test as Admin", maxLines = 1, softWrap = false) }
                    )
                    FilterChip(
                        selected = !simAsAdmin,
                        onClick = { simAsAdmin = false },
                        leadingIcon = { Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Test as Member", maxLines = 1, softWrap = false) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = simInput,
                        onValueChange = { simInput = it },
                        label = { Text("Sample command or message") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("bot_sim_input")
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                simResult = BotFlowExecutor.execute(
                                    doc = flowDoc,
                                    ctx = BotExecutionContext(
                                        bot = previewBot,
                                        inputText = simInput,
                                        senderName = if (simAsAdmin) "Admin" else "Member",
                                        senderRole = if (simAsAdmin) GroupRoles.ADMIN else GroupRoles.MEMBER,
                                        isGroup = true,
                                        chatName = "Test Group",
                                        dryRun = true
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tg.accent,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("bot_sim_run_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Run")
                    }
                }

                simResult?.let { res ->
                    Surface(
                        color = if (!res.allowed) TgRoseError.copy(alpha = 0.12f) else tg.composerFieldBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("bot_sim_output")
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = when {
                                    !res.matched -> "No trigger matched"
                                    !res.allowed -> "BLOCKED: ${res.deniedReason}"
                                    else -> "SUCCESS • ${res.actions.size} action(s) emitted"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    !res.allowed -> TgRoseError
                                    res.matched -> TgOnlineGreen
                                    else -> tg.textSecondary
                                }
                            )
                            res.trace.forEach { step ->
                                Text(
                                    text = "• $step",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = tg.textSecondary
                                )
                            }
                            res.actions.forEach { act ->
                                val preview = when (act) {
                                    is BotEmittedAction.ReplyText -> "Reply: ${act.text}"
                                    is BotEmittedAction.InteractiveCard -> "Card: [${act.payload.title}] ${act.payload.body} (${act.payload.buttons.joinToString { it.label }})"
                                    is BotEmittedAction.CreatePoll -> "Poll: ${act.question}"
                                    is BotEmittedAction.PinLatestMessage -> "Pin latest message"
                                    is BotEmittedAction.SetAutoDelete -> "Auto-delete: ${act.seconds}s"
                                    is BotEmittedAction.WarnMember -> "Warn: ${act.reason}"
                                    is BotEmittedAction.DeleteTriggerMessage -> "Delete message"
                                    is BotEmittedAction.MuteMember -> "Mute: ${act.durationMinutes}m"
                                    is BotEmittedAction.LaunchGame -> "Open game: ${act.gameKind}"
                                    is BotEmittedAction.Notice -> "Notice: ${act.text}"
                                    is BotEmittedAction.UpdateScore -> "Score -> ${act.newScore}"
                                }
                                Text(
                                    text = "→ $preview",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = tg.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun defaultParamFor(type: BotBlockType): String = when (type) {
    BotBlockType.ON_COMMAND -> "/cmd"
    BotBlockType.ON_KEYWORD -> "hello, hi"
    BotBlockType.ON_BUTTON_TAP -> "tap_ok"
    BotBlockType.ON_MEMBER_JOIN -> "New member"
    BotBlockType.REQUIRE_ADMIN -> "Only group admins or owners can run this."
    BotBlockType.CHECK_LINK_BLOCK -> "Block links"
    BotBlockType.CHECK_WORD_BLOCK -> "spam, scam"
    BotBlockType.CHECK_CONTAINS -> "help"
    BotBlockType.CHECK_SCORE_MIN -> "5"
    BotBlockType.SET_VAR -> "status"
    BotBlockType.INCREMENT_SCORE -> "5"
    BotBlockType.RANDOM_PICK -> "Rock, Paper, Scissors"
    BotBlockType.RANDOM_NUMBER -> "1"
    BotBlockType.HTTPS_API_GET -> "https://api.coinbase.com/v2/prices/BTC-USD/spot"
    BotBlockType.SEND_REPLY -> "Hello {{user}}!"
    BotBlockType.SEND_CARD -> "Bot Card"
    BotBlockType.SEND_POLL -> "What is next?"
    BotBlockType.PIN_MESSAGE -> "Pinned by bot"
    BotBlockType.SET_AUTO_DELETE -> "3600"
    BotBlockType.WARN_MEMBER -> "Please follow group rules."
    BotBlockType.DELETE_TRIGGER_MSG -> "Filtered by bot"
    BotBlockType.MUTE_MEMBER -> "60"
    BotBlockType.LAUNCH_GAME -> "DUEL_RPS"
    BotBlockType.SHOW_ALERT -> "Done!"
}

private fun defaultSecondaryFor(type: BotBlockType): String = when (type) {
    BotBlockType.SET_VAR -> "ready"
    BotBlockType.RANDOM_NUMBER -> "6"
    BotBlockType.HTTPS_API_GET -> "data.amount"
    BotBlockType.SEND_CARD -> "Tap an action below || Rules:/rules, Help:/help"
    BotBlockType.SEND_POLL -> "Option A, Option B, Option C"
    else -> ""
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BotCardBubbleContent(
    message: MessageEntity,
    textColor: Color,
    metaColor: Color,
    isGroup: Boolean,
    isGroupStaff: Boolean,
    onButtonTap: (BotCardPayload, BotCardButton) -> Unit,
    onOpenFallback: () -> Unit = {}
) {
    val tg = LocalTelegramColors.current
    val card = remember(message.extraJson) { BotCardPayload.fromJsonString(message.extraJson) }
    if (card == null) {
        Text(text = message.text, style = MaterialTheme.typography.bodyMedium, color = textColor)
        return
    }
    val lockedForUser = isGroup && card.adminOnly && !isGroupStaff
    val headerBrush = when (card.badge) {
        "CHANNEL MGR" -> Brush.linearGradient(listOf(Color(0xFF5B21B6), Color(0xFF9333EA)))
        "GROUP ADMIN" -> Brush.linearGradient(listOf(Color(0xFF065F46), TgOnlineGreen))
        "GROUP DUEL", "ARCADE" -> Brush.linearGradient(listOf(Color(0xFFC2410C), Color(0xFFF59E0B)))
        else -> Brush.linearGradient(listOf(TgBlueDeep, TgBlue))
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.testTag("bot_chat_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(headerBrush)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = when (card.badge) {
                        "GROUP ADMIN", "CHANNEL MGR" -> Icons.Filled.AdminPanelSettings
                        "GROUP DUEL", "ARCADE" -> Icons.Filled.SportsEsports
                        else -> Icons.Filled.SmartToy
                    },
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${card.botUsername} • ${if (card.adminOnly) "ADMIN ONLY" else card.badge}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (card.body.isNotBlank()) {
            Text(text = card.body, style = MaterialTheme.typography.bodyMedium, color = textColor)
        }

        if (card.buttons.isNotEmpty()) {
            if (lockedForUser) {
                Surface(
                    color = TgRoseError.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = TgRoseError, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Only group admins & owners can use these buttons.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TgRoseError
                        )
                    }
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    card.buttons.forEach { btn ->
                        OutlinedButton(
                            onClick = { onButtonTap(card, btn) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("bot_card_btn_${btn.action}")
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = btn.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        } else {
            Text(
                text = "Interactive card • @${card.botUsername}",
                style = MaterialTheme.typography.labelSmall,
                color = metaColor,
                modifier = Modifier.clickable(onClick = onOpenFallback)
            )
        }
    }
}
