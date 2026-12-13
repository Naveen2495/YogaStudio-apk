package com.samyukthayoga.studio.ui.screens.breathing

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.util.Locale
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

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

@Immutable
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

@Immutable
data class PhaseSegment(
    val phase: BreathPhase,
    val durationSec: Int
)

@Immutable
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

enum class BreathPatternType {
    STANDARD,
    TRIPLE_SIPS,
    DOUBLE_BREATH
}

@Immutable
data class BreathingExerciseSpec(
    val id: String,
    val index: Int,
    val name: String,
    val subtitle: String,
    val benefit: String,
    val defaultCadence: BreathCadence,
    val defaultMinutes: Int,
    val isCustom: Boolean = false,
    val isCombo: Boolean = false,
    val patternType: BreathPatternType = BreathPatternType.STANDARD,
    val theme: BreathingThemeTokens
) {
    val isStaircaseSips: Boolean get() = patternType == BreathPatternType.TRIPLE_SIPS
    val isDoubleBreath: Boolean get() = patternType == BreathPatternType.DOUBLE_BREATH
}

@Immutable
data class ComboBreathingStep(
    val stepId: String = java.util.UUID.randomUUID().toString(),
    val exerciseId: String,
    val minutes: Int = 2
)

@Immutable
data class ComboRuntimeSnapshot(
    val activeStepIndex: Int,
    val activeStep: ComboBreathingStep,
    val activeExercise: BreathingExerciseSpec,
    val stepElapsedMs: Long,
    val stepTotalMs: Long,
    val stepRemainingMs: Long,
    val isAllFinished: Boolean,
    val isInTransitionGap: Boolean = false,
    val gapRemainingMs: Long = 0L,
    val nextExercise: BreathingExerciseSpec? = null
)

@Immutable
data class AmbienceTrackSpec(
    val id: String,
    val name: String,
    val subtitle: String
)

enum class ProgressiveTarget(val label: String) {
    ALL("All Phases"),
    INHALE_EXHALE("In & Out"),
    EXHALE_ONLY("Exhale"),
    HOLDS_ONLY("Holds")
}

@Immutable
data class ProgressiveLoadConfig(
    val enabled: Boolean = false,
    val growthPercentPerCycle: Int = 10,
    val maxScaleMultiplier: Float = 2.5f,
    val target: ProgressiveTarget = ProgressiveTarget.ALL
) {
    fun normalized(): ProgressiveLoadConfig = copy(
        growthPercentPerCycle = growthPercentPerCycle.coerceIn(2, 50),
        maxScaleMultiplier = maxScaleMultiplier.coerceIn(1.25f, 5.0f)
    )
}

@Immutable
data class ProgressivePhaseSegment(
    val phase: BreathPhase,
    val durationSec: Double
)

@Immutable
data class ProgressiveCycleWindow(
    val cycleIndex: Int,
    val startSec: Double,
    val durationSec: Double,
    val scaleFactor: Double,
    val phases: List<ProgressivePhaseSegment>
)

@Immutable
data class CardSessionState(
    val minutes: Int,
    val cadence: BreathCadence,
    val progressive: ProgressiveLoadConfig = ProgressiveLoadConfig(),
    val elapsedMs: Long = 0L,
    val isCompleted: Boolean = false,
    val lastPhase: BreathPhase? = null,
    val lastCueKey: String? = null
)

@Immutable
data class BreathSnapshot(
    val phase: BreathPhase,
    val phaseProgress: Float,
    val phaseRemainingSec: Float,
    val cycleCount: Int,
    val cycleSec: Float,
    val phases: List<PhaseSegment>,
    val sipStep: Int? = null,
    val cueKey: String = phase.name,
    val activeCycleScale: Float = 1f,
    val activeCyclePhases: List<ProgressivePhaseSegment> = phases.map {
        ProgressivePhaseSegment(it.phase, it.durationSec.toDouble())
    }
)

@Immutable
data class DailyBreathingStat(
    val dateKey: String,
    val dayLabel: String,
    val minutes: Int,
    val sessions: Int = 0
)

@Immutable
data class BreathingDayPracticeRecord(
    val dateKey: String,
    val sessions: Int,
    val minutes: Int,
    val exerciseNames: List<String> = emptyList()
)

