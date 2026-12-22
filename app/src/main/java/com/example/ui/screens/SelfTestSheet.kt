package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.diagnostics.AppSelfTestEngine
import com.example.diagnostics.DiagCheckResult
import com.example.diagnostics.DiagStatus
import com.example.diagnostics.SelfTestReport
import com.example.diagnostics.SelfTestSnapshot
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.LocaleHelper
import com.example.ui.theme.MariagramLightPink
import com.example.ui.theme.MariagramMagenta
import com.example.ui.theme.ProvideLocalizedContent
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelfTestSheet(
    appLanguage: String,
    snapshot: SelfTestSnapshot,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val tg = LocalTelegramColors.current
    val scope = rememberCoroutineScope()

    var running by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<SelfTestReport?>(null) }

    val copiedMsg = stringResource(R.string.selftest_copied)

    val triggerRun: () -> Unit = {
        if (!running) {
            running = true
            scope.launch {
                try {
                    report = AppSelfTestEngine.runFullSelfTest(context, snapshot)
                } finally {
                    running = false
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tg.cardBg
    ) {
        ProvideLocalizedContent(appLanguage = appLanguage) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 26.dp)
                    .testTag("selftest_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF14102E), Color(0xFF28164F), Color(0xFF4A1444))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MariagramMagenta.copy(alpha = 0.28f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.BugReport,
                                    contentDescription = null,
                                    tint = MariagramLightPink,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.selftest_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = stringResource(R.string.selftest_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MariagramLightPink
                            )
                        }
                    }
                }

                // Action run button
                Button(
                    onClick = triggerRun,
                    enabled = !running,
                    colors = ButtonDefaults.buttonColors(containerColor = tg.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("selftest_run_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (running) {
                            stringResource(R.string.selftest_running)
                        } else if (report == null) {
                            stringResource(R.string.selftest_run_now)
                        } else {
                            stringResource(R.string.selftest_run_again)
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                if (running) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = tg.accent
                    )
                }

                val activeReport = report
                if (activeReport != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SummaryPill(
                            label = "PASS ${activeReport.passCount}",
                            color = TgOnlineGreen,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryPill(
                            label = "WARN ${activeReport.warnCount}",
                            color = Color(0xFFF5B749),
                            modifier = Modifier.weight(1f)
                        )
                        SummaryPill(
                            label = "FAIL ${activeReport.failCount}",
                            color = TgRoseError,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = tg.groupedBg
                        ) {
                            Text(
                                text = LocaleHelper.ltrIsolate("${activeReport.totalDurationMs}ms"),
                                style = MaterialTheme.typography.labelSmall,
                                color = tg.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 310.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(activeReport.checks, key = { it.id }) { check ->
                            DiagCheckCard(check = check)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(activeReport.formatForSharing()))
                                onNotify(copiedMsg)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("selftest_copy_report_button")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.selftest_copy))
                        }
                        FilledTonalButton(
                            onClick = {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, activeReport.formatForSharing())
                                }
                                context.startActivity(Intent.createChooser(send, null))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("selftest_share_report_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.multiplat_share))
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.selftest_privacy_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = tg.textSecondary,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryPill(label: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.16f)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = LocaleHelper.ltrIsolate(label),
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DiagCheckCard(check: DiagCheckResult) {
    val tg = LocalTelegramColors.current
    val (icon, tint) = when (check.status) {
        DiagStatus.PASS -> Icons.Filled.CheckCircle to TgOnlineGreen
        DiagStatus.WARN -> Icons.Filled.WarningAmber to Color(0xFFF5B749)
        DiagStatus.FAIL -> Icons.Filled.Error to TgRoseError
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tg.groupedBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = check.status.name,
                tint = tint,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = check.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tg.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = LocaleHelper.ltrIsolate("${check.durationMs}ms"),
                        style = MaterialTheme.typography.labelSmall,
                        color = tg.textSecondary
                    )
                }
                Text(
                    text = check.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = tg.textSecondary
                )
            }
        }
    }
}
