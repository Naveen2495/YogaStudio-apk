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
import kotlinx.coroutines.withContext
import org.json.JSONArray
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
        loadPracticeSummary().let { summary ->
            BreathingStudioUiState(
                weeklyHistory = summary.weeklyHistory,
                practiceHistoryMap = summary.practiceHistoryMap,
                totalCompletedSessions = summary.totalCompletedSessions,
                totalCompletedMinutes = summary.totalCompletedMinutes,
                currentPracticeStreak = summary.currentPracticeStreak,
                longestPracticeStreak = summary.longestPracticeStreak
            )
        }
    )
    val uiState: StateFlow<BreathingStudioUiState> = _uiState.asStateFlow()

    private val _activeElapsedMs = MutableStateFlow(0L)
    val activeElapsedMs: StateFlow<Long> = _activeElapsedMs.asStateFlow()

    // Coarse (~1Hz / phase-change) elapsed flow for active card countdown text & progress bar only
    private val _activeDisplayElapsedMs = MutableStateFlow(0L)
    val activeDisplayElapsedMs: StateFlow<Long> = _activeDisplayElapsedMs.asStateFlow()

    @Volatile
    private var currentLiveElapsedMs: Long = 0L
    @Volatile
    private var sessionAnchorRealtimeMs: Long = 0L
    @Volatile
    private var activeTotalMs: Long = 0L
    private var lastUiUpdatedRemainingSec: Long = -1L
    private var lastUiUpdatedPhaseSec: Int = -1
    private var lastUiUpdatedComboStepIdx: Int = -1
    private var lastUiUpdatedComboInGap: Boolean = false

    fun liveElapsedMs(): Long {
        val total = activeTotalMs
        return if (_uiState.value.activeRunningId != null && total > 0L) {
            (SystemClock.elapsedRealtime() - sessionAnchorRealtimeMs).coerceIn(0L, total)
        } else {
            currentLiveElapsedMs
        }
    }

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

        val presetIds = BreathingCatalog.PRESET_EXERCISES.map { it.id }.toSet()
        val runningPreset = current.activeRunningId != null && current.activeRunningId in presetIds
        if (runningPreset) {
            pauseRunning(keepForegroundNotification = false)
        }

        _uiState.update { state ->
            val updateFullscreen = state.fullscreenId != null && state.fullscreenId in presetIds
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
        _activeDisplayElapsedMs.value = 0L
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
            val customCard = current.cards[BreathingCatalog.CUSTOM_EXERCISE.id]
            val activeCadence = if (comboRuntime.activeExercise.isCustom) {
                customCard?.cadence ?: comboRuntime.activeExercise.defaultCadence
            } else {
                comboRuntime.activeExercise.defaultCadence
            }
            val activeProg = if (comboRuntime.activeExercise.isCustom) {
                customCard?.progressive ?: ProgressiveLoadConfig()
            } else {
                ProgressiveLoadConfig()
            }
            CardSessionState(
                minutes = comboRuntime.activeStep.minutes,
                cadence = activeCadence,
                progressive = activeProg,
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
        val isStartingInGap = comboRuntime?.isInTransitionGap == true
        val updatedCard = if (isStartingInGap) {
            audioEngine.stopVoiceCues()
            resetCard.copy(lastPhase = null, lastCueKey = "combo_gap")
        } else if (isDouble || staircase) {
            val pattern = if (isDouble) CycleLoopPattern.DOUBLE else CycleLoopPattern.TRIPLE
            audioEngine.startOrSyncCycleLoop(
                pattern = pattern,
                elapsedMs = snapCard.elapsedMs,
                volume = effectiveVoiceVolume(current.voiceVolume),
                voiceEnabled = current.voiceEnabled,
                forceResync = true
            )
            if (!current.voiceEnabled && resetCard.elapsedMs == 0L) {
                if (isDouble) {
                    audioEngine.playDoubleCue(
                        cueKey = initialSnapshot.cueKey,
                        volume = effectiveVoiceVolume(current.voiceVolume),
                        voiceEnabled = false
                    )
                } else {
                    audioEngine.playTripleCue(
                        cueKey = initialSnapshot.cueKey,
                        volume = effectiveVoiceVolume(current.voiceVolume),
                        voiceEnabled = false
                    )
                }
            }
            resetCard.copy(lastPhase = initialSnapshot.phase, lastCueKey = initialSnapshot.cueKey)
        } else {
            audioEngine.stopCycleLoop()
            if (resetCard.elapsedMs == 0L) {
                audioEngine.playPhaseCue(
                    phase = initialSnapshot.phase,
                    voiceEnabled = current.voiceEnabled,
                    volume = effectiveVoiceVolume(current.voiceVolume),
                    trackId = current.voiceTrackId
                )
            }
            resetCard.copy(lastPhase = initialSnapshot.phase, lastCueKey = initialSnapshot.cueKey)
        }

        val totalMs = if (isCombo) BreathMath.totalComboDurationMs(current.comboSteps) else updatedCard.minutes * 60_000L
        currentLiveElapsedMs = updatedCard.elapsedMs
        activeTotalMs = totalMs
        sessionAnchorRealtimeMs = SystemClock.elapsedRealtime() - currentLiveElapsedMs
        _activeElapsedMs.value = currentLiveElapsedMs
        _activeDisplayElapsedMs.value = currentLiveElapsedMs
        lastUiUpdatedRemainingSec = -1L
        lastUiUpdatedPhaseSec = -1
        lastUiUpdatedComboStepIdx = comboRuntime?.activeStepIndex ?: -1
        lastUiUpdatedComboInGap = isStartingInGap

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
            _activeDisplayElapsedMs.value = 0L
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
            _activeDisplayElapsedMs.value = 0L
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
            _activeDisplayElapsedMs.value = 0L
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

    fun updateProgressiveLoad(exId: String, progressive: ProgressiveLoadConfig) {
        val current = _uiState.value
        val card = current.cards[exId] ?: return
        val wasRunning = current.activeRunningId == exId
        val wasPausedNotificationTarget = pausedSessionExerciseId == exId && current.activeRunningId == null
        if (wasRunning) {
            tickerJob?.cancel()
            tickerJob = null
            currentLiveElapsedMs = 0L
            _activeElapsedMs.value = 0L
            _activeDisplayElapsedMs.value = 0L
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
                            progressive = progressive.normalized(),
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
        var nextStateSnapshot: BreathingStudioUiState? = null
        _uiState.update { state ->
            val next = !state.voiceEnabled
            if (!next) {
                audioEngine.stopVoiceCues()
                audioEngine.stopVoiceGuidanceTrack()
            }
            state.copy(
                voiceEnabled = next,
                voicePreviewing = if (!next) false else state.voicePreviewing
            ).also { nextStateSnapshot = it }
        }
        val nextState = nextStateSnapshot
        if (nextState != null && nextState.voiceEnabled && nextState.activeRunningId != null) {
            syncActiveCycleLoopIfNeeded(nextState, forceResync = true)
        }
        syncVoiceGuidance()
    }

    fun setVoiceVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        audioEngine.setVoiceVolume(effectiveVoiceVolume(clamped))
        _uiState.update { it.copy(voiceVolume = clamped) }
        val state = _uiState.value
        if (state.voiceEnabled && state.activeRunningId != null && clamped > 0.01f) {
            syncActiveCycleLoopIfNeeded(state, forceResync = false)
        }
        syncVoiceGuidance()
    }

    fun selectVoiceTrack(trackId: String) {
        val resolvedId = BreathingCatalog.BREATHING_VOICE_TRACKS.firstOrNull { it.id == trackId }?.id
            ?: BreathingCatalog.BREATHING_VOICE_TRACKS.first().id
        requestAudioFocusIfNeeded()
        _uiState.update {
            it.copy(
                voiceTrackId = resolvedId,
                voiceEnabled = true,
                voicePreviewing = true
            )
        }
        val state = _uiState.value
        if (state.activeRunningId == null) {
            audioEngine.playVoiceTrackPreview(resolvedId, effectiveVoiceVolume(state.voiceVolume))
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
        val resolvedId = BreathingCatalog.AMBIENCE_TRACKS.firstOrNull { it.id == trackId }?.id
            ?: BreathingCatalog.AMBIENCE_TRACKS.first().id
        requestAudioFocusIfNeeded()
        _uiState.update {
            it.copy(
                ambienceTrackId = resolvedId,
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
        _activeDisplayElapsedMs.value = flushedElapsedMs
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
                val totalMs = if (isCombo) BreathMath.totalComboDurationMs(state.comboSteps) else card.minutes * 60_000L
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
                    val completedSpec = BreathingCatalog.EXERCISES.firstOrNull { it.id == runningId }
                    val completedLabel = if (isCombo) {
                        "Combo Breathing (${state.comboSteps.size} steps · $completedMinutes min)"
                    } else {
                        "${completedSpec?.name ?: "Breathing"} ($completedMinutes min)"
                    }
                    val summary = withContext(Dispatchers.IO) {
                        persistCompletedSession(
                            minutes = completedMinutes,
                            exerciseLabel = completedLabel
                        )
                    }
                    _activeDisplayElapsedMs.value = totalMs
                    pausedSessionExerciseId = null
                    pausedByTransientFocus = false
                    _uiState.update { s ->
                        s.copy(
                            activeRunningId = null,
                            ambiencePreviewing = false,
                            voicePreviewing = false,
                            cards = s.cards.toMutableMap().apply { put(runningId, completedCard) },
                            weeklyHistory = summary.weeklyHistory,
                            practiceHistoryMap = summary.practiceHistoryMap,
                            totalCompletedSessions = summary.totalCompletedSessions,
                            totalCompletedMinutes = summary.totalCompletedMinutes,
                            currentPracticeStreak = summary.currentPracticeStreak,
                            longestPracticeStreak = summary.longestPracticeStreak
                        )
                    }
                    syncAmbience()
                    syncVoiceGuidance()
                    resetNotificationCache()
                    BreathingForegroundService.stopService(appContext)
                    audioEngine.stopCycleLoop()
                    audioEngine.playCompleteCue(
                        voiceEnabled = state.voiceEnabled,
                        volume = effectiveVoiceVolume(state.voiceVolume),
                        trackId = state.voiceTrackId
                    )
                    abandonAudioFocus()
                    break
                } else {
                    val comboRuntime = if (isCombo) BreathMath.resolveComboState(state.comboSteps, nextElapsedMs) else null
                    val activeEx = comboRuntime?.activeExercise
                        ?: BreathingCatalog.EXERCISES.firstOrNull { it.id == runningId }
                        ?: BreathingCatalog.EXERCISES.first()
                    val customCard = state.cards[BreathingCatalog.CUSTOM_EXERCISE.id]
                    val activeCadence = if (activeEx.isCustom) {
                        if (isCombo) {
                            customCard?.cadence ?: activeEx.defaultCadence
                        } else {
                            card.cadence
                        }
                    } else {
                        activeEx.defaultCadence
                    }
                    val activeProgressive = if (activeEx.isCustom) {
                        if (isCombo) {
                            customCard?.progressive ?: ProgressiveLoadConfig()
                        } else {
                            card.progressive
                        }
                    } else {
                        ProgressiveLoadConfig()
                    }
                    val stepCard = if (comboRuntime != null) {
                        CardSessionState(
                            minutes = comboRuntime.activeStep.minutes,
                            cadence = activeCadence,
                            progressive = activeProgressive,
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
                    val activeComboIdx = comboRuntime?.activeStepIndex ?: -1
                    val inComboGap = comboRuntime?.isInTransitionGap == true
                    val enteredComboGap = isCombo && inComboGap && !lastUiUpdatedComboInGap
                    val exitedComboGap = isCombo && !inComboGap && lastUiUpdatedComboInGap
                    val comboStepChanged = isCombo && !inComboGap && (
                        exitedComboGap || (lastUiUpdatedComboStepIdx != -1 && activeComboIdx != lastUiUpdatedComboStepIdx)
                    )
                    val cueChanged = !inComboGap && (card.lastCueKey != snap.cueKey || card.lastPhase != snap.phase)

                    if (inComboGap) {
                        if (enteredComboGap) {
                            audioEngine.stopVoiceCues()
                        }
                    } else if (comboStepChanged) {
                        if (isDouble || staircase) {
                            val pattern = if (isDouble) CycleLoopPattern.DOUBLE else CycleLoopPattern.TRIPLE
                            audioEngine.startOrSyncCycleLoop(
                                pattern = pattern,
                                elapsedMs = stepCard.elapsedMs,
                                volume = effectiveVoiceVolume(state.voiceVolume),
                                voiceEnabled = state.voiceEnabled,
                                forceResync = true
                            )
                            if (!state.voiceEnabled) {
                                if (isDouble) {
                                    audioEngine.playDoubleCue(
                                        cueKey = snap.cueKey,
                                        volume = effectiveVoiceVolume(state.voiceVolume),
                                        voiceEnabled = false
                                    )
                                } else {
                                    audioEngine.playTripleCue(
                                        cueKey = snap.cueKey,
                                        volume = effectiveVoiceVolume(state.voiceVolume),
                                        voiceEnabled = false
                                    )
                                }
                            }
                        } else {
                            audioEngine.stopCycleLoop()
                            audioEngine.playPhaseCue(
                                phase = snap.phase,
                                voiceEnabled = state.voiceEnabled,
                                volume = effectiveVoiceVolume(state.voiceVolume),
                                trackId = state.voiceTrackId
                            )
                        }
                    } else if (cueChanged) {
                        if (isDouble) {
                            if (state.voiceEnabled) {
                                audioEngine.startOrSyncCycleLoop(
                                    pattern = CycleLoopPattern.DOUBLE,
                                    elapsedMs = stepCard.elapsedMs,
                                    volume = effectiveVoiceVolume(state.voiceVolume),
                                    voiceEnabled = true
                                )
                            } else {
                                audioEngine.playDoubleCue(
                                    cueKey = snap.cueKey,
                                    volume = effectiveVoiceVolume(state.voiceVolume),
                                    voiceEnabled = false
                                )
                            }
                        } else if (staircase) {
                            if (state.voiceEnabled) {
                                audioEngine.startOrSyncCycleLoop(
                                    pattern = CycleLoopPattern.TRIPLE,
                                    elapsedMs = stepCard.elapsedMs,
                                    volume = effectiveVoiceVolume(state.voiceVolume),
                                    voiceEnabled = true
                                )
                            } else {
                                audioEngine.playTripleCue(
                                    cueKey = snap.cueKey,
                                    volume = effectiveVoiceVolume(state.voiceVolume),
                                    voiceEnabled = false
                                )
                            }
                        } else {
                            audioEngine.stopCycleLoop()
                            audioEngine.playPhaseCue(
                                phase = snap.phase,
                                voiceEnabled = state.voiceEnabled,
                                volume = effectiveVoiceVolume(state.voiceVolume),
                                trackId = state.voiceTrackId
                            )
                        }
                    }

                    val nextDisplaySec = max(0L, ((totalMs - nextElapsedMs) + 999L) / 1000L)
                    val phaseDisplaySec = if (inComboGap && comboRuntime != null) {
                        max(1, ceil(comboRuntime.gapRemainingMs / 1000.0).toInt())
                    } else {
                        max(1, ceil(snap.phaseRemainingSec.toDouble()).toInt())
                    }
                    val isInitialTick = lastUiUpdatedComboStepIdx == -1 && isCombo
                    val shouldEmitDisplayTick = cueChanged ||
                        comboStepChanged ||
                        enteredComboGap ||
                        isInitialTick ||
                        lastUiUpdatedRemainingSec != nextDisplaySec ||
                        lastUiUpdatedPhaseSec != phaseDisplaySec

                    if (shouldEmitDisplayTick) {
                        lastUiUpdatedRemainingSec = nextDisplaySec
                        lastUiUpdatedPhaseSec = phaseDisplaySec
                        _activeDisplayElapsedMs.value = nextElapsedMs

                        val progressedCard = card.copy(
                            elapsedMs = nextElapsedMs,
                            lastPhase = if (inComboGap) null else snap.phase,
                            lastCueKey = if (inComboGap) "combo_gap" else snap.cueKey
                        )
                        val shouldEmitUiState = cueChanged || comboStepChanged || enteredComboGap || isInitialTick
                        if (shouldEmitUiState) {
                            lastUiUpdatedComboStepIdx = activeComboIdx
                            lastUiUpdatedComboInGap = inComboGap
                            _uiState.update { s ->
                                if (s.activeRunningId != runningId) s
                                else s.copy(cards = s.cards.toMutableMap().apply { put(runningId, progressedCard) })
                            }
                        }
                        updateForegroundNotification(
                            exId = runningId,
                            card = progressedCard,
                            isPaused = false,
                            force = cueChanged || comboStepChanged || enteredComboGap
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
        val totalMs = if (isCombo) BreathMath.totalComboDurationMs(state.comboSteps) else card.minutes * 60_000L
        val remainingSec = max(0L, ((totalMs - card.elapsedMs) + 999L) / 1000L)
        val comboRuntime = if (isCombo) BreathMath.resolveComboState(state.comboSteps, card.elapsedMs) else null
        val activeEx = comboRuntime?.activeExercise
            ?: BreathingCatalog.EXERCISES.firstOrNull { it.id == exId }
            ?: BreathingCatalog.EXERCISES.first()
        val stepCard = if (comboRuntime != null) {
            val customCard = state.cards[BreathingCatalog.CUSTOM_EXERCISE.id]
            val activeCadence = if (activeEx.isCustom) {
                customCard?.cadence ?: activeEx.defaultCadence
            } else {
                activeEx.defaultCadence
            }
            val activeProg = if (activeEx.isCustom) {
                customCard?.progressive ?: ProgressiveLoadConfig()
            } else {
                ProgressiveLoadConfig()
            }
            CardSessionState(
                minutes = comboRuntime.activeStep.minutes,
                cadence = activeCadence,
                progressive = activeProg,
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
            comboRuntime?.isInTransitionGap == true -> {
                val gapSec = max(1, ceil(comboRuntime.gapRemainingMs / 1000.0).toInt())
                "Next in ${gapSec}s"
            }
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
            val targetElapsedMs = BreathMath.comboStepStartMs(
                comboSteps = state.comboSteps,
                stepIndex = comboRuntime.activeStepIndex + 1
            )
            val nextStepEx = BreathingCatalog.EXERCISES.firstOrNull {
                it.id == state.comboSteps[comboRuntime.activeStepIndex + 1].exerciseId
            } ?: BreathingCatalog.EXERCISES.first()
            val isDouble = nextStepEx.isDoubleBreath
            val isStaircase = nextStepEx.isStaircaseSips
            val customCard = state.cards[BreathingCatalog.CUSTOM_EXERCISE.id]
            val nextCadence = if (nextStepEx.isCustom) {
                customCard?.cadence ?: nextStepEx.defaultCadence
            } else {
                nextStepEx.defaultCadence
            }
            val nextProg = if (nextStepEx.isCustom) {
                customCard?.progressive ?: ProgressiveLoadConfig()
            } else {
                ProgressiveLoadConfig()
            }
            val nextSnap = BreathMath.computeSnapshot(
                CardSessionState(
                    minutes = state.comboSteps[comboRuntime.activeStepIndex + 1].minutes,
                    cadence = nextCadence,
                    progressive = nextProg,
                    elapsedMs = 0L
                ),
                isStaircaseSips = isStaircase,
                isDoubleBreath = isDouble
            )
            if (state.activeRunningId == "combo-breathing") {
                if (isDouble || isStaircase) {
                    val pattern = if (isDouble) CycleLoopPattern.DOUBLE else CycleLoopPattern.TRIPLE
                    audioEngine.startOrSyncCycleLoop(
                        pattern = pattern,
                        elapsedMs = 0L,
                        volume = effectiveVoiceVolume(state.voiceVolume),
                        voiceEnabled = state.voiceEnabled,
                        forceResync = true
                    )
                    if (!state.voiceEnabled) {
                        if (isDouble) {
                            audioEngine.playDoubleCue(nextSnap.cueKey, effectiveVoiceVolume(state.voiceVolume), false)
                        } else {
                            audioEngine.playTripleCue(nextSnap.cueKey, effectiveVoiceVolume(state.voiceVolume), false)
                        }
                    }
                } else {
                    audioEngine.stopCycleLoop()
                    audioEngine.playPhaseCue(nextSnap.phase, state.voiceEnabled, effectiveVoiceVolume(state.voiceVolume), state.voiceTrackId)
                }
            }
            val updatedCard = comboCard.copy(
                elapsedMs = targetElapsedMs,
                lastPhase = nextSnap.phase,
                lastCueKey = nextSnap.cueKey
            )
            if (state.activeRunningId == "combo-breathing") {
                currentLiveElapsedMs = targetElapsedMs
                sessionAnchorRealtimeMs = SystemClock.elapsedRealtime() - targetElapsedMs
                _activeElapsedMs.value = targetElapsedMs
                _activeDisplayElapsedMs.value = targetElapsedMs
                lastUiUpdatedRemainingSec = -1L
                lastUiUpdatedPhaseSec = -1
                lastUiUpdatedComboStepIdx = comboRuntime.activeStepIndex + 1
                lastUiUpdatedComboInGap = false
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

    private fun syncActiveCycleLoopIfNeeded(
        state: BreathingStudioUiState,
        forceResync: Boolean
    ) {
        val runningId = state.activeRunningId ?: return
        val elapsed = liveElapsedMs()
        val isCombo = runningId == "combo-breathing"
        val comboRuntime = if (isCombo) BreathMath.resolveComboState(state.comboSteps, elapsed) else null
        if (comboRuntime?.isInTransitionGap == true) {
            audioEngine.stopCycleLoop()
            return
        }
        val activeExId = comboRuntime?.activeExercise?.id ?: runningId
        val stepElapsedMs = comboRuntime?.stepElapsedMs ?: elapsed
        val isDouble = isDoubleBreath(activeExId)
        val staircase = isStaircaseSips(activeExId)
        if (isDouble || staircase) {
            val pattern = if (isDouble) CycleLoopPattern.DOUBLE else CycleLoopPattern.TRIPLE
            audioEngine.startOrSyncCycleLoop(
                pattern = pattern,
                elapsedMs = stepElapsedMs,
                volume = effectiveVoiceVolume(state.voiceVolume),
                voiceEnabled = state.voiceEnabled,
                forceResync = forceResync
            )
        } else {
            audioEngine.stopCycleLoop()
        }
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

    private data class PracticeSummarySnapshot(
        val weeklyHistory: List<DailyBreathingStat>,
        val practiceHistoryMap: Map<String, BreathingDayPracticeRecord>,
        val totalCompletedSessions: Int,
        val totalCompletedMinutes: Int,
        val currentPracticeStreak: Int,
        val longestPracticeStreak: Int
    )

    private fun loadAllPracticeRecords(): MutableMap<String, BreathingDayPracticeRecord> {
        val records = linkedMapOf<String, BreathingDayPracticeRecord>()
        val calendarJson = prefs.getString(KEY_CALENDAR_PRACTICE_JSON, null)
        if (!calendarJson.isNullOrBlank()) {
            runCatching {
                val root = JSONObject(calendarJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val parsedDate = runCatching { LocalDate.parse(key) }.getOrNull() ?: continue
                    val obj = root.optJSONObject(key) ?: continue
                    val sessions = obj.optInt("sessions", 0).coerceAtLeast(0)
                    val minutes = obj.optInt("minutes", 0).coerceAtLeast(0)
                    val exArray = obj.optJSONArray("exercises")
                    val exNames = buildList {
                        if (exArray != null) {
                            for (i in 0 until exArray.length()) {
                                val item = exArray.optString(i, "").trim()
                                if (item.isNotEmpty()) add(item)
                            }
                        }
                    }
                    if (sessions > 0 || minutes > 0) {
                        records[parsedDate.toString()] = BreathingDayPracticeRecord(
                            dateKey = parsedDate.toString(),
                            sessions = max(sessions, if (minutes > 0) 1 else 0),
                            minutes = minutes,
                            exerciseNames = exNames
                        )
                    }
                }
            }
        }

        // Backfill/merge any legacy 7-day minutes that predate the v1 calendar store
        val legacyJson = prefs.getString(KEY_HISTORY_JSON, null)
        if (!legacyJson.isNullOrBlank()) {
            runCatching {
                val root = JSONObject(legacyJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val parsedDate = runCatching { LocalDate.parse(key) }.getOrNull() ?: continue
                    val legacyMins = root.optInt(key, 0).coerceAtLeast(0)
                    if (legacyMins > 0) {
                        val dateKey = parsedDate.toString()
                        val existing = records[dateKey]
                        if (existing == null) {
                            records[dateKey] = BreathingDayPracticeRecord(
                                dateKey = dateKey,
                                sessions = 1,
                                minutes = legacyMins
                            )
                        } else if (existing.minutes < legacyMins) {
                            records[dateKey] = existing.copy(
                                sessions = max(existing.sessions, 1),
                                minutes = legacyMins
                            )
                        }
                    }
                }
            }
        }

        return records
    }

    private fun buildPracticeSummary(
        records: Map<String, BreathingDayPracticeRecord>,
        today: LocalDate = LocalDate.now()
    ): PracticeSummarySnapshot {
        val weekly = (6 downTo 0).map { daysAgo ->
            val date = today.minusDays(daysAgo.toLong())
            val key = date.toString()
            val label = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)
            val record = records[key]
            DailyBreathingStat(
                dateKey = key,
                dayLabel = label,
                minutes = record?.minutes ?: 0,
                sessions = record?.sessions ?: 0
            )
        }

        val practicedDatesAsc = records.entries
            .filter { it.value.sessions > 0 || it.value.minutes > 0 }
            .mapNotNull { runCatching { LocalDate.parse(it.key) }.getOrNull() }
            .distinct()
            .sorted()
        val practicedDateSet = practicedDatesAsc.toSet()

        val totalSessions = records.values.sumOf { it.sessions }
        val totalMinutes = records.values.sumOf { it.minutes }
        val currentStreak = BreathingPracticeStatsHelper.computeActiveStreak(practicedDateSet, today)
        val longestStreak = BreathingPracticeStatsHelper.computeLongestStreak(practicedDatesAsc)

        return PracticeSummarySnapshot(
            weeklyHistory = weekly,
            practiceHistoryMap = records.toMap(),
            totalCompletedSessions = totalSessions,
            totalCompletedMinutes = totalMinutes,
            currentPracticeStreak = currentStreak,
            longestPracticeStreak = longestStreak
        )
    }

    private fun loadPracticeSummary(today: LocalDate = LocalDate.now()): PracticeSummarySnapshot {
        val records = loadAllPracticeRecords()
        return buildPracticeSummary(records, today)
    }

    private fun persistCompletedSession(
        minutes: Int,
        exerciseLabel: String,
        date: LocalDate = LocalDate.now()
    ): PracticeSummarySnapshot {
        val records = loadAllPracticeRecords()
        val dateKey = date.toString()
        val existing = records[dateKey]
        val updatedExercises = ((existing?.exerciseNames.orEmpty()) + exerciseLabel)
            .filter { it.isNotBlank() }
            .takeLast(20)
        records[dateKey] = BreathingDayPracticeRecord(
            dateKey = dateKey,
            sessions = (existing?.sessions ?: 0) + 1,
            minutes = (existing?.minutes ?: 0) + max(1, minutes),
            exerciseNames = updatedExercises
        )

        val calendarJson = JSONObject()
        records.forEach { (key, record) ->
            val dayObj = JSONObject().apply {
                put("sessions", record.sessions)
                put("minutes", record.minutes)
                put("exercises", JSONArray(record.exerciseNames))
            }
            calendarJson.put(key, dayObj)
        }

        val summary = buildPracticeSummary(records, date)
        val legacyWeeklyJson = JSONObject()
        summary.weeklyHistory.forEach { legacyWeeklyJson.put(it.dateKey, it.minutes) }

        prefs.edit()
            .putString(KEY_CALENDAR_PRACTICE_JSON, calendarJson.toString())
            .putString(KEY_HISTORY_JSON, legacyWeeklyJson.toString())
            .apply()

        return summary
    }

    internal fun recordPracticeCompletion(
        minutes: Int,
        exerciseLabel: String,
        date: LocalDate = LocalDate.now()
    ) {
        val summary = persistCompletedSession(minutes = minutes, exerciseLabel = exerciseLabel, date = date)
        _uiState.update { s ->
            s.copy(
                weeklyHistory = summary.weeklyHistory,
                practiceHistoryMap = summary.practiceHistoryMap,
                totalCompletedSessions = summary.totalCompletedSessions,
                totalCompletedMinutes = summary.totalCompletedMinutes,
                currentPracticeStreak = summary.currentPracticeStreak,
                longestPracticeStreak = summary.longestPracticeStreak
            )
        }
    }

    internal fun clearPracticeHistoryForTest() {
        prefs.edit()
            .remove(KEY_CALENDAR_PRACTICE_JSON)
            .remove(KEY_HISTORY_JSON)
            .apply()
        val summary = loadPracticeSummary()
        _uiState.update { s ->
            s.copy(
                weeklyHistory = summary.weeklyHistory,
                practiceHistoryMap = summary.practiceHistoryMap,
                totalCompletedSessions = summary.totalCompletedSessions,
                totalCompletedMinutes = summary.totalCompletedMinutes,
                currentPracticeStreak = summary.currentPracticeStreak,
                longestPracticeStreak = summary.longestPracticeStreak
            )
        }
    }

    companion object {
        private const val PREFS_NAME = "samyuktha_breathing_history_real_v1"
        private const val KEY_HISTORY_JSON = "weekly_real_minutes_map"
        private const val KEY_CALENDAR_PRACTICE_JSON = "breathing_calendar_practice_v1"

        @Volatile
        private var instance: BreathingSessionManager? = null

        fun getInstance(context: Context): BreathingSessionManager {
            return instance ?: synchronized(this) {
                instance ?: BreathingSessionManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