object BreathingPracticeStatsHelper {
    fun computeActiveStreak(
        practicedDates: Set<LocalDate>,
        today: LocalDate = LocalDate.now()
    ): Int {
        if (practicedDates.isEmpty()) return 0
        var cursor = when {
            today in practicedDates -> today
            today.minusDays(1) in practicedDates -> today.minusDays(1)
            else -> return 0
        }
        var streak = 0
        while (cursor in practicedDates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun computeLongestStreak(sortedDatesAsc: List<LocalDate>): Int {
        if (sortedDatesAsc.isEmpty()) return 0
        var longest = 1
        var current = 1
        for (i in 1 until sortedDatesAsc.size) {
            if (sortedDatesAsc[i] == sortedDatesAsc[i - 1].plusDays(1)) {
                current++
                if (current > longest) longest = current
            } else if (sortedDatesAsc[i] != sortedDatesAsc[i - 1]) {
                current = 1
            }
        }
        return longest
    }
}

typealias VoiceGuidanceTrackSpec = AmbienceTrackSpec

object BreathingCatalog {
    val AMBIENCE_TRACKS: List<AmbienceTrackSpec> = listOf(
        AmbienceTrackSpec("432hz-tanpura", "432 Hz Tanpura Drone", "Warm meditative strings"),
        AmbienceTrackSpec("ocean-waves", "Gentle Ocean Tide", "Slow rolling surf"),
        AmbienceTrackSpec("tibetan-bowls", "Tibetan Singing Bowls", "Harmonic bronze resonance"),
        AmbienceTrackSpec("alpha-calm", "Alpha Flow (10 Hz)", "Calm alert clarity"),
        AmbienceTrackSpec("celestial-harp", "Celestial Shimmer", "Warm angelic fifths")
    )

    val VOICE_GUIDANCE_TRACKS: List<VoiceGuidanceTrackSpec> = listOf(
        VoiceGuidanceTrackSpec("studio-multi-speaker", "Studio Voice Cues", "Guided Inhale, Hold, Exhale & Rest voice cues"),
        VoiceGuidanceTrackSpec("gentle-male-chime", "Gentle Male (Chime)", "Mellow singing chime & steady cues")
    )

    val BREATHING_VOICE_TRACKS: List<VoiceGuidanceTrackSpec> = listOf(
        VoiceGuidanceTrackSpec("studio-multi-speaker", "Studio Voice Cues", "Guided Inhale, Hold, Exhale & Rest voice cues")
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
            id = "harmony-7-7",
            index = 3,
            name = "7-7 Breathing",
            subtitle = "Deep Rhythmic Coherence",
            benefit = "Equal seven-second inhale and exhale settles breath rhythm and deepens calm presence.",
            defaultCadence = BreathCadence(inhale = 7, holdIn = 0, exhale = 7, holdOut = 0),
            defaultMinutes = 5,
            theme = BreathingThemeTokens(
                surfaceTop = Color(0xFF1A2216),
                surfaceMid = Color(0xFF232E1D),
                surfaceBottom = Color(0xFF11170E),
                surfaceGlow = Color(0x2EA3E635),
                strokeBg = Color(0xFF1D2618),
                borderIdle = Color(0x40BEF264),
                borderActive = Color(0xB8ECFCCB),
                waveBandFill = Color(0x0CF7FEE7),
                wavePastStart = Color(0xFF65A30D),
                wavePastMid = Color(0xFFA3E635),
                wavePastEnd = Color(0xFFFEF08A),
                waveFutureStroke = Color(0x47ECFCCB),
                orbHalo = Color(0xFFA3E635),
                orbMid = Color(0xFFBEF264),
                lungTop = Color(0xFFFEF08A),
                lungMid = Color(0xFFA3E635),
                lungBottom = Color(0xFF4D7C0F),
                lungOutline = Color(0xFFECFCCB),
                accentColor = Color(0xFFD9F99D),
                buttonBg = Color(0xFF4D7C0F),
                mutedText = Color(0xFFD7E6C4)
            )
        ),
        BreathingExerciseSpec(
            id = "clear-mind-3-9",
            index = 4,
            name = "3-9 Breathing",
            subtitle = "Extended Exhale Clarity",
            benefit = "Short three-second intake into a slow nine-second release clears mental fog and restlessness.",
            defaultCadence = BreathCadence(inhale = 3, holdIn = 0, exhale = 9, holdOut = 0),
            defaultMinutes = 5,
            theme = BreathingThemeTokens(
                surfaceTop = Color(0xFF0E2028),
                surfaceMid = Color(0xFF142B36),
                surfaceBottom = Color(0xFF09151B),
                surfaceGlow = Color(0x3022D3EE),
                strokeBg = Color(0xFF10242D),
                borderIdle = Color(0x4067E8F9),
                borderActive = Color(0xB8CFFAFE),
                waveBandFill = Color(0x0CECFEFF),
                wavePastStart = Color(0xFF0891B2),
                wavePastMid = Color(0xFF22D3EE),
                wavePastEnd = Color(0xFFA5F3FC),
                waveFutureStroke = Color(0x47ECFEFF),
                orbHalo = Color(0xFF22D3EE),
                orbMid = Color(0xFF67E8F9),
                lungTop = Color(0xFFCFFAFE),
                lungMid = Color(0xFF67E8F9),
                lungBottom = Color(0xFF0E7490),
                lungOutline = Color(0xFFECFEFF),
                accentColor = Color(0xFF67E8F9),
                buttonBg = Color(0xFF0E7490),
                mutedText = Color(0xFFC2E8EF)
            )
        ),
        BreathingExerciseSpec(
            id = "calming-6-9",
            index = 5,
            name = "6-9 Breathing",
            subtitle = "Parasympathetic Softening",
            benefit = "Measured six-second inhale and nine-second exhale quiet the stress response before rest.",
            defaultCadence = BreathCadence(inhale = 6, holdIn = 0, exhale = 9, holdOut = 0),
            defaultMinutes = 5,
            theme = BreathingThemeTokens(
                surfaceTop = Color(0xFF1E162B),
                surfaceMid = Color(0xFF281D3A),
                surfaceBottom = Color(0xFF140F1E),
                surfaceGlow = Color(0x30C084FC),
                strokeBg = Color(0xFF211830),
                borderIdle = Color(0x40D8B4FE),
                borderActive = Color(0xB8F3E8FF),
                waveBandFill = Color(0x0CF5F3FF),
                wavePastStart = Color(0xFF9333EA),
                wavePastMid = Color(0xFFC084FC),
                wavePastEnd = Color(0xFFFDE68A),
                waveFutureStroke = Color(0x47F3E8FF),
                orbHalo = Color(0xFFC084FC),
                orbMid = Color(0xFFD8B4FE),
                lungTop = Color(0xFFF3E8FF),
                lungMid = Color(0xFFD8B4FE),
                lungBottom = Color(0xFF7E22CE),
                lungOutline = Color(0xFFFAF5FF),
                accentColor = Color(0xFFE9D5FF),
                buttonBg = Color(0xFF7E22CE),
                mutedText = Color(0xFFDDD1EC)
            )
        ),
        BreathingExerciseSpec(
            id = "anti-stress-9-2",
            index = 6,
            name = "9-2 Breathing",
            subtitle = "Deep Expansion Reset",
            benefit = "Full nine-second chest expansion with a brisk two-second release relieves sluggish tension.",
            defaultCadence = BreathCadence(inhale = 9, holdIn = 0, exhale = 2, holdOut = 0),
            defaultMinutes = 3,
            theme = BreathingThemeTokens(
                surfaceTop = Color(0xFF2B1414),
                surfaceMid = Color(0xFF391A1A),
                surfaceBottom = Color(0xFF1D0D0D),
                surfaceGlow = Color(0x33FB7185),
                strokeBg = Color(0xFF2F1616),
                borderIdle = Color(0x40FDA4AF),
                borderActive = Color(0xB8FFE4E6),
                waveBandFill = Color(0x0CFFF1F2),
                wavePastStart = Color(0xFFE11D48),
                wavePastMid = Color(0xFFFB7185),
                wavePastEnd = Color(0xFFFED7AA),
                waveFutureStroke = Color(0x47FFE4E6),
                orbHalo = Color(0xFFFB7185),
                orbMid = Color(0xFFFDA4AF),
                lungTop = Color(0xFFFED7AA),
                lungMid = Color(0xFFFDA4AF),
                lungBottom = Color(0xFFBE123C),
                lungOutline = Color(0xFFFFE4E6),
                accentColor = Color(0xFFFECDD3),
                buttonBg = Color(0xFFBE123C),
                mutedText = Color(0xFFEFCFD3)
            )
        ),
        BreathingExerciseSpec(
            id = "triple-breath",
            index = 3,
            name = "Triple Breathing",
            subtitle = "Sip, sip, sip... release",
            benefit = "Three little sips in, one long breath out to release tension and restore calm.",
            defaultCadence = BreathCadence(inhale = 3, holdIn = 0, exhale = 6, holdOut = 0),
            defaultMinutes = 3,
            patternType = BreathPatternType.TRIPLE_SIPS,
            theme = BreathingThemeTokens(
                surfaceTop = Color(0xFF33230F),
                surfaceMid = Color(0xFF422E13),
                surfaceBottom = Color(0xFF211608),
                surfaceGlow = Color(0x38F59E0B),
                strokeBg = Color(0xFF33230F),
                borderIdle = Color(0x4DFBBF24),
                borderActive = Color(0xCCFDE68A),
                waveBandFill = Color(0x14FEF3C7),
                wavePastStart = Color(0xFFD97706),
                wavePastMid = Color(0xFFF59E0B),
                wavePastEnd = Color(0xFFFDE68A),
                waveFutureStroke = Color(0x47FEF3C7),
                orbHalo = Color(0xFFF59E0B),
                orbMid = Color(0xFFFDE68A),
                lungTop = Color(0xFFFEF08A),
                lungMid = Color(0xFFFBBF24),
                lungBottom = Color(0xFFD97706),
                lungOutline = Color(0xFFFEF3C7),
                accentColor = Color(0xFFFCD34D),
                buttonBg = Color(0xFFD97706),
                mutedText = Color(0xFFF3DEC0)
            )
        ),
        BreathingExerciseSpec(
            id = "double-breath",
            index = 4,
            name = "Double Breathing",
            subtitle = "Breathe in... top up... sigh",
            benefit = "Two breaths in through the nose, one long sigh out through the mouth to rapidly relieve stress.",
            defaultCadence = BreathCadence(inhale = 3, holdIn = 1, exhale = 5, holdOut = 0),
            defaultMinutes = 3,
            patternType = BreathPatternType.DOUBLE_BREATH,
            theme = BreathingThemeTokens(
                surfaceTop = Color(0xFF0C1F2A),
                surfaceMid = Color(0xFF112938),
                surfaceBottom = Color(0xFF08141C),
                surfaceGlow = Color(0x3338BDF8),
                strokeBg = Color(0xFF0F2532),
                borderIdle = Color(0x4038BDF8),
                borderActive = Color(0xB8FFD369),
                waveBandFill = Color(0x0CE0F2FE),
                wavePastStart = Color(0xFF0284C7),
                wavePastMid = Color(0xFF38BDF8),
                wavePastEnd = Color(0xFFFFD369),
                waveFutureStroke = Color(0x47E0F2FE),
                orbHalo = Color(0xFFFFD369),
                orbMid = Color(0xFFFDE68A),
                lungTop = Color(0xFFE0F2FE),
                lungMid = Color(0xFF7DD3FC),
                lungBottom = Color(0xFF0369A1),
                lungOutline = Color(0xFFE0F2FE),
                accentColor = Color(0xFF7DD3FC),
                buttonBg = Color(0xFF0284C7),
                mutedText = Color(0xFFBAE6FD)
            )
        ),
        BreathingExerciseSpec(
            id = "custom",
            index = 5,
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
        ),
        BreathingExerciseSpec(
            id = "combo-breathing",
            index = 6,
            name = "Combo Breathing",
            subtitle = "Sequential Guided Journey",
            benefit = "Chain multiple breathing practices together with custom timings for a complete sequential session.",
            defaultCadence = BreathCadence(inhale = 4, holdIn = 2, exhale = 6, holdOut = 2),
            defaultMinutes = 7,
            isCombo = true,
            theme = BreathingThemeTokens(
                surfaceTop = Color(0xFF191A33),
                surfaceMid = Color(0xFF23254B),
                surfaceBottom = Color(0xFF0F1022),
                surfaceGlow = Color(0x388B5CF6),
                strokeBg = Color(0xFF1C1E3C),
                borderIdle = Color(0x40A78BFA),
                borderActive = Color(0xB8FDE68A),
                waveBandFill = Color(0x0CF5F3FF),
                wavePastStart = Color(0xFF7C3AED),
                wavePastMid = Color(0xFFA78BFA),
                wavePastEnd = Color(0xFFFFD369),
                waveFutureStroke = Color(0x47EDE9FE),
                orbHalo = Color(0xFFFFD369),
                orbMid = Color(0xFFFDE68A),
                lungTop = Color(0xFFEDE9FE),
                lungMid = Color(0xFFA78BFA),
                lungBottom = Color(0xFF6D28D9),
                lungOutline = Color(0xFFEDE9FE),
                accentColor = Color(0xFFC4B5FD),
                buttonBg = Color(0xFF7C3AED),
                mutedText = Color(0xFFDDD6FE)
            )
        )
    )

    val PRESET_EXERCISES: List<BreathingExerciseSpec> by lazy {
        EXERCISES.filter {
            !it.isCustom && !it.isCombo && it.patternType == BreathPatternType.STANDARD
        }
    }

    val TRIPLE_EXERCISE: BreathingExerciseSpec by lazy {
        EXERCISES.first { it.id == "triple-breath" }
    }

    val DOUBLE_EXERCISE: BreathingExerciseSpec by lazy {
        EXERCISES.first { it.id == "double-breath" }
    }

    val CUSTOM_EXERCISE: BreathingExerciseSpec by lazy {
        EXERCISES.first { it.id == "custom" }
    }

    val COMBO_EXERCISE: BreathingExerciseSpec by lazy {
        EXERCISES.first { it.id == "combo-breathing" }
    }
}

object BreathMath {
    fun getActivePhases(cadence: BreathCadence): List<PhaseSegment> = buildList {
        if (cadence.inhale > 0) add(PhaseSegment(BreathPhase.INHALE, cadence.inhale))
        if (cadence.holdIn > 0) add(PhaseSegment(BreathPhase.HOLD_IN, cadence.holdIn))
        if (cadence.exhale > 0) add(PhaseSegment(BreathPhase.EXHALE, cadence.exhale))
        if (cadence.holdOut > 0) add(PhaseSegment(BreathPhase.HOLD_OUT, cadence.holdOut))
    }

