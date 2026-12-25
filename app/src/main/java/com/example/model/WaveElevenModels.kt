package com.example.model

import kotlin.math.abs

/**
 * Daily rotating Challenge Tower bounty floor offering bonus Mastery XP once per UTC day.
 */
data class DailyTowerBountySpec(
    val dateKey: String,
    val floorSpec: TowerFloorSpec,
    val bonusMasteryXp: Int = DAILY_BOUNTY_XP_BONUS
) {
    companion object {
        const val DAILY_BOUNTY_XP_BONUS = 200
    }
}

object DailyTowerBountyCatalog {
    fun specForDateKey(dateKey: String): DailyTowerBountySpec {
        val hash = abs(dateKey.hashCode())
        val floors = ChallengeTowerCatalog.floors
        val picked = floors[hash % floors.size]
        return DailyTowerBountySpec(
            dateKey = dateKey,
            floorSpec = picked,
            bonusMasteryXp = DailyTowerBountySpec.DAILY_BOUNTY_XP_BONUS
        )
    }

    fun specForEpochMillis(epochMillis: Long): DailyTowerBountySpec =
        specForDateKey(DailyChallengeCatalog.utcDateKeyFromEpochMillis(epochMillis))
}

/**
 * Reversible compact share code for custom 1v1 matchups, AI rival styles, and rulesets.
 * Format: AC1|<p1Id>|<p2Id>|<stageId>|<diffName>|<p1Ai>|<p2Ai>|<rulesetCompact>
 */
data class MatchupChallengeCode(
    val p1FighterId: String,
    val p2FighterId: String,
    val stageId: String,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val p1RivalStyle: AiRivalStyle = AiRivalStyle.BALANCED,
    val p2RivalStyle: AiRivalStyle = AiRivalStyle.BALANCED,
    val ruleset: CustomMatchRuleset = CustomMatchRuleset.STANDARD
) {
    fun encode(): String {
        val rulesCompact = ruleset.sanitized.encodeCompact()
        return listOf(
            PREFIX,
            p1FighterId,
            p2FighterId,
            stageId,
            difficulty.name,
            p1RivalStyle.name,
            p2RivalStyle.name,
            rulesCompact
        ).joinToString("|")
    }

    companion object {
        private const val PREFIX = "AC1"

        fun decode(raw: String?): MatchupChallengeCode? {
            if (raw.isNullOrBlank()) return null
            val trimmed = raw.trim()
            val parts = trimmed.split('|')
            if (parts.size < 8 || parts[0] != PREFIX) return null
            val p1Id = parts[1].trim()
            val p2Id = parts[2].trim()
            val stageId = parts[3].trim()
            val validFighters = FighterCatalog.fighters.map { it.id }.toSet()
            val validStages = StageCatalog.stages.map { it.id }.toSet()
            if (p1Id !in validFighters || p2Id !in validFighters || stageId !in validStages) return null
            val diff = Difficulty.entries.firstOrNull { it.name.equals(parts[4].trim(), ignoreCase = true) }
                ?: Difficulty.NORMAL
            val p1Ai = AiRivalStyle.entries.firstOrNull { it.name.equals(parts[5].trim(), ignoreCase = true) }
                ?: AiRivalStyle.BALANCED
            val p2Ai = AiRivalStyle.entries.firstOrNull { it.name.equals(parts[6].trim(), ignoreCase = true) }
                ?: AiRivalStyle.BALANCED
            val rulesRaw = parts.subList(7, parts.size).joinToString("|")
            val ruleset = CustomMatchRuleset.decodeCompact(rulesRaw)
            return MatchupChallengeCode(
                p1FighterId = p1Id,
                p2FighterId = p2Id,
                stageId = stageId,
                difficulty = diff,
                p1RivalStyle = p1Ai,
                p2RivalStyle = p2Ai,
                ruleset = ruleset
            )
        }
    }
}

/**
 * Saved fighter loadout bundling cosmetic skin, VFX hue, and preferred AI rival style.
 */
data class FighterLoadoutPreset(
    val id: String,
    val label: String,
    val fighterSkin: FighterSkinId,
    val vfxHue: VfxHueId,
    val aiRivalStyle: AiRivalStyle
) {
    companion object {
        const val MAX_PRESETS = 4

        fun encodeList(presets: List<FighterLoadoutPreset>): String =
            presets.take(MAX_PRESETS).joinToString(";") { p ->
                val safeLabel = p.label.replace(";", "").replace(",", "").trim().take(18).ifBlank { "Loadout" }
                "${p.id},$safeLabel,${p.fighterSkin.name},${p.vfxHue.name},${p.aiRivalStyle.name}"
            }

        fun decodeList(raw: String?): List<FighterLoadoutPreset> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(';').mapNotNull { token ->
                val parts = token.split(',')
                if (parts.size != 5) return@mapNotNull null
                val id = parts[0].trim().takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val label = parts[1].trim().take(18).ifBlank { "Loadout" }
                val skin = FighterSkinId.fromNameOrDefault(parts[2].trim())
                val hue = VfxHueId.fromNameOrDefault(parts[3].trim())
                val ai = AiRivalStyle.entries.firstOrNull { it.name == parts[4].trim() } ?: AiRivalStyle.BALANCED
                FighterLoadoutPreset(id, label, skin, hue, ai)
            }.take(MAX_PRESETS)
        }
    }
}

/**
 * Live scorecard shown during Training Lab scripted drill presets.
 */
data class TrainingDrillScorecard(
    val preset: TrainingDummyPreset,
    val landed: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val lastSuccessFrames: Int = 0
) {
    val isDrill: Boolean
        get() = preset == TrainingDummyPreset.DRILL_DEFENSE ||
            preset == TrainingDummyPreset.DRILL_ANTI_AIR ||
            preset == TrainingDummyPreset.DRILL_WHIFF_PUNISH ||
            preset == TrainingDummyPreset.DRILL_PARRY

    val goalHint: String
        get() = when (preset) {
            TrainingDummyPreset.DRILL_DEFENSE -> "Block High/Low Strings"
            TrainingDummyPreset.DRILL_ANTI_AIR -> "Intercept Jump-Ins"
            TrainingDummyPreset.DRILL_WHIFF_PUNISH -> "Punish Recovery Whiffs"
            TrainingDummyPreset.DRILL_PARRY -> "Time ≤7f Perfect Blocks"
            else -> ""
        }
}
