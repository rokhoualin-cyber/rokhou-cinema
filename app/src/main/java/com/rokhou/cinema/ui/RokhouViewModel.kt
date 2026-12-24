package com.rokhou.cinema.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.data.IptvClient
import com.rokhou.cinema.data.PlaylistCache
import com.rokhou.cinema.data.RokhouStore
import com.rokhou.cinema.data.Strings
import com.rokhou.cinema.model.AppLanguage
import com.rokhou.cinema.model.AppSettings
import com.rokhou.cinema.model.BackgroundSection
import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.model.Episode
import com.rokhou.cinema.model.Film
import com.rokhou.cinema.model.ImportedPlaylist
import com.rokhou.cinema.model.MediaKind
import com.rokhou.cinema.model.PlaybackRequest
import com.rokhou.cinema.model.Season
import com.rokhou.cinema.model.SeriesItem
import com.rokhou.cinema.model.Subscription
import com.rokhou.cinema.model.SubscriptionStatus
import com.rokhou.cinema.model.SubscriptionType
import com.rokhou.cinema.model.UserProfile
import com.rokhou.cinema.model.WatchProgress
import com.rokhou.cinema.model.isValidHttpUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class RokhouUiState(
    val settings: AppSettings = AppSettings(),
    val subscriptions: List<Subscription> = emptyList(),
    val favorites: Set<String> = emptySet(),
    val history: List<WatchProgress> = emptyList(),
    val profiles: List<UserProfile> = RokhouStore.defaultProfiles,
    val recentChannelIds: List<String> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val importedPlaylist: ImportedPlaylist? = null,
    val syncingSubscriptionId: String? = null,
    val parentalUnlocked: Boolean = false,
    val activePlayback: PlaybackRequest? = null,
    val snackMessage: String? = null,
    val pairingCode: String = "",
    val loadingSeriesId: String? = null,
    val loadedSeriesSeasons: Map<String, List<Season>> = emptyMap(),
) {
    val lang: AppLanguage get() = settings.language
    val activeSubscription: Subscription?
        get() = subscriptions.firstOrNull { it.isActive } ?: subscriptions.firstOrNull()
    val activeProfile: UserProfile
        get() = profiles.firstOrNull { it.id == settings.activeProfileId } ?: profiles.first()

    val isUsingImportedCatalog: Boolean
        get() = importedPlaylist != null && (
            importedPlaylist.channels.isNotEmpty() ||
                importedPlaylist.movies.isNotEmpty() ||
                importedPlaylist.series.isNotEmpty()
            )

    val displayChannels: List<Channel>
        get() = importedPlaylist?.channels?.takeIf { it.isNotEmpty() } ?: CatalogData.channels

    val displayFilms: List<Film>
        get() = importedPlaylist?.movies?.takeIf { it.isNotEmpty() } ?: CatalogData.films

    val displaySeries: List<SeriesItem>
        get() = importedPlaylist?.series?.takeIf { it.isNotEmpty() } ?: CatalogData.series

    val recentChannels: List<Channel>
        get() = recentChannelIds.mapNotNull { id -> displayChannels.firstOrNull { it.id == id } }

    fun t(key: String): String = Strings.t(lang, key)
}

class RokhouViewModel(application: Application) : AndroidViewModel(application) {
    private val store = RokhouStore(application.applicationContext)
    private val cache = PlaylistCache(application.applicationContext)
    private val iptvClient = IptvClient()

    private val parentalUnlocked = MutableStateFlow(false)
    private val activePlayback = MutableStateFlow<PlaybackRequest?>(null)
    private val snackMessage = MutableStateFlow<String?>(null)
    private val pairingCode = MutableStateFlow(generatePairingCode())
    private val importedPlaylist = MutableStateFlow<ImportedPlaylist?>(null)
    private val syncingSubscriptionId = MutableStateFlow<String?>(null)
    private val loadingSeriesId = MutableStateFlow<String?>(null)
    private val loadedSeriesSeasons = MutableStateFlow<Map<String, List<Season>>>(emptyMap())