    fun scaleFactorForCycle(cycleIndex: Int, progressive: ProgressiveLoadConfig): Double {
        if (!progressive.enabled || cycleIndex <= 0) return 1.0
        val normalized = progressive.normalized()
        val rate = 1.0 + (normalized.growthPercentPerCycle / 100.0)
        val maxCap = normalized.maxScaleMultiplier.toDouble()
        return min(maxCap, rate.pow(cycleIndex.toDouble()))
    }

    fun isPhaseTargeted(phase: BreathPhase, target: ProgressiveTarget): Boolean = when (target) {
        ProgressiveTarget.ALL -> true
        ProgressiveTarget.INHALE_EXHALE -> phase == BreathPhase.INHALE || phase == BreathPhase.EXHALE
        ProgressiveTarget.EXHALE_ONLY -> phase == BreathPhase.EXHALE
        ProgressiveTarget.HOLDS_ONLY -> phase == BreathPhase.HOLD_IN || phase == BreathPhase.HOLD_OUT
    }

    fun getCyclePhases(
        cadence: BreathCadence,
        cycleIndex: Int,
        progressive: ProgressiveLoadConfig = ProgressiveLoadConfig()
    ): List<ProgressivePhaseSegment> {
        val factor = scaleFactorForCycle(cycleIndex, progressive)
        return buildList {
            if (cadence.inhale > 0) {
                val mult = if (progressive.enabled && isPhaseTargeted(BreathPhase.INHALE, progressive.target)) factor else 1.0
                add(ProgressivePhaseSegment(BreathPhase.INHALE, cadence.inhale * mult))
            }
            if (cadence.holdIn > 0) {
                val mult = if (progressive.enabled && isPhaseTargeted(BreathPhase.HOLD_IN, progressive.target)) factor else 1.0
                add(ProgressivePhaseSegment(BreathPhase.HOLD_IN, cadence.holdIn * mult))
            }
            if (cadence.exhale > 0) {
                val mult = if (progressive.enabled && isPhaseTargeted(BreathPhase.EXHALE, progressive.target)) factor else 1.0
                add(ProgressivePhaseSegment(BreathPhase.EXHALE, cadence.exhale * mult))
            }
            if (cadence.holdOut > 0) {
                val mult = if (progressive.enabled && isPhaseTargeted(BreathPhase.HOLD_OUT, progressive.target)) factor else 1.0
                add(ProgressivePhaseSegment(BreathPhase.HOLD_OUT, cadence.holdOut * mult))
            }
        }
    }

