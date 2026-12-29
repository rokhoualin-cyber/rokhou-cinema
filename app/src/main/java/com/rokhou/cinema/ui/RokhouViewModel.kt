package com.rokhou.cinema.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.data.DefaultSubscriptionConfig
import com.rokhou.cinema.data.IptvClient
import com.rokhou.cinema.data.IptvErrorKind
import com.rokhou.cinema.data.PlaylistCache
import com.rokhou.cinema.data.RokhouStore
import com.rokhou.cinema.data.SecureSubscriptionStorage
import com.rokhou.cinema.data.Strings
import com.rokhou.cinema.data.XtreamVodDetails
import com.rokhou.cinema.data.classifyIptvError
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
import com.rokhou.cinema.data.normalizeSubscriptionDraft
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
    val testingSubscriptionId: String? = null,
    val parentalUnlocked: Boolean = false,
    val activePlayback: PlaybackRequest? = null,
    val snackMessage: String? = null,
    val pairingCode: String = "",
    val loadingSeriesId: String? = null,
    val loadedSeriesSeasons: Map<String, List<Season>> = emptyMap(),
    val seriesEpisodeErrors: Map<String, String> = emptyMap(),
    val loadedFilmDetails: Map<String, XtreamVodDetails> = emptyMap(),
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
        get() = if (isUsingImportedCatalog) importedPlaylist?.channels.orEmpty() else CatalogData.channels

    val displayFilms: List<Film>
        get() = if (isUsingImportedCatalog) importedPlaylist?.movies.orEmpty() else CatalogData.films

    val displaySeries: List<SeriesItem>
        get() = if (isUsingImportedCatalog) importedPlaylist?.series.orEmpty() else CatalogData.series

    val recentChannels: List<Channel>
        get() = recentChannelIds.mapNotNull { id -> displayChannels.firstOrNull { it.id == id } }

    fun t(key: String): String = Strings.t(lang, key)
}

class RokhouViewModel(application: Application) : AndroidViewModel(application) {
    private val store = RokhouStore(application.applicationContext)
    private val vault = SecureSubscriptionStorage(application.applicationContext)
    private val cache = PlaylistCache(application.applicationContext)
    private val iptvClient = IptvClient()

    private val parentalUnlocked = MutableStateFlow(false)
    private val activePlayback = MutableStateFlow<PlaybackRequest?>(null)
    private val snackMessage = MutableStateFlow<String?>(null)
    private val pairingCode = MutableStateFlow(generatePairingCode())
    private val importedPlaylist = MutableStateFlow<ImportedPlaylist?>(null)
    private val syncingSubscriptionId = MutableStateFlow<String?>(null)
    private val testingSubscriptionId = MutableStateFlow<String?>(null)
    private val loadingSeriesId = MutableStateFlow<String?>(null)
    private val loadedSeriesSeasons = MutableStateFlow<Map<String, List<Season>>>(emptyMap())
    private val seriesEpisodeErrors = MutableStateFlow<Map<String, String>>(emptyMap())
    private val loadedFilmDetails = MutableStateFlow<Map<String, XtreamVodDetails>>(emptyMap())

    private var activeSyncJob: Job? = null
    private var activeTestJob: Job? = null
    private var activeEpisodeJob: Job? = null
    private var activeVodInfoJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            // 1. Load encrypted subscription vault; migrate legacy plaintext DataStore if present
            var subs = vault.load()
            if (subs.isEmpty()) {
                val legacy = store.subscriptionsFlow.first()
                if (legacy.isNotEmpty()) {
                    vault.save(legacy)
                    store.clearLegacySubscriptions()
                    subs = legacy
                }
            }

            // 2. One-time default migration to SilverVPN Stalker Portal (v1.2.3, version 2)
            //    Preserves any previous Xtream/M3U subscription as an optional inactive entry.
            val currentVersion = store.defaultSubVersionFlow.first()
            if (currentVersion < DefaultSubscriptionConfig.CURRENT_DEFAULT_VERSION) {
                val silver = DefaultSubscriptionConfig.createDefaultSubscription()
                val preserved = subs
                    .filterNot { it.id == silver.id }
                    .map { existing ->
                        if (existing.id == DefaultSubscriptionConfig.LEGACY_XTREAM_DEFAULT_ID) {
                            existing.copy(isActive = false, isBuiltIn = false)
                        } else {
                            existing.copy(isActive = false)
                        }
                    }
                val migrated = listOf(silver) + preserved
                vault.save(migrated)
                store.setDefaultSubVersion(DefaultSubscriptionConfig.CURRENT_DEFAULT_VERSION)
                subs = migrated
            }

