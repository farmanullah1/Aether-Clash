package com.example.model

import kotlin.math.abs

/**
 * Element type of an interactive 3D arena hazard node.
 */
enum class ArenaHazardElement(val label: String) {
    THERMAL("THERMAL VENT"),
    SHOCK("SHOCK CONDUIT"),
    CRYO("CRYO PULSE"),
    VOID("VOID RIFT");

    companion object {
        fun forStage(stageId: String): ArenaHazardElement = when (stageId) {
            "volcanic_forge", "desert_ruins", "industrial_factory" -> THERMAL
            "neon_rooftop", "cyber_street", "ruined_sector" -> SHOCK
            "arctic_base", "sky_dojo", "jungle_shrine" -> CRYO
            else -> VOID
        }
    }
}

/**
 * Pure-JVM deterministic state for a single interactive floor hazard node.
 */
data class ArenaHazardNode(
    val x: Float = 0f,
    val radius: Float = 1.05f,
    val element: ArenaHazardElement = ArenaHazardElement.SHOCK,
    val telegraphFrames: Int = 0,
    val activeFrames: Int = 0
) {
    val isVisible: Boolean get() = telegraphFrames > 0 || activeFrames > 0
    val isActive: Boolean get() = activeFrames > 0
    val telegraphProgress: Float
        get() = if (telegraphFrames > 0) (1f - telegraphFrames / 90f).coerceIn(0f, 1f) else 1f
}

/**
 * Passive perk modifiers drafted between Survival waves and Challenge Tower floors.
 */
data class RunPerkSpec(
    val id: String,
    val title: String,
    val shortBadge: String,
    val description: String,
    val damageMultBonus: Float = 0f,
    val meterGainBonus: Float = 0f,
    val lifestealFraction: Float = 0f,
    val guardRegenBonus: Float = 0f,
    val armorPierceBonus: Float = 0f,
    val dodgeInvulnFramesBonus: Int = 0,
    val overdriveDamageBonus: Float = 0f,
    val cornerBreakDamageBonus: Float = 0f,
    val accentRole: String = "CYAN"
)

data class RunPerkModifiers(
    val damageMult: Float = 1f,
    val meterGainMult: Float = 1f,
    val lifestealFraction: Float = 0f,
    val guardRegenMult: Float = 1f,
    val armorPierce: Float = 0f,
    val dodgeInvulnFramesBonus: Int = 0,
    val overdriveDamageBonus: Float = 0f,
    val cornerBreakDamageBonus: Float = 0f
)

object RunPerkCatalog {
    val allPerks: List<RunPerkSpec> = listOf(
        RunPerkSpec(
            id = "iron_will",
            title = "Iron Will",
            shortBadge = "IRON",
            description = "+22% guard recovery & harder to guard-break",
            guardRegenBonus = 0.22f,
            accentRole = "CYAN"
        ),
        RunPerkSpec(
            id = "surge_capacitor",
            title = "Surge Capacitor",
            shortBadge = "SURGE",
            description = "+25% meter gain on hits, blocks & clashes",
            meterGainBonus = 0.25f,
            accentRole = "GOLD"
        ),
        RunPerkSpec(
            id = "vampiric_edge",
            title = "Vampiric Edge",
            shortBadge = "LEECH",
            description = "Restore 6% of unblocked hit damage as HP",
            lifestealFraction = 0.06f,
            accentRole = "CRIMSON"
        ),
        RunPerkSpec(
            id = "swift_recovery",
            title = "Apex Strike",
            shortBadge = "STRK",
            description = "+10% attack damage across all normals & specials",
            damageMultBonus = 0.10f,
            accentRole = "GOLD"
        ),
        RunPerkSpec(
            id = "armor_breaker",
            title = "Armor Breaker",
            shortBadge = "BRK",
            description = "+35% damage against super-armor & guarded foes",
            armorPierceBonus = 0.35f,
            accentRole = "CRIMSON"
        ),
        RunPerkSpec(
            id = "ghost_step",
            title = "Ghost Step",
            shortBadge = "STEP",
            description = "+4 invulnerable frames on dodge & sidestep",
            dodgeInvulnFramesBonus = 4,
            accentRole = "VIOLET"
        ),
        RunPerkSpec(
            id = "overdrive_core",
            title = "Overdrive Core",
            shortBadge = "OD+",
            description = "+18% extra damage while Overdrive is active",
            overdriveDamageBonus = 0.18f,
            accentRole = "GOLD"
        ),
        RunPerkSpec(
            id = "corner_crusher",
            title = "Corner Crusher",
            shortBadge = "WALL",
            description = "+20 extra damage on Wall-Bounce & Corner Break",
            cornerBreakDamageBonus = 20f,
            accentRole = "EMERALD"
        )
    )

    fun byId(id: String): RunPerkSpec? = allPerks.firstOrNull { it.id == id }

    fun draftChoices(ownedIds: List<String>, seed: Int): List<RunPerkSpec> {
        val pool = allPerks.filter { it.id !in ownedIds }.ifEmpty { allPerks }
        val start = abs(seed) % pool.size
        val result = ArrayList<RunPerkSpec>(3)
        var idx = 0
        while (result.size < minOf(3, pool.size) && idx < pool.size) {
            result.add(pool[(start + idx * 2) % pool.size])
            idx++
        }
        return result
    }

