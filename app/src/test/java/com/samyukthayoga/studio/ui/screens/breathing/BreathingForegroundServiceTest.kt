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
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BreathingForegroundServiceTest {

    private val context: Application
        get() = ApplicationProvider.getApplicationContext()

    @After
    fun tearDown() {
        val manager = BreathingSessionManager.getInstance(context)
        manager.stopFromNotification()
        manager.clearPracticeHistoryForTest()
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
    fun selectPresetExercise_switchesCombinedPresetsAndKeepsTripleDoubleSeparate() {
        val viewModel = BreathingViewModel(context)
        val presets = BreathingCatalog.PRESET_EXERCISES
        assertThat(presets).hasSize(7)
        assertThat(presets.map { it.id }).containsExactly(
            "coherent-5-5",
            "relax-4-7-8",
            "box-4-4-4-4",
            "harmony-7-7",
            "clear-mind-3-9",
            "calming-6-9",
            "anti-stress-9-2"
        ).inOrder()
        assertThat(presets.map { it.id }).containsNoneOf("triple-breath", "double-breath")
        assertThat(viewModel.uiState.value.selectedPresetId).isEqualTo(presets[0].id)

        // Open fullscreen on preset 1 and switch to preset 2
        viewModel.toggleFullscreen(presets[0].id)
        viewModel.togglePlay(presets[0].id)
        assertThat(viewModel.uiState.value.activeRunningId).isEqualTo(presets[0].id)

        viewModel.selectPresetExercise(presets[1].id)
        assertThat(viewModel.uiState.value.selectedPresetId).isEqualTo(presets[1].id)
        assertThat(viewModel.uiState.value.fullscreenId).isEqualTo(presets[1].id)
        assertThat(viewModel.uiState.value.activeRunningId).isNull()

        // Switch through remaining presets including Harmony 7-7, Clear Mind 3-9, Calming 6-9, Anti-Stress 9-2
        for (i in 2 until presets.size) {
            viewModel.selectPresetExercise(presets[i].id)
            assertThat(viewModel.uiState.value.selectedPresetId).isEqualTo(presets[i].id)
            assertThat(presets[i].theme.surfaceTop).isNotEqualTo(presets[i - 1].theme.surfaceTop)
        }

        // Triple & Double are standalone cards unaffected by preset switching
        viewModel.togglePlay(BreathingCatalog.TRIPLE_EXERCISE.id)
        assertThat(viewModel.uiState.value.activeRunningId).isEqualTo(BreathingCatalog.TRIPLE_EXERCISE.id)
        viewModel.selectPresetExercise(presets[0].id)
        assertThat(viewModel.uiState.value.activeRunningId).isEqualTo(BreathingCatalog.TRIPLE_EXERCISE.id)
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
            "studio-multi-speaker",
            "gentle-male-chime"
        )
        val expectedAmbienceIds = listOf(
            "432hz-tanpura",
            "ocean-waves",
            "tibetan-bowls",
            "alpha-calm",
            "celestial-harp"
        )
        val ambienceTrackIds = BreathingCatalog.AMBIENCE_TRACKS.map { it.id }
        assertThat(ambienceTrackIds).containsExactlyElementsIn(expectedAmbienceIds).inOrder()
        assertThat(ambienceTrackIds).containsNoneIn(removedSoundscapeVoiceIds)

        val voiceTrackIds = BreathingCatalog.VOICE_GUIDANCE_TRACKS.map { it.id }
        assertThat(voiceTrackIds).containsExactlyElementsIn(expectedVoiceIds).inOrder()
        assertThat(voiceTrackIds).containsNoneIn(removedSoundscapeVoiceIds)
        assertThat(BreathingAudioEngine.BUNDLED_VOICE_GUIDANCE_RES).isEmpty()

        val viewModel = BreathingViewModel(context)
        val history = viewModel.uiState.value.weeklyHistory
        assertThat(history).hasSize(7)
        assertThat(history.sumOf { it.minutes }).isEqualTo(0)

        // Progressive load configuration updates custom card state cleanly
        val customId = BreathingCatalog.CUSTOM_EXERCISE.id
        viewModel.updateProgressiveLoad(
            customId,
            ProgressiveLoadConfig(
                enabled = true,
                growthPercentPerCycle = 15,
                maxScaleMultiplier = 3.0f,
                target = ProgressiveTarget.EXHALE_ONLY
            )
        )
        val updatedProg = viewModel.uiState.value.cards[customId]!!.progressive
        assertThat(updatedProg.enabled).isTrue()
        assertThat(updatedProg.growthPercentPerCycle).isEqualTo(15)
        assertThat(updatedProg.maxScaleMultiplier).isEqualTo(3.0f)
        assertThat(updatedProg.target).isEqualTo(ProgressiveTarget.EXHALE_ONLY)
    }

    @Test
    fun practiceCalendarStreak_tracksCompletedSessionsMinutesAndStreaks() {
        val manager = BreathingSessionManager.getInstance(context)
        manager.clearPracticeHistoryForTest()

        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val twoDaysAgo = today.minusDays(2)

        manager.recordPracticeCompletion(minutes = 5, exerciseLabel = "7-7 (5 min)", date = twoDaysAgo)
        manager.recordPracticeCompletion(minutes = 3, exerciseLabel = "3-9 (3 min)", date = yesterday)
        manager.recordPracticeCompletion(minutes = 6, exerciseLabel = "6-9 (6 min)", date = today)
        manager.recordPracticeCompletion(minutes = 4, exerciseLabel = "9-2 (4 min)", date = today)

        val state = manager.uiState.value
        assertThat(state.totalCompletedSessions).isEqualTo(4)
        assertThat(state.totalCompletedMinutes).isEqualTo(18)
        assertThat(state.currentPracticeStreak).isEqualTo(3)
        assertThat(state.longestPracticeStreak).isEqualTo(3)

        val todayRecord = state.practiceHistoryMap[today.toString()]
        assertThat(todayRecord).isNotNull()
        assertThat(todayRecord!!.sessions).isEqualTo(2)
        assertThat(todayRecord.minutes).isEqualTo(10)
        assertThat(todayRecord.exerciseNames).containsExactly("6-9 (6 min)", "9-2 (4 min)").inOrder()

        val todayWeeklyStat = state.weeklyHistory.first { it.dateKey == today.toString() }
        assertThat(todayWeeklyStat.sessions).isEqualTo(2)
        assertThat(todayWeeklyStat.minutes).isEqualTo(10)
    }
}