    fun resolveCycleAtTime(
        timeSec: Double,
        cadence: BreathCadence,
        progressive: ProgressiveLoadConfig = ProgressiveLoadConfig()
    ): Pair<ProgressiveCycleWindow, Double> {
        val basePhases = getCyclePhases(cadence, 0, ProgressiveLoadConfig())
        val baseCycleDur = max(2.0, basePhases.sumOf { it.durationSec })
        if (!progressive.enabled || timeSec < 0.0) {
            val cycleIdx = if (timeSec < 0.0) {
                floor(timeSec / baseCycleDur).toInt()
            } else {
                floor(timeSec / baseCycleDur).toInt()
            }
            val startSec = cycleIdx * baseCycleDur
            val pos = ((timeSec % baseCycleDur) + baseCycleDur) % baseCycleDur
            return ProgressiveCycleWindow(
                cycleIndex = cycleIdx,
                startSec = startSec,
                durationSec = baseCycleDur,
                scaleFactor = 1.0,
                phases = basePhases
            ) to pos
        }

        val normalized = progressive.normalized()
        val maxCap = normalized.maxScaleMultiplier.toDouble()
        var idx = 0
        var elapsedAcc = 0.0
        while (idx < 1000) {
            val factor = scaleFactorForCycle(idx, normalized)
            val phases = getCyclePhases(cadence, idx, normalized)
            val dur = max(2.0, phases.sumOf { it.durationSec })
            if (factor >= maxCap - 1e-6) {
                val remaining = max(0.0, timeSec - elapsedAcc)
                val extra = floor(remaining / dur).toInt()
                val finalIdx = idx + extra
                val startSec = elapsedAcc + extra * dur
                val pos = (timeSec - startSec).coerceIn(0.0, dur)
                return ProgressiveCycleWindow(
                    cycleIndex = finalIdx,
                    startSec = startSec,
                    durationSec = dur,
                    scaleFactor = factor,
                    phases = phases
                ) to pos
            }
            if (timeSec < elapsedAcc + dur) {
                return ProgressiveCycleWindow(
                    cycleIndex = idx,
                    startSec = elapsedAcc,
                    durationSec = dur,
                    scaleFactor = factor,
                    phases = phases
                ) to (timeSec - elapsedAcc).coerceIn(0.0, dur)
            }
            elapsedAcc += dur
            idx++
        }
        val fallbackFactor = scaleFactorForCycle(idx, normalized)
        val fallbackPhases = getCyclePhases(cadence, idx, normalized)
        val fallbackDur = max(2.0, fallbackPhases.sumOf { it.durationSec })
        return ProgressiveCycleWindow(
            cycleIndex = idx,
            startSec = elapsedAcc,
            durationSec = fallbackDur,
            scaleFactor = fallbackFactor,
            phases = fallbackPhases
        ) to 0.0
    }

