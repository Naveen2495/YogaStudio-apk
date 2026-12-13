package com.samyukthayoga.studio.ui.screens.progress

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.samyukthayoga.studio.data.model.RewardPalette
import org.json.JSONArray
import org.json.JSONObject
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sqrt

enum class CardRarity(
    val id: String,
    val label: String,
    val classesNeeded: Int,
    val xp: Int,
    val borderStart: Color,
    val borderEnd: Color
) {
    COMMON(
        id = "COMMON",
        label = "Common",
        classesNeeded = 2,
        xp = 50,
        borderStart = Color(0xFFD9A072),
        borderEnd = Color(0xFF9A5B35)
    ),
    RARE(
        id = "RARE",
        label = "Rare",
        classesNeeded = 3,
        xp = 100,
        borderStart = Color(0xFF6FE3D1),
        borderEnd = Color(0xFF1F7F73)
    ),
    EPIC(
        id = "EPIC",
        label = "Epic",
        classesNeeded = 4,
        xp = 200,
        borderStart = Color(0xFFB9A3FF),
        borderEnd = Color(0xFF5B3FC4)
    ),
    LEGENDARY(
        id = "LEGENDARY",
        label = "Legendary",
        classesNeeded = 5,
        xp = 400,
        borderStart = Color(0xFFFFE394),
        borderEnd = Color(0xFFC58A12)
    );

    companion object {
        fun fromId(raw: String): CardRarity? = entries.firstOrNull { it.id == raw }
    }
}

enum class WeeklyCardState {
    LOCKED,
    READY,
    CLAIMED
}

@Immutable
data class WeeklyThemeSpec(
    val name: String,
    val tagline: String,
    val palette: RewardPalette,
    val poses: List<String>
)

@Immutable
data class WeeklyCardItem(
    val id: String,
    val weekIndex: Int,
    val rarity: CardRarity,
    val poseId: String,
    val englishName: String,
    val sanskritName: String,
    val flip: Boolean,
    val cardNumber: Int,
    val unlocked: Boolean,
    val claimedOn: String?,
    val state: WeeklyCardState,
    val remaining: Int
)

@Immutable
data class WeeklyDropSet(
    val weekIndex: Int,
    val theme: WeeklyThemeSpec,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val dateRangeLabel: String,
    val classCount: Int,
    val cards: List<WeeklyCardItem>
) {
    val readyCount: Int get() = cards.count { it.state == WeeklyCardState.READY }
    val nextLockedCard: WeeklyCardItem? get() = cards.firstOrNull { !it.unlocked }
}

enum class ProgressQuestId(val wire: String) {
    STUDIO("studio"),
    FLAME("flame"),
    BREATH("breath"),
    CALM("calm")
}

@Immutable
data class ProgressQuestSpec(
    val id: ProgressQuestId,
    val title: String,
    val description: String,
    val target: Int,
    val xp: Int
)

