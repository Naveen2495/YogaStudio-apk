package com.samyukthayoga.studio.ui.screens.breathing

import androidx.compose.ui.graphics.Color
import java.util.Locale
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max

enum class BreathPhase(
    val label: String,
    val waveTag: String,
    val promptTitle: String,
    val voiceText: String,
    val cue: String,
    val chimeFreqHz: Float
) {
    INHALE(
        label = "Inhale",
        waveTag = "in",
        promptTitle = "Breathe in",
        voiceText = "Inhale",
        cue = "slowly through the nose",
        chimeFreqHz = 396f
    ),
    HOLD_IN(
        label = "Hold",
        waveTag = "hold",
        promptTitle = "Hold gently",
        voiceText = "Hold",
        cue = "keep your chest open and soft",
        chimeFreqHz = 432f
    ),
    EXHALE(
        label = "Exhale",
        waveTag = "out",
        promptTitle = "Breathe out",
        voiceText = "Exhale",
        cue = "slow and soft, all the way",
        chimeFreqHz = 320f
    ),
    HOLD_OUT(
        label = "Rest",
        waveTag = "rest",
        promptTitle = "Rest empty",
        voiceText = "Rest",
        cue = "pause effortlessly before the next breath",
        chimeFreqHz = 288f
    )
}

enum class CadenceField {
    INHALE, HOLD_IN, EXHALE, HOLD_OUT
}

data class BreathCadence(
    val inhale: Int,
    val holdIn: Int,
    val exhale: Int,
    val holdOut: Int
) {
    fun valueFor(field: CadenceField): Int = when (field) {
        CadenceField.INHALE -> inhale
        CadenceField.HOLD_IN -> holdIn
        CadenceField.EXHALE -> exhale
        CadenceField.HOLD_OUT -> holdOut
    }

    fun updated(field: CadenceField, value: Int): BreathCadence = when (field) {
        CadenceField.INHALE -> copy(inhale = value.coerceIn(1, 20))
        CadenceField.HOLD_IN -> copy(holdIn = value.coerceIn(0, 20))
        CadenceField.EXHALE -> copy(exhale = value.coerceIn(1, 20))
        CadenceField.HOLD_OUT -> copy(holdOut = value.coerceIn(0, 20))
    }
}

data class PhaseSegment(
    val phase: BreathPhase,
    val durationSec: Int
)

data class BreathingThemeTokens(
    val surfaceTop: Color,
    val surfaceMid: Color,
    val surfaceBottom: Color,
    val surfaceGlow: Color,
    val strokeBg: Color,
    val borderIdle: Color,
    val borderActive: Color,
    val waveBandFill: Color,
    val wavePastStart: Color,
    val wavePastMid: Color,
    val wavePastEnd: Color,
    val waveFutureStroke: Color,
    val orbHalo: Color,
    val orbMid: Color,
    val lungTop: Color,
    val lungMid: Color,
    val lungBottom: Color,
    val lungOutline: Color,
    val accentColor: Color,
    val buttonBg: Color,
    val mutedText: Color
)

data class BreathingExerciseSpec(
    val id: String,
    val index: Int,
    val name: String,
    val subtitle: String,
    val benefit: String,
    val defaultCadence: BreathCadence,
    val defaultMinutes: Int,
    val isCustom: Boolean = false,
    val theme: BreathingThemeTokens
)

data class AmbienceTrackSpec(
    val id: String,
    val name: String,
    val subtitle: String
)

data class CardSessionState(
    val minutes: Int,
    val cadence: BreathCadence,
    val elapsedMs: Long = 0L,
    val isCompleted: Boolean = false,
    val lastPhase: BreathPhase? = null
)

data class BreathSnapshot(
    val phase: BreathPhase,
    val phaseProgress: Float,
    val phaseRemainingSec: Float,
    val cycleCount: Int,
    val cycleSec: Float,
    val phases: List<PhaseSegment>
)