    fun getCyclesIntersectingWindow(
        startSec: Double,
        endSec: Double,
        cadence: BreathCadence,
        progressive: ProgressiveLoadConfig = ProgressiveLoadConfig()
    ): List<ProgressiveCycleWindow> {
        val result = ArrayList<ProgressiveCycleWindow>()
        val basePhases = getCyclePhases(cadence, 0, ProgressiveLoadConfig())
        val baseCycleDur = max(2.0, basePhases.sumOf { it.durationSec })
        if (!progressive.enabled) {
            val firstIdx = floor(startSec / baseCycleDur).toInt() - 1
            val lastIdx = ceil(endSec / baseCycleDur).toInt() + 1
            for (c in firstIdx..lastIdx) {
                result.add(
                    ProgressiveCycleWindow(
                        cycleIndex = c,
                        startSec = c * baseCycleDur,
                        durationSec = baseCycleDur,
                        scaleFactor = 1.0,
                        phases = basePhases
                    )
                )
            }
            return result
        }

        if (startSec < 0.0) {
            val negStart = floor(startSec / baseCycleDur).toInt()
            for (c in negStart until 0) {
                val cStart = c * baseCycleDur
                if (cStart + baseCycleDur >= startSec && cStart <= endSec) {
                    result.add(
                        ProgressiveCycleWindow(
                            cycleIndex = c,
                            startSec = cStart,
                            durationSec = baseCycleDur,
                            scaleFactor = 1.0,
                            phases = basePhases
                        )
                    )
                }
            }
        }

        val normalized = progressive.normalized()
        val maxCap = normalized.maxScaleMultiplier.toDouble()
        var idx = 0
        var cursor = 0.0
        while (cursor <= endSec + baseCycleDur && idx < 1000) {
            val factor = scaleFactorForCycle(idx, normalized)
            val phases = getCyclePhases(cadence, idx, normalized)
            val dur = max(2.0, phases.sumOf { it.durationSec })
            if (factor >= maxCap - 1e-6 && startSec > cursor + dur) {
                val skipCount = floor((startSec - cursor) / dur).toInt()
                cursor += skipCount * dur
                idx += skipCount
                continue
            }
            if (cursor + dur >= startSec && cursor <= endSec) {
                result.add(
                    ProgressiveCycleWindow(
                        cycleIndex = idx,
                        startSec = cursor,
                        durationSec = dur,
                        scaleFactor = factor,
                        phases = phases
                    )
                )
            }
            cursor += dur
            idx++
        }
        return result
    }