    fun combineModifiers(perkIds: List<String>): RunPerkModifiers {
        if (perkIds.isEmpty()) return RunPerkModifiers()
        var dmg = 1f
        var mtr = 1f
        var leech = 0f
        var guard = 1f
        var pierce = 0f
        var dodge = 0
        var od = 0f
        var wall = 0f
        perkIds.distinct().forEach { id ->
            val p = byId(id) ?: return@forEach
            dmg += p.damageMultBonus
            mtr += p.meterGainBonus
            leech += p.lifestealFraction
            guard += p.guardRegenBonus
            pierce += p.armorPierceBonus
            dodge += p.dodgeInvulnFramesBonus
            od += p.overdriveDamageBonus
            wall += p.cornerBreakDamageBonus
        }
        return RunPerkModifiers(
            damageMult = dmg.coerceAtMost(1.45f),
            meterGainMult = mtr.coerceAtMost(1.75f),
            lifestealFraction = leech.coerceAtMost(0.18f),
            guardRegenMult = guard.coerceAtMost(1.70f),
            armorPierce = pierce.coerceAtMost(0.75f),
            dodgeInvulnFramesBonus = dodge.coerceAtMost(10),
            overdriveDamageBonus = od.coerceAtMost(0.45f),
            cornerBreakDamageBonus = wall.coerceAtMost(60f)
        )
    }
}

/**
 * Seasonal rank tiers for the offline Ghost League ladder.
 */
enum class GhostLeagueRank(val label: String, val minLp: Int) {
    BRONZE("BRONZE", 0),
    SILVER("SILVER", 150),
    GOLD("GOLD", 350),
    PLATINUM("PLATINUM", 600),
    APEX("APEX", 900);

    companion object {
        fun fromLp(lp: Int): GhostLeagueRank = entries
            .lastOrNull { lp >= it.minLp } ?: BRONZE

        fun nextThreshold(lp: Int): Int? = entries
            .firstOrNull { it.minLp > lp }?.minLp
    }
}

/**
 * Pure-JVM persisted offline Ghost League seasonal ladder state.
 */
data class GhostLeagueState(
    val seasonId: Int = 1,
    val leaguePoints: Int = 0,
    val peakLp: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val promotedRivalIds: Set<String> = emptySet()
) {
    val rank: GhostLeagueRank get() = GhostLeagueRank.fromLp(leaguePoints)
    val nextRankLp: Int? get() = GhostLeagueRank.nextThreshold(leaguePoints)
    val rankProgressFraction: Float
        get() {
            val floor = rank.minLp
            val ceil = nextRankLp ?: return 1f
            return ((leaguePoints - floor).toFloat() / (ceil - floor).coerceAtLeast(1)).coerceIn(0f, 1f)
        }

    fun applyDuelResult(
        playerWon: Boolean,
        rivalTier: GhostRivalTier,
        rivalId: String
    ): GhostLeagueState {
        val tierBonus = when (rivalTier) {
            GhostRivalTier.ECHO -> 0
            GhostRivalTier.VETERAN -> 10
            GhostRivalTier.APEX -> 25
            GhostRivalTier.NEMESIS -> 40
        }
        return if (playerWon) {
            val nextStreak = currentStreak + 1
            val streakBonus = (nextStreak.coerceAtMost(5) - 1) * 6
            val newLp = (leaguePoints + 45 + tierBonus + streakBonus).coerceAtLeast(0)
            copy(
                leaguePoints = newLp,
                peakLp = maxOf(peakLp, newLp),
                currentStreak = nextStreak,
                bestStreak = maxOf(bestStreak, nextStreak),
                wins = wins + 1,
                promotedRivalIds = if (rivalTier == GhostRivalTier.APEX || rivalTier == GhostRivalTier.NEMESIS) {
                    promotedRivalIds + rivalId
                } else promotedRivalIds
            )
        } else {
            val lossDelta = (22 - tierBonus / 4).coerceAtLeast(10)
            copy(
                leaguePoints = (leaguePoints - lossDelta).coerceAtLeast(0),
                currentStreak = 0,
                losses = losses + 1
            )
        }
    }

    fun encode(): String = listOf(
        seasonId,
        leaguePoints,
        peakLp,
        currentStreak,
        bestStreak,
        wins,
        losses,
        promotedRivalIds.joinToString(",")
    ).joinToString("|")

    companion object {
        fun decode(raw: String?): GhostLeagueState {
            if (raw.isNullOrBlank()) return GhostLeagueState()
            val parts = raw.split("|")
            if (parts.size < 7) return GhostLeagueState()
            return GhostLeagueState(
                seasonId = parts[0].toIntOrNull()?.coerceAtLeast(1) ?: 1,
                leaguePoints = parts[1].toIntOrNull()?.coerceAtLeast(0) ?: 0,
                peakLp = parts[2].toIntOrNull()?.coerceAtLeast(0) ?: 0,
                currentStreak = parts[3].toIntOrNull()?.coerceAtLeast(0) ?: 0,
                bestStreak = parts[4].toIntOrNull()?.coerceAtLeast(0) ?: 0,
                wins = parts[5].toIntOrNull()?.coerceAtLeast(0) ?: 0,
                losses = parts[6].toIntOrNull()?.coerceAtLeast(0) ?: 0,
                promotedRivalIds = parts.getOrNull(7)
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    ?.toSet()
                    .orEmpty()
            )
        }
    }
}

/**
 * Structured play-by-play highlight recap card returned by Gemini (Firebase AI Logic).
 */
data class MatchHighlightCard(
    val phaseLabel: String,
    val timestampLabel: String,
    val headline: String,
    val detail: String
)

sealed interface HighlightRecapUiState {
    data object Idle : HighlightRecapUiState
    data object Loading : HighlightRecapUiState
    data class Success(val cards: List<MatchHighlightCard>) : HighlightRecapUiState
    data class Error(val message: String) : HighlightRecapUiState
}
