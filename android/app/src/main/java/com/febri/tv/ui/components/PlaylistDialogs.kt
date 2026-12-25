package com.febri.tv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ImportPlaylistDialog(
    onDismiss: () -> Unit,
    onImportUrl: (name: String, url: String, epgUrl: String) -> Unit,
    onPickLocalFile: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var playlistUrl by remember { mutableStateOf("") }
    var epgUrl by remember { mutableStateOf("") }
    var urlError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = "Tambah Playlist M3U",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Masukkan URL playlist M3U/M3U8 milik Anda atau pilih file dari penyimpanan perangkat. Playlist disimpan lokal dan tidak dikirim ke pihak ketiga.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama playlist (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = playlistUrl,
                    onValueChange = {
                        playlistUrl = it
                        urlError = null
                    },
                    label = { Text("URL playlist (.m3u / .m3u8)") },
                    placeholder = { Text("https://contoh.id/playlist.m3u") },
                    isError = urlError != null,
                    supportingText = urlError?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = epgUrl,
                    onValueChange = { epgUrl = it },
                    label = { Text("URL EPG XMLTV (opsional)") },
                    placeholder = { Text("https://contoh.id/epg.xml") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onPickLocalFile()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Rounded.FolderOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pilih File M3U Lokal")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = playlistUrl.trim()
                    if (!trimmed.startsWith("http://", true) && !trimmed.startsWith("https://", true)) {
                        urlError = "URL harus diawali http:// atau https://"
                    } else {
                        onImportUrl(name, trimmed, epgUrl)
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(imageVector = Icons.Rounded.Link, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Import URL")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun ImportEpgDialog(
    initialUrl: String,
    onDismiss: () -> Unit,
    onImportUrl: (String) -> Unit,
    onPickLocalFile: () -> Unit
) {
    var epgUrl by remember { mutableStateOf(initialUrl) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = "Sumber Jadwal EPG",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Masukkan URL XMLTV atau pilih file XML lokal untuk mencocokkan jadwal berdasarkan tvg-id.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = epgUrl,
                    onValueChange = {
                        epgUrl = it
                        error = null
                    },
                    label = { Text("URL XMLTV EPG") },
                    isError = error != null,
                    supportingText = error?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onPickLocalFile()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Rounded.FolderOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pilih File EPG Lokal (.xml)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = epgUrl.trim()
                    if (!trimmed.startsWith("http://", true) && !trimmed.startsWith("https://", true)) {
                        error = "URL EPG harus diawali http:// atau https://"
                    } else {
                        onImportUrl(trimmed)
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Muat EPG")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
