package com.rokhou.cinema.data

import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.model.Film
import com.rokhou.cinema.model.ImportedPlaylist
import com.rokhou.cinema.model.LocalizedText
import com.rokhou.cinema.model.SeriesItem
import com.rokhou.cinema.model.Subscription
import com.rokhou.cinema.model.isValidHttpUrl
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class StalkerSession(
    val subscriptionId: String,
    val baseUrl: String,
    val endpointUrl: String,
    val macAddress: String,
    val token: String,
    val cookies: String,
    val expiresAt: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
) {
    fun authHeaders(): Map<String, String> = mapOf(
        "User-Agent" to StalkerPortalClient.MAG_USER_AGENT,
        "X-User-Agent" to StalkerPortalClient.MAG_X_USER_AGENT,
        "Cookie" to cookies,
        "Referer" to "$baseUrl/c/",
        "Authorization" to "Bearer $token",
        "Accept" to "*/*",
    )
}

/**
 * Dedicated Stalker / MAG Portal client with:
 * - Strictly isolated per-subscription sessions, tokens, and cookies
 * - Automatic portal path discovery (/portal.php, /stalker_portal/server/load.php, /server/load.php, /c/portal.php)
 * - Full handshake -> get_profile -> genres -> channels -> unbounded VOD & Series pagination
 * - Automatic single-retry token renewal when a session expires
 * - On-demand create_link playback URL resolution
 */
