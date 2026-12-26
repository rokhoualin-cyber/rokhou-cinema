package com.rokhou.cinema.data

import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.model.Episode
import com.rokhou.cinema.model.Film
import com.rokhou.cinema.model.ImportedPlaylist
import com.rokhou.cinema.model.LocalizedText
import com.rokhou.cinema.model.Season
import com.rokhou.cinema.model.SeriesItem
import com.rokhou.cinema.model.Subscription
import com.rokhou.cinema.model.SubscriptionType
import com.rokhou.cinema.model.isValidHttpUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.io.InputStreamReader
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs

enum class IptvErrorKind {
    AUTH_FAILED,
    SUBSCRIPTION_EXPIRED,
    SUBSCRIPTION_DISABLED,
    CONNECTION_REFUSED,
    DNS_ERROR,
    NETWORK_TIMEOUT,
    ACCESS_RESTRICTED,
    HTTP_ERROR,
    EMPTY_CATALOG,
    INVALID_URL,
    INVALID_RESPONSE,
    UNKNOWN,
}

class IptvException(
    val kind: IptvErrorKind,
    override val message: String,
    cause: Throwable? = null,
) : IOException(message, cause)

data class XtreamVodDetails(
    val plot: String = "",
    val director: String = "",
    val cast: List<String> = emptyList(),
    val year: Int? = null,
    val durationMinutes: Int? = null,
    val rating: Double? = null,
    val backdrop: String = "",
)

fun classifyIptvError(error: Throwable, subscription: Subscription? = null): Pair<IptvErrorKind, String> {
    val kind = when (error) {
        is IptvException -> error.kind
        is UnknownHostException -> IptvErrorKind.DNS_ERROR
        is ConnectException -> IptvErrorKind.CONNECTION_REFUSED
        is SocketTimeoutException -> IptvErrorKind.NETWORK_TIMEOUT
        is HttpStatusException -> when (error.code) {
            401 -> IptvErrorKind.AUTH_FAILED
            403, 451 -> IptvErrorKind.ACCESS_RESTRICTED
            else -> IptvErrorKind.HTTP_ERROR
        }
        is IllegalArgumentException -> IptvErrorKind.INVALID_URL
        else -> {
            val lower = error.message.orEmpty().lowercase()
            when {
                lower.contains("unable to resolve host") || lower.contains("unknownhost") -> IptvErrorKind.DNS_ERROR
                lower.contains("failed to connect") || lower.contains("connection refused") -> IptvErrorKind.CONNECTION_REFUSED
                lower.contains("timed out") || lower.contains("timeout") -> IptvErrorKind.NETWORK_TIMEOUT
                lower.contains("expired") -> IptvErrorKind.SUBSCRIPTION_EXPIRED
                lower.contains("banned") || lower.contains("disabled") -> IptvErrorKind.SUBSCRIPTION_DISABLED
                lower.contains("authentication") -> IptvErrorKind.AUTH_FAILED
                lower.contains("invalid xtream json") || lower.contains("html page") -> IptvErrorKind.INVALID_RESPONSE
                else -> IptvErrorKind.UNKNOWN
            }
        }
    }
    val safeMsg = DefaultSubscriptionConfig.redactSensitive(error.message ?: kind.name, subscription)
    return kind to safeMsg
}

data class XtreamAccountInfo(
    val status: String,
    val expiresAt: String = "",
    val isTrial: Boolean = false,
    val activeConnections: Int = 0,
    val maxConnections: Int = 0,
    val allowedOutputFormats: List<String> = emptyList(),
    val serverProtocol: String = "",
)

data class SyncResult(
    val playlist: ImportedPlaylist,
    val expiresAt: String = "",
    val statusNote: String = "",
    val warnings: List<String> = emptyList(),
    val accountInfo: XtreamAccountInfo? = null,
)

class HttpStatusException(val code: Int, override val message: String) : IOException(message) {
    val isRetryable: Boolean get() = code == 429 || code in 500..599
}

interface IptvHttpTransport {
    suspend fun getText(url: String, headers: Map<String, String> = emptyMap()): String
    suspend fun <T> streamText(
        url: String,
        headers: Map<String, String> = emptyMap(),
        block: (InputStreamReader) -> T,
    ): T
}

