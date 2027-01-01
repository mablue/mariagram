package com.example.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import org.json.JSONObject

enum class NotifyCategory(val channelSuffix: String, val defaultColor: BadgeColor) {
    PRIVATE_DM("private_dm", BadgeColor.RED),
    GROUP_CHAT("group_chat", BadgeColor.BLUE),
    NEW_TAG("new_tag", BadgeColor.MAGENTA),
    CONFERENCE_CALL("conference_call", BadgeColor.GREEN),
    QUIZ_REMINDER("quiz_reminder", BadgeColor.AMBER)
}

enum class MuteMode { ACTIVE, MUTE_1H, MUTE_8H, MUTE_FOREVER }

enum class VibrationPreset(val pattern: LongArray?) {
    OFF(null),
    SHORT(longArrayOf(0, 140)),
    DOUBLE(longArrayOf(0, 140, 100, 140)),
    LONG(longArrayOf(0, 450)),
    PULSE(longArrayOf(0, 120, 80, 120, 80, 260))
}

enum class SoundPreset { DEFAULT, SOFT_PING, URGENT_RING, SILENT }

enum class BadgeColor(val argb: Long) {
    RED(0xFFE53935),
    MAGENTA(0xFFD81B60),
    BLUE(0xFF1E88E5),
    GREEN(0xFF00A86B),
    AMBER(0xFFFB8C00),
    PURPLE(0xFF7B1FA2)
}

data class CategoryNotifyConfig(
    val mutedUntilMs: Long = 0L,
    val muteMode: MuteMode = MuteMode.ACTIVE,
    val vibration: VibrationPreset = VibrationPreset.DOUBLE,
    val sound: SoundPreset = SoundPreset.DEFAULT,
    val badgeColor: BadgeColor = BadgeColor.RED,
    val showBadgeDot: Boolean = true
) {
    fun isMutedNow(nowMs: Long = System.currentTimeMillis()): Boolean = when (muteMode) {
        MuteMode.ACTIVE -> false
        MuteMode.MUTE_FOREVER -> true
        MuteMode.MUTE_1H, MuteMode.MUTE_8H -> mutedUntilMs > nowMs
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("mutedUntilMs", mutedUntilMs)
        put("muteMode", muteMode.name)
        put("vibration", vibration.name)
        put("sound", sound.name)
        put("badgeColor", badgeColor.name)
        put("showBadgeDot", showBadgeDot)
    }

    companion object {
        fun fromJson(obj: JSONObject?, fallbackColor: BadgeColor): CategoryNotifyConfig {
            if (obj == null) return CategoryNotifyConfig(badgeColor = fallbackColor)
            return CategoryNotifyConfig(
                mutedUntilMs = obj.optLong("mutedUntilMs", 0L),
                muteMode = runCatching { MuteMode.valueOf(obj.optString("muteMode", MuteMode.ACTIVE.name)) }
                    .getOrDefault(MuteMode.ACTIVE),
                vibration = runCatching { VibrationPreset.valueOf(obj.optString("vibration", VibrationPreset.DOUBLE.name)) }
                    .getOrDefault(VibrationPreset.DOUBLE),
                sound = runCatching { SoundPreset.valueOf(obj.optString("sound", SoundPreset.DEFAULT.name)) }
                    .getOrDefault(SoundPreset.DEFAULT),
                badgeColor = runCatching { BadgeColor.valueOf(obj.optString("badgeColor", fallbackColor.name)) }
                    .getOrDefault(fallbackColor),
                showBadgeDot = obj.optBoolean("showBadgeDot", true)
            )
        }
    }
}

