package com.rokhou.cinema

import com.rokhou.cinema.data.BackgroundCatalog
import com.rokhou.cinema.data.HttpStatusException
import com.rokhou.cinema.data.IptvClient
import com.rokhou.cinema.data.IptvHttpTransport
import com.rokhou.cinema.data.M3uParser
import com.rokhou.cinema.model.BackgroundSection
import com.rokhou.cinema.model.Subscription
import com.rokhou.cinema.model.SubscriptionType
import com.rokhou.cinema.model.isValidHttpUrl
import com.rokhou.cinema.model.normalizeXtreamServerUrl
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.InputStreamReader
import java.io.StringReader

private class FakeTransport(private val responses: Map<String, String>) : IptvHttpTransport {
    override suspend fun getText(url: String, headers: Map<String, String>): String {
        responses[url]?.let { return it }
        return responses.entries
            .filter { url.startsWith(it.key) }
            .maxByOrNull { it.key.length }
            ?.value
            ?: error("No fake response for $url")
    }

    override suspend fun <T> streamText(
        url: String,
        headers: Map<String, String>,
        block: (InputStreamReader) -> T,
    ): T {
        val text = getText(url, headers)
        return InputStreamReader(text.byteInputStream(Charsets.UTF_8)).use(block)
    }
}

class IptvAndParserTest {

    @Test
    fun `url validation accepts http and https only`() {
        assertTrue(isValidHttpUrl("http://iptv.example.com/live.m3u8"))
        assertTrue(isValidHttpUrl("https://cdn.example.org:8443/get.php?type=m3u"))
        assertFalse(isValidHttpUrl("file:///etc/passwd"))
        assertFalse(isValidHttpUrl("javascript:alert(1)"))
        assertFalse(isValidHttpUrl("http://bad url with spaces"))
        assertFalse(isValidHttpUrl(""))
    }

    @Test
    fun `m3u parser classifies live, vod, series, adult and deduplicates urls`() {
        val m3u = """
            #EXTM3U
            #EXTINF:-1 tvg-id="bein1" tvg-logo="https://img.example.com/b1.png" group-title="Sport FR",FR: Sport One FHD
            http://stream.example.com/live/101.m3u8
            #EXTINF:-1 tvg-id="bein1dup" group-title="Sport FR",Duplicate Sport
            http://stream.example.com/live/101.m3u8
            #EXTINF:-1 group-title="Adult 18+",Night Channel
            http://stream.example.com/live/999.m3u8
            #EXTINF:-1 group-title="VOD Action" tvg-logo="https://img.example.com/m1.jpg",Desert Run 2024
            http://stream.example.com/movie/user/pass/55.mp4
            #EXTINF:-1 group-title="Series Drama",Atlas Nights S01E01
            http://stream.example.com/series/user/pass/1001.mkv
            #EXTINF:-1 group-title="Series Drama",Atlas Nights S01E02
            http://stream.example.com/series/user/pass/1002.mkv
            #EXTINF:-1 group-title="Unsafe",Bad Scheme
            javascript:void(0)
        """.trimIndent()

        val result = M3uParser.parse("sub1", m3u)
        assertEquals(2, result.channels.size)
        assertEquals("FR", result.channels[0].countryCode)
        assertEquals("FHD", result.channels[0].quality)
        assertTrue(result.channels[0].bouquetIds.contains("sport"))
        assertEquals("https://img.example.com/b1.png", result.channels[0].logoUrl)
        assertTrue(result.channels[1].bouquetIds.contains("adult"))

        assertEquals(1, result.movies.size)
        assertEquals("Desert Run 2024", result.movies[0].title.en)
        assertEquals(2024, result.movies[0].year)
        assertEquals("http://stream.example.com/movie/user/pass/55.mp4", result.movies[0].streamUrl)

        assertEquals(1, result.series.size)
        assertEquals("Atlas Nights", result.series[0].title.en)
        assertEquals(1, result.series[0].seasons.size)
        assertEquals(2, result.series[0].seasons[0].episodes.size)
    }

