package com.example.model

/**
 * Pure-JVM progression milestones evaluated from live match stats, tournament crowns,
 * survival streaks, combo trials, and rivalry records.
 */
data class MilestoneSpec(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val current: Int,
    val rewardTitleLabel: String
) {
    val unlocked: Boolean get() = current >= target
    val progressFraction: Float get() = if (target <= 0) 1f else (current.toFloat() / target).coerceIn(0f, 1f)
}

object MilestoneCatalog {
    const val FIRST_CROWN = "first_crown"
    const val TOURNAMENT_LEGEND = "tournament_legend"
    const val TRIAL_ADEPT = "trial_adept"
    const val SURVIVAL_IRON = "survival_iron"
    const val COMBO_VIRTUOSO = "combo_virtuoso"
    const val RIVAL_HUNTER = "rival_hunter"

    fun evaluate(
        tournamentCrowns: Int,
        clearedTrialsCount: Int,
        survivalBestStreak: Int,
        fighterRecords: Map<String, FighterRecord>,
        headToHead: Map<String, HeadToHeadRecord>
    ): List<MilestoneSpec> {
        val highestCombo = fighterRecords.values.maxOfOrNull { it.highestCombo } ?: 0
        val maxRivalryWins = headToHead.values.maxOfOrNull { it.wins } ?: 0
        return listOf(
            MilestoneSpec(
                id = FIRST_CROWN,
                title = "Bracket Champion",
                description = "Win an 8-Fighter Tournament",
                target = 1,
                current = tournamentCrowns,
                rewardTitleLabel = "Champion"
            ),
            MilestoneSpec(
                id = TOURNAMENT_LEGEND,
                title = "Grandmaster",
                description = "Claim 3 Tournament Crowns",
                target = 3,
                current = tournamentCrowns,
                rewardTitleLabel = "Grandmaster"
            ),
            MilestoneSpec(
                id = TRIAL_ADEPT,
                title = "Trial Virtuoso",
                description = "Clear 6 Combo Trials",
                target = 6,
                current = clearedTrialsCount,
                rewardTitleLabel = "Technician"
            ),
            MilestoneSpec(
                id = SURVIVAL_IRON,
                title = "Iron Endurance",
                description = "Reach Wave 8 in Survival",
                target = 8,
                current = survivalBestStreak,
                rewardTitleLabel = "Unbroken"
            ),
            MilestoneSpec(
                id = COMBO_VIRTUOSO,
                title = "Chain Breaker",
                description = "Land an 8-Hit Combo",
                target = 8,
                current = highestCombo,
                rewardTitleLabel = "Combo King"
            ),
            MilestoneSpec(
                id = RIVAL_HUNTER,
                title = "Rival Dominator",
                description = "Win 5 matches vs a single rival",
                target = 5,
                current = maxRivalryWins,
                rewardTitleLabel = "Nemesis"
            )
        )
    }

    fun unlockedIds(
        tournamentCrowns: Int,
        clearedTrialsCount: Int,
        survivalBestStreak: Int,
        fighterRecords: Map<String, FighterRecord>,
        headToHead: Map<String, HeadToHeadRecord>
    ): Set<String> = evaluate(
        tournamentCrowns = tournamentCrowns,
        clearedTrialsCount = clearedTrialsCount,
        survivalBestStreak = survivalBestStreak,
        fighterRecords = fighterRecords,
        headToHead = headToHead
    ).filter { it.unlocked }.map { it.id }.toSet()
}