            val active = subs.firstOrNull { it.isActive } ?: subs.firstOrNull()
            if (active != null) {
                val cached = cache.load(active.id)
                if (cached != null) {
                    importedPlaylist.value = cached
                }
                val staleMs = 6L * 60L * 60L * 1000L
                val isStale = cached == null || (System.currentTimeMillis() - cached.syncedAt) > staleMs
                if (isStale) {
                    syncSubscription(active)
                }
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
        val testingId: String?,
        val loadingSeries: String?,
        val seasonsMap: Map<String, List<Season>>,
        val episodeErrors: Map<String, String>,
        val filmDetails: Map<String, XtreamVodDetails>,
    )

    private data class PersonalUi(
        val profiles: List<UserProfile>,
        val recentChannels: List<String>,
        val recentSearches: List<String>,
    )

    val uiState: StateFlow<RokhouUiState> = combine(
        combine(
            store.settingsFlow,
            vault.subscriptionsFlow,
            store.favoritesFlow,
            store.historyFlow,
        ) { s, subs, favs, hist -> listOf(s, subs, favs, hist) },
        combine(store.profilesFlow, store.recentChannelsFlow, store.recentSearchesFlow, ::PersonalUi),
        combine(
            combine(parentalUnlocked, activePlayback, snackMessage, pairingCode, ::ExtraUi),
            combine(
                combine(importedPlaylist, syncingSubscriptionId, testingSubscriptionId) { p, s, t -> Triple(p, s, t) },
                combine(loadingSeriesId, loadedSeriesSeasons, seriesEpisodeErrors, loadedFilmDetails) { l, m, e, f ->
                    listOf(l, m, e, f)
                },
            ) { a, b ->
                @Suppress("UNCHECKED_CAST")
                CatalogUi(
                    playlist = a.first,
                    syncingId = a.second,
                    testingId = a.third,
                    loadingSeries = b[0] as String?,
                    seasonsMap = b[1] as Map<String, List<Season>>,
                    episodeErrors = b[2] as Map<String, String>,
                    filmDetails = b[3] as Map<String, XtreamVodDetails>,
                )
            },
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
            testingSubscriptionId = cat.testingId,
            parentalUnlocked = extra.unlocked,
            activePlayback = extra.playback,
            snackMessage = extra.snack,
            pairingCode = extra.code,
            loadingSeriesId = cat.loadingSeries,
            loadedSeriesSeasons = cat.seasonsMap,
            seriesEpisodeErrors = cat.episodeErrors,
            loadedFilmDetails = cat.filmDetails,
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
        val activeSub = uiState.value.activeSubscription
        val subHeaders = if (activeSub?.type == SubscriptionType.STALKER && film.sourceSubscriptionId == activeSub.id) {
            iptvClient.stalkerHeaders(activeSub.id)
        } else emptyMap()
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
            httpHeaders = subHeaders,
        )
        activePlayback.value = req
        saveProgress(req, 0.08f)

        val cmd = film.stalkerCmd
        if (!cmd.isNullOrBlank() && activeSub?.type == SubscriptionType.STALKER && film.sourceSubscriptionId == activeSub.id) {
            viewModelScope.launch {
                iptvClient.resolveStalkerPlayback(activeSub, cmd, mediaType = "vod")
                    .onSuccess { (url, headers) ->
                        if (activePlayback.value?.id == req.id) {
                            activePlayback.value = req.copy(streamUrl = url, httpHeaders = headers)
                        }
                    }
            }
        }
    }

    fun loadFilmDetailsIfNeeded(film: Film) {
        if (film.remoteVodId.isNullOrBlank()) return
        if (loadedFilmDetails.value.containsKey(film.id)) return
        val sub = uiState.value.activeSubscription ?: return
        if (sub.type != SubscriptionType.XTREAM) return

        activeVodInfoJob?.cancel()
        activeVodInfoJob = viewModelScope.launch {
            val res = iptvClient.fetchXtreamVodInfo(sub, film)
            res.onSuccess { details ->
                loadedFilmDetails.value = loadedFilmDetails.value + (film.id to details)
            }
        }
    }

