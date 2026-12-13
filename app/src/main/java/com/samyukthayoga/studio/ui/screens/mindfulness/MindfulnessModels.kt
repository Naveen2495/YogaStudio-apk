package com.samyukthayoga.studio.ui.screens.mindfulness

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.samyukthayoga.studio.ui.screens.breathing.BreathingCatalog
import com.samyukthayoga.studio.ui.screens.breathing.BreathingThemeTokens
import kotlin.math.max

@Immutable
data class MindfulnessStage(
    val title: String,
    val guidance: String,
    val spokenCue: String,
    val midwaySpokenCue: String,
    val focusCue: String,
    val chimeFreqHz: Float,
    val weight: Float
)

@Immutable
data class MindfulnessPracticeSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val sanskritTag: String,
    val benefit: String,
    val postureCue: String,
    val defaultMinutes: Int,
    val durationPresets: List<Int>,
    val theme: BreathingThemeTokens,
    val stages: List<MindfulnessStage>
)

@Immutable
data class MindfulnessCardState(
    val selectedMinutes: Int,
    val elapsedMs: Long = 0L,
    val isCompleted: Boolean = false,
    val lastStageIndex: Int = -1,
    val lastMidStageCueIndex: Int = -1
)

@Immutable
data class MindfulnessStageSnapshot(
    val stageIndex: Int,
    val stage: MindfulnessStage,
    val stageProgress: Float,
    val stageRemainingSec: Float,
    val overallProgress: Float,
    val remainingSec: Float
)

@Immutable
data class MindfulnessSessionLogEntry(
    val id: String,
    val practiceId: String,
    val practiceName: String,
    val minutes: Int,
    val dateKey: String
)

@Immutable
data class MindfulnessUiState(
    val activeRunningId: String? = null,
    val fullscreenId: String? = null,
    val focusMode: Boolean = false,
    val voiceEnabled: Boolean = true,
    val voiceVolume: Float = 0.85f,
    val voiceTrackId: String = BreathingCatalog.VOICE_GUIDANCE_TRACKS.first().id,
    val ambienceEnabled: Boolean = true,
    val ambienceVolume: Float = 0.50f,
    val ambienceTrackId: String = BreathingCatalog.AMBIENCE_TRACKS.first().id,
    val ambiencePreviewing: Boolean = false,
    val activeVoiceCueText: String? = null,
    val cards: Map<String, MindfulnessCardState> = MindfulnessCatalog.PRACTICES.associate {
        it.id to MindfulnessCardState(selectedMinutes = it.defaultMinutes)
    },
    val totalSessions: Int = 0,
    val totalMinutes: Int = 0,
    val recentLogs: List<MindfulnessSessionLogEntry> = emptyList()
)