class StalkerPortalClient(
    private val transport: IptvHttpTransport,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val sessions = ConcurrentHashMap<String, StalkerSession>()

    companion object {
        const val MAG_USER_AGENT =
            "Mozilla/5.0 (QtEmbedded; U; Linux; C) AppleWebKit/533.3 (KHTML, like Gecko) MAG200 stbapp ver: 2 rev: 250 Safari/533.3"
        const val MAG_X_USER_AGENT = "Model: MAG250; Link: WiFi"
        private const val MAX_PAGINATION_PAGES = 200
        private val PORTAL_CANDIDATES = listOf(
            "/portal.php",
            "/stalker_portal/server/load.php",
            "/server/load.php",
            "/c/portal.php",
        )
    }

    fun clearSession(subscriptionId: String) {
        sessions.remove(subscriptionId)
    }

    fun clearAllSessions() {
        sessions.clear()
    }

    fun headersForSubscription(subscriptionId: String): Map<String, String> =
        sessions[subscriptionId]?.authHeaders().orEmpty()

    suspend fun sync(sub: Subscription): SyncResult {
        val base = sub.normalizedBaseUrl()
        if (!isValidHttpUrl(base)) {
            throw IptvException(IptvErrorKind.INVALID_URL, "Invalid Stalker portal URL")
        }
        val mac = normalizeMac(sub.macAddress)
        if (!isValidMacAddress(mac)) {
            throw IptvException(IptvErrorKind.AUTH_FAILED, "Valid MAC address is required for Stalker Portal")
        }

        // Always start a fresh isolated session on full sync (never reuse another sub's token)
        sessions.remove(sub.id)
        val session = establishSession(sub.id, base, mac)
        val warnings = mutableListOf<String>()

        val liveGenres = runCatching {
            val raw = getWithRenewal(sub.id, base, mac, "type=itv&action=get_genres&JsHttpRequest=1-xml")
            parseNameMap(raw)
        }.getOrElse { emptyMap() }

        val channels = runCatching {
            fetchAllChannels(sub.id, base, mac, liveGenres)
        }.getOrElse { err ->
            warnings.add("Live: ${DefaultSubscriptionConfig.redactSensitive(err.message ?: "error", sub)}")
            emptyList()
        }

        val vodCategories = runCatching {
            val raw = getWithRenewal(sub.id, base, mac, "type=vod&action=get_categories&JsHttpRequest=1-xml")
            parseNameMap(raw)
        }.getOrElse { emptyMap() }

        val (movies, vodSeries) = runCatching {
            fetchAllVodPages(sub.id, base, mac, vodCategories)
        }.getOrElse { err ->
            warnings.add("VOD: ${DefaultSubscriptionConfig.redactSensitive(err.message ?: "error", sub)}")
            emptyList<Film>() to emptyList<SeriesItem>()
        }

        val seriesCategories = runCatching {
            val raw = getWithRenewal(sub.id, base, mac, "type=series&action=get_categories&JsHttpRequest=1-xml")
            parseNameMap(raw)
        }.getOrElse { emptyMap() }

        val dedicatedSeries = runCatching {
            fetchAllSeriesPages(sub.id, base, mac, seriesCategories)
        }.getOrElse { emptyList() }

        val combinedSeries = (dedicatedSeries + vodSeries).distinctBy { it.id }

        if (channels.isEmpty() && movies.isEmpty() && combinedSeries.isEmpty()) {
            throw IptvException(
                IptvErrorKind.EMPTY_CATALOG,
                "Stalker authenticated, but portal returned no channels, movies, or series",
            )
        }

        val activeSession = sessions[sub.id] ?: session
        val summary = "Stalker synced ${channels.size} live, ${movies.size} movies, ${combinedSeries.size} series"
        val note = if (warnings.isEmpty()) summary else "$summary (partial)"

        return SyncResult(
            playlist = ImportedPlaylist(
                subscriptionId = sub.id,
                channels = channels,
                movies = movies,
                series = combinedSeries,
                syncedAt = System.currentTimeMillis(),
            ),
            expiresAt = activeSession.expiresAt.ifBlank { sub.expiresAt },
            statusNote = note,
            warnings = warnings,
        )
    }

    /**
     * Resolves a Stalker symbolic command (e.g. `ffrt http://localhost/ch/123`) via `create_link`
     * right before playback, renewing the session token automatically if expired.
     */
    suspend fun resolvePlaybackLink(
        sub: Subscription,
        cmd: String,
        mediaType: String = "itv",
    ): Result<Pair<String, Map<String, String>>> = runCatching {
        val base = sub.normalizedBaseUrl()
        val mac = normalizeMac(sub.macAddress)
        if (!isValidHttpUrl(base) || !isValidMacAddress(mac)) {
            throw IptvException(IptvErrorKind.INVALID_URL, "Invalid Stalker configuration")
        }
        val direct = extractDirectHttpUrl(cmd, base)
        val existing = sessions[sub.id] ?: establishSession(sub.id, base, mac)
        val isLocalPlaceholder = direct != null && (
            direct.contains("localhost", ignoreCase = true) ||
                direct.contains("127.0.0.1") ||
                cmd.contains("ffrt ", ignoreCase = true)
            )
        if (direct != null && !isLocalPlaceholder) {
            return@runCatching direct to existing.authHeaders()
        }

        val cmdEnc = encQuery(cmd)
        val raw = getWithRenewal(
            subId = sub.id,
            base = base,
            mac = mac,
            query = "type=$mediaType&action=create_link&cmd=$cmdEnc&series=&forced_storage=0&disable_ad=0&download=0&JsHttpRequest=1-xml",
        )
        val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
        val resolvedCmd = (root?.get("js") as? JsonObject)?.str("cmd").orEmpty()
        val finalUrl = extractDirectHttpUrl(resolvedCmd, base)
            ?: direct?.takeIf { !it.contains("localhost", true) }
            ?: throw IptvException(IptvErrorKind.INVALID_RESPONSE, "Stalker create_link returned no playable URL")
        val freshSession = sessions[sub.id] ?: existing
        finalUrl to freshSession.authHeaders()
    }

    private suspend fun establishSession(subId: String, base: String, mac: String): StalkerSession {
        val macEnc = encQuery(mac)
        val baseCookies = "mac=$macEnc; stb_lang=en; timezone=UTC"
        val baseHeaders = mapOf(
            "User-Agent" to MAG_USER_AGENT,
            "X-User-Agent" to MAG_X_USER_AGENT,
            "Cookie" to baseCookies,
            "Referer" to "$base/c/",
            "Accept" to "*/*",
        )

        var lastError: Throwable? = null
        for (path in PORTAL_CANDIDATES) {
            val endpoint = "$base$path"
            try {
                val raw = transport.getText(
                    "$endpoint?type=stb&action=handshake&token=&prehash=&JsHttpRequest=1-xml",
                    baseHeaders,
                )
                if (looksLikeHtml(raw)) {
                    lastError = IptvException(IptvErrorKind.INVALID_RESPONSE, "Portal returned HTML instead of JSON")
                    continue
                }
                val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
                    ?: continue
                val js = root["js"] as? JsonObject ?: continue
                val token = js.str("token").orEmpty()
                if (token.isBlank()) {
                    lastError = IptvException(IptvErrorKind.AUTH_FAILED, "Stalker handshake did not return a session token")
                    continue
                }

                val session = StalkerSession(
                    subscriptionId = subId,
                    baseUrl = base,
                    endpointUrl = endpoint,
                    macAddress = mac,
                    token = token,
                    cookies = "$baseCookies; st=${encQuery(token)}",
                )
                sessions[subId] = session

                // Validate MAC via get_profile and extract expiry / block status
                val profileRaw = runCatching {
                    transport.getText(
                        "$endpoint?type=stb&action=get_profile&hd=1&ver=ImageDescription&num_banks=2&sn=0000000000000&stb_type=MAG250&client_type=STB&JsHttpRequest=1-xml&token=${encQuery(token)}",
                        session.authHeaders(),
                    )
                }.getOrNull()
                if (!profileRaw.isNullOrBlank() && !looksLikeHtml(profileRaw)) {
                    val pExpiry = validateProfileAndGetExpiry(profileRaw)
                    val updated = session.copy(expiresAt = pExpiry)
                    sessions[subId] = updated
                    return updated
                }
                return session
            } catch (err: Throwable) {
                if (err is IptvException && (
                        err.kind == IptvErrorKind.SUBSCRIPTION_EXPIRED ||
                            err.kind == IptvErrorKind.SUBSCRIPTION_DISABLED ||
                            err.kind == IptvErrorKind.AUTH_FAILED
                        )
                ) {
                    sessions.remove(subId)
                    throw err
                }
                lastError = err
                // Fail fast on DNS / connection refused (no point probing 4 paths on an unreachable host)
                val (kind, _) = classifyIptvError(err)
                if (kind == IptvErrorKind.DNS_ERROR || kind == IptvErrorKind.CONNECTION_REFUSED) {
                    sessions.remove(subId)
                    throw err
                }
            }
        }
        sessions.remove(subId)
        throw lastError ?: IptvException(IptvErrorKind.AUTH_FAILED, "Could not establish Stalker portal session")
    }

    private fun validateProfileAndGetExpiry(raw: String): String {
        val lower = raw.lowercase()
        if (lower.contains("access denied") || lower.contains("authorization failed")) {
            throw IptvException(IptvErrorKind.AUTH_FAILED, "Stalker portal denied MAC authentication")
        }
        val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: return ""
        val js = root["js"] as? JsonObject ?: return ""
        val status = js.int("status")
        val blocked = js.str("blocked") == "1" || js.int("blocked") == 1
        if (blocked || status == 2) {
            throw IptvException(IptvErrorKind.SUBSCRIPTION_DISABLED, "Stalker account is blocked or disabled")
        }
        val msg = js.str("msg").orEmpty().lowercase()
        if (msg.contains("expired")) {
            throw IptvException(IptvErrorKind.SUBSCRIPTION_EXPIRED, "Stalker subscription expired")
        }
        return js.str("expire_billing_date")
            ?.takeIf { it.isNotBlank() && !it.equals("null", true) }
            ?.substringBefore(' ')
            .orEmpty()
    }

    private suspend fun getWithRenewal(
        subId: String,
        base: String,
        mac: String,
        query: String,
    ): String {
        val current = sessions[subId] ?: establishSession(subId, base, mac)
        val firstAttempt = runCatching {
            transport.getText(
                "${current.endpointUrl}?$query&token=${encQuery(current.token)}",
                current.authHeaders(),
            )
        }
        val raw = firstAttempt.getOrNull()
        val needsRenewal = when {
            firstAttempt.isFailure -> {
                val err = firstAttempt.exceptionOrNull()
                err is HttpStatusException && (err.code == 401 || err.code == 403)
            }
            raw.isNullOrBlank() -> true
            isSessionExpiredResponse(raw) -> true
            else -> false
        }
        if (!needsRenewal && raw != null) return raw

        // Renew token once cleanly and retry
        val refreshed = establishSession(subId, base, mac)
        val retryRaw = transport.getText(
            "${refreshed.endpointUrl}?$query&token=${encQuery(refreshed.token)}",
            refreshed.authHeaders(),
        )
        if (isSessionExpiredResponse(retryRaw)) {
            throw IptvException(IptvErrorKind.AUTH_FAILED, "Stalker session rejected after renewal")
        }
        return retryRaw
    }

    private suspend fun fetchAllChannels(
        subId: String,
        base: String,
        mac: String,
        genres: Map<String, String>,
    ): List<Channel> {
        val allRaw = runCatching {
            getWithRenewal(subId, base, mac, "type=itv&action=get_all_channels&JsHttpRequest=1-xml")
        }.getOrNull()
        val directList = if (!allRaw.isNullOrBlank() && !looksLikeHtml(allRaw)) {
            parseChannels(subId, base, allRaw, genres)
        } else emptyList()
        if (directList.isNotEmpty()) return directList

        // Fallback to paginated ITV ordered list
        val results = mutableListOf<Channel>()
        val seenIds = HashSet<String>()
        var page = 1
        while (page <= MAX_PAGINATION_PAGES) {
            val raw = getWithRenewal(
                subId,
                base,
                mac,
                "type=itv&action=get_ordered_list&genre=*&p=$page&JsHttpRequest=1-xml",
            )
            val (dataArr, totalItems, maxPerPage) = extractPagedArray(raw)
            if (dataArr.isEmpty()) break
            var addedThisPage = 0
            for ((idx, elem) in dataArr.withIndex()) {
                val obj = elem as? JsonObject ?: continue
                val cid = obj.str("id") ?: continue
                if (!seenIds.add(cid)) continue
                parseChannelObject(subId, base, cid, obj, genres, results.size + idx + 1)?.let {
                    results.add(it)
                    addedThisPage++
                }
            }
            if (addedThisPage == 0) break
            if (totalItems > 0 && page * maxPerPage >= totalItems) break
            page++
        }
        return results
    }

    private suspend fun fetchAllVodPages(
        subId: String,
        base: String,
        mac: String,
        categories: Map<String, String>,
    ): Pair<List<Film>, List<SeriesItem>> {
        val movies = mutableListOf<Film>()
        val series = mutableListOf<SeriesItem>()
        val seenIds = HashSet<String>()
        var page = 1
        while (page <= MAX_PAGINATION_PAGES) {
            val raw = getWithRenewal(
                subId,
                base,
                mac,
                "type=vod&action=get_ordered_list&category=*&sortby=added&p=$page&JsHttpRequest=1-xml",
            )
            val (dataArr, totalItems, maxPerPage) = extractPagedArray(raw)
            if (dataArr.isEmpty()) break
            var addedThisPage = 0
            for ((idx, elem) in dataArr.withIndex()) {
                val obj = elem as? JsonObject ?: continue
                val vid = obj.str("id") ?: continue
                if (!seenIds.add(vid)) continue
                val isSeries = obj.str("is_series") == "1" || obj.int("is_series") == 1
                if (isSeries) {
                    parseSeriesObject(subId, vid, obj, categories)?.let {
                        series.add(it)
                        addedThisPage++
                    }
                } else {
                    parseVodObject(subId, base, vid, obj, categories, movies.size + idx + 1)?.let {
                        movies.add(it)
                        addedThisPage++
                    }
                }
            }
            if (addedThisPage == 0) break
            if (totalItems > 0 && page * maxPerPage >= totalItems) break
            page++
        }
        return movies to series
    }

    private suspend fun fetchAllSeriesPages(
        subId: String,
        base: String,
        mac: String,
        categories: Map<String, String>,
    ): List<SeriesItem> {
        val results = mutableListOf<SeriesItem>()
        val seenIds = HashSet<String>()
        var page = 1
        while (page <= MAX_PAGINATION_PAGES) {
            val raw = getWithRenewal(
                subId,
                base,
                mac,
                "type=series&action=get_ordered_list&category=*&sortby=added&p=$page&JsHttpRequest=1-xml",
            )
            val (dataArr, totalItems, maxPerPage) = extractPagedArray(raw)
            if (dataArr.isEmpty()) break
            var addedThisPage = 0
            for (elem in dataArr) {
                val obj = elem as? JsonObject ?: continue
                val sid = obj.str("id") ?: continue
                if (!seenIds.add(sid)) continue
                parseSeriesObject(subId, sid, obj, categories)?.let {
                    results.add(it)
                    addedThisPage++
                }
            }
            if (addedThisPage == 0) break
            if (totalItems > 0 && page * maxPerPage >= totalItems) break
            page++
        }
        return results
    }

    private fun extractPagedArray(raw: String): Triple<JsonArray, Int, Int> {
        if (looksLikeHtml(raw)) return Triple(JsonArray(emptyList()), 0, 14)
        val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
            ?: return Triple(JsonArray(emptyList()), 0, 14)
        val js = root["js"]
        return when (js) {
            is JsonObject -> {
                val data = js["data"] as? JsonArray ?: JsonArray(emptyList())
                val total = js.int("total_items") ?: 0
                val maxPerPage = (js.int("max_page_items") ?: data.size).coerceAtLeast(1)
                Triple(data, total, maxPerPage)
            }
            is JsonArray -> Triple(js, js.size, js.size.coerceAtLeast(1))
            else -> Triple(JsonArray(emptyList()), 0, 14)
        }
    }

    private fun parseNameMap(raw: String): Map<String, String> {
        if (looksLikeHtml(raw)) return emptyMap()
        val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: return emptyMap()
        val arr = root["js"] as? JsonArray ?: return emptyMap()
        val map = mutableMapOf<String, String>()
        for (elem in arr) {
            val obj = elem as? JsonObject ?: continue
            val id = obj.str("id") ?: continue
            val title = obj.str("title") ?: obj.str("name") ?: continue
            map[id] = title
        }
        return map
    }

    private fun parseChannels(
        subId: String,
        base: String,
        raw: String,
        genres: Map<String, String>,
    ): List<Channel> {
        val (dataArr, _, _) = extractPagedArray(raw)
        val seen = HashSet<String>(dataArr.size)
        return dataArr.mapIndexedNotNull { idx, elem ->
            val obj = elem as? JsonObject ?: return@mapIndexedNotNull null
            val cid = obj.str("id") ?: return@mapIndexedNotNull null
            if (!seen.add(cid)) return@mapIndexedNotNull null
            parseChannelObject(subId, base, cid, obj, genres, idx + 1)
        }
    }

    private fun parseChannelObject(
        subId: String,
        base: String,
        cid: String,
        obj: JsonObject,
        genres: Map<String, String>,
        fallbackNum: Int,
    ): Channel? {
        val cmd = obj.str("cmd").orEmpty()
        val streamUrl = extractDirectHttpUrl(cmd, base)
        if (streamUrl == null && cmd.isBlank()) return null
        val name = obj.str("name")?.ifBlank { null } ?: "Channel $fallbackNum"
        val genreId = obj.str("tv_genre_id").orEmpty()
        val group = genres[genreId] ?: "Live TV"
        val logo = obj.str("logo")?.takeIf { isValidHttpUrl(it) }
            ?: obj.str("logo")?.takeIf { it.startsWith("/") }?.let { "$base$it" }
        return Channel(
            id = "${subId}_stch_$cid",
            name = name,
            countryCode = "INT",
            bouquetIds = classifyBouquets(group, name),
            quality = detectQuality(name),
            number = obj.int("number") ?: fallbackNum,
            hue = (abs(name.hashCode()) % 360).toFloat(),
            streamUrl = streamUrl,
            logoUrl = logo,
            groupTitle = group,
            nowPlaying = obj.str("cur_playing")?.takeIf { it.isNotBlank() },
            stalkerCmd = cmd.takeIf { it.isNotBlank() },
            sourceSubscriptionId = subId,
        )
    }

    private fun parseVodObject(
        subId: String,
        base: String,
        vid: String,
        obj: JsonObject,
        categories: Map<String, String>,
        fallbackIdx: Int,
    ): Film? {
        val cmd = obj.str("cmd").orEmpty()
        val streamUrl = extractDirectHttpUrl(cmd, base)
        if (streamUrl == null && cmd.isBlank()) return null
        val name = obj.str("name")?.ifBlank { null } ?: "Movie $fallbackIdx"
        val catId = obj.str("category_id").orEmpty()
        val group = categories[catId] ?: "Movies"
        val poster = obj.str("screenshot_uri")?.takeIf { isValidHttpUrl(it) }
            ?: obj.str("screenshot_uri")?.takeIf { it.startsWith("/") }?.let { "$base$it" }
            .orEmpty()
        val year = obj.str("year")?.take(4)?.toIntOrNull() ?: extractYear(name) ?: 2024
        val rating = obj.double("rating_imdb")?.coerceIn(0.0, 10.0) ?: 7.4
        return Film(
            id = "${subId}_stvod_$vid",
            title = LocalizedText.uniform(name),
            year = year,
            duration = obj.int("time") ?: 105,
            rating = rating,
            genreIds = listOf(if (group.contains("action", true)) "action" else "drama"),
            synopsis = LocalizedText.uniform(obj.str("description").orEmpty().ifBlank { group }),
            director = obj.str("director").orEmpty().ifBlank { group },
            cast = obj.str("actors").orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(5),
            poster = poster,
            backdrop = poster,
            hue = (abs(name.hashCode()) % 360).toFloat(),
            streamUrl = streamUrl,
            groupTitle = group,
            stalkerCmd = cmd.takeIf { it.isNotBlank() },
            sourceSubscriptionId = subId,
        )
    }

    private fun parseSeriesObject(
        subId: String,
        sid: String,
        obj: JsonObject,
        categories: Map<String, String>,
    ): SeriesItem? {
        val name = obj.str("name")?.ifBlank { null } ?: return null
        val catId = obj.str("category_id").orEmpty()
        val group = categories[catId] ?: "Series"
        val poster = obj.str("screenshot_uri")?.takeIf { isValidHttpUrl(it) }.orEmpty()
        val year = obj.str("year")?.take(4)?.toIntOrNull() ?: extractYear(name) ?: 2024
        val rating = obj.double("rating_imdb")?.coerceIn(0.0, 10.0) ?: 7.8
        return SeriesItem(
            id = "${subId}_stser_$sid",
            title = LocalizedText.uniform(name),
            year = year,
            rating = rating,
            genreIds = listOf("drama"),
            synopsis = LocalizedText.uniform(obj.str("description").orEmpty().ifBlank { group }),
            creator = obj.str("director").orEmpty().ifBlank { group },
            cast = obj.str("actors").orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(5),
            poster = poster,
            backdrop = poster,
            hue = (abs(name.hashCode()) % 360).toFloat(),
            seasons = emptyList(),
            remoteSeriesId = sid,
            groupTitle = group,
        )
    }

    private fun extractDirectHttpUrl(cmd: String?, base: String): String? {
        if (cmd.isNullOrBlank()) return null
        val cleaned = cmd.trim()
            .removePrefix("ffmpeg ")
            .removePrefix("ffrt ")
            .removePrefix("ffrt2 ")
            .removePrefix("ffrt3 ")
            .removePrefix("auto ")
            .trim()
        if (isValidHttpUrl(cleaned)) return cleaned
        val httpIdx = cleaned.indexOf("http")
        if (httpIdx >= 0) {
            val candidate = cleaned.substring(httpIdx).substringBefore(' ').trim()
            if (isValidHttpUrl(candidate)) return candidate
        }
        return if (cleaned.startsWith("/")) "$base$cleaned".takeIf { isValidHttpUrl(it) } else null
    }

    private fun isSessionExpiredResponse(raw: String): Boolean {
        val lower = raw.lowercase()
        return lower.contains("authorization failed") ||
            lower.contains("session expired") ||
            lower.contains("invalid token")
    }

    private fun looksLikeHtml(raw: String): Boolean {
        val sample = raw.trimStart().take(128).lowercase()
        return sample.startsWith("<!doctype") || sample.startsWith("<html")
    }

    private fun normalizeMac(raw: String): String = raw.trim().uppercase()

    private fun isValidMacAddress(mac: String): Boolean =
        Regex("""^([0-9A-F]{2}:){5}[0-9A-F]{2}$""").matches(mac)

    private fun classifyBouquets(group: String, name: String): List<String> {
        val lowerGroup = group.lowercase()
        val lowerName = name.lowercase()
        return buildList {
            if (lowerGroup.contains("adult") || lowerGroup.contains("18+") || lowerGroup.contains("xxx")) add("adult")
            if (lowerGroup.contains("sport") || lowerName.contains("sport") || lowerName.contains("bein")) add("sport")
            if (lowerGroup.contains("kid") || lowerGroup.contains("cartoon") || lowerName.contains("kids")) add("kids")
            if (lowerGroup.contains("news") || lowerGroup.contains("info")) add("news")
            if (lowerGroup.contains("doc")) add("documentary")
            if (lowerGroup.contains("music") || lowerName.contains("music")) add("music")
            if (lowerGroup.contains("movie") || lowerGroup.contains("cinema")) add("cinema")
            if (isEmpty()) add("entertainment")
        }
    }

    private fun detectQuality(name: String): String = when {
        name.contains("4K", true) || name.contains("UHD", true) -> "4K"
        name.contains("FHD", true) || name.contains("1080", true) -> "FHD"
        name.contains("HD", true) -> "HD"
        else -> "SD"
    }

    private fun extractYear(title: String): Int? =
        Regex("""\b(19\d{2}|20\d{2})\b""").find(title)?.groupValues?.get(1)?.toIntOrNull()

    private fun encQuery(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.int(key: String): Int? =
        (this[key] as? JsonPrimitive)?.let { it.intOrNull ?: it.contentOrNull?.toIntOrNull() }

    private fun JsonObject.double(key: String): Double? =
        (this[key] as? JsonPrimitive)?.let { it.doubleOrNull ?: it.contentOrNull?.toDoubleOrNull() }
}