    fun loadSeriesEpisodesIfNeeded(series: SeriesItem, forceRetry: Boolean = false) {
        if (series.seasons.isNotEmpty()) return
        if (series.remoteSeriesId.isNullOrBlank()) return
        if (!forceRetry && loadedSeriesSeasons.value.containsKey(series.id)) return
        val sub = uiState.value.activeSubscription ?: return
        if (sub.type != SubscriptionType.XTREAM) return

        activeEpisodeJob?.cancel()
        activeEpisodeJob = viewModelScope.launch {
            loadingSeriesId.value = series.id
            seriesEpisodeErrors.value = seriesEpisodeErrors.value - series.id
            try {
                val result = iptvClient.fetchXtreamSeriesEpisodes(sub, series)
                result.onSuccess { seasons ->
                    loadedSeriesSeasons.value = loadedSeriesSeasons.value + (series.id to seasons)
                }.onFailure { err ->
                    val (kind, safeMsg) = classifyIptvError(err, sub)
                    seriesEpisodeErrors.value = seriesEpisodeErrors.value + (
                        series.id to "${localizedIptvError(kind)} ($safeMsg)".take(160)
                        )
                }
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                if (loadingSeriesId.value == series.id) {
                    loadingSeriesId.value = null
                }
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
        val activeSub = uiState.value.activeSubscription
        val subHeaders = if (activeSub?.type == SubscriptionType.STALKER && channel.sourceSubscriptionId == activeSub.id) {
            iptvClient.stalkerHeaders(activeSub.id)
        } else emptyMap()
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
            fallbackStreamUrl = channel.fallbackStreamUrl?.takeIf { isValidHttpUrl(it) },
            channelList = safeList,
            currentChannelIndex = idx,
            httpHeaders = subHeaders,
        )
        activePlayback.value = req
        viewModelScope.launch {
            val updated = listOf(channel.id) + uiState.value.recentChannelIds.filterNot { it == channel.id }
            store.saveRecentChannels(updated.take(20))
        }

        val cmd = channel.stalkerCmd
        if (!cmd.isNullOrBlank() && activeSub?.type == SubscriptionType.STALKER && channel.sourceSubscriptionId == activeSub.id) {
            viewModelScope.launch {
                iptvClient.resolveStalkerPlayback(activeSub, cmd, mediaType = "itv")
                    .onSuccess { (url, headers) ->
                        if (activePlayback.value?.id == req.id) {
                            activePlayback.value = req.copy(streamUrl = url, httpHeaders = headers)
                        }
                    }
            }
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
            val current = vault.subscriptionsFlow.value
            val existingById = id?.let { target -> current.find { it.id == target } }
            val safeServer = if (existingById != null && serverUrl.isBlank()) existingById.serverUrl else serverUrl.trim().trimEnd('/')
            val safeUser = if (existingById != null && username.isBlank()) existingById.username else username.trim()
            val safePass = if (existingById != null && password.isBlank()) existingById.password else password.trim()
            val safeM3u = if (existingById != null && m3uUrl.isBlank()) existingById.m3uUrl else m3uUrl.trim()
            val safeMac = if (existingById != null && macAddress.isBlank()) existingById.macAddress else macAddress.trim()

            // Accept any pasted provider format: if the submitted values describe a recognizable
            // subscription (Xtream link/credentials, M3U link, Stalker portal + MAC), normalize
            // the type/fields so it is stored and played in the right mode.
            val auto = normalizeSubscriptionDraft(type, serverUrl, username, password, m3uUrl, macAddress)
            val finalType = auto?.type ?: type
            val candidate = Subscription(
                id = id ?: UUID.randomUUID().toString(),
                name = name.trim().ifBlank { existingById?.name ?: DefaultSubscriptionConfig.DEFAULT_SUB_NAME },
                type = finalType,
                serverUrl = auto?.serverUrl?.takeIf { it.isNotBlank() } ?: safeServer,
                username = auto?.username?.takeIf { it.isNotBlank() } ?: safeUser,
                password = auto?.password?.takeIf { it.isNotBlank() } ?: safePass,
                m3uUrl = auto?.m3uUrl?.takeIf { it.isNotBlank() } ?: safeM3u,
                macAddress = auto?.macAddress?.takeIf { it.isNotBlank() } ?: safeMac,
                expiresAt = expiresAt.trim(),
                isBuiltIn = existingById?.isBuiltIn ?: false,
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
                isBuiltIn = existingRecord?.isBuiltIn ?: candidate.isBuiltIn,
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
            vault.save(nextList)
            iptvClient.clearStalkerSession(targetId)
            if (duplicateExisting != null) {
                snackMessage.value = uiState.value.t("subs.duplicate")
            }
            if (autoSync) {
                syncSubscription(merged)
            }
        }
    }

    fun restoreDefaultSubscription() {
        viewModelScope.launch {
            val current = vault.subscriptionsFlow.value
            val def = DefaultSubscriptionConfig.createDefaultSubscription()
            val exists = current.any { it.id == def.id }
            val next = if (exists) {
                current.map {
                    if (it.id == def.id) def else it.copy(isActive = false)
                }
            } else {
                listOf(def) + current.map { it.copy(isActive = false) }
            }
            iptvClient.clearStalkerSession(def.id)
            vault.save(next)
            store.setDefaultSubVersion(DefaultSubscriptionConfig.CURRENT_DEFAULT_VERSION)
            loadedSeriesSeasons.value = emptyMap()
            seriesEpisodeErrors.value = emptyMap()
            loadedFilmDetails.value = emptyMap()
            syncSubscription(def)
        }
    }

    fun testConnection(subscription: Subscription) {
        if (subscription.type != SubscriptionType.XTREAM) {
            syncSubscription(subscription)
            return
        }
        activeTestJob?.cancel()
        activeTestJob = viewModelScope.launch {
            testingSubscriptionId.value = subscription.id
            try {
                val res = iptvClient.testXtreamConnection(subscription)
                res.onSuccess { info ->
                    val freshList = vault.subscriptionsFlow.value.map { sub ->
                        if (sub.id == subscription.id) {
                            sub.copy(
                                expiresAt = info.expiresAt.ifBlank { sub.expiresAt },
                                status = SubscriptionStatus.ACTIVE,
                                lastError = "",
                                maxConnections = info.maxConnections,
                                activeConnections = info.activeConnections,
                                isTrial = info.isTrial,
                                allowedOutputFormats = info.allowedOutputFormats,
                            )
                        } else sub
                    }
                    vault.save(freshList)
                    val expLabel = info.expiresAt.ifBlank { uiState.value.t("subs.unlimited") }
                    val quota = if (info.maxConnections > 0) " • ${info.activeConnections}/${info.maxConnections}" else ""
                    snackMessage.value = "${uiState.value.t("subs.testSuccess")} • ${info.status} • $expLabel$quota"
                }.onFailure { err ->
                    val (kind, safeMsg) = classifyIptvError(err, subscription)
                    val status = when (kind) {
                        IptvErrorKind.SUBSCRIPTION_EXPIRED, IptvErrorKind.SUBSCRIPTION_DISABLED -> SubscriptionStatus.EXPIRED
                        else -> SubscriptionStatus.ERROR
                    }
                    val friendly = localizedIptvError(kind)
                    val freshList = vault.subscriptionsFlow.value.map { sub ->
                        if (sub.id == subscription.id) {
                            sub.copy(status = status, lastError = friendly)
                        } else sub
                    }
                    vault.save(freshList)
                    snackMessage.value = "${uiState.value.t("subs.testFailed")}: $friendly"
                    if (safeMsg.isNotBlank() && !safeMsg.contains("http", ignoreCase = true)) {
                        // Already redacted; intentionally never logged to Logcat
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                if (testingSubscriptionId.value == subscription.id) {
                    testingSubscriptionId.value = null
                }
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
                    val info = syncResult.accountInfo
                    val freshList = vault.subscriptionsFlow.value.map { sub ->
                        if (sub.id == subscription.id) {
                            sub.copy(
                                channelCount = syncResult.playlist.channels.size,
                                movieCount = syncResult.playlist.movies.size,
                                seriesCount = syncResult.playlist.series.size,
                                expiresAt = syncResult.expiresAt.ifBlank { sub.expiresAt },
                                status = SubscriptionStatus.ACTIVE,
                                lastSyncedAt = syncResult.playlist.syncedAt,
                                lastError = syncResult.warnings.joinToString("; ") {
                                    DefaultSubscriptionConfig.redactSensitive(it, sub)
                                }.take(160),
                                maxConnections = info?.maxConnections ?: sub.maxConnections,
                                activeConnections = info?.activeConnections ?: sub.activeConnections,
                                isTrial = info?.isTrial ?: sub.isTrial,
                                allowedOutputFormats = info?.allowedOutputFormats ?: sub.allowedOutputFormats,
                            )
                        } else sub
                    }
                    vault.save(freshList)
                    val currentActiveId = freshList.firstOrNull { it.isActive }?.id ?: freshList.firstOrNull()?.id
                    if (currentActiveId == subscription.id) {
                        importedPlaylist.value = syncResult.playlist
                        loadedSeriesSeasons.value = emptyMap()
                        seriesEpisodeErrors.value = emptyMap()
                        loadedFilmDetails.value = emptyMap()
                    }
                    snackMessage.value = "${uiState.value.t("subs.syncSuccess")} • ${syncResult.statusNote}"
                }.onFailure { err ->
                    val (kind, _) = classifyIptvError(err, subscription)
                    val status = when (kind) {
                        IptvErrorKind.SUBSCRIPTION_EXPIRED, IptvErrorKind.SUBSCRIPTION_DISABLED -> SubscriptionStatus.EXPIRED
                        else -> SubscriptionStatus.ERROR
                    }
                    val friendly = localizedIptvError(kind)
                    // Never delete the subscription on transient network failures
                    val freshList = vault.subscriptionsFlow.value.map { sub ->
                        if (sub.id == subscription.id) {
                            sub.copy(status = status, lastError = friendly)
                        } else sub
                    }
                    vault.save(freshList)
                    snackMessage.value = "${uiState.value.t("subs.syncFailed")}: $friendly"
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
            val next = vault.subscriptionsFlow.value.map { it.copy(isActive = it.id == id) }
            vault.save(next)
            val cached = cache.load(id)
            importedPlaylist.value = cached
            loadedSeriesSeasons.value = emptyMap()
            seriesEpisodeErrors.value = emptyMap()
            loadedFilmDetails.value = emptyMap()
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
            iptvClient.clearStalkerSession(id)
            cache.delete(id)
            val remaining = vault.subscriptionsFlow.value.filterNot { it.id == id }
            val next = if (remaining.isNotEmpty() && remaining.none { it.isActive }) {
                remaining.mapIndexed { idx, s -> s.copy(isActive = idx == 0) }
            } else remaining
            vault.save(next)
            val newActive = next.firstOrNull { it.isActive } ?: next.firstOrNull()
            importedPlaylist.value = newActive?.let { cache.load(it.id) }
            loadedSeriesSeasons.value = emptyMap()
            seriesEpisodeErrors.value = emptyMap()
            loadedFilmDetails.value = emptyMap()
        }
    }

    private fun localizedIptvError(kind: IptvErrorKind): String {
        val lang = uiState.value.lang
        val key = when (kind) {
            IptvErrorKind.AUTH_FAILED -> "subs.errAuth"
            IptvErrorKind.SUBSCRIPTION_EXPIRED -> "subs.errExpired"
            IptvErrorKind.SUBSCRIPTION_DISABLED -> "subs.errDisabled"
            IptvErrorKind.CONNECTION_REFUSED -> "subs.errRefused"
            IptvErrorKind.DNS_ERROR -> "subs.errDns"
            IptvErrorKind.NETWORK_TIMEOUT -> "subs.errTimeout"
            IptvErrorKind.ACCESS_RESTRICTED -> "subs.errRestricted"
            IptvErrorKind.HTTP_ERROR -> "subs.errHttp"
            IptvErrorKind.EMPTY_CATALOG -> "subs.errEmpty"
            IptvErrorKind.INVALID_URL -> "subs.errInvalidUrl"
            IptvErrorKind.INVALID_RESPONSE -> "subs.errInvalidResponse"
            IptvErrorKind.UNKNOWN -> "subs.syncFailed"
        }
        return Strings.t(lang, key)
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
        activeTestJob?.cancel()
        activeEpisodeJob?.cancel()
        activeVodInfoJob?.cancel()
    }

    private fun generatePairingCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString { repeat(6) { append(chars.random()) } }
    }
}
