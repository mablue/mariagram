package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DesktopMac
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.mesh.MeshServerStats
import com.example.nostr.Bech32
import com.example.ui.theme.LocaleHelper
import com.example.ui.theme.MariagramLightPink
import com.example.ui.theme.MariagramMagenta
import com.example.ui.theme.ProvideLocalizedContent
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.LocalTelegramColors
import com.example.web.CrossPlatformLinks
import com.example.web.MariagramWebClient

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MultiPlatformCenterSheet(
    appLanguage: String,
    selfPubkey: String,
    displayName: String,
    meshRelayEnabled: Boolean,
    meshServerStats: MeshServerStats,
    strictMariagramOnly: Boolean,
    onToggleMeshRelay: (Boolean) -> Unit,
    onToggleStrictMariagramOnly: (Boolean) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val tg = LocalTelegramColors.current

    val npub = remember(selfPubkey) { runCatching { Bech32.npub(selfPubkey) }.getOrNull().orEmpty() }
    val webUrl = remember(meshServerStats, appLanguage) {
        val base = CrossPlatformLinks.buildWebAppUrl(
            wsUrls = meshServerStats.localUrls,
            preferredPort = if (meshServerStats.port > 0) meshServerStats.port else 18080
        )
        val langParam = if (appLanguage in setOf("fa", "ar", "en")) "?lang=$appLanguage" else ""
        base + langParam
    }
    val wsUrl = remember(meshServerStats) {
        meshServerStats.localUrls.firstOrNull().orEmpty()
    }
    val nostrLink = remember(npub) { CrossPlatformLinks.buildNostrDeepLink(npub) }
    val browserProfileUrl = remember(npub) { CrossPlatformLinks.buildUniversalWebProfileUrl(npub) }

    val copiedWebMsg = stringResource(R.string.multiplat_copied_url)
    val exportedHtmlMsg = stringResource(R.string.multiplat_exported_html)

    val saveHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val html = MariagramWebClient.buildHtml(
                    relayWsUrl = wsUrl,
                    language = if (appLanguage in setOf("fa", "ar", "en")) appLanguage else "en",
                    defaultTitle = displayName.ifBlank { "Mariagram" }
                )
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(html.toByteArray(Charsets.UTF_8))
                }
                onNotify(exportedHtmlMsg)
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .testTag("multi_platform_sheet"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF14102E), Color(0xFF2B144D), Color(0xFF4F1348))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MariagramMagenta.copy(alpha = 0.28f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Devices,
                                        contentDescription = null,
                                        tint = MariagramLightPink,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.multiplat_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = stringResource(R.string.multiplat_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MariagramLightPink
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PlatformChip("Web / PWA", Icons.Filled.Language)
                            PlatformChip("iOS Safari", Icons.Filled.PhoneIphone)
                            PlatformChip("Windows", Icons.Filled.Computer)
                            PlatformChip("macOS", Icons.Filled.DesktopMac)
                            PlatformChip("Linux", Icons.Filled.Public)
                            PlatformChip("Android", Icons.Filled.PhoneAndroid)
                        }
                    }
                }

                // Built-in Web & Relay Server Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tg.groupedBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.multiplat_web_server_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tg.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (meshServerStats.running) {
                                        stringResource(R.string.multiplat_web_server_on)
                                    } else {
                                        stringResource(R.string.multiplat_web_server_off)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (meshServerStats.running) TgOnlineGreen else tg.textSecondary
                                )
                            }
                            Switch(
                                checked = meshRelayEnabled,
                                onCheckedChange = onToggleMeshRelay,
                                colors = SwitchDefaults.colors(checkedTrackColor = tg.accent),
                                modifier = Modifier.testTag("multiplat_server_switch")
                            )
                        }

                        if (meshServerStats.running) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tg.cardBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = LocaleHelper.ltrIsolate(webUrl),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tg.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(webUrl))
                                            onNotify(copiedWebMsg)
                                        },
                                        modifier = Modifier.testTag("multiplat_copy_web_url")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = stringResource(R.string.multiplat_copy_url),
                                            tint = tg.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    saveHtmlLauncher.launch("Mariagram-Web.html")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = tg.accent),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("multiplat_export_html_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.multiplat_export_html),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    val shareText = CrossPlatformLinks.buildShareInviteText(
                                        displayName = displayName,
                                        npub = npub,
                                        webUrl = if (meshServerStats.running) webUrl else null
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, null))
                                },
                                modifier = Modifier.testTag("multiplat_share_invite_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.multiplat_share))
                            }
                        }
                    }
                }

                // Cross-Client Interoperability (iOS Damus/Primal, Desktop, Web Nostr clients)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tg.groupedBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.multiplat_open_nostr_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tg.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.multiplat_open_nostr_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tg.textSecondary
                                )
                            }
                            Switch(
                                checked = !strictMariagramOnly,
                                onCheckedChange = { openMode -> onToggleStrictMariagramOnly(!openMode) },
                                colors = SwitchDefaults.colors(checkedTrackColor = TgOnlineGreen),
                                modifier = Modifier.testTag("multiplat_open_mode_switch")
                            )
                        }

                        if (browserProfileUrl.isNotEmpty()) {
                            HorizontalDivider(color = tg.divider)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(nostrLink))
                                        onNotify(copiedWebMsg)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("multiplat_copy_nostr_btn")
                                ) {
                                    Text(
                                        text = stringResource(R.string.multiplat_copy_nostr),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(browserProfileUrl))
                                        onNotify(copiedWebMsg)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("multiplat_copy_profile_btn")
                                ) {
                                    Text(
                                        text = stringResource(R.string.multiplat_copy_profile),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun PlatformChip(label: String, icon: ImageVector) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.12f),
        modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = LocaleHelper.ltrIsolate(label),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
