package com.example.model

import com.example.engine.MatchReplayTape
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure-JVM behavioral DNA distilled from a saved [MatchReplayTape].
 * Feeds directly into the 60 Hz AI brain so players can duel their past self offline.
 */
data class ShadowGhostDna(
    val replayId: String,
    val fighterId: String,
    val sourceLabel: String,
    val styleTag: String,
    val grade: String,
    val totalFrames: Int,
    val aggression: Float,
    val guardRate: Float,
    val jumpRate: Float,
    val specialRate: Float,
    val heavyRate: Float,
    val grabRate: Float,
    val dodgeRate: Float,
    val prefersCloseRange: Boolean
) {
    val summaryLine: String
        get() = "AGG ${(aggression * 100).roundToInt()}% • GRD ${(guardRate * 100).roundToInt()}% • SP ${(specialRate * 100).roundToInt()}%"

    companion object {
        fun fromReplay(tape: MatchReplayTape, useP1: Boolean = true): ShadowGhostDna {
            var activeFrames = 0
            var moveSamples = 0
            var attackSamples = 0
            var blockSamples = 0
            var jumpSamples = 0
            var specialSamples = 0
            var heavySamples = 0
            var grabSamples = 0
            var dodgeSamples = 0
            var forwardBias = 0f

            for (run in tape.runs) {
                val count = run.count.coerceAtLeast(0)
                if (count == 0) continue
                val inp = if (useP1) run.frame.toP1Input() else run.frame.toP2Input()
                activeFrames += count
                if (abs(inp.moveX) > 0.25f) {
                    moveSamples += count
                    forwardBias += if (useP1) inp.moveX * count else -inp.moveX * count
                }
                if (inp.blockHeld) blockSamples += count
                if (inp.jumpPressed || inp.upHeld) jumpSamples += count
                if (inp.specialPressed || inp.exSpecialPressed) specialSamples += count
                if (inp.heavyPressed) heavySamples += count
                if (inp.grabPressed) grabSamples += count
                if (inp.dodgeTrigger) dodgeSamples += count
                if (inp.lightPressed || inp.heavyPressed || inp.specialPressed || inp.exSpecialPressed || inp.grabPressed) {
                    attackSamples += count
                }
            }

            val denom = activeFrames.coerceAtLeast(1).toFloat()
            val agg = ((attackSamples * 4.5f + moveSamples * 0.35f) / denom).coerceIn(0.15f, 0.95f)
            val guard = ((blockSamples * 1.4f) / denom).coerceIn(0.05f, 0.92f)
            val jump = ((jumpSamples * 3.0f) / denom).coerceIn(0.03f, 0.75f)
            val special = ((specialSamples * 9.0f) / denom).coerceIn(0.05f, 0.85f)
            val heavy = ((heavySamples * 7.5f) / denom).coerceIn(0.05f, 0.80f)
            val grab = ((grabSamples * 10.0f) / denom).coerceIn(0.05f, 0.85f)
            val dodge = ((dodgeSamples * 9.0f) / denom).coerceIn(0.04f, 0.75f)
            val prefersClose = (forwardBias / denom) >= -0.04f

            val style = when {
                guard >= 0.45f -> "TURTLE GHOST"
                grab >= 0.38f -> "GRAPPLER GHOST"
                special >= 0.42f -> "ZONER GHOST"
                agg >= 0.65f -> "RUSHDOWN GHOST"
                jump >= 0.35f -> "AERIAL GHOST"
                else -> "BALANCED GHOST"
            }

            val fighterId = if (useP1) tape.metadata.p1FighterId else tape.metadata.p2FighterId
            val sideTag = if (useP1) "P1" else "P2"
            return ShadowGhostDna(
                replayId = tape.metadata.id,
                fighterId = fighterId,
                sourceLabel = "${FighterCatalog.byId(fighterId).name.uppercase()} ($sideTag) • ${tape.metadata.mode.label}",
                styleTag = style,
                grade = tape.metadata.grade,
                totalFrames = activeFrames,
                aggression = agg,
                guardRate = guard,
                jumpRate = jump,
                specialRate = special,
                heavyRate = heavy,
                grabRate = grab,
                dodgeRate = dodge,
                prefersCloseRange = prefersClose
            )
        }
    }
}

/**
 * Pure computed match-over-match telemetry delta comparing the completed match
 * against the player's immediately preceding bout.
 */
