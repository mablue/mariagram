package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.privacy.AudienceMode
import com.example.privacy.PrivacyAccessEngine
import com.example.privacy.PrivacyAccessStore
import com.example.privacy.PrivacyPolicy
import com.example.privacy.PrivacyResource
import com.example.privacy.ResourceRule
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.LocaleHelper
import com.example.ui.theme.ProvideLocalizedContent
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError

/**
 * Granular audience & visibility sheet allowing exact per-resource rules
 * (everybody, contacts, specific groups, allow-list, except-list, or nobody)
 * plus a live member access preview tester.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyAccessSheet(
    appLanguage: String,
    selfPubkey: String,
    availableGroups: List<Pair<String, String>>,
    availablePeople: List<Pair<String, String>>,
    contactPubkeys: Set<String>,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tg = LocalTelegramColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var policy by remember { mutableStateOf(PrivacyAccessStore.load(context)) }
    var selectedResource by remember { mutableStateOf(PrivacyResource.TAGS_CHANNELS) }
    var previewPersonPubkey by remember { mutableStateOf(availablePeople.firstOrNull()?.first.orEmpty()) }
    var previewGroupId by remember { mutableStateOf(availableGroups.firstOrNull()?.first.orEmpty()) }

    val activeRule = policy.ruleFor(selectedResource)
    val savedMsg = stringResource(R.string.privacy_access_saved)

    fun updateRule(transform: (ResourceRule) -> ResourceRule) {
        val updated = policy.withRule(selectedResource, transform(policy.ruleFor(selectedResource)))
        policy = updated
        PrivacyAccessStore.save(context, updated)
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
                    .testTag("privacy_access_sheet"),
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
                            .background(Color(0xFF00897B)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = stringResource(R.string.privacy_access_title),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.privacy_access_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tg.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.privacy_access_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textSecondary
                        )
                    }
                }

                // Summary bar
                val restrictedCount = remember(policy) {
                    PrivacyAccessEngine.summaryCount(policy) { it.mode != AudienceMode.EVERYBODY }
                }
                Surface(
                    color = tg.groupedBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (restrictedCount > 0) TgOnlineGreen else tg.accent)
                        )
                        Text(
                            text = stringResource(
                                R.string.privacy_access_summary_fmt,
                                LocaleHelper.ltrIsolate(restrictedCount.toString()),
                                LocaleHelper.ltrIsolate(PrivacyResource.entries.size.toString())
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Resource selector chips
                Text(
                    text = stringResource(R.string.privacy_access_resource_header),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tg.accent
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrivacyResource.entries.forEach { resource ->
                        val isSelected = selectedResource == resource
                        val rRule = policy.ruleFor(resource)
                        val dotColor = audienceBadgeColor(rRule.mode)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedResource = resource },
                            leadingIcon = {
                                Icon(
                                    imageVector = resourceIcon(resource),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            trailingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(resourceLabelRes(resource)),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag("privacy_res_${resource.name.lowercase()}")
                        )
                    }
                }

                // Active resource card with 6 AudienceModes
                Surface(
                    color = tg.groupedBg,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = resourceIcon(selectedResource),
                                contentDescription = null,
                                tint = tg.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(resourceLabelRes(selectedResource)),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tg.textPrimary
                            )
                        }

                        AudienceMode.entries.forEach { mode ->
                            val selected = activeRule.mode == mode
                            Surface(
                                color = if (selected) tg.accent.copy(alpha = 0.14f) else tg.cardBg,
                                shape = RoundedCornerShape(12.dp),
                                border = if (selected) BorderStroke(1.dp, tg.accent) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        updateRule { it.copy(mode = mode) }
                                    }
                                    .testTag("privacy_mode_${mode.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(audienceBadgeColor(mode))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(audienceLabelRes(mode)),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = tg.textPrimary
                                        )
                                        Text(
                                            text = stringResource(audienceDescRes(mode)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tg.textSecondary
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = tg.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Specific groups selector
                        if (activeRule.mode == AudienceMode.SPECIFIC_GROUPS) {
                            HorizontalDivider(color = tg.divider)
                            Text(
                                text = stringResource(R.string.privacy_access_pick_groups),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = tg.textPrimary
                            )
                            if (availableGroups.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.privacy_access_no_groups),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tg.textSecondary
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 180.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    availableGroups.forEach { (gid, gTitle) ->
                                        val checked = gid in activeRule.allowedGroupIds
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    updateRule { r ->
                                                        val next = if (checked) r.allowedGroupIds - gid else r.allowedGroupIds + gid
                                                        r.copy(allowedGroupIds = next)
                                                    }
                                                }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = { isChecked ->
                                                    updateRule { r ->
                                                        val next = if (isChecked) r.allowedGroupIds + gid else r.allowedGroupIds - gid
                                                        r.copy(allowedGroupIds = next)
                                                    }
                                                }
                                            )
                                            Icon(
                                                imageVector = Icons.Filled.Groups,
                                                contentDescription = null,
                                                tint = Color(0xFF1E88E5),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = gTitle,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = tg.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Include / exclude members selector
                        if (activeRule.mode == AudienceMode.ALLOW_LIST || activeRule.mode == AudienceMode.SPECIFIC_GROUPS) {
                            HorizontalDivider(color = tg.divider)
                            MemberToggleList(
                                title = stringResource(R.string.privacy_access_include_members),
                                people = availablePeople,
                                selected = activeRule.includedPubkeys,
                                accentColor = TgOnlineGreen,
                                onToggle = { pk ->
                                    updateRule { r ->
                                        val next = if (pk in r.includedPubkeys) r.includedPubkeys - pk else r.includedPubkeys + pk
                                        r.copy(includedPubkeys = next)
                                    }
                                }
                            )
                        }

                        if (activeRule.mode != AudienceMode.NOBODY) {
                            HorizontalDivider(color = tg.divider)
                            MemberToggleList(
                                title = stringResource(R.string.privacy_access_exclude_members),
                                people = availablePeople,
                                selected = activeRule.excludedPubkeys,
                                accentColor = TgRoseError,
                                onToggle = { pk ->
                                    updateRule { r ->
                                        val next = if (pk in r.excludedPubkeys) r.excludedPubkeys - pk else r.excludedPubkeys + pk
                                        r.copy(excludedPubkeys = next)
                                    }
                                }
                            )
                        }
                    }
                }

                // Live Access Preview Tester
                if (availablePeople.isNotEmpty()) {
                    Surface(
                        color = tg.groupedBg,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Visibility,
                                    contentDescription = null,
                                    tint = tg.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.privacy_access_preview_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tg.textPrimary
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availablePeople.take(12).forEach { (pk, label) ->
                                    FilterChip(
                                        selected = previewPersonPubkey == pk,
                                        onClick = { previewPersonPubkey = pk },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(14.dp))
                                        },
                                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    )
                                }
                            }
                            if (activeRule.mode == AudienceMode.SPECIFIC_GROUPS && availableGroups.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = previewGroupId.isEmpty(),
                                        onClick = { previewGroupId = "" },
                                        label = { Text(stringResource(R.string.privacy_access_no_group_ctx)) }
                                    )
                                    availableGroups.take(8).forEach { (gid, gTitle) ->
                                        FilterChip(
                                            selected = previewGroupId == gid,
                                            onClick = { previewGroupId = gid },
                                            label = { Text(gTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                        )
                                    }
                                }
                            }
                            val allowed = PrivacyAccessEngine.canView(
                                policy = policy,
                                resource = selectedResource,
                                viewerPubkey = previewPersonPubkey,
                                selfPubkey = selfPubkey,
                                contacts = contactPubkeys,
                                viewerGroupIds = if (previewGroupId.isNotBlank()) setOf(previewGroupId) else emptySet()
                            )
                            val statusColor = if (allowed) TgOnlineGreen else TgRoseError
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(statusColor.copy(alpha = 0.14f))
                                    .border(1.dp, statusColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (allowed) Icons.Filled.CheckCircle else Icons.Filled.Block,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (allowed) R.string.privacy_access_preview_allowed
                                        else R.string.privacy_access_preview_denied
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                            }
                        }
                    }
                }

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = {
                            val reset = PrivacyPolicy()
                            policy = reset
                            PrivacyAccessStore.save(context, reset)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("privacy_reset_button")
                    ) {
                        Text(stringResource(R.string.privacy_access_reset))
                    }
                    Button(
                        onClick = {
                            PrivacyAccessStore.save(context, policy)
                            onNotify(savedMsg)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("privacy_save_button")
                    ) {
                        Text(stringResource(R.string.action_save), color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberToggleList(
    title: String,
    people: List<Pair<String, String>>,
    selected: Set<String>,
    accentColor: Color,
    onToggle: (String) -> Unit
) {
    val tg = LocalTelegramColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
        if (people.isEmpty()) {
            Text(
                text = stringResource(R.string.privacy_access_no_people),
                style = MaterialTheme.typography.bodySmall,
                color = tg.textSecondary
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 160.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                people.forEach { (pk, label) ->
                    val isChecked = pk in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggle(pk) }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = isChecked, onCheckedChange = { onToggle(pk) })
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isChecked) accentColor else tg.textSecondary.copy(alpha = 0.35f))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tg.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun resourceIcon(resource: PrivacyResource): ImageVector = when (resource) {
    PrivacyResource.PROFILE_PHOTO -> Icons.Filled.AccountCircle
    PrivacyResource.BIO_ABOUT -> Icons.Filled.Info
    PrivacyResource.LAST_SEEN -> Icons.Filled.Schedule
    PrivacyResource.READ_RECEIPTS -> Icons.Filled.DoneAll
    PrivacyResource.DIRECT_MESSAGES -> Icons.Filled.Mail
    PrivacyResource.CALLS_CONFERENCE -> Icons.Filled.Call
    PrivacyResource.STORIES -> Icons.Filled.PlayCircle
    PrivacyResource.TAGS_CHANNELS -> Icons.Filled.AlternateEmail
    PrivacyResource.GROUP_INVITES -> Icons.Filled.GroupAdd
}

private fun resourceLabelRes(resource: PrivacyResource): Int = when (resource) {
    PrivacyResource.PROFILE_PHOTO -> R.string.privacy_res_photo
    PrivacyResource.BIO_ABOUT -> R.string.privacy_res_bio
    PrivacyResource.LAST_SEEN -> R.string.privacy_res_last_seen
    PrivacyResource.READ_RECEIPTS -> R.string.privacy_res_read_receipts
    PrivacyResource.DIRECT_MESSAGES -> R.string.privacy_res_dm
    PrivacyResource.CALLS_CONFERENCE -> R.string.privacy_res_calls
    PrivacyResource.STORIES -> R.string.privacy_res_stories
    PrivacyResource.TAGS_CHANNELS -> R.string.privacy_res_tags
    PrivacyResource.GROUP_INVITES -> R.string.privacy_res_invites
}

private fun audienceLabelRes(mode: AudienceMode): Int = when (mode) {
    AudienceMode.EVERYBODY -> R.string.privacy_mode_everybody
    AudienceMode.CONTACTS -> R.string.privacy_mode_contacts
    AudienceMode.SPECIFIC_GROUPS -> R.string.privacy_mode_specific_groups
    AudienceMode.ALLOW_LIST -> R.string.privacy_mode_allow_list
    AudienceMode.EXCEPT_LIST -> R.string.privacy_mode_except_list
    AudienceMode.NOBODY -> R.string.privacy_mode_nobody
}

private fun audienceDescRes(mode: AudienceMode): Int = when (mode) {
    AudienceMode.EVERYBODY -> R.string.privacy_mode_everybody_desc
    AudienceMode.CONTACTS -> R.string.privacy_mode_contacts_desc
    AudienceMode.SPECIFIC_GROUPS -> R.string.privacy_mode_specific_groups_desc
    AudienceMode.ALLOW_LIST -> R.string.privacy_mode_allow_list_desc
    AudienceMode.EXCEPT_LIST -> R.string.privacy_mode_except_list_desc
    AudienceMode.NOBODY -> R.string.privacy_mode_nobody_desc
}

private fun audienceBadgeColor(mode: AudienceMode): Color = when (mode) {
    AudienceMode.EVERYBODY -> Color(0xFF1E88E5)
    AudienceMode.CONTACTS -> TgOnlineGreen
    AudienceMode.SPECIFIC_GROUPS -> Color(0xFF7B1FA2)
    AudienceMode.ALLOW_LIST -> Color(0xFF00897B)
    AudienceMode.EXCEPT_LIST -> Color(0xFFFB8C00)
    AudienceMode.NOBODY -> TgRoseError
}
