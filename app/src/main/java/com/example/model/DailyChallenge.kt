package com.example.model

import kotlin.math.abs

/**
 * Daily Survival modifier rotating deterministically from the UTC date key.
 */
enum class DailyModifier(val label: String, val summary: String) {
    LOW_GRAVITY("Low Gravity", "Floaty air juggles and extended jumps"),
    EDGE_HEAT("Edge Heat", "Ring edges burn health rapidly"),
    TURBO_METER("Turbo Meter", "EX and Ultimate charge 1.8x faster"),
    NO_HEALING("No Healing", "Carry exact HP between Survival waves")
}

data class DailyChallengeSpec(
    val dateKey: String,
    val fighterId: String,
    val stageId: String,
    val comboTrialId: String,
    val comboTrialTitle: String,
    val modifier: DailyModifier,
    val targetSurvivalWave: Int = 3
)

data class DailyChallengeProgress(
    val lastCompletedDateKey: String = "",
    val lastComboCompletedDateKey: String = "",
    val lastSurvivalCompletedDateKey: String = "",
    val currentStreak: Int = 0,
    val bestStreak: Int = 0
) {
    fun isComboClearedFor(dateKey: String): Boolean = lastComboCompletedDateKey == dateKey
    fun isSurvivalClearedFor(dateKey: String): Boolean = lastSurvivalCompletedDateKey == dateKey
    fun isFullyClearedFor(dateKey: String): Boolean =
        isComboClearedFor(dateKey) && isSurvivalClearedFor(dateKey)

    fun recordCompletion(
        dateKey: String,
        yesterdayDateKey: String,
        isComboTask: Boolean
    ): DailyChallengeProgress {
        val nextCombo = if (isComboTask) dateKey else lastComboCompletedDateKey
        val nextSurvival = if (!isComboTask) dateKey else lastSurvivalCompletedDateKey
        val alreadyAwardedToday = lastCompletedDateKey == dateKey
        if (alreadyAwardedToday) {
            return copy(
                lastComboCompletedDateKey = nextCombo,
                lastSurvivalCompletedDateKey = nextSurvival
            )
        }
        val nextStreak = if (lastCompletedDateKey == yesterdayDateKey) {
            currentStreak + 1
        } else {
            1
        }
        return copy(
            lastCompletedDateKey = dateKey,
            lastComboCompletedDateKey = nextCombo,
            lastSurvivalCompletedDateKey = nextSurvival,
            currentStreak = nextStreak,
            bestStreak = maxOf(bestStreak, nextStreak)
        )
    }
}

/**
 * Deterministic UTC date-seeded generator for Daily Combo & Survival Challenges.
 * Pure Kotlin/JVM without java.time so it runs safely on API 24+ and JVM tests.
 */
object DailyChallengeCatalog {

    fun utcDateKeyFromEpochMillis(epochMillis: Long): String {
        val totalDays = Math.floorDiv(epochMillis, MILLIS_PER_DAY)
        val (year, month, day) = civilFromDays(totalDays)
        return "%04d-%02d-%02d".format(year, month, day)
    }

    fun previousUtcDateKey(epochMillis: Long): String =
        utcDateKeyFromEpochMillis(epochMillis - MILLIS_PER_DAY)

    fun millisUntilNextUtcReset(epochMillis: Long): Long {
        val elapsedToday = Math.floorMod(epochMillis, MILLIS_PER_DAY)
        return MILLIS_PER_DAY - elapsedToday
    }

    fun formatCountdown(millisRemaining: Long): String {
        val safeSec = (millisRemaining / 1000L).coerceAtLeast(0L)
        val h = safeSec / 3600L
        val m = (safeSec % 3600L) / 60L
        return "%02dh %02dm".format(h, m)
    }

    fun specForDateKey(dateKey: String): DailyChallengeSpec {
        val seed = stableHash(dateKey)
        val fighters = FighterCatalog.fighters
        val stages = StageCatalog.stages
        val fighter = fighters[abs(seed) % fighters.size]
        val stage = stages[abs(seed * 31 + 7) % stages.size]
        val trials = ComboTrialsCatalog.trialsFor(fighter)
        val trial = trials[abs(seed * 17 + 3) % trials.size]
        val modifiers = DailyModifier.entries
        val modifier = modifiers[abs(seed * 13 + 5) % modifiers.size]
        val targetWave = 3 + (abs(seed * 19 + 11) % 2) // Wave 3 or 4
        return DailyChallengeSpec(
            dateKey = dateKey,
            fighterId = fighter.id,
            stageId = stage.id,
            comboTrialId = trial.id,
            comboTrialTitle = trial.title,
            modifier = modifier,
            targetSurvivalWave = targetWave
        )
    }

    fun specForEpochMillis(epochMillis: Long): DailyChallengeSpec =
        specForDateKey(utcDateKeyFromEpochMillis(epochMillis))

    private fun stableHash(input: String): Int {
        var h = 1125899907L
        for (ch in input) {
            h = (h * 31L + ch.code.toLong()) and 0x7FFFFFFFL
        }
        return h.toInt()
    }

    /** Howard Hinnant's civil-from-days algorithm (Gregorian UTC calendar, API 24+ safe). */
    private fun civilFromDays(daysSinceEpoch: Long): Triple<Int, Int, Int> {
        val z = daysSinceEpoch + 719468L
        val era = (if (z >= 0) z else z - 146096L) / 146097L
        val doe = z - era * 146097L
        val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
        val y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = doy - (153L * mp + 2L) / 5L + 1L
        val m = mp + (if (mp < 10L) 3L else -9L)
        val year = y + (if (m <= 2L) 1L else 0L)
        return Triple(year.toInt(), m.toInt(), d.toInt())
    }

    private const val MILLIS_PER_DAY = 86_400_000L
}
