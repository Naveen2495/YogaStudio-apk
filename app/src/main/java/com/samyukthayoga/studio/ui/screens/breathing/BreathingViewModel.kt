package com.samyukthayoga.studio.ui.screens.breathing

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.flow.StateFlow

@Immutable
data class BreathingStudioUiState(
    val selectedPresetId: String = BreathingCatalog.PRESET_EXERCISES.first().id,
    val activeRunningId: String? = null,
    val fullscreenId: String? = null,
    val focusMode: Boolean = false,
    val voiceEnabled: Boolean = true,
    val voiceVolume: Float = 0.85f,
    val voiceTrackId: String = BreathingCatalog.VOICE_GUIDANCE_TRACKS.first().id,
    val voicePreviewing: Boolean = false,
    val ambienceEnabled: Boolean = true,
    val ambienceVolume: Float = 0.55f,
    val ambienceTrackId: String = BreathingCatalog.AMBIENCE_TRACKS.first().id,
    val ambiencePreviewing: Boolean = false,
    val comboSteps: List<ComboBreathingStep> = listOf(
        ComboBreathingStep(exerciseId = "double-breath", minutes = 2),
        ComboBreathingStep(exerciseId = "coherent-5-5", minutes = 3),
        ComboBreathingStep(exerciseId = "relax-4-7-8", minutes = 2)
    ),
    val cards: Map<String, CardSessionState> = BreathingCatalog.EXERCISES.associate {
        it.id to CardSessionState(minutes = it.defaultMinutes, cadence = it.defaultCadence)
    },
    val weeklyHistory: List<DailyBreathingStat> = emptyList(),
    val practiceHistoryMap: Map<String, BreathingDayPracticeRecord> = emptyMap(),
    val totalCompletedSessions: Int = 0,
    val totalCompletedMinutes: Int = 0,
    val currentPracticeStreak: Int = 0,
    val longestPracticeStreak: Int = 0
) {
    val totalComboMinutes: Int get() = comboSteps.sumOf { it.minutes }
}

class BreathingViewModel(
    appContext: Context
) : ViewModel() {

    private val sessionManager = BreathingSessionManager.getInstance(appContext)
    val uiState: StateFlow<BreathingStudioUiState> = sessionManager.uiState
    val activeElapsedMs: StateFlow<Long> = sessionManager.activeElapsedMs
    val activeDisplayElapsedMs: StateFlow<Long> = sessionManager.activeDisplayElapsedMs

    fun liveElapsedMs(): Long = sessionManager.liveElapsedMs()

    fun selectPresetExercise(presetId: String) = sessionManager.selectPresetExercise(presetId)

    fun togglePlay(exId: String) = sessionManager.togglePlay(exId)

    fun resetCard(exId: String) = sessionManager.resetCard(exId)

    fun setCardMinutes(exId: String, minutes: Int) = sessionManager.setCardMinutes(exId, minutes)

    fun updateCustomCadence(exId: String, field: CadenceField, seconds: Int) =
        sessionManager.updateCustomCadence(exId, field, seconds)

    fun updateProgressiveLoad(exId: String, progressive: ProgressiveLoadConfig) =
        sessionManager.updateProgressiveLoad(exId, progressive)

    fun toggleFullscreen(exId: String?) = sessionManager.toggleFullscreen(exId)

    fun toggleFocusMode() = sessionManager.toggleFocusMode()

    fun toggleVoice() = sessionManager.toggleVoice()

    fun setVoiceVolume(volume: Float) = sessionManager.setVoiceVolume(volume)

    fun selectVoiceTrack(trackId: String) = sessionManager.selectVoiceTrack(trackId)

    fun toggleAmbience() = sessionManager.toggleAmbience()

    fun setAmbienceVolume(volume: Float) = sessionManager.setAmbienceVolume(volume)

    fun selectAmbienceTrack(trackId: String) = sessionManager.selectAmbienceTrack(trackId)

    fun addComboStep(exerciseId: String, minutes: Int = 2) = sessionManager.addComboStep(exerciseId, minutes)

    fun removeComboStep(stepId: String) = sessionManager.removeComboStep(stepId)

    fun updateComboStepMinutes(stepId: String, minutes: Int) = sessionManager.updateComboStepMinutes(stepId, minutes)

    fun updateComboStepExercise(stepId: String, newExerciseId: String) = sessionManager.updateComboStepExercise(stepId, newExerciseId)

    fun moveComboStep(fromIndex: Int, toIndex: Int) = sessionManager.moveComboStep(fromIndex, toIndex)

    fun skipToNextComboStep() = sessionManager.skipToNextComboStep()

    fun pauseAmbiencePreviewOnly() = sessionManager.pauseAmbiencePreviewOnly()

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BreathingViewModel(context.applicationContext) as T
        }
    }
}
