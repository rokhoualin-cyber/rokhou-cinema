package com.rokhou.cinema

import com.rokhou.cinema.data.HttpStatusException
import com.rokhou.cinema.data.IptvErrorKind
import com.rokhou.cinema.data.IptvException
import com.rokhou.cinema.data.IptvHttpTransport
import com.rokhou.cinema.data.StalkerPortalClient
import com.rokhou.cinema.model.Subscription
import com.rokhou.cinema.model.SubscriptionType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.InputStreamReader

class StalkerPortalClientTest {

    private data class RecordedRequest(
        val url: String,
        val headers: Map<String, String>,
    )

    private class FakeTransport(
        private val handler: (url: String, headers: Map<String, String>) -> String,
    ) : IptvHttpTransport {
        val requests = mutableListOf<RecordedRequest>()

        override suspend fun getText(url: String, headers: Map<String, String>): String {
            requests.add(RecordedRequest(url, headers))
            return handler(url, headers)
        }

        override suspend fun <T> streamText(
            url: String,
            headers: Map<String, String>,
            block: (InputStreamReader) -> T,
        ): T = getText(url, headers).byteInputStream().reader().use(block)
    }

    private fun stalkerSub(
        id: String,
        server: String,
        mac: String,
    ) = Subscription(
        id = id,
        name = "Portal $id",
        type = SubscriptionType.STALKER,
        serverUrl = server,
        macAddress = mac,
        isActive = true,
    )

    @Test
    fun sync_discoversPortalPath_authenticates_andPaginatesAllVodAndSeries() = runTest {
        val sub = stalkerSub("sub_a", "http://portal-a.invalid:80", "00:1A:79:AA:BB:01")
        val transport = FakeTransport { url, headers ->
            when {
                url.contains("/portal.php?") -> "<html><body>404</body></html>"
                url.contains("/stalker_portal/server/load.php?") && url.contains("action=handshake") -> {
                    assertTrue(headers["Cookie"].orEmpty().contains("mac=00%3A1A%3A79%3AAA%3ABB%3A01"))
                    assertEquals(StalkerPortalClient.MAG_USER_AGENT, headers["User-Agent"])
                    """{"js":{"token":"TOK_A_1"}}"""
                }
                url.contains("action=get_profile") -> {
                    assertEquals("Bearer TOK_A_1", headers["Authorization"])
                    """{"js":{"status":0,"blocked":"0","expire_billing_date":"2028-05-01 00:00:00"}}"""
                }
                url.contains("type=itv&action=get_genres") ->
                    """{"js":[{"id":"1","title":"Sports"}]}"""
                url.contains("type=itv&action=get_all_channels") ->
                    """{"js":{"data":[{"id":"101","name":"Arena Sport HD","number":"1","tv_genre_id":"1","cmd":"ffrt http://localhost/ch/101"}]}}"""
                url.contains("type=vod&action=get_categories") ->
                    """{"js":[{"id":"10","title":"Action"}]}"""
                url.contains("type=vod&action=get_ordered_list") && url.contains("&p=1&") ->
                    """{"js":{"total_items":5,"max_page_items":2,"data":[{"id":"v1","name":"Movie 1","category_id":"10","cmd":"ffrt http://localhost/vod/1"},{"id":"v2","name":"Movie 2","category_id":"10","cmd":"ffrt http://localhost/vod/2"}]}}"""
                url.contains("type=vod&action=get_ordered_list") && url.contains("&p=2&") ->
                    """{"js":{"total_items":5,"max_page_items":2,"data":[{"id":"v3","name":"Movie 3","category_id":"10","cmd":"ffrt http://localhost/vod/3"},{"id":"v4","name":"Movie 4","category_id":"10","cmd":"ffrt http://localhost/vod/4"}]}}"""
                url.contains("type=vod&action=get_ordered_list") && url.contains("&p=3&") ->
                    """{"js":{"total_items":5,"max_page_items":2,"data":[{"id":"v5","name":"Movie 5","category_id":"10","cmd":"ffrt http://localhost/vod/5"}]}}"""
                url.contains("type=series&action=get_categories") ->
                    """{"js":[{"id":"20","title":"Drama"}]}"""
                url.contains("type=series&action=get_ordered_list") && url.contains("&p=1&") ->
                    """{"js":{"total_items":2,"max_page_items":1,"data":[{"id":"s1","name":"Series 1","category_id":"20"}]}}"""
                url.contains("type=series&action=get_ordered_list") && url.contains("&p=2&") ->
                    """{"js":{"total_items":2,"max_page_items":1,"data":[{"id":"s2","name":"Series 2","category_id":"20"}]}}"""
                else -> error("Unexpected URL: $url")
            }
        }

        val client = StalkerPortalClient(transport)
        val result = client.sync(sub)

        assertEquals("2028-05-01", result.expiresAt)
        assertEquals(1, result.playlist.channels.size)
        assertEquals("ffrt http://localhost/ch/101", result.playlist.channels[0].stalkerCmd)
        assertEquals("sub_a", result.playlist.channels[0].sourceSubscriptionId)
        assertEquals(5, result.playlist.movies.size)
        assertEquals(2, result.playlist.series.size)
        assertTrue(transport.requests.any { it.url.contains("/stalker_portal/server/load.php?") })
    }

