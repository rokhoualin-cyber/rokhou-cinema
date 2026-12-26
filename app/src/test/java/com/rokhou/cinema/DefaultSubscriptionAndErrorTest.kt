package com.rokhou.cinema

import com.rokhou.cinema.data.DefaultSubscriptionConfig
import com.rokhou.cinema.data.HttpStatusException
import com.rokhou.cinema.data.IptvClient
import com.rokhou.cinema.data.IptvErrorKind
import com.rokhou.cinema.data.IptvException
import com.rokhou.cinema.data.IptvHttpTransport
import com.rokhou.cinema.data.SecureSubscriptionStorage
import com.rokhou.cinema.data.classifyIptvError
import com.rokhou.cinema.model.Subscription
import com.rokhou.cinema.model.SubscriptionType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.test.core.app.ApplicationProvider
import java.io.InputStreamReader
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DefaultSubscriptionAndErrorTest {

    private class MapTransport(
        private val responses: Map<String, String>,
    ) : IptvHttpTransport {
        override suspend fun getText(url: String, headers: Map<String, String>): String {
            return responses.entries.firstOrNull { url.contains(it.key) }?.value
                ?: error("Unexpected URL: $url")
        }

        override suspend fun <T> streamText(
            url: String,
            headers: Map<String, String>,
            block: (InputStreamReader) -> T,
        ): T = getText(url, headers).reader().let { InputStreamReader(it.toString().byteInputStream()).use(block) }
    }

    @Test
    fun defaultSubscription_decodesSilverVpnStalkerCorrectly() {
        val sub = DefaultSubscriptionConfig.createDefaultSubscription()
        assertEquals(DefaultSubscriptionConfig.DEFAULT_SUB_ID, sub.id)
        assertEquals(DefaultSubscriptionConfig.DEFAULT_SUB_NAME, sub.name)
        assertEquals(SubscriptionType.STALKER, sub.type)
        assertTrue(sub.isBuiltIn)
        assertTrue(sub.isActive)
        assertTrue(sub.serverUrl.startsWith("http://"))
        assertTrue(sub.username.isBlank())
        assertTrue(sub.password.isBlank())
        assertTrue(Regex("""^([0-9A-F]{2}:){5}[0-9A-F]{2}$""").matches(sub.macAddress))
        assertEquals(sub.serverUrl, DefaultSubscriptionConfig.createDefaultSubscription().serverUrl)
        assertEquals(sub.macAddress, DefaultSubscriptionConfig.createDefaultSubscription().macAddress)
    }

    @Test
    fun redactSensitive_stripsUrlsMacAddressesPasswordsUsernamesAndTokens() {
        val sub = DefaultSubscriptionConfig.createDefaultSubscription()
        val raw = "Failed connecting to ${sub.serverUrl}/portal.php?mac=${sub.macAddress}&token=secret99 with mac ${sub.macAddress} pass=myPass123"
        val clean = DefaultSubscriptionConfig.redactSensitive(raw, sub)
        assertFalse(clean.contains(sub.macAddress, ignoreCase = true))
        assertFalse(clean.contains("secret99"))
        assertFalse(clean.contains("myPass123"))
        assertTrue(clean.contains("redacted") || clean.contains("***"))
    }

    @Test
    fun classifyIptvError_distinguishesEveryFailureType() {
        val sub = DefaultSubscriptionConfig.createDefaultSubscription()
        assertEquals(IptvErrorKind.DNS_ERROR, classifyIptvError(UnknownHostException("host"), sub).first)
        assertEquals(IptvErrorKind.CONNECTION_REFUSED, classifyIptvError(ConnectException("refused"), sub).first)
        assertEquals(IptvErrorKind.NETWORK_TIMEOUT, classifyIptvError(SocketTimeoutException("timeout"), sub).first)
        assertEquals(IptvErrorKind.AUTH_FAILED, classifyIptvError(HttpStatusException(401, "Unauthorized"), sub).first)
        assertEquals(IptvErrorKind.ACCESS_RESTRICTED, classifyIptvError(HttpStatusException(403, "Forbidden"), sub).first)
        assertEquals(IptvErrorKind.HTTP_ERROR, classifyIptvError(HttpStatusException(502, "Bad Gateway"), sub).first)
        assertEquals(
            IptvErrorKind.SUBSCRIPTION_EXPIRED,
            classifyIptvError(IptvException(IptvErrorKind.SUBSCRIPTION_EXPIRED, "Expired"), sub).first,
        )
        assertEquals(
            IptvErrorKind.SUBSCRIPTION_DISABLED,
            classifyIptvError(IptvException(IptvErrorKind.SUBSCRIPTION_DISABLED, "Banned"), sub).first,
        )
        assertEquals(
            IptvErrorKind.EMPTY_CATALOG,
            classifyIptvError(IptvException(IptvErrorKind.EMPTY_CATALOG, "empty"), sub).first,
        )
    }

    @Test
    fun xtreamAuthRejectedAndExpired_returnDistinctErrorKinds() = runTest {
        val sub = Subscription(
            id = "test",
            name = "Test",
            type = SubscriptionType.XTREAM,
            serverUrl = "http://example.invalid:25461",
            username = "u",
            password = "p",
        )
        val rejectedClient = IptvClient(
            MapTransport(mapOf("player_api.php" to """{"user_info":{"auth":0,"message":"Invalid credentials"}}""")),
        )
        val r1 = rejectedClient.testXtreamConnection(sub)
        assertTrue(r1.isFailure)
        assertEquals(IptvErrorKind.AUTH_FAILED, classifyIptvError(r1.exceptionOrNull()!!, sub).first)

        val expiredClient = IptvClient(
            MapTransport(mapOf("player_api.php" to """{"user_info":{"auth":1,"status":"Expired","exp_date":"1600000000"}}""")),
        )
        val r2 = expiredClient.testXtreamConnection(sub)
        assertTrue(r2.isFailure)
        assertEquals(IptvErrorKind.SUBSCRIPTION_EXPIRED, classifyIptvError(r2.exceptionOrNull()!!, sub).first)
    }

    @Test
    fun parseXtreamVodInfo_extractsMetadata() {
        val client = IptvClient()
        val raw = """
            {
              "info": {
                "plot": "A cinematic thriller.",
                "director": "John Doe",
                "cast": "Alice, Bob, Carol",
                "releasedate": "2024-09-12",
                "duration_secs": 5400,
                "rating": "8.1",
                "backdrop_path": ["https://cdn.example.com/bg.jpg"]
              }
            }
        """.trimIndent()
        val info = client.parseXtreamVodInfo(raw)
        assertEquals("A cinematic thriller.", info.plot)
        assertEquals("John Doe", info.director)
        assertEquals(listOf("Alice", "Bob", "Carol"), info.cast)
        assertEquals(2024, info.year)
        assertEquals(90, info.durationMinutes)
        assertEquals(8.1, info.rating ?: 0.0, 0.01)
        assertEquals("https://cdn.example.com/bg.jpg", info.backdrop)
    }

    @Test
    fun secureSubscriptionStorage_persistsAndSwitchesSubscriptionsAcrossRestart() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val vault = SecureSubscriptionStorage(ctx)
        val def = DefaultSubscriptionConfig.createDefaultSubscription()
        val second = Subscription(
            id = "sub_custom_2",
            name = "Backup IPTV",
            type = SubscriptionType.M3U,
            m3uUrl = "https://example.com/list.m3u",
            isActive = false,
        )
        vault.save(listOf(def, second))

        // Simulate cold restart with a fresh vault instance
        val reloaded = SecureSubscriptionStorage(ctx).load()
        assertEquals(2, reloaded.size)
        assertEquals(def.id, reloaded.first { it.isActive }.id)
        assertEquals(def.serverUrl, reloaded.first { it.id == def.id }.serverUrl)
        assertEquals(second.name, reloaded.first { it.id == second.id }.name)
    }
}
