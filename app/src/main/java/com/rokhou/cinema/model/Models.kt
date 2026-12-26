package com.rokhou.cinema.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppLanguage(val code: String, val label: String, val isRtl: Boolean) {
    AR("ar", "العربية", true),
    FR("fr", "Français", false),
    EN("en", "English", false);

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.find { it.code == code } ?: AR
    }
}

@Serializable
data class LocalizedText(
    val ar: String,
    val fr: String,
    val en: String,
) {
    fun get(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> ar
        AppLanguage.FR -> fr
        AppLanguage.EN -> en
    }

    companion object {
        fun uniform(text: String) = LocalizedText(text, text, text)
    }
}

@Serializable
enum class SubscriptionType(val id: String, val label: String) {
    XTREAM("xtream", "Xtream Codes"),
    M3U("m3u", "M3U"),
    M3U8("m3u8", "M3U8"),
    STALKER("stalker", "Stalker Portal"),
}

@Serializable
enum class SubscriptionStatus(val id: String) {
    ACTIVE("active"),
    EXPIRED("expired"),
    ERROR("error"),
}

@Serializable
data class Subscription(
    val id: String,
    val name: String,
    val type: SubscriptionType,
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val m3uUrl: String = "",
    val macAddress: String = "",
    val expiresAt: String = "",
    val channelCount: Int = 0,
    val movieCount: Int = 0,
    val seriesCount: Int = 0,
    val isActive: Boolean = false,
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val lastSyncedAt: Long = 0L,
    val lastError: String = "",
    val maxConnections: Int = 0,
    val activeConnections: Int = 0,
    val isTrial: Boolean = false,
    val allowedOutputFormats: List<String> = emptyList(),
    val isBuiltIn: Boolean = false,
) {
    fun normalizedBaseUrl(): String =
        if (type == SubscriptionType.XTREAM) normalizeXtreamServerUrl(serverUrl)
        else serverUrl.trim().trimEnd('/')

    fun normalizedM3uUrl(): String = m3uUrl.trim()

    fun dedupKey(): String {
        return when (type) {
            SubscriptionType.XTREAM -> "xtream|${normalizedBaseUrl().lowercase()}|${username.trim().lowercase()}"
            SubscriptionType.M3U -> "m3u|${normalizedM3uUrl().lowercase()}"
            SubscriptionType.M3U8 -> "m3u8|${normalizedM3uUrl().lowercase()}"
            SubscriptionType.STALKER -> "stalker|${normalizedBaseUrl().lowercase()}|${macAddress.trim().uppercase()}"
        }
    }

    fun resolvedStreamUrl(): String? {
        return when (type) {
            SubscriptionType.M3U, SubscriptionType.M3U8 ->
                normalizedM3uUrl().takeIf { isValidHttpUrl(it) }
            SubscriptionType.XTREAM -> null // Individual channels/movies/episodes carry exact stream URLs
            SubscriptionType.STALKER ->
                normalizedBaseUrl().takeIf { isValidHttpUrl(it) }
        }
    }
}

fun isValidHttpUrl(raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return false
    val lower = trimmed.lowercase()
    return (lower.startsWith("http://") || lower.startsWith("https://")) &&
        !lower.contains(' ') &&
        trimmed.length > 10
}

/**
 * Cleans user-pasted Xtream URLs by stripping query strings, fragments, trailing slashes,
 * and accidentally pasted endpoint paths such as /player_api.php, /get.php, or /xmltv.php.
 */
fun normalizeXtreamServerUrl(raw: String): String {
    var cleaned = raw.trim().substringBefore('#').substringBefore('?')
    cleaned = cleaned.trimEnd('/')
    val knownSuffixes = listOf("/player_api.php", "/panel_api.php", "/get.php", "/xmltv.php")
    for (suffix in knownSuffixes) {
        if (cleaned.endsWith(suffix, ignoreCase = true)) {
            cleaned = cleaned.dropLast(suffix.length).trimEnd('/')
        }
    }
    return cleaned
}

@Serializable
enum class MediaKind {
    FILM,
    SERIES,
    CHANNEL,
}

@Serializable
data class WatchProgress(
    val itemId: String,
    val kind: MediaKind,
    val title: String,
    val subtitle: String,
    val progressPercent: Float,
    val durationMinutes: Int,
    val hue: Float,
    val posterUrl: String = "",
    val streamUrl: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class UserProfile(
    val id: String,
    val name: String,
    val avatarHue: Float = 40f,
    val isKids: Boolean = false,
) {
    val initials: String
        get() = name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "R" }
}

