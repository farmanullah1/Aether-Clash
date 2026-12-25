package com.example.model

/**
 * Pure-JVM unlockable rewards tied to Fighter Mastery levels and combined roster XP summary.
 */
data class MasteryRewardSpec(
    val id: String,
    val requiredLevel: Int,
    val label: String,
    val kind: String
)

data class TotalMasterySummary(
    val totalXp: Int,
    val combinedLevel: Int,
    val highestFighterId: String,
    val highestLevel: Int,
    val highestRank: FighterMasteryRank
)

object MasteryRewardCatalog {
    const val COMBO_TRIAL_MASTERY_XP_BONUS = 120
    const val CODEX_UNLOCK_MASTERY_LEVEL = 5

    val rewards: List<MasteryRewardSpec> = listOf(
        MasteryRewardSpec("perk_emblem_bronze", 2, "Bronze Duelist Emblem", "BADGE"),
        MasteryRewardSpec("perk_title_rising", 4, "Title: Rising Vanguard", "TITLE"),
        MasteryRewardSpec("perk_codex_lore", CODEX_UNLOCK_MASTERY_LEVEL, "Story Codex Ending Unlock", "CODEX"),
        MasteryRewardSpec("perk_border_emerald", 6, "Emerald Veteran Trim", "BORDER"),
        MasteryRewardSpec("perk_title_apex", 8, "Title: Apex Tactician", "TITLE"),
        MasteryRewardSpec("perk_aura_master", 10, "Master Gold Card Flair", "BORDER"),
        MasteryRewardSpec("perk_crown_grandmaster", 15, "Grandmaster Sovereign Seal", "BADGE")
    )

    fun unlockedRewardsForLevel(level: Int): List<MasteryRewardSpec> =
        rewards.filter { level >= it.requiredLevel }

    fun nextRewardForLevel(level: Int): MasteryRewardSpec? =
        rewards.firstOrNull { level < it.requiredLevel }

    fun totalMasterySummary(xpMap: Map<String, Int>): TotalMasterySummary {
        var totalXp = 0
        var combinedLevel = 0
        var bestId = ""
        var bestLevel = 1
        var bestXp = -1
        for ((id, rawXp) in xpMap) {
            val safe = rawXp.coerceIn(0, FighterMasteryCatalog.MAX_XP_PER_FIGHTER)
            totalXp += safe
            val info = FighterMasteryCatalog.computeMastery(safe)
            combinedLevel += info.level
            if (safe > bestXp) {
                bestXp = safe
                bestId = id
                bestLevel = info.level
            }
        }
        return TotalMasterySummary(
            totalXp = totalXp.coerceIn(0, 5_000_000),
            combinedLevel = combinedLevel,
            highestFighterId = bestId,
            highestLevel = bestLevel,
            highestRank = FighterMasteryCatalog.rankForLevel(bestLevel)
        )
    }
}
