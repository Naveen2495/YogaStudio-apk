package com.samyukthayoga.studio.data.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate

@Immutable
data class MilestoneDefinition(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetCount: Int,
    val rewardBadge: String,
    val description: String
)

@Immutable
data class MilestoneProgress(
    val totalClasses: Int,
    val currentSolidification: MilestoneDefinition,
    val nextSolidification: MilestoneDefinition?,
    val solidificationPercent: Float,
    val unlockedBadges: List<MilestoneDefinition>
)

enum class MilestoneStageStatus {
    COMPLETED,
    CURRENT,
    UPCOMING
}

@Immutable
data class MilestoneJourneyNode(
    val id: String,
    val stageNumber: Int,
    val title: String,
    val badgeTitle: String,
    val subtitle: String,
    val targetCount: Int,
    val iconKey: String,
    val description: String,
    val status: MilestoneStageStatus,
    val achievementDate: String?,
    val progressFraction: Float,
    val classesRemaining: Int
)

enum class IntensityZone(
    val title: String,
    val shortTitle: String,
    val rangeLabel: String,
    val interpretation: String
) {
    GENTLE(
        title = "Gentle Practice",
        shortTitle = "Gentle",
        rangeLabel = "0–24",
        interpretation = "A calm, restorative pace focused on mindful breathwork, gentle joint opening, and easing back into rhythm."
    ),
    BALANCED(
        title = "Balanced Practice",
        shortTitle = "Balanced",
        rangeLabel = "25–49",
        interpretation = "A harmonious weekly flow blending steady movement with recovery—building sustainable yogic habits."
    ),
    ACTIVE(
        title = "Active Practice",
        shortTitle = "Active",
        rangeLabel = "50–74",
        interpretation = "Vibrant commitment on the mat—your regular cadence is cultivating noticeable strength, clarity, and poise."
    ),
    DEEP(
        title = "Deep Practice",
        shortTitle = "Deep",
        rangeLabel = "75–100",
        interpretation = "Devoted sadhana—exceptional consistency and disciplined practice reflecting true inner alignment."
    )
}

@Immutable
data class YogicIntensityMetrics(
    val score: Int,
    val zone: IntensityZone,
    val consistencyPercent: Int,
    val sessionsPerWeek: Float,
    val activeStreakDays: Int,
    val longestStreakDays: Int
)

object MilestoneSystem {
    val SOLIDIFICATION_PATH = listOf(
        MilestoneDefinition(
            id = "beginner",
            title = "Yoga Beginner",
            subtitle = "1 Session • Starting the Journey",
            targetCount = 1,
            rewardBadge = "First Breath",
            description = "Stepped onto the mat with openness, setting the foundation for mindful movement."
        ),
        MilestoneDefinition(
            id = "consistency",
            title = "Consistency Builder",
            subtitle = "10 Sessions • Developing Routine",
            targetCount = 10,
            rewardBadge = "Steady Rhythm",
            description = "Cultivating a regular yoga cadence and anchoring daily breath awareness."
        ),
        MilestoneDefinition(
            id = "mindful",
            title = "Mindful Practitioner",
            subtitle = "25 Sessions • Breath & Awareness",
            targetCount = 25,
            rewardBadge = "Prana Flow",
            description = "Deepening pranayama focus, transitions, and calm mental stillness."
        ),
        MilestoneDefinition(
            id = "balance",
            title = "Balance & Flexibility",
            subtitle = "50 Sessions • Control & Poise",
            targetCount = 50,
            rewardBadge = "Lotus Alignment",
            description = "Building physical grace, core stability, and effortless range of motion."
        ),
        MilestoneDefinition(
            id = "dedicated",
            title = "Dedicated Yogi",
            subtitle = "75 Sessions • Unwavering Discipline",
            targetCount = 75,
            rewardBadge = "Sanctuary Pillar",
            description = "Sustaining committed weekly discipline with resilience and serene focus."
        ),
        MilestoneDefinition(
            id = "advanced",
            title = "Advanced Practitioner",
            subtitle = "100 Sessions • Deeper Mastery",
            targetCount = 100,
            rewardBadge = "Century Sadhaka",
            description = "Embodying deeper yogic discipline, meditative poise, and transformation."
        ),
        MilestoneDefinition(
            id = "pro_advanced",
            title = "Pro Advanced Practitioner",
            subtitle = "200+ Sessions • Supreme Sadhana",
            targetCount = 200,
            rewardBadge = "200+ Guru Mandala",
            description = "Sustaining 200+ dedicated sessions—radiating yogic mastery, breath stillness, and enduring transformation."
        )
    )

    val INTENSITY_ARC = listOf(
        MilestoneDefinition("streak_3", "3-Day Ember", "3 Consecutive Days", 3, "3d", "Three unbroken days of intentional movement."),
        MilestoneDefinition("streak_7", "Weekly Flame", "7-Day Practice Streak", 7, "7d", "A full week dedicated to alignment and breath."),
        MilestoneDefinition("streak_21", "Habit Mandala", "21-Day Transformation", 21, "21d", "Twenty-one days of steady yogic discipline.")
    )

