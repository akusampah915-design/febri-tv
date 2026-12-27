package com.febri.tv.ui.state

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.febri.tv.data.local.LocalStorage
import com.febri.tv.data.model.AppSettings
import com.febri.tv.data.model.AppThemeMode
import com.febri.tv.data.model.Channel
import com.febri.tv.data.model.DefaultCategories
import com.febri.tv.data.model.EpgNowNext
import com.febri.tv.data.model.EpgProgram
import com.febri.tv.data.model.PlaylistMeta
import com.febri.tv.data.model.PlaylistSourceType
import com.febri.tv.data.model.WatchHistoryEntry
import com.febri.tv.data.network.ConnectivityObserver
import com.febri.tv.data.network.NetworkClient
import com.febri.tv.data.parser.M3uParser
import com.febri.tv.data.parser.XmltvParser
import com.febri.tv.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.util.Locale
import java.util.UUID

data class MainUiState(
    val isInitialized: Boolean = false,
    val isBusy: Boolean = false,
    val busyMessage: String = "",
    val playlists: List<PlaylistMeta> = emptyList(),
    val channels: List<Channel> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val history: List<WatchHistoryEntry> = emptyList(),
    val lastChannelId: String? = null,
    val selectedCategory: String = DefaultCategories.ALL,
    val searchQuery: String = "",
    val activeChannelId: String? = null,
    val epgMap: Map<String, List<EpgProgram>> = emptyMap(),
    val epgStatusMessage: String? = null,
    val isConnected: Boolean = true,
    val settings: AppSettings = AppSettings()
) {
    val categories: List<String>
        get() = Formatters.buildCategoryList(channels)

    val categoryCounts: List<Pair<String, Int>>
        get() = Formatters.buildCategoryCounts(channels, favoriteIds)

    val filteredChannels: List<Channel>
        get() {
            val query = searchQuery.trim().lowercase(Locale.ROOT)
            return channels.filter { ch ->
                val catOk = Formatters.matchesCategory(ch, selectedCategory, favoriteIds)
                val queryOk = query.isEmpty() ||
                    ch.displayName.lowercase(Locale.ROOT).contains(query) ||
                    ch.groupTitle.lowercase(Locale.ROOT).contains(query) ||
                    ch.tvgName.lowercase(Locale.ROOT).contains(query)
                catOk && queryOk
            }
        }

    val favoriteChannels: List<Channel>
        get() = channels.filter { it.id in favoriteIds }

    val historyChannels: List<Channel>
        get() {
            val byId = channels.associateBy { it.id }
            return history.mapNotNull { byId[it.channelId] }
        }

    val lastChannel: Channel?
        get() = lastChannelId?.let { id -> channels.firstOrNull { it.id == id } }

    val activeChannel: Channel?
        get() = activeChannelId?.let { id -> channels.firstOrNull { it.id == id } }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val storage = LocalStorage(appContext)
    private val connectivity = ConnectivityObserver(appContext)

    private val _state = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = combine(
        _state,
        storage.settingsFlow,
        connectivity.isConnected
    ) { state, settings, connected ->
        state.copy(settings = settings, isConnected = connected)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MainUiState())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    init {
        connectivity.start()
        loadInitialData()
    }

    override fun onCleared() {
        connectivity.stop()
        super.onCleared()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val playlists = storage.loadPlaylistsMeta()
            val favorites = storage.loadFavorites()
            val history = storage.loadHistory()
            val lastChannelId = storage.loadLastChannelId()
            val epgCache = storage.loadEpgCache()

            val loadedChannels = mutableListOf<Channel>()
            playlists.forEach { meta ->
                val raw = storage.loadPlaylistRaw(meta.id)
                if (!raw.isNullOrBlank()) {
                    val parsed = withContext(Dispatchers.Default) {
                        M3uParser.parse(raw, meta.id)
                    }
                    loadedChannels.addAll(parsed.channels)
                }
            }

            _state.update {
                it.copy(
                    isInitialized = true,
                    playlists = playlists,
                    channels = loadedChannels,
                    favoriteIds = favorites,
                    history = history,
                    lastChannelId = lastChannelId,
                    epgMap = epgCache
                )
            }

            val currentSettings = storage.settingsFlow.first()
            if (currentSettings.autoRefreshOnStart && playlists.isNotEmpty() && _state.value.isConnected) {
                refreshAllPlaylists(silent = true)
            }
        }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: String) {
        _state.update { it.copy(selectedCategory = category) }
    }

    fun openChannel(channel: Channel) {
        val now = System.currentTimeMillis()
        _state.update { current ->
            val newHistory = buildList {
                add(WatchHistoryEntry(channel.id, now))
                addAll(current.history.filterNot { it.channelId == channel.id })
            }.take(50)
            current.copy(
                activeChannelId = channel.id,
                lastChannelId = channel.id,
                history = newHistory
            )
        }
        viewModelScope.launch {
            storage.saveLastChannelId(channel.id)
            storage.saveHistory(_state.value.history)
        }
    }

    fun closePlayer() {
        _state.update { it.copy(activeChannelId = null) }
    }

    fun switchToAdjacentChannel(step: Int) {
        val list = _state.value.filteredChannels.ifEmpty { _state.value.channels }
        if (list.isEmpty()) return
        val currentId = _state.value.activeChannelId
        val idx = if (currentId == null) -1 else list.indexOfFirst { it.id == currentId }
        val nextIdx = when {
            idx < 0 && step >= 0 -> 0
            idx < 0 -> list.lastIndex
            else -> (idx + step + list.size) % list.size
        }
        openChannel(list[nextIdx])
    }

    fun toggleFavorite(channelId: String) {
        val updated = _state.value.favoriteIds.toMutableSet()
        val added = if (channelId in updated) {
            updated.remove(channelId)
            false
        } else {
            updated.add(channelId)
            true
        }
        _state.update { it.copy(favoriteIds = updated) }
        viewModelScope.launch {
            storage.saveFavorites(updated)
            _messages.tryEmit(if (added) "Ditambahkan ke Favorit" else "Dihapus dari Favorit")
        }
    }

    fun clearHistory() {
        _state.update { it.copy(history = emptyList(), lastChannelId = null) }
        viewModelScope.launch {
            storage.saveHistory(emptyList())
            storage.saveLastChannelId(null)
            _messages.tryEmit("Riwayat tontonan dibersihkan")
        }
    }

    fun clearFavorites() {
        _state.update { it.copy(favoriteIds = emptySet()) }
        viewModelScope.launch {
            storage.saveFavorites(emptySet())
            _messages.tryEmit("Daftar favorit dibersihkan")
        }
    }

    fun importPlaylistFromUrl(name: String, url: String, customEpgUrl: String = "") {
        val cleanUrl = url.trim()
        if (!M3uParser.isValidPlaylistUrl(cleanUrl)) {
            _messages.tryEmit("URL playlist harus diawali http:// atau https://")
            return
        }
        if (!uiState.value.isConnected) {
            _messages.tryEmit("Tidak ada koneksi internet untuk mengunduh playlist")
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, busyMessage = "Mengunduh playlist...") }
            try {
                val raw = NetworkClient.downloadText(cleanUrl)
                val playlistId = "pl_${UUID.randomUUID().toString().take(8)}"
                val parsed = withContext(Dispatchers.Default) {
                    M3uParser.parse(raw, playlistId)
                }
                if (parsed.channels.isEmpty()) {
                    _messages.tryEmit("Tidak ditemukan URL streaming valid di dalam playlist ini")
                    return@launch
                }

                val resolvedName = name.trim().ifBlank { derivePlaylistName(cleanUrl) }
                val epgCandidate = customEpgUrl.trim().ifBlank { parsed.epgUrls.firstOrNull().orEmpty() }
                val meta = PlaylistMeta(
                    id = playlistId,
                    name = resolvedName,
                    sourceType = PlaylistSourceType.URL,
                    sourceUrl = cleanUrl,
                    epgUrl = epgCandidate.ifBlank { null },
                    channelCount = parsed.channels.size,
                    skippedCount = parsed.skippedCount,
                    updatedAtMillis = System.currentTimeMillis()
                )

                storage.savePlaylistRaw(playlistId, raw)
                val newPlaylists = _state.value.playlists + meta
                storage.savePlaylistsMeta(newPlaylists)

                val newChannels = _state.value.channels + parsed.channels
                _state.update {
                    it.copy(
                        playlists = newPlaylists,
                        channels = newChannels
                    )
                }

                val skipNote = if (parsed.skippedCount > 0) " (${parsed.skippedCount} dilewati)" else ""
                _messages.tryEmit("Berhasil memuat ${parsed.channels.size} channel$skipNote")

                if (epgCandidate.isNotBlank()) {
                    refreshEpgFromUrl(epgCandidate)
                }
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Gagal mengimpor playlist dari URL")
            } finally {
                _state.update { it.copy(isBusy = false, busyMessage = "") }
            }
        }
    }

    fun importPlaylistFromLocalUri(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, busyMessage = "Membaca file playlist...") }
            try {
                try {
                    appContext.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                    // Sebagian provider tidak mengizinkan persistable permission; salinan lokal tetap disimpan
                }

                val displayName = resolveDocumentName(uri) ?: "Playlist Lokal"
                val raw = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: throw IllegalStateException("Tidak dapat membuka file yang dipilih")
                }

                val playlistId = "pl_${UUID.randomUUID().toString().take(8)}"
                val parsed = withContext(Dispatchers.Default) {
                    M3uParser.parse(raw, playlistId)
                }
                if (parsed.channels.isEmpty()) {
                    _messages.tryEmit("File tidak berisi channel streaming M3U/M3U8 yang valid")
                    return@launch
                }

                val epgCandidate = parsed.epgUrls.firstOrNull().orEmpty()
                val meta = PlaylistMeta(
                    id = playlistId,
                    name = displayName.substringBeforeLast("."),
                    sourceType = PlaylistSourceType.LOCAL_FILE,
                    localUri = uri.toString(),
                    epgUrl = epgCandidate.ifBlank { null },
                    channelCount = parsed.channels.size,
                    skippedCount = parsed.skippedCount,
                    updatedAtMillis = System.currentTimeMillis()
                )

                storage.savePlaylistRaw(playlistId, raw)
                val newPlaylists = _state.value.playlists + meta
                storage.savePlaylistsMeta(newPlaylists)

                _state.update {
                    it.copy(
                        playlists = newPlaylists,
                        channels = it.channels + parsed.channels
                    )
                }

                val skipNote = if (parsed.skippedCount > 0) " (${parsed.skippedCount} dilewati)" else ""
                _messages.tryEmit("File disimpan: ${parsed.channels.size} channel$skipNote")

                if (epgCandidate.isNotBlank() && uiState.value.isConnected) {
                    refreshEpgFromUrl(epgCandidate)
                }
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Gagal membaca file playlist")
            } finally {
                _state.update { it.copy(isBusy = false, busyMessage = "") }
            }
        }
    }

    fun exportPlaylistToUri(playlist: PlaylistMeta, targetUri: Uri) {
        viewModelScope.launch {
            try {
                val raw = storage.loadPlaylistRaw(playlist.id)
                    ?: throw IllegalStateException("Salinan playlist tidak ditemukan")
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(targetUri)?.use { out ->
                        out.write(raw.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Tidak dapat menyimpan file ke lokasi tujuan")
                }
                _messages.tryEmit("Playlist \"${playlist.name}\" berhasil diunduh")
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Gagal menyimpan file playlist")
            }
        }
    }

    fun refreshPlaylist(playlist: PlaylistMeta) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, busyMessage = "Memperbarui ${playlist.name}...") }
            try {
                val raw = when (playlist.sourceType) {
                    PlaylistSourceType.URL -> {
                        val url = playlist.sourceUrl
                            ?: throw IllegalStateException("URL sumber playlist kosong")
                        if (!uiState.value.isConnected) {
                            throw IllegalStateException("Tidak ada koneksi internet")
                        }
                        NetworkClient.downloadText(url)
                    }
                    PlaylistSourceType.LOCAL_FILE -> {
                        val uriString = playlist.localUri
                            ?: throw IllegalStateException("File sumber tidak tersedia")
                        withContext(Dispatchers.IO) {
                            appContext.contentResolver.openInputStream(Uri.parse(uriString))?.use { input ->
                                input.bufferedReader(Charsets.UTF_8).readText()
                            } ?: throw IllegalStateException("Izin baca file lokal berakhir. Impor ulang file.")
                        }
                    }
                }

                val parsed = withContext(Dispatchers.Default) {
                    M3uParser.parse(raw, playlist.id)
                }
                if (parsed.channels.isEmpty()) {
                    _messages.tryEmit("Playlist kosong setelah diperbarui; data lama dipertahankan")
                    return@launch
                }

                storage.savePlaylistRaw(playlist.id, raw)
                val updatedMeta = playlist.copy(
                    epgUrl = playlist.epgUrl ?: parsed.epgUrls.firstOrNull(),
                    channelCount = parsed.channels.size,
                    skippedCount = parsed.skippedCount,
                    updatedAtMillis = System.currentTimeMillis()
                )
                val newPlaylists = _state.value.playlists.map {
                    if (it.id == playlist.id) updatedMeta else it
                }
                storage.savePlaylistsMeta(newPlaylists)

                val remainingChannels = _state.value.channels.filterNot { it.playlistId == playlist.id }
                _state.update {
                    it.copy(
                        playlists = newPlaylists,
                        channels = remainingChannels + parsed.channels
                    )
                }
                _messages.tryEmit("\"${playlist.name}\" diperbarui: ${parsed.channels.size} channel")
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Gagal memperbarui playlist")
            } finally {
                _state.update { it.copy(isBusy = false, busyMessage = "") }
            }
        }
    }

    fun refreshAllPlaylists(silent: Boolean = false) {
        val current = _state.value.playlists
        if (current.isEmpty()) {
            if (!silent) _messages.tryEmit("Belum ada playlist untuk diperbarui")
            return
        }
        viewModelScope.launch {
            var successCount = 0
            _state.update { it.copy(isBusy = true, busyMessage = "Memperbarui semua playlist...") }
            try {
                val updatedList = mutableListOf<PlaylistMeta>()
                val allChannels = mutableListOf<Channel>()

                for (pl in current) {
                    try {
                        val raw = when (pl.sourceType) {
                            PlaylistSourceType.URL -> {
                                val url = pl.sourceUrl ?: throw IllegalStateException("URL kosong")
                                NetworkClient.downloadText(url)
                            }
                            PlaylistSourceType.LOCAL_FILE -> {
                                val uri = pl.localUri ?: throw IllegalStateException("URI kosong")
                                withContext(Dispatchers.IO) {
                                    appContext.contentResolver.openInputStream(Uri.parse(uri))?.use {
                                        it.bufferedReader(Charsets.UTF_8).readText()
                                    } ?: throw IllegalStateException("File lokal tidak dapat diakses")
                                }
                            }
                        }
                        val parsed = withContext(Dispatchers.Default) { M3uParser.parse(raw, pl.id) }
                        if (parsed.channels.isNotEmpty()) {
                            storage.savePlaylistRaw(pl.id, raw)
                            updatedList.add(
                                pl.copy(
                                    channelCount = parsed.channels.size,
                                    skippedCount = parsed.skippedCount,
                                    epgUrl = pl.epgUrl ?: parsed.epgUrls.firstOrNull(),
                                    updatedAtMillis = System.currentTimeMillis()
                                )
                            )
                            allChannels.addAll(parsed.channels)
                            successCount++
                        } else {
                            updatedList.add(pl)
                            allChannels.addAll(_state.value.channels.filter { it.playlistId == pl.id })
                        }
                    } catch (_: Exception) {
                        updatedList.add(pl)
                        allChannels.addAll(_state.value.channels.filter { it.playlistId == pl.id })
                    }
                }

                storage.savePlaylistsMeta(updatedList)
                _state.update {
                    it.copy(
                        playlists = updatedList,
                        channels = allChannels
                    )
                }
                if (!silent) {
                    _messages.tryEmit("$successCount dari ${current.size} playlist berhasil diperbarui")
                }
            } finally {
                _state.update { it.copy(isBusy = false, busyMessage = "") }
            }
        }
    }

    fun deletePlaylist(playlist: PlaylistMeta) {
        viewModelScope.launch {
            storage.deletePlaylistRaw(playlist.id)
            val newPlaylists = _state.value.playlists.filterNot { it.id == playlist.id }
            val newChannels = _state.value.channels.filterNot { it.playlistId == playlist.id }
            val validIds = newChannels.mapTo(mutableSetOf()) { it.id }
            val newFavorites = _state.value.favoriteIds.intersect(validIds)
            val newHistory = _state.value.history.filter { it.channelId in validIds }
            val newLast = _state.value.lastChannelId?.takeIf { it in validIds }
            val newActive = _state.value.activeChannelId?.takeIf { it in validIds }

            storage.savePlaylistsMeta(newPlaylists)
            storage.saveFavorites(newFavorites)
            storage.saveHistory(newHistory)
            storage.saveLastChannelId(newLast)

            _state.update {
                it.copy(
                    playlists = newPlaylists,
                    channels = newChannels,
                    favoriteIds = newFavorites,
                    history = newHistory,
                    lastChannelId = newLast,
                    activeChannelId = newActive
                )
            }
            _messages.tryEmit("Playlist \"${playlist.name}\" dihapus")
        }
    }

    fun refreshEpgFromUrl(epgUrl: String) {
        val cleanUrl = epgUrl.trim()
        if (!M3uParser.isValidPlaylistUrl(cleanUrl)) {
            _messages.tryEmit("URL EPG harus diawali http:// atau https://")
            return
        }
        val tvgIds = _state.value.channels
            .map { it.tvgId.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        if (tvgIds.isEmpty()) {
            _state.update {
                it.copy(epgStatusMessage = "Playlist belum memiliki atribut tvg-id untuk dicocokkan dengan EPG.")
            }
            _messages.tryEmit("Belum ada channel dengan tvg-id di playlist")
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(epgStatusMessage = "Memuat jadwal EPG...") }
            try {
                val parsed = NetworkClient.streamResponse(cleanUrl) { inputStream ->
                    XmltvParser.parse(inputStream, tvgIds)
                }
                storage.saveEpgCache(parsed)
                storage.updateSettings { it.copy(customEpgUrl = cleanUrl) }
                val matchedCount = parsed.size
                _state.update {
                    it.copy(
                        epgMap = parsed,
                        epgStatusMessage = if (matchedCount > 0) {
                            "Jadwal EPG dimuat untuk $matchedCount channel."
                        } else {
                            "Tidak ada jadwal EPG yang cocok dengan tvg-id di playlist."
                        }
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(epgStatusMessage = e.message ?: "Gagal memuat EPG.")
                }
            }
        }
    }

    fun importEpgFromLocalUri(uri: Uri) {
        val tvgIds = _state.value.channels
            .map { it.tvgId.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        if (tvgIds.isEmpty()) {
            _messages.tryEmit("Belum ada channel dengan tvg-id di playlist")
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(epgStatusMessage = "Membaca file EPG...") }
            try {
                val parsed = withContext(Dispatchers.IO) {
                    val bytes = appContext.contentResolver.openInputStream(uri)?.use {
                        it.readBytes()
                    } ?: throw IllegalStateException("Tidak dapat membuka file EPG")
                    XmltvParser.parse(ByteArrayInputStream(bytes), tvgIds)
                }
                storage.saveEpgCache(parsed)
                _state.update {
                    it.copy(
                        epgMap = parsed,
                        epgStatusMessage = "File EPG dimuat untuk ${parsed.size} channel."
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(epgStatusMessage = e.message ?: "Gagal membaca file EPG.")
                }
            }
        }
    }

    fun getNowNext(channel: Channel, nowMillis: Long = System.currentTimeMillis()): EpgNowNext {
        val key = channel.tvgId.trim().lowercase(Locale.ROOT)
        if (key.isEmpty()) return EpgNowNext()
        val programs = _state.value.epgMap[key] ?: return EpgNowNext()
        val current = programs.firstOrNull { nowMillis in it.startMillis until it.stopMillis }
        val next = if (current != null) {
            programs.firstOrNull { it.startMillis >= current.stopMillis }
        } else {
            programs.firstOrNull { it.startMillis > nowMillis }
        }
        return EpgNowNext(current = current, next = next)
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(themeMode = mode) }
        }
    }

    fun setAutoRefreshOnStart(enabled: Boolean) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(autoRefreshOnStart = enabled) }
        }
    }

    fun setOpenPlayerInLandscape(enabled: Boolean) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(openPlayerInLandscape = enabled) }
        }
    }

    fun setShowEpgInPlayer(enabled: Boolean) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(showEpgInPlayer = enabled) }
        }
    }

    fun setLowBufferMode(enabled: Boolean) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(lowBufferMode = enabled) }
        }
    }

    private fun derivePlaylistName(url: String): String {
        val segment = url.substringBefore("?").substringAfterLast("/").substringBeforeLast(".")
        return segment.ifBlank { "Playlist TV" }
    }

    private fun resolveDocumentName(uri: Uri): String? {
        return try {
            appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
