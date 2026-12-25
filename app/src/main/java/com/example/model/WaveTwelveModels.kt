package com.example.model

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * Deterministic UTC-week-seeded combat quests awarding bonus Mastery XP once per week.
 */
enum class WeeklyQuestType(val label: String) {
    WIN_MATCHES("Win Matches"),
    LAND_COMBOS("Land 4+ Hit Combos"),
    CLEAR_TOWER_FLOORS("Clear Tower Floors"),
    DEFEND_OR_PARRY("Block or Parry Hits")
}

data class WeeklyQuestSpec(
    val id: String,
    val type: WeeklyQuestType,
    val title: String,
    val description: String,
    val targetCount: Int,
    val bonusMasteryXp: Int
)

data class WeeklyQuestState(
    val weekKey: String = "",
    val progressByType: Map<WeeklyQuestType, Int> = emptyMap(),
    val claimedQuestIds: Set<String> = emptySet()
) {
    fun progressFor(spec: WeeklyQuestSpec): Int =
        (progressByType[spec.type] ?: 0).coerceAtLeast(0)

    fun isCompleted(spec: WeeklyQuestSpec): Boolean =
        progressFor(spec) >= spec.targetCount

    fun isClaimed(spec: WeeklyQuestSpec): Boolean =
        spec.id in claimedQuestIds

    fun encode(): String {
        val progressEncoded = progressByType.entries
            .sortedBy { it.key.ordinal }
            .joinToString(",") { "${it.key.name}:${it.value.coerceAtLeast(0)}" }
        val claimedEncoded = claimedQuestIds.sorted().joinToString(",")
        return "$weekKey|$progressEncoded|$claimedEncoded"
    }

    companion object {
        fun decode(raw: String?, currentWeekKey: String): WeeklyQuestState {
            if (raw.isNullOrBlank()) return WeeklyQuestState(weekKey = currentWeekKey)
            val parts = raw.split('|')
            val storedWeek = parts.firstOrNull()?.trim().orEmpty()
            if (storedWeek != currentWeekKey) {
                return WeeklyQuestState(weekKey = currentWeekKey)
            }
            val progressMap = buildMap {
                val tokens = parts.getOrNull(1).orEmpty().split(',')
                for (tok in tokens) {
                    val kv = tok.split(':')
                    if (kv.size != 2) continue
                    val type = WeeklyQuestType.entries.firstOrNull { it.name == kv[0].trim() } ?: continue
                    val value = kv[1].trim().toIntOrNull()?.coerceAtLeast(0) ?: continue
                    put(type, value)
                }
            }
            val claimed = parts.getOrNull(2).orEmpty()
                .split(',')
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toSet()
            return WeeklyQuestState(
                weekKey = currentWeekKey,
                progressByType = progressMap,
                claimedQuestIds = claimed
            )
        }
    }
}

object WeeklyQuestCatalog {
    fun utcWeekKeyFromEpochMillis(epochMillis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = epochMillis
        cal.minimalDaysInFirstWeek = 4
        cal.firstDayOfWeek = Calendar.MONDAY
        val year = cal.get(Calendar.YEAR)
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return "%04d-W%02d".format(year, week)
    }