object MindfulnessCatalog {
    val PRACTICES: List<MindfulnessPracticeSpec> = listOf(
        MindfulnessPracticeSpec(
            id = "deep-relaxation",
            name = "Guided Deep Relaxation",
            subtitle = "Progressive Somatic Release · Yoga Nidra Inspired",
            sanskritTag = "SHITHILIKARANA",
            benefit = "Releases deep muscular holding from toes to crown, lowers cortisol, and prepares the nervous system for restorative rest.",
            postureCue = "Supine or reclined with knees gently supported",
            defaultMinutes = 15,
            durationPresets = listOf(10, 15, 20, 30),
            theme = BreathingThemeTokens(
                surfaceTop = Color(0xFF142126),
                surfaceMid = Color(0xFF1B2C32),
                surfaceBottom = Color(0xFF0E171B),
                surfaceGlow = Color(0x334FD1C5),
                strokeBg = Color(0xFF16252B),
                borderIdle = Color(0x4081E6D9),
                borderActive = Color(0xB8B2F5EA),
                waveBandFill = Color(0x0CE6FFFA),
                wavePastStart = Color(0xFF0D9488),
                wavePastMid = Color(0xFF2DD4BF),
                wavePastEnd = Color(0xFF99F6E4),
                waveFutureStroke = Color(0x47E6FFFA),
                orbHalo = Color(0xFF2DD4BF),
                orbMid = Color(0xFF5EEAD4),
                lungTop = Color(0xFFCCFBF1),
                lungMid = Color(0xFF5EEAD4),
                lungBottom = Color(0xFF0F766E),
                lungOutline = Color(0xFFF0FDFA),
                accentColor = Color(0xFF5EEAD4),
                buttonBg = Color(0xFF0F766E),
                mutedText = Color(0xFFC5E5E0)
            ),
            stages = listOf(
                MindfulnessStage(
                    title = "Settle & Ground",
                    guidance = "Close your eyes gently and feel the full weight of your body supported by the earth beneath you. Let every exhale invite softness.",
                    spokenCue = "Gently close your eyes and let the earth support your weight.",
                    midwaySpokenCue = "Notice the floor rising to hold you. Soften a little more with every breath out.",
                    focusCue = "Heavy support",
                    chimeFreqHz = 288f,
                    weight = 0.16f
                ),
                MindfulnessStage(
                    title = "Lower Body Release",
                    guidance = "Sweep warm awareness through your toes, soles, ankles, calves, knees, and thighs. Let your legs melt outward effortlessly.",
                    spokenCue = "Relax your feet, ankles, knees, and thighs completely.",
                    midwaySpokenCue = "Allow any remaining tension in your feet and legs to dissolve completely.",
                    focusCue = "Legs melt heavy",
                    chimeFreqHz = 320f,
                    weight = 0.22f
                ),
                MindfulnessStage(
                    title = "Core, Shoulders & Jaw",
                    guidance = "Soften the belly and lower back, drop the shoulders away from the ears, unclench the jaw, and smooth the space between your eyebrows.",
                    spokenCue = "Soften your belly, shoulders, jaw, and brow.",
                    midwaySpokenCue = "Let your tongue rest softly from the roof of your mouth and relax your shoulders.",
                    focusCue = "Unclench & soften",
                    chimeFreqHz = 360f,
                    weight = 0.24f
                ),
                MindfulnessStage(
                    title = "Whole-Body Stillness",
                    guidance = "Rest in quiet spaciousness. Nothing to fix or force — notice only the effortless tidal rise and fall of natural breath.",
                    spokenCue = "Rest in quiet, effortless whole-body stillness.",
                    midwaySpokenCue = "Nothing to do, nowhere to rush. Simply rest in quiet stillness.",
                    focusCue = "Effortless stillness",
                    chimeFreqHz = 396f,
                    weight = 0.26f
                ),
                MindfulnessStage(
                    title = "Gentle Return",
                    guidance = "Deepen your breath gradually, feel warmth returning to your fingertips, and carry this unhurried calm back into your day.",
                    spokenCue = "Take a slow deepening breath and gently return.",
                    midwaySpokenCue = "Take one more unhurried breath before gently awakening.",
                    focusCue = "Calm awakening",
                    chimeFreqHz = 432f,
                    weight = 0.12f
                )
            )
        ),
        MindfulnessPracticeSpec(
            id = "guided-meditation",
            name = "Guided Meditation",
            subtitle = "Breath Anchor & Witness Awareness · Dhyana",
            sanskritTag = "DHYANA",
            benefit = "Cultivates steady present-moment clarity, emotional balance, and non-judgmental awareness through quiet inner witnessing.",
            postureCue = "Tall comfortable cross-legged seat or upright chair",
            defaultMinutes = 10,
            durationPresets = listOf(5, 10, 15, 25),
            theme = BreathingThemeTokens(
                surfaceTop = Color(0xFF19152E),
                surfaceMid = Color(0xFF231E40),
                surfaceBottom = Color(0xFF110E20),
                surfaceGlow = Color(0x33A78BFA),
                strokeBg = Color(0xFF1C1734),
                borderIdle = Color(0x40C4B5FD),
                borderActive = Color(0xB8EDE9FE),
                waveBandFill = Color(0x0CF5F3FF),
                wavePastStart = Color(0xFF7C3AED),
                wavePastMid = Color(0xFFA78BFA),
                wavePastEnd = Color(0xFFFDE68A),
                waveFutureStroke = Color(0x47F5F3FF),
                orbHalo = Color(0xFFA78BFA),
                orbMid = Color(0xFFC4B5FD),
                lungTop = Color(0xFFEDE9FE),
                lungMid = Color(0xFFC4B5FD),
                lungBottom = Color(0xFF6D28D9),
                lungOutline = Color(0xFFF5F3FF),
                accentColor = Color(0xFFC4B5FD),
                buttonBg = Color(0xFF6D28D9),
                mutedText = Color(0xFFDAD3F2)
            ),
            stages = listOf(
                MindfulnessStage(
                    title = "Posture & Arrival",
                    guidance = "Lengthen your spine without stiffness. Rest your hands softly on your thighs and let your gaze soften downward or close.",
                    spokenCue = "Find a tall, easeful seat and arrive in stillness.",
                    midwaySpokenCue = "Soften your shoulders while keeping your spine effortlessly tall.",
                    focusCue = "Dignified posture",
                    chimeFreqHz = 320f,
                    weight = 0.15f
                ),
                MindfulnessStage(
                    title = "Anchor in the Breath",
                    guidance = "Place gentle attention on the cool touch of air at the nostrils or the steady rise at your heart center without altering the rhythm.",
                    spokenCue = "Rest your attention on the natural flow of breath.",
                    midwaySpokenCue = "Follow one full inhale and one slow exhale from beginning to end.",
                    focusCue = "Natural breath",
                    chimeFreqHz = 360f,
                    weight = 0.25f
                ),
                MindfulnessStage(
                    title = "Spacious Witnessing",
                    guidance = "When thoughts arise like passing clouds, acknowledge them kindly and return without critique to this present breath.",
                    spokenCue = "Notice passing thoughts kindly and return to your breath.",
                    midwaySpokenCue = "If your mind has wandered, gently return your awareness to this next breath.",
                    focusCue = "Witness gently",
                    chimeFreqHz = 396f,
                    weight = 0.28f
                ),
                MindfulnessStage(
                    title = "Heart Center Silence",
                    guidance = "Let attention widen into silent presence at the center of the chest — steady, unhurried, and clear.",
                    spokenCue = "Rest in quiet presence at the heart center.",
                    midwaySpokenCue = "Rest in the quiet space between breaths at your heart center.",
                    focusCue = "Clear stillness",
                    chimeFreqHz = 432f,
                    weight = 0.22f
                ),
                MindfulnessStage(
                    title = "Closing Gratitude",
                    guidance = "Offer a quiet thank-you to yourself for pausing in stillness. Slowly lift your gaze when ready.",
                    spokenCue = "Pause in quiet gratitude and slowly open your eyes.",
                    midwaySpokenCue = "Carry this steady clarity gently forward with you.",
                    focusCue = "Grounded clarity",
                    chimeFreqHz = 495f,
                    weight = 0.10f
                )
            )
        ),
        MindfulnessPracticeSpec(
            id = "guided-shavasana",
            name = "Guided Shavasana",
            subtitle = "Conscious Corpse Pose & Post-Practice Integration",
            sanskritTag = "SHAVASANA",
            benefit = "Allows your body and prana to integrate after asana or pranayama, cooling active heat and leaving the mind deeply tranquil.",
            postureCue = "Flat on the mat, palms facing upward, feet falling open",
            defaultMinutes = 8,
            durationPresets = listOf(5, 8, 12, 15),
            theme = BreathingThemeTokens(
                surfaceTop = Color(0xFF281A14),
                surfaceMid = Color(0xFF34221A),
                surfaceBottom = Color(0xFF1B110D),
                surfaceGlow = Color(0x33F59E0B),
                strokeBg = Color(0xFF2B1C15),
                borderIdle = Color(0x40FCD34D),
                borderActive = Color(0xB8FEF3C7),
                waveBandFill = Color(0x0CFFFBEB),
                wavePastStart = Color(0xFFD97706),
                wavePastMid = Color(0xFFF59E0B),
                wavePastEnd = Color(0xFFFEF3C7),
                waveFutureStroke = Color(0x47FFFBEB),
                orbHalo = Color(0xFFF59E0B),
                orbMid = Color(0xFFFCD34D),
                lungTop = Color(0xFFFEF3C7),
                lungMid = Color(0xFFFCD34D),
                lungBottom = Color(0xFFB45309),
                lungOutline = Color(0xFFFFFBEB),
                accentColor = Color(0xFFFCD34D),
                buttonBg = Color(0xFFB45309),
                mutedText = Color(0xFFEAD9C9)
            ),
            stages = listOf(
                MindfulnessStage(
                    title = "Settling the Spine",
                    guidance = "Lie symmetrically on your mat. Tuck your shoulder blades softly underneath you, let your feet roll outward, and turn palms open toward the sky.",
                    spokenCue = "Settle your spine flat, roll palms open, and surrender effort.",
                    midwaySpokenCue = "Let your heels rest heavy and keep your hands and shoulders completely soft.",
                    focusCue = "Open palms",
                    chimeFreqHz = 288f,
                    weight = 0.22f
                ),
                MindfulnessStage(
                    title = "Deep Surrender",
                    guidance = "Release all muscular holding and stop controlling your breath. Imagine sinking half an inch deeper into the warm mat with every exhale.",
                    spokenCue = "Release all effort and sink softly into the mat.",
                    midwaySpokenCue = "Stop controlling the breath. Let your body breathe itself softly.",
                    focusCue = "Complete surrender",
                    chimeFreqHz = 330f,
                    weight = 0.34f
                ),
                MindfulnessStage(
                    title = "Pranic Silence",
                    guidance = "Bask in complete stillness as warmth and energy settle evenly from crown to toes. Stay effortless and awake within quiet peace.",
                    spokenCue = "Rest effortlessly in quiet pranic stillness.",
                    midwaySpokenCue = "Feel quiet warmth and peaceful stillness throughout your entire body.",
                    focusCue = "Quiet integration",
                    chimeFreqHz = 396f,
                    weight = 0.30f
                ),
                MindfulnessStage(
                    title = "Waken & Roll Sideways",
                    guidance = "Gently wiggle fingers and toes, stretch overhead if it feels natural, roll onto your right side for two slow breaths, and rise with ease.",
                    spokenCue = "Gently wiggle fingers and toes, and roll to your side slowly.",
                    midwaySpokenCue = "Take a slow stretch and rise slowly when you feel ready.",
                    focusCue = "Easeful rise",
                    chimeFreqHz = 432f,
                    weight = 0.14f
                )
            )
        )
    )
}

