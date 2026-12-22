package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.avatar.AvatarConfig
import com.example.avatar.FunnyAvatarCanvas
import com.example.nostr.Bech32
import com.example.nostr.SavedAccount
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.LocaleHelper
import com.example.ui.theme.ProvideLocalizedContent
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError

/**
 * Multi-account switcher bottom sheet letting users create unlimited accounts,
 * import existing keys, switch instantaneously, or remove inactive accounts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSwitcherSheet(
    appLanguage: String,
    activePubkey: String,
    accounts: List<SavedAccount>,
    busy: Boolean = false,
    onSwitchAccount: (String) -> Unit,
    onCreateOrImportAccount: (nsecOrHex: String?, displayName: String, username: String) -> Unit,
    onRemoveAccount: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tg = LocalTelegramColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showAddForm by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newUsername by remember { mutableStateOf("") }
    var importKey by remember { mutableStateOf("") }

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
                    .testTag("account_switcher_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tg.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwitchAccount,
                            contentDescription = stringResource(R.string.accounts_title),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.accounts_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tg.textPrimary
                        )
                        Text(
                            text = stringResource(
                                R.string.accounts_subtitle_fmt,
                                LocaleHelper.ltrIsolate(accounts.size.toString())
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textSecondary
                        )
                    }
                }

                // Saved accounts list
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    accounts.forEach { acc ->
                        val isActive = acc.pubkey.equals(activePubkey, ignoreCase = true)
                        val avatar = remember(acc.avatarJson, acc.pubkey) {
                            AvatarConfig.fromJsonString(acc.avatarJson) ?: AvatarConfig.fromSeed(acc.pubkey)
                        }
                        val label = acc.displayName.ifBlank {
                            acc.username.takeIf { it.isNotBlank() }?.let { "@$it" }
                                ?: Bech32.shortNpub(acc.pubkey)
                        }
                        Surface(
                            color = if (isActive) tg.accent.copy(alpha = 0.14f) else tg.groupedBg,
                            shape = RoundedCornerShape(14.dp),
                            border = if (isActive) BorderStroke(1.2.dp, tg.accent) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !busy && !isActive) {
                                    onSwitchAccount(acc.pubkey)
                                }
                                .testTag("account_item_${acc.pubkey.take(8)}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(tg.accent.copy(alpha = 0.18f))
                                ) {
                                    FunnyAvatarCanvas(
                                        config = avatar,
                                        headOnly = true,
                                        modifier = Modifier.matchParentSize()
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = tg.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = if (acc.username.isNotBlank()) {
                                        "@${acc.username} · ${Bech32.shortNpub(acc.pubkey)}"
                                    } else {
                                        Bech32.shortNpub(acc.pubkey)
                                    }
                                    Text(
                                        text = LocaleHelper.ltrIsolate(sub),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tg.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isActive) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = stringResource(R.string.accounts_active_badge),
                                        tint = TgOnlineGreen,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    IconButton(
                                        enabled = !busy,
                                        onClick = { onRemoveAccount(acc.pubkey) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = stringResource(R.string.accounts_remove_cd),
                                            tint = TgRoseError
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = tg.divider)

                if (!showAddForm) {
                    Button(
                        enabled = !busy,
                        onClick = { showAddForm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = tg.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("accounts_add_open_button")
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.accounts_add_new_btn), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Surface(
                        color = tg.groupedBg,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.accounts_add_form_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tg.textPrimary
                            )
                            OutlinedTextField(
                                value = newName,
                                onValueChange = { newName = it },
                                label = { Text(stringResource(R.string.settings_display_name_label)) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("accounts_new_name_input")
                            )
                            OutlinedTextField(
                                value = newUsername,
                                onValueChange = { newUsername = it },
                                label = { Text(stringResource(R.string.username_label)) },
                                singleLine = true,
                                prefix = { Text("@", color = tg.accent, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = importKey,
                                onValueChange = { importKey = it },
                                label = { Text(stringResource(R.string.accounts_import_key_optional)) },
                                leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TextButton(
                                    onClick = { showAddForm = false },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(R.string.action_cancel))
                                }
                                Button(
                                    enabled = !busy,
                                    onClick = {
                                        val keyClean = importKey.trim().ifBlank { null }
                                        onCreateOrImportAccount(keyClean, newName.trim(), newUsername.trim())
                                        newName = ""
                                        newUsername = ""
                                        importKey = ""
                                        showAddForm = false
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("accounts_create_confirm_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.accounts_create_confirm))
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.action_close))
                }
            }
        }
    }
}