data class NotificationPreferences(
    val masterEnabled: Boolean = true,
    val categories: Map<NotifyCategory, CategoryNotifyConfig> =
        NotifyCategory.entries.associateWith { CategoryNotifyConfig(badgeColor = it.defaultColor) }
) {
    fun forCategory(category: NotifyCategory): CategoryNotifyConfig =
        categories[category] ?: CategoryNotifyConfig(badgeColor = category.defaultColor)

    fun withCategory(category: NotifyCategory, config: CategoryNotifyConfig): NotificationPreferences =
        copy(categories = categories.toMutableMap().apply { put(category, config) })

    fun withMute(category: NotifyCategory, mode: MuteMode, nowMs: Long = System.currentTimeMillis()): NotificationPreferences {
        val until = when (mode) {
            MuteMode.ACTIVE -> 0L
            MuteMode.MUTE_1H -> nowMs + 3_600_000L
            MuteMode.MUTE_8H -> nowMs + 8L * 3_600_000L
            MuteMode.MUTE_FOREVER -> Long.MAX_VALUE
        }
        return withCategory(category, forCategory(category).copy(muteMode = mode, mutedUntilMs = until))
    }

    fun toJsonString(): String = JSONObject().apply {
        put("masterEnabled", masterEnabled)
        val mapObj = JSONObject()
        NotifyCategory.entries.forEach { cat -> mapObj.put(cat.name, forCategory(cat).toJson()) }
        put("categories", mapObj)
    }.toString()

    companion object {
        fun fromJsonString(raw: String?): NotificationPreferences {
            if (raw.isNullOrBlank()) return NotificationPreferences()
            return runCatching {
                val obj = JSONObject(raw)
                val mapObj = obj.optJSONObject("categories") ?: JSONObject()
                val loaded = NotifyCategory.entries.associateWith { cat ->
                    CategoryNotifyConfig.fromJson(mapObj.optJSONObject(cat.name), cat.defaultColor)
                }
                NotificationPreferences(
                    masterEnabled = obj.optBoolean("masterEnabled", true),
                    categories = loaded
                )
            }.getOrDefault(NotificationPreferences())
        }
    }
}

data class BadgeSummary(
    val dmCount: Int = 0,
    val groupCount: Int = 0,
    val tagCount: Int = 0,
    val callCount: Int = 0,
    val quizCount: Int = 0
) {
    val totalActive: Int get() = dmCount + groupCount + tagCount + callCount + quizCount
    val hasAnyAlert: Boolean get() = totalActive > 0
}

/**
 * 100% free, decentralized Android notification engine (no centralized push server required).
 * Supports per-category mute timers, custom vibration patterns, sound presets, LED/badge colors,
 * and instant live preview reminders.
 */
object MariagramNotificationManager {
    private const val PREFS_NAME = "mariagram_notify_prefs"
    private const val KEY_PREFS = "prefs_json"
    private const val KEY_ASKED_PERM = "asked_post_notifications"

    const val EXTRA_DIALOG_KEY = "mariagram_open_dialog_key"
    const val CALL_NOTIFICATION_ID = 4001

    fun channelId(category: NotifyCategory, config: CategoryNotifyConfig): String =
        "mg_${category.channelSuffix}_${config.sound.name.lowercase()}_${config.vibration.name.lowercase()}"

    fun dialogNotificationId(dialogKey: String): Int =
        3000 + ((dialogKey.hashCode() and 0x0FFF_FFFF) % 100_000)

