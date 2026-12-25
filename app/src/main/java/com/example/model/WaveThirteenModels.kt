package com.example.model

/**
 * Stage Select filter categories for hazards, gravity mechanics, and player favorites.
 */
enum class StageFilterMode(val label: String) {
    ALL("ALL"),
    STANDARD("STANDARD"),
    HAZARDS("HAZARDS"),
    LOW_GRAVITY("LOW-G"),
    FAVORITES("★ FAV")
}

object FavoriteStagesCodec {
    fun encode(stageIds: Set<String>): String =
        stageIds
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
            .joinToString(",")

    fun decode(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(',')
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()
    }
}

/**
 * Lightweight snapshot of personal best milestones achieved during the just-finished match.
 */
data class PersonalBestFlags(
    val newBestCombo: Boolean = false,
    val newBestTowerTime: Boolean = false,
    val newBestTowerStars: Boolean = false
) {
    val hasAny: Boolean get() = newBestCombo || newBestTowerTime || newBestTowerStars
}

/**
 * Tactical matchup tips and counterplay hints between two fighters.
 */
data class FighterMatchupTip(
    val headline: String,
    val advice: String,
    val dangerRange: String
)

object FighterMatchupTipsCatalog {
    fun tipFor(p1: FighterSpec, p2: FighterSpec): FighterMatchupTip {
        val style = rivalStyleForFighterId(p2.id)
        val advantageText = when {
            p1.statSpeed > p2.statSpeed + 1 -> "Exploit your speed edge with frametraps"
            p1.statReach > p2.statReach + 1 -> "Control neutral at max poke range"
            p1.statPower > p2.statPower + 1 -> "Force trades and punish whiffs hard"
            else -> "Play patient neutral and bait specials"
        }
        return when (style) {
            AiRivalStyle.AGGRESSIVE -> FighterMatchupTip(
                headline = "${p2.name.uppercase()} • RUSHDOWN",
                advice = "Hold low guard against chain pressure, parry predictable heavies, and $advantageText.",
                dangerRange = "Close"
            )
            AiRivalStyle.GRAPPLER -> FighterMatchupTip(
                headline = "${p2.name.uppercase()} • GRAPPLER",
                advice = "Keep mid-screen spacing to deny throw loops, backdash wake-up grabs, and $advantageText.",
                dangerRange = "Point-Blank"
            )
            AiRivalStyle.ZONER -> FighterMatchupTip(
                headline = "${p2.name.uppercase()} • ZONER",
                advice = "Walk and block projectiles, sidestep long pokes, and $advantageText.",
                dangerRange = "Full Screen"
            )
            AiRivalStyle.DEFENSIVE -> FighterMatchupTip(
                headline = "${p2.name.uppercase()} • DEFENDER",
                advice = "Mix high/low sweeps with grabs to crack turtle guard, and $advantageText.",
                dangerRange = "Mid"
            )
            AiRivalStyle.BALANCED -> FighterMatchupTip(
                headline = "${p2.name.uppercase()} • ALL-ROUNDER",
                advice = "Respect anti-air launchers on jump-ins, watch meter thresholds, and $advantageText.",
                dangerRange = "Mid"
            )
        }
    }
}

fun formatTrainingDps(dps: Float): String =
    if (dps <= 0.1f) "0 DPS" else "${dps.toInt()} DPS"

/**
 * Computes total Weekly XP already claimed plus claimable from the active UTC week.
 */
fun computeWeeklyXpTotals(weekKey: String, state: WeeklyQuestState): Pair<Int, Int> {
    val quests = WeeklyQuestCatalog.questsForWeek(weekKey)
    val claimedXp = quests.filter { state.isClaimed(it) }.sumOf { it.bonusMasteryXp }
    val claimableCount = quests.count { state.isCompleted(it) && !state.isClaimed(it) }
    return claimedXp to claimableCount
}