class OkHttpIptvTransport(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build(),
) : IptvHttpTransport {
    private val userAgent = "ROKHOU-CINEMA/1.2.2 (Android TV; IPTV)"

    override suspend fun getText(url: String, headers: Map<String, String>): String =
        executeWithRetry {
            val req = buildRequest(url, headers)
            awaitCall(req).use { resp ->
                if (!resp.isSuccessful) {
                    throw HttpStatusException(
                        resp.code,
                        "HTTP ${resp.code}: ${resp.message.ifBlank { "Server error" }}",
                    )
                }
                resp.body?.string() ?: throw IOException("Empty server response")
            }
        }

    override suspend fun <T> streamText(
        url: String,
        headers: Map<String, String>,
        block: (InputStreamReader) -> T,
    ): T = executeWithRetry {
        val req = buildRequest(url, headers)
        awaitCall(req).use { resp ->
            if (!resp.isSuccessful) {
                throw HttpStatusException(
                    resp.code,
                    "HTTP ${resp.code}: ${resp.message.ifBlank { "Server error" }}",
                )
            }
            val body = resp.body ?: throw IOException("Empty stream body")
            InputStreamReader(body.byteStream(), StandardCharsets.UTF_8).use(block)
        }
    }

    private suspend fun awaitCall(request: Request): Response =
        suspendCancellableCoroutine { cont ->
            val call = client.newCall(request)
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (!cont.isCancelled) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    if (cont.isCancelled) {
                        response.close()
                        return
                    }
                    cont.resume(response)
                }
            })
        }

    private fun buildRequest(url: String, headers: Map<String, String>): Request {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "*/*")
        headers.forEach { (k, v) -> builder.header(k, v) }
        return builder.build()
    }

    private suspend fun <T> executeWithRetry(maxAttempts: Int = 2, block: suspend () -> T): T {
        var lastError: Throwable? = null
        repeat(maxAttempts) { attempt ->
            try {
                return block()
            } catch (ce: CancellationException) {
                throw ce
            } catch (http: HttpStatusException) {
                if (!http.isRetryable || attempt + 1 >= maxAttempts) throw http
                lastError = http
                delay(650L * (attempt + 1))
            } catch (e: IOException) {
                lastError = e
                if (attempt + 1 < maxAttempts) delay(600L * (attempt + 1))
            }
        }
        throw lastError ?: IOException("Network request failed")
    }
}

