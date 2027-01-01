package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MapEventCategory
import com.example.data.MapEventPin
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TgBlue
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError
import java.util.Locale

private val EVENT_DURATION_HOURS = listOf(1, 2, 6, 12, 24)

@Composable
fun CreateMapEventDialog(
    lat: Double,
    lon: Double,
    onDismiss: () -> Unit,
    onCreate: (title: String, description: String, category: MapEventCategory, durationHours: Int) -> Unit
) {
    val tg = LocalTelegramColors.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(MapEventCategory.HANGOUT) }
    var durationHours by remember { mutableIntStateOf(2) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Event, contentDescription = null, tint = TgBlue)
                Text(androidx.compose.ui.res.stringResource(com.example.R.string.map_event_create_title))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = androidx.compose.ui.res.stringResource(
                        com.example.R.string.map_event_pinned_fmt,
                        String.format(Locale.US, "%.3f", lat),
                        String.format(Locale.US, "%.3f", lon)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = tg.textSecondary
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.map_event_title_label)) },
                    placeholder = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.map_event_title_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_event_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 240) description = it },
                    label = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.map_event_details_label)) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = androidx.compose.ui.res.stringResource(com.example.R.string.map_event_category),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tg.textSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MapEventCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text("${cat.emoji} ${com.example.ui.components.localizedMapEventCategory(cat)}") }
                        )
                    }
                }
                Text(
                    text = androidx.compose.ui.res.stringResource(com.example.R.string.map_event_duration),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tg.textSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EVENT_DURATION_HOURS.forEach { hrs ->
                        FilterChip(
                            selected = durationHours == hrs,
                            onClick = { durationHours = hrs },
                            label = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.map_duration_hours_fmt, hrs)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title.trim(), description.trim(), category, durationHours) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = TgBlue, contentColor = Color.White),
                modifier = Modifier.testTag("map_event_submit_button")
            ) {
                Text(androidx.compose.ui.res.stringResource(com.example.R.string.map_event_pin_btn))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(androidx.compose.ui.res.stringResource(com.example.R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveMapEventsSheet(
    events: List<MapEventPin>,
    selfPubkey: String,
    nowSec: Long,
    onDismiss: () -> Unit,
    onCreateClick: () -> Unit,
    onFocusEvent: (MapEventPin) -> Unit,
    onToggleRsvp: (String) -> Unit,
    onReportEvent: (MapEventPin) -> Unit
) {
    val tg = LocalTelegramColors.current
    val activeEvents = remember(events, nowSec) {
        events.filterNot { it.isExpired(nowSec) }.sortedBy { it.expiresAt }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tg.cardBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(max = 520.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Event, contentDescription = null, tint = TgBlue)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.map_events_title_fmt, activeEvents.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tg.textPrimary
                    )
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.map_events_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = tg.textSecondary
                    )
                }
                Button(
                    onClick = onCreateClick,
                    colors = ButtonDefaults.buttonColors(containerColor = TgBlue, contentColor = Color.White),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("map_events_create_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.map_events_new),
                        maxLines = 1,
                        softWrap = false,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = tg.divider)
            Spacer(Modifier.height(8.dp))

            if (activeEvents.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("🎉", fontSize = 32.sp)
                        Text(
                            text = androidx.compose.ui.res.stringResource(com.example.R.string.map_events_empty),
                            style = MaterialTheme.typography.titleSmall,
                            color = tg.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Drop a timed meetup pin for coffee, gaming, or study.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textSecondary
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(activeEvents, key = { it.eventId }) { event ->
                        val isGoing = selfPubkey in event.rsvpPubkeys
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = tg.groupedBg,
                            border = BorderStroke(1.dp, tg.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onFocusEvent(event) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(TgBlue.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(event.category.emoji, fontSize = 20.sp)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = event.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = tg.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Schedule,
                                                contentDescription = null,
                                                tint = TgOnlineGreen,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "${event.remainingLabel(nowSec)} • ${event.rsvpPubkeys.size} going",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tg.textSecondary
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onReportEvent(event) },
                                        modifier = Modifier.testTag("report_event_${event.eventId}")
                                    ) {
                                        Icon(
                                            Icons.Filled.Flag,
                                            contentDescription = "Report event",
                                            tint = TgRoseError,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (event.description.isNotBlank()) {
                                    Text(
                                        text = event.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tg.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = tg.cardBg,
                                        modifier = Modifier.clickable { onFocusEvent(event) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = TgBlue, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = event.geohash.ifBlank { "View" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tg.textPrimary
                                            )
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Button(
                                        onClick = { onToggleRsvp(event.eventId) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isGoing) TgOnlineGreen else TgBlue,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.testTag("rsvp_event_${event.eventId}")
                                    ) {
                                        if (isGoing) {
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Going")
                                        } else {
                                            Text("Join")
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
