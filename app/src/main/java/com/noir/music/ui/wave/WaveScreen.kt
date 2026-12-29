package com.noir.music.ui.wave

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noir.music.ui.theme.NoirColors

@Composable
fun WaveScreen(autoMode: Boolean, prompt: String, queueSize: Int, onModeChange: (Boolean, String) -> Unit, onStartWave: () -> Unit) {
    var draftPrompt by remember(prompt) { mutableStateOf(prompt) }
    Column(modifier = Modifier.fillMaxSize().background(NoirColors.ObsidianBackground).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Моя волна", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = NoirColors.PureAccent)
        Text("Персональный поток на основе избранного, истории и вашего настроения.", color = NoirColors.SilverText)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(selected = autoMode, onClick = { onModeChange(true, draftPrompt) }, label = { Text("Автоматический") })
            FilterChip(selected = !autoMode, onClick = { onModeChange(false, draftPrompt) }, label = { Text("Ручной") })
        }
        if (!autoMode) {
            OutlinedTextField(
                value = draftPrompt, onValueChange = { draftPrompt = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Направление волны", color = NoirColors.MutedText) },
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NoirColors.PureAccent, unfocusedTextColor = NoirColors.PureAccent, focusedBorderColor = NoirColors.PureAccent, unfocusedBorderColor = NoirColors.HairlineBorder)
            )
        }
        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(NoirColors.GraphiteSurface).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Готово треков в потоке: $queueSize", color = NoirColors.PureAccent, fontWeight = FontWeight.Medium)
            Text(if (autoMode) "Режим: Авто" else "Режим: Ручной • \"$draftPrompt\"", color = NoirColors.MutedText, style = MaterialTheme.typography.bodySmall)
        }
        Button(onClick = { onModeChange(autoMode, draftPrompt); onStartWave() }, enabled = queueSize > 0, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = NoirColors.PureAccent, contentColor = NoirColors.ObsidianBackground)) {
            Text("Запустить волну")
        }
    }
}
