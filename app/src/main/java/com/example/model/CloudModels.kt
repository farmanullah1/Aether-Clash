package com.example.model

/**
 * Pure-JVM cloud sync and leaderboard domain models plus monotonic best-value merge helpers.
 * Safe to unit test without Android or Firebase dependencies.
 */
enum class LeaderboardBoardType(val label: String) {
    ARCADE_BEST("ARCADE"),
    SURVIVAL_BEST("SURVIVAL"),
    DAILY_STREAK("DAILY"),
    TOURNAMENT_CROWNS("CROWNS"),
    TOTAL_MASTERY_XP("MASTERY"),
    TOWER_STARS("TOWER")
}

data class CloudProfileSnapshot(
    val displayName: String = "Challenger",
    val arcadeBestScore: Int = 0,
    val survivalBestStreak: Int = 0,
    val survivalBestFighterId: String = "",
    val survivalPerFighterBest: Map<String, Int> = emptyMap(),
    val clearedComboTrials: Set<String> = emptySet(),
    val fighterRecords: Map<String, FighterRecord> = emptyMap(),
    val dailyCurrentStreak: Int = 0,
    val dailyBestStreak: Int = 0,
    val dailyLastCompletedDateKey: String = "",
    val tournamentCrowns: Int = 0,
    val unlockedMilestones: Set<String> = emptySet(),
    val fighterMasteryXp: Map<String, Int> = emptyMap(),
    val unlockedCodexEndings: Set<String> = emptySet(),
    val towerStars: Map<Int, Int> = emptyMap(),
    val customization: PlayerCustomization = PlayerCustomization(),
    val towerBestTimes: Map<Int, Int> = emptyMap(),
    val drillBestStreaks: Map<TrainingDummyPreset, Int> = emptyMap(),
    val favoriteStageIds: Set<String> = emptySet(),
    val weeklyQuestStateRaw: String = "",
    val tournamentChampionStreak: Int = 0,
    val tournamentBestChampionStreak: Int = 0
) {
    val totalMasteryXp: Int
        get() = fighterMasteryXp.values.sumOf { it.coerceIn(0, FighterMasteryCatalog.MAX_XP_PER_FIGHTER) }
            .coerceIn(0, 5_000_000)

    val totalTowerStars: Int
        get() = ChallengeTowerCatalog.totalStars(towerStars).coerceIn(0, 60)
}

data class LeaderboardEntry(
    val id: String = "",
    val uid: String = "",
    val displayName: String = "Challenger",
    val boardType: LeaderboardBoardType = LeaderboardBoardType.SURVIVAL_BEST,
    val fighterId: String = "",
    val score: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val titleId: PlayerTitleId = PlayerTitleId.CHALLENGER,
    val badgeId: PlayerBadgeId = PlayerBadgeId.BOLT,
    val borderColorId: CardBorderId = CardBorderId.CYAN
)

/**
 * Conflict-safe monotonic best-value merge so an offline fresh install never overwrites
 * established cloud progress on first sign-in. Customization merges via last-updated-wins.
 */
