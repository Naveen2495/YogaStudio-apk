package com.samyukthayoga.studio.data.model

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import java.util.UUID

@Serializable
enum class RewardCadence(
    val label: String,
    val badgeTag: String,
    val periodSubtitle: String
) {
    WEEKLY("Weekly", "WEEKLY", "Current Week (Mon – Sun)"),
    MONTHLY("Monthly", "MONTHLY", "Current Calendar Month"),
    QUARTERLY("Quarterly", "QUARTERLY", "Current 3-Month Quarter"),
    ANNUALLY("Annually", "ANNUALLY", "Current Calendar Year")
}

@Serializable
enum class RewardMotif(val label: String) {
    LOTUS_SEAL("Padma Lotus Trophy"),
    SUNBURST_MANDALA("Surya Salutation Trophy"),
    CRESCENT_GLOW("Chandra Dhyana Trophy"),
    ROYAL_CREST("Guru Sahasrara Chalice"),
    BOTANICAL_WREATH("Vrikshasana Laurel Trophy")
}

@Serializable
enum class RewardPalette(
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val glowHex: Long,
    val surfaceHex: Long,
    val inkHex: Long
) {
    SAFFRON_GOLD(
        label = "Saffron Gold",
        primaryHex = 0xFFC5A367,
        secondaryHex = 0xFF8C6B32,
        glowHex = 0xFFE9D8B4,
        surfaceHex = 0xFFF9F2E3,
        inkHex = 0xFF3A1D12
    ),
    TERRACOTTA_ROSE(
        label = "Terracotta Rose",
        primaryHex = 0xFFB45433,
        secondaryHex = 0xFF8F3F24,
        glowHex = 0xFFF6E3D7,
        surfaceHex = 0xFFFFF4EC,
        inkHex = 0xFF3A1D12
    ),
    SANCTUARY_SAGE(
        label = "Sanctuary Sage",
        primaryHex = 0xFF5F6E3B,
        secondaryHex = 0xFF2E381F,
        glowHex = 0xFFD9E3C8,
        surfaceHex = 0xFFEEF2E2,
        inkHex = 0xFF1E2914
    ),
    EMERALD_CROWN(
        label = "Emerald Crown",
        primaryHex = 0xFF2E6F56,
        secondaryHex = 0xFF1B3B2F,
        glowHex = 0xFFCDE7DC,
        surfaceHex = 0xFFEAF5F0,
        inkHex = 0xFF122820
    ),
    MIDNIGHT_INDIGO(
        label = "Midnight Indigo",
        primaryHex = 0xFF4F46E5,
        secondaryHex = 0xFF312E81,
        glowHex = 0xFFDDD6FE,
        surfaceHex = 0xFFF1EFFE,
        inkHex = 0xFF1E1B4B
    );

    val primaryColor: Color get() = Color(primaryHex)
    val secondaryColor: Color get() = Color(secondaryHex)
    val glowColor: Color get() = Color(glowHex)
    val surfaceColor: Color get() = Color(surfaceHex)
    val inkColor: Color get() = Color(inkHex)
}

@Immutable
@Serializable
data class RewardDesignSpec(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subtitle: String,
    val perkReward: String,
    val cadence: RewardCadence,
    val targetSessions: Int,
    val motif: RewardMotif,
    val palette: RewardPalette,
    val isCustom: Boolean = false
)

@Immutable
data class EvaluatedRewardItem(
    val spec: RewardDesignSpec,
    val currentCount: Int,
    val progressFraction: Float,
    val isUnlocked: Boolean,
    val isClaimed: Boolean,
    val claimedDateLabel: String?,
    val sessionsRemaining: Int
)

object RewardSystem {

