package com.noir.music.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.noir.music.audio.EqualizerState
import com.noir.music.audio.PlayerUiState
import com.noir.music.ui.theme.NoirColors

@Composable
fun PlayerScreen(
    playerState: PlayerUiState,
    eqState: EqualizerState,
    presets: List<String>,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleHiFi: () -> Unit,
    onToggleEq: (Boolean) -> Unit,
    onSelectPreset: (String) -> Unit,
    onBandChange: (Short, Short) -> Unit
) {
    val track = playerState.currentTrack
    val duration = playerState.durationMs.coerceAtLeast(1L)
    val progress = (playerState.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier.fillMaxSize().background(NoirColors.ObsidianBackground).verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (playerState.isHiFiMode) "HI-FI MODE" else "STANDARD MODE", style = MaterialTheme.typography.labelLarge, color = NoirColors.SilverText)
            FilterChip(
                selected = playerState.isHiFiMode,
                onClick = onToggleHiFi,
                label = { Text(if (playerState.isHiFiMode) "Hi-Fi" else "Standard") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NoirColors.PureAccent, selectedLabelColor = NoirColors.ObsidianBackground, containerColor = NoirColors.GraphiteSurface, labelColor = NoirColors.SilverText)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Box(modifier = Modifier.fillMaxWidth(0.86f).aspectRatio(1f).clip(RoundedCornerShape(20.dp)).background(NoirColors.GraphiteSurface), contentAlignment = Alignment.Center) {
            if (track?.artworkUri != null) {
                AsyncImage(model = track.artworkUri, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = NoirColors.MutedText, modifier = Modifier.size(64.dp))
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(track?.title ?: "Трек не выбран", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = NoirColors.PureAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track?.let { "${it.artist} • ${it.version.label}" } ?: "Выберите композицию в медиатеке", style = MaterialTheme.typography.bodyMedium, color = NoirColors.SilverText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Slider(value = progress, onValueChange = { onSeek((it * duration).toLong()) }, colors = SliderDefaults.colors(thumbColor = NoirColors.PureAccent, activeTrackColor = NoirColors.PureAccent, inactiveTrackColor = NoirColors.GraphiteElevated))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(playerState.positionMs), style = MaterialTheme.typography.labelSmall, color = NoirColors.MutedText)
            Text(formatTime(playerState.durationMs), style = MaterialTheme.typography.labelSmall, color = NoirColors.MutedText)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggleShuffle) { Icon(Icons.Outlined.Shuffle, contentDescription = "Shuffle", tint = if (playerState.shuffleEnabled) NoirColors.PureAccent else NoirColors.MutedText) }
            IconButton(onClick = onPrevious) { Icon(Icons.Outlined.SkipPrevious, contentDescription = "Назад", tint = NoirColors.PureAccent, modifier = Modifier.size(34.dp)) }
            Surface(onClick = onTogglePlayPause, shape = CircleShape, color = NoirColors.PureAccent, modifier = Modifier.size(64.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Play/Pause", tint = NoirColors.ObsidianBackground, modifier = Modifier.size(34.dp)) }
            }
            IconButton(onClick = onNext) { Icon(Icons.Outlined.SkipNext, contentDescription = "Вперёд", tint = NoirColors.PureAccent, modifier = Modifier.size(34.dp)) }
            IconButton(onClick = onCycleRepeat) { Icon(if (playerState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat, contentDescription = "Repeat", tint = if (playerState.repeatMode != Player.REPEAT_MODE_OFF) NoirColors.PureAccent else NoirColors.MutedText) }
        }
        Spacer(modifier = Modifier.height(28.dp))
        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(NoirColors.GraphiteSurface).padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Эквалайзер", style = MaterialTheme.typography.titleMedium, color = NoirColors.PureAccent)
                Switch(checked = eqState.isEnabled, onCheckedChange = onToggleEq, enabled = eqState.isAvailable)
            }
            if (!eqState.isAvailable) {
                Text("Запустите воспроизведение трека, чтобы подключить аппаратный эквалайзер устройства.", style = MaterialTheme.typography.bodySmall, color = NoirColors.MutedText)
            } else {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { preset ->
                        FilterChip(selected = eqState.selectedPreset == preset, onClick = { onSelectPreset(preset) }, label = { Text(preset) })
                    }
                }
                eqState.bands.forEach { band ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (band.centerFreqHz >= 1000) "${band.centerFreqHz / 1000} kHz" else "${band.centerFreqHz} Hz", style = MaterialTheme.typography.labelSmall, color = NoirColors.SilverText, modifier = Modifier.weight(0.24f))
                        Slider(value = band.levelMb.toFloat(), onValueChange = { onBandChange(band.index, it.toInt().toShort()) }, valueRange = eqState.minLevelMb.toFloat()..eqState.maxLevelMb.toFloat(), modifier = Modifier.weight(0.76f))
                    }
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}
