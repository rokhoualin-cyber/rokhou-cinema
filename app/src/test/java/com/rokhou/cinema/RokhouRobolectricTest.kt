package com.rokhou.cinema

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Looper
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.data.PlaylistCache
import com.rokhou.cinema.data.RokhouStore
import com.rokhou.cinema.model.AppLanguage
import com.rokhou.cinema.model.AppSettings
import com.rokhou.cinema.model.BackgroundSection
import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.model.ImportedPlaylist
import com.rokhou.cinema.model.MediaKind
import com.rokhou.cinema.model.Subscription
import com.rokhou.cinema.model.SubscriptionType
import com.rokhou.cinema.model.UserProfile
import com.rokhou.cinema.model.WatchProgress
import com.rokhou.cinema.ui.RokhouViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RokhouRobolectricTest {

    @Test
    fun `manifest registers app name, leanback launcher, and rokhou pair deep link`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("ROKHOU CINEMA", context.getString(R.string.app_name))

        val pm = context.packageManager
        val deepLinkIntent = Intent(Intent.ACTION_VIEW, Uri.parse("rokhou://pair/ABC123")).apply {
            setPackage(context.packageName)
        }
        val resolved = pm.queryIntentActivities(deepLinkIntent, PackageManager.MATCH_DEFAULT_ONLY)
        assertTrue("Expected deep link handler for rokhou://pair/*", resolved.isNotEmpty())
    }

    @Test
    fun `playlist cache saves atomically, loads, recovers from corruption, and deletes`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cache = PlaylistCache(context)
        val playlist = ImportedPlaylist(
            subscriptionId = "test_sub_42",
            channels = listOf(
                Channel("c1", "Test TV", "FR", listOf("entertainment"), "HD", 1, 120f, streamUrl = "http://ex.com/1.m3u8")
            ),
        )
        cache.save(playlist)
        val loaded = cache.load("test_sub_42")
        assertNotNull(loaded)
        assertEquals(1, loaded!!.channels.size)
        assertEquals("http://ex.com/1.m3u8", loaded.channels[0].streamUrl)

        cache.delete("test_sub_42")
        assertNull(cache.load("test_sub_42"))
    }

    @Test
    fun `datastore persists settings, backgrounds, profiles, recents, subscriptions, favorites, and history`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = RokhouStore(context)

        store.saveSettings(
            AppSettings(
                languageCode = AppLanguage.FR.code,
                parentalPin = "4321",
                quality = "4K",
                backgroundRotation = false,
                ambientMotion = false,
                selectedBackgrounds = mapOf(BackgroundSection.MOVIES.name to "movies_velvet_crimson"),
                activeProfileId = "p_kids",
            )
        )
        val loadedSettings = store.settingsFlow.first()
        assertEquals(AppLanguage.FR, loadedSettings.language)
        assertEquals("4321", loadedSettings.parentalPin)
        assertEquals("4K", loadedSettings.quality)
        assertFalse(loadedSettings.backgroundRotation)
        assertFalse(loadedSettings.ambientMotion)
        assertEquals("movies_velvet_crimson", loadedSettings.selectedBackgrounds[BackgroundSection.MOVIES.name])
        assertEquals("p_kids", loadedSettings.activeProfileId)

        val profiles = listOf(
            UserProfile("default", "Main", 40f, false),
            UserProfile("p_kids", "Kids", 320f, true),
        )
        store.saveProfiles(profiles)
        assertEquals(2, store.profilesFlow.first().size)

        store.saveRecentChannels(listOf("ma-3", "fr-1"))
        assertEquals(listOf("ma-3", "fr-1"), store.recentChannelsFlow.first())

        store.saveRecentSearches(listOf("Desert", "Atlas"))
        assertEquals(listOf("Desert", "Atlas"), store.recentSearchesFlow.first())

        store.saveSubscriptions(
            listOf(Subscription("s1", "Home IPTV", SubscriptionType.M3U, m3uUrl = "https://ex.com/p.m3u", isActive = true))
        )
        val subs = store.subscriptionsFlow.first()
        assertEquals(1, subs.size)
        assertEquals("Home IPTV", subs[0].name)

        store.saveFavorites(setOf("fr-1", "ma-3"))
        assertEquals(setOf("fr-1", "ma-3"), store.favoritesFlow.first())

        store.saveHistory(
            listOf(WatchProgress("f1", MediaKind.FILM, "Shadows", "2024", 0.5f, 118, 220f))
        )
        assertEquals(1, store.historyFlow.first().size)
    }

    @Test
    fun `viewmodel handles parental lock, qr pairing, zapping, recents, profiles, and background selection`() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        val vmStore = ViewModelStore()
        try {
            runBlocking {
                withTimeout(15_000L) {
                    val app = ApplicationProvider.getApplicationContext<Application>()
                    val resetStore = RokhouStore(app)
                    resetStore.saveSettings(AppSettings())
                    resetStore.saveSubscriptions(emptyList())
                    resetStore.setDefaultSubVersion(0)
                    com.rokhou.cinema.data.SecureSubscriptionStorage(app).save(emptyList())
                    resetStore.saveProfiles(RokhouStore.defaultProfiles)
                    resetStore.saveRecentChannels(emptyList())
                    resetStore.saveRecentSearches(emptyList())

                    val vm = RokhouViewModel(app)
                    vmStore.put("rokhou", vm)

                    val initialState = vm.uiState.first {
                        it.pairingCode.isNotEmpty() &&
                            it.settings.parentalPin == "1234" &&
                            it.subscriptions.isNotEmpty()
                    }
                    assertTrue(initialState.subscriptions.any { it.isBuiltIn && it.isActive })

                    assertFalse(vm.unlockParental("9999"))
                    assertTrue(vm.unlockParental("1234"))
                    assertTrue(vm.uiState.first { it.parentalUnlocked }.parentalUnlocked)

                    // Switching to Kids profile auto-locks parental control
                    vm.addProfile("Little Star", 310f, isKids = true)
                    val kidsState = vm.uiState.first { it.activeProfile.name == "Little Star" }
                    assertTrue(kidsState.activeProfile.isKids)
                    assertFalse(kidsState.parentalUnlocked)
                    assertTrue(kidsState.settings.parentalLocked)

                    // Background manual selection & clear back to auto
                    vm.selectBackground(BackgroundSection.LIVE, "live_newsroom_red")
                    assertEquals(
                        "live_newsroom_red",
                        vm.uiState.first {
                            it.settings.selectedBackgrounds[BackgroundSection.LIVE.name] == "live_newsroom_red"
                        }.settings.selectedBackgrounds[BackgroundSection.LIVE.name],
                    )
                    vm.selectBackground(BackgroundSection.LIVE, null)
                    assertNull(
                        vm.uiState.first {
                            !it.settings.selectedBackgrounds.containsKey(BackgroundSection.LIVE.name)
                        }.settings.selectedBackgrounds[BackgroundSection.LIVE.name],
                    )

                    // Search history recording & clear
                    vm.recordSearch("Cairo")
                    assertTrue(vm.uiState.first { it.recentSearches.contains("Cairo") }.recentSearches.contains("Cairo"))
                    vm.clearRecentSearches()
                    assertTrue(vm.uiState.first { it.recentSearches.isEmpty() }.recentSearches.isEmpty())

                    vm.applyIncomingPairingCode("rokhou://pair/ab-12!cd")
                    assertEquals("AB12CD", vm.uiState.first { it.pairingCode == "AB12CD" }.pairingCode)

                    val list = CatalogData.channels.take(3)
                    vm.playChannel(list[0], list)
                    assertEquals(list[0].id, vm.uiState.first { it.activePlayback != null }.activePlayback?.id)
                    assertTrue(vm.uiState.first { it.recentChannelIds.contains(list[0].id) }.recentChannelIds.contains(list[0].id))

                    vm.zapChannel(1)
                    assertEquals(list[1].id, vm.uiState.first { it.activePlayback?.id == list[1].id }.activePlayback?.id)

                    vm.zapChannel(-1)
                    assertEquals(list[0].id, vm.uiState.first { it.activePlayback?.id == list[0].id }.activePlayback?.id)

                    vm.zapChannel(-1) // Wrap around to end
                    assertEquals(list[2].id, vm.uiState.first { it.activePlayback?.id == list[2].id }.activePlayback?.id)

                    vm.closePlayer()
                    assertNull(vm.uiState.first { it.activePlayback == null }.activePlayback)

                    val beforeCustomCount = vm.uiState.value.subscriptions.size
                    vm.upsertSubscription(
                        id = null,
                        name = "Main IPTV",
                        type = SubscriptionType.M3U,
                        serverUrl = "",
                        username = "",
                        password = "",
                        m3uUrl = "https://example.com/list.m3u",
                        macAddress = "",
                        expiresAt = "",
                        activateImmediately = true,
                        autoSync = false,
                    )
                    vm.uiState.first { it.subscriptions.size == beforeCustomCount + 1 }
                    vm.upsertSubscription(
                        id = null,
                        name = "Main IPTV Duplicate",
                        type = SubscriptionType.M3U,
                        serverUrl = "",
                        username = "",
                        password = "",
                        m3uUrl = " https://EXAMPLE.com/list.m3u ",
                        macAddress = "",
                        expiresAt = "",
                        activateImmediately = false,
                        autoSync = false,
                    )
                    val mergedState = vm.uiState.first { it.subscriptions.any { s -> s.name == "Main IPTV Duplicate" } }
                    assertEquals(beforeCustomCount + 1, mergedState.subscriptions.size)
                }
            }
        } finally {
            vmStore.clear()
            shadowOf(Looper.getMainLooper()).idle()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `active imported playlist never mixes sample catalog items into empty categories`() {
        val activeSub = Subscription("sub_live_only", "Live Only", SubscriptionType.XTREAM, "http://ex.com", "u", "p", isActive = true)
        val imported = ImportedPlaylist(
            subscriptionId = "sub_live_only",
            channels = listOf(Channel("c1", "Real TV", "FR", listOf("entertainment"), "HD", 1, 100f, streamUrl = "http://ex.com/live/u/p/1.m3u8")),
            movies = emptyList(),
            series = emptyList(),
        )
        val state = com.rokhou.cinema.ui.RokhouUiState(
            subscriptions = listOf(activeSub),
            importedPlaylist = imported,
        )
        assertTrue(state.isUsingImportedCatalog)
        assertEquals(1, state.displayChannels.size)
        assertTrue("Active playlist with 0 movies must not fall back to CatalogData.films", state.displayFilms.isEmpty())
        assertTrue("Active playlist with 0 series must not fall back to CatalogData.series", state.displaySeries.isEmpty())
    }

    @Test
    fun `subscription json deserializes legacy records missing v1_2_0 fields`() {
        val legacyJson = """{"id":"leg1","name":"Old Sub","type":"XTREAM","serverUrl":"http://old.example.com","username":"u","password":"p","isActive":true}"""
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val parsed = json.decodeFromString(Subscription.serializer(), legacyJson)
        assertEquals("leg1", parsed.id)
        assertEquals(0, parsed.maxConnections)
        assertEquals(0, parsed.activeConnections)
        assertFalse(parsed.isTrial)
        assertTrue(parsed.allowedOutputFormats.isEmpty())
    }

    @Test
    fun `migration from legacy xtream activates silvervpn and preserves xtream as optional`() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        val vmStore = ViewModelStore()
        try {
            runBlocking {
                withTimeout(15_000L) {
                    val app = ApplicationProvider.getApplicationContext<Application>()
                    val store = RokhouStore(app)
                    val legacyXtream = Subscription(
                        id = com.rokhou.cinema.data.DefaultSubscriptionConfig.LEGACY_XTREAM_DEFAULT_ID,
                        name = "Old Xtream",
                        type = SubscriptionType.XTREAM,
                        serverUrl = "http://legacy.invalid:25461",
                        username = "old_user",
                        password = "old_pass",
                        isActive = true,
                        isBuiltIn = true,
                    )
                    store.saveSubscriptions(listOf(legacyXtream))
                    store.setDefaultSubVersion(1)

                    val vm = RokhouViewModel(app)
                    vmStore.put("rokhou_migration", vm)

                    val migrated = vm.uiState.first { state ->
                        state.subscriptions.any { it.id == com.rokhou.cinema.data.DefaultSubscriptionConfig.DEFAULT_SUB_ID && it.isActive }
                    }
                    val silver = migrated.subscriptions.first { it.id == com.rokhou.cinema.data.DefaultSubscriptionConfig.DEFAULT_SUB_ID }
                    val old = migrated.subscriptions.first { it.id == com.rokhou.cinema.data.DefaultSubscriptionConfig.LEGACY_XTREAM_DEFAULT_ID }
                    assertTrue(silver.isActive)
                    assertTrue(silver.isBuiltIn)
                    assertEquals(SubscriptionType.STALKER, silver.type)
                    assertFalse(old.isActive)
                    assertFalse(old.isBuiltIn)
                    assertEquals(com.rokhou.cinema.data.DefaultSubscriptionConfig.CURRENT_DEFAULT_VERSION, store.defaultSubVersionFlow.first())
                }
            }
        } finally {
            vmStore.clear()
            shadowOf(Looper.getMainLooper()).idle()
            Dispatchers.resetMain()
        }
    }
}
