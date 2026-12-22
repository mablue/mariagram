package com.example.web

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** Supported client platforms reachable via Mariagram's open Nostr + WebRTC + Web/PWA stack. */
enum class SupportedPlatform(val label: String, val badge: String) {
    WEB_PWA("Web / PWA", "HTML5"),
    IOS("iOS", "Safari"),
    WINDOWS("Windows", "Desktop"),
    MACOS("macOS", "Desktop"),
    LINUX("Linux", "Desktop"),
    ANDROID("Android", "Native")
}

/**
 * Generates universal, interoperable links for connecting Windows, macOS, Linux, iOS, and Web
 * devices to a Mariagram identity, embedded Web/Relay server, or live conference room.
 */
object CrossPlatformLinks {

    fun wsToHttpBaseUrl(wsUrl: String): String {
        val clean = wsUrl.trim().trimEnd('/')
        return when {
            clean.startsWith("wss://", ignoreCase = true) -> "https://" + clean.substring(6)
            clean.startsWith("ws://", ignoreCase = true) -> "http://" + clean.substring(5)
            clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true) -> clean
            else -> "http://$clean"
        }
    }

    fun buildWebAppUrl(wsUrls: List<String>, preferredPort: Int = 18080): String {
        val firstWs = wsUrls.firstOrNull { it.isNotBlank() } ?: return "http://127.0.0.1:$preferredPort/"
        return wsToHttpBaseUrl(firstWs).trimEnd('/') + "/"
    }

    fun buildWebConferenceUrl(
        wsUrls: List<String>,
        roomId: String,
        roomTitle: String,
        preferredPort: Int = 18080
    ): String {
        val base = buildWebAppUrl(wsUrls, preferredPort).trimEnd('/')
        val encRoom = URLEncoder.encode(roomId.ifBlank { "main" }, StandardCharsets.UTF_8.name())
        val encTitle = URLEncoder.encode(roomTitle.ifBlank { "Mariagram Conference" }, StandardCharsets.UTF_8.name())
        return "$base/conf?room=$encRoom&title=$encTitle"
    }

    fun buildNostrDeepLink(npub: String?): String {
        val clean = npub?.trim().orEmpty()
        return if (clean.isNotEmpty()) "nostr:$clean" else ""
    }

    fun buildUniversalWebProfileUrl(npub: String?): String {
        val clean = npub?.trim().orEmpty()
        return if (clean.isNotEmpty()) "https://njump.me/$clean" else ""
    }

    fun buildShareInviteText(
        displayName: String,
        npub: String?,
        webUrl: String?,
        confUrl: String? = null
    ): String = buildString {
        append(displayName.ifBlank { "Mariagram" })
        if (!webUrl.isNullOrBlank()) {
            append("\nWeb / iOS / Windows / macOS / Linux: ")
            append(webUrl)
        }
        if (!confUrl.isNullOrBlank()) {
            append("\nConference: ")
            append(confUrl)
        }
        if (!npub.isNullOrBlank()) {
            append("\nNostr: ")
            append(buildNostrDeepLink(npub))
            append("\nBrowser profile: ")
            append(buildUniversalWebProfileUrl(npub))
        }
    }.trim()
}
