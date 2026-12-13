package com.samyukthayoga.studio.ui.screens.mindfulness

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.SystemClock
import com.samyukthayoga.studio.ui.screens.breathing.BreathingAudioEngine
import com.samyukthayoga.studio.ui.screens.breathing.BreathingCatalog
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
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.max

class MindfulnessSessionManager private constructor(
    private val appContext: Context
) {
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val audioEngine = BreathingAudioEngine(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _uiState = MutableStateFlow(
        loadHistorySnapshot().let { history ->
            MindfulnessUiState(
                totalSessions = history.totalSessions,
                totalMinutes = history.totalMinutes,
                recentLogs = history.recentLogs
            )
        }
    )
    val uiState: StateFlow<MindfulnessUiState> = _uiState.asStateFlow()

    private val _activeDisplayElapsedMs = MutableStateFlow(0L)
    val activeDisplayElapsedMs: StateFlow<Long> = _activeDisplayElapsedMs.asStateFlow()

    @Volatile
    private var currentLiveElapsedMs: Long = 0L
    @Volatile
    private var activeTotalMs: Long = 0L

    fun liveElapsedMs(): Long = currentLiveElapsedMs
    private var lastUiRemainingSec: Long = -1L
    private var lastStageEmitted: Int = -1
    private var lastMidStageCueEmitted: Int = -1
    private var tickerJob: Job? = null
    private var pausedByTransientFocus = false
    private var pausedPracticeId: String? = null
    private var isDucked = false

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                pausedByTransientFocus = false
                if (_uiState.value.activeRunningId != null) {
                    pauseRunning()
                } else if (_uiState.value.ambiencePreviewing) {
                    _uiState.update { it.copy(ambiencePreviewing = false) }
                    syncAmbience()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (_uiState.value.activeRunningId != null) {
                    pausedByTransientFocus = true
                    pauseRunning()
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
                val resumeId = pausedPracticeId
                if (shouldResume && _uiState.value.activeRunningId == null && resumeId != null) {
                    startOrResume(resumeId)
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

    fun togglePlay(practiceId: String) {
        val current = _uiState.value
        if (current.activeRunningId == practiceId) {
            pauseRunning()
            return
        }
        startOrResume(practiceId)
    }

    private fun startOrResume(practiceId: String) {
        val current = _uiState.value
        val spec = MindfulnessCatalog.PRACTICES.firstOrNull { it.id == practiceId } ?: return
        val card = current.cards[practiceId] ?: return

        if (current.activeRunningId != null) {
            audioEngine.stopVoiceCues()
        }

        val resetCard = if (card.isCompleted) {
            card.copy(
                elapsedMs = 0L,
                isCompleted = false,
                lastStageIndex = -1,
                lastMidStageCueIndex = -1
            )
        } else {
            card
        }

        requestAudioFocusIfNeeded()
        isDucked = false
        pausedByTransientFocus = false
        pausedPracticeId = practiceId

        val initialSnapshot = MindfulnessMath.resolveStageAtElapsed(
            spec = spec,
            totalMinutes = resetCard.selectedMinutes,
            elapsedMs = resetCard.elapsedMs
        )
        val isFreshStart = resetCard.elapsedMs == 0L
        val spokenScript = if (isFreshStart) {
            MindfulnessMath.buildOpeningGuidanceScript(spec, initialSnapshot.stage)
        } else {
            MindfulnessMath.buildResumeGuidanceScript(initialSnapshot.stage)
        }
        val activePromptSummary = if (isFreshStart) {
            initialSnapshot.stage.spokenCue
        } else {
            "Continuing ${initialSnapshot.stage.title} · ${initialSnapshot.stage.spokenCue}"
        }

        audioEngine.playMindfulnessVoiceGuidance(
            text = spokenScript,
            chimeFreqHz = initialSnapshot.stage.chimeFreqHz,
            voiceEnabled = current.voiceEnabled,
            volume = effectiveVoiceVolume(current.voiceVolume),
            trackId = current.voiceTrackId,
            playChime = true,
            speechRateOverride = 0.86f
        )

        val updatedCard = resetCard.copy(lastStageIndex = initialSnapshot.stageIndex)
        currentLiveElapsedMs = updatedCard.elapsedMs
        _activeDisplayElapsedMs.value = updatedCard.elapsedMs
        activeTotalMs = updatedCard.selectedMinutes * 60_000L
        lastUiRemainingSec = -1L
        lastStageEmitted = initialSnapshot.stageIndex
        lastMidStageCueEmitted = updatedCard.lastMidStageCueIndex

        _uiState.update { s ->
            s.copy(
                activeRunningId = practiceId,
                ambiencePreviewing = false,
                activeVoiceCueText = if (current.voiceEnabled) activePromptSummary else null,
                cards = s.cards.toMutableMap().apply { put(practiceId, updatedCard) }
            )
        }
        syncAmbience()
        startTicker()
    }

    private fun pauseRunning() {
        val runningId = _uiState.value.activeRunningId
        val flushed = currentLiveElapsedMs
        _activeDisplayElapsedMs.value = flushed
        tickerJob?.cancel()
        tickerJob = null
        audioEngine.stopVoiceCues()
        _uiState.update { s ->
            val updatedCards = if (runningId != null) {
                val existing = s.cards[runningId]
                if (existing != null) {
                    s.cards.toMutableMap().apply {
                        put(
                            runningId,
                            existing.copy(
                                elapsedMs = max(existing.elapsedMs, flushed),
                                lastMidStageCueIndex = lastMidStageCueEmitted
                            )
                        )
                    }
                } else {
                    s.cards
                }
            } else {
                s.cards
            }
            s.copy(
                activeRunningId = null,
                activeVoiceCueText = null,
                cards = updatedCards
            )
        }
        syncAmbience()
        if (!pausedByTransientFocus) {
            pausedPracticeId = null
            abandonAudioFocus()
        }
    }

    fun resetPractice(practiceId: String) {
        val current = _uiState.value
        val card = current.cards[practiceId] ?: return
        val wasRunning = current.activeRunningId == practiceId
        if (wasRunning) {
            tickerJob?.cancel()
            tickerJob = null
            currentLiveElapsedMs = 0L
            _activeDisplayElapsedMs.value = 0L
            lastUiRemainingSec = -1L
            lastStageEmitted = -1
            lastMidStageCueEmitted = -1
            audioEngine.stopVoiceCues()
            pausedPracticeId = null
            pausedByTransientFocus = false
            abandonAudioFocus()
        }
        _uiState.update { s ->
            s.copy(
                activeRunningId = if (wasRunning) null else s.activeRunningId,
                activeVoiceCueText = if (wasRunning) null else s.activeVoiceCueText,
                cards = s.cards.toMutableMap().apply {
                    put(
                        practiceId,
                        card.copy(
                            elapsedMs = 0L,
                            isCompleted = false,
                            lastStageIndex = -1,
                            lastMidStageCueIndex = -1
                        )
                    )
                }
            )
        }
        if (wasRunning) syncAmbience()
    }

    fun setDurationMinutes(practiceId: String, minutes: Int) {
        val clamped = minutes.coerceIn(1, 60)
        val current = _uiState.value
        val card = current.cards[practiceId] ?: return
        val wasRunning = current.activeRunningId == practiceId
        if (wasRunning) {
            tickerJob?.cancel()
            tickerJob = null
            currentLiveElapsedMs = 0L
            _activeDisplayElapsedMs.value = 0L
            lastUiRemainingSec = -1L
            lastStageEmitted = -1
            lastMidStageCueEmitted = -1
            audioEngine.stopVoiceCues()
            pausedPracticeId = null
            abandonAudioFocus()
        }
        _uiState.update { s ->
            s.copy(
                activeRunningId = if (wasRunning) null else s.activeRunningId,
                activeVoiceCueText = if (wasRunning) null else s.activeVoiceCueText,
                cards = s.cards.toMutableMap().apply {
                    put(
                        practiceId,
                        card.copy(
                            selectedMinutes = clamped,
                            elapsedMs = 0L,
                            isCompleted = false,
                            lastStageIndex = -1,
                            lastMidStageCueIndex = -1
                        )
                    )
                }
            )
        }
        if (wasRunning) syncAmbience()
    }

    fun toggleFullscreen(practiceId: String?) {
        _uiState.update { s ->
            s.copy(fullscreenId = if (practiceId != null && s.fullscreenId == practiceId) null else practiceId)
        }
    }

    fun toggleFocusMode() {
        _uiState.update { it.copy(focusMode = !it.focusMode) }
    }

    fun toggleVoice() {
        var speakNowCue: String? = null
        var chimeFreq = 360f
        _uiState.update { s ->
            val next = !s.voiceEnabled
            if (!next) {
                audioEngine.stopVoiceCues()
                s.copy(voiceEnabled = false, activeVoiceCueText = null)
            } else {
                val runningId = s.activeRunningId
                val spec = runningId?.let { id -> MindfulnessCatalog.PRACTICES.firstOrNull { it.id == id } }
                val card = runningId?.let { s.cards[it] }
                if (spec != null && card != null) {
                    val snap = MindfulnessMath.resolveStageAtElapsed(spec, card.selectedMinutes, currentLiveElapsedMs)
                    speakNowCue = snap.stage.spokenCue
                    chimeFreq = snap.stage.chimeFreqHz
                }
                s.copy(voiceEnabled = true, activeVoiceCueText = speakNowCue)
            }
        }
        val cue = speakNowCue
        if (cue != null) {
            val state = _uiState.value
            audioEngine.playMindfulnessVoiceGuidance(
                text = cue,
                chimeFreqHz = chimeFreq,
                voiceEnabled = true,
                volume = effectiveVoiceVolume(state.voiceVolume),
                trackId = state.voiceTrackId,
                playChime = false,
                speechRateOverride = 0.86f
            )
        }
    }

    fun setVoiceVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        audioEngine.setVoiceVolume(effectiveVoiceVolume(clamped))
        _uiState.update { it.copy(voiceVolume = clamped) }
    }

    fun selectVoiceTrack(trackId: String) {
        val resolvedId = BreathingCatalog.VOICE_GUIDANCE_TRACKS.firstOrNull { it.id == trackId }?.id
            ?: BreathingCatalog.VOICE_GUIDANCE_TRACKS.first().id
        requestAudioFocusIfNeeded()
        _uiState.update { it.copy(voiceTrackId = resolvedId, voiceEnabled = true) }
        val state = _uiState.value
        val runningId = state.activeRunningId
        if (runningId == null) {
            audioEngine.playMindfulnessVoiceGuidance(
                text = "Relax your shoulders and breathe naturally.",
                chimeFreqHz = 360f,
                voiceEnabled = true,
                volume = effectiveVoiceVolume(state.voiceVolume),
                trackId = resolvedId,
                playChime = true,
                speechRateOverride = 0.86f
            )
        } else {
            val spec = MindfulnessCatalog.PRACTICES.firstOrNull { it.id == runningId }
            val card = state.cards[runningId]
            if (spec != null && card != null) {
                val snap = MindfulnessMath.resolveStageAtElapsed(spec, card.selectedMinutes, currentLiveElapsedMs)
                _uiState.update { it.copy(activeVoiceCueText = snap.stage.spokenCue) }
                audioEngine.playMindfulnessVoiceGuidance(
                    text = snap.stage.spokenCue,
                    chimeFreqHz = snap.stage.chimeFreqHz,
                    voiceEnabled = true,
                    volume = effectiveVoiceVolume(state.voiceVolume),
                    trackId = resolvedId,
                    playChime = false,
                    speechRateOverride = 0.86f
                )
            }
        }
    }

    fun toggleAmbience() {
        _uiState.update { s ->
            val next = !s.ambienceEnabled
            s.copy(
                ambienceEnabled = next,
                ambiencePreviewing = if (!next) false else s.ambiencePreviewing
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

    fun pausePreviewOnly() {
        if (_uiState.value.activeRunningId == null && _uiState.value.ambiencePreviewing) {
            _uiState.update { it.copy(ambiencePreviewing = false) }
            syncAmbience()
            abandonAudioFocus()
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            var lastRealtime = SystemClock.elapsedRealtime()
            while (isActive) {
                delay(50L)
                val now = SystemClock.elapsedRealtime()
                val delta = (now - lastRealtime).coerceIn(0L, 2000L)
                lastRealtime = now

                val state = _uiState.value
                val runningId = state.activeRunningId ?: break
                val spec = MindfulnessCatalog.PRACTICES.firstOrNull { it.id == runningId } ?: break
                val card = state.cards[runningId] ?: break
                val totalMs = card.selectedMinutes * 60_000L
                val nextElapsedMs = currentLiveElapsedMs + delta
                currentLiveElapsedMs = nextElapsedMs

                if (nextElapsedMs >= totalMs) {
                    currentLiveElapsedMs = totalMs
                    val completedCard = card.copy(
                        elapsedMs = totalMs,
                        isCompleted = true,
                        lastMidStageCueIndex = lastMidStageCueEmitted
                    )
                    val summary = withContext(Dispatchers.IO) {
                        persistCompletedPractice(spec = spec, minutes = card.selectedMinutes)
                    }
                    _activeDisplayElapsedMs.value = totalMs
                    pausedPracticeId = null
                    pausedByTransientFocus = false
                    _uiState.update { s ->
                        s.copy(
                            activeRunningId = null,
                            ambiencePreviewing = false,
                            activeVoiceCueText = null,
                            cards = s.cards.toMutableMap().apply { put(runningId, completedCard) },
                            totalSessions = summary.totalSessions,
                            totalMinutes = summary.totalMinutes,
                            recentLogs = summary.recentLogs
                        )
                    }
                    syncAmbience()
                    audioEngine.playCompleteCue(
                        voiceEnabled = state.voiceEnabled,
                        volume = effectiveVoiceVolume(state.voiceVolume),
                        trackId = state.voiceTrackId,
                        customText = "Your ${spec.name} session is complete. Take a slow breath and carry this stillness with you."
                    )
                    abandonAudioFocus()
                    break
                } else {
                    val snapshot = MindfulnessMath.resolveStageAtElapsed(
                        spec = spec,
                        totalMinutes = card.selectedMinutes,
                        elapsedMs = nextElapsedMs
                    )
                    val stageChanged = snapshot.stageIndex != lastStageEmitted
                    val shouldEmitMidStageCue = !stageChanged &&
                        snapshot.stageIndex != lastMidStageCueEmitted &&
                        snapshot.stageProgress >= 0.52f &&
                        snapshot.stageRemainingSec >= 18f

                    var updatedVoicePrompt: String? = null
                    if (stageChanged) {
                        lastStageEmitted = snapshot.stageIndex
                        updatedVoicePrompt = snapshot.stage.spokenCue
                        audioEngine.playMindfulnessVoiceGuidance(
                            text = MindfulnessMath.buildStageGuidanceScript(snapshot.stage),
                            chimeFreqHz = snapshot.stage.chimeFreqHz,
                            voiceEnabled = state.voiceEnabled,
                            volume = effectiveVoiceVolume(state.voiceVolume),
                            trackId = state.voiceTrackId,
                            playChime = true,
                            speechRateOverride = 0.86f
                        )
                    } else if (shouldEmitMidStageCue) {
                        lastMidStageCueEmitted = snapshot.stageIndex
                        updatedVoicePrompt = snapshot.stage.midwaySpokenCue
                        audioEngine.playMindfulnessVoiceGuidance(
                            text = snapshot.stage.midwaySpokenCue,
                            chimeFreqHz = snapshot.stage.chimeFreqHz,
                            voiceEnabled = state.voiceEnabled,
                            volume = effectiveVoiceVolume(state.voiceVolume),
                            trackId = state.voiceTrackId,
                            playChime = false,
                            speechRateOverride = 0.86f
                        )
                    }

                    val remainingSec = max(0L, ceil((totalMs - nextElapsedMs) / 1000.0).toLong())
                    val timeTickChanged = remainingSec != lastUiRemainingSec
                    if (timeTickChanged) {
                        lastUiRemainingSec = remainingSec
                        _activeDisplayElapsedMs.value = nextElapsedMs
                    }
                    if (stageChanged || shouldEmitMidStageCue) {
                        _uiState.update { s ->
                            if (s.activeRunningId != runningId) s
                            else s.copy(
                                activeVoiceCueText = if (s.voiceEnabled && updatedVoicePrompt != null) {
                                    updatedVoicePrompt
                                } else if (!s.voiceEnabled) {
                                    null
                                } else {
                                    s.activeVoiceCueText
                                },
                                cards = s.cards.toMutableMap().apply {
                                    put(
                                        runningId,
                                        card.copy(
                                            elapsedMs = nextElapsedMs,
                                            lastStageIndex = snapshot.stageIndex,
                                            lastMidStageCueIndex = lastMidStageCueEmitted
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }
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

    private fun applyEffectiveVolumes() {
        val s = _uiState.value
        audioEngine.setVoiceVolume(effectiveVoiceVolume(s.voiceVolume))
        audioEngine.setAmbienceVolume(effectiveAmbienceVolume(s.ambienceVolume))
    }

    private fun effectiveVoiceVolume(base: Float): Float =
        if (isDucked) (base * 0.35f).coerceIn(0f, 1f) else base

    private fun effectiveAmbienceVolume(base: Float): Float =
        if (isDucked) (base * 0.25f).coerceIn(0f, 1f) else base

    private fun requestAudioFocusIfNeeded() {
        runCatching { audioManager?.requestAudioFocus(audioFocusRequest) }
    }

    private fun abandonAudioFocus() {
        runCatching { audioManager?.abandonAudioFocusRequest(audioFocusRequest) }
    }

    private data class HistorySnapshot(
        val totalSessions: Int,
        val totalMinutes: Int,
        val recentLogs: List<MindfulnessSessionLogEntry>
    )

    private fun loadHistorySnapshot(): HistorySnapshot {
        val raw = prefs.getString(KEY_LOGS_JSON, null) ?: return HistorySnapshot(0, 0, emptyList())
        val parsed = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val practiceId = obj.optString("practiceId", "")
                    val practiceName = obj.optString("practiceName", "")
                    val mins = obj.optInt("minutes", 0).coerceAtLeast(1)
                    val dateKey = obj.optString("dateKey", "")
                    val id = obj.optString("id", UUID.randomUUID().toString())
                    if (practiceName.isNotBlank()) {
                        add(
                            MindfulnessSessionLogEntry(
                                id = id,
                                practiceId = practiceId,
                                practiceName = practiceName,
                                minutes = mins,
                                dateKey = dateKey
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())

        return HistorySnapshot(
            totalSessions = parsed.size,
            totalMinutes = parsed.sumOf { it.minutes },
            recentLogs = parsed.takeLast(12).reversed()
        )
    }

    private fun persistCompletedPractice(
        spec: MindfulnessPracticeSpec,
        minutes: Int,
        date: LocalDate = LocalDate.now()
    ): HistorySnapshot {
        val existingRaw = prefs.getString(KEY_LOGS_JSON, null)
        val arr = runCatching {
            if (!existingRaw.isNullOrBlank()) JSONArray(existingRaw) else JSONArray()
        }.getOrDefault(JSONArray())

        val newEntry = JSONObject().apply {
            put("id", UUID.randomUUID().toString())
            put("practiceId", spec.id)
            put("practiceName", spec.name)
            put("minutes", max(1, minutes))
            put("dateKey", date.toString())
        }
        arr.put(newEntry)

        // Keep up to 200 latest records
        val trimmed = JSONArray()
        val startIdx = max(0, arr.length() - 200)
        for (i in startIdx until arr.length()) {
            trimmed.put(arr.get(i))
        }
        prefs.edit().putString(KEY_LOGS_JSON, trimmed.toString()).apply()
        return loadHistorySnapshot()
    }

    internal fun recordCompletionForTest(
        spec: MindfulnessPracticeSpec,
        minutes: Int,
        date: LocalDate = LocalDate.now()
    ) {
        val summary = persistCompletedPractice(spec, minutes, date)
        _uiState.update {
            it.copy(
                totalSessions = summary.totalSessions,
                totalMinutes = summary.totalMinutes,
                recentLogs = summary.recentLogs
            )
        }
    }

    internal fun clearHistoryForTest() {
        prefs.edit().remove(KEY_LOGS_JSON).apply()
        _uiState.update {
            it.copy(
                totalSessions = 0,
                totalMinutes = 0,
                recentLogs = emptyList()
            )
        }
    }

    companion object {
        private const val PREFS_NAME = "samyuktha_mindfulness_history_v1"
        private const val KEY_LOGS_JSON = "mindfulness_logs_v1"

        @Volatile
        private var instance: MindfulnessSessionManager? = null

        fun getInstance(context: Context): MindfulnessSessionManager {
            return instance ?: synchronized(this) {
                instance ?: MindfulnessSessionManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
