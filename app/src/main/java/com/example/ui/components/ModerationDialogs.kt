package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ModerationFlagEntity
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgRoseError

data class ReportRequest(
    val targetKey: String,
    val targetType: String, // USER, GROUP, CHANNEL, MESSAGE
    val displayName: String,
    val pubkeyOrEventId: String
)

private val REPORT_REASON_RES = listOf(
    com.example.R.string.report_reason_nsfw to "Explicit / NSFW Profile Photo or Media",
    com.example.R.string.report_reason_violence to "Graphic Violence or Gore",
    com.example.R.string.report_reason_spam to "Spam or Scam",
    com.example.R.string.report_reason_harassment to "Harassment or Abuse",
    com.example.R.string.report_reason_impersonation to "Impersonation",
    com.example.R.string.report_reason_illegal to "Illegal or Harmful Content"
)

@Composable
fun ReportContentDialog(
    request: ReportRequest,
    hideReportedDefault: Boolean,
    onDismiss: () -> Unit,
    onSubmitReport: (reason: String, alsoHideFromSearch: Boolean) -> Unit
) {
    val tg = LocalTelegramColors.current
    var selectedReason by remember(request) { mutableStateOf(REPORT_REASON_RES.first().second) }
    var extraDetails by remember(request) { mutableStateOf("") }
    var alsoHide by remember(request) { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Flag, contentDescription = null, tint = TgRoseError)
                Text(
                    androidx.compose.ui.res.stringResource(
                        com.example.R.string.report_title_fmt,
                        request.targetType.lowercase().replaceFirstChar { it.uppercase() }
                    )
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = androidx.compose.ui.res.stringResource(com.example.R.string.report_body_fmt, request.displayName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tg.textSecondary
                )
                REPORT_REASON_RES.forEach { (resId, reasonKey) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedReason = reasonKey }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedReason == reasonKey,
                            onClick = { selectedReason = reasonKey }
                        )
                        Text(
                            text = androidx.compose.ui.res.stringResource(resId),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tg.textPrimary
                        )
                    }
                }
                OutlinedTextField(
                    value = extraDetails,
                    onValueChange = { extraDetails = it },
                    label = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.report_extra_details)) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { alsoHide = !alsoHide },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = alsoHide,
                        onCheckedChange = { alsoHide = it }
                    )
                    Text(
                        text = if (hideReportedDefault) {
                            androidx.compose.ui.res.stringResource(com.example.R.string.report_hide_immediately)
                        } else {
                            androidx.compose.ui.res.stringResource(com.example.R.string.report_also_hide)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tg.textSecondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = TgRoseError, contentColor = Color.White),
                onClick = {
                    val fullReason = if (extraDetails.isBlank()) selectedReason else "$selectedReason: ${extraDetails.trim()}"
                    onSubmitReport(fullReason, alsoHide)
                }
            ) {
                Text(androidx.compose.ui.res.stringResource(com.example.R.string.report_submit))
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
fun HiddenAndReportedDialog(
    flags: List<ModerationFlagEntity>,
    onDismiss: () -> Unit,
    onRestore: (String) -> Unit
) {
    val tg = LocalTelegramColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.hidden_reported_title_fmt, flags.size)) },
        text = {
            if (flags.isEmpty()) {
                Text(
                    text = androidx.compose.ui.res.stringResource(com.example.R.string.hidden_reported_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tg.textSecondary
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 340.dp)) {
                    items(flags, key = { it.targetKey }) { flag ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (flag.isReported) Icons.Filled.Flag else Icons.Filled.VisibilityOff,
                                    contentDescription = null,
                                    tint = if (flag.isReported) TgRoseError else tg.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = flag.displayName.ifBlank { flag.targetKey },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tg.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val statusText = buildString {
                                        append(flag.targetType.lowercase().replaceFirstChar { it.uppercase() })
                                        if (flag.isReported) append(" • Reported (${flag.reportReason.ifBlank { "flagged" }})")
                                        if (flag.isHidden) append(" • Hidden in search")
                                    }
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tg.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onRestore(flag.targetKey) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Restore,
                                        contentDescription = "Restore item",
                                        tint = TgBlue
                                    )
                                }
                            }
                            HorizontalDivider(color = tg.divider)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(androidx.compose.ui.res.stringResource(com.example.R.string.action_done))
            }
        }
    )
}

@Composable
fun TagPillRow(
    tags: List<String>,
    selectedTag: String? = null,
    onTagClick: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tg = LocalTelegramColors.current
    if (tags.isEmpty()) return
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tags.forEach { tag ->
            val isSelected = selectedTag != null && selectedTag.equals(tag, ignoreCase = true)
            Surface(
                color = if (isSelected) TgBlue else tg.accent.copy(alpha = 0.12f),
                shape = RoundedCornerShape(999.dp),
                modifier = if (onTagClick != null) {
                    Modifier.clip(RoundedCornerShape(999.dp)).clickable { onTagClick(tag) }
                } else {
                    Modifier
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tag,
                        contentDescription = null,
                        tint = if (isSelected) Color.White else tg.accent,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = tag,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isSelected) Color.White else tg.accent
                    )
                }
            }
        }
    }
}
