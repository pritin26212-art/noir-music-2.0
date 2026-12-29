package com.noir.music.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.noir.music.data.prefs.NoirSettings
import com.noir.music.ui.theme.NoirColors

@Composable
fun SettingsScreen(settings: NoirSettings, onSaveAi: (String, String, String) -> Unit, onToggleHiFiDefault: (Boolean) -> Unit) {
    var baseUrl by remember(settings.aiBaseUrl) { mutableStateOf(settings.aiBaseUrl) }
    var model by remember(settings.aiModel) { mutableStateOf(settings.aiModel) }
    var apiKey by remember(settings.aiApiKey) { mutableStateOf(settings.aiApiKey) }
    var savedNotice by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(NoirColors.ObsidianBackground).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Настройки", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = NoirColors.PureAccent)
        Text("NOIR AI (OpenAI-совместимый API)", style = MaterialTheme.typography.titleMedium, color = NoirColors.SilverText)
        OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it; savedNotice = false }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Endpoint URL", color = NoirColors.MutedText) })
        OutlinedTextField(value = model, onValueChange = { model = it; savedNotice = false }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Модель", color = NoirColors.MutedText) })
        OutlinedTextField(value = apiKey, onValueChange = { apiKey = it; savedNotice = false }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation(), label = { Text("API-ключ", color = NoirColors.MutedText) })
        Button(onClick = { onSaveAi(baseUrl, model, apiKey); savedNotice = true }, colors = ButtonDefaults.buttonColors(containerColor = NoirColors.PureAccent, contentColor = NoirColors.ObsidianBackground)) {
            Text("Сохранить настройки AI")
        }
        if (savedNotice) { Text("Сохранено в DataStore.", color = NoirColors.SilverText, style = MaterialTheme.typography.bodySmall) }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Hi-Fi режим по умолчанию", color = NoirColors.PureAccent)
            Switch(checked = settings.hiFiDefault, onCheckedChange = onToggleHiFiDefault)
        }
    }
}
