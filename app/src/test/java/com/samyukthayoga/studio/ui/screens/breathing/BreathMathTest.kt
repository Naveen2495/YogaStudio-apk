package com.samyukthayoga.studio.ui.screens.breathing

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BreathMathTest {

    @Test
    fun waveLevel_followsSmoothInhaleHoldExhaleRestCurve() {
        val box = BreathCadence(inhale = 4, holdIn = 4, exhale = 4, holdOut = 4)

        assertThat(BreathMath.getWaveLevelAtTime(0.0, box)).isWithin(0.001f).of(0f)
        assertThat(BreathMath.getWaveLevelAtTime(2.0, box)).isWithin(0.001f).of(0.5f)
        assertThat(BreathMath.getWaveLevelAtTime(4.0, box)).isWithin(0.001f).of(1f)
        assertThat(BreathMath.getWaveLevelAtTime(6.0, box)).isWithin(0.001f).of(1f)
        assertThat(BreathMath.getWaveLevelAtTime(10.0, box)).isWithin(0.001f).of(0.5f)
        assertThat(BreathMath.getWaveLevelAtTime(12.0, box)).isWithin(0.001f).of(0f)
        assertThat(BreathMath.getWaveLevelAtTime(14.0, box)).isWithin(0.001f).of(0f)
    }

    @Test
    fun computeSnapshot_identifiesPhaseAndLoopCountAccurately() {
        val relax = BreathCadence(inhale = 4, holdIn = 7, exhale = 8, holdOut = 0)
        // Cycle duration = 19s
        val idle = BreathMath.computeSnapshot(CardSessionState(minutes = 5, cadence = relax, elapsedMs = 0L))
        assertThat(idle.phase).isEqualTo(BreathPhase.INHALE)
        assertThat(idle.cycleCount).isEqualTo(0)
        assertThat(idle.phases).hasSize(3)

        val holding = BreathMath.computeSnapshot(CardSessionState(minutes = 5, cadence = relax, elapsedMs = 5_000L))
        assertThat(holding.phase).isEqualTo(BreathPhase.HOLD_IN)
        assertThat(holding.cycleCount).isEqualTo(1)
        assertThat(holding.phaseRemainingSec).isWithin(0.01f).of(6f)

        val secondLoopExhale = BreathMath.computeSnapshot(CardSessionState(minutes = 5, cadence = relax, elapsedMs = 31_000L))
        assertThat(secondLoopExhale.phase).isEqualTo(BreathPhase.EXHALE)
        assertThat(secondLoopExhale.cycleCount).isEqualTo(2)
        assertThat(secondLoopExhale.phaseRemainingSec).isWithin(0.01f).of(7f)
    }

    @Test
    fun formatClockAndWaveHeadline_matchExpectedDisplay() {
        assertThat(BreathMath.formatClock(0f)).isEqualTo("00:00")
        assertThat(BreathMath.formatClock(125.2f)).isEqualTo("02:06")

        val coherent = BreathCadence(inhale = 5, holdIn = 0, exhale = 5, holdOut = 0)
        assertThat(BreathMath.formatWaveHeadline(coherent)).isEqualTo("In for 5 · out for 5")

        val clamped = BreathCadence(inhale = 4, holdIn = 2, exhale = 6, holdOut = 2)
            .updated(CadenceField.INHALE, 0)
            .updated(CadenceField.HOLD_IN, 25)
        assertThat(clamped.inhale).isEqualTo(1)
        assertThat(clamped.holdIn).isEqualTo(20)
    }

    @Test
    fun bundledVoiceWav_parsesAndCoversAllFourPhaseSlices() {
        val wavFile = java.io.File("src/main/res/raw/breathing_voice_cues.wav")
        assertThat(wavFile.exists()).isTrue()

        val decoded = BreathingAudioEngine.parseWavBytes(wavFile.readBytes())
        assertThat(decoded).isNotNull()
        val audio = decoded!!
        assertThat(audio.sampleRate).isAtLeast(16000)
        val totalFrames = audio.samples.size / audio.channels
        val durationSec = totalFrames.toDouble() / audio.sampleRate
        assertThat(durationSec).isAtLeast(4.9)
    }

    @Test
    fun tripleBreathing_staircaseWaveAndSnapshotsFollowSipSipSipRelease() {
        val tripleSpec = BreathingCatalog.EXERCISES.first { it.id == "triple-breath" }
        assertThat(tripleSpec.isStaircaseSips).isTrue()
        assertThat(tripleSpec.name).isEqualTo("Triple Breathing")
        val cadence = tripleSpec.defaultCadence

        // Staircase levels: 3 discrete ascending steps then linear release slide
        assertThat(BreathMath.getWaveLevelAtTime(0.0, cadence, isStaircaseSips = true)).isWithin(0.001f).of(0f)
        assertThat(BreathMath.getWaveLevelAtTime(0.7, cadence, isStaircaseSips = true)).isWithin(0.001f).of(0.3333f)
        assertThat(BreathMath.getWaveLevelAtTime(1.7, cadence, isStaircaseSips = true)).isWithin(0.001f).of(0.6667f)
        assertThat(BreathMath.getWaveLevelAtTime(2.8, cadence, isStaircaseSips = true)).isWithin(0.001f).of(1.0f)
        assertThat(BreathMath.getWaveLevelAtTime(6.075, cadence, isStaircaseSips = true)).isWithin(0.01f).of(0.5f)
        assertThat(BreathMath.getWaveLevelAtTime(8.999, cadence, isStaircaseSips = true)).isWithin(0.01f).of(0f)

        val sip1 = BreathMath.computeSnapshot(
            CardSessionState(minutes = 3, cadence = cadence, elapsedMs = 200L),
            isStaircaseSips = true
        )
        assertThat(sip1.sipStep).isEqualTo(1)
        assertThat(sip1.cueKey).isEqualTo("prem_sip_1")

        val sip2 = BreathMath.computeSnapshot(
            CardSessionState(minutes = 3, cadence = cadence, elapsedMs = 1_200L),
            isStaircaseSips = true
        )
        assertThat(sip2.sipStep).isEqualTo(2)
        assertThat(sip2.cueKey).isEqualTo("prem_sip_2")

        val sip3 = BreathMath.computeSnapshot(
            CardSessionState(minutes = 3, cadence = cadence, elapsedMs = 2_200L),
            isStaircaseSips = true
        )
        assertThat(sip3.sipStep).isEqualTo(3)
        assertThat(sip3.cueKey).isEqualTo("prem_sip_3")

        val release = BreathMath.computeSnapshot(
            CardSessionState(minutes = 3, cadence = cadence, elapsedMs = 4_000L),
            isStaircaseSips = true
        )
        assertThat(release.sipStep).isNull()
        assertThat(release.phase).isEqualTo(BreathPhase.EXHALE)
        assertThat(release.cueKey).isEqualTo("prem_release")
    }

    @Test
    fun doubleBreathing_waveAndSnapshotsFollowPhysiologicalSighPattern() {
        val doubleSpec = BreathingCatalog.EXERCISES.first { it.id == "double-breath" }
        assertThat(doubleSpec.isDoubleBreath).isTrue()
        assertThat(doubleSpec.name).isEqualTo("Double Breathing")
        val cadence = doubleSpec.defaultCadence

        // Wave curve: 0..3s rises to 0.70, 3..4.2s steps up from 0.70 to 1.0, 4.2..9.5s sighs down to 0
        assertThat(BreathMath.getWaveLevelAtTime(0.0, cadence, isDoubleBreath = true)).isWithin(0.001f).of(0f)
        assertThat(BreathMath.getWaveLevelAtTime(1.5, cadence, isDoubleBreath = true)).isWithin(0.01f).of(0.35f)
        assertThat(BreathMath.getWaveLevelAtTime(3.0, cadence, isDoubleBreath = true)).isWithin(0.01f).of(0.70f)
        assertThat(BreathMath.getWaveLevelAtTime(3.6, cadence, isDoubleBreath = true)).isWithin(0.02f).of(0.85f)
        assertThat(BreathMath.getWaveLevelAtTime(4.2, cadence, isDoubleBreath = true)).isWithin(0.01f).of(1.0f)
        assertThat(BreathMath.getWaveLevelAtTime(6.85, cadence, isDoubleBreath = true)).isWithin(0.02f).of(0.50f)
        assertThat(BreathMath.getWaveLevelAtTime(9.499, cadence, isDoubleBreath = true)).isWithin(0.01f).of(0f)

        // Snapshots across the 9.5s cycle
        val inSnap = BreathMath.computeSnapshot(
            CardSessionState(minutes = 3, cadence = cadence, elapsedMs = 1_500L),
            isDoubleBreath = true
        )
        assertThat(inSnap.phase).isEqualTo(BreathPhase.INHALE)
        assertThat(inSnap.cueKey).isEqualTo("double_in")
        assertThat(inSnap.sipStep).isEqualTo(1)

        val topupSnap = BreathMath.computeSnapshot(
            CardSessionState(minutes = 3, cadence = cadence, elapsedMs = 3_600L),
            isDoubleBreath = true
        )
        assertThat(topupSnap.cueKey).isEqualTo("double_topup")
        assertThat(topupSnap.sipStep).isEqualTo(2)

        val sighSnap = BreathMath.computeSnapshot(
            CardSessionState(minutes = 3, cadence = cadence, elapsedMs = 6_000L),
            isDoubleBreath = true
        )
        assertThat(sighSnap.phase).isEqualTo(BreathPhase.EXHALE)
        assertThat(sighSnap.cueKey).isEqualTo("double_sigh")
        assertThat(sighSnap.sipStep).isNull()
    }

    @Test
    fun doubleBreathingWav_parsesAndCoversCycle() {
        val wavFile = listOf(
            java.io.File("src/main/res/raw/double_breathing_cues.wav"),
            java.io.File("app/src/main/res/raw/double_breathing_cues.wav")
        ).firstOrNull { it.exists() }
        assertThat(wavFile).isNotNull()

        val decoded = BreathingAudioEngine.parseWavBytes(wavFile!!.readBytes())
        assertThat(decoded).isNotNull()
        val audio = decoded!!
        assertThat(audio.sampleRate).isAtLeast(16000)
        val totalFrames = audio.samples.size / audio.channels
        val durationSec = totalFrames.toDouble() / audio.sampleRate
        assertThat(durationSec).isAtLeast(9.0)
    }

    @Test
    fun resolveComboState_progressesSequentiallyAcrossConfiguredSteps() {
        val steps = listOf(
            ComboBreathingStep(exerciseId = "double-breath", minutes = 2),
            ComboBreathingStep(exerciseId = "coherent-5-5", minutes = 3),
            ComboBreathingStep(exerciseId = "relax-4-7-8", minutes = 2)
        )
        // Step 0: 0 to 120_000ms
        val start = BreathMath.resolveComboState(steps, 0L)
        assertThat(start.activeStepIndex).isEqualTo(0)
        assertThat(start.activeExercise.id).isEqualTo("double-breath")
        assertThat(start.stepElapsedMs).isEqualTo(0L)
        assertThat(start.isAllFinished).isFalse()

        val halfFirst = BreathMath.resolveComboState(steps, 60_000L)
        assertThat(halfFirst.activeStepIndex).isEqualTo(0)
        assertThat(halfFirst.stepElapsedMs).isEqualTo(60_000L)

        // Step 1: 120_000ms to 300_000ms
        val secondStep = BreathMath.resolveComboState(steps, 150_000L)
        assertThat(secondStep.activeStepIndex).isEqualTo(1)
        assertThat(secondStep.activeExercise.id).isEqualTo("coherent-5-5")
        assertThat(secondStep.stepElapsedMs).isEqualTo(30_000L)

        // Step 2: 300_000ms to 420_000ms
        val thirdStep = BreathMath.resolveComboState(steps, 330_000L)
        assertThat(thirdStep.activeStepIndex).isEqualTo(2)
        assertThat(thirdStep.activeExercise.id).isEqualTo("relax-4-7-8")
        assertThat(thirdStep.stepElapsedMs).isEqualTo(30_000L)

        // Beyond total: 420_000ms
        val finished = BreathMath.resolveComboState(steps, 420_000L)
        assertThat(finished.isAllFinished).isTrue()
    }
}
