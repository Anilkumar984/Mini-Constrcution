package com.example.core.common

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tanh

enum class AlarmTone(
    val id: String,
    val label: String,
    val subtitle: String,
    val cycleMs: Int
) {
    ESCALATING("ESCALATING", "Escalating Beeps", "5 rising beeps, soft to loud", 2800),
    CONSTRUCTION("CONSTRUCTION", "Worksite Horn", "Bold RC construction backup horn", 2600),
    SIREN("SIREN", "Red Alert Siren", "Urgent sweeping high-low alert", 2700),
    CHIME("CHIME", "Bright Chime", "Clear ascending bell melody", 2500),
    RAPID("RAPID", "Urgent Pulse", "Fast sharp beeps for busy zones", 2400),
    BUZZER("BUZZER", "Stadium Buzzer", "Deep dual-pulse arcade buzzer", 2200);

    companion object {
        fun fromId(raw: String?): AlarmTone =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: ESCALATING
    }
}

enum class AlarmRepeat(val cycles: Int, val label: String) {
    ONCE(1, "Once"),
    FIVE(5, "5×"),
    TWELVE(12, "12×"),
    CONTINUOUS(999, "Until Stopped")
}

data class AlarmPreferences(
    val tone: AlarmTone = AlarmTone.ESCALATING,
    val volumePercent: Int = 100,
    val maxVolumeBoost: Boolean = true,
    val escalatingVolume: Boolean = true,
    val vibrate: Boolean = true,
    val redAlertFlash: Boolean = true,
    val repeatCycles: Int = AlarmRepeat.TWELVE.cycles
)

