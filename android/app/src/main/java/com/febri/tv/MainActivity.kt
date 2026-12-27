package com.febri.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.febri.tv.data.model.PlaylistMeta
import com.febri.tv.ui.components.ImportEpgDialog
import com.febri.tv.ui.components.ImportPlaylistDialog
import com.febri.tv.ui.components.SplashIntroOverlay
import com.febri.tv.ui.navigation.BottomNavTab
import com.febri.tv.ui.screens.CategoriesScreen
import com.febri.tv.ui.screens.FavoritesScreen
import com.febri.tv.ui.screens.HomeScreen
import com.febri.tv.ui.screens.PlayerScreen
import com.febri.tv.ui.screens.SettingsScreen
import com.febri.tv.ui.state.MainViewModel
import com.febri.tv.ui.theme.FebriTvTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FebriTvRoot()
        }
    }
}

@Composable
private fun FebriTvRoot(vm: MainViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(BottomNavTab.HOME) }
    var isPlayerFullscreen by remember { mutableStateOf(false) }
    var showImportPlaylistDialog by remember { mutableStateOf(false) }
    var showEpgDialog by remember { mutableStateOf(false) }
    var pendingExportPlaylist by remember { mutableStateOf<PlaylistMeta?>(null) }
    var showSplashIntro by rememberSaveable { mutableStateOf(true) }

    // Storage Access Framework: pilih file M3U/M3U8 lokal
    val openPlaylistLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.importPlaylistFromLocalUri(uri)
    }

    // Storage Access Framework: pilih file EPG XMLTV lokal
    val openEpgLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.importEpgFromLocalUri(uri)
    }

    // Storage Access Framework: simpan/download salinan playlist ke penyimpanan perangkat
    val savePlaylistLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri ->
        val target = pendingExportPlaylist
        if (uri != null && target != null) {
            vm.exportPlaylistToUri(target, uri)
        }
        pendingExportPlaylist = null
    }

    LaunchedEffect(Unit) {
        vm.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    FebriTvTheme(themeMode = state.settings.themeMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            val activeChannel = state.activeChannel
            if (activeChannel != null && isPlayerFullscreen) {
                PlayerScreen(
                    channel = activeChannel,
                    allChannels = state.filteredChannels.ifEmpty { state.channels },
                    isFavorite = activeChannel.id in state.favoriteIds,
                    epgNowNext = vm.getNowNext(activeChannel),
                    getNowNext = { vm.getNowNext(it) },
                    favoriteIds = state.favoriteIds,
                    openInLandscape = true,
                    showEpgInfo = state.settings.showEpgInPlayer,
                    lowBufferMode = state.settings.lowBufferMode,
                    isConnected = state.isConnected,
                    onBack = { isPlayerFullscreen = false },
                    onToggleFavorite = { vm.toggleFavorite(it) },
                    onSelectChannel = { vm.openChannel(it) },
                    onPreviousChannel = { vm.switchToAdjacentChannel(-1) },
                    onNextChannel = { vm.switchToAdjacentChannel(1) }
                )
            } else {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            BottomNavTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Crossfade(
                        targetState = currentTab,
                        label = "tab_transition",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) { tab ->
                        when (tab) {
                            BottomNavTab.HOME -> HomeScreen(
                                state = state,
                                isPausedForFullscreen = isPlayerFullscreen,
                                onSearchChange = { vm.setSearchQuery(it) },
                                onSelectCategory = { vm.selectCategory(it) },
                                onSelectChannelInline = { vm.openChannel(it) },
                                onEnterFullscreen = {
                                    if (state.activeChannel != null) {
                                        isPlayerFullscreen = true
                                    }
                                },
                                onPreviousChannel = { vm.switchToAdjacentChannel(-1) },
                                onNextChannel = { vm.switchToAdjacentChannel(1) },
                                onToggleFavorite = { vm.toggleFavorite(it) },
                                onRefreshPlaylists = { vm.refreshAllPlaylists() },
                                onOpenImportDialog = { showImportPlaylistDialog = true },
                                onPickLocalFile = {
                                    openPlaylistLauncher.launch(
                                        arrayOf(
                                            "audio/x-mpegurl",
                                            "application/vnd.apple.mpegurl",
                                            "application/json",
                                            "text/plain",
                                            "*/*"
                                        )
                                    )
                                }
                            )

                            BottomNavTab.CATEGORIES -> CategoriesScreen(
                                state = state,
                                getNowNext = { vm.getNowNext(it) },
                                onOpenChannel = { ch ->
                                    vm.openChannel(ch)
                                    if (state.settings.openPlayerInLandscape) {
                                        isPlayerFullscreen = true
                                    } else {
                                        currentTab = BottomNavTab.HOME
                                    }
                                },
                                onToggleFavorite = { vm.toggleFavorite(it) }
                            )

                            BottomNavTab.FAVORITES -> FavoritesScreen(
                                state = state,
                                getNowNext = { vm.getNowNext(it) },
                                onOpenChannel = { ch ->
                                    vm.openChannel(ch)
                                    if (state.settings.openPlayerInLandscape) {
                                        isPlayerFullscreen = true
                                    } else {
                                        currentTab = BottomNavTab.HOME
                                    }
                                },
                                onToggleFavorite = { vm.toggleFavorite(it) },
                                onClearFavorites = { vm.clearFavorites() },
                                onClearHistory = { vm.clearHistory() }
                            )

                            BottomNavTab.SETTINGS -> SettingsScreen(
                                state = state,
                                onOpenImportPlaylist = { showImportPlaylistDialog = true },
                                onPickLocalFile = {
                                    openPlaylistLauncher.launch(
                                        arrayOf(
                                            "audio/x-mpegurl",
                                            "application/vnd.apple.mpegurl",
                                            "application/json",
                                            "text/plain",
                                            "*/*"
                                        )
                                    )
                                },
                                onRefreshAll = { vm.refreshAllPlaylists() },
                                onRefreshPlaylist = { vm.refreshPlaylist(it) },
                                onExportPlaylist = { pl ->
                                    pendingExportPlaylist = pl
                                    savePlaylistLauncher.launch("${pl.name.replace(' ', '_')}.m3u")
                                },
                                onDeletePlaylist = { vm.deletePlaylist(it) },
                                onOpenEpgDialog = { showEpgDialog = true },
                                onThemeChange = { vm.setThemeMode(it) },
                                onAutoRefreshChange = { vm.setAutoRefreshOnStart(it) },
                                onLandscapeDefaultChange = { vm.setOpenPlayerInLandscape(it) },
                                onShowEpgChange = { vm.setShowEpgInPlayer(it) },
                                onLowBufferChange = { vm.setLowBufferMode(it) }
                            )
                        }
                    }
                }
            }

            // Loading overlay saat mengunduh/membaca playlist
            if (state.isBusy) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = state.busyMessage.ifBlank { "Memproses..." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Animasi pembuka YANA TV putih halus saat aplikasi pertama dibuka
            androidx.compose.animation.AnimatedVisibility(
                visible = showSplashIntro,
                exit = fadeOut(animationSpec = tween(durationMillis = 500)),
                modifier = Modifier.fillMaxSize()
            ) {
                SplashIntroOverlay(onFinished = { showSplashIntro = false })
            }
        }

        if (showImportPlaylistDialog) {
            ImportPlaylistDialog(
                onDismiss = { showImportPlaylistDialog = false },
                onImportUrl = { name, url, epg -> vm.importPlaylistFromUrl(name, url, epg) },
                onPickLocalFile = {
                    openPlaylistLauncher.launch(
                        arrayOf(
                            "audio/x-mpegurl",
                            "application/vnd.apple.mpegurl",
                            "application/json",
                            "text/plain",
                            "*/*"
                        )
                    )
                }
            )
        }

        if (showEpgDialog) {
            ImportEpgDialog(
                initialUrl = state.settings.customEpgUrl,
                onDismiss = { showEpgDialog = false },
                onImportUrl = { vm.refreshEpgFromUrl(it) },
                onPickLocalFile = {
                    openEpgLauncher.launch(arrayOf("text/xml", "application/xml", "*/*"))
                }
            )
        }
    }
}