    private var activeSyncJob: Job? = null
    private var activeEpisodeJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val subs = store.subscriptionsFlow.first()
            val active = subs.firstOrNull { it.isActive } ?: subs.firstOrNull()
            if (active != null) {
                importedPlaylist.value = cache.load(active.id)
            }
        }
    }

    private data class ExtraUi(
        val unlocked: Boolean,
        val playback: PlaybackRequest?,
        val snack: String?,
        val code: String,
    )

    private data class CatalogUi(
        val playlist: ImportedPlaylist?,
        val syncingId: String?,
        val loadingSeries: String?,
        val seasonsMap: Map<String, List<Season>>,
    )

    private data class PersonalUi(
        val profiles: List<UserProfile>,
        val recentChannels: List<String>,
        val recentSearches: List<String>,
    )

    val uiState: StateFlow<RokhouUiState> = combine(
        combine(
            store.settingsFlow,
            store.subscriptionsFlow,
            store.favoritesFlow,
            store.historyFlow,
        ) { s, subs, favs, hist -> listOf(s, subs, favs, hist) },
        combine(store.profilesFlow, store.recentChannelsFlow, store.recentSearchesFlow, ::PersonalUi),
        combine(
            combine(parentalUnlocked, activePlayback, snackMessage, pairingCode, ::ExtraUi),
            combine(importedPlaylist, syncingSubscriptionId, loadingSeriesId, loadedSeriesSeasons, ::CatalogUi),
        ) { extra, cat -> extra to cat },
    ) { core, personal, (extra, cat) ->
        @Suppress("UNCHECKED_CAST")
        RokhouUiState(
            settings = core[0] as AppSettings,
            subscriptions = core[1] as List<Subscription>,
            favorites = core[2] as Set<String>,
            history = (core[3] as List<WatchProgress>).sortedByDescending { it.updatedAt },
            profiles = personal.profiles,
            recentChannelIds = personal.recentChannels,
            recentSearches = personal.recentSearches,
            importedPlaylist = cat.playlist,
            syncingSubscriptionId = cat.syncingId,
            parentalUnlocked = extra.unlocked,
            activePlayback = extra.playback,
            snackMessage = extra.snack,
            pairingCode = extra.code,
            loadingSeriesId = cat.loadingSeries,
            loadedSeriesSeasons = cat.seasonsMap,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RokhouUiState(pairingCode = pairingCode.value),
    )

    fun setLanguage(lang: AppLanguage) {
        updateSettings { it.copy(languageCode = lang.code) }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            val current = uiState.value.settings
            val next = transform(current)
            store.saveSettings(next)
            if (!current.parentalLocked && next.parentalLocked) {
                parentalUnlocked.value = false
            } else if (!next.parentalLocked) {
                parentalUnlocked.value = true
            }
        }
    }

    fun selectBackground(section: BackgroundSection, presetId: String?) {
        updateSettings { current ->
            val updatedMap = if (presetId.isNullOrBlank()) {
                current.selectedBackgrounds - section.name
            } else {
                current.selectedBackgrounds + (section.name to presetId)
            }
            current.copy(selectedBackgrounds = updatedMap)
        }
    }

    fun addProfile(name: String, avatarHue: Float, isKids: Boolean) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val profile = UserProfile(
                id = UUID.randomUUID().toString(),
                name = clean.take(24),
                avatarHue = avatarHue,
                isKids = isKids,
            )
            store.saveProfiles(uiState.value.profiles + profile)
            switchProfile(profile)
        }
    }

    fun switchProfile(profile: UserProfile) {
        viewModelScope.launch {
            updateSettings { current ->
                current.copy(
                    activeProfileId = profile.id,
                    parentalLocked = if (profile.isKids) true else current.parentalLocked,
                )
            }
            if (profile.isKids) {
                parentalUnlocked.value = false
            }
            snackMessage.value = "${uiState.value.t("profiles.switched")} ${profile.name}"
        }
    }

    fun deleteProfile(id: String) {
        viewModelScope.launch {
            val current = uiState.value.profiles
            if (current.size <= 1) return@launch
            val remaining = current.filterNot { it.id == id }
            store.saveProfiles(remaining)
            if (uiState.value.settings.activeProfileId == id) {
                switchProfile(remaining.first())
            }
        }
    }

    fun recordSearch(rawQuery: String) {
        val q = rawQuery.trim()
        if (q.length < 2) return
        viewModelScope.launch {
            val updated = listOf(q) + uiState.value.recentSearches.filterNot { it.equals(q, true) }
            store.saveRecentSearches(updated.take(10))
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            store.saveRecentSearches(emptyList())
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

    fun toggleFavorite(itemId: String) {
        viewModelScope.launch {
            val current = uiState.value.favorites
            val next = if (current.contains(itemId)) current - itemId else current + itemId
            store.saveFavorites(next)
        }
    }

    fun playFilm(film: Film) {
        val lang = uiState.value.lang
        val req = PlaybackRequest(
            id = film.id,
            kind = MediaKind.FILM,
            title = film.title.get(lang),
            subtitle = "${film.year} • ${film.duration} ${Strings.t(lang, "common.min")} • ★ ${"%.1f".format(film.rating)}",
            hue = film.hue,
            quality = uiState.value.settings.quality.uppercase().takeIf { it != "AUTO" } ?: "FHD",
            durationMinutes = film.duration,
            isLive = false,
            posterUrl = film.backdrop.ifBlank { film.poster },
            streamUrl = film.streamUrl?.takeIf { isValidHttpUrl(it) },
        )
        activePlayback.value = req
        saveProgress(req, 0.08f)
    }

    fun loadSeriesEpisodesIfNeeded(series: SeriesItem) {
        if (series.seasons.isNotEmpty()) return
        if (series.remoteSeriesId.isNullOrBlank()) return
        if (loadedSeriesSeasons.value.containsKey(series.id)) return
        val sub = uiState.value.activeSubscription ?: return
        if (sub.type != SubscriptionType.XTREAM) return

        activeEpisodeJob?.cancel()
        activeEpisodeJob = viewModelScope.launch {
            loadingSeriesId.value = series.id
            val result = iptvClient.fetchXtreamSeriesEpisodes(sub, series)
            result.onSuccess { seasons ->
                loadedSeriesSeasons.value = loadedSeriesSeasons.value + (series.id to seasons)
            }
            if (loadingSeriesId.value == series.id) {
                loadingSeriesId.value = null
            }
        }
    }

    fun playEpisode(series: SeriesItem, seasonNumber: Int, episode: Episode) {
        val lang = uiState.value.lang
        val req = PlaybackRequest(
            id = "${series.id}_${episode.id}",
            kind = MediaKind.SERIES,
            title = series.title.get(lang),
            subtitle = "S$seasonNumber • E${episode.number} — ${episode.title.get(lang)}",
            hue = series.hue,
            quality = uiState.value.settings.quality.uppercase().takeIf { it != "AUTO" } ?: "FHD",
            durationMinutes = episode.duration,
            isLive = false,
            posterUrl = series.backdrop.ifBlank { series.poster },
            streamUrl = episode.streamUrl?.takeIf { isValidHttpUrl(it) },
        )
        activePlayback.value = req
        saveProgress(req, 0.12f)
    }

    fun playChannel(channel: Channel, contextList: List<Channel> = uiState.value.displayChannels) {
        val safeList = contextList.ifEmpty { listOf(channel) }
        val idx = safeList.indexOfFirst { it.id == channel.id }.coerceAtLeast(0)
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
            posterUrl = channel.logoUrl.orEmpty(),
            streamUrl = channel.streamUrl?.takeIf { isValidHttpUrl(it) },
            channelList = safeList,
            currentChannelIndex = idx,
        )
        activePlayback.value = req
        viewModelScope.launch {
            val updated = listOf(channel.id) + uiState.value.recentChannelIds.filterNot { it == channel.id }
            store.saveRecentChannels(updated.take(20))
        }
    }

    fun zapChannel(offset: Int) {
        val current = activePlayback.value ?: return
        if (!current.isLive || current.channelList.isEmpty()) return
        val size = current.channelList.size
        val nextIdx = ((current.currentChannelIndex + offset) % size + size) % size
        val nextChannel = current.channelList[nextIdx]
        playChannel(nextChannel, current.channelList)
    }

    fun resumeProgress(progress: WatchProgress) {
        val req = PlaybackRequest(
            id = progress.itemId,
            kind = progress.kind,
            title = progress.title,
            subtitle = progress.subtitle,
            hue = progress.hue,
            quality = uiState.value.settings.quality.uppercase().takeIf { it != "AUTO" } ?: "FHD",
            durationMinutes = progress.durationMinutes,
            isLive = false,
            posterUrl = progress.posterUrl,
            streamUrl = progress.streamUrl?.takeIf { isValidHttpUrl(it) },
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
                    progressPercent = progress.coerceIn(0.03f, 1f),
                    durationMinutes = req.durationMinutes,
                    hue = req.hue,
                    posterUrl = req.posterUrl,
                    streamUrl = req.streamUrl,
                    updatedAt = System.currentTimeMillis(),
                )
            ) + existing.take(19)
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
        autoSync: Boolean = true,
    ) {
        viewModelScope.launch {
            val current = uiState.value.subscriptions
            val candidate = Subscription(
                id = id ?: UUID.randomUUID().toString(),
                name = name.trim(),
                type = type,
                serverUrl = serverUrl.trim().trimEnd('/'),
                username = username.trim(),
                password = password.trim(),
                m3uUrl = m3uUrl.trim(),
                macAddress = macAddress.trim(),
                expiresAt = expiresAt.trim(),
            )
            val dupKey = candidate.dedupKey()
            val duplicateExisting = if (id == null) current.firstOrNull { it.dedupKey() == dupKey } else null
            val targetId = duplicateExisting?.id ?: id ?: candidate.id
            val existingRecord = current.find { it.id == targetId }
            val shouldActivate = activateImmediately || current.isEmpty() || existingRecord?.isActive == true

            val merged = candidate.copy(
                id = targetId,
                channelCount = existingRecord?.channelCount ?: 0,
                movieCount = existingRecord?.movieCount ?: 0,
                seriesCount = existingRecord?.seriesCount ?: 0,
                isActive = shouldActivate,
                status = SubscriptionStatus.ACTIVE,
                lastSyncedAt = existingRecord?.lastSyncedAt ?: 0L,
                lastError = "",
            )

            val nextList = if (existingRecord == null) {
                current.map { if (shouldActivate) it.copy(isActive = false) else it } + merged
            } else {
                current.map {
                    when {
                        it.id == targetId -> merged
                        shouldActivate -> it.copy(isActive = false)
                        else -> it
                    }
                }
            }
            store.saveSubscriptions(nextList)
            if (duplicateExisting != null) {
                snackMessage.value = uiState.value.t("subs.duplicate")
            }
            if (autoSync) {
                syncSubscription(merged)
            }
        }
    }

    fun syncSubscription(subscription: Subscription) {
        activeSyncJob?.cancel()
        activeSyncJob = viewModelScope.launch {
            syncingSubscriptionId.value = subscription.id
            try {
                val res = iptvClient.syncSubscription(subscription)
                res.onSuccess { syncResult ->
                    cache.save(syncResult.playlist)
                    val freshList = uiState.value.subscriptions.map { sub ->
                        if (sub.id == subscription.id) {
                            sub.copy(
                                channelCount = syncResult.playlist.channels.size,
                                movieCount = syncResult.playlist.movies.size,
                                seriesCount = syncResult.playlist.series.size,
                                expiresAt = syncResult.expiresAt.ifBlank { sub.expiresAt },
                                status = SubscriptionStatus.ACTIVE,
                                lastSyncedAt = syncResult.playlist.syncedAt,
                                lastError = "",
                            )
                        } else sub
                    }
                    store.saveSubscriptions(freshList)
                    if (uiState.value.activeSubscription?.id == subscription.id) {
                        importedPlaylist.value = syncResult.playlist
                        loadedSeriesSeasons.value = emptyMap()
                    }
                    snackMessage.value = "${uiState.value.t("subs.syncSuccess")} • ${syncResult.statusNote}"
                }.onFailure { err ->
                    val msg = err.message?.take(120) ?: "Unknown network error"
                    val freshList = uiState.value.subscriptions.map { sub ->
                        if (sub.id == subscription.id) {
                            sub.copy(status = SubscriptionStatus.ERROR, lastError = msg)
                        } else sub
                    }
                    store.saveSubscriptions(freshList)
                    snackMessage.value = "${uiState.value.t("subs.syncFailed")}: $msg"
                }
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                if (syncingSubscriptionId.value == subscription.id) {
                    syncingSubscriptionId.value = null
                }
            }
        }
    }

    fun activateSubscription(id: String) {
        viewModelScope.launch {
            val next = uiState.value.subscriptions.map { it.copy(isActive = it.id == id) }
            store.saveSubscriptions(next)
            val cached = cache.load(id)
            importedPlaylist.value = cached
            loadedSeriesSeasons.value = emptyMap()
            val target = next.firstOrNull { it.id == id }
            if (target != null && cached == null) {
                syncSubscription(target)
            }
        }
    }

    fun deleteSubscription(id: String) {
        viewModelScope.launch {
            if (syncingSubscriptionId.value == id) {
                activeSyncJob?.cancel()
                syncingSubscriptionId.value = null
            }
            cache.delete(id)
            val remaining = uiState.value.subscriptions.filterNot { it.id == id }
            val next = if (remaining.isNotEmpty() && remaining.none { it.isActive }) {
                remaining.mapIndexed { idx, s -> s.copy(isActive = idx == 0) }
            } else remaining
            store.saveSubscriptions(next)
            val newActive = next.firstOrNull { it.isActive } ?: next.firstOrNull()
            importedPlaylist.value = newActive?.let { cache.load(it.id) }
            loadedSeriesSeasons.value = emptyMap()
        }
    }

    fun applyIncomingPairingCode(raw: String) {
        val cleaned = raw.trim().substringAfterLast('/').uppercase().filter { it.isLetterOrDigit() }.take(8)
        if (cleaned.isNotEmpty()) {
            pairingCode.value = cleaned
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

    override fun onCleared() {
        super.onCleared()
        activeSyncJob?.cancel()
        activeEpisodeJob?.cancel()
    }

    private fun generatePairingCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString { repeat(6) { append(chars.random()) } }
    }
}
