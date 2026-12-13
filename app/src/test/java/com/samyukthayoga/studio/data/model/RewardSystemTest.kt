package com.samyukthayoga.studio.data.model

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RewardSystemTest {

    @Test
    fun countSessionsForCadence_calculatesWeeklyMonthlyQuarterlyAndAnnually() {
        val refDate = LocalDate.of(2026, 11, 25) // Wednesday, Q4 2026
        val dates = listOf(
            // Same week (Mon Nov 23 .. Sun Nov 29) -> 3 sessions
            LocalDate.of(2026, 11, 23),
            LocalDate.of(2026, 11, 24),
            LocalDate.of(2026, 11, 25),
            // Earlier in Nov 2026 -> +2 monthly (5 total in Nov)
            LocalDate.of(2026, 11, 5),
            LocalDate.of(2026, 11, 12),
            // Oct 2026 (same Q4) -> +2 quarterly (7 total in Q4)
            LocalDate.of(2026, 10, 10),
            LocalDate.of(2026, 10, 20),
            // Aug 2026 (same year 2026) -> +2 annually (9 total in 2026)
            LocalDate.of(2026, 8, 1),
            LocalDate.of(2026, 8, 15),
            // Prior year 2025 -> excluded from all current-period buckets
            LocalDate.of(2025, 12, 20)
        )

        assertThat(RewardSystem.countSessionsForCadence(dates, RewardCadence.WEEKLY, refDate)).isEqualTo(3)
        assertThat(RewardSystem.countSessionsForCadence(dates, RewardCadence.MONTHLY, refDate)).isEqualTo(5)
        assertThat(RewardSystem.countSessionsForCadence(dates, RewardCadence.QUARTERLY, refDate)).isEqualTo(7)
        assertThat(RewardSystem.countSessionsForCadence(dates, RewardCadence.ANNUALLY, refDate)).isEqualTo(9)
    }

    @Test
    fun evaluateRewards_tracksDefaultCustomAndProAdvanced200() {
        val refDate = LocalDate.of(2026, 12, 1)
        val presentDates = (0L until 205L).map { LocalDate.of(2026, 1, 1).plusDays(it) }
        val customSpec = RewardDesignSpec(
            id = "custom_q4_test",
            title = "Custom Gratitude Seal",
            subtitle = "Practice mindfully",
            perkReward = "Herbal Tea",
            cadence = RewardCadence.QUARTERLY,
            targetSessions = 10,
            motif = RewardMotif.LOTUS_SEAL,
            palette = RewardPalette.TERRACOTTA_ROSE,
            isCustom = true
        )

        val evaluated = RewardSystem.evaluateRewards(
            specs = RewardSystem.DEFAULT_REWARDS + customSpec,
            presentDates = presentDates,
            claimedDatesById = mapOf("rw_annual_pro_advanced" to "01-12-2026"),
            referenceDate = refDate
        )

        val pro200 = evaluated.first { it.spec.id == "rw_annual_pro_advanced" }
        assertThat(pro200.isUnlocked).isTrue()
        assertThat(pro200.isClaimed).isTrue()
        assertThat(pro200.claimedDateLabel).isEqualTo("01-12-2026")
        assertThat(pro200.sessionsRemaining).isEqualTo(0)

        val customEvaluated = evaluated.first { it.spec.id == "custom_q4_test" }
        assertThat(customEvaluated.currentCount).isEqualTo(0) // All 205 sessions were Jan..Jul (Q1..Q3)
        assertThat(customEvaluated.isUnlocked).isFalse()
        assertThat(customEvaluated.sessionsRemaining).isEqualTo(10)
    }

    @Test
    fun rewardsPreferencesStore_persistsCustomRewardsAndClaimsPerMember() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val store = RewardsPreferencesStore(context)
        val spec = RewardDesignSpec(
            id = "custom_1",
            title = "Morning Crown",
            subtitle = "5 Weekly Sessions",
            perkReward = "Guided Meditation",
            cadence = RewardCadence.WEEKLY,
            targetSessions = 5,
            motif = RewardMotif.ROYAL_CREST,
            palette = RewardPalette.SAFFRON_GOLD,
            isCustom = true
        )

        store.saveCustomRewards("member_42", listOf(spec))
        val loaded = store.loadCustomRewards("member_42")
        assertThat(loaded).hasSize(1)
        assertThat(loaded.first().title).isEqualTo("Morning Crown")
        assertThat(loaded.first().motif).isEqualTo(RewardMotif.ROYAL_CREST)
        assertThat(loaded.first().palette).isEqualTo(RewardPalette.SAFFRON_GOLD)

        val claimMap = store.markRewardClaimed("member_42", "custom_1", LocalDate.of(2026, 12, 1))
        assertThat(claimMap["custom_1"]).isEqualTo("01-12-2026")
        assertThat(store.loadClaimedMap("member_42")["custom_1"]).isEqualTo("01-12-2026")
    }

    @Test
    fun allCadenceRewards_matchConfiguredTargetsAndUnlockCopy() {
        val weekly = RewardSystem.DEFAULT_REWARDS.filter { it.cadence == RewardCadence.WEEKLY }
        assertThat(weekly.map { it.targetSessions }).containsExactly(2, 3, 4, 5).inOrder()
        weekly.forEach { spec ->
            assertThat(spec.subtitle).isEqualTo("Complete ${spec.targetSessions} classes this week to unlock")
        }

        val monthly = RewardSystem.DEFAULT_REWARDS.filter { it.cadence == RewardCadence.MONTHLY }
        assertThat(monthly.map { it.targetSessions }).containsExactly(8, 12, 16, 18, 20).inOrder()
        monthly.forEach { spec ->
            assertThat(spec.subtitle).isEqualTo("Complete ${spec.targetSessions} classes this month to unlock")
        }

        val quarterly = RewardSystem.DEFAULT_REWARDS.filter { it.cadence == RewardCadence.QUARTERLY }
        assertThat(quarterly.map { it.targetSessions }).containsExactly(24, 30, 45, 60).inOrder()
        quarterly.forEach { spec ->
            assertThat(spec.subtitle).isEqualTo("Complete ${spec.targetSessions} classes this quarter to unlock")
        }

        val annually = RewardSystem.DEFAULT_REWARDS.filter { it.cadence == RewardCadence.ANNUALLY }
        assertThat(annually.map { it.targetSessions }).containsExactly(100, 120, 160, 180, 200).inOrder()
        annually.forEach { spec ->
            assertThat(spec.subtitle).isEqualTo("Complete ${spec.targetSessions} classes this year to unlock")
        }
    }
}
