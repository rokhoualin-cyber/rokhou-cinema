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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.InputStreamReader
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class SyncResult(
    val playlist: ImportedPlaylist,
    val expiresAt: String = "",
    val statusNote: String = "",
)

interface IptvHttpTransport {
    suspend fun getText(url: String, headers: Map<String, String> = emptyMap()): String
    suspend fun <T> streamText(url: String, headers: Map<String, String> = emptyMap(), block: (InputStreamReader) -> T): T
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
    private val userAgent = "ROKHOU-CINEMA/1.1 (Android; IPTV)"

    override suspend fun getText(url: String, headers: Map<String, String>): String =
        executeWithRetry {
            val req = buildRequest(url, headers)
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException("HTTP ${resp.code}: ${resp.message.ifBlank { "Server error" }}")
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
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("HTTP ${resp.code}: ${resp.message.ifBlank { "Server error" }}")
            }
            val body = resp.body ?: throw IOException("Empty stream body")
            InputStreamReader(body.byteStream(), StandardCharsets.UTF_8).use(block)
        }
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

    suspend fun fetchXtreamSeriesEpisodes(
        subscription: Subscription,
        seriesItem: SeriesItem,
    ): Result<List<Season>> = withContext(Dispatchers.IO) {
        runCatching {
            val remoteId = seriesItem.remoteSeriesId ?: return@runCatching seriesItem.seasons
            val base = subscription.normalizedBaseUrl()
            require(isValidHttpUrl(base)) { "Invalid Xtream server URL" }
            val userEnc = enc(subscription.username)
            val passEnc = enc(subscription.password)
            val url = "$base/player_api.php?username=$userEnc&password=$passEnc&action=get_series_info&series_id=${enc(remoteId)}"
            val raw = transport.getText(url)
            val root = json.parseToJsonElement(raw) as? JsonObject ?: return@runCatching seriesItem.seasons
            val episodesObj = root["episodes"] as? JsonObject ?: return@runCatching seriesItem.seasons
            episodesObj.entries
                .mapNotNull { (seasonKey, value) ->
                    val sNum = seasonKey.toIntOrNull() ?: return@mapNotNull null
                    val arr = value as? JsonArray ?: return@mapNotNull null
                    val eps = arr.mapIndexedNotNull { idx, elem ->
                        val obj = elem as? JsonObject ?: return@mapNotNull null
                        val epId = obj.str("id") ?: return@mapNotNull null
                        val ext = obj.str("container_extension")?.ifBlank { "mp4" } ?: "mp4"
                        val title = obj.str("title") ?: "Episode ${idx + 1}"
                        val num = obj.int("episode_num") ?: (idx + 1)
                        val infoObj = obj["info"] as? JsonObject
                        val durationMin = infoObj?.int("duration_secs")?.let { (it / 60).coerceAtLeast(1) } ?: 45
                        Episode(
                            id = "${subscription.id}_xep_$epId",
                            number = num,
                            title = LocalizedText.uniform(title),
                            duration = durationMin,
                            streamUrl = "$base/series/$userEnc/$passEnc/$epId.$ext",
                        )
                    }.sortedBy { it.number }
                    if (eps.isEmpty()) null else Season(sNum, eps)
                }
                .sortedBy { it.number }
        }
    }

    private suspend fun syncXtream(sub: Subscription): SyncResult {
        val base = sub.normalizedBaseUrl()
        require(isValidHttpUrl(base)) { "Invalid Xtream server URL (must start with http:// or https://)" }
        require(sub.username.isNotBlank() && sub.password.isNotBlank()) { "Username and password are required" }

        val userEnc = enc(sub.username.trim())
        val passEnc = enc(sub.password.trim())
        val apiBase = "$base/player_api.php?username=$userEnc&password=$passEnc"

        // 1. Authenticate & fetch expiry
        val authRaw = transport.getText(apiBase)
        val authRoot = runCatching { json.parseToJsonElement(authRaw).jsonObject }
            .getOrElse { throw IOException("Server returned invalid Xtream JSON") }
        val userInfo = authRoot["user_info"] as? JsonObject
            ?: throw IOException("Authentication failed: missing user_info")
        val authFlag = userInfo["auth"]?.jsonPrimitive?.contentOrNull ?: "0"
        if (authFlag == "0") {
            throw IOException("Authentication rejected by Xtream server")
        }
        val statusStr = userInfo.str("status").orEmpty()
        if (statusStr.equals("Expired", true) || statusStr.equals("Banned", true)) {
            throw IOException("Subscription status: $statusStr")
        }
        val expDateStr = userInfo.str("exp_date")?.toLongOrNull()?.takeIf { it > 0 }?.let { epochSec ->
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.format(Date(epochSec * 1000L))
        }.orEmpty()

        // 2. Fetch live categories & streams
        val liveCatNames = runCatching {
            parseCategoryMap(transport.getText("$apiBase&action=get_live_categories"))
        }.getOrDefault(emptyMap())
        val liveChannels = runCatching {
            val raw = transport.getText("$apiBase&action=get_live_streams")
            parseXtreamLive(sub.id, base, userEnc, passEnc, raw, liveCatNames)
        }.getOrDefault(emptyList())

        // 3. Fetch VOD categories & movies
        val vodCatNames = runCatching {
            parseCategoryMap(transport.getText("$apiBase&action=get_vod_categories"))
        }.getOrDefault(emptyMap())
        val movies = runCatching {
            val raw = transport.getText("$apiBase&action=get_vod_streams")
            parseXtreamVod(sub.id, base, userEnc, passEnc, raw, vodCatNames)
        }.getOrDefault(emptyList())

        // 4. Fetch series categories & series catalog
        val seriesCatNames = runCatching {
            parseCategoryMap(transport.getText("$apiBase&action=get_series_categories"))
        }.getOrDefault(emptyMap())
        val seriesList = runCatching {
            val raw = transport.getText("$apiBase&action=get_series")
            parseXtreamSeries(sub.id, raw, seriesCatNames)
        }.getOrDefault(emptyList())

        return SyncResult(
            playlist = ImportedPlaylist(
                subscriptionId = sub.id,
                channels = liveChannels,
                movies = movies,
                series = seriesList,
                syncedAt = System.currentTimeMillis(),
            ),
            expiresAt = expDateStr.ifBlank { sub.expiresAt },
            statusNote = "Synced ${liveChannels.size} live, ${movies.size} movies, ${seriesList.size} series",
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

    private suspend fun syncStalker(sub: Subscription): SyncResult {
        val base = sub.normalizedBaseUrl()
        require(isValidHttpUrl(base)) { "Invalid Stalker portal URL" }
        require(sub.macAddress.isNotBlank()) { "MAC address is required for Stalker Portal" }
        val macEnc = enc(sub.macAddress.trim())
        val handshakeUrl = "$base/portal.php?type=stb&action=handshake&token=&JsHttpRequest=1-xml"
        val baseHeaders = mapOf("Cookie" to "mac=$macEnc; stb_lang=en; timezone=UTC")
        val raw = transport.getText(handshakeUrl, baseHeaders)
        val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
        val token = (root?.get("js") as? JsonObject)?.str("token").orEmpty()
        if (token.isBlank()) {
            throw IOException("Stalker handshake did not return a valid session token")
        }

        val authHeaders = baseHeaders + ("Authorization" to "Bearer $token")

        val genres = runCatching {
            val gRaw = transport.getText(
                "$base/portal.php?type=itv&action=get_genres&JsHttpRequest=1-xml&token=${enc(token)}",
                authHeaders,
            )
            parseStalkerNameMap(gRaw)
        }.getOrDefault(emptyMap())

        val channels = runCatching {
            val cRaw = transport.getText(
                "$base/portal.php?type=itv&action=get_all_channels&JsHttpRequest=1-xml&token=${enc(token)}",
                authHeaders,
            )
            parseStalkerChannels(sub.id, base, cRaw, genres)
        }.getOrDefault(emptyList())

        val vodCategories = runCatching {
            val vcRaw = transport.getText(
                "$base/portal.php?type=vod&action=get_categories&JsHttpRequest=1-xml&token=${enc(token)}",
                authHeaders,
            )
            parseStalkerNameMap(vcRaw)
        }.getOrDefault(emptyMap())

        val movies = runCatching {
            val vRaw = transport.getText(
                "$base/portal.php?type=vod&action=get_ordered_list&sortby=added&p=1&JsHttpRequest=1-xml&token=${enc(token)}",
                authHeaders,
            )
            parseStalkerVod(sub.id, base, vRaw, vodCategories)
        }.getOrDefault(emptyList())

        return SyncResult(
            playlist = ImportedPlaylist(
                subscriptionId = sub.id,
                channels = channels,
                movies = movies,
                series = emptyList(),
                syncedAt = System.currentTimeMillis(),
            ),
            expiresAt = sub.expiresAt,
            statusNote = if (channels.isNotEmpty() || movies.isNotEmpty()) {
                "Stalker synced ${channels.size} live, ${movies.size} movies"
            } else {
                "Stalker handshake verified"
            },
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
            val lowerGroup = group.lowercase()
            val lowerName = name.lowercase()
            val bouquets = buildList {
                if (lowerGroup.contains("adult") || lowerGroup.contains("18+") || lowerGroup.contains("xxx")) add("adult")
                if (lowerGroup.contains("sport") || lowerName.contains("sport") || lowerName.contains("bein")) add("sport")
                if (lowerGroup.contains("kid") || lowerGroup.contains("cartoon") || lowerName.contains("kids")) add("kids")
                if (lowerGroup.contains("news") || lowerGroup.contains("info")) add("news")
                if (lowerGroup.contains("doc")) add("documentary")
                if (lowerGroup.contains("music") || lowerName.contains("music")) add("music")
                if (lowerGroup.contains("movie") || lowerGroup.contains("cinema")) add("cinema")
                if (isEmpty()) add("entertainment")
            }
            val quality = when {
                name.contains("4K", true) || name.contains("UHD", true) -> "4K"
                name.contains("FHD", true) || name.contains("1080", true) -> "FHD"
                name.contains("HD", true) -> "HD"
                else -> "SD"
            }
            Channel(
                id = "${subId}_stch_$cid",
                name = name,
                countryCode = "INT",
                bouquetIds = bouquets,
                quality = quality,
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
            val year = obj.str("year")?.take(4)?.toIntOrNull() ?: 2024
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
        userEnc: String,
        passEnc: String,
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
            val lowerGroup = group.lowercase()
            val lowerName = name.lowercase()
            val bouquets = buildList {
                if (lowerGroup.contains("adult") || lowerGroup.contains("18+") || lowerGroup.contains("xxx")) add("adult")
                if (lowerGroup.contains("sport") || lowerName.contains("sport") || lowerName.contains("bein")) add("sport")
                if (lowerGroup.contains("kid") || lowerGroup.contains("cartoon") || lowerName.contains("kids")) add("kids")
                if (lowerGroup.contains("news") || lowerGroup.contains("info")) add("news")
                if (lowerGroup.contains("doc")) add("documentary")
                if (lowerGroup.contains("music")) add("music")
                if (lowerGroup.contains("movie") || lowerGroup.contains("cinema")) add("cinema")
                if (isEmpty()) add("entertainment")
            }
            val quality = when {
                name.contains("4K", true) || name.contains("UHD", true) -> "4K"
                name.contains("FHD", true) || name.contains("1080", true) -> "FHD"
                name.contains("HD", true) -> "HD"
                else -> "SD"
            }
            Channel(
                id = "${subId}_xlive_$streamId",
                name = name,
                countryCode = "INT",
                bouquetIds = bouquets,
                quality = quality,
                number = obj.int("num") ?: (idx + 1),
                hue = (abs(name.hashCode()) % 360).toFloat(),
                streamUrl = "$base/live/$userEnc/$passEnc/$streamId.m3u8",
                logoUrl = logo,
                groupTitle = group,
            )
        }
    }

    private fun parseXtreamVod(
        subId: String,
        base: String,
        userEnc: String,
        passEnc: String,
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
            val ext = obj.str("container_extension")?.ifBlank { "mp4" } ?: "mp4"
            val catId = obj.str("category_id").orEmpty()
            val group = categories[catId] ?: "Movies"
            val poster = obj.str("stream_icon")?.takeIf { isValidHttpUrl(it) }.orEmpty()
            val rating = obj.double("rating")?.coerceIn(0.0, 10.0) ?: 7.5
            Film(
                id = "${subId}_xvod_$streamId",
                title = LocalizedText.uniform(name),
                year = 2024,
                duration = 110,
                rating = rating,
                genreIds = listOf(if (group.contains("action", true)) "action" else "drama"),
                synopsis = LocalizedText.uniform(group),
                director = group,
                cast = emptyList(),
                poster = poster,
                backdrop = poster,
                hue = (abs(name.hashCode()) % 360).toFloat(),
                streamUrl = "$base/movie/$userEnc/$passEnc/$streamId.$ext",
                groupTitle = group,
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
            val rating = obj.double("rating")?.coerceIn(0.0, 10.0) ?: 8.0
            val plot = obj.str("plot")?.ifBlank { group } ?: group
            val year = obj.str("releaseDate")?.take(4)?.toIntOrNull() ?: 2024
            SeriesItem(
                id = "${subId}_xser_$seriesId",
                title = LocalizedText.uniform(name),
                year = year,
                rating = rating,
                genreIds = listOf("drama"),
                synopsis = LocalizedText.uniform(plot),
                creator = obj.str("director").orEmpty().ifBlank { group },
                cast = obj.str("cast").orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(5),
                poster = cover,
                backdrop = cover,
                hue = (abs(name.hashCode()) % 360).toFloat(),
                seasons = emptyList(), // Loaded lazily via fetchXtreamSeriesEpisodes
                remoteSeriesId = seriesId,
                groupTitle = group,
            )
        }
    }

    private fun enc(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun JsonObject.str(key: String): String? =
        (this[key] as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull

    private fun JsonObject.int(key: String): Int? =
        (this[key] as? kotlinx.serialization.json.JsonPrimitive)?.let { it.intOrNull ?: it.contentOrNull?.toIntOrNull() }

    private fun JsonObject.double(key: String): Double? =
        (this[key] as? kotlinx.serialization.json.JsonPrimitive)?.let { it.doubleOrNull ?: it.contentOrNull?.toDoubleOrNull() }
}
