package com.febri.tv.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.febri.tv.data.model.AppSettings
import com.febri.tv.data.model.AppThemeMode
import com.febri.tv.data.model.EpgProgram
import com.febri.tv.data.model.PlaylistMeta
import com.febri.tv.data.model.PlaylistSourceType
import com.febri.tv.data.model.WatchHistoryEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val Context.settingsDataStore by preferencesDataStore(name = "febri_tv_settings")

class LocalStorage(private val context: Context) {

    private val playlistsDir = File(context.filesDir, "playlists").apply { mkdirs() }
    private val metaFile = File(context.filesDir, "playlists_meta.json")
    private val favoritesFile = File(context.filesDir, "favorites.json")
    private val historyFile = File(context.filesDir, "watch_history.json")
    private val lastChannelFile = File(context.filesDir, "last_channel.txt")
    private val epgCacheFile = File(context.filesDir, "epg_cache.json")

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_REFRESH = booleanPreferencesKey("auto_refresh_on_start")
        val LANDSCAPE_DEFAULT = booleanPreferencesKey("open_player_landscape")
        val SHOW_EPG = booleanPreferencesKey("show_epg_in_player")
        val LOW_BUFFER = booleanPreferencesKey("low_buffer_mode")
        val CUSTOM_EPG_URL = stringPreferencesKey("custom_epg_url")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE] ?: AppThemeMode.DARK.name
        val theme = AppThemeMode.entries.firstOrNull { it.name == themeName } ?: AppThemeMode.DARK
        AppSettings(
            themeMode = theme,
            autoRefreshOnStart = prefs[Keys.AUTO_REFRESH] ?: false,
            openPlayerInLandscape = prefs[Keys.LANDSCAPE_DEFAULT] ?: false,
            showEpgInPlayer = prefs[Keys.SHOW_EPG] ?: true,
            lowBufferMode = prefs[Keys.LOW_BUFFER] ?: false,
            customEpgUrl = prefs[Keys.CUSTOM_EPG_URL].orEmpty()
        )
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.settingsDataStore.edit { prefs ->
            val currentTheme = AppThemeMode.entries.firstOrNull {
                it.name == prefs[Keys.THEME_MODE]
            } ?: AppThemeMode.DARK
            val current = AppSettings(
                themeMode = currentTheme,
                autoRefreshOnStart = prefs[Keys.AUTO_REFRESH] ?: false,
                openPlayerInLandscape = prefs[Keys.LANDSCAPE_DEFAULT] ?: false,
                showEpgInPlayer = prefs[Keys.SHOW_EPG] ?: true,
                lowBufferMode = prefs[Keys.LOW_BUFFER] ?: false,
                customEpgUrl = prefs[Keys.CUSTOM_EPG_URL].orEmpty()
            )
            val updated = transform(current)
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.AUTO_REFRESH] = updated.autoRefreshOnStart
            prefs[Keys.LANDSCAPE_DEFAULT] = updated.openPlayerInLandscape
            prefs[Keys.SHOW_EPG] = updated.showEpgInPlayer
            prefs[Keys.LOW_BUFFER] = updated.lowBufferMode
            prefs[Keys.CUSTOM_EPG_URL] = updated.customEpgUrl
        }
    }

    fun getPlaylistFile(playlistId: String): File = File(playlistsDir, "$playlistId.m3u")

    suspend fun savePlaylistRaw(playlistId: String, content: String) = withContext(Dispatchers.IO) {
        atomicWrite(getPlaylistFile(playlistId), content)
    }

    suspend fun loadPlaylistRaw(playlistId: String): String? = withContext(Dispatchers.IO) {
        val file = getPlaylistFile(playlistId)
        if (file.exists()) file.readText(Charsets.UTF_8) else null
    }

    suspend fun deletePlaylistRaw(playlistId: String) = withContext(Dispatchers.IO) {
        val file = getPlaylistFile(playlistId)
        if (file.exists()) file.delete()
    }

    suspend fun savePlaylistsMeta(items: List<PlaylistMeta>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("sourceType", item.sourceType.name)
                    put("sourceUrl", item.sourceUrl ?: JSONObject.NULL)
                    put("localUri", item.localUri ?: JSONObject.NULL)
                    put("epgUrl", item.epgUrl ?: JSONObject.NULL)
                    put("channelCount", item.channelCount)
                    put("skippedCount", item.skippedCount)
                    put("updatedAtMillis", item.updatedAtMillis)
                }
            )
        }
        atomicWrite(metaFile, arr.toString())
    }

    suspend fun loadPlaylistsMeta(): List<PlaylistMeta> = withContext(Dispatchers.IO) {
        if (!metaFile.exists()) return@withContext emptyList()
        return@withContext try {
            val arr = JSONArray(metaFile.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val type = PlaylistSourceType.entries.firstOrNull {
                        it.name == obj.optString("sourceType")
                    } ?: PlaylistSourceType.URL
                    add(
                        PlaylistMeta(
                            id = obj.getString("id"),
                            name = obj.optString("name", "Playlist"),
                            sourceType = type,
                            sourceUrl = obj.optNullableString("sourceUrl"),
                            localUri = obj.optNullableString("localUri"),
                            epgUrl = obj.optNullableString("epgUrl"),
                            channelCount = obj.optInt("channelCount", 0),
                            skippedCount = obj.optInt("skippedCount", 0),
                            updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun saveFavorites(ids: Set<String>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        atomicWrite(favoritesFile, arr.toString())
    }

    suspend fun loadFavorites(): Set<String> = withContext(Dispatchers.IO) {
        if (!favoritesFile.exists()) return@withContext emptySet()
        return@withContext try {
            val arr = JSONArray(favoritesFile.readText(Charsets.UTF_8))
            buildSet {
                for (i in 0 until arr.length()) {
                    add(arr.getString(i))
                }
            }
        } catch (_: Exception) {
            emptySet()
        }
    }

    suspend fun saveHistory(entries: List<WatchHistoryEntry>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        entries.take(50).forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("channelId", entry.channelId)
                    put("watchedAtMillis", entry.watchedAtMillis)
                }
            )
        }
        atomicWrite(historyFile, arr.toString())
    }

    suspend fun loadHistory(): List<WatchHistoryEntry> = withContext(Dispatchers.IO) {
        if (!historyFile.exists()) return@withContext emptyList()
        return@withContext try {
            val arr = JSONArray(historyFile.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        WatchHistoryEntry(
                            channelId = obj.getString("channelId"),
                            watchedAtMillis = obj.optLong("watchedAtMillis", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun saveLastChannelId(channelId: String?) = withContext(Dispatchers.IO) {
        if (channelId.isNullOrBlank()) {
            if (lastChannelFile.exists()) lastChannelFile.delete()
        } else {
            atomicWrite(lastChannelFile, channelId)
        }
    }

    suspend fun loadLastChannelId(): String? = withContext(Dispatchers.IO) {
        if (!lastChannelFile.exists()) return@withContext null
        lastChannelFile.readText(Charsets.UTF_8).trim().ifBlank { null }
    }

    suspend fun saveEpgCache(epg: Map<String, List<EpgProgram>>) = withContext(Dispatchers.IO) {
        val root = JSONObject()
        epg.forEach { (tvgId, programs) ->
            val arr = JSONArray()
            programs.forEach { p ->
                arr.put(
                    JSONObject().apply {
                        put("title", p.title)
                        put("desc", p.description)
                        put("cat", p.category)
                        put("start", p.startMillis)
                        put("stop", p.stopMillis)
                    }
                )
            }
            root.put(tvgId, arr)
        }
        atomicWrite(epgCacheFile, root.toString())
    }

    suspend fun loadEpgCache(): Map<String, List<EpgProgram>> = withContext(Dispatchers.IO) {
        if (!epgCacheFile.exists()) return@withContext emptyMap()
        return@withContext try {
            val root = JSONObject(epgCacheFile.readText(Charsets.UTF_8))
            val result = mutableMapOf<String, List<EpgProgram>>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val arr = root.getJSONArray(key)
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            EpgProgram(
                                channelTvgId = key,
                                title = obj.optString("title"),
                                description = obj.optString("desc"),
                                category = obj.optString("cat"),
                                startMillis = obj.optLong("start"),
                                stopMillis = obj.optLong("stop")
                            )
                        )
                    }
                }
                if (list.isNotEmpty()) result[key] = list
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun atomicWrite(target: File, content: String) {
        val temp = File(target.parentFile, "${target.name}.tmp")
        temp.writeText(content, Charsets.UTF_8)
        if (!temp.renameTo(target)) {
            target.writeText(content, Charsets.UTF_8)
            temp.delete()
        }
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).ifBlank { null }
    }
}
