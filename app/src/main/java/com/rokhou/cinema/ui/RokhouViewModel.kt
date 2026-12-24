package com.rokhou.cinema.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.data.RokhouStore
import com.rokhou.cinema.data.Strings
import com.rokhou.cinema.model.AppLanguage
import com.rokhou.cinema.model.AppSettings
import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.model.Episode
import com.rokhou.cinema.model.Film
import com.rokhou.cinema.model.MediaKind
import com.rokhou.cinema.model.PlaybackRequest
import com.rokhou.cinema.model.SeriesItem
import com.rokhou.cinema.model.Subscription
import com.rokhou.cinema.model.SubscriptionStatus
import com.rokhou.cinema.model.SubscriptionType
import com.rokhou.cinema.model.WatchProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class RokhouUiState(
    val settings: AppSettings = AppSettings(),
    val subscriptions: List<Subscription> = emptyList(),
    val favorites: Set<String> = emptySet(),
    val history: List<WatchProgress> = emptyList(),
    val parentalUnlocked: Boolean = false,
    val activePlayback: PlaybackRequest? = null,
    val snackMessage: String? = null,
    val pairingCode: String = "",
) {
    val lang: AppLanguage get() = settings.language
    val activeSubscription: Subscription? get() = subscriptions.firstOrNull { it.isActive } ?: subscriptions.firstOrNull()
    fun t(key: String): String = Strings.t(lang, key)
}

class RokhouViewModel(application: Application) : AndroidViewModel(application) {
    private val store = RokhouStore(application.applicationContext)

    private val parentalUnlocked = MutableStateFlow(false)
    private val activePlayback = MutableStateFlow<PlaybackRequest?>(null)
    private val snackMessage = MutableStateFlow<String?>(null)
    private val pairingCode = MutableStateFlow(generatePairingCode())

    val uiState: StateFlow<RokhouUiState> = combine(
        store.settingsFlow,
        store.subscriptionsFlow,
        store.favoritesFlow,
        store.historyFlow,
        combine(parentalUnlocked, activePlayback, snackMessage, pairingCode) { unlocked, playback, snack, code ->
            Quad(unlocked, playback, snack, code)
        },
    ) { settings, subs, favs, hist, extra ->
        RokhouUiState(
            settings = settings,
            subscriptions = subs,
            favorites = favs,
            history = hist.sortedByDescending { it.updatedAt },
            parentalUnlocked = extra.first,
            activePlayback = extra.second,
            snackMessage = extra.third,
            pairingCode = extra.fourth,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RokhouUiState(pairingCode = pairingCode.value),
    )

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    fun setLanguage(lang: AppLanguage) {
        updateSettings { it.copy(languageCode = lang.code) }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            val next = transform(uiState.value.settings)
            store.saveSettings(next)
            if (!next.parentalLocked) {
                parentalUnlocked.value = true
            }
        }
    }

    fun unlockParental(pin: String): Boolean {
        val matches = pin == uiState.value.settings.parentalPin
        if (matches) parentalUnlocked.value = true
        return matches
    }

    fun lockParental() {
        parentalUnlocked.value = false
    }

    fun toggleFavorite(channelId: String) {
        viewModelScope.launch {
            val current = uiState.value.favorites
            val next = if (current.contains(channelId)) current - channelId else current + channelId
            store.saveFavorites(next)
        }
    }

    fun playFilm(film: Film) {
        val lang = uiState.value.lang
        val subUrl = uiState.value.activeSubscription?.resolvedStreamUrl()
        val req = PlaybackRequest(
            id = film.id,
            kind = MediaKind.FILM,
            title = film.title.get(lang),
            subtitle = "${film.year} • ${film.duration} ${Strings.t(lang, "common.min")} • ★ ${film.rating}",
            hue = film.hue,
            quality = uiState.value.settings.quality.uppercase().takeIf { it != "AUTO" } ?: "FHD",
            durationMinutes = film.duration,
            isLive = false,
            posterUrl = film.backdrop,
            streamUrl = subUrl,
        )
        activePlayback.value = req
        saveProgress(req, 0.12f)
    }

    fun playEpisode(series: SeriesItem, seasonNumber: Int, episode: Episode) {
        val lang = uiState.value.lang
        val subUrl = uiState.value.activeSubscription?.resolvedStreamUrl()
        val req = PlaybackRequest(
            id = "${series.id}_${episode.id}",
            kind = MediaKind.SERIES,
            title = series.title.get(lang),
            subtitle = "S$seasonNumber • E${episode.number} — ${episode.title.get(lang)}",
            hue = series.hue,
            quality = uiState.value.settings.quality.uppercase().takeIf { it != "AUTO" } ?: "FHD",
            durationMinutes = episode.duration,
            isLive = false,
            posterUrl = series.backdrop,
            streamUrl = subUrl,
        )
        activePlayback.value = req
        saveProgress(req, 0.18f)
    }

