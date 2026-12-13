package com.samyukthayoga.studio.ui.screens.breathing

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.samyukthayoga.studio.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class CycleLoopPattern {
    DOUBLE,
    TRIPLE
}

private data class VoiceSliceWindow(
    val offsetSec: Double,
    val durationSec: Double
)

internal data class DecodedVoiceAudio(
    val sampleRate: Int,
    val channels: Int,
    val samples: ShortArray
)

private data class VoiceProfileSpec(
    val isMale: Boolean,
    val pitch: Float,
    val speechRate: Float,
    val playTone: Boolean,
    val toneMultiplier: Float,
    val wavRateMultiplier: Float
)

private data class PendingSpeechCue(
    val text: String,
    val volume: Float,
    val trackId: String,
    val speechRateOverride: Float?
)

/**
 * Real-time Android audio engine for guided pranayama & mindfulness voice cues (Studio Voice Cues
 * and Gentle Male Chime profiles, plus bundled studio WAV slices for Triple/Double breathing)
 * and 5 procedurally synthesized stereo calming ambience soundscapes.
 */
class BreathingAudioEngine(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var ttsReady = false

    @Volatile
    private var ttsInitFailed = false

    @Volatile
    private var pendingSpeech: PendingSpeechCue? = null

    @Volatile
    private var tts: TextToSpeech? = TextToSpeech(appContext, this)

    @Volatile
    private var cachedFemaleVoice: Voice? = null

    @Volatile
    private var cachedMaleVoice: Voice? = null

    @Volatile
    private var hasHighQualityFemaleTts = false

    @Volatile
    private var hasHighQualityMaleTts = false

    @Volatile
    private var decodedVoiceAudio: DecodedVoiceAudio? = null

    @Volatile
    private var decodedPremAudio: DecodedVoiceAudio? = null

    @Volatile
    private var decodedDoubleAudio: DecodedVoiceAudio? = null

    @Volatile
    private var activeVoiceTrack: AudioTrack? = null

    @Volatile
    private var voiceVolume: Float = 0.85f

    @Volatile
    private var ambienceVolume: Float = 0.55f

    @Volatile
    private var activeTrackId: String? = null

    @Volatile
    private var mediaAmbiencePlayer: MediaPlayer? = null

    @Volatile
    private var mediaVoiceGuidancePlayer: MediaPlayer? = null

    @Volatile
    private var activeVoiceTrackId: String? = null

    @Volatile
    private var activeCyclePattern: CycleLoopPattern? = null

    @Volatile
    private var stopCycleLoopRequested = false

    private val cycleLoopGeneration = AtomicLong(0L)
    private val voiceSliceGeneration = AtomicLong(0L)

    private var ambienceJob: Job? = null
    private var chimeJob: Job? = null
    private var voiceSliceJob: Job? = null
    private var cycleLoopJob: Job? = null

    init {
        engineScope.launch(Dispatchers.IO) {
            decodedVoiceAudio = loadWavResource(R.raw.breathing_voice_cues)
            decodedPremAudio = loadWavResource(R.raw.prem_breathing_cues)
            decodedDoubleAudio = loadWavResource(R.raw.double_breathing_cues)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val engine = tts ?: return
            val result = engine.setLanguage(Locale.US).let { res ->
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.ENGLISH)
                } else res
            }.let { res ->
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.getDefault())
                } else res
            }
            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                runCatching {
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                }
                engine.setSpeechRate(0.90f)
                engine.setPitch(1.0f)
                resolveGenderVoices(engine)
                ttsReady = true
                ttsInitFailed = false
                val queued = pendingSpeech
                pendingSpeech = null
                if (queued != null && queued.text.isNotBlank()) {
                    val profile = VOICE_PROFILES[queued.trackId] ?: DEFAULT_VOICE_PROFILE
                    configureVoiceForProfile(engine, profile, queued.speechRateOverride)
                    speakText(queued.text, queued.volume)
                }
            } else {
                ttsInitFailed = true
            }
        } else {
            ttsInitFailed = true
        }
    }

    private fun resolveGenderVoices(engine: TextToSpeech) {
        runCatching {
            val voices = engine.voices ?: return
            val englishVoices = voices.filter {
                it.locale?.language?.equals("en", ignoreCase = true) == true
            }.sortedWith(
                compareByDescending<Voice> { it.quality }
                    .thenBy { it.isNetworkConnectionRequired }
                    .thenBy { it.latency }
            )

            fun isNaturalVoice(v: Voice): Boolean {
                val n = v.name.lowercase(Locale.US)
                val looksRobotic = n.contains("espeak") || n.contains("pico") || n.contains("svox")
                return !looksRobotic &&
                    !v.isNetworkConnectionRequired &&
                    v.quality >= Voice.QUALITY_VERY_HIGH
            }

            val localFallback = englishVoices.filterNot { it.isNetworkConnectionRequired }.ifEmpty { englishVoices }

            cachedFemaleVoice = englishVoices.firstOrNull { v ->
                val n = v.name.lowercase(Locale.US)
                isNaturalVoice(v) && (
                    n.contains("female") || n.contains("-sfg") || n.contains("-tpf") ||
                        n.contains("-iob") || n.contains("-iol") || n.endsWith("#female_1") ||
                        n.contains("neural") || n.contains("wavenet")
                    )
            } ?: localFallback.firstOrNull { v ->
                val n = v.name.lowercase(Locale.US)
                n.contains("female") || n.contains("-sfg") || n.contains("-tpf") ||
                    n.contains("-iob") || n.contains("-iol") || n.endsWith("#female_1")
            } ?: localFallback.firstOrNull()

            cachedMaleVoice = englishVoices.firstOrNull { v ->
                val n = v.name.lowercase(Locale.US)
                isNaturalVoice(v) && (
                    (n.contains("male") && !n.contains("female")) ||
                        n.contains("-sfb") || n.contains("-tpd") || n.contains("-iom") ||
                        n.endsWith("#male_1")
                    )
            } ?: localFallback.firstOrNull { v ->
                val n = v.name.lowercase(Locale.US)
                (n.contains("male") && !n.contains("female")) ||
                    n.contains("-sfb") || n.contains("-tpd") || n.contains("-iom") ||
                    n.endsWith("#male_1")
            } ?: localFallback.lastOrNull { it != cachedFemaleVoice } ?: localFallback.firstOrNull()

            hasHighQualityFemaleTts = cachedFemaleVoice?.let(::isNaturalVoice) == true
            hasHighQualityMaleTts = cachedMaleVoice?.let(::isNaturalVoice) == true
        }
    }

    private fun configureVoiceForProfile(
        engine: TextToSpeech,
        profile: VoiceProfileSpec,
        speechRateOverride: Float? = null
    ) {
        runCatching {
            val targetVoice = if (profile.isMale) cachedMaleVoice else cachedFemaleVoice
            if (targetVoice != null) {
                engine.voice = targetVoice
            }
            // Keep natural human pitch & calm cadence
            engine.setPitch(profile.pitch.coerceIn(0.94f, 1.04f))
            val rate = (speechRateOverride ?: profile.speechRate).coerceIn(0.80f, 0.96f)
            engine.setSpeechRate(rate)
        }
    }

    private fun hasNaturalTtsFor(profile: VoiceProfileSpec): Boolean {
        if (!ttsReady) return false
        return if (profile.isMale) hasHighQualityMaleTts else hasHighQualityFemaleTts
    }

    fun setVoiceVolume(volume: Float) {
        voiceVolume = volume.coerceIn(0f, 1f)
        val scaled = (voiceVolume * 0.72f).coerceIn(0f, 1f)
        runCatching { mediaVoiceGuidancePlayer?.setVolume(scaled, scaled) }
    }

    fun setAmbienceVolume(volume: Float) {
        ambienceVolume = volume.coerceIn(0f, 1f)
        val scaled = (ambienceVolume * 0.72f).coerceIn(0f, 1f)
        runCatching { mediaAmbiencePlayer?.setVolume(scaled, scaled) }
    }

    fun playPhaseCue(
        phase: BreathPhase,
        voiceEnabled: Boolean,
        volume: Float,
        trackId: String = DEFAULT_VOICE_TRACK_ID
    ) {
        voiceVolume = volume.coerceIn(0f, 1f)
        if (voiceVolume <= 0.01f) return

        val profile = VOICE_PROFILES[trackId] ?: DEFAULT_VOICE_PROFILE

        if (!voiceEnabled) {
            playToneSequence(
                notes = listOf(phase.chimeFreqHz to 0L),
                durationMs = 780,
                peakGain = 0.055f * voiceVolume
            )
            return
        }

        if (profile.playTone) {
            val freq = (phase.chimeFreqHz * profile.toneMultiplier).coerceIn(190f, 720f)
            playToneSequence(
                notes = listOf(freq to 0L),
                durationMs = 760,
                peakGain = 0.042f * voiceVolume
            )
        }

        // Prefer bundled human studio voice; only use on-device TTS for male profiles
        // when a local VERY_HIGH-quality natural voice is available.
        if (profile.isMale && hasNaturalTtsFor(profile)) {
            tts?.let { configureVoiceForProfile(it, profile) }
            speakText(phase.voiceText, voiceVolume)
            return
        }

        val voiceAudio = decodedVoiceAudio ?: loadWavResource(R.raw.breathing_voice_cues)?.also {
            decodedVoiceAudio = it
        }
        if (voiceAudio != null) {
            playBundledVoiceSlice(
                audio = voiceAudio,
                phase = phase,
                volume = voiceVolume,
                rateMultiplier = if (profile.isMale) 0.92f else 1.0f
            )
            return
        }

        if (ttsReady) {
            tts?.let { configureVoiceForProfile(it, profile) }
            speakText(phase.voiceText, voiceVolume)
        }
    }

    fun playVoiceTrackPreview(trackId: String, volume: Float) {
        voiceVolume = volume.coerceIn(0f, 1f)
        if (voiceVolume <= 0.01f) return
        val profile = VOICE_PROFILES[trackId] ?: DEFAULT_VOICE_PROFILE

        if (profile.playTone) {
            val freq = (BreathPhase.INHALE.chimeFreqHz * profile.toneMultiplier).coerceIn(190f, 720f)
            playToneSequence(
                notes = listOf(freq to 0L),
                durationMs = 720,
                peakGain = 0.048f * voiceVolume
            )
        } else {
            chimeJob?.cancel()
        }

        if (profile.isMale && hasNaturalTtsFor(profile)) {
            tts?.let { configureVoiceForProfile(it, profile) }
            speakText("Breathe in", voiceVolume)
            return
        }

        val voiceAudio = decodedVoiceAudio ?: loadWavResource(R.raw.breathing_voice_cues)?.also {
            decodedVoiceAudio = it
        }
        if (voiceAudio != null) {
            playBundledVoiceSlice(
                audio = voiceAudio,
                phase = BreathPhase.INHALE,
                volume = voiceVolume,
                rateMultiplier = if (profile.isMale) 0.92f else 1.0f
            )
        } else if (ttsReady) {
            tts?.let { configureVoiceForProfile(it, profile) }
            speakText("Breathe in", voiceVolume)
        }
    }

    fun playMindfulnessVoiceGuidance(
        text: String,
        chimeFreqHz: Float,
        voiceEnabled: Boolean,
        volume: Float,
        trackId: String = DEFAULT_VOICE_TRACK_ID,
        playChime: Boolean = true,
        speechRateOverride: Float = 0.86f
    ) {
        voiceVolume = volume.coerceIn(0f, 1f)
        if (voiceVolume <= 0.01f) return
        val profile = VOICE_PROFILES[trackId] ?: DEFAULT_VOICE_PROFILE

        if (playChime && (!voiceEnabled || profile.playTone || !ttsReady)) {
            val freq = (chimeFreqHz * profile.toneMultiplier).coerceIn(190f, 720f)
            playToneSequence(
                notes = listOf(freq to 0L),
                durationMs = 820,
                peakGain = 0.048f * voiceVolume
            )
        }
        if (voiceEnabled && text.isNotBlank()) {
            val spokenVolume = (voiceVolume * 0.92f).coerceIn(0f, 1f)
            if (ttsReady) {
                pendingSpeech = null
                tts?.let { configureVoiceForProfile(it, profile, speechRateOverride) }
                speakText(text, spokenVolume)
            } else if (!ttsInitFailed) {
                pendingSpeech = PendingSpeechCue(
                    text = text,
                    volume = spokenVolume,
                    trackId = trackId,
                    speechRateOverride = speechRateOverride
                )
            }
        }
    }

    fun playEyeCue(
        text: String,
        chimeFreqHz: Float,
        voiceEnabled: Boolean,
        volume: Float,
        trackId: String = DEFAULT_VOICE_TRACK_ID
    ) {
        playMindfulnessVoiceGuidance(
            text = text,
            chimeFreqHz = chimeFreqHz,
            voiceEnabled = voiceEnabled,
            volume = volume,
            trackId = trackId,
            playChime = true
        )
    }

    /**
     * Plays Double or Triple breathing cues as a single continuous sample-accurate streaming
     * AudioTrack synchronized to [elapsedMs], eliminating slice-boundary clicks, gaps, and
     * clipping across rapid phase switches (e.g. Double Breathing 0s -> 3.0s -> 4.2s -> 9.5s).
     */
    fun startOrSyncCycleLoop(
        pattern: CycleLoopPattern,
        elapsedMs: Long,
        volume: Float,
        voiceEnabled: Boolean,
        forceResync: Boolean = false
    ) {
        voiceVolume = volume.coerceIn(0f, 1f)
        if (!voiceEnabled || voiceVolume <= 0.01f) {
            stopCycleLoop()
            return
        }

        if (!forceResync && activeCyclePattern == pattern && cycleLoopJob?.isActive == true && !stopCycleLoopRequested) {
            return
        }

        cancelActiveVoiceSliceAsync()
        stopCycleLoopRequested = false
        activeCyclePattern = pattern
        val generation = cycleLoopGeneration.incrementAndGet()
        val previousJob = cycleLoopJob
        val callTimeNs = System.nanoTime()
        cycleLoopJob = engineScope.launch(Dispatchers.Default) {
            runCatching { previousJob?.join() }
            if (!isActive || cycleLoopGeneration.get() != generation || stopCycleLoopRequested) return@launch
            val audio = when (pattern) {
                CycleLoopPattern.DOUBLE -> decodedDoubleAudio ?: loadWavResource(R.raw.double_breathing_cues)?.also {
                    decodedDoubleAudio = it
                }
                CycleLoopPattern.TRIPLE -> decodedPremAudio ?: loadWavResource(R.raw.prem_breathing_cues)?.also {
                    decodedPremAudio = it
                }
            } ?: return@launch
            val waitDeltaMs = ((System.nanoTime() - callTimeNs) / 1_000_000L).coerceAtLeast(0L)
            runContinuousCycleAudioLoop(
                audio = audio,
                initialElapsedMs = elapsedMs + waitDeltaMs,
                generation = generation
            )
        }
    }

    fun isCycleLoopRunning(pattern: CycleLoopPattern): Boolean {
        return activeCyclePattern == pattern && cycleLoopJob?.isActive == true && !stopCycleLoopRequested
    }

    fun stopCycleLoop() {
        activeCyclePattern = null
        stopCycleLoopRequested = true
        cycleLoopGeneration.incrementAndGet()
    }

    fun playPremCue(cueKey: String, volume: Float, voiceEnabled: Boolean = true) {
        voiceVolume = volume.coerceIn(0f, 1f)
        if (voiceVolume <= 0.01f) return

        if (voiceEnabled) {
            if (isCycleLoopRunning(CycleLoopPattern.TRIPLE)) return
            val premAudio = decodedPremAudio
            val window = PREM_SLICES[cueKey]
            if (premAudio != null && window != null) {
                playSlicedAudio(
                    audio = premAudio,
                    window = window,
                    volume = voiceVolume,
                    contentType = AudioAttributes.CONTENT_TYPE_MUSIC
                )
                return
            }
        } else {
            stopCycleLoop()
            cancelActiveVoiceSliceAsync()
        }

        val fallbackFreq = when (cueKey) {
            "prem_sip_1" -> 396f
            "prem_sip_2" -> 440f
            "prem_sip_3" -> 495f
            else -> 330f
        }
        val fallbackDur = if (cueKey == "prem_release") 1200 else 340
        playToneSequence(
            listOf(fallbackFreq to 0L),
            durationMs = fallbackDur,
            peakGain = (if (voiceEnabled) 0.055f else 0.040f) * voiceVolume
        )
    }

    fun playTripleCue(cueKey: String, volume: Float, voiceEnabled: Boolean = true) =
        playPremCue(cueKey, volume, voiceEnabled)

    fun playDoubleCue(cueKey: String, volume: Float, voiceEnabled: Boolean = true) {
        voiceVolume = volume.coerceIn(0f, 1f)
        if (voiceVolume <= 0.01f) return

        if (voiceEnabled) {
            if (isCycleLoopRunning(CycleLoopPattern.DOUBLE)) return
            val doubleAudio = decodedDoubleAudio
            val window = DOUBLE_SLICES[cueKey]
            if (doubleAudio != null && window != null) {
                playSlicedAudio(
                    audio = doubleAudio,
                    window = window,
                    volume = voiceVolume,
                    contentType = AudioAttributes.CONTENT_TYPE_MUSIC
                )
                return
            }
        } else {
            stopCycleLoop()
            cancelActiveVoiceSliceAsync()
        }

        val fallbackFreq = when (cueKey) {
            "double_in" -> 360f
            "double_topup" -> 440f
            else -> 280f
        }
        val fallbackDur = if (cueKey == "double_sigh") 1600 else 540
        playToneSequence(
            listOf(fallbackFreq to 0L),
            durationMs = fallbackDur,
            peakGain = (if (voiceEnabled) 0.055f else 0.040f) * voiceVolume
        )
    }

    fun playCompleteCue(
        voiceEnabled: Boolean,
        volume: Float,
        trackId: String = DEFAULT_VOICE_TRACK_ID,
        customText: String = "Session complete"
    ) {
        voiceVolume = volume.coerceIn(0f, 1f)
        if (voiceVolume <= 0.01f) return

        val profile = VOICE_PROFILES[trackId] ?: DEFAULT_VOICE_PROFILE
        if (!voiceEnabled || profile.playTone || !ttsReady) {
            val peak = 0.075f * voiceVolume
            val m = profile.toneMultiplier
            playToneSequence(
                listOf(
                    (396f * m).coerceIn(190f, 720f) to 0L,
                    (495f * m).coerceIn(220f, 820f) to 240L,
                    (594f * m).coerceIn(260f, 920f) to 480L
                ),
                durationMs = 1200,
                peakGain = peak
            )
        }
        if (voiceEnabled && customText.isNotBlank()) {
            val spokenVolume = (voiceVolume * 0.88f).coerceIn(0f, 1f)
            if (ttsReady) {
                pendingSpeech = null
                tts?.let { configureVoiceForProfile(it, profile, speechRateOverride = 0.88f) }
                speakText(customText, spokenVolume)
            } else if (!ttsInitFailed) {
                pendingSpeech = PendingSpeechCue(
                    text = customText,
                    volume = spokenVolume,
                    trackId = trackId,
                    speechRateOverride = 0.88f
                )
            }
        }
    }

    fun stopVoiceCues() {
        pendingSpeech = null
        stopCycleLoop()
        cancelActiveVoiceSliceAsync()
        chimeJob?.cancel()
        runCatching { tts?.stop() }
    }

    fun syncAmbience(shouldPlay: Boolean, trackId: String, volume: Float) {
        ambienceVolume = volume.coerceIn(0f, 1f)
        if (!shouldPlay || ambienceVolume <= 0.005f) {
            stopAmbience()
            return
        }

        val bundledRes = BUNDLED_AMBIENCE_RES[trackId]
        if (bundledRes != null) {
            val scaled = (ambienceVolume * 0.72f).coerceIn(0f, 1f)
            val existing = mediaAmbiencePlayer
            if (existing != null && activeTrackId == trackId) {
                runCatching { existing.setVolume(scaled, scaled) }
                return
            }
            stopAmbience()
            activeTrackId = trackId
            startBundledAmbiencePlayer(bundledRes, scaled)
            return
        }

        if (ambienceJob?.isActive == true && activeTrackId == trackId) {
            return
        }
        stopAmbience()
        activeTrackId = trackId
        ambienceJob = engineScope.launch {
            runAmbienceSynthesizer(trackId)
        }
    }

    fun stopAmbience() {
        activeTrackId = null
        ambienceJob?.cancel()
        ambienceJob = null
        val player = mediaAmbiencePlayer
        mediaAmbiencePlayer = null
        if (player != null) {
            runCatching {
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
    }

    fun syncVoiceGuidance(shouldPlay: Boolean, trackId: String, volume: Float) {
        voiceVolume = volume.coerceIn(0f, 1f)
        // Voice guidance uses clear voice cues & gentle cue tones without any looping soundscape.
        stopVoiceGuidanceTrack()
    }

    fun stopVoiceGuidanceTrack() {
        activeVoiceTrackId = null
        val player = mediaVoiceGuidancePlayer
        mediaVoiceGuidancePlayer = null
        if (player != null) {
            runCatching {
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
    }

    private fun startBundledAmbiencePlayer(resId: Int, volume: Float) {
        val player = runCatching {
            val afd = appContext.resources.openRawResourceFd(resId) ?: return
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                isLooping = true
                prepare()
                setVolume(volume, volume)
                start()
            }
        }.getOrNull()
        if (player != null) {
            mediaAmbiencePlayer = player
        }
    }

    fun release() {
        stopAmbience()
        stopVoiceGuidanceTrack()
        stopVoiceCues()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsReady = false
        engineScope.cancel()
    }

    private fun runContinuousCycleAudioLoop(
        audio: DecodedVoiceAudio,
        initialElapsedMs: Long,
        generation: Long
    ) {
        val totalFrames = audio.samples.size / audio.channels
        if (totalFrames <= 0) return

        val channelMask = if (audio.channels == 1) {
            AudioFormat.CHANNEL_OUT_MONO
        } else {
            AudioFormat.CHANNEL_OUT_STEREO
        }
        val chunkFrames = 512
        val minBuf = AudioTrack.getMinBufferSize(
            audio.sampleRate,
            channelMask,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(chunkFrames * audio.channels * 4)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(audio.sampleRate)
                        .setChannelMask(channelMask)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        val cycleDurationMs = ((totalFrames.toDouble() / audio.sampleRate) * 1000.0).coerceAtLeast(1.0)
        val posMs = ((initialElapsedMs.toDouble() % cycleDurationMs) + cycleDurationMs) % cycleDurationMs
        var frameCursor = ((posMs / 1000.0) * audio.sampleRate).roundToInt().coerceIn(0, totalFrames - 1)

        val edgeFadeFrames = (audio.sampleRate * 0.012).roundToInt().coerceIn(1, totalFrames / 8)
        val startFadeStep = 1f / (audio.sampleRate * 0.035f).coerceAtLeast(1f)
        val stopFadeStep = 1f / (audio.sampleRate * 0.035f).coerceAtLeast(1f)

        var startEnvelope = 0f
        var stopEnvelope = 1f
        var smoothedVol = voiceVolume
        val pcm = ShortArray(chunkFrames * audio.channels)

        try {
            track.play()
            while (engineScope.isActive && cycleLoopGeneration.get() == generation) {
                val stopping = stopCycleLoopRequested
                val targetVol = if (stopping) 0f else voiceVolume

                for (f in 0 until chunkFrames) {
                    if (startEnvelope < 1f) {
                        startEnvelope = (startEnvelope + startFadeStep).coerceAtMost(1f)
                    }
                    if (stopping) {
                        stopEnvelope = (stopEnvelope - stopFadeStep).coerceAtLeast(0f)
                    }
                    smoothedVol += (targetVol - smoothedVol) * 0.0025f

                    val edgeEnv = when {
                        frameCursor < edgeFadeFrames -> {
                            val u = frameCursor.toFloat() / edgeFadeFrames
                            0.5f - 0.5f * cos(PI * u).toFloat()
                        }
                        frameCursor >= totalFrames - edgeFadeFrames -> {
                            val rem = (totalFrames - 1 - frameCursor).coerceAtLeast(0)
                            val u = rem.toFloat() / edgeFadeFrames
                            0.5f - 0.5f * cos(PI * u).toFloat()
                        }
                        else -> 1f
                    }

                    val gain = startEnvelope * stopEnvelope * smoothedVol * edgeEnv * 0.90f
                    val srcBase = frameCursor * audio.channels
                    val dstBase = f * audio.channels
                    for (c in 0 until audio.channels) {
                        val s = (audio.samples[srcBase + c] * gain).roundToInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        pcm[dstBase + c] = s.toShort()
                    }

                    frameCursor++
                    if (frameCursor >= totalFrames) {
                        frameCursor = 0
                    }
                }

                val written = track.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
                if (written < 0) break
                if (stopping && stopEnvelope <= 0.001f) break
            }
        } finally {
            releaseAudioTrackSafely(track)
        }
    }

    private fun cancelActiveVoiceSliceAsync() {
        voiceSliceGeneration.incrementAndGet()
        voiceSliceJob?.cancel()
        val current = activeVoiceTrack ?: return
        activeVoiceTrack = null
        engineScope.launch(Dispatchers.Default) {
            releaseAudioTrackSafely(current)
        }
    }

    private fun releaseAudioTrackSafely(track: AudioTrack) {
        runCatching {
            track.pause()
            track.flush()
            track.stop()
            track.release()
        }
    }

    private fun playBundledVoiceSlice(
        audio: DecodedVoiceAudio,
        phase: BreathPhase,
        volume: Float,
        rateMultiplier: Float = 1.0f
    ) {
        val window = VOICE_SLICES[phase] ?: return
        playSlicedAudio(
            audio = audio,
            window = window,
            volume = volume,
            contentType = AudioAttributes.CONTENT_TYPE_SPEECH,
            rateMultiplier = rateMultiplier
        )
    }

    private fun playSlicedAudio(
        audio: DecodedVoiceAudio,
        window: VoiceSliceWindow,
        volume: Float,
        contentType: Int,
        rateMultiplier: Float = 1.0f
    ) {
        val generation = voiceSliceGeneration.incrementAndGet()
        voiceSliceJob?.cancel()
        val previousTrack = activeVoiceTrack
        activeVoiceTrack = null

        voiceSliceJob = engineScope.launch(Dispatchers.Default) {
            if (previousTrack != null) {
                releaseAudioTrackSafely(previousTrack)
            }
            if (!isActive || voiceSliceGeneration.get() != generation) return@launch

            val totalFrames = audio.samples.size / audio.channels
            val startFrame = (window.offsetSec * audio.sampleRate).roundToInt().coerceIn(0, (totalFrames - 1).coerceAtLeast(0))
            val requestedFrames = (window.durationSec * audio.sampleRate).roundToInt().coerceAtLeast(1)
            val availableFrames = (totalFrames - startFrame).coerceAtLeast(0)
            val frameCount = min(requestedFrames, availableFrames)
            if (frameCount <= 0) return@launch

            val fadeInFrames = (audio.sampleRate * 0.024).roundToInt().coerceAtLeast(1)
            val fadeOutFrames = (audio.sampleRate * 0.048).roundToInt().coerceAtLeast(1)
            val headroom = 0.85f

            val sliced = ShortArray(frameCount * audio.channels)
            val lpPrev = FloatArray(audio.channels)
            for (f in 0 until frameCount) {
                val envIn = if (f < fadeInFrames) {
                    val u = f.toFloat() / fadeInFrames
                    0.5f - 0.5f * cos(PI * u).toFloat()
                } else {
                    1f
                }
                val framesFromEnd = frameCount - 1 - f
                val envOut = if (framesFromEnd < fadeOutFrames) {
                    val u = framesFromEnd.toFloat() / fadeOutFrames
                    0.5f - 0.5f * cos(PI * u).toFloat()
                } else {
                    1f
                }
                val gain = min(envIn, envOut) * volume * headroom

                val srcBase = (startFrame + f) * audio.channels
                val dstBase = f * audio.channels
                for (c in 0 until audio.channels) {
                    val raw = audio.samples[srcBase + c].toFloat()
                    // Gentle warm low-pass smoothing to tame sibilant peaks
                    val warm = 0.86f * raw + 0.14f * lpPrev[c]
                    lpPrev[c] = warm
                    val sample = (warm * gain).roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    sliced[dstBase + c] = sample.toShort()
                }
            }

            if (!isActive || voiceSliceGeneration.get() != generation) return@launch

            val channelMask = if (audio.channels == 1) {
                AudioFormat.CHANNEL_OUT_MONO
            } else {
                AudioFormat.CHANNEL_OUT_STEREO
            }
            val bufferBytes = sliced.size * 2
            val effectiveRate = (audio.sampleRate * rateMultiplier).roundToInt().coerceIn(8000, 96000)
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(contentType)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(effectiveRate)
                            .setChannelMask(channelMask)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            }.getOrNull() ?: return@launch

            if (!isActive || voiceSliceGeneration.get() != generation) {
                releaseAudioTrackSafely(track)
                return@launch
            }

            activeVoiceTrack = track
            val playDurationMs = ((frameCount.toDouble() / effectiveRate) * 1000.0).roundToInt() + 40
            runCatching {
                track.write(sliced, 0, sliced.size)
                track.play()
                delay(playDurationMs.toLong())
            }
            if (activeVoiceTrack === track) {
                activeVoiceTrack = null
            }
            releaseAudioTrackSafely(track)
        }
    }

    private fun loadWavResource(resId: Int): DecodedVoiceAudio? {
        return runCatching {
            val bytes = appContext.resources.openRawResource(resId).use { it.readBytes() }
            parseWavBytes(bytes)
        }.getOrNull()
    }

    private fun speakText(text: String, volume: Float) {
        val engine = tts ?: return
        runCatching {
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1f))
            }
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "breath_cue_${System.nanoTime()}")
        }
    }

    private fun playToneSequence(
        notes: List<Pair<Float, Long>>,
        durationMs: Int,
        peakGain: Float
    ) {
        if (peakGain <= 0.001f) return
        chimeJob?.cancel()
        chimeJob = engineScope.launch {
            for ((freq, delayMs) in notes) {
                if (!isActive) break
                if (delayMs > 0L) delay(220L)
                launch {
                    playSingleChimePcm(freq, durationMs, peakGain)
                }
            }
        }
    }

    private suspend fun playSingleChimePcm(freqHz: Float, durationMs: Int, peakGain: Float) {
        val sampleRate = 22050
        val totalSamples = (sampleRate * (durationMs / 1000f)).roundToInt().coerceAtLeast(1)
        val pcm = ShortArray(totalSamples)
        val attackSamples = (sampleRate * 0.065f).coerceAtLeast(1f)
        val tailSamples = (sampleRate * 0.090f).coerceAtLeast(1f)

        for (i in 0 until totalSamples) {
            val t = i.toFloat() / sampleRate
            val attackEnv = if (i < attackSamples) {
                0.5f - 0.5f * cos(PI * (i / attackSamples)).toFloat()
            } else {
                exp(-4.0f * ((i - attackSamples) / (totalSamples - attackSamples).coerceAtLeast(1f)))
            }
            val rem = totalSamples - 1 - i
            val tailEnv = if (rem < tailSamples) {
                0.5f - 0.5f * cos(PI * (rem / tailSamples)).toFloat()
            } else {
                1f
            }
            val env = attackEnv * tailEnv
            val sample = (
                sin(2.0 * PI * freqHz * t) * 0.78 +
                    sin(2.0 * PI * freqHz * 2.0 * t) * 0.16 +
                    sin(2.0 * PI * freqHz * 1.5 * t) * 0.06
                )
            val scaled = (sample * env * peakGain * Short.MAX_VALUE).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i] = scaled.toShort()
        }

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(totalSamples * 2)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            delay(durationMs.toLong() + 40L)
        } finally {
            releaseAudioTrackSafely(track)
        }
    }

    private suspend fun runAmbienceSynthesizer(trackId: String) {
        val sampleRate = 22050
        val chunkFrames = 1024
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(chunkFrames * 4 * 2)

        val audioTrack = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        val pcm = ShortArray(chunkFrames * 2)
        val rng = Random(trackId.hashCode())

        var sampleCursor = 0L
        var fadeGain = 0f
        var pinkB0 = 0.0
        var pinkB1 = 0.0
        var pinkB2 = 0.0
        var brown = 0.0
        var lpStateL = 0.0
        var lpStateR = 0.0

        try {
            audioTrack.play()
            while (engineScope.isActive && activeTrackId == trackId) {
                val targetGain = ambienceVolume * 0.28f

                for (i in 0 until chunkFrames) {
                    val t = sampleCursor.toDouble() / sampleRate
                    sampleCursor++
                    fadeGain += (targetGain - fadeGain) * 0.00045f

                    val white = rng.nextDouble(-1.0, 1.0)
                    pinkB0 = 0.99765 * pinkB0 + white * 0.0990460
                    pinkB1 = 0.96300 * pinkB1 + white * 0.2965164
                    pinkB2 = 0.57000 * pinkB2 + white * 1.0526913
                    val pink = (pinkB0 + pinkB1 + pinkB2 + white * 0.1848) * 0.14
                    brown = (brown + 0.02 * white) / 1.02

                    var left = 0.0
                    var right = 0.0

                    when (trackId) {
                        "ocean-waves" -> {
                            val swell = 0.35 + 0.65 * (0.5 + 0.5 * sin(2.0 * PI * 0.085 * t))
                            val surfAlpha = 0.05 + 0.12 * swell
                            lpStateL += surfAlpha * (pink - lpStateL)
                            lpStateR += surfAlpha * ((pink * 0.9 + brown * 0.6) - lpStateR)
                            val deep = brown * 0.95 * (0.6 + 0.4 * sin(2.0 * PI * 0.055 * t))
                            left = lpStateL * swell * 1.6 + deep
                            right = lpStateR * swell * 1.6 + deep
                        }

                        "tibetan-bowls" -> {
                            val b1 = sin(2.0 * PI * 174.0 * t) * 0.28 * (0.6 + 0.4 * sin(2.0 * PI * 0.08 * t))
                            val b2 = sin(2.0 * PI * 261.0 * t) * 0.20 * (0.55 + 0.45 * sin(2.0 * PI * 0.11 * t + 1.0))
                            val b3 = sin(2.0 * PI * 396.0 * t) * 0.14 * (0.5 + 0.5 * sin(2.0 * PI * 0.06 * t + 2.1))
                            val b4 = sin(2.0 * PI * 528.0 * t) * 0.09 * (0.5 + 0.5 * sin(2.0 * PI * 0.09 * t + 0.5))
                            left = b1 + b2 * 0.92 + b3 + b4 * 0.85
                            right = b1 + b2 * 1.05 + b3 * 0.9 + b4
                        }

                        "alpha-calm" -> {
                            val pad = sin(2.0 * PI * 315.0 * t) * 0.10 * (0.7 + 0.3 * sin(2.0 * PI * 0.09 * t))
                            left = sin(2.0 * PI * 210.0 * t) * 0.34 + pad
                            right = sin(2.0 * PI * 220.0 * t) * 0.34 + pad
                        }

                        "celestial-harp" -> {
                            val c1 = sin(2.0 * PI * 261.63 * t) * 0.18 * (0.6 + 0.4 * sin(2.0 * PI * 0.06 * t))
                            val c2 = sin(2.0 * PI * 392.0 * t) * 0.16 * (0.6 + 0.4 * sin(2.0 * PI * 0.08 * t + 1.2))
                            val c3 = sin(2.0 * PI * 440.0 * t) * 0.13 * (0.6 + 0.4 * sin(2.0 * PI * 0.10 * t + 2.4))
                            val c4 = sin(2.0 * PI * 659.25 * t) * 0.08 * (0.5 + 0.5 * sin(2.0 * PI * 0.12 * t + 0.4))
                            left = c1 + c2 * 0.9 + c3 + c4 * 0.8
                            right = c1 * 0.95 + c2 + c3 * 0.9 + c4
                        }

                        else -> { // 432hz-tanpura
                            val lfo = 0.65 + 0.35 * sin(2.0 * PI * 0.075 * t)
                            val drone = sin(2.0 * PI * 73.42 * t) * 0.34 +
                                triangleWave(146.83, t) * 0.18 +
                                sin(2.0 * PI * 147.15 * t) * 0.18 +
                                sin(2.0 * PI * 220.0 * t) * 0.14 * lfo +
                                sin(2.0 * PI * 293.66 * t) * 0.08 * lfo
                            left = drone
                            right = drone * 0.97 + sin(2.0 * PI * 146.5 * t) * 0.04
                        }
                    }

                    val outL = (left * fadeGain * Short.MAX_VALUE).roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    val outR = (right * fadeGain * Short.MAX_VALUE).roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    pcm[i * 2] = outL.toShort()
                    pcm[i * 2 + 1] = outR.toShort()
                }

                val written = audioTrack.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
                if (written < 0) break
            }
        } finally {
            runCatching {
                audioTrack.pause()
                audioTrack.flush()
                audioTrack.stop()
                audioTrack.release()
            }
        }
    }

    private fun triangleWave(freqHz: Double, t: Double): Double {
        val phase = (t * freqHz) % 1.0
        return 4.0 * abs(phase - 0.5) - 1.0
    }

    companion object {
        private const val DEFAULT_VOICE_TRACK_ID = "studio-multi-speaker"

        private val DEFAULT_VOICE_PROFILE = VoiceProfileSpec(
            isMale = false,
            pitch = 1.00f,
            speechRate = 0.92f,
            playTone = false,
            toneMultiplier = 1.0f,
            wavRateMultiplier = 1.00f
        )

        private val VOICE_PROFILES = mapOf(
            "studio-multi-speaker" to VoiceProfileSpec(
                isMale = false,
                pitch = 1.00f,
                speechRate = 0.92f,
                playTone = false,
                toneMultiplier = 1.0f,
                wavRateMultiplier = 1.00f
            ),
            "gentle-male-chime" to VoiceProfileSpec(
                isMale = true,
                pitch = 0.97f,
                speechRate = 0.92f,
                playTone = true,
                toneMultiplier = 0.81f,
                wavRateMultiplier = 1.00f
            )
        )

        internal val BUNDLED_VOICE_GUIDANCE_RES: Map<String, Int> = emptyMap()

        internal val BUNDLED_AMBIENCE_RES: Map<String, Int> = emptyMap()

        private val VOICE_SLICES = mapOf(
            BreathPhase.INHALE to VoiceSliceWindow(offsetSec = 0.00, durationSec = 0.80),
            BreathPhase.HOLD_IN to VoiceSliceWindow(offsetSec = 1.44, durationSec = 0.94),
            BreathPhase.EXHALE to VoiceSliceWindow(offsetSec = 2.51, durationSec = 1.04),
            BreathPhase.HOLD_OUT to VoiceSliceWindow(offsetSec = 3.96, durationSec = 1.00)
        )

        private val PREM_SLICES = mapOf(
            "prem_sip_1" to VoiceSliceWindow(offsetSec = 0.00, durationSec = 0.85),
            "prem_sip_2" to VoiceSliceWindow(offsetSec = 1.00, durationSec = 0.85),
            "prem_sip_3" to VoiceSliceWindow(offsetSec = 2.00, durationSec = 0.85),
            "prem_release" to VoiceSliceWindow(offsetSec = 3.05, durationSec = 5.85)
        )

        private val DOUBLE_SLICES = mapOf(
            "double_in" to VoiceSliceWindow(offsetSec = 0.00, durationSec = 3.00),
            "double_topup" to VoiceSliceWindow(offsetSec = 3.00, durationSec = 1.20),
            "double_sigh" to VoiceSliceWindow(offsetSec = 4.20, durationSec = 5.30)
        )

        internal fun parseWavBytes(bytes: ByteArray): DecodedVoiceAudio? {
            if (bytes.size < 44) return null
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            if (readFourCc(bytes, 0) != "RIFF" || readFourCc(bytes, 8) != "WAVE") return null

            var pos = 12
            var audioFormat = 1
            var channels = 1
            var sampleRate = 24000
            var bitsPerSample = 16
            var dataOffset = -1
            var dataSize = 0

            while (pos + 8 <= bytes.size) {
                val chunkId = readFourCc(bytes, pos)
                val chunkSize = buf.getInt(pos + 4)
                val payloadStart = pos + 8
                if (chunkSize < 0 || payloadStart + chunkSize > bytes.size) break

                when (chunkId) {
                    "fmt " -> {
                        if (chunkSize >= 16) {
                            audioFormat = buf.getShort(payloadStart).toInt() and 0xFFFF
                            channels = (buf.getShort(payloadStart + 2).toInt() and 0xFFFF).coerceIn(1, 2)
                            sampleRate = buf.getInt(payloadStart + 4).coerceIn(8000, 96000)
                            bitsPerSample = buf.getShort(payloadStart + 14).toInt() and 0xFFFF
                        }
                    }
                    "data" -> {
                        dataOffset = payloadStart
                        dataSize = chunkSize
                        break
                    }
                }

                val paddedSize = if (chunkSize % 2 == 1) chunkSize + 1 else chunkSize
                pos = payloadStart + paddedSize
            }

            if (dataOffset < 0 || dataSize <= 0) return null
            val outSamples = when {
                audioFormat == 1 && bitsPerSample == 16 -> {
                    val count = dataSize / 2
                    ShortArray(count) { idx ->
                        buf.getShort(dataOffset + idx * 2)
                    }
                }
                audioFormat == 1 && bitsPerSample == 8 -> {
                    ShortArray(dataSize) { idx ->
                        val unsigned = bytes[dataOffset + idx].toInt() and 0xFF
                        ((unsigned - 128) shl 8).toShort()
                    }
                }
                audioFormat == 1 && bitsPerSample == 24 -> {
                    val count = dataSize / 3
                    ShortArray(count) { idx ->
                        val base = dataOffset + idx * 3
                        val b1 = bytes[base + 1].toInt() and 0xFF
                        val b2 = bytes[base + 2].toInt()
                        ((b2 shl 8) or b1).toShort()
                    }
                }
                audioFormat == 1 && bitsPerSample == 32 -> {
                    val count = dataSize / 4
                    ShortArray(count) { idx ->
                        (buf.getInt(dataOffset + idx * 4) shr 16).toShort()
                    }
                }
                audioFormat == 3 && bitsPerSample == 32 -> {
                    val count = dataSize / 4
                    ShortArray(count) { idx ->
                        val f = buf.getFloat(dataOffset + idx * 4).coerceIn(-1f, 1f)
                        (f * Short.MAX_VALUE).roundToInt().toShort()
                    }
                }
                else -> return null
            }

            return DecodedVoiceAudio(
                sampleRate = sampleRate,
                channels = channels,
                samples = outSamples
            )
        }

        private fun readFourCc(bytes: ByteArray, offset: Int): String {
            return String(bytes, offset, 4, Charsets.US_ASCII)
        }
    }
}