    @Test
    fun `large m3u playlist of 10000 entries parses incrementally under memory cap`() {
        val sb = StringBuilder(1_200_000)
        sb.appendLine("#EXTM3U")
        for (i in 1..10_000) {
            val group = if (i % 5 == 0) "Sport HD" else "Entertainment"
            sb.appendLine("#EXTINF:-1 group-title=\"$group\",Channel $i HD")
            sb.appendLine("http://large.example.com/live/$i.m3u8")
        }
        val startMs = System.currentTimeMillis()
        val parsed = M3uParser.parseStream("big", StringReader(sb.toString()), maxChannels = 5_000)
        val elapsedMs = System.currentTimeMillis() - startMs

        assertEquals(5_000, parsed.channels.size)
        assertTrue("Large parse should complete quickly (took ${elapsedMs}ms)", elapsedMs < 5_000L)
        assertEquals("http://large.example.com/live/1.m3u8", parsed.channels.first().streamUrl)
        assertEquals("http://large.example.com/live/5000.m3u8", parsed.channels.last().streamUrl)
    }

    @Test
    fun `xtream sync authenticates and parses live, vod, series and lazy episodes`() = runTest {
        val base = "http://xtream.example.com"
        val api = "$base/player_api.php?username=alice&password=secret"
        val transport = FakeTransport(
            mapOf(
                "$api&action=get_live_categories" to """[{"category_id":"1","category_name":"Sport HD"}]""",
                "$api&action=get_live_streams" to """[{"num":1,"name":"Arena Sport 4K","stream_id":10,"category_id":"1","stream_icon":"https://img.example.com/a.png"}]""",
                "$api&action=get_vod_categories" to """[{"category_id":"2","category_name":"Action Movies"}]""",
                "$api&action=get_vod_streams" to """[{"name":"Night Chase","stream_id":20,"container_extension":"mp4","category_id":"2","rating":"8.2","stream_icon":"https://img.example.com/v.jpg"}]""",
                "$api&action=get_series_categories" to """[{"category_id":"3","category_name":"Drama"}]""",
                "$api&action=get_series" to """[{"series_id":30,"name":"Harbor","category_id":"3","rating":"8.5","releaseDate":"2023-05-01","cover":"https://img.example.com/s.jpg"}]""",
                "$api&action=get_series_info&series_id=30" to """{"episodes":{"1":[{"id":"301","episode_num":1,"title":"Pilot","container_extension":"mkv","info":{"duration_secs":2700}}]}}""",
                api to """{"user_info":{"auth":1,"status":"Active","exp_date":"1893456000"}}""",
            )
        )
        val client = IptvClient(transport)
        val sub = Subscription("x1", "My Xtream", SubscriptionType.XTREAM, base, "alice", "secret")

        val res = client.syncSubscription(sub)
        assertTrue("Sync failed: ${res.exceptionOrNull()?.stackTraceToString()}", res.isSuccess)
        val sync = res.getOrThrow()
        assertEquals("2030-01-01", sync.expiresAt)
        assertEquals(1, sync.playlist.channels.size)
        assertEquals("$base/live/alice/secret/10.m3u8", sync.playlist.channels[0].streamUrl)
        assertEquals(1, sync.playlist.movies.size)
        assertEquals("$base/movie/alice/secret/20.mp4", sync.playlist.movies[0].streamUrl)
        assertEquals(1, sync.playlist.series.size)

        val epRes = client.fetchXtreamSeriesEpisodes(sub, sync.playlist.series[0])
        assertTrue("Episodes failed: ${epRes.exceptionOrNull()?.stackTraceToString()}", epRes.isSuccess)
        val seasons = epRes.getOrThrow()
        assertEquals(1, seasons.size)
        assertEquals("$base/series/alice/secret/301.mkv", seasons[0].episodes[0].streamUrl)
        assertEquals(45, seasons[0].episodes[0].duration)
    }

    @Test
    fun `xtream sync fails cleanly when auth rejected`() = runTest {
        val base = "http://xtream.example.com"
        val api = "$base/player_api.php?username=bad&password=wrong"
        val transport = FakeTransport(mapOf(api to """{"user_info":{"auth":0,"status":"Disabled"}}"""))
        val client = IptvClient(transport)
        val sub = Subscription("x2", "Bad Xtream", SubscriptionType.XTREAM, base, "bad", "wrong")

        val res = client.syncSubscription(sub)
        assertTrue(res.isFailure)
        assertTrue(res.exceptionOrNull()?.message.orEmpty().contains("rejected", ignoreCase = true))
    }