fun mergeCloudProfiles(
    local: CloudProfileSnapshot,
    remote: CloudProfileSnapshot
): CloudProfileSnapshot {
    val allFighters = (local.fighterRecords.keys + remote.fighterRecords.keys)
    val mergedRecords = allFighters.associateWith { id ->
        val l = local.fighterRecords[id] ?: FighterRecord()
        val r = remote.fighterRecords[id] ?: FighterRecord()
        FighterRecord(
            wins = maxOf(l.wins, r.wins),
            losses = maxOf(l.losses, r.losses),
            highestCombo = maxOf(l.highestCombo, r.highestCombo)
        )
    }

    val allSurvivalIds = (local.survivalPerFighterBest.keys + remote.survivalPerFighterBest.keys)
    val mergedSurvivalPerFighter = allSurvivalIds.associateWith { id ->
        maxOf(local.survivalPerFighterBest[id] ?: 0, remote.survivalPerFighterBest[id] ?: 0)
    }.filterValues { it > 0 }

    val bestSurvivalFromLocal = local.survivalBestStreak >= remote.survivalBestStreak
    val mergedBestStreak = maxOf(local.survivalBestStreak, remote.survivalBestStreak)
    val mergedBestFighter = if (bestSurvivalFromLocal) {
        local.survivalBestFighterId.ifBlank { remote.survivalBestFighterId }
    } else {
        remote.survivalBestFighterId.ifBlank { local.survivalBestFighterId }
    }

    val mergedDailyDate = maxOf(local.dailyLastCompletedDateKey, remote.dailyLastCompletedDateKey)
    val mergedDailyCurrent = when {
        local.dailyLastCompletedDateKey > remote.dailyLastCompletedDateKey -> local.dailyCurrentStreak
        remote.dailyLastCompletedDateKey > local.dailyLastCompletedDateKey -> remote.dailyCurrentStreak
        else -> maxOf(local.dailyCurrentStreak, remote.dailyCurrentStreak)
    }

    val mergedCustomization = mergeCustomizations(local.customization, remote.customization)
    val preferredName = when {
        mergedCustomization.updatedAtMillis > 0L && mergedCustomization.playerCallsign.isNotBlank() ->
            mergedCustomization.playerCallsign
        mergedCustomization.playerCallsign.isNotBlank() && mergedCustomization.playerCallsign != "Challenger" ->
            mergedCustomization.playerCallsign
        local.displayName.isNotBlank() -> local.displayName
        else -> remote.displayName
    }
    val safeName = sanitizeDisplayName(preferredName)

    val allMasteryIds = (local.fighterMasteryXp.keys + remote.fighterMasteryXp.keys)
    val mergedMasteryXp = allMasteryIds.associateWith { id ->
        maxOf(local.fighterMasteryXp[id] ?: 0, remote.fighterMasteryXp[id] ?: 0)
    }.filterValues { it > 0 }

    val allTowerFloors = (local.towerStars.keys + remote.towerStars.keys)
    val mergedTowerStars = allTowerFloors.associateWith { floor ->
        maxOf(local.towerStars[floor] ?: 0, remote.towerStars[floor] ?: 0).coerceIn(0, ChallengeTowerCatalog.MAX_STARS_PER_FLOOR)
    }.filterValues { it > 0 }

    val allTimeFloors = (local.towerBestTimes.keys + remote.towerBestTimes.keys)
    val mergedTowerBestTimes = buildMap {
        for (floor in allTimeFloors) {
            if (floor !in 1..ChallengeTowerCatalog.floors.size) continue
            val l = local.towerBestTimes[floor]?.takeIf { it > 0 }
            val r = remote.towerBestTimes[floor]?.takeIf { it > 0 }
            val best = when {
                l != null && r != null -> minOf(l, r)
                l != null -> l
                else -> r
            }
            if (best != null) put(floor, best)
        }
    }

    val allDrillPresets = (local.drillBestStreaks.keys + remote.drillBestStreaks.keys)
    val mergedDrillBestStreaks = allDrillPresets.associateWith { preset ->
        maxOf(local.drillBestStreaks[preset] ?: 0, remote.drillBestStreaks[preset] ?: 0)
    }.filterValues { it > 0 }

    val mergedFavorites = (local.favoriteStageIds + remote.favoriteStageIds)
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .toSet()

    val mergedWeeklyRaw = mergeWeeklyQuestRaw(local.weeklyQuestStateRaw, remote.weeklyQuestStateRaw)

    return CloudProfileSnapshot(
        displayName = safeName,
        arcadeBestScore = maxOf(local.arcadeBestScore, remote.arcadeBestScore),
        survivalBestStreak = mergedBestStreak,
        survivalBestFighterId = mergedBestFighter,
        survivalPerFighterBest = mergedSurvivalPerFighter,
        clearedComboTrials = local.clearedComboTrials + remote.clearedComboTrials,
        fighterRecords = mergedRecords,
        dailyCurrentStreak = mergedDailyCurrent,
        dailyBestStreak = maxOf(local.dailyBestStreak, remote.dailyBestStreak),
        dailyLastCompletedDateKey = mergedDailyDate,
        tournamentCrowns = maxOf(local.tournamentCrowns, remote.tournamentCrowns),
        unlockedMilestones = local.unlockedMilestones + remote.unlockedMilestones,
        fighterMasteryXp = mergedMasteryXp,
        unlockedCodexEndings = local.unlockedCodexEndings + remote.unlockedCodexEndings,
        towerStars = mergedTowerStars,
        customization = mergedCustomization.copy(playerCallsign = safeName),
        towerBestTimes = mergedTowerBestTimes,
        drillBestStreaks = mergedDrillBestStreaks,
        favoriteStageIds = mergedFavorites,
        weeklyQuestStateRaw = mergedWeeklyRaw,
        tournamentChampionStreak = maxOf(local.tournamentChampionStreak, remote.tournamentChampionStreak),
        tournamentBestChampionStreak = maxOf(local.tournamentBestChampionStreak, remote.tournamentBestChampionStreak)
    )
}

/** Never publish an email address or unbounded string on public leaderboards. */
fun sanitizeDisplayName(raw: String?): String {
    val cleaned = raw?.trim().orEmpty()
    if (cleaned.isBlank()) return "Challenger"
    val safe = if (cleaned.contains('@')) cleaned.substringBefore('@') else cleaned
    return safe.replace(Regex("[^a-zA-Z0-9 _\\-.]"), "").trim().take(24).ifBlank { "Challenger" }
}