    fun loadPreferences(context: Context): NotificationPreferences {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PREFS, null)
        return NotificationPreferences.fromJsonString(raw)
    }

    fun savePreferences(context: Context, prefs: NotificationPreferences) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PREFS, prefs.toJsonString())
            .apply()
    }

    fun hasAskedNotificationPermission(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ASKED_PERM, false)

    fun markAskedNotificationPermission(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ASKED_PERM, true)
            .apply()
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Pure gating policy deciding whether an incoming message/reaction should alert the user.
     * Prevents notifying for outgoing, quarantined, muted, stale history, or currently open chats.
     */
    fun shouldNotifyIncomingEvent(
        isOutgoing: Boolean,
        isQuarantined: Boolean,
        isMuted: Boolean,
        isForeground: Boolean,
        activeDialogKey: String?,
        dialogKey: String,
        eventTimestampSec: Long,
        nowSec: Long,
        maxAgeSec: Long = 6L * 3600L
    ): Boolean {
        if (isOutgoing || isQuarantined || isMuted) return false
        if (isForeground && activeDialogKey == dialogKey) return false
        if (eventTimestampSec > 0L && (nowSec - eventTimestampSec) > maxAgeSec) return false
        return true
    }

    private fun resolveSoundUri(sound: SoundPreset) = when (sound) {
        SoundPreset.SILENT -> null
        SoundPreset.DEFAULT -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        SoundPreset.SOFT_PING -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        SoundPreset.URGENT_RING -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
    }

    fun ensureChannel(context: Context, category: NotifyCategory, config: CategoryNotifyConfig): String {
        val cid = channelId(category, config)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return cid
            val importance = when {
                config.sound == SoundPreset.SILENT && config.vibration == VibrationPreset.OFF -> NotificationManager.IMPORTANCE_LOW
                category == NotifyCategory.CONFERENCE_CALL -> NotificationManager.IMPORTANCE_HIGH
                else -> NotificationManager.IMPORTANCE_HIGH
            }
            val label = when (category) {
                NotifyCategory.PRIVATE_DM -> context.getString(R.string.notify_cat_dm)
                NotifyCategory.GROUP_CHAT -> context.getString(R.string.notify_cat_group)
                NotifyCategory.NEW_TAG -> context.getString(R.string.notify_cat_tag)
                NotifyCategory.CONFERENCE_CALL -> context.getString(R.string.notify_cat_call)
                NotifyCategory.QUIZ_REMINDER -> context.getString(R.string.notify_cat_quiz)
            }
            val channel = NotificationChannel(cid, label, importance).apply {
                enableLights(true)
                lightColor = config.badgeColor.argb.toInt()
                setShowBadge(config.showBadgeDot)
                val pat = config.vibration.pattern
                if (pat != null) {
                    enableVibration(true)
                    vibrationPattern = pat
                } else {
                    enableVibration(false)
                }
                val uri = if (category == NotifyCategory.CONFERENCE_CALL && config.sound == SoundPreset.DEFAULT) {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                } else {
                    resolveSoundUri(config.sound)
                }
                if (uri != null) {
                    val attrs = AudioAttributes.Builder()
                        .setUsage(
                            if (category == NotifyCategory.CONFERENCE_CALL) AudioAttributes.USAGE_NOTIFICATION_RINGTONE
                            else AudioAttributes.USAGE_NOTIFICATION
                        )
                        .build()
                    setSound(uri, attrs)
                } else {
                    setSound(null, null)
                }
            }
            nm.createNotificationChannel(channel)
        }
        return cid
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(notificationId)
        }
    }

    /** Posts a real local notification respecting mute rules, sound, vibration, and badge color. */
    fun postNotification(
        context: Context,
        category: NotifyCategory,
        title: String,
        body: String,
        notificationId: Int = category.ordinal + 2001,
        ignoreMuteForTest: Boolean = false,
        dialogKey: String? = null,
        isOngoingCall: Boolean = false
    ): Boolean {
        val prefs = loadPreferences(context)
        val cfg = prefs.forCategory(category)
        if (!ignoreMuteForTest && (!prefs.masterEnabled || cfg.isMutedNow())) return false
        if (!hasNotificationPermission(context)) return false

        val cid = ensureChannel(context, category, cfg)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!dialogKey.isNullOrBlank()) {
                putExtra(EXTRA_DIALOG_KEY, dialogKey)
            }
        }
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(context, notificationId, openIntent, piFlags)

        val builder = NotificationCompat.Builder(context, cid)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(cfg.badgeColor.argb.toInt())
            .setAutoCancel(!isOngoingCall)
            .setOngoing(isOngoingCall)
            .setContentIntent(pendingIntent)
            .setCategory(
                when (category) {
                    NotifyCategory.CONFERENCE_CALL -> NotificationCompat.CATEGORY_CALL
                    NotifyCategory.PRIVATE_DM, NotifyCategory.GROUP_CHAT -> NotificationCompat.CATEGORY_MESSAGE
                    else -> NotificationCompat.CATEGORY_SOCIAL
                }
            )
            .setPriority(
                if (category == NotifyCategory.CONFERENCE_CALL) NotificationCompat.PRIORITY_MAX
                else NotificationCompat.PRIORITY_HIGH
            )

        cfg.vibration.pattern?.let { builder.setVibrate(it) }
        val soundUri = if (category == NotifyCategory.CONFERENCE_CALL && cfg.sound == SoundPreset.DEFAULT) {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        } else {
            resolveSoundUri(cfg.sound)
        }
        soundUri?.let { builder.setSound(it) } ?: builder.setSilent(true)

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        }.getOrDefault(false)
    }
}
