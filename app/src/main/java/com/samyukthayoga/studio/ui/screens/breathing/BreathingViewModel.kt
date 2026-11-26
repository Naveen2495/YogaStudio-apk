package com.samyukthayoga.studio.ui.screens.breathing

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.flow.StateFlow

data class BreathingStudioUiState(
    val activeRunningId: String? = null,
    val fullscreenId: String? = null,
    val focusMode: Boolean = false,
    val voiceEnabled: Boolean = true,
    val voiceVolume: Float = 0.85f,
    val ambienceEnabled: Boolean = true,
    val ambienceVolume: Float = 0.55f,
    val ambienceTrackId: String = BreathingCatalog.AMBIENCE_TRACKS.first().id,
    val ambiencePreviewing: Boolean = false,
    val cards: Map<String, CardSessionState> = BreathingCatalog.EXERCISES.associate {
        it.id to CardSessionState(minutes = it.defaultMinutes, cadence = it.defaultCadence)
    },
    val weeklyHistory: List<DailyBreathingStat> = emptyList()
)

class BreathingViewModel(
    appContext: Context
) : ViewModel() {

    private val sessionManager = BreathingSessionManager.getInstance(appContext)
    val uiState: StateFlow<BreathingStudioUiState> = sessionManager.uiState

    fun togglePlay(exId: String) = sessionManager.togglePlay(exId)

    fun resetCard(exId: String) = sessionManager.resetCard(exId)

    fun setCardMinutes(exId: String, minutes: Int) = sessionManager.setCardMinutes(exId, minutes)

    fun updateCustomCadence(exId: String, field: CadenceField, seconds: Int) =
        sessionManager.updateCustomCadence(exId, field, seconds)

    fun toggleFullscreen(exId: String?) = sessionManager.toggleFullscreen(exId)

    fun toggleFocusMode() = sessionManager.toggleFocusMode()

    fun toggleVoice() = sessionManager.toggleVoice()

    fun setVoiceVolume(volume: Float) = sessionManager.setVoiceVolume(volume)

    fun toggleAmbience() = sessionManager.toggleAmbience()

    fun setAmbienceVolume(volume: Float) = sessionManager.setAmbienceVolume(volume)

    fun selectAmbienceTrack(trackId: String) = sessionManager.selectAmbienceTrack(trackId)

    fun pauseAmbiencePreviewOnly() = sessionManager.pauseAmbiencePreviewOnly()

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BreathingViewModel(context.applicationContext) as T
        }
    }
}