@Immutable
data class EvaluatedQuest(
    val spec: ProgressQuestSpec,
    val claimKey: String,
    val current: Int,
    val isDone: Boolean,
    val isClaimed: Boolean
) {
    val fraction: Float
        get() = (current.toFloat() / spec.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

@Immutable
data class ProgressPlayerStats(
    val xp: Int,
    val level: Int,
    val floorXp: Int,
    val nextXp: Int,
    val levelFraction: Float,
    val cardsCollected: Int,
    val rankTitle: String
)

object ProgressEngine {
    // Monday, Jan 1, 2024 — week 0 epoch matching the HTML spec
    private val EPOCH_MONDAY: LocalDate = LocalDate.of(2024, 1, 1)
    private val SHORT_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

    val RANKS: List<String> = listOf(
        "Seeker", "Initiate", "Sadhaka", "Practitioner", "Adept",
        "Yogi", "Guardian", "Sage", "Master", "Luminary"
    )

    val THEMES: List<WeeklyThemeSpec> = listOf(
        WeeklyThemeSpec("Warrior Week", "Stand strong and hold the line.", RewardPalette.TERRACOTTA_ROSE, listOf("mountain", "warrior2", "warrior3", "splits")),
        WeeklyThemeSpec("Moon Week", "Soften, slow down, and glow.", RewardPalette.MIDNIGHT_INDIGO, listOf("child", "halfmoon", "dancer", "wheel")),
        WeeklyThemeSpec("Lotus Week", "Bloom through the mud.", RewardPalette.EMERALD_CROWN, listOf("easy", "triangle", "lotus", "headstand")),
        WeeklyThemeSpec("Sun Week", "Rise with the first light.", RewardPalette.SAFFRON_GOLD, listOf("downdog", "warrior1", "sideplank", "handstand")),
        WeeklyThemeSpec("Forest Week", "Root deep, reach high.", RewardPalette.SANCTUARY_SAGE, listOf("tree", "chair", "crow", "handstand")),
        WeeklyThemeSpec("Ocean Week", "Breathe like the tide.", RewardPalette.EMERALD_CROWN, listOf("cobra", "boat", "camel", "wheel")),
        WeeklyThemeSpec("Mountain Week", "Be steady. Be the summit.", RewardPalette.MIDNIGHT_INDIGO, listOf("bridge", "lowlunge", "warrior3", "headstand")),
        WeeklyThemeSpec("Flow Week", "Move like water.", RewardPalette.TERRACOTTA_ROSE, listOf("fold", "sideangle", "sideplank", "splits")),
        WeeklyThemeSpec("Balance Week", "Find your still point.", RewardPalette.SAFFRON_GOLD, listOf("tree", "halfmoon", "dancer", "handstand")),
        WeeklyThemeSpec("Stillness Week", "Silence is a practice too.", RewardPalette.SANCTUARY_SAGE, listOf("shava", "bridge", "lotus", "headstand")),
        WeeklyThemeSpec("Fire Week", "Ignite your inner heat.", RewardPalette.TERRACOTTA_ROSE, listOf("downdog", "chair", "boat", "wheel")),
        WeeklyThemeSpec("Cosmos Week", "Expand beyond the mat.", RewardPalette.MIDNIGHT_INDIGO, listOf("easy", "triangle", "crow", "handstand"))
    )

    val QUESTS: List<ProgressQuestSpec> = listOf(
        ProgressQuestSpec(ProgressQuestId.STUDIO, "Studio Regular", "Attend 3 classes this week", 3, 120),
        ProgressQuestSpec(ProgressQuestId.FLAME, "Flame Keeper", "Hold a 3-day practice streak", 3, 100),
        ProgressQuestSpec(ProgressQuestId.BREATH, "Breath Keeper", "Finish 2 breathing sessions", 2, 80),
        ProgressQuestSpec(ProgressQuestId.CALM, "Calm Mind", "Log 1 mindfulness practice", 1, 60)
    )

    fun weekIndex(date: LocalDate): Int {
        val days = ChronoUnit.DAYS.between(EPOCH_MONDAY, date)
        return Math.floorDiv(days, 7L).toInt()
    }

    fun weekStart(weekIdx: Int): LocalDate = EPOCH_MONDAY.plusDays(weekIdx * 7L)

    fun resolveJoinWeekIndex(
        joinDate: LocalDate?,
        firstPresentDate: LocalDate?,
        today: LocalDate = LocalDate.now()
    ): Int {
        val anchor = (joinDate ?: firstPresentDate ?: today).let { d ->
            if (d.isAfter(today)) today else d
        }
        return min(weekIndex(anchor), weekIndex(today))
    }

    fun memberWeekNumber(weekIdx: Int, joinWeekIdx: Int): Int =
        (weekIdx - joinWeekIdx + 1).coerceAtLeast(1)

    fun themeForWeek(weekIdx: Int): WeeklyThemeSpec {
        val mod = ((weekIdx % THEMES.size) + THEMES.size) % THEMES.size
        return THEMES[mod]
    }

    fun formatShortDate(date: LocalDate): String = date.format(SHORT_DATE_FMT)

    fun buildWeek(
        presentDatesAsc: List<LocalDate>,
        claimedMap: Map<String, String>,
        weekIdx: Int
    ): WeeklyDropSet {
        val theme = themeForWeek(weekIdx)
        val start = weekStart(weekIdx)
        val end = start.plusDays(6)
        val count = presentDatesAsc.count { !it.isBefore(start) && !it.isAfter(end) }
        val cards = CardRarity.entries.mapIndexed { i, rarity ->
            val id = "wkc_${weekIdx}_${rarity.id}"
            val poseId = theme.poses[i]
            val poseDef = YogaPoseCatalog.get(poseId)
            val claimedOn = claimedMap[id]
            val unlocked = count >= rarity.classesNeeded
            val state = when {
                claimedOn != null -> WeeklyCardState.CLAIMED
                unlocked -> WeeklyCardState.READY
                else -> WeeklyCardState.LOCKED
            }
            WeeklyCardItem(
                id = id,
                weekIndex = weekIdx,
                rarity = rarity,
                poseId = poseId,
                englishName = poseDef.englishName,
                sanskritName = poseDef.sanskritName,
                flip = !poseDef.isFrontView && ((weekIdx + i) % 2 == 1),
                cardNumber = i + 1,
                unlocked = unlocked,
                claimedOn = claimedOn,
                state = state,
                remaining = (rarity.classesNeeded - count).coerceAtLeast(0)
            )
        }
        return WeeklyDropSet(
            weekIndex = weekIdx,
            theme = theme,
            startDate = start,
            endDate = end,
            dateRangeLabel = "${formatShortDate(start)} – ${formatShortDate(end)}",
            classCount = count,
            cards = cards
        )
    }

    fun xpForClaimKey(key: String): Int {
        if (key.startsWith("wkc_")) {
            val rarity = CardRarity.entries.firstOrNull { key.endsWith("_${it.id}") }
            return rarity?.xp ?: 0
        }
        if (key.startsWith("wkq_")) {
            val quest = QUESTS.firstOrNull { key.endsWith("_${it.id.wire}") }
            return quest?.xp ?: 0
        }
        return 150 // classic trophies
    }

    fun computeStats(
        presentCount: Int,
        longestStreak: Int,
        claimedMap: Map<String, String>
    ): ProgressPlayerStats {
        // Points (XP) are added strictly when the user manually collects cards or claims quests.
        var xp = 0
        var collected = 0
        for (k in claimedMap.keys) {
            xp += xpForClaimKey(k)
            if (k.startsWith("wkc_")) collected++
        }
        val level = min(50, floor(sqrt(xp.toDouble() / 150.0)).toInt() + 1)
        val floorXp = 150 * (level - 1) * (level - 1)
        val nextXp = 150 * level * level
        val span = (nextXp - floorXp).coerceAtLeast(1)
        val frac = ((xp - floorXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        val rankIdx = min(RANKS.lastIndex, floor((level - 1) / 1.5).toInt()).coerceAtLeast(0)
        return ProgressPlayerStats(
            xp = xp,
            level = level,
            floorXp = floorXp,
            nextXp = nextXp,
            levelFraction = frac,
            cardsCollected = collected,
            rankTitle = RANKS[rankIdx]
        )
    }

    fun evaluateQuests(
        currentWeek: WeeklyDropSet,
        currentStreak: Int,
        breathSessionsThisWeek: Int,
        mindfulLogsThisWeek: Int,
        claimedMap: Map<String, String>
    ): List<EvaluatedQuest> {
        return QUESTS.map { q ->
            val raw = when (q.id) {
                ProgressQuestId.STUDIO -> currentWeek.classCount
                ProgressQuestId.FLAME -> currentStreak
                ProgressQuestId.BREATH -> breathSessionsThisWeek
                ProgressQuestId.CALM -> mindfulLogsThisWeek
            }
            val cur = raw.coerceIn(0, q.target)
            val key = "wkq_${currentWeek.weekIndex}_${q.id.wire}"
            EvaluatedQuest(
                spec = q,
                claimKey = key,
                current = cur,
                isDone = cur >= q.target,
                isClaimed = claimedMap.containsKey(key)
            )
        }
    }

    fun nextDropCountdownLabel(currentWeekIdx: Int, now: LocalDateTime = LocalDateTime.now()): String {
        val nextMondayStart = weekStart(currentWeekIdx + 1).atStartOfDay()
        val diff = Duration.between(now, nextMondayStart)
        if (diff.isZero || diff.isNegative) return "now"
        val days = diff.toDays()
        val hours = diff.toHours() % 24
        val mins = diff.toMinutes() % 60
        return if (days > 0) "${days}d ${hours}h" else "${hours}h ${mins}m"
    }

    fun loadWeeklyWellnessCounts(context: Context, weekStart: LocalDate): Pair<Int, Int> {
        val appCtx = context.applicationContext
        val weekKeys = HashSet<String>(7)
        for (i in 0..6) {
            weekKeys.add(weekStart.plusDays(i.toLong()).toString())
        }

        // Read real breathing history persisted by BreathingSessionManager
        var breathCount = 0
        runCatching {
            val prefs = appCtx.getSharedPreferences("samyuktha_breathing_history_real_v1", Context.MODE_PRIVATE)
            val raw = prefs.getString("breathing_calendar_practice_v1", null)
            if (!raw.isNullOrBlank()) {
                val root = JSONObject(raw)
                for (k in weekKeys) {
                    val obj = root.optJSONObject(k) ?: continue
                    val sessions = obj.optInt("sessions", 0).coerceAtLeast(0)
                    val minutes = obj.optInt("minutes", 0).coerceAtLeast(0)
                    breathCount += if (sessions > 0) sessions else if (minutes > 0) 1 else 0
                }
            }
        }

        // Read real mindfulness logs persisted by MindfulnessSessionManager
        var mindfulCount = 0
        runCatching {
            val prefs = appCtx.getSharedPreferences("samyuktha_mindfulness_history_v1", Context.MODE_PRIVATE)
            val raw = prefs.getString("mindfulness_logs_v1", null)
            if (!raw.isNullOrBlank()) {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val dk = obj.optString("dateKey", "")
                    if (dk in weekKeys) mindfulCount++
                }
            }
        }

        return breathCount to mindfulCount
    }
}
