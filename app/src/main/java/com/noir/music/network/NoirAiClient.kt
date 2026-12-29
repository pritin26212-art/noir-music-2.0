package com.noir.music.network

import com.noir.music.data.local.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class AiChatMessage(val role: String, val content: String)

class NoirAiClient(private val httpClient: OkHttpClient = OkHttpClient()) {
    suspend fun ask(
        baseUrl: String,
        model: String,
        apiKey: String,
        history: List<AiChatMessage>,
        librarySample: List<TrackEntity>
    ): String = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext buildLocalFallback(history.lastOrNull()?.content.orEmpty(), librarySample)
        }
        val systemPrompt = buildString {
            append("Ты NOIR AI — музыкальный ассистент в приложении NOIR MUSIC. ")
            append("Отвечай кратко, по делу, на русском языке. ")
            if (librarySample.isNotEmpty()) {
                val sampleText = librarySample.take(25).joinToString("; ") { "${it.artist} - ${it.title} [${it.version.label}]" }
                append("Примеры треков пользователя: $sampleText.")
            }
        }
        val messagesJson = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            history.takeLast(10).forEach { msg ->
                put(JSONObject().put("role", msg.role).put("content", msg.content))
            }
        }
        val payload = JSONObject().apply {
            put("model", model.ifBlank { "gpt-4o-mini" })
            put("messages", messagesJson)
            put("temperature", 0.7)
        }
        val request = Request.Builder()
            .url(baseUrl.trim().trimEnd('/') + "/chat/completions")
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()
        runCatching {
            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@use "Ошибка облачного API (${response.code}). Проверьте Endpoint, модель и ключ в Настройках."
                }
                JSONObject(raw).optJSONArray("choices")?.optJSONObject(0)
                    ?.optJSONObject("message")?.optString("content")
                    ?.takeIf { it.isNotBlank() } ?: "Пустой ответ от модели."
            }
        }.getOrElse {
            buildLocalFallback(history.lastOrNull()?.content.orEmpty(), librarySample)
        }
    }

    private fun buildLocalFallback(prompt: String, tracks: List<TrackEntity>): String {
        val lower = prompt.lowercase()
        val matched = tracks.filter {
            it.title.lowercase().contains(lower) ||
                it.artist.lowercase().contains(lower) ||
                it.version.label.lowercase().contains(lower)
        }.take(5)
        val baseNote = "API-ключ не задан — включён локальный офлайн-режим NOIR AI. "
        if (matched.isEmpty()) {
            return baseNote + "В вашей библиотеке ${tracks.size} треков. Укажите ключ в Настройках для сложных запросов."
        }
        return baseNote + "Нашёл в медиатеке:\n" + matched.joinToString("\n") { "• ${it.artist} — ${it.title} (${it.version.label})" }
    }
}
