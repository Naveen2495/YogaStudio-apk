package com.samyukthayoga.studio.ui.screens.mindfulness

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MindfulnessMathTest {

    private val context: Application
        get() = ApplicationProvider.getApplicationContext()

    @After
    fun tearDown() {
        val manager = MindfulnessSessionManager.getInstance(context)
        manager.resetPractice("deep-relaxation")
        manager.resetPractice("guided-meditation")
        manager.resetPractice("guided-shavasana")
        manager.clearHistoryForTest()
    }

    @Test
    fun catalog_includesGuidedDeepRelaxationMeditationAndShavasana() {
        val practices = MindfulnessCatalog.PRACTICES
        assertThat(practices.map { it.id }).containsExactly(
            "deep-relaxation",
            "guided-meditation",
            "guided-shavasana"
        ).inOrder()
        assertThat(practices.map { it.name }).containsExactly(
            "Guided Deep Relaxation",
            "Guided Meditation",
            "Guided Shavasana"
        ).inOrder()
        practices.forEach { spec ->
            spec.stages.forEach { stage ->
                assertThat(stage.spokenCue).isNotEmpty()
                assertThat(stage.midwaySpokenCue).isNotEmpty()
            }
        }
    }

    @Test
    fun resolveStageAtElapsed_progressesThroughWeightedStagesAccurately() {
        val relaxation = MindfulnessCatalog.PRACTICES.first { it.id == "deep-relaxation" }
        // 10 min = 600_000ms. Weights: 0.16 (96s), 0.22 (132s), 0.24 (144s), 0.26 (156s), 0.12 (72s)
        val start = MindfulnessMath.resolveStageAtElapsed(relaxation, totalMinutes = 10, elapsedMs = 0L)
        assertThat(start.stageIndex).isEqualTo(0)
        assertThat(start.stage.title).isEqualTo("Settle & Ground")
        assertThat(start.overallProgress).isWithin(0.001f).of(0f)
        assertThat(start.remainingSec).isWithin(0.01f).of(600f)

        // 120s elapsed -> stage 1 ("Lower Body Release", 96s..228s)
        val midLower = MindfulnessMath.resolveStageAtElapsed(relaxation, totalMinutes = 10, elapsedMs = 120_000L)
        assertThat(midLower.stageIndex).isEqualTo(1)
        assertThat(midLower.stage.title).isEqualTo("Lower Body Release")
        assertThat(midLower.overallProgress).isWithin(0.001f).of(0.20f)

        // 550s elapsed -> final stage ("Gentle Return", 528s..600s)
        val returning = MindfulnessMath.resolveStageAtElapsed(relaxation, totalMinutes = 10, elapsedMs = 550_000L)
        assertThat(returning.stageIndex).isEqualTo(4)
        assertThat(returning.stage.title).isEqualTo("Gentle Return")
        assertThat(returning.remainingSec).isWithin(0.01f).of(50f)

        // End boundary clamped cleanly
        val completed = MindfulnessMath.resolveStageAtElapsed(relaxation, totalMinutes = 10, elapsedMs = 700_000L)
        assertThat(completed.stageIndex).isEqualTo(4)
        assertThat(completed.overallProgress).isWithin(0.001f).of(1f)
        assertThat(completed.remainingSec).isWithin(0.001f).of(0f)
    }

    @Test
    fun voiceScriptsAndSessionStart_activateVoiceGuidancePrompt() {
        val shavasana = MindfulnessCatalog.PRACTICES.first { it.id == "guided-shavasana" }
        val opening = MindfulnessMath.buildOpeningGuidanceScript(shavasana, shavasana.stages.first())
        assertThat(opening).contains("Welcome to Guided Shavasana.")
        assertThat(opening).contains(shavasana.postureCue)
        assertThat(opening).contains(shavasana.stages.first().guidance)

        val stageScript = MindfulnessMath.buildStageGuidanceScript(shavasana.stages[1])
        assertThat(stageScript).contains(shavasana.stages[1].title)
        assertThat(stageScript).contains(shavasana.stages[1].guidance)

        val manager = MindfulnessSessionManager.getInstance(context)
        if (!manager.uiState.value.voiceEnabled) {
            manager.toggleVoice()
        }
        manager.togglePlay(shavasana.id)

        val running = manager.uiState.value
        assertThat(running.activeRunningId).isEqualTo(shavasana.id)
        assertThat(running.voiceEnabled).isTrue()
        assertThat(running.activeVoiceCueText).isEqualTo(shavasana.stages.first().spokenCue)

        // Toggling voice off clears active prompt; toggling back on restores stage spoken cue
        manager.toggleVoice()
        assertThat(manager.uiState.value.voiceEnabled).isFalse()
        assertThat(manager.uiState.value.activeVoiceCueText).isNull()

        manager.toggleVoice()
        assertThat(manager.uiState.value.voiceEnabled).isTrue()
        assertThat(manager.uiState.value.activeVoiceCueText).isEqualTo(shavasana.stages.first().spokenCue)

        // Pausing clears active prompt
        manager.togglePlay(shavasana.id)
        assertThat(manager.uiState.value.activeRunningId).isNull()
        assertThat(manager.uiState.value.activeVoiceCueText).isNull()
    }

    @Test
    fun sessionManager_recordsCompletedSessionsAndTotals() {
        val manager = MindfulnessSessionManager.getInstance(context)
        manager.clearHistoryForTest()

        val shavasana = MindfulnessCatalog.PRACTICES.first { it.id == "guided-shavasana" }
        val meditation = MindfulnessCatalog.PRACTICES.first { it.id == "guided-meditation" }
        val today = LocalDate.of(2026, 12, 4)

        manager.recordCompletionForTest(shavasana, minutes = 8, date = today)
        manager.recordCompletionForTest(meditation, minutes = 10, date = today)

        val state = manager.uiState.value
        assertThat(state.totalSessions).isEqualTo(2)
        assertThat(state.totalMinutes).isEqualTo(18)
        assertThat(state.recentLogs).hasSize(2)
        assertThat(state.recentLogs.first().practiceName).isEqualTo("Guided Meditation")
    }
}
