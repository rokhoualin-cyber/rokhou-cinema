package com.rokhou.cinema.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rokhou.cinema.model.AppSettings
import com.rokhou.cinema.model.Subscription
import com.rokhou.cinema.model.WatchProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.rokhouDataStore: DataStore<Preferences> by preferencesDataStore(name = "rokhou_cinema_prefs")

class RokhouStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private object Keys {
        val SETTINGS = stringPreferencesKey("settings_json")
        val SUBSCRIPTIONS = stringPreferencesKey("subscriptions_json")
        val FAVORITES = stringPreferencesKey("favorites_json")
        val HISTORY = stringPreferencesKey("history_json")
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
}