    @Test
    fun getProfile_detectsBlockedAndExpiredAccounts() = runTest {
        val sub = stalkerSub("sub_blk", "http://blk.invalid:80", "00:1A:79:AA:BB:02")
        val blockedTransport = FakeTransport { url, _ ->
            when {
                url.contains("action=handshake") -> """{"js":{"token":"TOK_BLK"}}"""
                url.contains("action=get_profile") -> """{"js":{"status":2,"blocked":"1"}}"""
                else -> error("Unexpected URL: $url")
            }
        }
        val err1 = runCatching { StalkerPortalClient(blockedTransport).sync(sub) }.exceptionOrNull()
        assertTrue(err1 is IptvException)
        assertEquals(IptvErrorKind.SUBSCRIPTION_DISABLED, (err1 as IptvException).kind)

        val expiredTransport = FakeTransport { url, _ ->
            when {
                url.contains("action=handshake") -> """{"js":{"token":"TOK_EXP"}}"""
                url.contains("action=get_profile") -> """{"js":{"status":0,"msg":"Account expired"}}"""
                else -> error("Unexpected URL: $url")
            }
        }
        val err2 = runCatching { StalkerPortalClient(expiredTransport).sync(sub) }.exceptionOrNull()
        assertTrue(err2 is IptvException)
        assertEquals(IptvErrorKind.SUBSCRIPTION_EXPIRED, (err2 as IptvException).kind)
    }

    @Test
    fun tokenRenewal_andCreateLink_refreshSessionAutomaticallyOnExpiry() = runTest {
        val sub = stalkerSub("sub_ren", "http://ren.invalid:80", "00:1A:79:AA:BB:03")
        var handshakeCount = 0
        var createLinkCalls = 0
        val transport = FakeTransport { url, headers ->
            when {
                url.contains("action=handshake") -> {
                    handshakeCount++
                    """{"js":{"token":"TOK_$handshakeCount"}}"""
                }
                url.contains("action=get_profile") ->
                    """{"js":{"status":0,"blocked":"0"}}"""
                url.contains("action=create_link") -> {
                    createLinkCalls++
                    if (createLinkCalls == 1) {
                        throw HttpStatusException(401, "Token expired")
                    }
                    assertEquals("Bearer TOK_2", headers["Authorization"])
                    """{"js":{"cmd":"ffmpeg http://cdn.invalid:8080/live/stream_99.ts"}}"""
                }
                else -> error("Unexpected URL: $url")
            }
        }

        val client = StalkerPortalClient(transport)
        val resolved = client.resolvePlaybackLink(sub, "ffrt http://localhost/ch/99", "itv").getOrThrow()
        assertEquals("http://cdn.invalid:8080/live/stream_99.ts", resolved.first)
        assertEquals("Bearer TOK_2", resolved.second["Authorization"])
        assertEquals(2, handshakeCount)
        assertEquals(2, createLinkCalls)
    }

    @Test
    fun sessions_areStrictlyIsolatedBetweenDifferentStalkerSubscriptions() = runTest {
        val sub1 = stalkerSub("sub_1", "http://p1.invalid:80", "00:1A:79:11:11:11")
        val sub2 = stalkerSub("sub_2", "http://p2.invalid:80", "00:1A:79:22:22:22")
        val transport = FakeTransport { url, _ ->
            when {
                url.contains("p1.invalid") && url.contains("action=handshake") -> """{"js":{"token":"TOK_PORTAL_1"}}"""
                url.contains("p2.invalid") && url.contains("action=handshake") -> """{"js":{"token":"TOK_PORTAL_2"}}"""
                url.contains("action=get_profile") -> """{"js":{"status":0,"blocked":"0"}}"""
                url.contains("action=get_genres") -> """{"js":[]}"""
                url.contains("action=get_all_channels") ->
                    """{"js":{"data":[{"id":"1","name":"CH","cmd":"http://stream.invalid/live.ts"}]}}"""
                url.contains("type=vod") || url.contains("type=series") -> """{"js":{"data":[],"total_items":0}}"""
                else -> error("Unexpected URL: $url")
            }
        }

        val client = StalkerPortalClient(transport)
        client.sync(sub1)
        client.sync(sub2)

        val h1 = client.headersForSubscription("sub_1")
        val h2 = client.headersForSubscription("sub_2")
        assertEquals("Bearer TOK_PORTAL_1", h1["Authorization"])
        assertEquals("Bearer TOK_PORTAL_2", h2["Authorization"])
        assertNotEquals(h1["Cookie"], h2["Cookie"])

        client.clearSession("sub_1")
        assertTrue(client.headersForSubscription("sub_1").isEmpty())
        assertEquals("Bearer TOK_PORTAL_2", client.headersForSubscription("sub_2")["Authorization"])
    }
}