class AudioAlertManager(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val alarmScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var alarmJob: Job? = null

    @Volatile
    private var activeTrack: AudioTrack? = null

    @Volatile
    private var savedAlarmStreamVolume: Int? = null

    private var toneGenerator: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_ALARM, 100)
    }.getOrNull()

    private val _preferences = MutableStateFlow(loadPreferences())
    val preferences: StateFlow<AlarmPreferences> = _preferences.asStateFlow()

    private val _isRinging = MutableStateFlow(false)
    val isRinging: StateFlow<Boolean> = _isRinging.asStateFlow()

    private fun loadPreferences(): AlarmPreferences = AlarmPreferences(
        tone = AlarmTone.fromId(prefs.getString(KEY_TONE, AlarmTone.ESCALATING.id)),
        volumePercent = prefs.getInt(KEY_VOLUME, 100).coerceIn(10, 100),
        maxVolumeBoost = prefs.getBoolean(KEY_MAX_BOOST, true),
        escalatingVolume = prefs.getBoolean(KEY_ESCALATING, true),
        vibrate = prefs.getBoolean(KEY_VIBRATE, true),
        redAlertFlash = prefs.getBoolean(KEY_RED_FLASH, true),
        repeatCycles = prefs.getInt(KEY_REPEAT_CYCLES, AlarmRepeat.TWELVE.cycles).coerceIn(1, 999)
    )

    fun updatePreferences(transform: (AlarmPreferences) -> AlarmPreferences) {
        val next = transform(_preferences.value).let {
            it.copy(
                volumePercent = it.volumePercent.coerceIn(10, 100),
                repeatCycles = it.repeatCycles.coerceIn(1, 999)
            )
        }
        _preferences.value = next
        prefs.edit()
            .putString(KEY_TONE, next.tone.id)
            .putInt(KEY_VOLUME, next.volumePercent)
            .putBoolean(KEY_MAX_BOOST, next.maxVolumeBoost)
            .putBoolean(KEY_ESCALATING, next.escalatingVolume)
            .putBoolean(KEY_VIBRATE, next.vibrate)
            .putBoolean(KEY_RED_FLASH, next.redAlertFlash)
            .putInt(KEY_REPEAT_CYCLES, next.repeatCycles)
            .apply()
    }

    /**
     * Plays a single preview cycle of [tone] using current volume/boost settings.
     */
    fun previewTone(tone: AlarmTone) {
        stopAlarm()
        val config = _preferences.value.copy(tone = tone)
        _isRinging.value = true
        alarmJob = alarmScope.launch {
            applyStreamVolumeBoost(config.maxVolumeBoost)
            try {
                playSingleCycle(config)
            } finally {
                stopTrackAndVibration()
                restoreStreamVolume()
                _isRinging.value = false
            }
        }
    }

    /**
     * Starts a repeating time-up alarm using saved preferences until [stopAlarm] is called.
     */
    fun startAlarmLoop(maxCycles: Int? = null) {
        if (alarmJob?.isActive == true) return
        val config = _preferences.value
        val cycles = (maxCycles ?: config.repeatCycles).coerceIn(1, 999)
        _isRinging.value = true
        alarmJob = alarmScope.launch {
            applyStreamVolumeBoost(config.maxVolumeBoost)
            try {
                var cycle = 0
                while (isActive && cycle < cycles) {
                    val liveConfig = _preferences.value
                    playSingleCycle(liveConfig)
                    cycle++
                    if (cycle < cycles && isActive) {
                        val gapMs = if (liveConfig.tone == AlarmTone.SIREN) 320L else 580L
                        delay(gapMs)
                    }
                }
            } finally {
                stopTrackAndVibration()
                restoreStreamVolume()
                _isRinging.value = false
            }
        }
    }

    /** Immediately silences any active alarm audio and vibration and restores device stream volume. */
    fun stopAlarm() {
        val job = alarmJob
        alarmJob = null
        job?.cancel()
        stopTrackAndVibration()
        restoreStreamVolume()
        _isRinging.value = false
    }

    private fun applyStreamVolumeBoost(enableBoost: Boolean) {
        if (!enableBoost) return
        val am = audioManager ?: return
        runCatching {
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val currentVol = am.getStreamVolume(AudioManager.STREAM_ALARM)
            if (currentVol < maxVol) {
                if (savedAlarmStreamVolume == null) {
                    savedAlarmStreamVolume = currentVol
                }
                am.setStreamVolume(AudioManager.STREAM_ALARM, maxVol, 0)
            }
        }
    }

    private fun restoreStreamVolume() {
        val prev = savedAlarmStreamVolume ?: return
        savedAlarmStreamVolume = null
        runCatching {
            audioManager?.setStreamVolume(AudioManager.STREAM_ALARM, prev, 0)
        }
    }

    private suspend fun playSingleCycle(config: AlarmPreferences) = withContext(Dispatchers.Default) {
        if (config.vibrate) {
            triggerVibration(config.tone)
        }
        val playedPcm = playAlarmPcm(config)
        if (!playedPcm) {
            runCatching {
                repeat(5) { idx ->
                    val dur = 240 + idx * 30
                    toneGenerator?.startTone(
                        if (idx % 2 == 0) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_BEEP,
                        dur
                    )
                    delay((dur + 180).toLong())
                }
            }
        }
    }

    private suspend fun playAlarmPcm(config: AlarmPreferences): Boolean {
        val sampleRate = 44100
        val totalDurationMs = config.tone.cycleMs
        val totalSamples = (sampleRate * totalDurationMs) / 1000
        val pcm = ShortArray(totalSamples)
        val masterGain = (config.volumePercent / 100.0).coerceIn(0.1, 1.0)
        val boostDrive = if (config.maxVolumeBoost) 1.45 else 1.05

        when (config.tone) {
            AlarmTone.ESCALATING -> {
                data class Burst(val startMs: Int, val durMs: Int, val freqHz: Double, val ramp: Double)
                val bursts = listOf(
                    Burst(0, 260, 780.0, 0.30),
                    Burst(480, 280, 860.0, 0.46),
                    Burst(980, 320, 940.0, 0.64),
                    Burst(1520, 380, 1040.0, 0.84),
                    Burst(2120, 620, 1180.0, 1.00)
                )
                for (b in bursts) {
                    val vol = if (config.escalatingVolume) b.ramp else 1.0
                    addTone(pcm, sampleRate, b.startMs, b.durMs, b.freqHz, vol * masterGain, boostDrive) { f, t ->
                        0.72 * sin(2.0 * PI * f * t) + 0.22 * sin(2.0 * PI * f * 2.0 * t) + 0.06 * sin(2.0 * PI * f * 3.0 * t)
                    }
                }
            }

            AlarmTone.CONSTRUCTION -> {
                // Classic worksite dual-tone backup horn (loud, unmistakable outdoors)
                val starts = listOf(0, 560, 1120, 1680)
                starts.forEachIndexed { idx, startMs ->
                    val vol = if (config.escalatingVolume) (0.55 + idx * 0.15).coerceAtMost(1.0) else 1.0
                    addTone(pcm, sampleRate, startMs, 380, 1080.0, vol * masterGain, boostDrive) { f, t ->
                        0.55 * sin(2.0 * PI * f * t) +
                            0.28 * sin(2.0 * PI * (f * 1.25) * t) +
                            0.17 * sin(2.0 * PI * (f * 2.0) * t)
                    }
                }
            }

            AlarmTone.SIREN -> {
                // Urgent sweeping high-low red alert siren
                val fadeSamples = (sampleRate * 25) / 1000
                var phase = 0.0
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / sampleRate.toDouble()
                    val cyclePos = (t % 0.90) / 0.90
                    val sweep = if (cyclePos < 0.5) cyclePos * 2.0 else (1.0 - cyclePos) * 2.0
                    val freq = 680.0 + sweep * 780.0
                    phase += 2.0 * PI * freq / sampleRate.toDouble()
                    val env = when {
                        i < fadeSamples -> i.toDouble() / fadeSamples.toDouble()
                        i > totalSamples - fadeSamples -> (totalSamples - i).toDouble() / fadeSamples.toDouble()
                        else -> 1.0
                    }
                    val ramp = if (config.escalatingVolume) (0.55 + 0.45 * (i.toDouble() / totalSamples)) else 1.0
                    val raw = 0.72 * sin(phase) + 0.28 * sin(phase * 2.0)
                    val sample = tanh(raw * boostDrive) * env * ramp * masterGain * 0.96
                    pcm[i] = (sample * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }

            AlarmTone.CHIME -> {
                // Shimmering ascending bell triad (C6 - E6 - G6 - C7)
                val notes = listOf(
                    Triple(0, 520, 1046.50),
                    Triple(400, 520, 1318.51),
                    Triple(800, 580, 1567.98),
                    Triple(1280, 1100, 2093.00)
                )
                notes.forEachIndexed { idx, (startMs, durMs, freq) ->
                    val ramp = if (config.escalatingVolume) (0.65 + idx * 0.12).coerceAtMost(1.0) else 1.0
                    val startIdx = (startMs * sampleRate) / 1000
                    val len = (durMs * sampleRate) / 1000
                    val attack = (sampleRate * 10) / 1000
                    for (i in 0 until len) {
                        val pos = startIdx + i
                        if (pos >= totalSamples) break
                        val t = i.toDouble() / sampleRate.toDouble()
                        val env = if (i < attack) i.toDouble() / attack.toDouble()
                        else kotlin.math.exp(-3.4 * i.toDouble() / len.toDouble())
                        val bell = 0.65 * sin(2.0 * PI * freq * t) +
                            0.25 * sin(2.0 * PI * freq * 2.0 * t) +
                            0.10 * sin(2.0 * PI * freq * 3.0 * t)
                        val mixed = (pcm[pos].toDouble() / Short.MAX_VALUE) +
                            tanh(bell * boostDrive) * env * ramp * masterGain * 0.78
                        pcm[pos] = (mixed.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
                    }
                }
            }

            AlarmTone.RAPID -> {
                // Fast high-energy radar/timer pulses (3 quick groups of 3 beeps)
                val groups = listOf(0, 780, 1560)
                groups.forEachIndexed { gIdx, base ->
                    val ramp = if (config.escalatingVolume) (0.55 + gIdx * 0.22).coerceAtMost(1.0) else 1.0
                    listOf(0, 180, 360).forEach { offset ->
                        val freq = 1120.0 + gIdx * 160.0
                        addTone(pcm, sampleRate, base + offset, 120, freq, ramp * masterGain, boostDrive) { f, t ->
                            0.74 * sin(2.0 * PI * f * t) + 0.26 * sin(2.0 * PI * f * 2.0 * t)
                        }
                    }
                }
            }

            AlarmTone.BUZZER -> {
                // Deep punchy stadium/arcade dual buzzer
                val bursts = listOf(0 to 720, 980 to 960)
                bursts.forEachIndexed { idx, (startMs, durMs) ->
                    val ramp = if (config.escalatingVolume) (0.68 + idx * 0.32).coerceAtMost(1.0) else 1.0
                    addTone(pcm, sampleRate, startMs, durMs, 440.0, ramp * masterGain, boostDrive * 1.15) { f, t ->
                        0.46 * sin(2.0 * PI * f * t) +
                            0.30 * sin(2.0 * PI * (f * 1.5) * t) +
                            0.24 * sin(2.0 * PI * (f * 2.0) * t)
                    }
                }
            }
        }

        val track = runCatching {
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            AudioTrack(
                audioAttrs,
                format,
                pcm.size * 2,
                AudioTrack.MODE_STATIC,
                AudioManager.AUDIO_SESSION_ID_GENERATE
            ).apply {
                write(pcm, 0, pcm.size)
                play()
            }
        }.getOrNull() ?: return false

        activeTrack = track
        return try {
            delay((totalDurationMs + 120).toLong())
            true
        } finally {
            if (activeTrack === track) activeTrack = null
            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    private fun addTone(
        pcm: ShortArray,
        sampleRate: Int,
        startMs: Int,
        durMs: Int,
        freqHz: Double,
        volume: Double,
        drive: Double,
        waveFn: (Double, Double) -> Double
    ) {
        val startIdx = (startMs * sampleRate) / 1000
        val len = (durMs * sampleRate) / 1000
        val fadeSamples = (sampleRate * 16) / 1000
        for (i in 0 until len) {
            val idx = startIdx + i
            if (idx >= pcm.size) break
            val t = i.toDouble() / sampleRate.toDouble()
            val env = when {
                i < fadeSamples -> i.toDouble() / fadeSamples.toDouble()
                i > len - fadeSamples -> (len - i).toDouble() / fadeSamples.toDouble()
                else -> 1.0
            }
            val wave = tanh(waveFn(freqHz, t) * drive)
            val sample = (wave * env * volume * Short.MAX_VALUE * 0.96).toInt()
            pcm[idx] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun stopTrackAndVibration() {
        val track = activeTrack
        activeTrack = null
        runCatching {
            track?.pause()
            track?.flush()
            track?.stop()
            track?.release()
        }
        runCatching { toneGenerator?.stopTone() }
        runCatching { getVibrator()?.cancel() }
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun triggerVibration(tone: AlarmTone) {
        runCatching {
            val vibrator = getVibrator() ?: return
            val (timings, amplitudes) = when (tone) {
                AlarmTone.CONSTRUCTION ->
                    longArrayOf(0, 380, 180, 380, 180, 380, 180, 380) to
                        intArrayOf(0, 180, 0, 210, 0, 235, 0, 255)
                AlarmTone.SIREN ->
                    longArrayOf(0, 450, 120, 450, 120, 450, 120, 550) to
                        intArrayOf(0, 255, 0, 255, 0, 255, 0, 255)
                AlarmTone.RAPID ->
                    longArrayOf(0, 120, 60, 120, 60, 120, 260, 120, 60, 120, 60, 120, 260, 140, 60, 140, 60, 140) to
                        intArrayOf(0, 190, 0, 190, 0, 190, 0, 230, 0, 230, 0, 230, 0, 255, 0, 255, 0, 255)
                AlarmTone.CHIME ->
                    longArrayOf(0, 160, 240, 160, 240, 180, 240, 360) to
                        intArrayOf(0, 90, 0, 125, 0, 165, 0, 210)
                AlarmTone.BUZZER ->
                    longArrayOf(0, 700, 260, 900) to intArrayOf(0, 240, 0, 255)
                AlarmTone.ESCALATING ->
                    longArrayOf(0, 220, 260, 240, 260, 280, 260, 340, 260, 520) to
                        intArrayOf(0, 90, 0, 130, 0, 175, 0, 220, 0, 255)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        }
    }

    fun release() {
        stopAlarm()
        alarmScope.cancel()
        toneGenerator?.release()
        toneGenerator = null
    }

    companion object {
        private const val PREFS_NAME = "mcz_alarm_prefs"
        private const val KEY_TONE = "alarm_tone"
        private const val KEY_VOLUME = "alarm_volume_pct"
        private const val KEY_MAX_BOOST = "alarm_max_boost"
        private const val KEY_ESCALATING = "alarm_escalating"
        private const val KEY_VIBRATE = "alarm_vibrate"
        private const val KEY_RED_FLASH = "alarm_red_flash"
        private const val KEY_REPEAT_CYCLES = "alarm_repeat_cycles"
    }
}