    fun questsForWeek(weekKey: String): List<WeeklyQuestSpec> {
        val h = abs(weekKey.hashCode())
        val winTarget = 4 + (h % 3) // 4..6 wins
        val comboTarget = 3 + ((h / 7) % 3) // 3..5 combos
        val towerTarget = 2 + ((h / 13) % 2) // 2..3 floors
        val guardTarget = 10 + ((h / 19) % 3) * 5 // 10, 15, or 20 blocks/parries
        return listOf(
            WeeklyQuestSpec(
                id = "${weekKey}_wins",
                type = WeeklyQuestType.WIN_MATCHES,
                title = "Arena Conqueror",
                description = "Win $winTarget matches in any mode",
                targetCount = winTarget,
                bonusMasteryXp = 220
            ),
            WeeklyQuestSpec(
                id = "${weekKey}_combos",
                type = WeeklyQuestType.LAND_COMBOS,
                title = "Chain Specialist",
                description = "Finish $comboTarget matches with a 4+ hit combo",
                targetCount = comboTarget,
                bonusMasteryXp = 180
            ),
            WeeklyQuestSpec(
                id = "${weekKey}_tower",
                type = WeeklyQuestType.CLEAR_TOWER_FLOORS,
                title = "Tower Ascendant",
                description = "Clear $towerTarget Challenge Tower floors",
                targetCount = towerTarget,
                bonusMasteryXp = 260
            ),
            WeeklyQuestSpec(
                id = "${weekKey}_guard",
                type = WeeklyQuestType.DEFEND_OR_PARRY,
                title = "Iron Sentinel",
                description = "Block or parry $guardTarget enemy strikes",
                targetCount = guardTarget,
                bonusMasteryXp = 200
            )
        )
    }
}

/**
 * Encodes/decodes personal best Challenge Tower clear times (floor -> best seconds).
 */
object TowerBestTimesCodec {
    fun encode(times: Map<Int, Int>): String =
        times.entries
            .filter { it.key in 1..ChallengeTowerCatalog.floors.size && it.value > 0 }
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}:${it.value}" }

    fun decode(raw: String?): Map<Int, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return buildMap {
            for (token in raw.split(',')) {
                val parts = token.split(':')
                if (parts.size != 2) continue
                val floor = parts[0].trim().toIntOrNull() ?: continue
                val sec = parts[1].trim().toIntOrNull() ?: continue
                if (floor in 1..ChallengeTowerCatalog.floors.size && sec > 0) {
                    put(floor, sec)
                }
            }
        }
    }

    fun formatSeconds(seconds: Int): String {
        val safe = seconds.coerceAtLeast(1)
        val m = safe / 60
        val s = safe % 60
        return if (m > 0) "%d:%02d".format(m, s) else "${s}s"
    }
}

/**
 * Encodes/decodes persisted personal best streaks per Training Lab drill preset.
 */
object DrillBestStreaksCodec {
    fun encode(streaks: Map<TrainingDummyPreset, Int>): String =
        streaks.entries
            .filter { it.value > 0 }
            .sortedBy { it.key.ordinal }
            .joinToString(",") { "${it.key.name}:${it.value}" }

    fun decode(raw: String?): Map<TrainingDummyPreset, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return buildMap {
            for (token in raw.split(',')) {
                val parts = token.split(':')
                if (parts.size != 2) continue
                val preset = TrainingDummyPreset.entries.firstOrNull { it.name == parts[0].trim() } ?: continue
                val best = parts[1].trim().toIntOrNull()?.coerceAtLeast(0) ?: continue
                if (best > 0) put(preset, best)
            }
        }
    }
}

/**
 * Encodes/decodes replay keyframe bookmarks (replayId -> sorted list of frame indices).
 */
object ReplayBookmarksCodec {
    const val MAX_BOOKMARKS_PER_REPLAY = 8

    fun encode(bookmarks: Map<String, List<Int>>): String =
        bookmarks.entries
            .filter { it.key.isNotBlank() && it.value.isNotEmpty() }
            .joinToString(";") { (id, frames) ->
                val clean = frames.filter { it >= 0 }.distinct().sorted().take(MAX_BOOKMARKS_PER_REPLAY)
                "${id.replace(";", "").replace(":", "")}:${clean.joinToString(",")}"
            }

    fun decode(raw: String?): Map<String, List<Int>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return buildMap {
            for (entry in raw.split(';')) {
                val idx = entry.indexOf(':')
                if (idx <= 0) continue
                val id = entry.substring(0, idx).trim()
                if (id.isBlank()) continue
                val frames = entry.substring(idx + 1)
                    .split(',')
                    .mapNotNull { it.trim().toIntOrNull() }
                    .filter { it >= 0 }
                    .distinct()
                    .sorted()
                    .take(MAX_BOOKMARKS_PER_REPLAY)
                if (frames.isNotEmpty()) put(id, frames)
            }
        }
    }
}