    @Test
    fun `stalker handshake succeeds with token and fails without token`() = runTest {
        val okClient = IptvClient(
            FakeTransport(
                mapOf(
                    "http://stalker.example.com/portal.php?type=stb&action=handshake" to """{"js":{"token":"TOK123"}}""",
                    "http://stalker.example.com/portal.php?type=stb&action=get_profile" to """{"js":{"status":0,"blocked":"0"}}""",
                    "http://stalker.example.com/portal.php?type=itv&action=get_all_channels" to """{"js":{"data":[{"id":"1","name":"Test HD","cmd":"http://cdn.example.com/1.ts"}]}}""",
                )
            )
        )
        val sub = Subscription("st1", "Stalker", SubscriptionType.STALKER, "http://stalker.example.com", macAddress = "00:1A:79:AA:BB:CC")
        assertTrue(okClient.syncSubscription(sub).isSuccess)

        val badClient = IptvClient(
            FakeTransport(mapOf("http://stalker.example.com/portal.php" to """{"js":{"token":""}}"""))
        )
        assertTrue(badClient.syncSubscription(sub).isFailure)
    }

    @Test
    fun `stalker portal sync parses genres, channels with ffmpeg cmd, and vod movies`() = runTest {
        val base = "http://stalker.example.com"
        val transport = FakeTransport(
            mapOf(
                "$base/portal.php?type=stb&action=handshake" to """{"js":{"token":"TOK999"}}""",
                "$base/portal.php?type=itv&action=get_genres" to """{"js":[{"id":"10","title":"Sports"},{"id":"20","title":"Music"}]}""",
                "$base/portal.php?type=itv&action=get_all_channels" to """{"js":{"data":[
                    {"id":"101","name":"Arena Sport FHD","number":"12","tv_genre_id":"10","cmd":"ffmpeg http://cdn.example.com/live/101.m3u8","cur_playing":"Live Derby"},
                    {"id":"102","name":"Golden Music HD","number":"13","tv_genre_id":"20","cmd":"ffrt http://cdn.example.com/live/102.m3u8"}
                ]}}""",
                "$base/portal.php?type=vod&action=get_categories" to """{"js":[{"id":"5","title":"Action"}]}""",
                "$base/portal.php?type=vod&action=get_ordered_list" to """{"js":{"data":[
                    {"id":"501","name":"Midnight Horizon","category_id":"5","year":"2025","time":"114","rating_imdb":"8.3","cmd":"ffmpeg http://cdn.example.com/vod/501.mp4","description":"Noir heist","director":"K. Mansour","actors":"A. Ali, S. Roy"}
                ]}}""",
            )
        )
        val client = IptvClient(transport)
        val sub = Subscription("st2", "Stalker Full", SubscriptionType.STALKER, base, macAddress = "00:1A:79:11:22:33")
        val res = client.syncSubscription(sub)
        assertTrue("Stalker sync failed: ${res.exceptionOrNull()}", res.isSuccess)
        val playlist = res.getOrThrow().playlist

        assertEquals(2, playlist.channels.size)
        assertEquals("http://cdn.example.com/live/101.m3u8", playlist.channels[0].streamUrl)
        assertEquals("Live Derby", playlist.channels[0].nowPlaying)
        assertTrue(playlist.channels[0].bouquetIds.contains("sport"))
        assertEquals("http://cdn.example.com/live/102.m3u8", playlist.channels[1].streamUrl)
        assertTrue(playlist.channels[1].bouquetIds.contains("music"))

        assertEquals(1, playlist.movies.size)
        assertEquals("Midnight Horizon", playlist.movies[0].title.en)
        assertEquals("http://cdn.example.com/vod/501.mp4", playlist.movies[0].streamUrl)
        assertEquals(2025, playlist.movies[0].year)
    }

    @Test
    fun `background catalog provides 5 unique presets for all 7 themes and 60s non-repeating rotation`() {
        assertEquals(60_000L, BackgroundCatalog.ROTATION_INTERVAL_MS)
        assertEquals(7, BackgroundSection.entries.size)
        val allIds = mutableSetOf<String>()

        BackgroundSection.entries.forEach { section ->
            val presets = BackgroundCatalog.presetsFor(section)
            assertEquals("Section $section should have 5 presets", 5, presets.size)
            presets.forEach { preset ->
                assertTrue("Duplicate preset id ${preset.id}", allIds.add(preset.id))
                assertEquals(section, preset.section)
            }
            for (i in presets.indices) {
                val next = BackgroundCatalog.nextIndex(i, presets.size)
                assertNotEquals("Rotation must not repeat index $i", i, next)
                assertTrue(next in presets.indices)
            }
            val manual = presets[2]
            assertEquals(manual.id, BackgroundCatalog.resolvePreset(section, manual.id, 0).id)
            assertNull(BackgroundCatalog.nextPresetForPreload(section, manual.id, 0))
            assertEquals(presets[1].id, BackgroundCatalog.nextPresetForPreload(section, null, 0)?.id)
            // Fallback on unknown manual ID
            assertEquals(presets[0].id, BackgroundCatalog.resolvePreset(section, "nonexistent", 0).id)
        }
        assertEquals(35, allIds.size)
        assertEquals(BackgroundSection.MUSIC, BackgroundSection.forRoute("music"))
        assertEquals(BackgroundSection.MOVIES, BackgroundSection.forRoute("films"))
        assertEquals(BackgroundSection.LIVE, BackgroundSection.forRoute("live"))
        assertEquals(BackgroundSection.SERIES, BackgroundSection.forRoute("series"))
        assertEquals(BackgroundSection.SPORTS, BackgroundSection.forRoute("sport"))
        assertEquals(BackgroundSection.SETTINGS, BackgroundSection.forRoute("settings"))
    }