    val DEFAULT_REWARDS: List<RewardDesignSpec> = listOf(
        // WEEKLY (2, 3, 4, and 5 sessions)
        RewardDesignSpec(
            id = "rw_weekly_2",
            title = "Dawn Rhythm",
            subtitle = "Complete 2 classes this week to unlock",
            perkReward = "",
            cadence = RewardCadence.WEEKLY,
            targetSessions = 2,
            motif = RewardMotif.CRESCENT_GLOW,
            palette = RewardPalette.TERRACOTTA_ROSE
        ),
        RewardDesignSpec(
            id = "rw_weekly_3",
            title = "Surya Balance",
            subtitle = "Complete 3 classes this week to unlock",
            perkReward = "",
            cadence = RewardCadence.WEEKLY,
            targetSessions = 3,
            motif = RewardMotif.LOTUS_SEAL,
            palette = RewardPalette.EMERALD_CROWN
        ),
        RewardDesignSpec(
            id = "rw_weekly_4",
            title = "Prana Momentum",
            subtitle = "Complete 4 classes this week to unlock",
            perkReward = "",
            cadence = RewardCadence.WEEKLY,
            targetSessions = 4,
            motif = RewardMotif.BOTANICAL_WREATH,
            palette = RewardPalette.SANCTUARY_SAGE
        ),
        RewardDesignSpec(
            id = "rw_weekly_5",
            title = "Weekly Sadhana Crown",
            subtitle = "Complete 5 classes this week to unlock",
            perkReward = "",
            cadence = RewardCadence.WEEKLY,
            targetSessions = 5,
            motif = RewardMotif.ROYAL_CREST,
            palette = RewardPalette.SAFFRON_GOLD
        ),

        // MONTHLY (8, 12, 16, 18, and 20 classes)
        RewardDesignSpec(
            id = "rw_monthly_8",
            title = "Moon Cycle Lotus",
            subtitle = "Complete 8 classes this month to unlock",
            perkReward = "",
            cadence = RewardCadence.MONTHLY,
            targetSessions = 8,
            motif = RewardMotif.LOTUS_SEAL,
            palette = RewardPalette.TERRACOTTA_ROSE
        ),
        RewardDesignSpec(
            id = "rw_monthly_12",
            title = "Mindful Flow Seal",
            subtitle = "Complete 12 classes this month to unlock",
            perkReward = "",
            cadence = RewardCadence.MONTHLY,
            targetSessions = 12,
            motif = RewardMotif.CRESCENT_GLOW,
            palette = RewardPalette.SANCTUARY_SAGE
        ),
        RewardDesignSpec(
            id = "rw_monthly_16",
            title = "Equilibrium Medallion",
            subtitle = "Complete 16 classes this month to unlock",
            perkReward = "",
            cadence = RewardCadence.MONTHLY,
            targetSessions = 16,
            motif = RewardMotif.BOTANICAL_WREATH,
            palette = RewardPalette.EMERALD_CROWN
        ),
        RewardDesignSpec(
            id = "rw_monthly_18",
            title = "Prana Radiance Mandala",
            subtitle = "Complete 18 classes this month to unlock",
            perkReward = "",
            cadence = RewardCadence.MONTHLY,
            targetSessions = 18,
            motif = RewardMotif.SUNBURST_MANDALA,
            palette = RewardPalette.MIDNIGHT_INDIGO
        ),
        RewardDesignSpec(
            id = "rw_monthly_20",
            title = "Surya Mastery Crest",
            subtitle = "Complete 20 classes this month to unlock",
            perkReward = "",
            cadence = RewardCadence.MONTHLY,
            targetSessions = 20,
            motif = RewardMotif.ROYAL_CREST,
            palette = RewardPalette.SAFFRON_GOLD
        ),

        // QUARTERLY (24, 30, 45, and 60 classes)
        RewardDesignSpec(
            id = "rw_quarterly_24",
            title = "Seasonal Harmony Seal",
            subtitle = "Complete 24 classes this quarter to unlock",
            perkReward = "",
            cadence = RewardCadence.QUARTERLY,
            targetSessions = 24,
            motif = RewardMotif.BOTANICAL_WREATH,
            palette = RewardPalette.SANCTUARY_SAGE
        ),
        RewardDesignSpec(
            id = "rw_quarterly_30",
            title = "Solstice Rhythm Lotus",
            subtitle = "Complete 30 classes this quarter to unlock",
            perkReward = "",
            cadence = RewardCadence.QUARTERLY,
            targetSessions = 30,
            motif = RewardMotif.LOTUS_SEAL,
            palette = RewardPalette.EMERALD_CROWN
        ),
        RewardDesignSpec(
            id = "rw_quarterly_45",
            title = "Sanctuary Temple Pillar",
            subtitle = "Complete 45 classes this quarter to unlock",
            perkReward = "",
            cadence = RewardCadence.QUARTERLY,
            targetSessions = 45,
            motif = RewardMotif.SUNBURST_MANDALA,
            palette = RewardPalette.MIDNIGHT_INDIGO
        ),
        RewardDesignSpec(
            id = "rw_quarterly_60",
            title = "Equinox Diamond Crest",
            subtitle = "Complete 60 classes this quarter to unlock",
            perkReward = "",
            cadence = RewardCadence.QUARTERLY,
            targetSessions = 60,
            motif = RewardMotif.ROYAL_CREST,
            palette = RewardPalette.SAFFRON_GOLD
        ),

        // ANNUALLY (100, 120, 160, 180, and 200 classes)
        RewardDesignSpec(
            id = "rw_annual_100",
            title = "Century Sadhaka Seal",
            subtitle = "Complete 100 classes this year to unlock",
            perkReward = "",
            cadence = RewardCadence.ANNUALLY,
            targetSessions = 100,
            motif = RewardMotif.SUNBURST_MANDALA,
            palette = RewardPalette.EMERALD_CROWN
        ),
        RewardDesignSpec(
            id = "rw_annual_120",
            title = "Sadhana Devotee Wreath",
            subtitle = "Complete 120 classes this year to unlock",
            perkReward = "",
            cadence = RewardCadence.ANNUALLY,
            targetSessions = 120,
            motif = RewardMotif.BOTANICAL_WREATH,
            palette = RewardPalette.SANCTUARY_SAGE
        ),
        RewardDesignSpec(
            id = "rw_annual_160",
            title = "Golden Horizon Mandala",
            subtitle = "Complete 160 classes this year to unlock",
            perkReward = "",
            cadence = RewardCadence.ANNUALLY,
            targetSessions = 160,
            motif = RewardMotif.CRESCENT_GLOW,
            palette = RewardPalette.MIDNIGHT_INDIGO
        ),
        RewardDesignSpec(
            id = "rw_annual_180",
            title = "Sacred Lotus Luminary",
            subtitle = "Complete 180 classes this year to unlock",
            perkReward = "",
            cadence = RewardCadence.ANNUALLY,
            targetSessions = 180,
            motif = RewardMotif.LOTUS_SEAL,
            palette = RewardPalette.TERRACOTTA_ROSE
        ),
        RewardDesignSpec(
            id = "rw_annual_pro_advanced",
            title = "Pro Advanced Practitioner 200+",
            subtitle = "Complete 200 classes this year to unlock",
            perkReward = "",
            cadence = RewardCadence.ANNUALLY,
            targetSessions = 200,
            motif = RewardMotif.ROYAL_CREST,
            palette = RewardPalette.SAFFRON_GOLD
        )
    )

