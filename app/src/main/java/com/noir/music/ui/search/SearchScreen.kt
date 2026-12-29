package com.noir.music.ui.search

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noir.music.data.local.TrackEntity
import com.noir.music.network.AvailabilityStatus
import com.noir.music.network.GlobalSearchResult
import com.noir.music.ui.theme.NoirColors

@Composable
fun SearchScreen(results: List<GlobalSearchResult>, isLoading: Boolean, onSearch: (String) -> Unit, onPlayLocalTrack: (TrackEntity) -> Unit) {
    var query by remember { mutableStateOf("") }
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().background(NoirColors.ObsidianBackground).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("NOIR Global Search", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = NoirColors.PureAccent)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.weight(1f), singleLine = true,
                placeholder = { Text("Трек, артист или версия", color = NoirColors.MutedText) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = NoirColors.SilverText) },
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NoirColors.PureAccent, unfocusedTextColor = NoirColors.PureAccent, focusedBorderColor = NoirColors.PureAccent, unfocusedBorderColor = NoirColors.HairlineBorder)
            )
            Button(onClick = { onSearch(query) }, enabled = !isLoading, colors = ButtonDefaults.buttonColors(containerColor = NoirColors.PureAccent, contentColor = NoirColors.ObsidianBackground)) {
                Text(if (isLoading) "..." else "Найти")
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(results, key = { it.id }) { item ->
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(NoirColors.GraphiteSurface).clickable {
                        when (item.status) {
                            AvailabilityStatus.CAN_PLAY, AvailabilityStatus.REPLACEMENT_FOUND -> item.localTrack?.let(onPlayLocalTrack)
                            AvailabilityStatus.OPEN_SOURCE, AvailabilityStatus.NO_AUDIO -> item.externalUrl?.let { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it))) }
                        }
                    }.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(item.title, color = NoirColors.PureAccent, fontWeight = FontWeight.Medium)
                    Text("${item.artist} • ${item.album}", color = NoirColors.SilverText, style = MaterialTheme.typography.bodySmall)
                    Text("${item.status.label} • ${item.version.label} • ${item.source}", color = NoirColors.MutedText, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