object MindfulnessMath {
    fun resolveStageAtElapsed(
        spec: MindfulnessPracticeSpec,
        totalMinutes: Int,
        elapsedMs: Long
    ): MindfulnessStageSnapshot {
        val stages = spec.stages
        val totalMs = max(1L, totalMinutes.coerceAtLeast(1) * 60_000L)
        val clampedElapsedMs = elapsedMs.coerceIn(0L, totalMs)
        val totalWeight = stages.sumOf { it.weight.toDouble() }.coerceAtLeast(0.001)
        val overallProgress = (clampedElapsedMs.toDouble() / totalMs.toDouble()).toFloat().coerceIn(0f, 1f)
        val remainingSec = max(0f, (totalMs - clampedElapsedMs) / 1000f)

        var cursorMs = 0.0
        for (idx in stages.indices) {
            val stage = stages[idx]
            val stageDurationMs = totalMs * (stage.weight.toDouble() / totalWeight)
            val stageEndMs = if (idx == stages.lastIndex) totalMs.toDouble() else cursorMs + stageDurationMs
            if (clampedElapsedMs < stageEndMs || idx == stages.lastIndex) {
                val safeDurMs = max(1.0, stageEndMs - cursorMs)
                val withinMs = (clampedElapsedMs - cursorMs).coerceIn(0.0, safeDurMs)
                val stageProgress = (withinMs / safeDurMs).toFloat().coerceIn(0f, 1f)
                val stageRemainingSec = max(0f, ((safeDurMs - withinMs) / 1000.0).toFloat())
                return MindfulnessStageSnapshot(
                    stageIndex = idx,
                    stage = stage,
                    stageProgress = stageProgress,
                    stageRemainingSec = stageRemainingSec,
                    overallProgress = overallProgress,
                    remainingSec = remainingSec
                )
            }
            cursorMs = stageEndMs
        }

        val first = stages.first()
        return MindfulnessStageSnapshot(
            stageIndex = 0,
            stage = first,
            stageProgress = 0f,
            stageRemainingSec = (totalMs / 1000f),
            overallProgress = overallProgress,
            remainingSec = remainingSec
        )
    }

    fun buildOpeningGuidanceScript(spec: MindfulnessPracticeSpec, firstStage: MindfulnessStage): String {
        return "Welcome to ${spec.name}. ${spec.postureCue}. ${firstStage.guidance}"
    }

    fun buildStageGuidanceScript(stage: MindfulnessStage): String {
        return "${stage.title}. ${stage.guidance}"
    }

    fun buildResumeGuidanceScript(stage: MindfulnessStage): String {
        return "Continuing ${stage.title}. ${stage.spokenCue}"
    }
}