    fun countSessionsForCadence(
        presentDates: List<LocalDate>,
        cadence: RewardCadence,
        referenceDate: LocalDate = LocalDate.now()
    ): Int {
        if (presentDates.isEmpty()) return 0
        return when (cadence) {
            RewardCadence.WEEKLY -> {
                val weekStart = referenceDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val weekEnd = weekStart.plusDays(6)
                presentDates.count { !it.isBefore(weekStart) && !it.isAfter(weekEnd) }
            }
            RewardCadence.MONTHLY -> {
                val m = referenceDate.month
                val y = referenceDate.year
                presentDates.count { it.year == y && it.month == m }
            }
            RewardCadence.QUARTERLY -> {
                val quarter = (referenceDate.monthValue - 1) / 3
                val qStartMonth = quarter * 3 + 1
                val qStart = LocalDate.of(referenceDate.year, qStartMonth, 1)
                val qEnd = qStart.plusMonths(3).minusDays(1)
                presentDates.count { !it.isBefore(qStart) && !it.isAfter(qEnd) }
            }
            RewardCadence.ANNUALLY -> {
                val y = referenceDate.year
                presentDates.count { it.year == y }
            }
        }
    }

    fun evaluateRewards(
        specs: List<RewardDesignSpec>,
        presentDates: List<LocalDate>,
        claimedDatesById: Map<String, String>,
        referenceDate: LocalDate = LocalDate.now()
    ): List<EvaluatedRewardItem> {
        val countsByCadence = RewardCadence.entries.associateWith { cadence ->
            countSessionsForCadence(presentDates, cadence, referenceDate)
        }
        return specs.map { spec ->
            val current = countsByCadence[spec.cadence] ?: 0
            val target = spec.targetSessions.coerceAtLeast(1)
            val fraction = (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
            val unlocked = current >= target
            val claimedDate = claimedDatesById[spec.id]
            EvaluatedRewardItem(
                spec = spec,
                currentCount = current,
                progressFraction = fraction,
                isUnlocked = unlocked,
                isClaimed = claimedDate != null,
                claimedDateLabel = claimedDate,
                sessionsRemaining = (target - current).coerceAtLeast(0)
            )
        }
    }
}

class RewardsPreferencesStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("samyuktha_rewards_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val dateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH)

    fun loadCustomRewards(memberId: String): List<RewardDesignSpec> {
        val key = "custom_rewards_${memberId.ifBlank { "default" }}"
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<RewardDesignSpec>>(raw) }.getOrDefault(emptyList())
    }

    fun saveCustomRewards(memberId: String, rewards: List<RewardDesignSpec>) {
        val key = "custom_rewards_${memberId.ifBlank { "default" }}"
        prefs.edit().putString(key, json.encodeToString(rewards)).apply()
    }

    fun loadClaimedMap(memberId: String): Map<String, String> {
        val key = "claimed_rewards_${memberId.ifBlank { "default" }}"
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrDefault(emptyMap())
    }

    fun markRewardClaimed(memberId: String, rewardId: String, date: LocalDate = LocalDate.now()): Map<String, String> {
        val current = loadClaimedMap(memberId).toMutableMap()
        if (!current.containsKey(rewardId)) {
            current[rewardId] = date.format(dateFormatter)
            val key = "claimed_rewards_${memberId.ifBlank { "default" }}"
            prefs.edit().putString(key, json.encodeToString(current)).apply()
        }
        return current
    }
}