    private val iconKeysById = mapOf(
        "beginner" to "spa",
        "consistency" to "self_improvement",
        "mindful" to "air",
        "balance" to "accessibility_new",
        "dedicated" to "eco",
        "advanced" to "auto_awesome",
        "pro_advanced" to "workspace_premium"
    )

    fun evaluate(totalClasses: Int, streakDays: Int): MilestoneProgress {
        val unlockedSolid = SOLIDIFICATION_PATH.filter { totalClasses >= it.targetCount }
        val current = unlockedSolid.lastOrNull() ?: SOLIDIFICATION_PATH.first()
        val next = SOLIDIFICATION_PATH.firstOrNull { totalClasses < it.targetCount }
        val percent = if (next == null) {
            1f
        } else {
            val prevTarget = if (totalClasses >= current.targetCount) current.targetCount else 0
            val span = (next.targetCount - prevTarget).coerceAtLeast(1)
            ((totalClasses - prevTarget).toFloat() / span).coerceIn(0f, 1f)
        }
        val unlockedStreak = INTENSITY_ARC.filter { streakDays >= it.targetCount }
        return MilestoneProgress(
            totalClasses = totalClasses,
            currentSolidification = current,
            nextSolidification = next,
            solidificationPercent = percent,
            unlockedBadges = unlockedSolid + unlockedStreak
        )
    }

    fun evaluateJourney(
        sortedAttendanceDatesAsc: List<LocalDate>,
        formatDate: (LocalDate) -> String
    ): List<MilestoneJourneyNode> {
        val total = sortedAttendanceDatesAsc.size
        val firstUnreachedIndex = SOLIDIFICATION_PATH.indexOfFirst { total < it.targetCount }

        return SOLIDIFICATION_PATH.mapIndexed { idx, def ->
            val completed = total >= def.targetCount
            val isCurrent = when {
                firstUnreachedIndex == -1 -> idx == SOLIDIFICATION_PATH.lastIndex
                else -> idx == firstUnreachedIndex
            }
            val status = when {
                completed && !(firstUnreachedIndex == -1 && idx == SOLIDIFICATION_PATH.lastIndex) -> MilestoneStageStatus.COMPLETED
                completed && firstUnreachedIndex == -1 -> MilestoneStageStatus.COMPLETED
                isCurrent -> MilestoneStageStatus.CURRENT
                else -> MilestoneStageStatus.UPCOMING
            }
            val achievementDate = if (completed && sortedAttendanceDatesAsc.size >= def.targetCount) {
                formatDate(sortedAttendanceDatesAsc[def.targetCount - 1])
            } else {
                null
            }
            val prevTarget = if (idx == 0) 0 else SOLIDIFICATION_PATH[idx - 1].targetCount
            val span = (def.targetCount - prevTarget).coerceAtLeast(1)
            val progressFraction = when {
                completed -> 1f
                total <= prevTarget -> 0f
                else -> ((total - prevTarget).toFloat() / span).coerceIn(0f, 1f)
            }

            MilestoneJourneyNode(
                id = def.id,
                stageNumber = idx + 1,
                title = def.title,
                badgeTitle = def.rewardBadge,
                subtitle = def.subtitle,
                targetCount = def.targetCount,
                iconKey = iconKeysById[def.id] ?: "spa",
                description = def.description,
                status = status,
                achievementDate = achievementDate,
                progressFraction = progressFraction,
                classesRemaining = (def.targetCount - total).coerceAtLeast(0)
            )
        }
    }

    fun evaluateIntensity(
        totalClasses: Int,
        last30DaysCount: Int,
        last7DaysCount: Int,
        last28DaysCount: Int,
        activeStreakDays: Int,
        longestStreakDays: Int
    ): YogicIntensityMetrics {
        val consistencyPercent = ((last30DaysCount / 20.0) * 100.0).toInt().coerceIn(0, 100)
        val sessionsPerWeek = (last28DaysCount / 4.0f)

        val rawScore = if (totalClasses == 0) {
            0
        } else {
            val consistencyPart = consistencyPercent * 0.55f
            val streakPart = ((activeStreakDays.coerceAtMost(21) / 21f) * 100f) * 0.25f
            val weeklyCadencePart = ((last7DaysCount.coerceAtMost(6) / 6f) * 100f) * 0.20f
            (consistencyPart + streakPart + weeklyCadencePart).toInt().coerceIn(5, 100)
        }

        val zone = when {
            rawScore >= 75 -> IntensityZone.DEEP
            rawScore >= 50 -> IntensityZone.ACTIVE
            rawScore >= 25 -> IntensityZone.BALANCED
            else -> IntensityZone.GENTLE
        }

        return YogicIntensityMetrics(
            score = rawScore,
            zone = zone,
            consistencyPercent = consistencyPercent,
            sessionsPerWeek = sessionsPerWeek,
            activeStreakDays = activeStreakDays,
            longestStreakDays = longestStreakDays
        )
    }
}
