package com.noir.music.audio

import android.media.audiofx.Equalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqBand(val index: Short, val centerFreqHz: Int, val levelMb: Short)

data class EqualizerState(
    val isAvailable: Boolean = false,
    val isEnabled: Boolean = false,
    val minLevelMb: Short = -1500,
    val maxLevelMb: Short = 1500,
    val bands: List<EqBand> = emptyList(),
    val selectedPreset: String = "Flat"
)

class NoirEqualizerManager private constructor() {
    private var equalizer: Equalizer? = null
    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    val presets: Map<String, List<Float>> = mapOf(
        "Flat" to listOf(0f, 0f, 0f, 0f, 0f),
        "Noir Bass" to listOf(0.55f, 0.35f, 0.0f, 0.1f, 0.25f),
        "Vocal" to listOf(-0.15f, 0.1f, 0.45f, 0.35f, 0.05f),
        "Late Night" to listOf(0.3f, 0.15f, -0.1f, 0.05f, 0.2f),
        "Electronic" to listOf(0.45f, 0.25f, -0.15f, 0.2f, 0.4f)
    )

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId == 0) return
        release()
        runCatching {
            val eq = Equalizer(0, audioSessionId).apply { enabled = false }
            equalizer = eq
            publishState(eq, "Flat")
        }.onFailure {
            _state.value = EqualizerState(isAvailable = false)
        }
    }

    fun setEnabled(enabled: Boolean) {
        equalizer?.let { eq ->
            eq.enabled = enabled
            publishState(eq, _state.value.selectedPreset)
        }
    }

    fun setBandLevel(bandIndex: Short, levelMb: Short) {
        equalizer?.let { eq ->
            val range = eq.bandLevelRange
            eq.setBandLevel(bandIndex, levelMb.coerceIn(range[0], range[1]))
            publishState(eq, "Custom")
        }
    }

    fun applyPreset(name: String) {
        val eq = equalizer ?: return
        val curve = presets[name] ?: return
        val max = eq.bandLevelRange[1]
        for (i in 0 until eq.numberOfBands.toInt()) {
            val factor = curve.getOrElse(i) { curve.last() }
            eq.setBandLevel(i.toShort(), (max * factor).toInt().toShort())
        }
        if (!eq.enabled) eq.enabled = true
        publishState(eq, name)
    }

    private fun publishState(eq: Equalizer, presetName: String) {
        val range = eq.bandLevelRange
        val bands = (0 until eq.numberOfBands).map { idx ->
            val s = idx.toShort()
            EqBand(index = s, centerFreqHz = eq.getCenterFreq(s) / 1000, levelMb = eq.getBandLevel(s))
        }
        _state.value = EqualizerState(
            isAvailable = true,
            isEnabled = eq.enabled,
            minLevelMb = range[0],
            maxLevelMb = range[1],
            bands = bands,
            selectedPreset = presetName
        )
    }

    fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
    }

    companion object {
        @Volatile private var instance: NoirEqualizerManager? = null
        fun getInstance(): NoirEqualizerManager =
            instance ?: synchronized(this) { instance ?: NoirEqualizerManager().also { instance = it } }
    }
}