    fun formatSecondsTag(sec: Double): String {
        val rounded = sec.roundToInt()
        return if (kotlin.math.abs(sec - rounded) < 0.05) {
            rounded.toString()
        } else {
            String.format(Locale.US, "%.1f", sec)
        }
    }

    fun getWaveLevelAtTime(
        timeSec: Double,
        cadence: BreathCadence,
        isStaircaseSips: Boolean = false,
        isDoubleBreath: Boolean = false,
        progressive: ProgressiveLoadConfig = ProgressiveLoadConfig()
    ): Float {
        if (isDoubleBreath) {
            return getDoubleBreathWaveLevel(timeSec)
        }
        if (isStaircaseSips) {
            return getStaircaseSipsWaveLevel(timeSec)
        }
        val (cycleWindow, pos) = resolveCycleAtTime(timeSec, cadence, progressive)
        val phases = cycleWindow.phases
        if (phases.isEmpty()) return 0f
        var cursor = 0.0
        for (i in phases.indices) {
            val item = phases[i]
            val dur = item.durationSec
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

    private fun getStaircaseSipsWaveLevel(timeSec: Double): Float {
        val cycleSec = 9.0
        val pos = ((timeSec % cycleSec) + cycleSec) % cycleSec
        return when {
            pos < 0.45 -> ((pos / 0.45) * 0.3333).toFloat()
            pos < 1.00 -> 0.3333f
            pos < 1.45 -> (0.3333 + ((pos - 1.00) / 0.45) * 0.3333).toFloat()
            pos < 2.00 -> 0.6667f
            pos < 2.45 -> (0.6667 + ((pos - 2.00) / 0.45) * 0.3333).toFloat()
            pos < 3.15 -> 1.0f
            else -> (1.0 - ((pos - 3.15) / 5.85)).toFloat().coerceIn(0f, 1f)
        }
    }

    private fun getDoubleBreathWaveLevel(timeSec: Double): Float {
        val cycleSec = 9.5
        val pos = ((timeSec % cycleSec) + cycleSec) % cycleSec
        return when {
            pos < 3.0 -> {
                val u = (pos / 3.0).coerceIn(0.0, 1.0)
                ((0.5 - 0.5 * cos(PI * u)) * 0.70).toFloat()
            }
            pos < 4.2 -> {
                val u = ((pos - 3.0) / 1.2).coerceIn(0.0, 1.0)
                (0.70 + (0.5 - 0.5 * cos(PI * u)) * 0.30).toFloat()
            }
            else -> {
                val u = ((pos - 4.2) / 5.3).coerceIn(0.0, 1.0)
                ((0.5 + 0.5 * cos(PI * u)) * 1.00).toFloat().coerceIn(0f, 1f)
            }
        }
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

    fun computeSnapshot(
        cardState: CardSessionState,
        isStaircaseSips: Boolean = false,
        isDoubleBreath: Boolean = false
    ): BreathSnapshot {
        if (isDoubleBreath) {
            val cycleSec = 9.5f
            val elapsedSec = cardState.elapsedMs / 1000f
            val cycleCount = if (cardState.elapsedMs == 0L) 0 else floor((elapsedSec / cycleSec).toDouble()).toInt() + 1
            val pos = elapsedSec % cycleSec
            val phases = listOf(
                PhaseSegment(BreathPhase.INHALE, 3),
                PhaseSegment(BreathPhase.HOLD_IN, 1),
                PhaseSegment(BreathPhase.EXHALE, 5)
            )
            return when {
                pos < 3.0f -> BreathSnapshot(
                    phase = BreathPhase.INHALE,
                    phaseProgress = (pos / 3.0f).coerceIn(0f, 1f),
                    phaseRemainingSec = 3.0f - pos,
                    cycleCount = cycleCount,
                    cycleSec = cycleSec,
                    phases = phases,
                    sipStep = 1,
                    cueKey = "double_in"
                )
                pos < 4.2f -> BreathSnapshot(
                    phase = BreathPhase.HOLD_IN,
                    phaseProgress = ((pos - 3.0f) / 1.2f).coerceIn(0f, 1f),
                    phaseRemainingSec = 4.2f - pos,
                    cycleCount = cycleCount,
                    cycleSec = cycleSec,
                    phases = phases,
                    sipStep = 2,
                    cueKey = "double_topup"
                )
                else -> BreathSnapshot(
                    phase = BreathPhase.EXHALE,
                    phaseProgress = ((pos - 4.2f) / 5.3f).coerceIn(0f, 1f),
                    phaseRemainingSec = max(0f, 9.5f - pos),
                    cycleCount = cycleCount,
                    cycleSec = cycleSec,
                    phases = phases,
                    sipStep = null,
                    cueKey = "double_sigh"
                )
            }
        }

        if (isStaircaseSips) {
            val cycleSec = 9f
            val elapsedSec = cardState.elapsedMs / 1000f
            val cycleCount = if (cardState.elapsedMs == 0L) 0 else floor((elapsedSec / cycleSec).toDouble()).toInt() + 1
            val pos = elapsedSec % cycleSec
            val phases = getActivePhases(cardState.cadence)
            return when {
                pos < 1f -> BreathSnapshot(
                    phase = BreathPhase.INHALE,
                    phaseProgress = pos,
                    phaseRemainingSec = 1f - pos,
                    cycleCount = cycleCount,
                    cycleSec = cycleSec,
                    phases = phases,
                    sipStep = 1,
                    cueKey = "prem_sip_1"
                )
                pos < 2f -> BreathSnapshot(
                    phase = BreathPhase.INHALE,
                    phaseProgress = pos - 1f,
                    phaseRemainingSec = 2f - pos,
                    cycleCount = cycleCount,
                    cycleSec = cycleSec,
                    phases = phases,
                    sipStep = 2,
                    cueKey = "prem_sip_2"
                )
                pos < 3f -> BreathSnapshot(
                    phase = BreathPhase.INHALE,
                    phaseProgress = pos - 2f,
                    phaseRemainingSec = 3f - pos,
                    cycleCount = cycleCount,
                    cycleSec = cycleSec,
                    phases = phases,
                    sipStep = 3,
                    cueKey = "prem_sip_3"
                )
                else -> BreathSnapshot(
                    phase = BreathPhase.EXHALE,
                    phaseProgress = ((pos - 3f) / 6f).coerceIn(0f, 1f),
                    phaseRemainingSec = max(0f, 9f - pos),
                    cycleCount = cycleCount,
                    cycleSec = cycleSec,
                    phases = phases,
                    sipStep = null,
                    cueKey = "prem_release"
                )
            }
        }

        val elapsedSec = cardState.elapsedMs / 1000.0
        val (cycleWindow, pos) = resolveCycleAtTime(
            timeSec = elapsedSec,
            cadence = cardState.cadence,
            progressive = cardState.progressive
        )
        val activePhases = cycleWindow.phases
        val legacyPhases = activePhases.map {
            PhaseSegment(it.phase, max(1, it.durationSec.roundToInt()))
        }
        val cycleSec = cycleWindow.durationSec.toFloat()
        val cycleCount = if (cardState.elapsedMs == 0L) 0 else cycleWindow.cycleIndex + 1
        var cursor = 0.0
        for (item in activePhases) {
            val dur = item.durationSec
            if (pos < cursor + dur) {
                val within = pos - cursor
                return BreathSnapshot(
                    phase = item.phase,
                    phaseProgress = if (dur > 0.0) (within / dur).toFloat().coerceIn(0f, 1f) else 0f,
                    phaseRemainingSec = max(0f, (dur - within).toFloat()),
                    cycleCount = cycleCount,
                    cycleSec = cycleSec,
                    phases = legacyPhases,
                    sipStep = null,
                    cueKey = item.phase.name,
                    activeCycleScale = cycleWindow.scaleFactor.toFloat(),
                    activeCyclePhases = activePhases
                )
            }
            cursor += dur
        }
        val first = activePhases.firstOrNull() ?: ProgressivePhaseSegment(BreathPhase.INHALE, 4.0)
        return BreathSnapshot(
            phase = first.phase,
            phaseProgress = 0f,
            phaseRemainingSec = first.durationSec.toFloat(),
            cycleCount = cycleCount,
            cycleSec = cycleSec,
            phases = legacyPhases,
            sipStep = null,
            cueKey = first.phase.name,
            activeCycleScale = cycleWindow.scaleFactor.toFloat(),
            activeCyclePhases = activePhases
        )
    }

    const val COMBO_STEP_GAP_MS: Long = 10_000L

    fun totalComboDurationMs(comboSteps: List<ComboBreathingStep>): Long {
        if (comboSteps.isEmpty()) return 0L
        val stepsMs = comboSteps.sumOf { it.minutes * 60_000L }
        val gapsMs = (comboSteps.size - 1).coerceAtLeast(0) * COMBO_STEP_GAP_MS
        return stepsMs + gapsMs
    }

    fun comboStepStartMs(comboSteps: List<ComboBreathingStep>, stepIndex: Int): Long {
        val clamped = stepIndex.coerceIn(0, comboSteps.size)
        var acc = 0L
        for (i in 0 until clamped) {
            acc += comboSteps[i].minutes * 60_000L
            if (i < comboSteps.lastIndex) {
                acc += COMBO_STEP_GAP_MS
            }
        }
        return acc
    }

    fun resolveComboState(
        comboSteps: List<ComboBreathingStep>,
        totalElapsedMs: Long
    ): ComboRuntimeSnapshot {
        if (comboSteps.isEmpty()) {
            val fallback = BreathingCatalog.EXERCISES.first()
            return ComboRuntimeSnapshot(
                activeStepIndex = 0,
                activeStep = ComboBreathingStep(exerciseId = fallback.id, minutes = 1),
                activeExercise = fallback,
                stepElapsedMs = 0L,
                stepTotalMs = 60_000L,
                stepRemainingMs = 60_000L,
                isAllFinished = true
            )
        }
        var accumulatedMs = 0L
        val totalComboMs = totalComboDurationMs(comboSteps)
        for (i in comboSteps.indices) {
            val step = comboSteps[i]
            val stepDurationMs = step.minutes * 60_000L
            if (totalElapsedMs < accumulatedMs + stepDurationMs || i == comboSteps.lastIndex) {
                val stepElapsed = (totalElapsedMs - accumulatedMs).coerceAtLeast(0L)
                val exercise = BreathingCatalog.EXERCISES.firstOrNull { it.id == step.exerciseId }
                    ?: BreathingCatalog.EXERCISES.first()
                return ComboRuntimeSnapshot(
                    activeStepIndex = i,
                    activeStep = step,
                    activeExercise = exercise,
                    stepElapsedMs = min(stepElapsed, stepDurationMs),
                    stepTotalMs = stepDurationMs,
                    stepRemainingMs = max(0L, stepDurationMs - stepElapsed),
                    isAllFinished = totalElapsedMs >= totalComboMs
                )
            }
            accumulatedMs += stepDurationMs
            if (totalElapsedMs < accumulatedMs + COMBO_STEP_GAP_MS) {
                val nextStep = comboSteps[i + 1]
                val nextEx = BreathingCatalog.EXERCISES.firstOrNull { it.id == nextStep.exerciseId }
                    ?: BreathingCatalog.EXERCISES.first()
                val gapRemaining = (accumulatedMs + COMBO_STEP_GAP_MS - totalElapsedMs)
                    .coerceIn(0L, COMBO_STEP_GAP_MS)
                return ComboRuntimeSnapshot(
                    activeStepIndex = i,
                    activeStep = step,
                    activeExercise = nextEx,
                    stepElapsedMs = 0L,
                    stepTotalMs = nextStep.minutes * 60_000L,
                    stepRemainingMs = nextStep.minutes * 60_000L,
                    isAllFinished = false,
                    isInTransitionGap = true,
                    gapRemainingMs = gapRemaining,
                    nextExercise = nextEx
                )
            }
            accumulatedMs += COMBO_STEP_GAP_MS
        }
        val lastStep = comboSteps.last()
        val lastEx = BreathingCatalog.EXERCISES.firstOrNull { it.id == lastStep.exerciseId }
            ?: BreathingCatalog.EXERCISES.first()
        return ComboRuntimeSnapshot(
            activeStepIndex = comboSteps.lastIndex,
            activeStep = lastStep,
            activeExercise = lastEx,
            stepElapsedMs = lastStep.minutes * 60_000L,
            stepTotalMs = lastStep.minutes * 60_000L,
            stepRemainingMs = 0L,
            isAllFinished = true
        )
    }
}
