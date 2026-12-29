package com.noir.music.ui.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noir.music.network.AiChatMessage
import com.noir.music.ui.theme.NoirColors

@Composable
fun NoirAiScreen(messages: List<AiChatMessage>, isSending: Boolean, hasApiKey: Boolean, onSend: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().background(NoirColors.ObsidianBackground).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("NOIR AI", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = NoirColors.PureAccent)
        Text(if (hasApiKey) "Облачный режим активен (OpenAI-совместимый)" else "Офлайн-режим (ключ не задан в Настройках)", style = MaterialTheme.typography.bodySmall, color = NoirColors.MutedText)
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(messages) { msg ->
                val isUser = msg.role == "user"
                Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (isUser) NoirColors.GraphiteElevated else NoirColors.GraphiteSurface).padding(12.dp)) {
                    Text(if (isUser) "Вы" else "NOIR AI", style = MaterialTheme.typography.labelSmall, color = NoirColors.MutedText)
                    Text(msg.content, color = NoirColors.PureAccent, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f),
                placeholder = { Text("Напишите запрос...", color = NoirColors.MutedText) },
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NoirColors.PureAccent, unfocusedTextColor = NoirColors.PureAccent, focusedBorderColor = NoirColors.PureAccent, unfocusedBorderColor = NoirColors.HairlineBorder)
            )
            Button(
                onClick = { val text = input.trim(); if (text.isNotEmpty()) { onSend(text); input = "" } },
                enabled = !isSending,
                colors = ButtonDefaults.buttonColors(containerColor = NoirColors.PureAccent, contentColor = NoirColors.ObsidianBackground)
            ) {
                Text(if (isSending) "..." else "Отправить")
            }
        }
    }
}
