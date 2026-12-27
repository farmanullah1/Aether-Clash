package com.example.model

/**
 * High-level combat archetypes derived deterministically from FighterSpec stats and style tags.
 */
enum class FighterArchetype(val label: String) {
    ALL("ALL"),
    RUSHDOWN("RUSHDOWN"),
    POWER("POWER"),
    ZONER("ZONER"),
    ALL_ROUND("BALANCED")
}

fun classifyFighterArchetype(fighter: FighterSpec): FighterArchetype {
    val style = fighter.style.lowercase()
    return when {
        "zone" in style || "ranged" in style || "long" in style || "tactic" in style || fighter.statReach >= 84 ->
            FighterArchetype.ZONER
        "heavy" in style || "power" in style || "bruiser" in style || "grappler" in style || "juggernaut" in style || fighter.statPower >= 84 ->
            FighterArchetype.POWER
        "rush" in style || "speed" in style || "assault" in style || "assassin" in style || "striker" in style || fighter.statSpeed >= 84 ->
            FighterArchetype.RUSHDOWN
        else -> FighterArchetype.ALL_ROUND
    }
}

fun filterFightersByArchetype(
    fighters: List<FighterSpec>,
    archetype: FighterArchetype
): List<FighterSpec> {
    if (archetype == FighterArchetype.ALL) return fighters
    return fighters.filter { classifyFighterArchetype(it) == archetype }
}

/**
 * Deterministic-friendly random picker that avoids repeating the currently selected fighter
 * whenever at least 2 candidates exist.
 */
fun pickRandomDifferentFighter(
    currentId: String,
    fighters: List<FighterSpec> = FighterCatalog.fighters,
    indexHint: Int = (System.nanoTime() and 0x7FFF_FFFFL).toInt()
): FighterSpec? {
    if (fighters.isEmpty()) return null
    val pool = fighters.filter { it.id != currentId }.ifEmpty { fighters }
    return pool[(indexHint and 0x7FFF_FFFF) % pool.size]
}

/**
 * Normalized 0..1 combat comparison bars for Post-Match visual recap.
 */
data class MatchCombatBreakdown(
    val p1DamageShare: Float,
    val offenseScore: Int,
    val defenseScore: Int,
    val specialHitRatePct: Int,
    val totalCleanActions: Int
)

fun computeMatchCombatBreakdown(telemetry: MatchTelemetry): MatchCombatBreakdown {
    val totalDmg = (telemetry.p1DamageDealt + telemetry.p2DamageDealt).coerceAtLeast(1f)
    val p1Share = (telemetry.p1DamageDealt / totalDmg).coerceIn(0f, 1f)
    val totalHits = telemetry.p1LightHits + telemetry.p1HeavyHits + telemetry.p1SpecialsHit + telemetry.p1GrabsLanded
    val totalAttempts = (totalHits + telemetry.p1WhiffedAttacks).coerceAtLeast(1)
    val offense = ((totalHits.toFloat() / totalAttempts.toFloat()) * 70f +
        (telemetry.p1MaxCombo.coerceAtMost(10) * 3f)).toInt().coerceIn(0, 100)
    val incomingAttempts = (telemetry.p2LightHits + telemetry.p2HeavyHits + telemetry.p2SpecialsHit + telemetry.p1BlocksSucceeded).coerceAtLeast(1)
    val defense = (((telemetry.p1BlocksSucceeded + telemetry.p1PerfectBlocks * 2f) / incomingAttempts.toFloat()) * 100f)
        .toInt().coerceIn(0, 100)
    val specialRate = if (telemetry.p1SpecialsUsed > 0) {
        ((telemetry.p1SpecialsHit.toFloat() / telemetry.p1SpecialsUsed.toFloat()) * 100f).toInt().coerceIn(0, 100)
    } else 0
    return MatchCombatBreakdown(
        p1DamageShare = p1Share,
        offenseScore = offense,
        defenseScore = defense,
        specialHitRatePct = specialRate,
        totalCleanActions = totalHits + telemetry.p1BlocksSucceeded + telemetry.p1CounterHits
    )
}