data class DailyBreathingStat(
    val dateKey: String,
    val dayLabel: String,
    val minutes: Int
)

object BreathingCatalog {
    val AMBIENCE_TRACKS: List<AmbienceTrackSpec> = listOf(
        AmbienceTrackSpec("432hz-tanpura", "432 Hz Tanpura Drone", "Warm meditative strings"),
        AmbienceTrackSpec("ocean-waves", "Gentle Ocean Tide", "Slow rolling surf"),
        AmbienceTrackSpec("forest-rain", "Soft Forest Rain", "Steady rainfall canopy"),
        AmbienceTrackSpec("tibetan-bowls", "Tibetan Singing Bowls", "Harmonic bronze resonance"),
        AmbienceTrackSpec("theta-binaural", "Deep Theta (6 Hz)", "Stereo meditative drift"),
        AmbienceTrackSpec("alpha-calm", "Alpha Flow (10 Hz)", "Calm alert clarity"),
        AmbienceTrackSpec("night-wind", "Night Meadow Breeze", "Cool evening air"),
        AmbienceTrackSpec("bamboo-flute", "Misty Bansuri Pad", "Soft airy woodwind chord"),
        AmbienceTrackSpec("celestial-harp", "Celestial Shimmer", "Warm angelic fifths"),
        AmbienceTrackSpec("warm-fireplace", "Hearth Ember Glow", "Cozy hearth warmth"),
        AmbienceTrackSpec("crystal-chimes", "Crystal Wind Chimes", "Airy harmonic bells"),
        AmbienceTrackSpec("om-resonance", "Sacred Om Resonance", "Deep 136.1 Hz grounding")
    )