data class MatchDeltaSummary(
    val damageDelta: Int,
    val maxComboDelta: Int,
    val perfectBlockDelta: Int,
    val whiffRateDeltaPct: Int,
    val specialHitDelta: Int
) {
    val hasImprovement: Boolean
        get() = damageDelta > 0 || maxComboDelta > 0 || perfectBlockDelta > 0 || whiffRateDeltaPct < 0

    companion object {
        fun compute(current: MatchTelemetry, previous: MatchTelemetry): MatchDeltaSummary {
            val curTotal = (current.p1LightHits + current.p1HeavyHits + current.p1SpecialsHit + current.p1WhiffedAttacks).coerceAtLeast(1)
            val prevTotal = (previous.p1LightHits + previous.p1HeavyHits + previous.p1SpecialsHit + previous.p1WhiffedAttacks).coerceAtLeast(1)
            val curWhiffPct = ((current.p1WhiffedAttacks * 100f) / curTotal).roundToInt()
            val prevWhiffPct = ((previous.p1WhiffedAttacks * 100f) / prevTotal).roundToInt()
            return MatchDeltaSummary(
                damageDelta = (current.p1DamageDealt - previous.p1DamageDealt).roundToInt(),
                maxComboDelta = current.p1MaxCombo - previous.p1MaxCombo,
                perfectBlockDelta = current.p1PerfectBlocks - previous.p1PerfectBlocks,
                whiffRateDeltaPct = curWhiffPct - prevWhiffPct,
                specialHitDelta = current.p1SpecialsHit - previous.p1SpecialsHit
            )
        }
    }
}

/**
 * Recommends the highest-value Training Lab drill preset from a completed match's telemetry
 * so post-match coaching converts directly into a one-tap practice loop.
 */
data class PrescribedTrainingDrill(
    val preset: TrainingDummyPreset,
    val label: String,
    val reason: String
)

object TrainingDrillPrescription {
    fun recommend(telemetry: MatchTelemetry): PrescribedTrainingDrill {
        val totalAttacks = (telemetry.p1LightHits + telemetry.p1HeavyHits + telemetry.p1SpecialsHit + telemetry.p1WhiffedAttacks).coerceAtLeast(1)
        val whiffPct = (telemetry.p1WhiffedAttacks * 100f) / totalAttacks
        return when {
            telemetry.p1PerfectBlocks == 0 && telemetry.p1BlocksSucceeded < 3 -> PrescribedTrainingDrill(
                preset = TrainingDummyPreset.DRILL_PARRY,
                label = "DRILL: PARRY TIMING",
                reason = "Sharpen defensive timing to flip pressure into frame advantage."
            )
            whiffPct >= 34f -> PrescribedTrainingDrill(
                preset = TrainingDummyPreset.DRILL_WHIFF_PUNISH,
                label = "DRILL: WHIFF PUNISH",
                reason = "Trim your ${whiffPct.roundToInt()}% whiff rate with spacing discipline."
            )
            telemetry.p1BlocksSucceeded < 2 && telemetry.p2DamageDealt > telemetry.p1DamageDealt -> PrescribedTrainingDrill(
                preset = TrainingDummyPreset.DRILL_DEFENSE,
                label = "DRILL: GUARD STRING",
                reason = "Lock down high/low defense against heavy opponent pressure."
            )
            telemetry.p2HeavyHits >= 4 -> PrescribedTrainingDrill(
                preset = TrainingDummyPreset.DRILL_ANTI_AIR,
                label = "DRILL: ANTI-AIR",
                reason = "Shut down aggressive approaches before combos begin."
            )
            else -> PrescribedTrainingDrill(
                preset = TrainingDummyPreset.COUNTER_ATTACK,
                label = "DRILL: COUNTER COMBOS",
                reason = "Convert openings into higher damage past your ${telemetry.p1MaxCombo}x peak."
            )
        }
    }
}

/**
 * Escalating threat tier for a Shadow Ghost rival based on its W/L history against the player.
 */
enum class GhostRivalTier(
    val label: String,
    val guardBonus: Float,
    val rushBonus: Float,
    val exBonus: Float
) {
    ECHO("ECHO", 0.00f, 0.00f, 0.00f),
    VETERAN("VETERAN", 0.05f, 0.04f, 0.04f),
    APEX("APEX", 0.10f, 0.08f, 0.08f),
    NEMESIS("NEMESIS", 0.15f, 0.12f, 0.14f);

    companion object {
        fun fromRecord(ghostWins: Int, ghostLosses: Int): GhostRivalTier {
            val total = ghostWins + ghostLosses
            return when {
                ghostWins >= 5 || (total >= 6 && ghostWins > ghostLosses + 1) -> NEMESIS
                ghostWins >= 3 || total >= 5 -> APEX
                ghostWins >= 1 || total >= 2 -> VETERAN
                else -> ECHO
            }
        }
    }
}

/**
 * Persisted win/loss tracker from the Shadow Ghost's perspective.
 */
