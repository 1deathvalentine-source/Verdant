package com.example.playback

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

@Immutable
data class EqBandInfo(
    val index: Short,
    val centerFreqHz: Int,
    val label: String,
    val levelMb: Short,
    val minMb: Short,
    val maxMb: Short
)

@Immutable
data class AudioEffectsState(
    val eqAvailable: Boolean = false,
    val eqEnabled: Boolean = false,
    val bands: List<EqBandInfo> = emptyList(),
    val loudnessEnabled: Boolean = false,
    val loudnessAvailable: Boolean = false,
    val audioSessionId: Int = 0
)

class AudioEffectsManager(private val context: Context) {
    private var equalizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var currentSessionId: Int = 0
    private var pendingEqEnabled: Boolean = false
    private var pendingBandLevels: List<Int> = emptyList()
    private var pendingLoudnessEnabled: Boolean = false

    private val _state = MutableStateFlow(AudioEffectsState())
    val state: StateFlow<AudioEffectsState> = _state.asStateFlow()

    @Synchronized
    fun attachAudioSession(sessionId: Int) {
        if (sessionId <= 0 || sessionId == currentSessionId) return
        release()
        currentSessionId = sessionId

        try {
            equalizer = Equalizer(0, sessionId).apply {
                runCatching { enabled = pendingEqEnabled }
                val count = runCatching { numberOfBands.toInt() }.getOrDefault(0)
                if (pendingBandLevels.size == count && count > 0) {
                    val range = runCatching { bandLevelRange }.getOrNull()
                    if (range != null && range.size >= 2 && range[1] >= range[0]) {
                        for (i in 0 until count) {
                            val clamped = pendingBandLevels[i].coerceIn(range[0].toInt(), range[1].toInt()).toShort()
                            runCatching { setBandLevel(i.toShort(), clamped) }
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            equalizer = null
        }

        try {
            loudnessEnhancer = LoudnessEnhancer(sessionId).apply {
                runCatching {
                    setTargetGain(if (pendingLoudnessEnabled) 350 else 0)
                    enabled = pendingLoudnessEnabled
                }
            }
        } catch (_: Throwable) {
            loudnessEnhancer = null
        }

        publishState()
    }

    @Synchronized
    fun applyPersistedPreferences(eqEnabled: Boolean, eqJson: String, loudnessEnabled: Boolean) {
        val parsed = parseBandLevels(eqJson)
        if (pendingEqEnabled == eqEnabled && pendingLoudnessEnabled == loudnessEnabled && pendingBandLevels == parsed) {
            return
        }
        pendingEqEnabled = eqEnabled
        pendingBandLevels = parsed
        pendingLoudnessEnabled = loudnessEnabled

        equalizer?.let { eq ->
            runCatching { eq.enabled = eqEnabled }
            val count = runCatching { eq.numberOfBands.toInt() }.getOrDefault(0)
            if (pendingBandLevels.size == count && count > 0) {
                val range = runCatching { eq.bandLevelRange }.getOrNull()
                if (range != null && range.size >= 2 && range[1] >= range[0]) {
                    for (i in 0 until count) {
                        val clamped = pendingBandLevels[i].coerceIn(range[0].toInt(), range[1].toInt()).toShort()
                        runCatching { eq.setBandLevel(i.toShort(), clamped) }
                    }
                }
            }
        }

        loudnessEnhancer?.let { le ->
            runCatching {
                le.setTargetGain(if (loudnessEnabled) 350 else 0)
                le.enabled = loudnessEnabled
            }
        }

        publishState()
    }

    @Synchronized
    fun setEqualizerEnabled(enabled: Boolean) {
        pendingEqEnabled = enabled
        runCatching { equalizer?.enabled = enabled }
        publishState()
    }

    @Synchronized
    fun setBandLevel(bandIndex: Short, levelMb: Short) {
        runCatching {
            equalizer?.let { eq ->
                val range = eq.bandLevelRange
                if (range.size >= 2 && range[1] >= range[0]) {
                    val clamped = levelMb.toInt().coerceIn(range[0].toInt(), range[1].toInt()).toShort()
                    eq.setBandLevel(bandIndex, clamped)
                }
            }
        }
        publishState()
    }

    @Synchronized
    fun resetBands() {
        runCatching {
            equalizer?.let { eq ->
                for (i in 0 until eq.numberOfBands) {
                    eq.setBandLevel(i.toShort(), 0)
                }
            }
        }
        publishState()
    }

    @Synchronized
    fun setLoudnessEnabled(enabled: Boolean) {
        pendingLoudnessEnabled = enabled
        runCatching {
            loudnessEnhancer?.let {
                it.setTargetGain(if (enabled) 350 else 0)
                it.enabled = enabled
            }
        }
        publishState()
    }

    fun serializeCurrentBandLevels(): String {
        val arr = JSONArray()
        _state.value.bands.forEach { arr.put(it.levelMb.toInt()) }
        return arr.toString()
    }

    fun getSystemEqualizerIntent(): Intent? {
        return runCatching {
            val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, currentSessionId)
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
            }
            if (intent.resolveActivity(context.packageManager) != null) intent else null
        }.getOrNull()
    }

    fun getActiveOutputDeviceLabel(
        strings: com.example.i18n.VerdantStrings = com.example.i18n.EnglishStrings
    ): String {
        return runCatching {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return@runCatching strings.outputDeviceGeneric
            val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val priority = listOf(
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER,
                AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            )
            val selected = priority.firstNotNullOfOrNull { type ->
                outputs.firstOrNull { it.type == type }
            } ?: outputs.firstOrNull()

            when (selected?.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !selected.productName.isNullOrBlank()) {
                        "Bluetooth · ${selected.productName}"
                    } else {
                        strings.outputBtGeneric
                    }
                }
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER -> "Bluetooth LE"
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_WIRED_HEADSET -> strings.outputWired
                AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_USB_DEVICE -> strings.outputUsb
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> strings.outputSpeaker
                else -> strings.outputDeviceGeneric
            }
        }.getOrDefault(strings.outputDeviceGeneric)
    }

