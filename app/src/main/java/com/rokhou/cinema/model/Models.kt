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
    val isActive: Boolean = false,
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
) {
    fun resolvedStreamUrl(): String? {
        return when (type) {
            SubscriptionType.M3U, SubscriptionType.M3U8 -> m3uUrl.trim().takeIf { it.startsWith("http") }
            SubscriptionType.XTREAM -> {
                val base = serverUrl.trim().trimEnd('/')
                if (base.startsWith("http") && username.isNotBlank() && password.isNotBlank()) {
                    "$base/live/$username/$password/1.m3u8"
                } else null
            }
            SubscriptionType.STALKER -> serverUrl.trim().takeIf { it.startsWith("http") }
        }
    }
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
    val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class AppSettings(
    val languageCode: String = AppLanguage.AR.code,
    val player: String = "exo",
    val quality: String = "auto",
    val audioLanguage: String = "ar",
    val subtitleLanguage: String = "off",
    val backgroundRotation: Boolean = true,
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

data class Channel(
    val id: String,
    val name: String,
    val countryCode: String,
    val bouquetIds: List<String>,
    val quality: String,
    val number: Int,
    val hue: Float,
)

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
)

data class Episode(
    val id: String,
    val number: Int,
    val title: LocalizedText,
    val duration: Int,
)

data class Season(
    val number: Int,
    val episodes: List<Episode>,
)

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
) {
    val totalEpisodes: Int get() = seasons.sumOf { it.episodes.size }
}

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
)