    fun playChannel(channel: Channel) {
        val subUrl = uiState.value.activeSubscription?.resolvedStreamUrl()
        val country = CatalogData.countries.find { it.code == channel.countryCode }
        val req = PlaybackRequest(
            id = channel.id,
            kind = MediaKind.CHANNEL,
            title = channel.name,
            subtitle = "${country?.flag.orEmpty()} CH ${channel.number} • ${channel.quality}",
            hue = channel.hue,
            quality = channel.quality,
            durationMinutes = 60,
            isLive = true,
            streamUrl = subUrl,
        )
        activePlayback.value = req
    }

    fun resumeProgress(progress: WatchProgress) {
        val req = PlaybackRequest(
            id = progress.itemId,
            kind = progress.kind,
            title = progress.title,
            subtitle = progress.subtitle,
            hue = progress.hue,
            quality = "FHD",
            durationMinutes = progress.durationMinutes,
            isLive = false,
            posterUrl = progress.posterUrl,
            streamUrl = uiState.value.activeSubscription?.resolvedStreamUrl(),
        )
        activePlayback.value = req
    }

    fun saveProgress(req: PlaybackRequest, progress: Float) {
        if (req.isLive) return
        viewModelScope.launch {
            val existing = uiState.value.history.filterNot { it.itemId == req.id }
            val updated = listOf(
                WatchProgress(
                    itemId = req.id,
                    kind = req.kind,
                    title = req.title,
                    subtitle = req.subtitle,
                    progressPercent = progress.coerceIn(0.05f, 1f),
                    durationMinutes = req.durationMinutes,
                    hue = req.hue,
                    posterUrl = req.posterUrl,
                    updatedAt = System.currentTimeMillis(),
                )
            ) + existing.take(15)
            store.saveHistory(updated)
        }
    }

    fun closePlayer() {
        activePlayback.value = null
    }

    fun upsertSubscription(
        id: String?,
        name: String,
        type: SubscriptionType,
        serverUrl: String,
        username: String,
        password: String,
        m3uUrl: String,
        macAddress: String,
        expiresAt: String,
        activateImmediately: Boolean = false,
    ) {
        viewModelScope.launch {
            val current = uiState.value.subscriptions
            val shouldActivate = activateImmediately || current.isEmpty()
            val newId = id ?: UUID.randomUUID().toString()
            val updatedSub = Subscription(
                id = newId,
                name = name.trim(),
                type = type,
                serverUrl = serverUrl.trim(),
                username = username.trim(),
                password = password.trim(),
                m3uUrl = m3uUrl.trim(),
                macAddress = macAddress.trim(),
                expiresAt = expiresAt.trim(),
                channelCount = if (id == null) CatalogData.channels.size else current.find { it.id == id }?.channelCount ?: CatalogData.channels.size,
                isActive = shouldActivate || (current.find { it.id == id }?.isActive == true),
                status = SubscriptionStatus.ACTIVE,
            )
            val nextList = if (id == null) {
                current.map { if (shouldActivate) it.copy(isActive = false) else it } + updatedSub
            } else {
                current.map { if (it.id == id) updatedSub else if (shouldActivate) it.copy(isActive = false) else it }
            }
            store.saveSubscriptions(nextList)
        }
    }

    fun activateSubscription(id: String) {
        viewModelScope.launch {
            val next = uiState.value.subscriptions.map { it.copy(isActive = it.id == id) }
            store.saveSubscriptions(next)
        }
    }

    fun deleteSubscription(id: String) {
        viewModelScope.launch {
            val remaining = uiState.value.subscriptions.filterNot { it.id == id }
            val next = if (remaining.isNotEmpty() && remaining.none { it.isActive }) {
                remaining.mapIndexed { idx, s -> s.copy(isActive = idx == 0) }
            } else remaining
            store.saveSubscriptions(next)
        }
    }

    fun regeneratePairingCode() {
        pairingCode.value = generatePairingCode()
    }

    fun showSnack(message: String) {
        snackMessage.value = message
    }

    fun clearSnack() {
        snackMessage.value = null
    }

    private fun generatePairingCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString {
            repeat(6) { append(chars.random()) }
        }
    }
}
