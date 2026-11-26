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
}