data class GhostRivalRecord(
    val replayId: String,
    val ghostWins: Int = 0,
    val ghostLosses: Int = 0
) {
    val tier: GhostRivalTier get() = GhostRivalTier.fromRecord(ghostWins, ghostLosses)
    val totalMatches: Int get() = ghostWins + ghostLosses
    val summaryLabel: String get() = "${tier.label} • ${ghostWins}W-${ghostLosses}L"

    companion object {
        fun encodeMap(map: Map<String, GhostRivalRecord>): String =
            map.values.joinToString(";") { "${it.replayId}:${it.ghostWins}:${it.ghostLosses}" }

        fun decodeMap(raw: String?): Map<String, GhostRivalRecord> {
            if (raw.isNullOrBlank()) return emptyMap()
            return raw.split(";").mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size != 3 || parts[0].isBlank()) return@mapNotNull null
                val w = parts[1].toIntOrNull()?.coerceAtLeast(0) ?: return@mapNotNull null
                val l = parts[2].toIntOrNull()?.coerceAtLeast(0) ?: return@mapNotNull null
                parts[0] to GhostRivalRecord(parts[0], w, l)
            }.toMap()
        }
    }
}

/**
 * Pure-JVM offline-shareable checksummed codec for ShadowGhostDna strings.
 * Format: AETHER-GHOST:<fighterId>|<style>|<grade>|<agg,grd,jmp,sp,hvy,grb,dge>|<close:1/0>|<crc4>
 */
object GhostDnaCodec {
    const val PREFIX = "AETHER-GHOST:"

    fun encode(dna: ShadowGhostDna): String {
        fun q(v: Float): Int = (v.coerceIn(0f, 1f) * 100f).roundToInt().coerceIn(0, 100)
        val payload = listOf(
            dna.fighterId.lowercase().filter { it.isLetterOrDigit() || it == '_' },
            dna.styleTag.replace("|", "").replace(":", "").trim().ifBlank { "BALANCED GHOST" },
            dna.grade.take(2).uppercase().ifBlank { "A" },
            listOf(
                q(dna.aggression),
                q(dna.guardRate),
                q(dna.jumpRate),
                q(dna.specialRate),
                q(dna.heavyRate),
                q(dna.grabRate),
                q(dna.dodgeRate)
            ).joinToString(","),
            if (dna.prefersCloseRange) "1" else "0"
        ).joinToString("|")
        return "$PREFIX$payload|${checksum4(payload)}"
    }

    fun decode(rawCode: String): ShadowGhostDna? {
        val trimmed = rawCode.trim()
        if (!trimmed.startsWith(PREFIX)) return null
        val body = trimmed.removePrefix(PREFIX)
        val lastSep = body.lastIndexOf('|')
        if (lastSep <= 0 || lastSep >= body.length - 1) return null
        val payload = body.substring(0, lastSep)
        val givenCrc = body.substring(lastSep + 1).uppercase()
        if (givenCrc != checksum4(payload)) return null

        val parts = payload.split("|")
        if (parts.size != 5) return null
        val fighterId = parts[0]
        if (FighterCatalog.fighters.none { it.id == fighterId }) return null
        val styleTag = parts[1].ifBlank { "IMPORTED GHOST" }
        val grade = parts[2].ifBlank { "A" }
        val rates = parts[3].split(",").map { it.toIntOrNull() }
        if (rates.size != 7 || rates.any { it == null }) return null
        val closeFlag = parts[4]
        if (closeFlag != "0" && closeFlag != "1") return null

        val f = FighterCatalog.byId(fighterId)
        val idSuffix = givenCrc.lowercase()
        return ShadowGhostDna(
            replayId = "ghost_code_${fighterId}_$idSuffix",
            fighterId = fighterId,
            sourceLabel = "${f.name.uppercase()} • SHARED CODE",
            styleTag = styleTag,
            grade = grade,
            totalFrames = 0,
            aggression = (rates[0]!! / 100f).coerceIn(0.15f, 0.95f),
            guardRate = (rates[1]!! / 100f).coerceIn(0.05f, 0.92f),
            jumpRate = (rates[2]!! / 100f).coerceIn(0.03f, 0.75f),
            specialRate = (rates[3]!! / 100f).coerceIn(0.05f, 0.85f),
            heavyRate = (rates[4]!! / 100f).coerceIn(0.05f, 0.80f),
            grabRate = (rates[5]!! / 100f).coerceIn(0.05f, 0.85f),
            dodgeRate = (rates[6]!! / 100f).coerceIn(0.04f, 0.75f),
            prefersCloseRange = closeFlag == "1"
        )
    }

    fun encodeList(codes: List<String>): String = codes.joinToString("\n")

    fun decodeList(raw: String?): List<ShadowGhostDna> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { decode(it) }
            .distinctBy { it.replayId }
            .toList()
    }

    private fun checksum4(payload: String): String {
        var crc = 0xFFFF
        for (ch in payload) {
            crc = crc xor (ch.code shl 8)
            repeat(8) {
                crc = if ((crc and 0x8000) != 0) ((crc shl 1) xor 0x1021) and 0xFFFF else (crc shl 1) and 0xFFFF
            }
        }
        return crc.toString(16).uppercase().padStart(4, '0')
    }
}