    private fun publishState() {
        val eq = equalizer
        val bands = if (eq != null) {
            runCatching {
                val range = eq.bandLevelRange
                if (range.size < 2 || range[1] < range[0]) return@runCatching emptyList()
                val count = eq.numberOfBands.toInt()
                buildList {
                    for (i in 0 until count) {
                        val idx = i.toShort()
                        val freqHz = eq.getCenterFreq(idx) / 1000
                        val label = if (freqHz >= 1000) {
                            "${freqHz / 1000} kHz"
                        } else {
                            "$freqHz Hz"
                        }
                        add(
                            EqBandInfo(
                                index = idx,
                                centerFreqHz = freqHz,
                                label = label,
                                levelMb = eq.getBandLevel(idx),
                                minMb = range[0],
                                maxMb = range[1]
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val eqEnabledSafe = runCatching { eq?.enabled }.getOrNull() ?: pendingEqEnabled
        val loudnessEnabledSafe = runCatching { loudnessEnhancer?.enabled }.getOrNull() ?: pendingLoudnessEnabled

        _state.value = AudioEffectsState(
            eqAvailable = eq != null && bands.isNotEmpty(),
            eqEnabled = eqEnabledSafe,
            bands = bands,
            loudnessEnabled = loudnessEnabledSafe,
            loudnessAvailable = loudnessEnhancer != null,
            audioSessionId = currentSessionId
        )
    }

    @Synchronized
    fun release() {
        runCatching { equalizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        loudnessEnhancer = null
        currentSessionId = 0
    }

    private fun parseBandLevels(json: String): List<Int> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) add(arr.getInt(i))
            }
        }.getOrDefault(emptyList())
    }
}