@Serializable
enum class BackgroundSection(val routeKey: String) {
    HOME("home"),
    LIVE("live"),
    MOVIES("films"),
    SERIES("series"),
    SPORTS("sport"),
    MUSIC("music"),
    SETTINGS("settings");

    companion object {
        fun forRoute(route: String): BackgroundSection = when (route) {
            "live" -> LIVE
            "films" -> MOVIES
            "series" -> SERIES
            "sport" -> SPORTS
            "music" -> MUSIC
            "settings", "subscriptions", "pair", "about" -> SETTINGS
            "kids" -> HOME
            "search" -> MOVIES
            else -> HOME
        }
    }
}

@Serializable
data class AppSettings(
    val languageCode: String = AppLanguage.AR.code,
    val player: String = "exo",
    val quality: String = "auto",
    val audioLanguage: String = "ar",
    val subtitleLanguage: String = "off",
    val backgroundRotation: Boolean = true,
    val ambientMotion: Boolean = true,
    val selectedBackgrounds: Map<String, String> = emptyMap(),
    val activeProfileId: String = "default",
    val remoteSensitivity: String = "normal",
    val parentalPin: String = "1234",
    val parentalLocked: Boolean = true,
) {
    val language: AppLanguage get() = AppLanguage.fromCode(languageCode)
}

data class Country(
    val code: String,
    val name: LocalizedText,
    val flag: String,
)

data class Bouquet(
    val id: String,
    val name: LocalizedText,
    val adult: Boolean = false,
)

@Serializable
data class Channel(
    val id: String,
    val name: String,
    val countryCode: String,
    val bouquetIds: List<String>,
    val quality: String,
    val number: Int,
    val hue: Float,
    val streamUrl: String? = null,
    val logoUrl: String? = null,
    val groupTitle: String? = null,
    val nowPlaying: String? = null,
    val nextPlaying: String? = null,
    val fallbackStreamUrl: String? = null,
    val stalkerCmd: String? = null,
    val sourceSubscriptionId: String? = null,
)

@Serializable
data class Film(
    val id: String,
    val title: LocalizedText,
    val year: Int,
    val duration: Int,
    val rating: Double,
    val genreIds: List<String>,
    val synopsis: LocalizedText,
    val director: String,
    val cast: List<String>,
    val poster: String,
    val backdrop: String,
    val hue: Float,
    val localBackdropRes: Int? = null,
    val streamUrl: String? = null,
    val groupTitle: String? = null,
    val remoteVodId: String? = null,
    val stalkerCmd: String? = null,
    val sourceSubscriptionId: String? = null,
)

@Serializable
data class Episode(
    val id: String,
    val number: Int,
    val title: LocalizedText,
    val duration: Int,
    val streamUrl: String? = null,
)

@Serializable
data class Season(
    val number: Int,
    val episodes: List<Episode>,
)

@Serializable
data class SeriesItem(
    val id: String,
    val title: LocalizedText,
    val year: Int,
    val rating: Double,
    val genreIds: List<String>,
    val synopsis: LocalizedText,
    val creator: String,
    val cast: List<String>,
    val poster: String,
    val backdrop: String,
    val hue: Float,
    val seasons: List<Season>,
    val remoteSeriesId: String? = null,
    val groupTitle: String? = null,
) {
    val totalEpisodes: Int get() = seasons.sumOf { it.episodes.size }
}

@Serializable
data class ImportedPlaylist(
    val subscriptionId: String,
    val channels: List<Channel> = emptyList(),
    val movies: List<Film> = emptyList(),
    val series: List<SeriesItem> = emptyList(),
    val syncedAt: Long = System.currentTimeMillis(),
)

data class MatchItem(
    val id: String,
    val competition: LocalizedText,
    val home: String,
    val away: String,
    val kickoff: String,
    val isLive: Boolean,
    val score: String? = null,
    val channelId: String,
)

data class PlatformBrand(
    val id: String,
    val name: String,
    val hue: Float,
    val initials: String,
)

data class DeviceInfo(
    val id: String,
    val iconKey: String,
    val name: LocalizedText,
    val note: LocalizedText,
)

data class PlaybackRequest(
    val id: String,
    val kind: MediaKind,
    val title: String,
    val subtitle: String,
    val hue: Float,
    val quality: String = "FHD",
    val durationMinutes: Int = 90,
    val isLive: Boolean = false,
    val posterUrl: String = "",
    val streamUrl: String? = null,
    val fallbackStreamUrl: String? = null,
    val channelList: List<Channel> = emptyList(),
    val currentChannelIndex: Int = -1,
    val httpHeaders: Map<String, String> = emptyMap(),
)