class IptvClient(
    private val transport: IptvHttpTransport = OkHttpIptvTransport(),
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val stalkerClient = StalkerPortalClient(transport)

    fun clearStalkerSession(subscriptionId: String) {
        stalkerClient.clearSession(subscriptionId)
    }

    fun stalkerHeaders(subscriptionId: String): Map<String, String> =
        stalkerClient.headersForSubscription(subscriptionId)

    suspend fun resolveStalkerPlayback(
        subscription: Subscription,
        cmd: String,
        mediaType: String = "itv",
    ): Result<Pair<String, Map<String, String>>> = withContext(Dispatchers.IO) {
        stalkerClient.resolvePlaybackLink(subscription, cmd, mediaType)
    }

    suspend fun syncSubscription(subscription: Subscription): Result<SyncResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                when (subscription.type) {
                    SubscriptionType.XTREAM -> syncXtream(subscription)
                    SubscriptionType.M3U, SubscriptionType.M3U8 -> syncM3u(subscription)
                    SubscriptionType.STALKER -> syncStalker(subscription)
                }
            }
        }

    /**
     * Validates Xtream server URL, credentials, account status, expiry (UTC),
     * connection quota, and allowed output formats via player_api.php.
     */
    suspend fun testXtreamConnection(subscription: Subscription): Result<XtreamAccountInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = subscription.normalizedBaseUrl()
                require(isValidHttpUrl(base)) { "Invalid Xtream server URL (must start with http:// or https://)" }
                require(subscription.username.isNotBlank() && subscription.password.isNotBlank()) {
                    "Username and password are required"
                }
                val userQuery = encQuery(subscription.username.trim())
                val passQuery = encQuery(subscription.password.trim())
                authenticateXtream("$base/player_api.php?username=$userQuery&password=$passQuery")
            }
        }

    suspend fun fetchXtreamSeriesEpisodes(
        subscription: Subscription,
        seriesItem: SeriesItem,
    ): Result<List<Season>> = withContext(Dispatchers.IO) {
        runCatching {
            val remoteId = seriesItem.remoteSeriesId ?: return@runCatching seriesItem.seasons
            val base = subscription.normalizedBaseUrl()
            require(isValidHttpUrl(base)) { "Invalid Xtream server URL" }
            val userQuery = encQuery(subscription.username.trim())
            val passQuery = encQuery(subscription.password.trim())
            val userPath = encPath(subscription.username.trim())
            val passPath = encPath(subscription.password.trim())
            val url = "$base/player_api.php?username=$userQuery&password=$passQuery&action=get_series_info&series_id=${encQuery(remoteId)}"
            val raw = transport.getText(url)
            parseXtreamSeriesInfo(subscription.id, base, userPath, passPath, raw)
        }
    }

    suspend fun fetchXtreamVodInfo(
        subscription: Subscription,
        film: Film,
    ): Result<XtreamVodDetails> = withContext(Dispatchers.IO) {
        runCatching {
            val remoteId = film.remoteVodId ?: throw IptvException(IptvErrorKind.INVALID_URL, "Missing VOD ID")
            val base = subscription.normalizedBaseUrl()
            if (!isValidHttpUrl(base)) throw IptvException(IptvErrorKind.INVALID_URL, "Invalid Xtream server URL")
            val userQuery = encQuery(subscription.username.trim())
            val passQuery = encQuery(subscription.password.trim())
            val url = "$base/player_api.php?username=$userQuery&password=$passQuery&action=get_vod_info&vod_id=${encQuery(remoteId)}"
            val raw = transport.getText(url)
            parseXtreamVodInfo(raw)
        }.recoverCatching { err ->
            val (kind, safeMsg) = classifyIptvError(err, subscription)
            throw IptvException(kind, safeMsg, err)
        }
    }

    internal fun parseXtreamVodInfo(raw: String): XtreamVodDetails {
        ensureNotHtml(raw, "VOD info")
        val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
            ?: throw IptvException(IptvErrorKind.INVALID_RESPONSE, "Invalid VOD info JSON")
        val infoObj = root["info"] as? JsonObject ?: return XtreamVodDetails()
        val plot = infoObj.str("plot")?.ifBlank { null } ?: infoObj.str("description").orEmpty()
        val director = infoObj.str("director").orEmpty()
        val castRaw = infoObj.str("cast") ?: infoObj.str("actors").orEmpty()
        val cast = castRaw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(8)
        val year = infoObj.str("releasedate")?.take(4)?.toIntOrNull()
            ?: infoObj.str("release_date")?.take(4)?.toIntOrNull()
        val durationMin = infoObj.int("duration_secs")?.takeIf { it > 0 }?.let { (it / 60).coerceAtLeast(1) }
            ?: parseDurationMinutes(infoObj.str("duration"))
        val rating = infoObj.double("rating")?.coerceIn(0.0, 10.0)
        val backdrop = (infoObj["backdrop_path"] as? JsonArray)
            ?.firstNotNullOfOrNull { (it as? JsonPrimitive)?.contentOrNull?.takeIf(::isValidHttpUrl) }
            ?: infoObj.str("cover_big")?.takeIf(::isValidHttpUrl)
            ?: infoObj.str("movie_image")?.takeIf(::isValidHttpUrl)
            .orEmpty()
        return XtreamVodDetails(
            plot = plot,
            director = director,
            cast = cast,
            year = year,
            durationMinutes = durationMin,
            rating = rating,
            backdrop = backdrop,
        )
    }

    private suspend fun authenticateXtream(apiBase: String): XtreamAccountInfo {
        val authRaw = transport.getText(apiBase)
        ensureNotHtml(authRaw, "Xtream auth endpoint")
        val authRoot = runCatching { json.parseToJsonElement(authRaw).jsonObject }
            .getOrElse { throw IptvException(IptvErrorKind.INVALID_RESPONSE, "Server returned invalid Xtream JSON") }
        val userInfo = authRoot["user_info"] as? JsonObject
            ?: throw IptvException(IptvErrorKind.AUTH_FAILED, "Authentication failed: missing user_info object")

        if (!isXtreamAuthAccepted(userInfo["auth"])) {
            val msg = userInfo.str("message")?.takeIf { it.isNotBlank() }
            throw IptvException(IptvErrorKind.AUTH_FAILED, msg ?: "Authentication rejected by Xtream server")
        }

        val statusStr = userInfo.str("status").orEmpty().ifBlank { "Active" }
        when {
            statusStr.equals("Expired", true) ->
                throw IptvException(IptvErrorKind.SUBSCRIPTION_EXPIRED, "Subscription status: Expired")
            statusStr.equals("Banned", true) || statusStr.equals("Disabled", true) ->
                throw IptvException(IptvErrorKind.SUBSCRIPTION_DISABLED, "Subscription status: $statusStr")
        }

        val expDateStr = userInfo.str("exp_date")
            ?.takeIf { it.isNotBlank() && !it.equals("null", true) }
            ?.toLongOrNull()
            ?.takeIf { it > 0L }
            ?.let { epochSec ->
                SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.format(Date(epochSec * 1000L))
            }.orEmpty()

        val formats = (userInfo["allowed_output_formats"] as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.lowercase()?.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            .orEmpty()

        val serverInfo = authRoot["server_info"] as? JsonObject
        val protocol = serverInfo?.str("server_protocol").orEmpty()

        return XtreamAccountInfo(
            status = statusStr,
            expiresAt = expDateStr,
            isTrial = userInfo.boolOrIntFlag("is_trial"),
            activeConnections = userInfo.int("active_cons") ?: 0,
            maxConnections = userInfo.int("max_connections") ?: 0,
            allowedOutputFormats = formats,
            serverProtocol = protocol,
        )
    }

    private suspend fun syncXtream(sub: Subscription): SyncResult {
        val base = sub.normalizedBaseUrl()
        require(isValidHttpUrl(base)) { "Invalid Xtream server URL (must start with http:// or https://)" }
        require(sub.username.isNotBlank() && sub.password.isNotBlank()) { "Username and password are required" }

        val userClean = sub.username.trim()
        val passClean = sub.password.trim()
        val userQuery = encQuery(userClean)
        val passQuery = encQuery(passClean)
        val userPath = encPath(userClean)
        val passPath = encPath(passClean)
        val apiBase = "$base/player_api.php?username=$userQuery&password=$passQuery"

        // 1. Authenticate & fetch account metadata
        val account = authenticateXtream(apiBase)
        // Prefer MPEG-TS when explicitly advertised by the server: many Xtream panels 302-redirect
        // .m3u8 live URLs to raw video/mp2t streams, which breaks HlsMediaSource until fallback.
        val primaryLiveExt = when {
            account.allowedOutputFormats.contains("ts") -> "ts"
            account.allowedOutputFormats.contains("m3u8") -> "m3u8"
            else -> "m3u8"
        }
        val fallbackLiveExt = if (primaryLiveExt == "m3u8") "ts" else "m3u8"

        val warnings = mutableListOf<String>()
        var endpointSucceededCount = 0

        // 2. Fetch live categories & channels
        val liveCatNames = runCatching {
            val raw = transport.getText("$apiBase&action=get_live_categories")
            ensureNotHtml(raw, "live categories")
            parseCategoryMap(raw)
        }.getOrElse { emptyMap() }

        val liveChannels = runCatching {
            val raw = transport.getText("$apiBase&action=get_live_streams")
            ensureNotHtml(raw, "live streams")
            parseXtreamLive(
                subId = sub.id,
                base = base,
                userPath = userPath,
                passPath = passPath,
                primaryExt = primaryLiveExt,
                fallbackExt = fallbackLiveExt,
                raw = raw,
                categories = liveCatNames,
            ).also { endpointSucceededCount++ }
        }.getOrElse { err ->
            if (err is CancellationException) throw err
            warnings.add("Live: ${err.message ?: "error"}")
            emptyList()
        }

        // 3. Fetch VOD categories & movies
        val vodCatNames = runCatching {
            val raw = transport.getText("$apiBase&action=get_vod_categories")
            ensureNotHtml(raw, "VOD categories")
            parseCategoryMap(raw)
        }.getOrElse { emptyMap() }

        val movies = runCatching {
            val raw = transport.getText("$apiBase&action=get_vod_streams")
            ensureNotHtml(raw, "VOD streams")
            parseXtreamVod(sub.id, base, userPath, passPath, raw, vodCatNames)
                .also { endpointSucceededCount++ }
        }.getOrElse { err ->
            if (err is CancellationException) throw err
            warnings.add("VOD: ${err.message ?: "error"}")
            emptyList()
        }

        // 4. Fetch series categories & series list
        val seriesCatNames = runCatching {
            val raw = transport.getText("$apiBase&action=get_series_categories")
            ensureNotHtml(raw, "series categories")
            parseCategoryMap(raw)
        }.getOrElse { emptyMap() }

        val seriesList = runCatching {
            val raw = transport.getText("$apiBase&action=get_series")
            ensureNotHtml(raw, "series catalog")
            parseXtreamSeries(sub.id, raw, seriesCatNames)
                .also { endpointSucceededCount++ }
        }.getOrElse { err ->
            if (err is CancellationException) throw err
            warnings.add("Series: ${err.message ?: "error"}")
            emptyList()
        }

        if (endpointSucceededCount == 0 && warnings.isNotEmpty()) {
            throw IptvException(
                IptvErrorKind.HTTP_ERROR,
                "Xtream endpoints failed: ${warnings.joinToString("; ")}",
            )
        }
        if (liveChannels.isEmpty() && movies.isEmpty() && seriesList.isEmpty()) {
            throw IptvException(
                IptvErrorKind.EMPTY_CATALOG,
                "Authenticated successfully, but provider returned no channels, movies, or series",
            )
        }

        val summary = "Synced ${liveChannels.size} live, ${movies.size} movies, ${seriesList.size} series"
        val note = if (warnings.isEmpty()) summary else "$summary (partial: ${warnings.joinToString("; ")})"

        return SyncResult(
            playlist = ImportedPlaylist(
                subscriptionId = sub.id,
                channels = liveChannels,
                movies = movies,
                series = seriesList,
                syncedAt = System.currentTimeMillis(),
            ),
            expiresAt = account.expiresAt.ifBlank { sub.expiresAt },
            statusNote = note,
            warnings = warnings,
            accountInfo = account,
        )
    }

    private suspend fun syncM3u(sub: Subscription): SyncResult {
        val url = sub.normalizedM3uUrl()
        require(isValidHttpUrl(url)) { "Invalid M3U/M3U8 URL (must start with http:// or https://)" }
        val playlist = transport.streamText(url) { reader ->
            M3uParser.parseStream(sub.id, reader)
        }
        return SyncResult(
            playlist = playlist,
            expiresAt = sub.expiresAt,
            statusNote = "Imported ${playlist.channels.size} live, ${playlist.movies.size} movies, ${playlist.series.size} series",
        )
    }

    private suspend fun syncStalker(sub: Subscription): SyncResult =
        stalkerClient.sync(sub)

    internal fun parseXtreamSeriesInfo(
        subId: String,
        base: String,
        userPath: String,
        passPath: String,
        raw: String,
    ): List<Season> {
        ensureNotHtml(raw, "series info")
        val root = json.parseToJsonElement(raw) as? JsonObject ?: return emptyList()
        val episodesElem = root["episodes"] ?: return emptyList()

        return when (episodesElem) {
            is JsonObject -> {
                episodesElem.entries.mapNotNull { (seasonKey, value) ->
                    val sNum = seasonKey.toIntOrNull() ?: return@mapNotNull null
                    val arr = value as? JsonArray ?: return@mapNotNull null
                    val eps = arr.mapIndexedNotNull { idx, elem ->
                        parseSingleEpisode(subId, base, userPath, passPath, idx, elem)
                    }.sortedBy { it.number }
                    if (eps.isEmpty()) null else Season(sNum, eps)
                }.sortedBy { it.number }
            }
            is JsonArray -> {
                val grouped = linkedMapOf<Int, MutableList<Episode>>()
                episodesElem.forEachIndexed { outerIdx, elem ->
                    when (elem) {
                        is JsonArray -> {
                            val sNum = outerIdx + 1
                            elem.forEachIndexed { idx, epElem ->
                                parseSingleEpisode(subId, base, userPath, passPath, idx, epElem)?.let { ep ->
                                    grouped.getOrPut(sNum) { mutableListOf() }.add(ep)
                                }
                            }
                        }
                        is JsonObject -> {
                            val sNum = elem.int("season") ?: 1
                            parseSingleEpisode(subId, base, userPath, passPath, outerIdx, elem)?.let { ep ->
                                grouped.getOrPut(sNum) { mutableListOf() }.add(ep)
                            }
                        }
                        else -> Unit
                    }
                }
                grouped.entries
                    .map { (sNum, eps) -> Season(sNum, eps.sortedBy { it.number }) }
                    .filter { it.episodes.isNotEmpty() }
                    .sortedBy { it.number }
            }
            else -> emptyList()
        }
    }

    private fun parseSingleEpisode(
        subId: String,
        base: String,
        userPath: String,
        passPath: String,
        idx: Int,
        elem: JsonElement,
    ): Episode? {
        val obj = elem as? JsonObject ?: return null
        val epId = obj.str("id") ?: return null
        val ext = sanitizeExtension(obj.str("container_extension"), default = "mp4")
        val title = obj.str("title")?.ifBlank { null } ?: "Episode ${idx + 1}"
        val num = obj.int("episode_num") ?: (idx + 1)
        val infoObj = obj["info"] as? JsonObject
        val durationMin = infoObj?.int("duration_secs")?.takeIf { it > 0 }?.let { (it / 60).coerceAtLeast(1) }
            ?: parseDurationMinutes(infoObj?.str("duration") ?: obj.str("duration"))
            ?: 45
        val directUrl = obj.str("direct_source")?.takeIf { isValidHttpUrl(it) }
        val streamUrl = directUrl ?: "$base/series/$userPath/$passPath/$epId.$ext"
        return Episode(
            id = "${subId}_xep_$epId",
            number = num,
            title = LocalizedText.uniform(title),
            duration = durationMin,
            streamUrl = streamUrl,
        )
    }

    private fun parseStalkerNameMap(raw: String): Map<String, String> {
        val root = json.parseToJsonElement(raw) as? JsonObject ?: return emptyMap()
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

    private fun extractStalkerStreamUrl(cmd: String?, base: String): String? {
        if (cmd.isNullOrBlank()) return null
        val cleaned = cmd.trim()
            .removePrefix("ffmpeg ")
            .removePrefix("ffrt ")
            .removePrefix("ffrt2 ")
            .removePrefix("ffrt3 ")
            .trim()
        if (isValidHttpUrl(cleaned)) return cleaned
        val httpIdx = cleaned.indexOf("http")
        if (httpIdx >= 0) {
            val candidate = cleaned.substring(httpIdx).substringBefore(' ').trim()
            if (isValidHttpUrl(candidate)) return candidate
        }
        return if (cleaned.startsWith("/")) "$base$cleaned".takeIf { isValidHttpUrl(it) } else null
    }

    private fun parseStalkerChannels(
        subId: String,
        base: String,
        raw: String,
        genres: Map<String, String>,
    ): List<Channel> {
        val root = json.parseToJsonElement(raw) as? JsonObject ?: return emptyList()
        val dataArr = ((root["js"] as? JsonObject)?.get("data") as? JsonArray) ?: (root["js"] as? JsonArray) ?: return emptyList()
        val seen = HashSet<String>(dataArr.size)
        return dataArr.mapIndexedNotNull { idx, elem ->
            val obj = elem as? JsonObject ?: return@mapIndexedNotNull null
            val cid = obj.str("id") ?: return@mapIndexedNotNull null
            if (!seen.add(cid)) return@mapIndexedNotNull null
            val name = obj.str("name")?.ifBlank { null } ?: "Channel ${idx + 1}"
            val streamUrl = extractStalkerStreamUrl(obj.str("cmd"), base) ?: return@mapIndexedNotNull null
            val genreId = obj.str("tv_genre_id").orEmpty()
            val group = genres[genreId] ?: "Live TV"
            val logo = obj.str("logo")?.takeIf { isValidHttpUrl(it) }
            Channel(
                id = "${subId}_stch_$cid",
                name = name,
                countryCode = "INT",
                bouquetIds = classifyBouquets(group, name),
                quality = detectQuality(name),
                number = obj.int("number") ?: (idx + 1),
                hue = (abs(name.hashCode()) % 360).toFloat(),
                streamUrl = streamUrl,
                logoUrl = logo,
                groupTitle = group,
                nowPlaying = obj.str("cur_playing")?.takeIf { it.isNotBlank() },
            )
        }
    }

    private fun parseStalkerVod(
        subId: String,
        base: String,
        raw: String,
        categories: Map<String, String>,
    ): List<Film> {
        val root = json.parseToJsonElement(raw) as? JsonObject ?: return emptyList()
        val dataArr = ((root["js"] as? JsonObject)?.get("data") as? JsonArray) ?: (root["js"] as? JsonArray) ?: return emptyList()
        val seen = HashSet<String>(dataArr.size)
        return dataArr.mapIndexedNotNull { idx, elem ->
            val obj = elem as? JsonObject ?: return@mapIndexedNotNull null
            val vid = obj.str("id") ?: return@mapIndexedNotNull null
            if (!seen.add(vid)) return@mapIndexedNotNull null
            val name = obj.str("name")?.ifBlank { null } ?: "Movie ${idx + 1}"
            val streamUrl = extractStalkerStreamUrl(obj.str("cmd"), base) ?: return@mapIndexedNotNull null
            val catId = obj.str("category_id").orEmpty()
            val group = categories[catId] ?: "Movies"
            val poster = obj.str("screenshot_uri")?.takeIf { isValidHttpUrl(it) }.orEmpty()
            val year = obj.str("year")?.take(4)?.toIntOrNull() ?: extractYear(name) ?: 2024
            val rating = obj.double("rating_imdb")?.coerceIn(0.0, 10.0) ?: 7.4
            Film(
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
            )
        }
    }

    private fun parseCategoryMap(raw: String): Map<String, String> {
        val arr = json.parseToJsonElement(raw) as? JsonArray ?: return emptyMap()
        val map = mutableMapOf<String, String>()
        for (item in arr) {
            val obj = item as? JsonObject ?: continue
            val id = obj.str("category_id") ?: continue
            val name = obj.str("category_name") ?: continue
            map[id] = name
        }
        return map
    }

    private fun parseXtreamLive(
        subId: String,
        base: String,
        userPath: String,
        passPath: String,
        primaryExt: String,
        fallbackExt: String,
        raw: String,
        categories: Map<String, String>,
    ): List<Channel> {
        val arr = json.parseToJsonElement(raw) as? JsonArray ?: return emptyList()
        val seen = HashSet<String>(arr.size)
        return arr.mapIndexedNotNull { idx, elem ->
            val obj = elem as? JsonObject ?: return@mapIndexedNotNull null
            val streamId = obj.str("stream_id") ?: return@mapIndexedNotNull null
            if (!seen.add(streamId)) return@mapIndexedNotNull null
            val name = obj.str("name")?.ifBlank { null } ?: "Channel ${idx + 1}"
            val catId = obj.str("category_id").orEmpty()
            val group = categories[catId] ?: "Live TV"
            val logo = obj.str("stream_icon")?.takeIf { isValidHttpUrl(it) }
            val direct = obj.str("direct_source")?.takeIf { isValidHttpUrl(it) }
            val builtPrimary = "$base/live/$userPath/$passPath/$streamId.$primaryExt"
            val builtFallback = "$base/live/$userPath/$passPath/$streamId.$fallbackExt"
            val primaryUrl = direct ?: builtPrimary
            val fallbackUrl = if (direct != null) builtPrimary else builtFallback
            Channel(
                id = "${subId}_xlive_$streamId",
                name = name,
                countryCode = "INT",
                bouquetIds = classifyBouquets(group, name),
                quality = detectQuality(name),
                number = obj.int("num") ?: (idx + 1),
                hue = (abs(name.hashCode()) % 360).toFloat(),
                streamUrl = primaryUrl,
                logoUrl = logo,
                groupTitle = group,
                fallbackStreamUrl = fallbackUrl,
            )
        }
    }

    private fun parseXtreamVod(
        subId: String,
        base: String,
        userPath: String,
        passPath: String,
        raw: String,
        categories: Map<String, String>,
    ): List<Film> {
        val arr = json.parseToJsonElement(raw) as? JsonArray ?: return emptyList()
        val seen = HashSet<String>(arr.size)
        return arr.mapIndexedNotNull { idx, elem ->
            val obj = elem as? JsonObject ?: return@mapIndexedNotNull null
            val streamId = obj.str("stream_id") ?: return@mapIndexedNotNull null
            if (!seen.add(streamId)) return@mapIndexedNotNull null
            val name = obj.str("name")?.ifBlank { null } ?: "Movie ${idx + 1}"
            val ext = sanitizeExtension(obj.str("container_extension"), default = "mp4")
            val catId = obj.str("category_id").orEmpty()
            val group = categories[catId] ?: "Movies"
            val poster = (obj.str("stream_icon") ?: obj.str("cover"))?.takeIf { isValidHttpUrl(it) }.orEmpty()
            val rawRating = obj.double("rating")
                ?: obj.double("rating_5based")?.let { it * 2.0 }
            val rating = (rawRating ?: 7.5).coerceIn(0.0, 10.0)
            val year = obj.str("year")?.take(4)?.toIntOrNull()
                ?: obj.str("release_date")?.take(4)?.toIntOrNull()
                ?: extractYear(name)
                ?: 2024
            val duration = obj.int("duration_secs")?.takeIf { it > 0 }?.let { (it / 60).coerceAtLeast(1) }
                ?: parseDurationMinutes(obj.str("duration"))
                ?: 110
            val synopsis = obj.str("plot")?.ifBlank { null }
                ?: obj.str("description")?.ifBlank { null }
                ?: group
            val direct = obj.str("direct_source")?.takeIf { isValidHttpUrl(it) }
            Film(
                id = "${subId}_xvod_$streamId",
                title = LocalizedText.uniform(name),
                year = year,
                duration = duration,
                rating = rating,
                genreIds = listOf(detectGenre(group, name)),
                synopsis = LocalizedText.uniform(synopsis),
                director = obj.str("director")?.ifBlank { null } ?: group,
                cast = obj.str("cast").orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(5),
                poster = poster,
                backdrop = poster,
                hue = (abs(name.hashCode()) % 360).toFloat(),
                streamUrl = direct ?: "$base/movie/$userPath/$passPath/$streamId.$ext",
                groupTitle = group,
                remoteVodId = streamId,
            )
        }
    }

    private fun parseXtreamSeries(
        subId: String,
        raw: String,
        categories: Map<String, String>,
    ): List<SeriesItem> {
        val arr = json.parseToJsonElement(raw) as? JsonArray ?: return emptyList()
        val seen = HashSet<String>(arr.size)
        return arr.mapIndexedNotNull { idx, elem ->
            val obj = elem as? JsonObject ?: return@mapIndexedNotNull null
            val seriesId = obj.str("series_id") ?: return@mapIndexedNotNull null
            if (!seen.add(seriesId)) return@mapIndexedNotNull null
            val name = obj.str("name")?.ifBlank { null } ?: "Series ${idx + 1}"
            val catId = obj.str("category_id").orEmpty()
            val group = categories[catId] ?: "Series"
            val cover = obj.str("cover")?.takeIf { isValidHttpUrl(it) }.orEmpty()
            val backdrop = (obj["backdrop_path"] as? JsonArray)
                ?.firstNotNullOfOrNull { (it as? JsonPrimitive)?.contentOrNull?.takeIf(::isValidHttpUrl) }
                ?: cover
            val rawRating = obj.double("rating")
                ?: obj.double("rating_5based")?.let { it * 2.0 }
            val rating = (rawRating ?: 8.0).coerceIn(0.0, 10.0)
            val plot = obj.str("plot")?.ifBlank { null } ?: group
            val year = obj.str("releaseDate")?.take(4)?.toIntOrNull()
                ?: obj.str("year")?.take(4)?.toIntOrNull()
                ?: extractYear(name)
                ?: 2024
            SeriesItem(
                id = "${subId}_xser_$seriesId",
                title = LocalizedText.uniform(name),
                year = year,
                rating = rating,
                genreIds = listOf(detectGenre(group, name)),
                synopsis = LocalizedText.uniform(plot),
                creator = obj.str("director")?.ifBlank { null } ?: group,
                cast = obj.str("cast").orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(5),
                poster = cover,
                backdrop = backdrop,
                hue = (abs(name.hashCode()) % 360).toFloat(),
                seasons = emptyList(), // Loaded lazily via fetchXtreamSeriesEpisodes
                remoteSeriesId = seriesId,
                groupTitle = group,
            )
        }
    }

    private fun ensureNotHtml(raw: String, endpointLabel: String) {
        val sample = raw.trimStart().take(128).lowercase()
        if (sample.startsWith("<!doctype") || sample.startsWith("<html")) {
            throw IptvException(
                IptvErrorKind.INVALID_RESPONSE,
                "Server returned an HTML page instead of JSON for $endpointLabel",
            )
        }
    }

    private fun isXtreamAuthAccepted(elem: JsonElement?): Boolean {
        val prim = elem as? JsonPrimitive ?: return false
        prim.booleanOrNull?.let { return it }
        prim.intOrNull?.let { return it != 0 }
        val text = prim.contentOrNull?.trim()?.lowercase() ?: return false
        return text == "1" || text == "true" || text == "yes"
    }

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

    private fun detectGenre(group: String, name: String): String {
        val text = "$group $name".lowercase()
        return when {
            text.contains("action") || text.contains("أكشن") -> "action"
            text.contains("comedy") || text.contains("كوميديا") -> "comedy"
            text.contains("thriller") || text.contains("إثارة") -> "thriller"
            text.contains("sci") || text.contains("خيال") -> "scifi"
            text.contains("romance") || text.contains("رومانسي") -> "romance"
            text.contains("kid") || text.contains("cartoon") || text.contains("أطفال") -> "kids"
            else -> "drama"
        }
    }

    private fun extractYear(title: String): Int? =
        Regex("""\b(19\d{2}|20\d{2})\b""").find(title)?.groupValues?.get(1)?.toIntOrNull()

    private fun parseDurationMinutes(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        if (trimmed.contains(':')) {
            val parts = trimmed.split(':').mapNotNull { it.toIntOrNull() }
            return when (parts.size) {
                3 -> (parts[0] * 60 + parts[1]).coerceAtLeast(1)
                2 -> parts[0].coerceAtLeast(1)
                else -> null
            }
        }
        return trimmed.toIntOrNull()?.takeIf { it > 0 }
    }

    private fun sanitizeExtension(raw: String?, default: String): String {
        val clean = raw.orEmpty().trim().lowercase().trimStart('.')
        return clean.takeIf { it.isNotEmpty() && it.length <= 6 && it.all(Char::isLetterOrDigit) } ?: default
    }

    private fun encQuery(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun encPath(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.int(key: String): Int? =
        (this[key] as? JsonPrimitive)?.let { it.intOrNull ?: it.contentOrNull?.toIntOrNull() }

    private fun JsonObject.double(key: String): Double? =
        (this[key] as? JsonPrimitive)?.let { it.doubleOrNull ?: it.contentOrNull?.toDoubleOrNull() }

    private fun JsonObject.boolOrIntFlag(key: String): Boolean {
        val prim = this[key] as? JsonPrimitive ?: return false
        prim.booleanOrNull?.let { return it }
        prim.intOrNull?.let { return it != 0 }
        val text = prim.contentOrNull?.trim()?.lowercase() ?: return false
        return text == "1" || text == "true" || text == "yes"
    }
}
