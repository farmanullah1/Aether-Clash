package com.example.model

/**
 * Pure-JVM cloud sync and leaderboard domain models plus monotonic best-value merge helpers.
 * Safe to unit test without Android or Firebase dependencies.
 */
enum class LeaderboardBoardType(val label: String) {
    ARCADE_BEST("ARCADE"),
    SURVIVAL_BEST("SURVIVAL"),
    DAILY_STREAK("DAILY")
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
    val customization: PlayerCustomization = PlayerCustomization()
)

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
        customization = mergedCustomization.copy(playerCallsign = safeName)
    )
}

/** Never publish an email address or unbounded string on public leaderboards. */
fun sanitizeDisplayName(raw: String?): String {
    val cleaned = raw?.trim().orEmpty()
    if (cleaned.isBlank()) return "Challenger"
    val safe = if (cleaned.contains('@')) cleaned.substringBefore('@') else cleaned
    return safe.replace(Regex("[^a-zA-Z0-9 _\\-.]"), "").trim().take(24).ifBlank { "Challenger" }
}
