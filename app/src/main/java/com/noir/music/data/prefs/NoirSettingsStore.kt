package com.noir.music.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.noirDataStore by preferencesDataStore(name = "noir_settings")

data class NoirSettings(
    val aiBaseUrl: String = "https://api.openai.com/v1",
    val aiModel: String = "gpt-4o-mini",
    val aiApiKey: String = "",
    val waveAutoMode: Boolean = true,
    val wavePrompt: String = "Атмосферная музыка для вечера",
    val hiFiDefault: Boolean = false
)

class NoirSettingsStore(private val context: Context) {
    private object Keys {
        val AI_BASE_URL = stringPreferencesKey("ai_base_url")
        val AI_MODEL = stringPreferencesKey("ai_model")
        val AI_API_KEY = stringPreferencesKey("ai_api_key")
        val WAVE_AUTO_MODE = booleanPreferencesKey("wave_auto_mode")
        val WAVE_PROMPT = stringPreferencesKey("wave_prompt")
        val HIFI_DEFAULT = booleanPreferencesKey("hifi_default")
    }

    val settings: Flow<NoirSettings> = context.noirDataStore.data.map { prefs: Preferences ->
        NoirSettings(
            aiBaseUrl = prefs[Keys.AI_BASE_URL] ?: "https://api.openai.com/v1",
            aiModel = prefs[Keys.AI_MODEL] ?: "gpt-4o-mini",
            aiApiKey = prefs[Keys.AI_API_KEY] ?: "",
            waveAutoMode = prefs[Keys.WAVE_AUTO_MODE] ?: true,
            wavePrompt = prefs[Keys.WAVE_PROMPT] ?: "Атмосферная музыка для вечера",
            hiFiDefault = prefs[Keys.HIFI_DEFAULT] ?: false
        )
    }

    suspend fun saveAiConfig(baseUrl: String, model: String, apiKey: String) {
        context.noirDataStore.edit { prefs ->
            prefs[Keys.AI_BASE_URL] = baseUrl.trim().trimEnd('/')
            prefs[Keys.AI_MODEL] = model.trim()
            prefs[Keys.AI_API_KEY] = apiKey.trim()
        }
    }

    suspend fun saveWaveConfig(autoMode: Boolean, prompt: String) {
        context.noirDataStore.edit { prefs ->
            prefs[Keys.WAVE_AUTO_MODE] = autoMode
            prefs[Keys.WAVE_PROMPT] = prompt.trim()
        }
    }

    suspend fun setHiFiDefault(enabled: Boolean) {
        context.noirDataStore.edit { prefs ->
            prefs[Keys.HIFI_DEFAULT] = enabled
        }
    }
}
