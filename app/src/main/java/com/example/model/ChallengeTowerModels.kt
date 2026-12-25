package com.example.model

/**
 * Pure-JVM Challenge Tower domain model and 10-floor escalating ladder catalog.
 * Each floor applies deterministic mutators via the existing CustomMatchRuleset / MatchModifier engine.
 */
data class TowerFloorSpec(
    val floor: Int,
    val title: String,
    val subtitle: String,
    val opponentId: String,
    val stageId: String,
    val difficulty: Difficulty,
    val modifiers: Set<MatchModifier> = emptySet(),
    val damageScale: Float = 1.0f,
    val startingMeter: Float = 0f,
    val roundsToWin: Int = 2,
    val timerSeconds: Int = 99
) {
    fun toRuleset(): CustomMatchRuleset = CustomMatchRuleset(
        roundsToWin = roundsToWin.coerceIn(1, 3),
        roundTimerSec = timerSeconds.coerceIn(0, 99),
        startingMeter = startingMeter.coerceIn(0f, 100f),
        damageScale = damageScale.coerceIn(0.75f, 1.50f),
        modifiers = modifiers
    )

    val masteryXpBonus: Int
        get() = 80 + floor * 15
}

object ChallengeTowerCatalog {
    const val MAX_STARS_PER_FLOOR = 3
    val TOTAL_MAX_STARS: Int get() = floors.size * MAX_STARS_PER_FLOOR

    val floors: List<TowerFloorSpec> = listOf(
        TowerFloorSpec(
            floor = 1,
            title = "Initiation Spar",
            subtitle = "Warm-up duel with full fundamentals",
            opponentId = "rook",
            stageId = "neon_rooftop",
            difficulty = Difficulty.EASY,
            roundsToWin = 1
        ),
        TowerFloorSpec(
            floor = 2,
            title = "Windrunner Trial",
            subtitle = "Turbo speed kicks & brisk tempo",
            opponentId = "lyn",
            stageId = "sky_dojo",
            difficulty = Difficulty.EASY,
            modifiers = setOf(MatchModifier.TURBO_SPEED),
            roundsToWin = 1
        ),
        TowerFloorSpec(
            floor = 3,
            title = "Orbital Drift",
            subtitle = "Low gravity aerial juggles",
            opponentId = "sable",
            stageId = "cyber_street",
            difficulty = Difficulty.NORMAL,
            modifiers = setOf(MatchModifier.LOW_GRAVITY),
            roundsToWin = 2
        ),
        TowerFloorSpec(
            floor = 4,
            title = "Muay Thai Surge",
            subtitle = "50% starting meter & clinch pressure",
            opponentId = "mira",
            stageId = "fight_club",
            difficulty = Difficulty.NORMAL,
            startingMeter = 50f,
            roundsToWin = 2
        ),
        TowerFloorSpec(
            floor = 5,
            title = "Iron Wall",
            subtitle = "Heavy damage scaling & raw neutral test",
            opponentId = "gor",
            stageId = "industrial_factory",
            difficulty = Difficulty.NORMAL,
            damageScale = 1.25f,
            roundsToWin = 2
        ),
        TowerFloorSpec(
            floor = 6,
            title = "Razor Edge",
            subtitle = "Glass Cannon strikes — first big read wins",
            opponentId = "kaelen",
            stageId = "arctic_base",
            difficulty = Difficulty.NORMAL,
            modifiers = setOf(MatchModifier.GLASS_CANNON),
            damageScale = 1.35f,
            roundsToWin = 2
        ),
        TowerFloorSpec(
            floor = 7,
            title = "Hyperdrive Lab",
            subtitle = "Hyper meter & non-stop EX/Ult clashes",
            opponentId = "nyx",
            stageId = "space_station",
            difficulty = Difficulty.HARD,
            modifiers = setOf(MatchModifier.HYPER_METER),
            startingMeter = 100f,
            roundsToWin = 2
        ),
        TowerFloorSpec(
            floor = 8,
            title = "Tempest Citadel",
            subtitle = "Turbo speed + low gravity airborne duel",
            opponentId = "seraph",
            stageId = "ancient_temple",
            difficulty = Difficulty.HARD,
            modifiers = setOf(MatchModifier.TURBO_SPEED, MatchModifier.LOW_GRAVITY),
            roundsToWin = 2
        ),
        TowerFloorSpec(
            floor = 9,
            title = "Colossus Foundry",
            subtitle = "Crushing damage scaling against heavy grappler",
            opponentId = "drax",
            stageId = "volcanic_forge",
            difficulty = Difficulty.HARD,
            damageScale = 1.35f,
            startingMeter = 25f,
            roundsToWin = 2
        ),
        TowerFloorSpec(
            floor = 10,
            title = "Aether Sovereign",
            subtitle = "Classic Ascent Finale • Glass Cannon + Turbo Speed",
            opponentId = "titan",
            stageId = "final_throne",
            difficulty = Difficulty.HARD,
            modifiers = setOf(MatchModifier.TURBO_SPEED, MatchModifier.GLASS_CANNON),
            damageScale = 1.40f,
            startingMeter = 50f,
            roundsToWin = 3
        ),
        // Elite Gauntlet (Floors 11–15)
        TowerFloorSpec(
            floor = 11,
            title = "Volt Barrage",
            subtitle = "Elite Gauntlet • Hyper Meter thunder duels",
            opponentId = "kaelen",
            stageId = "neon_rooftop",
            difficulty = Difficulty.HARD,
            modifiers = setOf(MatchModifier.HYPER_METER),
            startingMeter = 75f,
            roundsToWin = 2
        ),
        TowerFloorSpec(
            floor = 12,
            title = "Crescent Gale",
            subtitle = "Elite Gauntlet • Low-G airborne kicks",
            opponentId = "lyn",
            stageId = "sky_dojo",
            difficulty = Difficulty.HARD,
            modifiers = setOf(MatchModifier.LOW_GRAVITY, MatchModifier.TURBO_SPEED),
            damageScale = 1.25f,
            roundsToWin = 2
        ),
        TowerFloorSpec(
            floor = 13,
            title = "Shadow Circuit",
            subtitle = "Elite Gauntlet • Glass Cannon blitz",
            opponentId = "sable",
            stageId = "cyber_street",
            difficulty = Difficulty.HARD,
            modifiers = setOf(MatchModifier.GLASS_CANNON, MatchModifier.TURBO_SPEED),
            damageScale = 1.30f,
            roundsToWin = 2
        ),
        TowerFloorSpec(
            floor = 14,
            title = "Crimson Clinch",
            subtitle = "Elite Gauntlet • Close-quarters meter rush",
            opponentId = "mira",
            stageId = "fight_club",
            difficulty = Difficulty.HARD,
            modifiers = setOf(MatchModifier.HYPER_METER),
            damageScale = 1.30f,
            startingMeter = 50f,
            roundsToWin = 2
        ),
        TowerFloorSpec(
            floor = 15,
            title = "Cage Breaker",
            subtitle = "Elite Gauntlet • Heavy impact armor test",
            opponentId = "gor",
            stageId = "industrial_factory",
            difficulty = Difficulty.HARD,
            damageScale = 1.45f,
            startingMeter = 50f,
            roundsToWin = 3
        ),
        // Boss Rush Finale (Floors 16–20)
        TowerFloorSpec(
            floor = 16,
            title = "Frost Sovereign",
            subtitle = "Boss Rush I • Hyper Meter & surgical zoning",
            opponentId = "nyx",
            stageId = "arctic_base",
            difficulty = Difficulty.HARD,
            modifiers = setOf(MatchModifier.HYPER_METER, MatchModifier.LOW_GRAVITY),
            damageScale = 1.35f,
            startingMeter = 100f,
            roundsToWin = 2
        ),
        TowerFloorSpec(
            floor = 17,
            title = "Orbital Archon",
            subtitle = "Boss Rush II • Full speed aerial assault",
            opponentId = "seraph",
            stageId = "space_station",
            difficulty = Difficulty.HARD,
            modifiers = setOf(MatchModifier.TURBO_SPEED, MatchModifier.HYPER_METER),
            damageScale = 1.35f,
            startingMeter = 100f,
            roundsToWin = 2
        ),
        TowerFloorSpec(
            floor = 18,
            title = "Magma Titan",
            subtitle = "Boss Rush III • Glass Cannon seismic grapples",
            opponentId = "drax",
            stageId = "volcanic_forge",
            difficulty = Difficulty.HARD,
            modifiers = setOf(MatchModifier.GLASS_CANNON),
            damageScale = 1.45f,
            startingMeter = 50f,
            roundsToWin = 2
        ),
        TowerFloorSpec(
            floor = 19,
            title = "Eclipse Warden",
            subtitle = "Boss Rush IV • Turbo Glass Cannon showdown",
            opponentId = "rook",
            stageId = "ancient_temple",
            difficulty = Difficulty.HARD,
            modifiers = setOf(MatchModifier.TURBO_SPEED, MatchModifier.GLASS_CANNON),
            damageScale = 1.45f,
            startingMeter = 75f,
            roundsToWin = 3
        ),
        TowerFloorSpec(
            floor = 20,
            title = "Grand Apex Omega",
            subtitle = "Boss Rush Finale • All-Out Maximum Overdrive",
            opponentId = "titan",
            stageId = "final_throne",
            difficulty = Difficulty.HARD,
            modifiers = setOf(MatchModifier.TURBO_SPEED, MatchModifier.GLASS_CANNON, MatchModifier.HYPER_METER),
            damageScale = 1.50f,
            startingMeter = 100f,
            roundsToWin = 3
        )
    )

