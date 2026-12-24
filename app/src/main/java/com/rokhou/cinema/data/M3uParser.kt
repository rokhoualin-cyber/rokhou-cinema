package com.rokhou.cinema.data

import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.model.Episode
import com.rokhou.cinema.model.Film
import com.rokhou.cinema.model.ImportedPlaylist
import com.rokhou.cinema.model.LocalizedText
import com.rokhou.cinema.model.Season
import com.rokhou.cinema.model.SeriesItem
import com.rokhou.cinema.model.isValidHttpUrl
import java.io.BufferedReader
import java.io.Reader
import java.io.StringReader
import kotlin.math.abs

object M3uParser {
    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)\s*=\s*"([^"]*)"""")
    private val seriesPattern = Regex("""(?i)\bS(\d{1,2})\s*E(\d{1,3})\b""")
    private val movieExtensions = listOf(".mp4", ".mkv", ".avi", ".mov", ".wmv")
    private val adultKeywords = listOf("adult", "xxx", "18+", "+18", "porn", "erotic", "nsfw")
    private val sportKeywords = listOf("sport", "bein", "espn", "dazn", "sky sport", "canal+ sport", "rmc sport", "liga", "calcio", "match", "arena", "رياض")
    private val kidsKeywords = listOf("kid", "cartoon", "disney", "nick", "junior", "spacetoon", "mbc 3", "jeunesse", "أطفال", "اطفال", "كرتون")
    private val movieKeywords = listOf("movie", "film", "vod", "cinema", "cinéma", "أفلام", "افلام", "سينما")
    private val newsKeywords = listOf("news", "info", "jazeera", "alarabiya", "cnn", "bbc news", "france 24", "أخبار", "اخبار")
    private val docKeywords = listOf("doc", "national geo", "discovery", "history", "وثائق")
    private val musicKeywords = listOf("music", "mtv", "rotana music", "mélodie", "موسيقى")

    private val countryPrefixes = mapOf(
        "FR" to listOf("FR:", "FR|", "[FR]", "FRANCE"),
        "MA" to listOf("MA:", "MA|", "[MA]", "MAROC", "MOROCCO"),
        "DZ" to listOf("DZ:", "DZ|", "[DZ]", "ALGER", "ALGERIA"),
        "TN" to listOf("TN:", "TN|", "[TN]", "TUNIS"),
        "EG" to listOf("EG:", "EG|", "[EG]", "EGYPT"),
        "SA" to listOf("SA:", "SA|", "[SA]", "KSA", "SAUDI"),
        "AE" to listOf("AE:", "AE|", "[AE]", "UAE", "DUBAI"),
        "QA" to listOf("QA:", "QA|", "[QA]", "QATAR"),
        "ES" to listOf("ES:", "ES|", "[ES]", "SPAIN", "ESP"),
        "IT" to listOf("IT:", "IT|", "[IT]", "ITALY", "ITA"),
        "DE" to listOf("DE:", "DE|", "[DE]", "GERMAN", "DEU"),
        "GB" to listOf("GB:", "UK:", "UK|", "[UK]", "BRITAIN"),
        "TR" to listOf("TR:", "TR|", "[TR]", "TURK"),
        "US" to listOf("US:", "USA:", "US|", "[US]"),
    )

    fun parse(
        subscriptionId: String,
        content: String,
        maxChannels: Int = 5_000,
        maxMovies: Int = 3_000,
        maxSeries: Int = 1_500,
    ): ImportedPlaylist = parseStream(subscriptionId, StringReader(content), maxChannels, maxMovies, maxSeries)

    /**
     * Streaming incremental parser that avoids holding the entire raw playlist file in memory.
     * Automatically classifies entries into Live Channels, Movies/VOD, and Series/Episodes,
     * deduplicates by stream URL, and safely enforces bounded memory limits.
     */
    fun parseStream(
        subscriptionId: String,
        reader: Reader,
        maxChannels: Int = 5_000,
        maxMovies: Int = 3_000,
        maxSeries: Int = 1_500,
    ): ImportedPlaylist {
        val channels = ArrayList<Channel>()
        val movies = ArrayList<Film>()
        val seriesEpisodes = LinkedHashMap<String, MutableList<Pair<Int, Episode>>>()
        val seriesMeta = LinkedHashMap<String, Triple<String, String, String>>() // poster, group, rawTitle
        val seenUrls = HashSet<String>(1024)

        var pendingName: String? = null
        var pendingGroup: String = "General"
        var pendingLogo: String? = null
        var pendingTvgId: String? = null

        val buffered = if (reader is BufferedReader) reader else BufferedReader(reader, 16 * 1024)
        buffered.useLines { lines ->
            for (rawLine in lines) {
                val line = rawLine.trim()
                if (line.isEmpty()) continue
                if (line.startsWith("#EXTINF", ignoreCase = true)) {
                    val attrs = mutableMapOf<String, String>()
                    attrRegex.findAll(line).forEach { match ->
                        attrs[match.groupValues[1].lowercase()] = match.groupValues[2].trim()
                    }
                    val commaIdx = line.lastIndexOf(',')
                    val displayName = if (commaIdx in 0 until line.lastIndex) {
                        line.substring(commaIdx + 1).trim()
                    } else {
                        attrs["tvg-name"].orEmpty()
                    }
                    pendingName = displayName.ifBlank { attrs["tvg-name"]?.ifBlank { null } }
                    pendingGroup = attrs["group-title"].orEmpty().ifBlank { "General" }
                    pendingLogo = attrs["tvg-logo"]?.takeIf { isValidHttpUrl(it) }
                    pendingTvgId = attrs["tvg-id"]?.takeIf { it.isNotBlank() }
                    continue
                }
                if (line.startsWith("#")) continue

                // Stream URL line
                if (!isValidHttpUrl(line)) {
                    pendingName = null
                    continue
                }
                if (!seenUrls.add(line)) {
                    // Duplicate stream URL skipped
                    pendingName = null
                    continue
                }
                val title = pendingName ?: deriveTitleFromUrl(line)
                val group = pendingGroup
                val logo = pendingLogo
                val hue = abs((group.hashCode() * 31 + title.hashCode())) % 360
                val lowerUrl = line.lowercase()
                val lowerGroup = group.lowercase()
                val lowerTitle = title.lowercase()

                val seriesMatch = seriesPattern.find(title)
                val isSeriesEntry = seriesMatch != null ||
                    lowerUrl.contains("/series/") ||
                    lowerGroup.contains("series") ||
                    lowerGroup.contains("مسلسل")

                val isMovieEntry = !isSeriesEntry && (
                    lowerUrl.contains("/movie/") ||
                        movieExtensions.any { ext -> lowerUrl.substringBefore('?').endsWith(ext) } ||
                        ((lowerGroup.contains("vod") || lowerGroup.contains("movie") || lowerGroup.contains("أفلام") || lowerGroup.contains("افلام")) &&
                            !lowerUrl.contains("/live/"))
                    )

                when {
                    isSeriesEntry -> {
                        val seasonNum = seriesMatch?.groupValues?.get(1)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        val epNum = seriesMatch?.groupValues?.get(2)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        val baseTitle = if (seriesMatch != null) {
                            title.substring(0, seriesMatch.range.first).trim(' ', '-', ':', '|')
                                .ifBlank { title }
                        } else {
                            title
                        }
                        val key = baseTitle.lowercase()
                        if (seriesMeta.containsKey(key) || seriesMeta.size < maxSeries) {
                            val list = seriesEpisodes.getOrPut(key) { mutableListOf() }
                            val epId = "${subscriptionId}_ep_${abs((key + seasonNum + "_" + epNum).hashCode())}"
                            list.add(
                                seasonNum to Episode(
                                    id = epId,
                                    number = epNum,
                                    title = LocalizedText.uniform(title),
                                    duration = 45,
                                    streamUrl = line,
                                )
                            )
                            seriesMeta.putIfAbsent(key, Triple(logo.orEmpty(), group, baseTitle))
                        }
                    }

                    isMovieEntry -> {
                        if (movies.size < maxMovies) {
                            val genre = detectGenres(lowerGroup, lowerTitle)
                            movies.add(
                                Film(
                                    id = "${subscriptionId}_mov_${movies.size + 1}_${abs(line.hashCode())}",
                                    title = LocalizedText.uniform(title),
                                    year = extractYear(title) ?: 2024,
                                    duration = 110,
                                    rating = 7.5,
                                    genreIds = genre,
                                    synopsis = LocalizedText.uniform(group),
                                    director = group,
                                    cast = emptyList(),
                                    poster = logo.orEmpty(),
                                    backdrop = logo.orEmpty(),
                                    hue = hue.toFloat(),
                                    streamUrl = line,
                                    groupTitle = group,
                                )
                            )
                        }
                    }

                    else -> {
                        if (channels.size < maxChannels) {
                            val chId = pendingTvgId?.let { "${subscriptionId}_$it" }
                                ?: "${subscriptionId}_ch_${channels.size + 1}"
                            val safeId = if (channels.any { it.id == chId }) "${chId}_${channels.size + 1}" else chId
                            channels.add(
                                Channel(
                                    id = safeId,
                                    name = title,
                                    countryCode = detectCountry(group, title),
                                    bouquetIds = detectBouquets(lowerGroup, lowerTitle),
                                    quality = detectQuality(title, group),
                                    number = channels.size + 1,
                                    hue = hue.toFloat(),
                                    streamUrl = line,
                                    logoUrl = logo,
                                    groupTitle = group,
                                )
                            )
                        }
                    }
                }

                // Reset pending metadata
                pendingName = null
                pendingGroup = "General"
                pendingLogo = null
                pendingTvgId = null
            }
        }

        val seriesList = seriesMeta.entries.mapIndexed { idx, (key, meta) ->
            val (poster, group, displayTitle) = meta
            val groupedSeasons = seriesEpisodes[key].orEmpty()
                .groupBy { it.first }
                .entries
                .sortedBy { it.key }
                .map { (seasonNum, eps) ->
                    Season(
                        number = seasonNum,
                        episodes = eps.map { it.second }.sortedBy { it.number },
                    )
                }
            SeriesItem(
                id = "${subscriptionId}_ser_${idx + 1}_${abs(key.hashCode())}",
                title = LocalizedText.uniform(displayTitle),
                year = extractYear(displayTitle) ?: 2024,
                rating = 8.0,
                genreIds = detectGenres(group.lowercase(), displayTitle.lowercase()),
                synopsis = LocalizedText.uniform(group),
                creator = group,
                cast = emptyList(),
                poster = poster,
                backdrop = poster,
                hue = (abs(displayTitle.hashCode()) % 360).toFloat(),
                seasons = groupedSeasons,
                groupTitle = group,
            )
        }

        return ImportedPlaylist(
            subscriptionId = subscriptionId,
            channels = channels,
            movies = movies,
            series = seriesList,
            syncedAt = System.currentTimeMillis(),
        )
    }

    private fun deriveTitleFromUrl(url: String): String {
        val last = url.substringBefore('?').substringAfterLast('/').ifBlank { "Stream" }
        return last.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').ifBlank { "Stream" }
    }

    private fun extractYear(title: String): Int? {
        val match = Regex("""\b(19\d{2}|20\d{2})\b""").find(title)
        return match?.groupValues?.get(1)?.toIntOrNull()
    }

    private fun detectQuality(title: String, group: String): String {
        val combined = "$title $group".uppercase()
        return when {
            combined.contains("4K") || combined.contains("UHD") -> "4K"
            combined.contains("FHD") || combined.contains("1080") -> "FHD"
            combined.contains("HD") || combined.contains("720") -> "HD"
            else -> "SD"
        }
    }

    private fun detectCountry(group: String, title: String): String {
        val upper = "${group.uppercase()} ${title.uppercase()}"
        for ((code, tokens) in countryPrefixes) {
            if (tokens.any { upper.contains(it) }) return code
        }
        return "INT"
    }

    private fun detectBouquets(lowerGroup: String, lowerTitle: String): List<String> {
        val text = "$lowerGroup $lowerTitle"
        val out = mutableListOf<String>()
        if (adultKeywords.any { text.contains(it) }) out.add("adult")
        if (sportKeywords.any { text.contains(it) }) out.add("sport")
        if (kidsKeywords.any { text.contains(it) }) out.add("kids")
        if (movieKeywords.any { text.contains(it) }) out.add("cinema")
        if (newsKeywords.any { text.contains(it) }) out.add("news")
        if (docKeywords.any { text.contains(it) }) out.add("documentary")
        if (musicKeywords.any { text.contains(it) }) out.add("music")
        if (out.isEmpty()) out.add("entertainment")
        return out
    }

    private fun detectGenres(lowerGroup: String, lowerTitle: String): List<String> {
        val text = "$lowerGroup $lowerTitle"
        val out = mutableListOf<String>()
        if (text.contains("action") || text.contains("أكشن")) out.add("action")
        if (text.contains("drama") || text.contains("دراما")) out.add("drama")
        if (text.contains("comedy") || text.contains("كوميديا")) out.add("comedy")
        if (text.contains("thriller") || text.contains("إثارة")) out.add("thriller")
        if (text.contains("sci") || text.contains("خيال")) out.add("scifi")
        if (text.contains("romance") || text.contains("رومانسي")) out.add("romance")
        if (kidsKeywords.any { text.contains(it) }) out.add("kids")
        if (out.isEmpty()) out.add("drama")
        return out
    }
}
