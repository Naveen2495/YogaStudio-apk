package com.samyukthayoga.studio.ui.screens.breathing

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.tts.TextToSpeech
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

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

/**
 * Real-time Android audio engine for guided pranayama voice cues (TTS male/female voice profiles
 * with gentle signature tones or pure spoken cues, plus bundled studio WAV slices for Triple/Double
 * breathing and fallback) and 12 procedurally synthesized stereo calming ambience soundscapes.
 */
class BreathingAudioEngine(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var ttsReady = false

    @Volatile
    private var tts: TextToSpeech? = TextToSpeech(appContext, this)

    @Volatile
    private var cachedFemaleVoice: android.speech.tts.Voice? = null

    @Volatile
    private var cachedMaleVoice: android.speech.tts.Voice? = null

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

    private var ambienceJob: Job? = null
    private var chimeJob: Job? = null
    private var voiceSliceJob: Job? = null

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
            val result = engine.setLanguage(Locale.US)
            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setSpeechRate(0.82f)
                engine.setPitch(0.94f)
                resolveGenderVoices(engine)
                ttsReady = true
            }
        }
    }

    private fun resolveGenderVoices(engine: TextToSpeech) {
        runCatching {
            val voices = engine.voices ?: return
            val englishVoices = voices.filter {
                it.locale?.language?.equals("en", ignoreCase = true) == true &&
                    !it.isNetworkConnectionRequired
            }.ifEmpty {
                voices.filter { it.locale?.language?.equals("en", ignoreCase = true) == true }
            }

            cachedFemaleVoice = englishVoices.firstOrNull { v ->
                val n = v.name.lowercase(Locale.US)
                n.contains("female") || n.contains("-sfg") || n.contains("-tpf") ||
                    n.contains("-iob") || n.contains("-iol") || n.endsWith("#female_1") ||
                    n.contains("en-us-x-sfg") || n.contains("en-us-x-tpf")
            } ?: englishVoices.firstOrNull()

            cachedMaleVoice = englishVoices.firstOrNull { v ->
                val n = v.name.lowercase(Locale.US)
                (n.contains("male") && !n.contains("female")) ||
                    n.contains("-sfb") || n.contains("-tpd") || n.contains("-iom") ||
                    n.contains("-iol") || n.endsWith("#male_1") ||
                    n.contains("en-us-x-iom") || n.contains("en-us-x-tpd")
            } ?: englishVoices.lastOrNull { it != cachedFemaleVoice } ?: englishVoices.firstOrNull()
        }
    }

    private fun configureVoiceForProfile(engine: TextToSpeech, profile: VoiceProfileSpec) {
        runCatching {
            val targetVoice = if (profile.isMale) cachedMaleVoice else cachedFemaleVoice
            if (targetVoice != null) {
                engine.voice = targetVoice
            }
            engine.setPitch(profile.pitch)
            engine.setSpeechRate(profile.speechRate)
        }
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

        if (ttsReady) {
            tts?.let { configureVoiceForProfile(it, profile) }
            speakText(phase.voiceText, voiceVolume)
            return
        }

        val voiceAudio = decodedVoiceAudio
        if (voiceAudio != null) {
            playBundledVoiceSlice(
                audio = voiceAudio,
                phase = phase,
                volume = voiceVolume,
                rateMultiplier = profile.wavRateMultiplier
            )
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

        if (ttsReady) {
            tts?.let { configureVoiceForProfile(it, profile) }
            speakText("Breathe in", voiceVolume)
        } else {
            val voiceAudio = decodedVoiceAudio
            if (voiceAudio != null) {
                playBundledVoiceSlice(
                    audio = voiceAudio,
                    phase = BreathPhase.INHALE,
                    volume = voiceVolume,
                    rateMultiplier = profile.wavRateMultiplier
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
        voiceVolume = volume.coerceIn(0f, 1f)
        if (voiceVolume <= 0.01f) return
        val profile = VOICE_PROFILES[trackId] ?: DEFAULT_VOICE_PROFILE

        if (!voiceEnabled || profile.playTone) {
            val freq = (chimeFreqHz * profile.toneMultiplier).coerceIn(190f, 720f)
            playToneSequence(
                notes = listOf(freq to 0L),
                durationMs = 740,
                peakGain = 0.048f * voiceVolume
            )
        }
        if (voiceEnabled && ttsReady) {
            tts?.let { configureVoiceForProfile(it, profile) }
            speakText(text, (voiceVolume * 0.9f).coerceIn(0f, 1f))
        }
    }

    fun playPremCue(cueKey: String, volume: Float) {
        voiceVolume = volume.coerceIn(0f, 1f)
        if (voiceVolume <= 0.01f) return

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

        val fallbackFreq = when (cueKey) {
            "prem_sip_1" -> 396f
            "prem_sip_2" -> 440f
            "prem_sip_3" -> 495f
            else -> 330f
        }
        val fallbackDur = if (cueKey == "prem_release") 1400 else 360
        playToneSequence(
            listOf(fallbackFreq to 0L),
            durationMs = fallbackDur,
            peakGain = 0.055f * voiceVolume
        )
    }

    fun playTripleCue(cueKey: String, volume: Float) = playPremCue(cueKey, volume)

    fun playDoubleCue(cueKey: String, volume: Float) {
        voiceVolume = volume.coerceIn(0f, 1f)
        if (voiceVolume <= 0.01f) return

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

        val fallbackFreq = when (cueKey) {
            "double_in" -> 360f
            "double_topup" -> 440f
            else -> 280f
        }
        val fallbackDur = if (cueKey == "double_sigh") 1800 else 600
        playToneSequence(
            listOf(fallbackFreq to 0L),
            durationMs = fallbackDur,
            peakGain = 0.055f * voiceVolume
        )
    }

    fun playCompleteCue(
        voiceEnabled: Boolean,
        volume: Float,
        trackId: String = DEFAULT_VOICE_TRACK_ID
    ) {
        voiceVolume = volume.coerceIn(0f, 1f)
        if (voiceVolume <= 0.01f) return

        val profile = VOICE_PROFILES[trackId] ?: DEFAULT_VOICE_PROFILE
        if (!voiceEnabled || profile.playTone) {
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
        if (voiceEnabled && ttsReady) {
            tts?.let { configureVoiceForProfile(it, profile) }
            speakText("Session complete", (voiceVolume * 0.85f).coerceIn(0f, 1f))
        }
    }

    fun stopVoiceCues() {
        voiceSliceJob?.cancel()
        chimeJob?.cancel()
        stopActiveVoiceTrack()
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

    private fun stopActiveVoiceTrack() {
        val current = activeVoiceTrack ?: return
        activeVoiceTrack = null
        runCatching {
            current.pause()
            current.flush()
            current.stop()
            current.release()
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
        val totalFrames = audio.samples.size / audio.channels
        val startFrame = (window.offsetSec * audio.sampleRate).roundToInt().coerceIn(0, (totalFrames - 1).coerceAtLeast(0))
        val requestedFrames = (window.durationSec * audio.sampleRate).roundToInt().coerceAtLeast(1)
        val availableFrames = (totalFrames - startFrame).coerceAtLeast(0)
        val frameCount = min(requestedFrames, availableFrames)
        if (frameCount <= 0) return

        val fadeInFrames = (audio.sampleRate * 0.015).roundToInt().coerceAtLeast(1)
        val fadeOutFrames = (audio.sampleRate * 0.035).roundToInt().coerceAtLeast(1)

        val sliced = ShortArray(frameCount * audio.channels)
        for (f in 0 until frameCount) {
            val envIn = if (f < fadeInFrames) f.toFloat() / fadeInFrames else 1f
            val framesFromEnd = frameCount - 1 - f
            val envOut = if (framesFromEnd < fadeOutFrames) framesFromEnd.toFloat() / fadeOutFrames else 1f
            val gain = min(envIn, envOut) * volume

            val srcBase = (startFrame + f) * audio.channels
            val dstBase = f * audio.channels
            for (c in 0 until audio.channels) {
                val sample = (audio.samples[srcBase + c] * gain).roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                sliced[dstBase + c] = sample.toShort()
            }
        }

        voiceSliceJob?.cancel()
        stopActiveVoiceTrack()

        voiceSliceJob = engineScope.launch {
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

            activeVoiceTrack = track
            val playDurationMs = ((frameCount.toDouble() / effectiveRate) * 1000.0).roundToInt() + 60
            runCatching {
                track.write(sliced, 0, sliced.size)
                track.play()
                delay(playDurationMs.toLong())
            }
            if (activeVoiceTrack === track) {
                activeVoiceTrack = null
            }
            runCatching {
                track.stop()
                track.release()
            }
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

    private fun playSingleChimePcm(freqHz: Float, durationMs: Int, peakGain: Float) {
        val sampleRate = 22050
        val totalSamples = (sampleRate * (durationMs / 1000f)).roundToInt().coerceAtLeast(1)
        val pcm = ShortArray(totalSamples)
        val attackSamples = (sampleRate * 0.045f).coerceAtLeast(1f)

        for (i in 0 until totalSamples) {
            val t = i.toFloat() / sampleRate
            val env = if (i < attackSamples) {
                i / attackSamples
            } else {
                exp(-4.2f * ((i - attackSamples) / (totalSamples - attackSamples).coerceAtLeast(1f)))
            }
            val sample = (sin(2.0 * PI * freqHz * t) * 0.85 + sin(2.0 * PI * freqHz * 2.0 * t) * 0.15)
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

        runCatching {
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 40L)
        }
        runCatching {
            track.stop()
            track.release()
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
        var crackleEnv = 0.0
        var crackleFreq = 1200.0
        var chimeEnv = 0.0
        var chimeFreq = 528.0
        var nextEventSample = (sampleRate * 1.4).toLong()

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
                        "432hz-tanpura" -> {
                            val lfo = 0.65 + 0.35 * sin(2.0 * PI * 0.075 * t)
                            val drone = sin(2.0 * PI * 73.42 * t) * 0.34 +
                                triangleWave(146.83, t) * 0.18 +
                                sin(2.0 * PI * 147.15 * t) * 0.18 +
                                sin(2.0 * PI * 220.0 * t) * 0.14 * lfo +
                                sin(2.0 * PI * 293.66 * t) * 0.08 * lfo
                            left = drone
                            right = drone * 0.97 + sin(2.0 * PI * 146.5 * t) * 0.04
                        }

                        "ocean-waves" -> {
                            val swell = 0.35 + 0.65 * (0.5 + 0.5 * sin(2.0 * PI * 0.085 * t))
                            val surfAlpha = 0.05 + 0.12 * swell
                            lpStateL += surfAlpha * (pink - lpStateL)
                            lpStateR += surfAlpha * ((pink * 0.9 + brown * 0.6) - lpStateR)
                            val deep = brown * 0.95 * (0.6 + 0.4 * sin(2.0 * PI * 0.055 * t))
                            left = lpStateL * swell * 1.6 + deep
                            right = lpStateR * swell * 1.6 + deep
                        }

                        "forest-rain" -> {
                            lpStateL += 0.28 * (pink - lpStateL)
                            lpStateR += 0.26 * (pink * 0.88 + white * 0.03 - lpStateR)
                            val canopy = brown * 0.65 * (0.8 + 0.2 * sin(2.0 * PI * 0.07 * t))
                            left = lpStateL * 1.2 + canopy
                            right = lpStateR * 1.2 + canopy
                        }

                        "tibetan-bowls" -> {
                            val b1 = sin(2.0 * PI * 174.0 * t) * 0.28 * (0.6 + 0.4 * sin(2.0 * PI * 0.08 * t))
                            val b2 = sin(2.0 * PI * 261.0 * t) * 0.20 * (0.55 + 0.45 * sin(2.0 * PI * 0.11 * t + 1.0))
                            val b3 = sin(2.0 * PI * 396.0 * t) * 0.14 * (0.5 + 0.5 * sin(2.0 * PI * 0.06 * t + 2.1))
                            val b4 = sin(2.0 * PI * 528.0 * t) * 0.09 * (0.5 + 0.5 * sin(2.0 * PI * 0.09 * t + 0.5))
                            left = b1 + b2 * 0.92 + b3 + b4 * 0.85
                            right = b1 + b2 * 1.05 + b3 * 0.9 + b4
                        }

                        "theta-binaural" -> {
                            val pad = sin(2.0 * PI * 272.2 * t) * 0.10 * (0.7 + 0.3 * sin(2.0 * PI * 0.07 * t))
                            left = sin(2.0 * PI * 136.1 * t) * 0.36 + pad
                            right = sin(2.0 * PI * 142.1 * t) * 0.36 + pad
                        }

                        "alpha-calm" -> {
                            val pad = sin(2.0 * PI * 315.0 * t) * 0.10 * (0.7 + 0.3 * sin(2.0 * PI * 0.09 * t))
                            left = sin(2.0 * PI * 210.0 * t) * 0.34 + pad
                            right = sin(2.0 * PI * 220.0 * t) * 0.34 + pad
                        }

                        "night-wind" -> {
                            val breezeLfo = 0.55 + 0.45 * sin(2.0 * PI * 0.065 * t)
                            lpStateL += (0.04 + 0.09 * breezeLfo) * (pink - lpStateL)
                            lpStateR += (0.04 + 0.08 * breezeLfo) * (pink - lpStateR)
                            val shimmer = sin(2.0 * PI * 3950.0 * t) * 0.015 * (0.5 + 0.5 * sin(2.0 * PI * 0.35 * t))
                            left = lpStateL * 1.45 * breezeLfo + shimmer
                            right = lpStateR * 1.45 * breezeLfo + shimmer * 0.8
                        }

                        "bamboo-flute" -> {
                            val vibrato = 1.0 + 0.0025 * sin(2.0 * PI * 0.11 * t)
                            val breath = pink * 0.28
                            val flute = triangleWave(196.0 * vibrato, t) * 0.22 +
                                sin(2.0 * PI * 293.66 * vibrato * t) * 0.24 +
                                sin(2.0 * PI * 493.88 * t) * 0.09
                            left = flute + breath * 0.7
                            right = flute * 0.96 + breath * 0.7
                        }

                        "celestial-harp" -> {
                            val c1 = sin(2.0 * PI * 261.63 * t) * 0.18 * (0.6 + 0.4 * sin(2.0 * PI * 0.06 * t))
                            val c2 = sin(2.0 * PI * 392.0 * t) * 0.16 * (0.6 + 0.4 * sin(2.0 * PI * 0.08 * t + 1.2))
                            val c3 = sin(2.0 * PI * 440.0 * t) * 0.13 * (0.6 + 0.4 * sin(2.0 * PI * 0.10 * t + 2.4))
                            val c4 = sin(2.0 * PI * 659.25 * t) * 0.08 * (0.5 + 0.5 * sin(2.0 * PI * 0.12 * t + 0.4))
                            left = c1 + c2 * 0.9 + c3 + c4 * 0.8
                            right = c1 * 0.95 + c2 + c3 * 0.9 + c4
                        }

                        "warm-fireplace" -> {
                            lpStateL += 0.045 * (brown * 1.6 - lpStateL)
                            if (sampleCursor >= nextEventSample) {
                                crackleEnv = 0.09 + rng.nextDouble() * 0.12
                                crackleFreq = 900.0 + rng.nextDouble() * 1400.0
                                nextEventSample = sampleCursor + (sampleRate * (0.25 + rng.nextDouble() * 0.65)).toLong()
                            }
                            crackleEnv *= 0.994
                            val spark = triangleWave(crackleFreq, t) * crackleEnv
                            left = lpStateL * 1.5 + spark
                            right = lpStateL * 1.5 + spark * 0.75
                        }

                        "crystal-chimes" -> {
                            val base = sin(2.0 * PI * 264.0 * t) * 0.14 * (0.65 + 0.35 * sin(2.0 * PI * 0.06 * t))
                            if (sampleCursor >= nextEventSample) {
                                val freqs = doubleArrayOf(528.0, 660.0, 792.0, 1056.0)
                                chimeFreq = freqs[rng.nextInt(freqs.size)]
                                chimeEnv = 0.22
                                nextEventSample = sampleCursor + (sampleRate * (1.7 + rng.nextDouble() * 0.8)).toLong()
                            }
                            chimeEnv *= 0.99978
                            val bell = sin(2.0 * PI * chimeFreq * t) * chimeEnv
                            left = base + bell * 0.92
                            right = base + bell
                        }

                        else -> { // om-resonance
                            val lfo = 0.7 + 0.3 * sin(2.0 * PI * 0.065 * t)
                            val om = sin(2.0 * PI * 68.05 * t) * 0.34 +
                                sin(2.0 * PI * 136.1 * t) * 0.30 +
                                triangleWave(136.35, t) * 0.12 +
                                sin(2.0 * PI * 204.15 * t) * 0.13 * lfo +
                                sin(2.0 * PI * 408.3 * t) * 0.05 * lfo
                            left = om
                            right = om * 0.98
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
        private const val DEFAULT_VOICE_TRACK_ID = "calm-female-crystal"

        private val DEFAULT_VOICE_PROFILE = VoiceProfileSpec(
            isMale = false,
            pitch = 1.06f,
            speechRate = 0.80f,
            playTone = true,
            toneMultiplier = 1.09f,
            wavRateMultiplier = 1.03f
        )

        private val VOICE_PROFILES = mapOf(
            "calm-female-crystal" to VoiceProfileSpec(
                isMale = false,
                pitch = 1.06f,
                speechRate = 0.80f,
                playTone = true,
                toneMultiplier = 1.09f,
                wavRateMultiplier = 1.03f
            ),
            "serene-female-bell" to VoiceProfileSpec(
                isMale = false,
                pitch = 1.14f,
                speechRate = 0.78f,
                playTone = true,
                toneMultiplier = 1.33f,
                wavRateMultiplier = 1.08f
            ),
            "grounded-male-bowl" to VoiceProfileSpec(
                isMale = true,
                pitch = 0.78f,
                speechRate = 0.76f,
                playTone = true,
                toneMultiplier = 0.65f,
                wavRateMultiplier = 0.88f
            ),
            "gentle-male-chime" to VoiceProfileSpec(
                isMale = true,
                pitch = 0.86f,
                speechRate = 0.82f,
                playTone = true,
                toneMultiplier = 0.81f,
                wavRateMultiplier = 0.93f
            ),
            "spoken-cues-only" to VoiceProfileSpec(
                isMale = false,
                pitch = 0.98f,
                speechRate = 0.84f,
                playTone = false,
                toneMultiplier = 1.0f,
                wavRateMultiplier = 1.0f
            )
        )

        internal val BUNDLED_VOICE_GUIDANCE_RES: Map<String, Int> = emptyMap()

        internal val BUNDLED_AMBIENCE_RES: Map<String, Int> = emptyMap()

        private val VOICE_SLICES = mapOf(
            BreathPhase.INHALE to VoiceSliceWindow(offsetSec = 0.0, durationSec = 0.8),
            BreathPhase.HOLD_IN to VoiceSliceWindow(offsetSec = 1.44, durationSec = 0.98),
            BreathPhase.EXHALE to VoiceSliceWindow(offsetSec = 2.5, durationSec = 1.1),
            BreathPhase.HOLD_OUT to VoiceSliceWindow(offsetSec = 3.96, durationSec = 1.0)
        )

        private val PREM_SLICES = mapOf(
            "prem_sip_1" to VoiceSliceWindow(offsetSec = 0.00, durationSec = 0.85),
            "prem_sip_2" to VoiceSliceWindow(offsetSec = 1.00, durationSec = 0.85),
            "prem_sip_3" to VoiceSliceWindow(offsetSec = 2.00, durationSec = 0.85),
            "prem_release" to VoiceSliceWindow(offsetSec = 3.05, durationSec = 5.85)
        )

        private val DOUBLE_SLICES = mapOf(
            "double_in" to VoiceSliceWindow(offsetSec = 0.00, durationSec = 3.00),
            "double_topup" to VoiceSliceWindow(offsetSec = 3.00, durationSec = 1.25),
            "double_sigh" to VoiceSliceWindow(offsetSec = 4.25, durationSec = 5.25)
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
