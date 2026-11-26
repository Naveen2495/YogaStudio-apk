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

    private var tickerJob: Job? = null
    private var pausedSessionExerciseId: String? = null
    private var pausedByTransientFocus = false
    private var isDucked = false
    private var lastNotifiedRemainingSec: Long = -1L
    private var lastNotifiedPhase: BreathPhase? = null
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
        audioEngine.stopVoiceCues()
        abandonAudioFocus()
        _uiState.update { it.copy(activeRunningId = null, ambiencePreviewing = false) }
        syncAmbience()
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
            card.copy(elapsedMs = 0L, isCompleted = false, lastPhase = null)
        } else {
            card
        }

        requestAudioFocusIfNeeded()
        isDucked = false
        pausedByTransientFocus = false
        pausedSessionExerciseId = exId

        val initialSnapshot = BreathMath.computeSnapshot(resetCard)
        val updatedCard = if (resetCard.elapsedMs == 0L) {
            audioEngine.playPhaseCue(
                phase = initialSnapshot.phase,
                voiceEnabled = current.voiceEnabled,
                volume = effectiveVoiceVolume(current.voiceVolume)
            )
            resetCard.copy(lastPhase = initialSnapshot.phase)
        } else {
            resetCard
        }

        _uiState.update { state ->
            state.copy(
                activeRunningId = exId,
                ambiencePreviewing = false,
                cards = state.cards.toMutableMap().apply { put(exId, updatedCard) }
            )
        }

        syncAmbience()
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
            audioEngine.stopVoiceCues()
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
                        card.copy(elapsedMs = 0L, isCompleted = false, lastPhase = null)
                    )
                }
            )
        }
        if (wasRunning) syncAmbience()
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
            audioEngine.stopVoiceCues()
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
                            lastPhase = null
                        )
                    )
                }
            )
        }
        if (wasRunning) syncAmbience()
    }

    fun updateCustomCadence(exId: String, field: CadenceField, seconds: Int) {
        val current = _uiState.value
        val card = current.cards[exId] ?: return
        val wasRunning = current.activeRunningId == exId
        val wasPausedNotificationTarget = pausedSessionExerciseId == exId && current.activeRunningId == null
        if (wasRunning) {
            tickerJob?.cancel()
            tickerJob = null
            audioEngine.stopVoiceCues()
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
                            lastPhase = null
                        )
                    )
                }
            )
        }
        if (wasRunning) syncAmbience()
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
            if (!next) audioEngine.stopVoiceCues()
            state.copy(voiceEnabled = next)
        }
    }

    fun setVoiceVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        audioEngine.setVoiceVolume(effectiveVoiceVolume(clamped))
        _uiState.update { it.copy(voiceVolume = clamped) }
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
     * Stops ambience preview when leaving the screen or going to background if no
     * breathing exercise session is currently active. Active sessions persist in background.
     */
    fun pauseAmbiencePreviewOnly() {
        if (_uiState.value.activeRunningId == null && _uiState.value.ambiencePreviewing) {
            _uiState.update { it.copy(ambiencePreviewing = false) }
            syncAmbience()
            abandonAudioFocus()
        }
    }

    private fun pauseRunning(keepForegroundNotification: Boolean) {
        val runningId = _uiState.value.activeRunningId
        tickerJob?.cancel()
        tickerJob = null
        audioEngine.stopVoiceCues()
        _uiState.update { it.copy(activeRunningId = null) }
        syncAmbience()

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
                val totalMs = card.minutes * 60_000L
                val nextElapsedMs = card.elapsedMs + delta

                if (nextElapsedMs >= totalMs) {
                    val completedCard = card.copy(
                        elapsedMs = totalMs,
                        isCompleted = true,
                        lastPhase = null
                    )
                    val updatedHistory = recordCompletedMinutes(state.weeklyHistory, card.minutes)
                    pausedSessionExerciseId = null
                    pausedByTransientFocus = false
                    _uiState.update { s ->
                        s.copy(
                            activeRunningId = null,
                            ambiencePreviewing = false,
                            cards = s.cards.toMutableMap().apply { put(runningId, completedCard) },
                            weeklyHistory = updatedHistory
                        )
                    }
                    syncAmbience()
                    resetNotificationCache()
                    BreathingForegroundService.stopService(appContext)
                    audioEngine.playCompleteCue(
                        state.voiceEnabled,
                        effectiveVoiceVolume(state.voiceVolume)
                    )
                    abandonAudioFocus()
                    break
                } else {
                    val progressedCard = card.copy(elapsedMs = nextElapsedMs)
                    val snap = BreathMath.computeSnapshot(progressedCard)
                    val phaseChanged = card.lastPhase != snap.phase
                    val finalCard = if (phaseChanged) {
                        audioEngine.playPhaseCue(
                            snap.phase,
                            state.voiceEnabled,
                            effectiveVoiceVolume(state.voiceVolume)
                        )
                        progressedCard.copy(lastPhase = snap.phase)
                    } else {
                        progressedCard
                    }
                    _uiState.update { s ->
                        if (s.activeRunningId != runningId) s
                        else s.copy(cards = s.cards.toMutableMap().apply { put(runningId, finalCard) })
                    }
                    updateForegroundNotification(
                        exId = runningId,
                        card = finalCard,
                        isPaused = false,
                        force = phaseChanged
                    )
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
        val totalMs = card.minutes * 60_000L
        val remainingSec = max(0L, ((totalMs - card.elapsedMs) + 999L) / 1000L)
        val snap = BreathMath.computeSnapshot(card)

        val shouldUpdate = force ||
            lastNotifiedPaused != isPaused ||
            lastNotifiedPhase != snap.phase ||
            lastNotifiedRemainingSec != remainingSec

        if (!shouldUpdate) return

        lastNotifiedPaused = isPaused
        lastNotifiedPhase = snap.phase
        lastNotifiedRemainingSec = remainingSec

        val exerciseName = BreathingCatalog.EXERCISES.firstOrNull { it.id == exId }?.name ?: "Breathing Session"
        val remainingClock = BreathMath.formatClock(remainingSec.toFloat())
        val statusText = if (isPaused) {
            "Paused • $remainingClock left"
        } else {
            "${snap.phase.label} • $remainingClock left"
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
        lastNotifiedPaused = null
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
            val fallbackSeed = when {
                daysAgo == 0 -> 0
                daysAgo % 3 == 0 -> 15
                daysAgo % 2 == 0 -> 10
                else -> 5
            }
            val mins = if (savedMap != null && savedMap.has(key)) {
                savedMap.optInt(key, fallbackSeed).coerceAtLeast(0)
            } else {
                fallbackSeed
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
        private const val PREFS_NAME = "samyuktha_breathing_history_v2"
        private const val KEY_HISTORY_JSON = "weekly_minutes_map"

        @Volatile
        private var instance: BreathingSessionManager? = null

        fun getInstance(context: Context): BreathingSessionManager {
            return instance ?: synchronized(this) {
                instance ?: BreathingSessionManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
