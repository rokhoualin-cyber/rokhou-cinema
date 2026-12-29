package com.rokhou.cinema.data

import com.rokhou.cinema.model.SubscriptionType
import com.rokhou.cinema.model.normalizeXtreamServerUrl

/** Subscription fields filled automatically from any pasted link, QR payload or provider message. */
data class AutoFilledSubscriptionInput(
    val name: String = "",
    val type: SubscriptionType,
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val m3uUrl: String = "",
    val macAddress: String = "",
)

/**
 * Detects the subscription from any text (Xtream get.php/player_api.php/panel_api.php/live URLs,
 * xtream://, M3U/M3U8, Stalker portal + MAC, JSON/deep-link QR payloads, provider messages).
 * Returns null when the text is not a complete, importable subscription.
 */
fun parseSubscriptionText(raw: String): AutoFilledSubscriptionInput? {
    val parsed = UniversalSubscriptionParser.parse(raw) ?: return null
    return when (parsed.type) {
        "xtream" -> {
            if (parsed.server.isBlank() || parsed.username.isBlank() || parsed.password.isBlank()) null
            else AutoFilledSubscriptionInput(
                name = parsed.name,
                type = SubscriptionType.XTREAM,
                serverUrl = normalizeXtreamServerUrl(parsed.server),
                username = parsed.username,
                password = parsed.password,
            )
        }
        "m3u", "m3u8" -> {
            val url = parsed.playlistUrl.ifBlank { parsed.server }
            if (url.isBlank()) null
            else AutoFilledSubscriptionInput(
                name = parsed.name,
                type = if (parsed.type == "m3u8") SubscriptionType.M3U8 else SubscriptionType.M3U,
                m3uUrl = url,
            )
        }
        "stalker" -> {
            if (parsed.server.isBlank() || parsed.mac.isBlank()) null
            else AutoFilledSubscriptionInput(
                name = parsed.name,
                type = SubscriptionType.STALKER,
                serverUrl = UniversalSubscriptionParser.stalkerPortalBase(parsed.server),
                macAddress = parsed.mac,
            )
        }
        else -> null
    }
}

/**
 * Normalizes manual-form values (typed or pasted) when they form a recognizable subscription.
 * Keeps the user's explicit values when parsing is incomplete, so legacy behaviour is preserved.
 */
fun normalizeSubscriptionDraft(
    type: SubscriptionType,
    serverUrl: String,
    username: String,
    password: String,
    m3uUrl: String,
    macAddress: String,
): AutoFilledSubscriptionInput? {
    val primary = serverUrl.trim().ifBlank { m3uUrl.trim() }
    if (primary.isBlank()) return null
    val combined = buildString {
        append(primary)
        if (username.isNotBlank()) append("\nUsername: ").append(username.trim())
        if (password.isNotBlank()) append("\nPassword: ").append(password.trim())
        if (macAddress.isNotBlank()) append("\nMAC: ").append(macAddress.trim())
    }
    val parsed = parseSubscriptionText(combined) ?: return null
    return when {
        parsed.type == SubscriptionType.XTREAM && parsed.username.isNotBlank() && parsed.password.isNotBlank() -> parsed
        parsed.type == SubscriptionType.STALKER && parsed.macAddress.isNotBlank() -> parsed
        (parsed.type == SubscriptionType.M3U || parsed.type == SubscriptionType.M3U8) && parsed.m3uUrl.isNotBlank() -> parsed
        else -> null
    }
}