    val EXERCISES: List<BreathingExerciseSpec> = listOf(
        BreathingExerciseSpec(
            id = "coherent-5-5",
            index = 0,
            name = "5-5 Breathing",
            subtitle = "Coherent Resonance",
            benefit = "Balances heart rate variability and steadies the nervous system at 6 breaths per minute.",
            defaultCadence = BreathCadence(inhale = 5, holdIn = 0, exhale = 5, holdOut = 0),
            defaultMinutes = 5,
            theme = BreathingThemeTokens(
                surfaceTop = Color(0xFF26131D),
                surfaceMid = Color(0xFF2F1723),
                surfaceBottom = Color(0xFF1D0E17),
                surfaceGlow = Color(0x2EDA724E),
                strokeBg = Color(0xFF26131D),
                borderIdle = Color(0x40F3A479),
                borderActive = Color(0xB8FFD39D),
                waveBandFill = Color(0x0CFFF0E0),
                wavePastStart = Color(0xFFD9726C),
                wavePastMid = Color(0xFFF1986D),
                wavePastEnd = Color(0xFFFFD39D),
                waveFutureStroke = Color(0x47FFF4E8),
                orbHalo = Color(0xFFF59E6C),
                orbMid = Color(0xFFF7A974),
                lungTop = Color(0xFFF9CF9B),
                lungMid = Color(0xFFEE9387),
                lungBottom = Color(0xFFD56782),
                lungOutline = Color(0xFFF8E1E0),
                accentColor = Color(0xFFFFB98A),
                buttonBg = Color(0xFFC95C39),
                mutedText = Color(0xFFE6CAC3)
            )
        ),
        BreathingExerciseSpec(
            id = "relax-4-7-8",
            index = 1,
            name = "4-7-8 Breathing",
            subtitle = "Deep Relaxation Pranayama",
            benefit = "Extended hold and slow exhale gently quiet mental chatter and ease evening tension.",
            defaultCadence = BreathCadence(inhale = 4, holdIn = 7, exhale = 8, holdOut = 0),
            defaultMinutes = 5,
            theme = BreathingThemeTokens(
                surfaceTop = Color(0xFF13182D),
                surfaceMid = Color(0xFF19203C),
                surfaceBottom = Color(0xFF0E1222),
                surfaceGlow = Color(0x33818CF8),
                strokeBg = Color(0xFF151B32),
                borderIdle = Color(0x4093C5FD),
                borderActive = Color(0xB8BAE6FD),
                waveBandFill = Color(0x0DE0E7FF),
                wavePastStart = Color(0xFF6366F1),
                wavePastMid = Color(0xFF818CF8),
                wavePastEnd = Color(0xFFBAE6FD),
                waveFutureStroke = Color(0x47E0E7FF),
                orbHalo = Color(0xFF7DD3FC),
                orbMid = Color(0xFF93C5FD),
                lungTop = Color(0xFFBAE6FD),
                lungMid = Color(0xFF93C5FD),
                lungBottom = Color(0xFF6366F1),
                lungOutline = Color(0xFFE2E8FF),
                accentColor = Color(0xFFA5D8FF),
                buttonBg = Color(0xFF4F46E5),
                mutedText = Color(0xFFCAD4FA)
            )
        ),
        BreathingExerciseSpec(
            id = "box-4-4-4-4",
            index = 2,
            name = "4-4-4-4 Breathing",
            subtitle = "Sama Vritti (Box Breath)",
            benefit = "Equal four-part rhythm restores calm concentration and mental clarity.",
            defaultCadence = BreathCadence(inhale = 4, holdIn = 4, exhale = 4, holdOut = 4),
            defaultMinutes = 5,
            theme = BreathingThemeTokens(
                surfaceTop = Color(0xFF10231E),
                surfaceMid = Color(0xFF152D27),
                surfaceBottom = Color(0xFF0B1815),
                surfaceGlow = Color(0x2934D399),
                strokeBg = Color(0xFF122621),
                borderIdle = Color(0x406EE7B7),
                borderActive = Color(0xB8A7F3D0),
                waveBandFill = Color(0x0CD1FAE5),
                wavePastStart = Color(0xFF0D9488),
                wavePastMid = Color(0xFF34D399),
                wavePastEnd = Color(0xFFA7F3D0),
                waveFutureStroke = Color(0x47DCFCE7),
                orbHalo = Color(0xFF34D399),
                orbMid = Color(0xFF6EE7B7),
                lungTop = Color(0xFFBBF7D0),
                lungMid = Color(0xFF5EEAD4),
                lungBottom = Color(0xFF0F766E),
                lungOutline = Color(0xFFDCFCE7),
                accentColor = Color(0xFF86EFAC),
                buttonBg = Color(0xFF0F766E),
                mutedText = Color(0xFFBFE3D7)
            )
        ),
        BreathingExerciseSpec(
            id = "custom",
            index = 3,
            name = "Custom Breathing",
            subtitle = "Your Personal Rhythm",
            benefit = "Tailor inhale, hold, exhale, and rest intervals along with your session timer.",
            defaultCadence = BreathCadence(inhale = 4, holdIn = 2, exhale = 6, holdOut = 2),
            defaultMinutes = 5,
            isCustom = true,
            theme = BreathingThemeTokens(
                surfaceTop = Color(0xFF251328),
                surfaceMid = Color(0xFF301834),
                surfaceBottom = Color(0xFF190C1C),
                surfaceGlow = Color(0x29EC4899),
                strokeBg = Color(0xFF27142B),
                borderIdle = Color(0x40F9A8D4),
                borderActive = Color(0xB8FBCFE8),
                waveBandFill = Color(0x0CFDF2F8),
                wavePastStart = Color(0xFFC026D3),
                wavePastMid = Color(0xFFEC4899),
                wavePastEnd = Color(0xFFFDE68A),
                waveFutureStroke = Color(0x47FCE7F3),
                orbHalo = Color(0xFFF472B6),
                orbMid = Color(0xFFF9A8D4),
                lungTop = Color(0xFFFDE68A),
                lungMid = Color(0xFFF9A8D4),
                lungBottom = Color(0xFFBE185D),
                lungOutline = Color(0xFFFCE7F3),
                accentColor = Color(0xFFFBCFE8),
                buttonBg = Color(0xFFBE185D),
                mutedText = Color(0xFFE7CBE1)
            )
        )
    )
}

