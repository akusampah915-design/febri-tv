package com.febri.tv.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.febri.tv.BuildConfig
import com.febri.tv.data.model.AppThemeMode
import com.febri.tv.data.model.PlaylistMeta
import com.febri.tv.data.model.PlaylistSourceType
import com.febri.tv.ui.state.MainUiState
import com.febri.tv.util.Formatters

@Composable
fun SettingsScreen(
    state: MainUiState,
    onOpenImportPlaylist: () -> Unit,
    onPickLocalFile: () -> Unit,
    onRefreshAll: () -> Unit,
    onRefreshPlaylist: (PlaylistMeta) -> Unit,
    onExportPlaylist: (PlaylistMeta) -> Unit,
    onDeletePlaylist: (PlaylistMeta) -> Unit,
    onOpenEpgDialog: () -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onAutoRefreshChange: (Boolean) -> Unit,
    onLandscapeDefaultChange: (Boolean) -> Unit,
    onShowEpgChange: (Boolean) -> Unit,
    onLowBufferChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<PlaylistMeta?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "title") {
            Text(
                text = "Pengaturan",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Pengaturan Playlist
        item(key = "playlist_actions") {
            SettingsSection(title = "Playlist M3U / M3U8") {
                Text(
                    text = "${state.playlists.size} playlist tersimpan · ${state.channels.size} total channel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenImportPlaylist,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Rounded.AddLink, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import URL", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onPickLocalFile,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Rounded.FolderOpen, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("File Lokal", maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onRefreshAll,
                    enabled = state.playlists.isNotEmpty() && !state.isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Refresh Semua Playlist")
                }

                Spacer(modifier = Modifier.height(10.dp))
                SwitchRow(
                    title = "Refresh otomatis saat aplikasi dibuka",
                    subtitle = "Nonaktif secara default agar hemat kuota.",
                    checked = state.settings.autoRefreshOnStart,
                    onCheckedChange = onAutoRefreshChange
                )
            }
        }

        if (state.playlists.isNotEmpty()) {
            items(state.playlists, key = { "pl_${it.id}" }) { pl ->
                PlaylistItemCard(
                    playlist = pl,
                    onRefresh = { onRefreshPlaylist(pl) },
                    onDownload = { onExportPlaylist(pl) },
                    onDelete = { pendingDelete = pl }
                )
            }
        }

        // EPG
        item(key = "epg_section") {
            SettingsSection(title = "Panduan Jadwal (EPG)") {
                Text(
                    text = state.epgStatusMessage
                        ?: if (state.epgMap.isEmpty()) {
                            "Jadwal acara belum dimuat. EPG dicocokkan menggunakan atribut tvg-id tanpa data palsu."
                        } else {
                            "Jadwal tersimpan untuk ${state.epgMap.size} channel."
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onOpenEpgDialog,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Rounded.CalendarMonth, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Atur URL atau File EPG")
                }
            }
        }

        // Tema Aplikasi
        item(key = "theme_section") {
            SettingsSection(title = "Tema Aplikasi") {
                AppThemeMode.entries.forEachIndexed { idx, mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onThemeChange(mode) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = state.settings.themeMode == mode,
                            onClick = { onThemeChange(mode) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (idx < AppThemeMode.entries.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    }
                }
            }
        }

        // Pengaturan Pemutar
        item(key = "player_section") {
            SettingsSection(title = "Pemutar Live TV") {
                SwitchRow(
                    title = "Buka dalam mode landscape",
                    subtitle = "Otomatis memutar layar ke mendatar saat channel dipilih.",
                    checked = state.settings.openPlayerInLandscape,
                    onCheckedChange = onLandscapeDefaultChange
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                    modifier = Modifier.padding(vertical = 6.dp)
                )
                SwitchRow(
                    title = "Tampilkan info EPG di pemutar",
                    subtitle = "Hanya tampil jika data jadwal tersedia.",
                    checked = state.settings.showEpgInPlayer,
                    onCheckedChange = onShowEpgChange
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                    modifier = Modifier.padding(vertical = 6.dp)
                )
                SwitchRow(
                    title = "Mode hemat buffer",
                    subtitle = "Mengurangi pemakaian RAM pada perangkat berkapasitas kecil.",
                    checked = state.settings.lowBufferMode,
                    onCheckedChange = onLowBufferChange
                )
            }
        }

        // Tentang FEBRI TV
        item(key = "about_section") {
            SettingsSection(title = "Tentang FEBRI TV") {
                Text(
                    text = "FEBRI TV adalah pemutar siaran televisi langsung berbasis Kotlin, Jetpack Compose, dan AndroidX Media3 ExoPlayer. Semua playlist, favorit, dan riwayat disimpan lokal di perangkat Anda tanpa dikirim ke server pihak ketiga.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Versi aplikasi",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = BuildConfig.VERSION_NAME,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Package ID",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = BuildConfig.APPLICATION_ID,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            title = { Text("Hapus Playlist?") },
            text = {
                Text(
                    "Playlist \"${target.name}\" dan ${target.channelCount} channel di dalamnya akan dihapus dari perangkat ini."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePlaylist(target)
                        pendingDelete = null
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PlaylistItemCard(
    playlist: PlaylistMeta,
    onRefresh: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val sourceLabel = if (playlist.sourceType == PlaylistSourceType.URL) {
                        playlist.sourceUrl.orEmpty()
                    } else {
                        "File lokal Android"
                    }
                    Text(
                        text = sourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${playlist.channelCount} channel · ${Formatters.formatUpdatedAt(playlist.updatedAtMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh playlist"
                    )
                }
                IconButton(onClick = onDownload) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Download salinan playlist"
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Hapus playlist",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