    @Test
    fun `subscription dedup keys normalize trailing slashes and casing`() {
        val a = Subscription("1", "A", SubscriptionType.XTREAM, "http://Srv.Example.com/", "User1", "p1")
        val b = Subscription("2", "B", SubscriptionType.XTREAM, "http://srv.example.com", "user1", "p2")
        assertEquals(a.dedupKey(), b.dedupKey())

        val m1 = Subscription("3", "M1", SubscriptionType.M3U, m3uUrl = " https://Example.com/list.m3u ")
        val m2 = Subscription("4", "M2", SubscriptionType.M3U, m3uUrl = "https://example.com/list.m3u")
        assertEquals(m1.dedupKey(), m2.dedupKey())
    }

    @Test
    fun `normalizeXtreamServerUrl strips endpoint paths query fragments and trailing slashes`() {
        assertEquals(
            "http://panel.example.com:8080",
            normalizeXtreamServerUrl("http://panel.example.com:8080/player_api.php?username=a&password=b#frag"),
        )
        assertEquals(
            "https://iptv.example.org",
            normalizeXtreamServerUrl("https://iptv.example.org/get.php?type=m3u_plus"),
        )
        assertEquals(
            "http://tv.example.net",
            normalizeXtreamServerUrl("http://tv.example.net/xmltv.php/"),
        )
        assertEquals(
            "http://tv.example.net",
            normalizeXtreamServerUrl("  http://tv.example.net///  "),
        )
    }

    @Test
    fun `testXtreamConnection parses rich account info and rejects auth false or html`() = runTest {
        val base = "http://xt.example.com:8080"
        val api = "$base/player_api.php?username=bob&password=pw"
        val okClient = IptvClient(
            FakeTransport(
                mapOf(
                    api to """{
                        "user_info": {
                            "auth": 1,
                            "status": "Active",
                            "exp_date": "1893456000",
                            "is_trial": "1",
                            "active_cons": "2",
                            "max_connections": "4",
                            "allowed_output_formats": ["ts"]
                        },
                        "server_info": { "server_protocol": "http" }
                    }"""
                )
            )
        )
        val sub = Subscription("xt1", "XT", SubscriptionType.XTREAM, "$base/player_api.php?foo=bar", "bob", "pw")
        val info = okClient.testXtreamConnection(sub).getOrThrow()
        assertEquals("2030-01-01", info.expiresAt)
        assertTrue(info.isTrial)
        assertEquals(2, info.activeConnections)
        assertEquals(4, info.maxConnections)
        assertEquals(listOf("ts"), info.allowedOutputFormats)

        val falseAuthClient = IptvClient(
            FakeTransport(mapOf(api to """{"user_info":{"auth":false,"status":"Active"}}"""))
        )
        assertTrue(falseAuthClient.testXtreamConnection(sub).isFailure)

        val htmlClient = IptvClient(
            FakeTransport(mapOf(api to "<html><body>502 Bad Gateway</body></html>"))
        )
        val htmlErr = htmlClient.testXtreamConnection(sub)
        assertTrue(htmlErr.isFailure)
        assertTrue(htmlErr.exceptionOrNull()?.message.orEmpty().contains("HTML", ignoreCase = true))
    }

