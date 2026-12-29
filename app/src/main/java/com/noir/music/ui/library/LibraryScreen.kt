package com.noir.music.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.noir.music.data.local.FolderEntity
import com.noir.music.data.local.TrackEntity
import com.noir.music.data.local.TrackVersion
import com.noir.music.ui.theme.NoirColors

@Composable
fun LibraryScreen(
    tracks: List<TrackEntity>,
    folders: List<FolderEntity>,
    isScanning: Boolean,
    hasPermission: Boolean,
    onRequestScan: () -> Unit,
    onToggleFolder: (FolderEntity) -> Unit,
    onTrackClick: (List<TrackEntity>, Int) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(NoirColors.ObsidianBackground).padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Медиатека", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = NoirColors.PureAccent)
                Text("${tracks.size} треков • локальная база", style = MaterialTheme.typography.bodySmall, color = NoirColors.MutedText)
            }
            IconButton(onClick = onRequestScan, enabled = !isScanning) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Сканировать медиатеку", tint = NoirColors.PureAccent)
            }
        }
        if (!hasPermission) {
            Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(NoirColors.GraphiteSurface).padding(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Нужен доступ к аудиофайлам", style = MaterialTheme.typography.titleMedium, color = NoirColors.PureAccent)
                    Text("Разрешите чтение музыки, чтобы NOIR просканировал папки и определил версии треков.", style = MaterialTheme.typography.bodySmall, color = NoirColors.SilverText)
                    Button(onClick = onRequestScan, colors = ButtonDefaults.buttonColors(containerColor = NoirColors.PureAccent, contentColor = NoirColors.ObsidianBackground)) {
                        Text("Разрешить и сканировать")
                    }
                }
            }
            return
        }
        if (folders.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                folders.forEach { folder ->
                    FilterChip(
                        selected = folder.isEnabled,
                        onClick = { onToggleFolder(folder) },
                        label = { Text(folder.displayName, maxLines = 1) },
                        leadingIcon = { Icon(Icons.Outlined.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NoirColors.PureAccent,
                            selectedLabelColor = NoirColors.ObsidianBackground,
                            selectedLeadingIconColor = NoirColors.ObsidianBackground,
                            containerColor = NoirColors.GraphiteSurface,
                            labelColor = NoirColors.SilverText
                        )
                    )
                }
            }
        }
        if (tracks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (isScanning) "Сканирование файлов..." else "Треки не найдены", color = NoirColors.SilverText)
                    Button(onClick = onRequestScan, enabled = !isScanning, colors = ButtonDefaults.buttonColors(containerColor = NoirColors.GraphiteElevated, contentColor = NoirColors.PureAccent)) {
                        Text("Обновить список")
                    }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(tracks, key = { _, item -> item.id }) { index, track ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(NoirColors.GraphiteSurface).clickable { onTrackClick(tracks, index) }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).background(NoirColors.GraphiteElevated), contentAlignment = Alignment.Center) {
                            if (track.artworkUri != null) {
                                AsyncImage(model = track.artworkUri, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = NoirColors.MutedText)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = NoirColors.PureAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${track.artist} • ${track.album}", style = MaterialTheme.typography.bodySmall, color = NoirColors.MutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (track.version != TrackVersion.ORIGINAL) {
                                Spacer(modifier = Modifier.size(4.dp))
                                Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).border(0.5.dp, NoirColors.HairlineBorder, RoundedCornerShape(6.dp)).background(NoirColors.GraphiteElevated).padding(horizontal = 6.dp, vertical = 2.dp)) {
                                    Text(track.version.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = NoirColors.SilverText)
                                }
                            }
                        }
                        IconButton(onClick = { onToggleFavorite(track) }) {
                            Icon(imageVector = if (track.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = "Избранное", tint = if (track.isFavorite) NoirColors.PureAccent else NoirColors.MutedText)
                        }
                    }
                }
            }
        }
    }
}
