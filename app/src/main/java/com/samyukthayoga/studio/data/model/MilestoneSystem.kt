package com.samyukthayoga.studio.data.model

data class MilestoneDefinition(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetCount: Int,
    val rewardBadge: String,
    val description: String
)

data class MilestoneProgress(
    val totalClasses: Int,
    val currentSolidification: MilestoneDefinition,
    val nextSolidification: MilestoneDefinition?,
    val solidificationPercent: Float,
    val unlockedBadges: List<MilestoneDefinition>
)

object MilestoneSystem {
    val SOLIDIFICATION_PATH = listOf(
        MilestoneDefinition("spark", "First Spark", "Awakening on the Mat", 1, "🌱", "Completed your inaugural studio practice."),
        MilestoneDefinition("rhythm", "Steady Rhythm", "10 Classes Grounded", 10, "🌿", "Built a mindful 10-session rhythm."),
        MilestoneDefinition("root", "Deepening Roots", "25 Classes Committed", 25, "🌳", "Yoga is becoming a grounding daily pillar."),
        MilestoneDefinition("flow", "Sacred Flow", "50 Classes Embodied", 50, "🪷", "Fifty practices of breath, balance, and stillness."),
        MilestoneDefinition("century", "Century Sadhaka", "100 Classes Mastered", 100, "☀️", "One hundred transformative sessions at the sanctuary.")
    )

    val INTENSITY_ARC = listOf(
        MilestoneDefinition("streak_3", "3-Day Ember", "3 Consecutive Days", 3, "🔥", "Three unbroken days of intentional movement."),
        MilestoneDefinition("streak_7", "Weekly Flame", "7-Day Practice Streak", 7, "✨", "A full week dedicated to alignment and breath."),
        MilestoneDefinition("streak_21", "Habit Mandala", "21-Day Transformation", 21, "🌞", "Twenty-one days of steady yogic discipline.")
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
}