enum class ReplaySortMode(val label: String) {
    NEWEST("NEWEST"),
    GRADE("BEST GRADE"),
    LONGEST("LONGEST")
}

enum class ReplayGradeFilter(val label: String) {
    ALL("ALL GRADES"),
    S("S ONLY"),
    A_PLUS("A+"),
    B_PLUS("B+")
}

fun gradeRankScore(grade: String): Int = when (grade.trim().uppercase()) {
    "S+", "SS" -> 5
    "S" -> 4
    "A", "A+" -> 3
    "B", "B+" -> 2
    "C", "C+" -> 1
    else -> 0
}

/**
 * Deterministic AI rival style assigned to each roster fighter in Tournament brackets.
 */
fun rivalStyleForFighterId(fighterId: String): AiRivalStyle = when (fighterId.lowercase()) {
    "lyn", "kaelen", "sable" -> AiRivalStyle.AGGRESSIVE
    "gor", "drax" -> AiRivalStyle.GRAPPLER
    "nyx", "seraph" -> AiRivalStyle.ZONER
    "mira" -> AiRivalStyle.DEFENSIVE
    "rook", "titan" -> AiRivalStyle.BALANCED
    else -> AiRivalStyle.entries[abs(fighterId.hashCode()) % AiRivalStyle.entries.size]
}

object TournamentBracketRecapFormatter {
    fun buildShareText(bracket: TournamentBracketState, totalCrowns: Int): String = buildString {
        val player = FighterCatalog.byId(bracket.playerFighterId).name.uppercase()
        appendLine("⚔ AETHER CLASH — TOURNAMENT BRACKET")
        appendLine(
            if (bracket.championWon) "🏆 CHAMPION: $player ($totalCrowns CROWNS)"
            else if (bracket.eliminated) "Eliminated in ${bracket.currentRound.label} • $player"
            else "Active Run • ${bracket.currentRound.label} • $player"
        )
        appendLine("Score: ${bracket.totalScore} • Final: ${if (bracket.bestOfFinal) "BO5" else "BO3"}")
        bracket.grandFinal?.let { gf ->
            val a = FighterCatalog.byId(gf.fighterAId).name
            val b = FighterCatalog.byId(gf.fighterBId).name
            val w = gf.winnerId?.let { FighterCatalog.byId(it).name } ?: "TBD"
            appendLine("Grand Final: $a vs $b → Winner: $w")
        }
        if (bracket.semifinals.isNotEmpty()) {
            appendLine("Semis: " + bracket.semifinals.joinToString(" | ") { m ->
                "${FighterCatalog.byId(m.fighterAId).name} vs ${FighterCatalog.byId(m.fighterBId).name}"
            })
        }
    }.trim()
}

object ReplayHighlightFormatter {
    fun buildShareText(
        p1Name: String,
        p2Name: String,
        stageName: String,
        modeLabel: String,
        grade: String,
        p1RoundsWon: Int,
        p2RoundsWon: Int,
        durationSeconds: Int,
        bookmarkCount: Int
    ): String = buildString {
        appendLine("🎬 AETHER CLASH — REPLAY HIGHLIGHT")
        appendLine("${p1Name.uppercase()} vs ${p2Name.uppercase()} ($p1RoundsWon–$p2RoundsWon)")
        appendLine("Arena: $stageName • $modeLabel")
        appendLine("Grade: $grade • Length: ${TowerBestTimesCodec.formatSeconds(durationSeconds)}")
        if (bookmarkCount > 0) appendLine("Keyframes Bookmarked: $bookmarkCount")
    }.trim()
}
