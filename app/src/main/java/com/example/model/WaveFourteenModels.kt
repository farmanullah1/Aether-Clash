package com.example.model

/**
 * Aggregated Challenge Tower speedrun summary across all timed floors.
 */
data class TowerSpeedrunSummary(
    val timedFloorsCount: Int,
    val totalSeconds: Int,
    val averageSeconds: Int,
    val rankLabel: String
)

fun computeTowerSpeedrunSummary(towerBestTimes: Map<Int, Int>): TowerSpeedrunSummary {
    val valid = towerBestTimes.entries
        .filter { it.key in 1..ChallengeTowerCatalog.floors.size && it.value > 0 }
        .map { it.value }
    if (valid.isEmpty()) {
        return TowerSpeedrunSummary(
            timedFloorsCount = 0,
            totalSeconds = 0,
            averageSeconds = 0,
            rankLabel = "UNRANKED"
        )
    }
    val total = valid.sum()
    val avg = (total.toFloat() / valid.size.toFloat()).toInt().coerceAtLeast(1)
    val rank = when {
        avg <= 35 -> "S"
        avg <= 50 -> "A"
        avg <= 70 -> "B"
        else -> "C"
    }
    return TowerSpeedrunSummary(
        timedFloorsCount = valid.size,
        totalSeconds = total,
        averageSeconds = avg,
        rankLabel = rank
    )
}

/**
 * Picks the next best Challenge Tower floor to jump into:
 * lowest unlocked floor with 0 stars, else lowest unlocked floor with < 3 stars, else floor 1.
 */
fun findNextUnbeatenTowerFloor(
    towerStars: Map<Int, Int>,
    floors: List<TowerFloorSpec> = ChallengeTowerCatalog.floors
): TowerFloorSpec? {
    if (floors.isEmpty()) return null
    val unlocked = floors.filter { ChallengeTowerCatalog.isFloorUnlocked(it.floor, towerStars) }
    if (unlocked.isEmpty()) return floors.first()
    return unlocked.firstOrNull { (towerStars[it.floor] ?: 0) == 0 }
        ?: unlocked.firstOrNull { (towerStars[it.floor] ?: 0) < ChallengeTowerCatalog.MAX_STARS_PER_FLOOR }
        ?: unlocked.last()
}

/**
 * Computes the next bookmark frame index for Highlight Reel auto-jumping.
 * Returns null if no bookmarks exist.
 */
fun nextHighlightReelBookmark(
    bookmarkFrames: List<Int>,
    currentFrame: Int
): Int? {
    if (bookmarkFrames.isEmpty()) return null
    val sorted = bookmarkFrames.sorted()
    return sorted.firstOrNull { it > currentFrame + 30 } ?: sorted.first()
}

/**
 * Merges two encoded WeeklyQuestState strings safely:
 * - Newer UTC week key wins outright.
 * - Same week merges progress with max() and unions claimedQuestIds.
 */
fun mergeWeeklyQuestRaw(localRaw: String, remoteRaw: String): String {
    if (localRaw.isBlank()) return remoteRaw
    if (remoteRaw.isBlank()) return localRaw
    val localWeek = localRaw.substringBefore('|').trim()
    val remoteWeek = remoteRaw.substringBefore('|').trim()
    if (localWeek.isBlank()) return remoteRaw
    if (remoteWeek.isBlank()) return localRaw
    if (localWeek > remoteWeek) return localRaw
    if (remoteWeek > localWeek) return remoteRaw

    val localState = WeeklyQuestState.decode(localRaw, localWeek)
    val remoteState = WeeklyQuestState.decode(remoteRaw, remoteWeek)
    val allTypes = localState.progressByType.keys + remoteState.progressByType.keys
    val mergedProgress = allTypes.associateWith { type ->
        maxOf(localState.progressByType[type] ?: 0, remoteState.progressByType[type] ?: 0)
    }
    val mergedClaimed = localState.claimedQuestIds + remoteState.claimedQuestIds
    return WeeklyQuestState(
        weekKey = localWeek,
        progressByType = mergedProgress,
        claimedQuestIds = mergedClaimed
    ).encode()
}

/**
 * Compact seed formatting for sharing deterministic Tournament brackets.
 */
fun formatTournamentSeedCode(seed: Long): String {
    val positive = if (seed == Long.MIN_VALUE) 0L else kotlin.math.abs(seed)
    return "TRN-${positive.toString(36).uppercase().take(10).padStart(6, '0')}"
}
