package com.samyukthayoga.studio.ui.screens.memberportal

import android.app.Application
import com.google.common.truth.Truth.assertThat
import com.samyukthayoga.studio.data.model.AttendanceEntity
import com.samyukthayoga.studio.data.model.AttendanceStatus
import com.samyukthayoga.studio.data.model.IntensityZone
import com.samyukthayoga.studio.data.model.MilestoneStageStatus
import com.samyukthayoga.studio.data.model.MilestoneSystem
import com.samyukthayoga.studio.data.repository.StudioRepository
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MemberPortalAnalyticsTest {

    @Test
    fun evaluateJourney_tracksCompletedCurrentUpcomingAndDdMmYyyyDates() {
        val baseDate = LocalDate.of(2026, 9, 1)
        val fifteenSessions = (0L until 15L).map { baseDate.plusDays(it * 2) }

        val nodes = MilestoneSystem.evaluateJourney(
            sortedAttendanceDatesAsc = fifteenSessions,
            formatDate = StudioRepository::formatDisplayDate
        )

        assertThat(nodes).hasSize(7)
        // Stage 1 (1 class) -> completed on 01-09-2026
        assertThat(nodes[0].title).isEqualTo("Yoga Beginner")
        assertThat(nodes[0].status).isEqualTo(MilestoneStageStatus.COMPLETED)
        assertThat(nodes[0].achievementDate).isEqualTo("01-09-2026")

        // Stage 2 (10 classes) -> completed on 10th session (baseDate + 18 days = 19-09-2026)
        assertThat(nodes[1].title).isEqualTo("Consistency Builder")
        assertThat(nodes[1].status).isEqualTo(MilestoneStageStatus.COMPLETED)
        assertThat(nodes[1].achievementDate).isEqualTo("19-09-2026")

        // Stage 3 (25 classes) -> current stage with 5/15 progress = 1/3
        assertThat(nodes[2].title).isEqualTo("Mindful Practitioner")
        assertThat(nodes[2].status).isEqualTo(MilestoneStageStatus.CURRENT)
        assertThat(nodes[2].classesRemaining).isEqualTo(10)
        assertThat(nodes[2].progressFraction).isWithin(0.01f).of(5f / 15f)

        // Stage 4..7 -> upcoming, ending at Pro Advanced Practitioner (200)
        assertThat(nodes[3].status).isEqualTo(MilestoneStageStatus.UPCOMING)
        assertThat(nodes[4].status).isEqualTo(MilestoneStageStatus.UPCOMING)
        assertThat(nodes[5].status).isEqualTo(MilestoneStageStatus.UPCOMING)
        assertThat(nodes[6].status).isEqualTo(MilestoneStageStatus.UPCOMING)
        assertThat(nodes[6].title).isEqualTo("Pro Advanced Practitioner")
        assertThat(nodes[6].targetCount).isEqualTo(200)
    }

    @Test
    fun evaluateJourney_handlesZeroAndTwoHundredPlusSessions() {
        val emptyNodes = MilestoneSystem.evaluateJourney(emptyList(), StudioRepository::formatDisplayDate)
        assertThat(emptyNodes.first().status).isEqualTo(MilestoneStageStatus.CURRENT)
        assertThat(emptyNodes.drop(1).all { it.status == MilestoneStageStatus.UPCOMING }).isTrue()

        val hundredSessions = (0L until 105L).map { LocalDate.of(2026, 1, 1).plusDays(it) }
        val midNodes = MilestoneSystem.evaluateJourney(hundredSessions, StudioRepository::formatDisplayDate)
        assertThat(midNodes[5].title).isEqualTo("Advanced Practitioner")
        assertThat(midNodes[5].status).isEqualTo(MilestoneStageStatus.COMPLETED)
        assertThat(midNodes[6].title).isEqualTo("Pro Advanced Practitioner")
        assertThat(midNodes[6].status).isEqualTo(MilestoneStageStatus.CURRENT)
        assertThat(midNodes[6].classesRemaining).isEqualTo(95)

        val twoHundredFiveSessions = (0L until 205L).map { LocalDate.of(2026, 1, 1).plusDays(it) }
        val fullNodes = MilestoneSystem.evaluateJourney(twoHundredFiveSessions, StudioRepository::formatDisplayDate)
        assertThat(fullNodes.all { it.status == MilestoneStageStatus.COMPLETED }).isTrue()
        assertThat(fullNodes.last().title).isEqualTo("Pro Advanced Practitioner")
        assertThat(fullNodes.last().achievementDate).isEqualTo("19-07-2026")
    }

    @Test
    fun resolveDateStatuses_prioritizesPresentOverPostponedAndCancelled() {
        val logs = listOf(
            AttendanceEntity(id = "a1", date = "2026-11-10", status = "Cancelled"),
            AttendanceEntity(id = "a2", date = "2026-11-11", status = "Postponed"),
            AttendanceEntity(id = "a3", date = "2026-11-12", status = "Cancelled"),
            AttendanceEntity(id = "a4", date = "2026-11-12", status = "Present"),
            AttendanceEntity(id = "a5", date = "2026-11-13", status = "Rescheduled")
        )
        val resolved = MemberPortalViewModel.resolveDateStatuses(logs)
        assertThat(resolved[LocalDate.of(2026, 11, 10)]).isEqualTo(AttendanceStatus.CANCELLED)
        assertThat(resolved[LocalDate.of(2026, 11, 11)]).isEqualTo(AttendanceStatus.POSTPONED)
        assertThat(resolved[LocalDate.of(2026, 11, 12)]).isEqualTo(AttendanceStatus.PRESENT)
        assertThat(resolved[LocalDate.of(2026, 11, 13)]).isEqualTo(AttendanceStatus.POSTPONED)
    }

    @Test
    fun evaluateIntensity_mapsScoresToAllFourZones() {
        val gentle = MilestoneSystem.evaluateIntensity(0, 0, 0, 0, 0, 0)
        assertThat(gentle.score).isEqualTo(0)
        assertThat(gentle.zone).isEqualTo(IntensityZone.GENTLE)

        val balanced = MilestoneSystem.evaluateIntensity(12, 8, 2, 8, 2, 4)
        assertThat(balanced.zone).isEqualTo(IntensityZone.BALANCED)

        val active = MilestoneSystem.evaluateIntensity(40, 14, 4, 14, 7, 10)
        assertThat(active.zone).isEqualTo(IntensityZone.ACTIVE)

        val deep = MilestoneSystem.evaluateIntensity(120, 20, 6, 20, 21, 30)
        assertThat(deep.score).isEqualTo(100)
        assertThat(deep.zone).isEqualTo(IntensityZone.DEEP)
    }

    @Test
    fun computeStreaksAndPeriodStats_calculatesWeeklyMonthlyQuarterlyAccurately() {
        val today = LocalDate.of(2026, 11, 22)
        val dates = listOf(
            LocalDate.of(2026, 9, 10),
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 10, 2),
            LocalDate.of(2026, 10, 3),
            LocalDate.of(2026, 10, 4),
            LocalDate.of(2026, 11, 18),
            LocalDate.of(2026, 11, 20),
            LocalDate.of(2026, 11, 21),
            LocalDate.of(2026, 11, 22)
        )

        val activeStreak = MemberPortalViewModel.computeActiveStreak(dates.toSet(), today)
        val longestStreak = MemberPortalViewModel.computeLongestStreak(dates.distinct().sorted())
        assertThat(activeStreak).isEqualTo(3)
        assertThat(longestStreak).isEqualTo(4)

        val weekly = MemberPortalViewModel.buildPeriodStats(
            period = PortalAttendancePeriod.WEEKLY,
            today = today,
            parsedDatesAsc = dates,
            overallLongestStreak = longestStreak
        )
        assertThat(weekly.points).hasSize(7)
        assertThat(weekly.attendedSessions).isEqualTo(4)
        assertThat(weekly.missedSessions).isEqualTo(1)
        assertThat(weekly.attendancePercent).isEqualTo(80)

        val monthly = MemberPortalViewModel.buildPeriodStats(
            period = PortalAttendancePeriod.MONTHLY,
            today = today,
            parsedDatesAsc = dates,
            overallLongestStreak = longestStreak
        )
        assertThat(monthly.points).hasSize(4)
        assertThat(monthly.attendedSessions).isEqualTo(4)

        val quarterly = MemberPortalViewModel.buildPeriodStats(
            period = PortalAttendancePeriod.QUARTERLY,
            today = today,
            parsedDatesAsc = dates,
            overallLongestStreak = longestStreak
        )
        assertThat(quarterly.points).hasSize(3)
        assertThat(quarterly.attendedSessions).isEqualTo(9)
    }

    @Test
    fun calendarMonthsAndGridCells_includePreviousMonthsWithFixedSixRows() {
        val today = LocalDate.of(2026, 11, 28)
        val oldDate = LocalDate.of(2025, 6, 15)
        val months = buildCalendarMonthsList(today = today, attendedDatesSet = setOf(oldDate))
        assertThat(months.first()).isEqualTo(java.time.YearMonth.of(2025, 6))
        assertThat(months.last()).isEqualTo(java.time.YearMonth.of(2026, 11))
        assertThat(months).hasSize(18)

        val defaultMonths = buildCalendarMonthsList(today = today, attendedDatesSet = emptySet())
        assertThat(defaultMonths).hasSize(12)
        assertThat(defaultMonths.first()).isEqualTo(java.time.YearMonth.of(2025, 12))
        assertThat(defaultMonths.last()).isEqualTo(java.time.YearMonth.of(2026, 11))

        val novCells = buildMonthGridCells(java.time.YearMonth.of(2026, 11))
        assertThat(novCells).hasSize(42)
        // Nov 1, 2026 is Sunday -> 6 leading nulls (Mon..Sat) then 30 days
        assertThat(novCells.take(6).all { it == null }).isTrue()
        assertThat(novCells[6]).isEqualTo(LocalDate.of(2026, 11, 1))
        assertThat(novCells[35]).isEqualTo(LocalDate.of(2026, 11, 30))
        assertThat(novCells.drop(36).all { it == null }).isTrue()
    }
}
