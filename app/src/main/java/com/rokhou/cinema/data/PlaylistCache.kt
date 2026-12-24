package com.rokhou.cinema.data

import android.content.Context
import com.rokhou.cinema.model.ImportedPlaylist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Disk-backed cache for imported playlists so large IPTV catalogs (thousands of entries)
 * do not bloat Jetpack DataStore Preferences or cause main-thread stalls.
 * Writes atomically via temp file + rename to prevent corruption across restarts.
 */
class PlaylistCache(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
    private val dir: File get() = File(context.filesDir, "playlists").apply { if (!exists()) mkdirs() }

    private fun safeFile(subscriptionId: String): File {
        val clean = subscriptionId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(dir, "$clean.json")
    }

    suspend fun save(playlist: ImportedPlaylist) = withContext(Dispatchers.IO) {
        val target = safeFile(playlist.subscriptionId)
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(json.encodeToString(playlist), Charsets.UTF_8)
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
    }

    suspend fun load(subscriptionId: String): ImportedPlaylist? = withContext(Dispatchers.IO) {
        val file = safeFile(subscriptionId)
        if (!file.exists()) return@withContext null
        runCatching {
            json.decodeFromString<ImportedPlaylist>(file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    suspend fun delete(subscriptionId: String) = withContext(Dispatchers.IO) {
        val file = safeFile(subscriptionId)
        if (file.exists()) file.delete()
        val tmp = File(file.parentFile, "${file.name}.tmp")
        if (tmp.exists()) tmp.delete()
    }
}