object BreathMath {
    fun getActivePhases(cadence: BreathCadence): List<PhaseSegment> = buildList {
        if (cadence.inhale > 0) add(PhaseSegment(BreathPhase.INHALE, cadence.inhale))
        if (cadence.holdIn > 0) add(PhaseSegment(BreathPhase.HOLD_IN, cadence.holdIn))
        if (cadence.exhale > 0) add(PhaseSegment(BreathPhase.EXHALE, cadence.exhale))
        if (cadence.holdOut > 0) add(PhaseSegment(BreathPhase.HOLD_OUT, cadence.holdOut))
    }

    fun getWaveLevelAtTime(timeSec: Double, cadence: BreathCadence): Float {
        val phases = getActivePhases(cadence)
        val cycleSec = phases.sumOf { it.durationSec }.toDouble()
        if (cycleSec <= 0.0) return 0f
        val pos = ((timeSec % cycleSec) + cycleSec) % cycleSec
        var cursor = 0.0
        for (i in phases.indices) {
            val item = phases[i]
            val dur = item.durationSec.toDouble()
            if (pos <= cursor + dur || i == phases.lastIndex) {
                val u = if (dur > 0.0) ((pos - cursor) / dur).coerceIn(0.0, 1.0) else 0.0
                return when (item.phase) {
                    BreathPhase.INHALE -> (0.5 - 0.5 * cos(PI * u)).toFloat()
                    BreathPhase.HOLD_IN -> 1f
                    BreathPhase.EXHALE -> (0.5 + 0.5 * cos(PI * u)).toFloat()
                    BreathPhase.HOLD_OUT -> 0f
                }
            }
            cursor += dur
        }
        return 0f
    }

    fun formatWaveHeadline(c: BreathCadence): String {
        val parts = mutableListOf("In for ${c.inhale}")
        if (c.holdIn > 0) parts.add("hold ${c.holdIn}")
        parts.add("out for ${c.exhale}")
        if (c.holdOut > 0) parts.add("rest ${c.holdOut}")
        return parts.joinToString(" · ")
    }

    fun formatClock(sec: Float): String {
        val clamped = max(0, ceil(sec.toDouble()).toInt())
        val m = clamped / 60
        val s = clamped % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }

    fun computeSnapshot(cardState: CardSessionState): BreathSnapshot {
        val phases = getActivePhases(cardState.cadence)
        val cycleSec = max(2f, phases.sumOf { it.durationSec }.toFloat())
        val elapsedSec = cardState.elapsedMs / 1000f
        val cycleCount = if (cardState.elapsedMs == 0L) 0 else floor((elapsedSec / cycleSec).toDouble()).toInt() + 1
        val pos = elapsedSec % cycleSec
        var cursor = 0f
        for (item in phases) {
            val dur = item.durationSec.toFloat()
            if (pos < cursor + dur) {
                val within = pos - cursor
                return BreathSnapshot(
                    phase = item.phase,
                    phaseProgress = if (dur > 0f) within / dur else 0f,
                    phaseRemainingSec = max(0f, dur - within),
                    cycleCount = cycleCount,
                    cycleSec = cycleSec,
                    phases = phases
                )
            }
            cursor += dur
        }
        val first = phases.firstOrNull() ?: PhaseSegment(BreathPhase.INHALE, 4)
        return BreathSnapshot(
            phase = first.phase,
            phaseProgress = 0f,
            phaseRemainingSec = first.durationSec.toFloat(),
            cycleCount = cycleCount,
            cycleSec = cycleSec,
            phases = phases
        )
    }
}
