package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.data.ChatFolderConfig
import com.example.data.ChatFolderDefaults
import com.example.data.MapEventCategory
import com.example.safety.SafeVisualMode
import java.util.Locale

@Composable
fun localizedFolderTitle(folder: ChatFolderConfig): String {
    if (!ChatFolderDefaults.isDefaultTitleForId(folder)) return folder.title
    return when (folder.id) {
        ChatFolderDefaults.ID_ALL -> stringResource(R.string.folder_all)
        ChatFolderDefaults.ID_UNREAD -> stringResource(R.string.folder_unread)
        ChatFolderDefaults.ID_PERSONAL -> stringResource(R.string.folder_personal)
        ChatFolderDefaults.ID_GROUPS -> stringResource(R.string.folder_groups)
        ChatFolderDefaults.ID_CHANNELS -> stringResource(R.string.folder_channels)
        "preset_contacts" -> stringResource(R.string.folder_preset_contacts)
        "preset_work" -> stringResource(R.string.folder_preset_work)
        "preset_news" -> stringResource(R.string.folder_preset_news)
        "preset_unmuted" -> stringResource(R.string.folder_preset_important)
        "preset_family" -> stringResource(R.string.folder_preset_family)
        else -> folder.title
    }
}

@Composable
fun localizedDistance(km: Double): String {
    return when {
        km < 1.0 -> stringResource(R.string.map_dist_meters_fmt, (km * 1000).toInt().coerceAtLeast(10))
        km < 100.0 -> stringResource(R.string.map_dist_km_decimal_fmt, String.format(Locale.US, "%.1f", km))
        else -> stringResource(R.string.map_dist_km_int_fmt, km.toInt())
    }
}

@Composable
fun localizedSafeModeLabel(mode: SafeVisualMode): String = when (mode) {
    SafeVisualMode.STRICT -> stringResource(R.string.safe_mode_strict_label)
    SafeVisualMode.BALANCED -> stringResource(R.string.safe_mode_balanced_label)
    SafeVisualMode.OFF -> stringResource(R.string.safe_mode_off_label)
}

@Composable
fun localizedSafeModeSubtitle(mode: SafeVisualMode): String = when (mode) {
    SafeVisualMode.STRICT -> stringResource(R.string.safe_mode_strict_sub)
    SafeVisualMode.BALANCED -> stringResource(R.string.safe_mode_balanced_sub)
    SafeVisualMode.OFF -> stringResource(R.string.safe_mode_off_sub)
}

@Composable
fun localizedMapEventCategory(category: MapEventCategory): String = when (category) {
    MapEventCategory.HANGOUT -> stringResource(R.string.map_event_cat_hangout)
    MapEventCategory.GAMING -> stringResource(R.string.map_event_cat_gaming)
    MapEventCategory.COFFEE -> stringResource(R.string.map_event_cat_coffee)
    MapEventCategory.STUDY -> stringResource(R.string.map_event_cat_study)
    MapEventCategory.SPORTS -> stringResource(R.string.map_event_cat_sports)
    MapEventCategory.MUSIC -> stringResource(R.string.map_event_cat_music)
}