    fun floorByNumber(floor: Int): TowerFloorSpec =
        floors.firstOrNull { it.floor == floor } ?: floors.first()

    /**
     * Awards 1–3 stars on floor clear:
     * - 1 star: defeated the floor
     * - 2 stars: finished with >= 45% health OR landed a 4+ hit combo
     * - 3 stars: finished with >= 65% health AND landed a 5+ hit combo
     */
    fun starsForVictory(healthFraction: Float, maxCombo: Int): Int = when {
        healthFraction >= 0.65f && maxCombo >= 5 -> 3
        healthFraction >= 0.45f || maxCombo >= 4 -> 2
        else -> 1
    }

    fun encodeTowerStars(stars: Map<Int, Int>): String =
        stars.entries
            .filter { it.key in 1..floors.size && it.value in 1..MAX_STARS_PER_FLOOR }
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}:${it.value}" }

    fun decodeTowerStars(raw: String?): Map<Int, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return buildMap {
            for (token in raw.split(',')) {
                val parts = token.split(':')
                if (parts.size != 2) continue
                val floor = parts[0].trim().toIntOrNull() ?: continue
                val stars = parts[1].trim().toIntOrNull() ?: continue
                if (floor in 1..floors.size && stars in 1..MAX_STARS_PER_FLOOR) {
                    put(floor, stars)
                }
            }
        }
    }

    fun totalStars(stars: Map<Int, Int>): Int =
        stars.values.sumOf { it.coerceIn(0, MAX_STARS_PER_FLOOR) }

    fun isFloorUnlocked(floor: Int, stars: Map<Int, Int>): Boolean =
        floor <= 1 || (stars[floor - 1] ?: 0) >= 1
}
