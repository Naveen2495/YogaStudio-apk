package com.samyukthayoga.studio.ui.screens.breathing

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

/**
 * Application-scoped controller for breathing exercise sessions and audio playback.
 * Keeps the timer, voice cues, and stereo ambience running across screen-off,
 * app backgrounding, and navigation changes, synchronized with [BreathingForegroundService].
 */
class BreathingSessionManager private constructor(
    private val appContext: Context
) {
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val audioEngine = BreathingAudioEngine(appContext)
    private val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _uiState = MutableStateFlow(
        BreathingStudioUiState(
            weeklyHistory = loadWeeklyHistory()
        )
    )
    val uiState: StateFlow<BreathingStudioUiState> = _uiState.asStateFlow()

    private val _activeElapsedMs = MutableStateFlow(0L)
    val activeElapsedMs: StateFlow<Long> = _activeElapsedMs.asStateFlow()

    @Volatile
    private var currentLiveElapsedMs: Long = 0L
    private var lastUiUpdatedRemainingSec: Long = -1L
    private var lastUiUpdatedPhaseSec: Int = -1
    private var lastUiUpdatedComboStepIdx: Int = -1

    private var tickerJob: Job? = null
    private var pausedSessionExerciseId: String? = null
    private var pausedByTransientFocus = false
    private var isDucked = false
    private var lastNotifiedRemainingSec: Long = -1L
    private var lastNotifiedPhase: BreathPhase? = null
    private var lastNotifiedCueKey: String? = null
    private var lastNotifiedPaused: Boolean? = null

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                pausedByTransientFocus = false
                if (_uiState.value.activeRunningId != null) {
                    pauseRunning(keepForegroundNotification = true)
                } else if (_uiState.value.ambiencePreviewing) {
                    _uiState.update { it.copy(ambiencePreviewing = false) }
                    syncAmbience()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (_uiState.value.activeRunningId != null) {
                    pausedByTransientFocus = true
                    pauseRunning(keepForegroundNotification = true)
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                isDucked = true
                applyEffectiveVolumes()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                val shouldResume = pausedByTransientFocus
                pausedByTransientFocus = false
                isDucked = false
                applyEffectiveVolumes()
                if (shouldResume && _uiState.value.activeRunningId == null) {
                    val resumeId = pausedSessionExerciseId
                    if (resumeId != null) {
                        startOrResume(resumeId)
                    }
                }
            }
        }
    }

    private val audioFocusRequest: AudioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        .setOnAudioFocusChangeListener(audioFocusListener)
        .build()

    fun selectPresetExercise(presetId: String) {
        val isValidPreset = BreathingCatalog.PRESET_EXERCISES.any { it.id == presetId }
        if (!isValidPreset) return

        val current = _uiState.value
        if (current.selectedPresetId == presetId) return

        val customId = BreathingCatalog.CUSTOM_EXERCISE.id
        val comboId = BreathingCatalog.COMBO_EXERCISE.id
        val runningPreset = current.activeRunningId != null &&
            current.activeRunningId != customId &&
            current.activeRunningId != comboId
        if (runningPreset) {
            pauseRunning(keepForegroundNotification = false)
        }

        _uiState.update { state ->
            val updateFullscreen = state.fullscreenId != null &&
                state.fullscreenId != customId &&
                state.fullscreenId != comboId
            state.copy(
                selectedPresetId = presetId,
                fullscreenId = if (updateFullscreen) presetId else state.fullscreenId
            )
        }
    }

    fun togglePlay(exId: String) {
        val current = _uiState.value
        if (current.activeRunningId == exId) {
            pauseRunning(keepForegroundNotification = false)
            return
        }
        startOrResume(exId)
    }

    fun pauseFromNotification() {
        if (_uiState.value.activeRunningId != null) {
            pauseRunning(keepForegroundNotification = true)
        }
    }

    fun resumeFromNotification() {
        val targetId = _uiState.value.activeRunningId ?: pausedSessionExerciseId ?: return
        if (_uiState.value.activeRunningId == null) {
            startOrResume(targetId)
        }
    }

    fun stopFromNotification() {
        tickerJob?.cancel()
        tickerJob = null
        pausedByTransientFocus = false
        pausedSessionExerciseId = null
        currentLiveElapsedMs = 0L
        _activeElapsedMs.value = 0L
        lastUiUpdatedRemainingSec = -1L
        lastUiUpdatedPhaseSec = -1
        lastUiUpdatedComboStepIdx = -1
        audioEngine.stopVoiceCues()
        audioEngine.stopVoiceGuidanceTrack()
        abandonAudioFocus()
        _uiState.update { it.copy(activeRunningId = null, ambiencePreviewing = false, voicePreviewing = false) }
        syncAmbience()
        syncVoiceGuidance()
        resetNotificationCache()
        BreathingForegroundService.stopService(appContext)
    }

    private fun startOrResume(exId: String) {
        val current = _uiState.value
        val card = current.cards[exId] ?: return

        if (current.activeRunningId != null) {
            audioEngine.stopVoiceCues()
        }

        val resetCard = if (card.isCompleted) {
            card.copy(elapsedMs = 0L, isCompleted = false, lastPhase = null, lastCueKey = null)
        } else {
            card
        }

        requestAudioFocusIfNeeded()
        isDucked = false
        pausedByTransientFocus = false
        pausedSessionExerciseId = exId

        val isCombo = exId == "combo-breathing"
        val comboRuntime = if (isCombo) BreathMath.resolveComboState(current.comboSteps, resetCard.elapsedMs) else null
        val activeExId = comboRuntime?.activeExercise?.id ?: exId
        val staircase = isStaircaseSips(activeExId)
        val isDouble = isDoubleBreath(activeExId)

        val snapCard = if (comboRuntime != null) {
            val activeCadence = if (comboRuntime.activeExercise.isCustom) {
                current.cards[BreathingCatalog.CUSTOM_EXERCISE.id]?.cadence ?: comboRuntime.activeExercise.defaultCadence
            } else {
                comboRuntime.activeExercise.defaultCadence
            }
            CardSessionState(
                minutes = comboRuntime.activeStep.minutes,
                cadence = activeCadence,
                elapsedMs = comboRuntime.stepElapsedMs
            )
        } else {
            resetCard
        }
        val initialSnapshot = BreathMath.computeSnapshot(
            cardState = snapCard,
            isStaircaseSips = staircase,
            isDoubleBreath = isDouble
        )
        val updatedCard = if (resetCard.elapsedMs == 0L) {
            if (isDouble) {
                audioEngine.playDoubleCue(
                    cueKey = initialSnapshot.cueKey,
                    volume = effectiveVoiceVolume(current.voiceVolume)
                )
            } else if (staircase) {
                audioEngine.playTripleCue(
                    cueKey = initialSnapshot.cueKey,
                    volume = effectiveVoiceVolume(current.voiceVolume)
                )
            } else {
                audioEngine.playPhaseCue(
                    phase = initialSnapshot.phase,
                    voiceEnabled = current.voiceEnabled,
                    volume = effectiveVoiceVolume(current.voiceVolume)
                )
            }
            resetCard.copy(lastPhase = initialSnapshot.phase, lastCueKey = initialSnapshot.cueKey)
        } else {
            resetCard
        }

        currentLiveElapsedMs = updatedCard.elapsedMs
        _activeElapsedMs.value = currentLiveElapsedMs
        lastUiUpdatedRemainingSec = -1L
        lastUiUpdatedPhaseSec = -1
        lastUiUpdatedComboStepIdx = comboRuntime?.activeStepIndex ?: -1

        _uiState.update { state ->
            state.copy(
                activeRunningId = exId,
                ambiencePreviewing = false,
                voicePreviewing = false,
                cards = state.cards.toMutableMap().apply { put(exId, updatedCard) }
            )
        }

        syncAmbience()
        syncVoiceGuidance()
        updateForegroundNotification(exId, updatedCard, isPaused = false, force = true)
        startTicker()
    }

    fun resetCard(exId: String) {
        val current = _uiState.value
        val card = current.cards[exId] ?: return
        val wasRunning = current.activeRunningId == exId
        val wasPausedNotificationTarget = pausedSessionExerciseId == exId && current.activeRunningId == null
        if (wasRunning) {
            tickerJob?.cancel()
            tickerJob = null
            currentLiveElapsedMs = 0L
            _activeElapsedMs.value = 0L
            lastUiUpdatedRemainingSec = -1L
            lastUiUpdatedPhaseSec = -1
            lastUiUpdatedComboStepIdx = -1
            audioEngine.stopVoiceCues()
            audioEngine.stopVoiceGuidanceTrack()
            abandonAudioFocus()
        }
        if (wasRunning || wasPausedNotificationTarget) {
            pausedSessionExerciseId = null
            pausedByTransientFocus = false
            resetNotificationCache()
            BreathingForegroundService.stopService(appContext)
        }

        _uiState.update { state ->
            state.copy(
                activeRunningId = if (wasRunning) null else state.activeRunningId,
                cards = state.cards.toMutableMap().apply {
                    put(
                        exId,
                        card.copy(elapsedMs = 0L, isCompleted = false, lastPhase = null, lastCueKey = null)
                    )
                }
            )
        }
        if (wasRunning) {
            syncAmbience()
            syncVoiceGuidance()
        }
    }

    fun setCardMinutes(exId: String, minutes: Int) {
        val clamped = minutes.coerceIn(1, 60)
        val current = _uiState.value
        val card = current.cards[exId] ?: return
        val wasRunning = current.activeRunningId == exId
        val wasPausedNotificationTarget = pausedSessionExerciseId == exId && current.activeRunningId == null
        if (wasRunning) {
            tickerJob?.cancel()
            tickerJob = null
            currentLiveElapsedMs = 0L
            _activeElapsedMs.value = 0L
            lastUiUpdatedRemainingSec = -1L
            lastUiUpdatedPhaseSec = -1
            lastUiUpdatedComboStepIdx = -1
            audioEngine.stopVoiceCues()
            audioEngine.stopVoiceGuidanceTrack()
            abandonAudioFocus()
        }
        if (wasRunning || wasPausedNotificationTarget) {
            pausedSessionExerciseId = null
            pausedByTransientFocus = false
            resetNotificationCache()
            BreathingForegroundService.stopService(appContext)
        }

        _uiState.update { state ->
            state.copy(
                activeRunningId = if (wasRunning) null else state.activeRunningId,
                cards = state.cards.toMutableMap().apply {
                    put(
                        exId,
                        card.copy(
                            minutes = clamped,
                            elapsedMs = 0L,
                            isCompleted = false,
                            lastPhase = null,
                            lastCueKey = null
                        )
                    )
                }
            )
        }
        if (wasRunning) {
            syncAmbience()
            syncVoiceGuidance()
        }
    }

    fun updateCustomCadence(exId: String, field: CadenceField, seconds: Int) {
        val current = _uiState.value
        val card = current.cards[exId] ?: return
        val wasRunning = current.activeRunningId == exId
        val wasPausedNotificationTarget = pausedSessionExerciseId == exId && current.activeRunningId == null
        if (wasRunning) {
            tickerJob?.cancel()
            tickerJob = null
            currentLiveElapsedMs = 0L
            _activeElapsedMs.value = 0L
            lastUiUpdatedRemainingSec = -1L
            lastUiUpdatedPhaseSec = -1
            lastUiUpdatedComboStepIdx = -1
            audioEngine.stopVoiceCues()
            audioEngine.stopVoiceGuidanceTrack()
            abandonAudioFocus()
        }
        if (wasRunning || wasPausedNotificationTarget) {
            pausedSessionExerciseId = null
            pausedByTransientFocus = false
            resetNotificationCache()
            BreathingForegroundService.stopService(appContext)
        }

        _uiState.update { state ->
            state.copy(
                activeRunningId = if (wasRunning) null else state.activeRunningId,
                cards = state.cards.toMutableMap().apply {
                    put(
                        exId,
                        card.copy(
                            cadence = card.cadence.updated(field, seconds),
                            elapsedMs = 0L,
                            isCompleted = false,
                            lastPhase = null,
                            lastCueKey = null
                        )
                    )
                }
            )
        }
        if (wasRunning) {
            syncAmbience()
            syncVoiceGuidance()
        }
    }

    fun toggleFullscreen(exId: String?) {
        _uiState.update { state ->
            state.copy(fullscreenId = if (exId != null && state.fullscreenId == exId) null else exId)
        }
    }

    fun toggleFocusMode() {
        _uiState.update { it.copy(focusMode = !it.focusMode) }
    }

    fun toggleVoice() {
        _uiState.update { state ->
            val next = !state.voiceEnabled
            if (!next) {
                audioEngine.stopVoiceCues()
                audioEngine.stopVoiceGuidanceTrack()
            }
            state.copy(
                voiceEnabled = next,
                voicePreviewing = if (!next) false else state.voicePreviewing
            )
        }
        syncVoiceGuidance()
    }

    fun setVoiceVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        audioEngine.setVoiceVolume(effectiveVoiceVolume(clamped))
        _uiState.update { it.copy(voiceVolume = clamped) }
        syncVoiceGuidance()
    }

    fun selectVoiceTrack(trackId: String) {
        requestAudioFocusIfNeeded()
        _uiState.update {
            it.copy(
                voiceTrackId = trackId,
                voiceEnabled = true,
                voicePreviewing = true
            )
        }
        syncVoiceGuidance()
    }

    fun toggleAmbience() {
        _uiState.update { state ->
            val next = !state.ambienceEnabled
            state.copy(
                ambienceEnabled = next,
                ambiencePreviewing = if (!next) false else state.ambiencePreviewing
            )
        }
        syncAmbience()
    }

    fun setAmbienceVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        audioEngine.setAmbienceVolume(effectiveAmbienceVolume(clamped))
        _uiState.update { it.copy(ambienceVolume = clamped) }
        syncAmbience()
    }

    fun selectAmbienceTrack(trackId: String) {
        requestAudioFocusIfNeeded()
        _uiState.update {
            it.copy(
                ambienceTrackId = trackId,
                ambienceEnabled = true,
                ambiencePreviewing = true
            )
        }
        syncAmbience()
    }

    /**
     * Stops sound previews when leaving the screen or going to background if no
     * breathing exercise session is currently active. Active sessions persist in background.
     */
    fun pauseAmbiencePreviewOnly() {
        if (_uiState.value.activeRunningId == null) {
            var changed = false
            if (_uiState.value.ambiencePreviewing) {
                _uiState.update { it.copy(ambiencePreviewing = false) }
                syncAmbience()
                changed = true
            }
            if (_uiState.value.voicePreviewing) {
                _uiState.update { it.copy(voicePreviewing = false) }
                syncVoiceGuidance()
                changed = true
            }
            if (changed) {
                abandonAudioFocus()
            }
        }
    }

    private fun pauseRunning(keepForegroundNotification: Boolean) {
        val runningId = _uiState.value.activeRunningId
        val flushedElapsedMs = currentLiveElapsedMs
        tickerJob?.cancel()
        tickerJob = null
        audioEngine.stopVoiceCues()
        audioEngine.stopVoiceGuidanceTrack()
        _uiState.update { state ->
            val updatedCards = if (runningId != null) {
                val existing = state.cards[runningId]
                if (existing != null) {
                    state.cards.toMutableMap().apply {
                        put(runningId, existing.copy(elapsedMs = max(existing.elapsedMs, flushedElapsedMs)))
                    }
                } else {
                    state.cards
                }
            } else {
                state.cards
            }
            state.copy(activeRunningId = null, cards = updatedCards)
        }
        syncAmbience()
        syncVoiceGuidance()

        if (keepForegroundNotification && runningId != null) {
            pausedSessionExerciseId = runningId
            val card = _uiState.value.cards[runningId]
            if (card != null) {
                updateForegroundNotification(runningId, card, isPaused = true, force = true)
            }
        } else {
            pausedSessionExerciseId = null
            abandonAudioFocus()
            resetNotificationCache()
            BreathingForegroundService.stopService(appContext)
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = sessionScope.launch {
            var lastElapsedRealtime = SystemClock.elapsedRealtime()
            while (isActive) {
                delay(16L)
                val now = SystemClock.elapsedRealtime()
                val delta = (now - lastElapsedRealtime).coerceIn(0L, 2000L)
                lastElapsedRealtime = now

                val state = _uiState.value
                val runningId = state.activeRunningId ?: break
                val card = state.cards[runningId] ?: break
                val isCombo = runningId == "combo-breathing"
                val totalMs = if (isCombo) state.totalComboMinutes * 60_000L else card.minutes * 60_000L
                val nextElapsedMs = currentLiveElapsedMs + delta
                currentLiveElapsedMs = nextElapsedMs
                _activeElapsedMs.value = nextElapsedMs

                if (nextElapsedMs >= totalMs) {
                    currentLiveElapsedMs = totalMs
                    _activeElapsedMs.value = totalMs
                    val completedCard = card.copy(
                        elapsedMs = totalMs,
                        isCompleted = true,
                        lastPhase = null,
                        lastCueKey = null
                    )
                    val completedMinutes = if (isCombo) state.totalComboMinutes else card.minutes
                    val updatedHistory = recordCompletedMinutes(state.weeklyHistory, completedMinutes)
                    pausedSessionExerciseId = null
                    pausedByTransientFocus = false
                    _uiState.update { s ->
                        s.copy(
                            activeRunningId = null,
                            ambiencePreviewing = false,
                            voicePreviewing = false,
                            cards = s.cards.toMutableMap().apply { put(runningId, completedCard) },
                            weeklyHistory = updatedHistory
                        )
                    }
                    syncAmbience()
                    syncVoiceGuidance()
                    resetNotificationCache()
                    BreathingForegroundService.stopService(appContext)
                    audioEngine.playCompleteCue(
                        state.voiceEnabled,
                        effectiveVoiceVolume(state.voiceVolume)
                    )
                    abandonAudioFocus()
                    break
                } else {
                    val comboRuntime = if (isCombo) BreathMath.resolveComboState(state.comboSteps, nextElapsedMs) else null
                    val activeEx = comboRuntime?.activeExercise
                        ?: BreathingCatalog.EXERCISES.firstOrNull { it.id == runningId }
                        ?: BreathingCatalog.EXERCISES.first()
                    val activeCadence = if (activeEx.isCustom) {
                        if (isCombo) {
                            state.cards[BreathingCatalog.CUSTOM_EXERCISE.id]?.cadence ?: activeEx.defaultCadence
                        } else {
                            card.cadence
                        }
                    } else {
                        activeEx.defaultCadence
                    }
                    val stepCard = if (comboRuntime != null) {
                        CardSessionState(
                            minutes = comboRuntime.activeStep.minutes,
                            cadence = activeCadence,
                            elapsedMs = comboRuntime.stepElapsedMs
                        )
                    } else {
                        card.copy(elapsedMs = nextElapsedMs)
                    }

                    val staircase = activeEx.isStaircaseSips
                    val isDouble = activeEx.isDoubleBreath
                    val snap = BreathMath.computeSnapshot(
                        cardState = stepCard,
                        isStaircaseSips = staircase,
                        isDoubleBreath = isDouble
                    )
                    val cueChanged = card.lastCueKey != snap.cueKey || card.lastPhase != snap.phase
                    if (cueChanged) {
                        if (isDouble) {
                            audioEngine.playDoubleCue(
                                cueKey = snap.cueKey,
                                volume = effectiveVoiceVolume(state.voiceVolume)
                            )
                        } else if (staircase) {
                            audioEngine.playTripleCue(
                                cueKey = snap.cueKey,
                                volume = effectiveVoiceVolume(state.voiceVolume)
                            )
                        } else {
                            audioEngine.playPhaseCue(
                                phase = snap.phase,
                                voiceEnabled = state.voiceEnabled,
                                volume = effectiveVoiceVolume(state.voiceVolume)
                            )
                        }
                    }

                    val nextDisplaySec = max(0L, ((totalMs - nextElapsedMs) + 999L) / 1000L)
                    val phaseDisplaySec = max(1, ceil(snap.phaseRemainingSec.toDouble()).toInt())
                    val activeComboIdx = comboRuntime?.activeStepIndex ?: -1
                    val shouldEmitUiState = cueChanged ||
                        lastUiUpdatedRemainingSec != nextDisplaySec ||
                        lastUiUpdatedPhaseSec != phaseDisplaySec ||
                        lastUiUpdatedComboStepIdx != activeComboIdx

                    if (shouldEmitUiState) {
                        lastUiUpdatedRemainingSec = nextDisplaySec
                        lastUiUpdatedPhaseSec = phaseDisplaySec
                        lastUiUpdatedComboStepIdx = activeComboIdx

                        val progressedCard = card.copy(
                            elapsedMs = nextElapsedMs,
                            lastPhase = snap.phase,
                            lastCueKey = snap.cueKey
                        )
                        _uiState.update { s ->
                            if (s.activeRunningId != runningId) s
                            else s.copy(cards = s.cards.toMutableMap().apply { put(runningId, progressedCard) })
                        }
                        updateForegroundNotification(
                            exId = runningId,
                            card = progressedCard,
                            isPaused = false,
                            force = cueChanged
                        )
                    }
                }
            }
        }
    }

    private fun updateForegroundNotification(
        exId: String,
        card: CardSessionState,
        isPaused: Boolean,
        force: Boolean
    ) {
        val state = _uiState.value
        val isCombo = exId == "combo-breathing"
        val totalMs = if (isCombo) state.totalComboMinutes * 60_000L else card.minutes * 60_000L
        val remainingSec = max(0L, ((totalMs - card.elapsedMs) + 999L) / 1000L)
        val comboRuntime = if (isCombo) BreathMath.resolveComboState(state.comboSteps, card.elapsedMs) else null
        val activeEx = comboRuntime?.activeExercise
            ?: BreathingCatalog.EXERCISES.firstOrNull { it.id == exId }
            ?: BreathingCatalog.EXERCISES.first()
        val stepCard = if (comboRuntime != null) {
            val activeCadence = if (activeEx.isCustom) {
                state.cards[BreathingCatalog.CUSTOM_EXERCISE.id]?.cadence ?: activeEx.defaultCadence
            } else {
                activeEx.defaultCadence
            }
            CardSessionState(
                minutes = comboRuntime.activeStep.minutes,
                cadence = activeCadence,
                elapsedMs = comboRuntime.stepElapsedMs
            )
        } else {
            card
        }
        val staircase = activeEx.isStaircaseSips
        val isDouble = activeEx.isDoubleBreath
        val snap = BreathMath.computeSnapshot(stepCard, isStaircaseSips = staircase, isDoubleBreath = isDouble)

        val shouldUpdate = force ||
            lastNotifiedPaused != isPaused ||
            lastNotifiedPhase != snap.phase ||
            lastNotifiedCueKey != snap.cueKey ||
            lastNotifiedRemainingSec != remainingSec

        if (!shouldUpdate) return

        lastNotifiedPaused = isPaused
        lastNotifiedPhase = snap.phase
        lastNotifiedCueKey = snap.cueKey
        lastNotifiedRemainingSec = remainingSec

        val exerciseName = if (isCombo && comboRuntime != null) {
            "Combo (${comboRuntime.activeStepIndex + 1}/${state.comboSteps.size}): ${comboRuntime.activeExercise.name}"
        } else {
            activeEx.name
        }
        val remainingClock = BreathMath.formatClock(remainingSec.toFloat())
        val phaseLabel = when {
            isDouble -> when (snap.cueKey) {
                "double_in" -> "Breathe In"
                "double_topup" -> "Top Up"
                else -> "Sigh Out"
            }
            staircase -> snap.sipStep?.let { "Sip $it/3" } ?: "Release"
            else -> snap.phase.label
        }
        val statusText = if (isPaused) {
            "Paused • $remainingClock left"
        } else {
            "$phaseLabel • $remainingClock left"
        }

        BreathingForegroundService.startOrUpdate(
            context = appContext,
            exerciseName = exerciseName,
            statusText = statusText,
            isPaused = isPaused
        )
    }

    private fun resetNotificationCache() {
        lastNotifiedRemainingSec = -1L
        lastNotifiedPhase = null
        lastNotifiedCueKey = null
        lastNotifiedPaused = null
    }

    private fun isStaircaseSips(exId: String): Boolean {
        return BreathingCatalog.EXERCISES.firstOrNull { it.id == exId }?.isStaircaseSips == true
    }

    private fun isDoubleBreath(exId: String): Boolean {
        return BreathingCatalog.EXERCISES.firstOrNull { it.id == exId }?.isDoubleBreath == true
    }

    private fun updateComboStepsState(transform: (List<ComboBreathingStep>) -> List<ComboBreathingStep>) {
        _uiState.update { state ->
            val newSteps = transform(state.comboSteps)
            if (newSteps == state.comboSteps) return@update state
            val isComboRunning = state.activeRunningId == "combo-breathing"
            val updatedCards = state.cards.toMutableMap().apply {
                val comboCard = get("combo-breathing")
                if (comboCard != null) {
                    val newMinutes = newSteps.sumOf { it.minutes }
                    put(
                        "combo-breathing",
                        if (!isComboRunning && comboCard.isCompleted) {
                            comboCard.copy(
                                minutes = newMinutes,
                                elapsedMs = 0L,
                                isCompleted = false,
                                lastPhase = null,
                                lastCueKey = null
                            )
                        } else {
                            comboCard.copy(minutes = newMinutes)
                        }
                    )
                }
            }
            state.copy(comboSteps = newSteps, cards = updatedCards)
        }
    }

    fun addComboStep(exerciseId: String, minutes: Int = 2) {
        val clampedMins = minutes.coerceIn(1, 30)
        updateComboStepsState { steps ->
            steps + ComboBreathingStep(exerciseId = exerciseId, minutes = clampedMins)
        }
    }

    fun removeComboStep(stepId: String) {
        updateComboStepsState { steps ->
            if (steps.size <= 1) steps else steps.filterNot { it.stepId == stepId }
        }
    }

    fun updateComboStepMinutes(stepId: String, minutes: Int) {
        val clampedMins = minutes.coerceIn(1, 30)
        updateComboStepsState { steps ->
            steps.map { if (it.stepId == stepId) it.copy(minutes = clampedMins) else it }
        }
    }

    fun updateComboStepExercise(stepId: String, newExerciseId: String) {
        updateComboStepsState { steps ->
            steps.map { if (it.stepId == stepId) it.copy(exerciseId = newExerciseId) else it }
        }
    }

    fun moveComboStep(fromIndex: Int, toIndex: Int) {
        updateComboStepsState { steps ->
            if (fromIndex !in steps.indices || toIndex !in steps.indices) steps
            else {
                val mutable = steps.toMutableList()
                val item = mutable.removeAt(fromIndex)
                mutable.add(toIndex, item)
                mutable
            }
        }
    }

    fun skipToNextComboStep() {
        val state = _uiState.value
        val comboCard = state.cards["combo-breathing"] ?: return
        val comboRuntime = BreathMath.resolveComboState(state.comboSteps, comboCard.elapsedMs)
        if (comboRuntime.activeStepIndex < state.comboSteps.size - 1) {
            val targetElapsedMs = state.comboSteps
                .take(comboRuntime.activeStepIndex + 1)
                .sumOf { it.minutes * 60_000L }
            val nextStepEx = BreathingCatalog.EXERCISES.firstOrNull {
                it.id == state.comboSteps[comboRuntime.activeStepIndex + 1].exerciseId
            } ?: BreathingCatalog.EXERCISES.first()
            val isDouble = nextStepEx.isDoubleBreath
            val isStaircase = nextStepEx.isStaircaseSips
            val nextCadence = if (nextStepEx.isCustom) {
                state.cards[BreathingCatalog.CUSTOM_EXERCISE.id]?.cadence ?: nextStepEx.defaultCadence
            } else {
                nextStepEx.defaultCadence
            }
            val nextSnap = BreathMath.computeSnapshot(
                CardSessionState(
                    minutes = state.comboSteps[comboRuntime.activeStepIndex + 1].minutes,
                    cadence = nextCadence,
                    elapsedMs = 0L
                ),
                isStaircaseSips = isStaircase,
                isDoubleBreath = isDouble
            )
            if (state.activeRunningId == "combo-breathing") {
                if (isDouble) {
                    audioEngine.playDoubleCue(nextSnap.cueKey, effectiveVoiceVolume(state.voiceVolume))
                } else if (isStaircase) {
                    audioEngine.playTripleCue(nextSnap.cueKey, effectiveVoiceVolume(state.voiceVolume))
                } else {
                    audioEngine.playPhaseCue(nextSnap.phase, state.voiceEnabled, effectiveVoiceVolume(state.voiceVolume))
                }
            }
            val updatedCard = comboCard.copy(
                elapsedMs = targetElapsedMs,
                lastPhase = nextSnap.phase,
                lastCueKey = nextSnap.cueKey
            )
            if (state.activeRunningId == "combo-breathing") {
                currentLiveElapsedMs = targetElapsedMs
                _activeElapsedMs.value = targetElapsedMs
                lastUiUpdatedRemainingSec = -1L
                lastUiUpdatedPhaseSec = -1
                lastUiUpdatedComboStepIdx = comboRuntime.activeStepIndex + 1
            }
            _uiState.update { s ->
                s.copy(cards = s.cards.toMutableMap().apply { put("combo-breathing", updatedCard) })
            }
            updateForegroundNotification(
                exId = "combo-breathing",
                card = updatedCard,
                isPaused = state.activeRunningId != "combo-breathing",
                force = true
            )
        }
    }

    private fun syncAmbience() {
        val s = _uiState.value
        val shouldPlay = s.ambienceEnabled && (s.activeRunningId != null || s.ambiencePreviewing)
        audioEngine.syncAmbience(
            shouldPlay = shouldPlay,
            trackId = s.ambienceTrackId,
            volume = effectiveAmbienceVolume(s.ambienceVolume)
        )
    }

    private fun syncVoiceGuidance() {
        val s = _uiState.value
        val shouldPlay = s.voiceEnabled && (s.activeRunningId != null || s.voicePreviewing)
        audioEngine.syncVoiceGuidance(
            shouldPlay = shouldPlay,
            trackId = s.voiceTrackId,
            volume = effectiveVoiceVolume(s.voiceVolume)
        )
    }

    private fun applyEffectiveVolumes() {
        val s = _uiState.value
        audioEngine.setVoiceVolume(effectiveVoiceVolume(s.voiceVolume))
        audioEngine.setAmbienceVolume(effectiveAmbienceVolume(s.ambienceVolume))
    }

    private fun effectiveVoiceVolume(base: Float): Float {
        return if (isDucked) (base * 0.35f).coerceIn(0f, 1f) else base
    }

    private fun effectiveAmbienceVolume(base: Float): Float {
        return if (isDucked) (base * 0.25f).coerceIn(0f, 1f) else base
    }

    private fun requestAudioFocusIfNeeded() {
        runCatching {
            audioManager?.requestAudioFocus(audioFocusRequest)
        }
    }

    private fun abandonAudioFocus() {
        runCatching {
            audioManager?.abandonAudioFocusRequest(audioFocusRequest)
        }
    }

    private fun loadWeeklyHistory(): List<DailyBreathingStat> {
        val today = LocalDate.now()
        val savedJson = prefs.getString(KEY_HISTORY_JSON, null)
        val savedMap = runCatching {
            if (savedJson.isNullOrBlank()) null else JSONObject(savedJson)
        }.getOrNull()

        return (6 downTo 0).map { daysAgo ->
            val date = today.minusDays(daysAgo.toLong())
            val key = date.toString()
            val label = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)
            val mins = if (savedMap != null && savedMap.has(key)) {
                savedMap.optInt(key, 0).coerceAtLeast(0)
            } else {
                0
            }
            DailyBreathingStat(dateKey = key, dayLabel = label, minutes = mins)
        }
    }

    private fun recordCompletedMinutes(
        history: List<DailyBreathingStat>,
        minutes: Int
    ): List<DailyBreathingStat> {
        val todayKey = LocalDate.now().toString()
        val updated = history.map { stat ->
            if (stat.dateKey == todayKey) stat.copy(minutes = stat.minutes + minutes) else stat
        }
        val json = JSONObject()
        updated.forEach { json.put(it.dateKey, it.minutes) }
        prefs.edit().putString(KEY_HISTORY_JSON, json.toString()).apply()
        return updated
    }

    companion object {
        private const val PREFS_NAME = "samyuktha_breathing_history_real_v1"
        private const val KEY_HISTORY_JSON = "weekly_real_minutes_map"

        @Volatile
        private var instance: BreathingSessionManager? = null

        fun getInstance(context: Context): BreathingSessionManager {
            return instance ?: synchronized(this) {
                instance ?: BreathingSessionManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
