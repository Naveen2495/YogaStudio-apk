package com.samyukthayoga.studio.ui.screens.breathing

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BreathingForegroundServiceTest {

    private val context: Application
        get() = ApplicationProvider.getApplicationContext()

    @After
    fun tearDown() {
        BreathingSessionManager.getInstance(context).stopFromNotification()
    }

    @Test
    fun startingSession_startsForegroundService_andPersistsOnBackgroundPreviewPause() {
        val viewModel = BreathingViewModel(context)
        val exerciseId = BreathingCatalog.EXERCISES.first().id

        viewModel.togglePlay(exerciseId)
        assertThat(viewModel.uiState.value.activeRunningId).isEqualTo(exerciseId)

        val startedIntent = shadowOf(context).nextStartedService
        assertThat(startedIntent).isNotNull()
        assertThat(startedIntent.component?.className)
            .isEqualTo(BreathingForegroundService::class.java.name)
        assertThat(startedIntent.action)
            .isEqualTo(BreathingForegroundService.ACTION_START_OR_UPDATE)
        assertThat(startedIntent.getBooleanExtra(BreathingForegroundService.EXTRA_IS_PAUSED, true))
            .isFalse()

        // Simulates ON_STOP / screen-off / navigation away: active session must persist
        viewModel.pauseAmbiencePreviewOnly()
        assertThat(viewModel.uiState.value.activeRunningId).isEqualTo(exerciseId)
    }

    @Test
    fun foregroundService_handlesStartPauseResumeAndStopNotificationActions() {
        val viewModel = BreathingViewModel(context)
        val exerciseId = BreathingCatalog.EXERCISES.first().id
        viewModel.togglePlay(exerciseId)

        val serviceController = Robolectric.buildService(
            BreathingForegroundService::class.java,
            Intent(context, BreathingForegroundService::class.java).apply {
                setAction(BreathingForegroundService.ACTION_START_OR_UPDATE)
                putExtra(BreathingForegroundService.EXTRA_EXERCISE_NAME, "5-5 Breathing")
                putExtra(BreathingForegroundService.EXTRA_STATUS_TEXT, "Inhale • 05:00 left")
                putExtra(BreathingForegroundService.EXTRA_IS_PAUSED, false)
            }
        )
        val service = serviceController.create().startCommand(0, 1).get()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = notificationManager.getNotificationChannel(BreathingForegroundService.CHANNEL_ID)
        assertThat(channel).isNotNull()
        assertThat(shadowOf(service).isForegroundStopped).isFalse()

        // Pause via notification action
        service.onStartCommand(
            Intent(context, BreathingForegroundService::class.java).apply {
                setAction(BreathingForegroundService.ACTION_PAUSE)
            },
            0,
            2
        )
        assertThat(viewModel.uiState.value.activeRunningId).isNull()

        // Resume via notification action
        service.onStartCommand(
            Intent(context, BreathingForegroundService::class.java).apply {
                setAction(BreathingForegroundService.ACTION_RESUME)
            },
            0,
            3
        )
        assertThat(viewModel.uiState.value.activeRunningId).isEqualTo(exerciseId)

        // Stop via notification action
        service.onStartCommand(
            Intent(context, BreathingForegroundService::class.java).apply {
                setAction(BreathingForegroundService.ACTION_STOP)
            },
            0,
            4
        )
        assertThat(viewModel.uiState.value.activeRunningId).isNull()
        assertThat(shadowOf(service).isForegroundStopped).isTrue()
        assertThat(shadowOf(service).isStoppedBySelf).isTrue()
    }

    @Test
    fun selectPresetExercise_switchesCombinedPresetsAndFollowsFullscreen() {
        val viewModel = BreathingViewModel(context)
        val presets = BreathingCatalog.PRESET_EXERCISES
        assertThat(presets).hasSize(5)
        assertThat(presets.map { it.id }).containsAtLeast("triple-breath", "double-breath")
        assertThat(viewModel.uiState.value.selectedPresetId).isEqualTo(presets[0].id)

        // Open fullscreen on preset 1 and switch to preset 2
        viewModel.toggleFullscreen(presets[0].id)
        viewModel.togglePlay(presets[0].id)
        assertThat(viewModel.uiState.value.activeRunningId).isEqualTo(presets[0].id)

        viewModel.selectPresetExercise(presets[1].id)
        assertThat(viewModel.uiState.value.selectedPresetId).isEqualTo(presets[1].id)
        assertThat(viewModel.uiState.value.fullscreenId).isEqualTo(presets[1].id)
        assertThat(viewModel.uiState.value.activeRunningId).isNull()

        // Switch to preset 3, Triple Breathing (preset 4), and Double Breathing (preset 5)
        viewModel.selectPresetExercise(presets[2].id)
        assertThat(viewModel.uiState.value.selectedPresetId).isEqualTo(presets[2].id)
        viewModel.selectPresetExercise(presets[3].id)
        assertThat(viewModel.uiState.value.selectedPresetId).isEqualTo(presets[3].id)
        viewModel.selectPresetExercise(presets[4].id)
        assertThat(viewModel.uiState.value.selectedPresetId).isEqualTo(presets[4].id)

        assertThat(presets[0].theme.surfaceTop).isNotEqualTo(presets[1].theme.surfaceTop)
        assertThat(presets[1].theme.surfaceTop).isNotEqualTo(presets[2].theme.surfaceTop)
        assertThat(presets[2].theme.surfaceTop).isNotEqualTo(presets[3].theme.surfaceTop)
        assertThat(presets[3].theme.surfaceTop).isNotEqualTo(presets[4].theme.surfaceTop)
    }

    @Test
    fun comboBreathing_runsSequentially_andUpdatesForegroundServiceWithActiveStep() {
        val viewModel = BreathingViewModel(context)
        val comboId = "combo-breathing"

        viewModel.togglePlay(comboId)
        assertThat(viewModel.uiState.value.activeRunningId).isEqualTo(comboId)

        val startedIntent = shadowOf(context).nextStartedService
        assertThat(startedIntent).isNotNull()
        assertThat(startedIntent.component?.className)
            .isEqualTo(BreathingForegroundService::class.java.name)
        val exName = startedIntent.getStringExtra(BreathingForegroundService.EXTRA_EXERCISE_NAME)
        assertThat(exName).contains("Combo (1/3)")
        assertThat(exName).contains("Double Breathing")

        // Skip to next step
        viewModel.skipToNextComboStep()
        assertThat(viewModel.uiState.value.activeRunningId).isEqualTo(comboId)

        val skippedIntent = shadowOf(context).nextStartedService
        assertThat(skippedIntent).isNotNull()
        val skippedName = skippedIntent.getStringExtra(BreathingForegroundService.EXTRA_EXERCISE_NAME)
        assertThat(skippedName).contains("Combo (2/3)")
        assertThat(skippedName).contains("5-5 Breathing")

        // Adding a step updates total combo minutes
        val prevMinutes = viewModel.uiState.value.totalComboMinutes
        viewModel.addComboStep("triple-breath", 4)
        assertThat(viewModel.uiState.value.comboSteps).hasSize(4)
        assertThat(viewModel.uiState.value.totalComboMinutes).isEqualTo(prevMinutes + 4)
    }

    @Test
    fun audioCatalogs_separatedAmbienceAndVoiceGuidanceTracks_andWeeklyAnalyticsUsesRealDataOnly() {
        val removedSoundscapeVoiceIds = listOf(
            "guided-breath-original",
            "guided-breath-deep",
            "guided-breath-ethereal",
            "guided-breath-oceanic"
        )
        val expectedVoiceIds = listOf(
            "calm-female-crystal",
            "serene-female-bell",
            "grounded-male-bowl",
            "gentle-male-chime",
            "spoken-cues-only"
        )
        val ambienceTrackIds = BreathingCatalog.AMBIENCE_TRACKS.map { it.id }
        assertThat(ambienceTrackIds).hasSize(12)
        assertThat(ambienceTrackIds).containsNoneIn(removedSoundscapeVoiceIds)

        val voiceTrackIds = BreathingCatalog.VOICE_GUIDANCE_TRACKS.map { it.id }
        assertThat(voiceTrackIds).containsExactlyElementsIn(expectedVoiceIds).inOrder()
        assertThat(voiceTrackIds).containsNoneIn(removedSoundscapeVoiceIds)
        assertThat(BreathingAudioEngine.BUNDLED_VOICE_GUIDANCE_RES).isEmpty()

        val viewModel = BreathingViewModel(context)
        val history = viewModel.uiState.value.weeklyHistory
        assertThat(history).hasSize(7)
        assertThat(history.sumOf { it.minutes }).isEqualTo(0)
    }
}
