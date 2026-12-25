package com.example.model

/**
 * Pure-JVM per-fighter mastery progression model.
 * Awards XP after real matches (never Training), converts XP to levels and named ranks,
 * and syncs monotonically via DataStore and Cloud Profile.
 */
enum class FighterMasteryRank(val label: String, val minLevel: Int, val colorHex: Long) {
    ROOKIE("ROOKIE", 1, 0xFF94A3B8L),
    CONTENDER("CONTENDER", 3, 0xFF38BDF8L),
    VETERAN("VETERAN", 6, 0xFF34D399L),
    MASTER("MASTER", 10, 0xFFF59E0BL),
    GRANDMASTER("GRANDMASTER", 15, 0xFFC084FCL)
}

data class FighterMasteryInfo(
    val xp: Int,
    val level: Int,
    val rank: FighterMasteryRank,
    val xpIntoLevel: Int,
    val xpForNextLevel: Int
) {
    val progressFraction: Float
        get() = if (xpForNextLevel <= 0) 1f else (xpIntoLevel.toFloat() / xpForNextLevel.toFloat()).coerceIn(0f, 1f)
}

object FighterMasteryCatalog {
    const val MAX_XP_PER_FIGHTER = 500_000
    const val MAX_LEVEL = 50

    /** XP required to advance from [level] to [level + 1]. Smooth escalating curve. */
    fun xpRequiredForLevel(level: Int): Int {
        val safe = level.coerceAtLeast(1)
        return 120 + (safe - 1) * 65
    }

    fun rankForLevel(level: Int): FighterMasteryRank = when {
        level >= FighterMasteryRank.GRANDMASTER.minLevel -> FighterMasteryRank.GRANDMASTER
        level >= FighterMasteryRank.MASTER.minLevel -> FighterMasteryRank.MASTER
        level >= FighterMasteryRank.VETERAN.minLevel -> FighterMasteryRank.VETERAN
        level >= FighterMasteryRank.CONTENDER.minLevel -> FighterMasteryRank.CONTENDER
        else -> FighterMasteryRank.ROOKIE
    }

    fun computeMastery(rawXp: Int): FighterMasteryInfo {
        var remaining = rawXp.coerceIn(0, MAX_XP_PER_FIGHTER)
        var level = 1
        var req = xpRequiredForLevel(level)
        while (level < MAX_LEVEL && remaining >= req) {
            remaining -= req
            level++
            req = xpRequiredForLevel(level)
        }
        return FighterMasteryInfo(
            xp = rawXp.coerceIn(0, MAX_XP_PER_FIGHTER),
            level = level,
            rank = rankForLevel(level),
            xpIntoLevel = if (level >= MAX_LEVEL) req else remaining,
            xpForNextLevel = req
        )
    }

    fun xpAwardForMatch(
        won: Boolean,
        maxCombo: Int,
        perfectBlocks: Int,
        gameMode: GameMode
    ): Int {
        if (gameMode == GameMode.TRAINING) return 0
        val base = if (won) 95 else 40
        val modeBonus = when (gameMode) {
            GameMode.TOURNAMENT -> if (won) 45 else 15
            GameMode.CHALLENGE_TOWER -> if (won) 40 else 10
            GameMode.ARCADE -> if (won) 30 else 10
            GameMode.SURVIVAL -> if (won) 25 else 5
            GameMode.VERSUS -> 0
            GameMode.TRAINING -> 0
        }
        val comboBonus = maxCombo.coerceIn(0, 15) * 6
        val parryBonus = perfectBlocks.coerceIn(0, 10) * 8
        return (base + modeBonus + comboBonus + parryBonus).coerceIn(10, 400)
    }
}