    @Test
    fun `xtream sync respects allowed output formats, direct_source, rich metadata, and partial warnings`() = runTest {
        val base = "http://xt2.example.com"
        val api = "$base/player_api.php?username=u&password=p"
        val transport = object : IptvHttpTransport {
            override suspend fun getText(url: String, headers: Map<String, String>): String {
                return when {
                    url.startsWith("$api&action=get_live_categories") ->
                        """[{"category_id":"1","category_name":"News"}]"""
                    url.startsWith("$api&action=get_live_streams") ->
                        """[
                            {"num":1,"name":"News TS","stream_id":101,"category_id":"1"},
                            {"num":2,"name":"Direct HD","stream_id":102,"category_id":"1","direct_source":"http://direct.cdn/live/102.m3u8"}
                        ]"""
                    url.startsWith("$api&action=get_vod_streams") ->
                        throw HttpStatusException(500, "Server error 500")
                    url.startsWith("$api&action=get_vod_categories") ->
                        """[]"""
                    url.startsWith("$api&action=get_series_categories") ->
                        """[{"category_id":"9","category_name":"Drama"}]"""
                    url.startsWith("$api&action=get_series") ->
                        """[{"series_id":55,"name":"Noir Show","category_id":"9","rating_5based":4.2,"release_date":"2024-03-10","backdrop_path":["https://img.example.com/bd.jpg"]}]"""
                    url == api ->
                        """{"user_info":{"auth":1,"status":"Active","allowed_output_formats":["ts"]}}"""
                    else -> "[]"
                }
            }

            override suspend fun <T> streamText(url: String, headers: Map<String, String>, block: (InputStreamReader) -> T): T {
                return InputStreamReader(getText(url, headers).byteInputStream(Charsets.UTF_8)).use(block)
            }
        }

        val sub = Subscription("xt2", "XT2", SubscriptionType.XTREAM, base, "u", "p")
        val res = IptvClient(transport).syncSubscription(sub).getOrThrow()

        assertEquals(2, res.playlist.channels.size)
        assertEquals("$base/live/u/p/101.ts", res.playlist.channels[0].streamUrl)
        assertEquals("$base/live/u/p/101.m3u8", res.playlist.channels[0].fallbackStreamUrl)
        assertEquals("http://direct.cdn/live/102.m3u8", res.playlist.channels[1].streamUrl)
        assertEquals(1, res.playlist.series.size)
        assertEquals(8.4, res.playlist.series[0].rating, 0.01)
        assertEquals(2024, res.playlist.series[0].year)
        assertEquals("https://img.example.com/bd.jpg", res.playlist.series[0].backdrop)
        assertTrue("Expected warning for VOD 500", res.warnings.isNotEmpty())
    }

    @Test
    fun `xtream series info parses JsonArray episodes and HH MM SS durations`() = runTest {
        val base = "http://xt3.example.com"
        val api = "$base/player_api.php?username=u&password=p"
        val transport = FakeTransport(
            mapOf(
                "$api&action=get_series_info&series_id=77" to """{
                    "episodes": [
                        {"id":"7701","season":1,"episode_num":1,"title":"Opening","container_extension":"mp4","info":{"duration":"01:02:30"}},
                        {"id":"7702","season":2,"episode_num":1,"title":"Return","container_extension":"mkv","direct_source":"http://direct.cdn/ep2.mkv","info":{"duration":"45:00"}}
                    ]
                }"""
            )
        )
        val sub = Subscription("xt3", "XT3", SubscriptionType.XTREAM, base, "u", "p")
        val series = com.rokhou.cinema.model.SeriesItem(
            id = "ser_77",
            title = com.rokhou.cinema.model.LocalizedText("S", "S", "S"),
            year = 2024,
            genreIds = emptyList(),
            rating = 8.0,
            synopsis = com.rokhou.cinema.model.LocalizedText("", "", ""),
            creator = "",
            cast = emptyList(),
            poster = "",
            backdrop = "",
            hue = 0f,
            seasons = emptyList(),
            remoteSeriesId = "77",
        )
        val seasons = IptvClient(transport).fetchXtreamSeriesEpisodes(sub, series).getOrThrow()
        assertEquals(2, seasons.size)
        assertEquals(1, seasons[0].number)
        assertEquals(62, seasons[0].episodes[0].duration)
        assertEquals(2, seasons[1].number)
        assertEquals("http://direct.cdn/ep2.mkv", seasons[1].episodes[0].streamUrl)
        assertEquals(45, seasons[1].episodes[0].duration)
    }

    @Test
    fun `HttpStatusException retryability skips 401 403 404 and retries 429 500 503`() {
        assertFalse(HttpStatusException(401, "Unauthorized").isRetryable)
        assertFalse(HttpStatusException(403, "Forbidden").isRetryable)
        assertFalse(HttpStatusException(404, "Not Found").isRetryable)
        assertTrue(HttpStatusException(429, "Too Many Requests").isRetryable)
        assertTrue(HttpStatusException(500, "Internal Error").isRetryable)
        assertTrue(HttpStatusException(503, "Unavailable").isRetryable)
    }
}
