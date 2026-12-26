package com.rokhou.cinema.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rokhou.cinema.model.AppSettings
import com.rokhou.cinema.model.Subscription
import com.rokhou.cinema.model.UserProfile
import com.rokhou.cinema.model.WatchProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.rokhouDataStore: DataStore<Preferences> by preferencesDataStore(name = "rokhou_cinema_prefs")

class RokhouStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    companion object {
        val defaultProfiles: List<UserProfile> = listOf(
            UserProfile(id = "default", name = "Main", avatarHue = 40f, isKids = false),
            UserProfile(id = "kids", name = "Kids", avatarHue = 195f, isKids = true),
        )
    }

    private object Keys {
        val SETTINGS = stringPreferencesKey("settings_json")
        val SUBSCRIPTIONS = stringPreferencesKey("subscriptions_json")
        val FAVORITES = stringPreferencesKey("favorites_json")
        val HISTORY = stringPreferencesKey("history_json")
        val PROFILES = stringPreferencesKey("profiles_json")
        val RECENT_CHANNELS = stringPreferencesKey("recent_channels_json")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches_json")
        val DEFAULT_SUB_SEEDED = booleanPreferencesKey("default_sub_seeded")
        val DEFAULT_SUB_VERSION = intPreferencesKey("default_sub_version")
    }

    val settingsFlow: Flow<AppSettings> = context.rokhouDataStore.data.map { prefs ->
        val raw = prefs[Keys.SETTINGS]
        if (raw.isNullOrBlank()) AppSettings()
        else runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
    }

    val subscriptionsFlow: Flow<List<Subscription>> = context.rokhouDataStore.data.map { prefs ->
        val raw = prefs[Keys.SUBSCRIPTIONS]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<Subscription>>(raw) }.getOrDefault(emptyList())
    }

    val favoritesFlow: Flow<Set<String>> = context.rokhouDataStore.data.map { prefs ->
        val raw = prefs[Keys.FAVORITES]
        if (raw.isNullOrBlank()) setOf("fr-1", "ma-3", "sa-4")
        else runCatching { json.decodeFromString<Set<String>>(raw) }.getOrDefault(emptySet())
    }

    val historyFlow: Flow<List<WatchProgress>> = context.rokhouDataStore.data.map { prefs ->
        val raw = prefs[Keys.HISTORY]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<WatchProgress>>(raw) }.getOrDefault(emptyList())
    }

    val profilesFlow: Flow<List<UserProfile>> = context.rokhouDataStore.data.map { prefs ->
        val raw = prefs[Keys.PROFILES]
        if (raw.isNullOrBlank()) defaultProfiles
        else runCatching { json.decodeFromString<List<UserProfile>>(raw) }
            .getOrDefault(defaultProfiles)
            .ifEmpty { defaultProfiles }
    }

    val recentChannelsFlow: Flow<List<String>> = context.rokhouDataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENT_CHANNELS]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    val recentSearchesFlow: Flow<List<String>> = context.rokhouDataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENT_SEARCHES]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    val defaultSubSeededFlow: Flow<Boolean> = context.rokhouDataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_SUB_SEEDED] ?: false
    }

    val defaultSubVersionFlow: Flow<Int> = context.rokhouDataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_SUB_VERSION] ?: 0
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.rokhouDataStore.edit { it[Keys.SETTINGS] = json.encodeToString(settings) }
    }

    suspend fun saveSubscriptions(list: List<Subscription>) {
        context.rokhouDataStore.edit { it[Keys.SUBSCRIPTIONS] = json.encodeToString(list) }
    }

    suspend fun saveFavorites(ids: Set<String>) {
        context.rokhouDataStore.edit { it[Keys.FAVORITES] = json.encodeToString(ids) }
    }

    suspend fun saveHistory(list: List<WatchProgress>) {
        context.rokhouDataStore.edit { it[Keys.HISTORY] = json.encodeToString(list) }
    }

    suspend fun saveProfiles(list: List<UserProfile>) {
        context.rokhouDataStore.edit { it[Keys.PROFILES] = json.encodeToString(list) }
    }

    suspend fun saveRecentChannels(ids: List<String>) {
        context.rokhouDataStore.edit { it[Keys.RECENT_CHANNELS] = json.encodeToString(ids.take(20)) }
    }

    suspend fun saveRecentSearches(queries: List<String>) {
        context.rokhouDataStore.edit { it[Keys.RECENT_SEARCHES] = json.encodeToString(queries.take(10)) }
    }

    suspend fun markDefaultSubSeeded(seeded: Boolean = true) {
        context.rokhouDataStore.edit { it[Keys.DEFAULT_SUB_SEEDED] = seeded }
    }

    suspend fun setDefaultSubVersion(version: Int) {
        context.rokhouDataStore.edit {
            it[Keys.DEFAULT_SUB_SEEDED] = true
            it[Keys.DEFAULT_SUB_VERSION] = version
        }
    }

    suspend fun clearLegacySubscriptions() {
        context.rokhouDataStore.edit { it.remove(Keys.SUBSCRIPTIONS) }
    }
}
