package com.example.model

import kotlin.random.Random

/**
 * Pure-JVM 8-fighter single-elimination tournament bracket model.
 * Deterministic seeding, CPU vs CPU pairing simulation, and compact persistence serialization.
 */
enum class TournamentRound(val label: String, val stageNumber: Int, val matchCount: Int) {
    QUARTERFINAL("QUARTERFINAL", 1, 4),
    SEMIFINAL("SEMIFINAL", 2, 2),
    FINAL("GRAND FINAL", 3, 1);

    fun next(): TournamentRound? = when (this) {
        QUARTERFINAL -> SEMIFINAL
        SEMIFINAL -> FINAL
        FINAL -> null
    }
}

data class TournamentMatch(
    val round: TournamentRound,
    val slotIndex: Int,
    val fighterAId: String,
    val fighterBId: String,
    val winnerId: String? = null,
    val stageId: String = ""
) {
    val isComplete: Boolean get() = !winnerId.isNullOrBlank()
    fun contains(fighterId: String): Boolean = fighterAId == fighterId || fighterBId == fighterId
    fun opponentOf(fighterId: String): String = if (fighterAId == fighterId) fighterBId else fighterAId
}

data class TournamentBracketState(
    val seed: Long = 0L,
    val playerFighterId: String = "",
    val seededFighterIds: List<String> = emptyList(),
    val quarterfinals: List<TournamentMatch> = emptyList(),
    val semifinals: List<TournamentMatch> = emptyList(),
    val grandFinal: TournamentMatch? = null,
    val currentRound: TournamentRound = TournamentRound.QUARTERFINAL,
    val eliminated: Boolean = false,
    val championWon: Boolean = false,
    val totalScore: Int = 0,
    val bestOfFinal: Boolean = false
) {
    val isActive: Boolean get() = playerFighterId.isNotBlank() && quarterfinals.size == 4 && !eliminated && !championWon

    fun roundsToWinForCurrentRound(defaultRounds: Int = 2): Int =
        if (bestOfFinal && currentRound == TournamentRound.FINAL) 3 else defaultRounds.coerceIn(1, 3)

    fun matchesFor(round: TournamentRound): List<TournamentMatch> = when (round) {
        TournamentRound.QUARTERFINAL -> quarterfinals
        TournamentRound.SEMIFINAL -> semifinals
        TournamentRound.FINAL -> listOfNotNull(grandFinal)
    }

    fun currentPlayerMatch(): TournamentMatch? {
        if (!isActive) return null
        return matchesFor(currentRound).firstOrNull { !it.isComplete && it.contains(playerFighterId) }
    }

    fun currentOpponentId(): String? = currentPlayerMatch()?.opponentOf(playerFighterId)

    /**
     * Records the player's match result, simulates the sibling CPU matches in the same round,
     * and advances the bracket into the next round (or marks elimination / championship).
     */
    fun resolvePlayerMatch(playerWon: Boolean, scoreEarned: Int = 0): TournamentBracketState {
        val activeMatch = currentPlayerMatch() ?: return this
        val rng = Random(seed xor (currentRound.stageNumber * 31337L) xor totalScore.toLong())
        val updatedScore = totalScore + scoreEarned.coerceAtLeast(0)

        if (!playerWon) {
            val winner = activeMatch.opponentOf(playerFighterId)
            val resolvedMatch = activeMatch.copy(winnerId = winner)
            return replaceMatch(resolvedMatch).copy(
                eliminated = true,
                championWon = false,
                totalScore = updatedScore
            )
        }

        val resolvedPlayerMatch = activeMatch.copy(winnerId = playerFighterId)
        val afterPlayer = replaceMatch(resolvedPlayerMatch)

        if (currentRound == TournamentRound.FINAL) {
            return afterPlayer.copy(
                championWon = true,
                eliminated = false,
                totalScore = updatedScore
            )
        }

        // Simulate sibling CPU vs CPU matches in the current round
        val simulatedRound = afterPlayer.matchesFor(currentRound).map { match ->
            if (match.isComplete) {
                match
            } else {
                val winner = pickCpuWinner(match.fighterAId, match.fighterBId, rng)
                match.copy(winnerId = winner)
            }
        }

        return when (currentRound) {
            TournamentRound.QUARTERFINAL -> {
                val nextSemi = listOf(
                    TournamentMatch(
                        round = TournamentRound.SEMIFINAL,
                        slotIndex = 0,
                        fighterAId = simulatedRound[0].winnerId ?: simulatedRound[0].fighterAId,
                        fighterBId = simulatedRound[1].winnerId ?: simulatedRound[1].fighterAId,
                        stageId = pickStageForRound(TournamentRound.SEMIFINAL, 0, seed)
                    ),
                    TournamentMatch(
                        round = TournamentRound.SEMIFINAL,
                        slotIndex = 1,
                        fighterAId = simulatedRound[2].winnerId ?: simulatedRound[2].fighterAId,
                        fighterBId = simulatedRound[3].winnerId ?: simulatedRound[3].fighterAId,
                        stageId = pickStageForRound(TournamentRound.SEMIFINAL, 1, seed)
                    )
                )
                afterPlayer.copy(
                    quarterfinals = simulatedRound,
                    semifinals = nextSemi,
                    currentRound = TournamentRound.SEMIFINAL,
                    totalScore = updatedScore
                )
            }
            TournamentRound.SEMIFINAL -> {
                val finalMatch = TournamentMatch(
                    round = TournamentRound.FINAL,
                    slotIndex = 0,
                    fighterAId = simulatedRound[0].winnerId ?: simulatedRound[0].fighterAId,
                    fighterBId = simulatedRound[1].winnerId ?: simulatedRound[1].fighterAId,
                    stageId = pickStageForRound(TournamentRound.FINAL, 0, seed)
                )
                afterPlayer.copy(
                    semifinals = simulatedRound,
                    grandFinal = finalMatch,
                    currentRound = TournamentRound.FINAL,
                    totalScore = updatedScore
                )
            }
            TournamentRound.FINAL -> afterPlayer
        }
    }

    private fun replaceMatch(updated: TournamentMatch): TournamentBracketState = when (updated.round) {
        TournamentRound.QUARTERFINAL -> copy(
            quarterfinals = quarterfinals.map { if (it.slotIndex == updated.slotIndex) updated else it }
        )
        TournamentRound.SEMIFINAL -> copy(
            semifinals = semifinals.map { if (it.slotIndex == updated.slotIndex) updated else it }
        )
        TournamentRound.FINAL -> copy(grandFinal = updated)
    }

    fun serialize(): String = buildString {
        append("v1;")
        append(seed).append(';')
        append(playerFighterId).append(';')
        append(currentRound.name).append(';')
        append(if (eliminated) "1" else "0").append(';')
        append(if (championWon) "1" else "0").append(';')
        append(totalScore).append(';')
        append(if (bestOfFinal) "1" else "0").append(';')
        append(seededFighterIds.joinToString(",")).append(';')
        append(quarterfinals.joinToString("|") { encodeMatch(it) }).append(';')
        append(semifinals.joinToString("|") { encodeMatch(it) }).append(';')
        append(grandFinal?.let { encodeMatch(it) }.orEmpty())
    }

    private fun encodeMatch(m: TournamentMatch): String =
        "${m.round.name}:${m.slotIndex}:${m.fighterAId}:${m.fighterBId}:${m.winnerId.orEmpty()}:${m.stageId}"

    companion object {
        const val BRACKET_SIZE = 8

        fun create(
            playerFighterId: String,
            allFighterIds: List<String> = FighterCatalog.fighters.map { it.id },
            allStageIds: List<String> = StageCatalog.stages.map { it.id },
            seed: Long = System.currentTimeMillis(),
            bestOfFinal: Boolean = false
        ): TournamentBracketState {
            val rng = Random(seed)
            val others = allFighterIds
                .filter { it != playerFighterId }
                .shuffled(rng)
                .take(BRACKET_SIZE - 1)
            val seeds = listOf(playerFighterId) + others
            val safeStages = allStageIds.ifEmpty { listOf("neon_rooftop") }
            val qf = (0 until 4).map { idx ->
                TournamentMatch(
                    round = TournamentRound.QUARTERFINAL,
                    slotIndex = idx,
                    fighterAId = seeds.getOrElse(idx * 2) { playerFighterId },
                    fighterBId = seeds.getOrElse(idx * 2 + 1) { playerFighterId },
                    stageId = safeStages[rng.nextInt(safeStages.size)]
                )
            }
            return TournamentBracketState(
                seed = seed,
                playerFighterId = playerFighterId,
                seededFighterIds = seeds,
                quarterfinals = qf,
                semifinals = emptyList(),
                grandFinal = null,
                currentRound = TournamentRound.QUARTERFINAL,
                eliminated = false,
                championWon = false,
                totalScore = 0,
                bestOfFinal = bestOfFinal
            )
        }

        fun deserialize(raw: String?): TournamentBracketState? = runCatching {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split(';')
            if (parts.size < 12 || parts[0] != "v1") return null
            val seed = parts[1].toLong()
            val playerFighterId = parts[2].ifBlank { return null }
            val currentRound = TournamentRound.valueOf(parts[3])
            val eliminated = parts[4] == "1"
            val championWon = parts[5] == "1"
            val totalScore = parts[6].toInt().coerceAtLeast(0)
            val bestOfFinal = parts[7] == "1"
            val seeds = parts[8].split(',').filter { it.isNotBlank() }
            val qf = parts[9].split('|').mapNotNull { decodeMatch(it) }
            if (qf.size != 4) return null
            val sf = if (parts[10].isBlank()) emptyList() else parts[10].split('|').mapNotNull { decodeMatch(it) }
            val gf = if (parts[11].isBlank()) null else decodeMatch(parts[11])
            TournamentBracketState(
                seed = seed,
                playerFighterId = playerFighterId,
                seededFighterIds = seeds,
                quarterfinals = qf,
                semifinals = sf,
                grandFinal = gf,
                currentRound = currentRound,
                eliminated = eliminated,
                championWon = championWon,
                totalScore = totalScore,
                bestOfFinal = bestOfFinal
            )
        }.getOrNull()

        private fun decodeMatch(raw: String): TournamentMatch? {
            if (raw.isBlank()) return null
            val p = raw.split(':')
            if (p.size < 6) return null
            return runCatching {
                TournamentMatch(
                    round = TournamentRound.valueOf(p[0]),
                    slotIndex = p[1].toInt(),
                    fighterAId = p[2],
                    fighterBId = p[3],
                    winnerId = p[4].ifBlank { null },
                    stageId = p[5]
                )
            }.getOrNull()
        }

        private fun pickCpuWinner(aId: String, bId: String, rng: Random): String {
            val aSpec = FighterCatalog.fighters.find { it.id == aId }
            val bSpec = FighterCatalog.fighters.find { it.id == bId }
            val aScore = (((aSpec?.statSpeed ?: 5) + (aSpec?.statPower ?: 5)) * 0.5f) + rng.nextFloat() * 3.5f
            val bScore = (((bSpec?.statSpeed ?: 5) + (bSpec?.statPower ?: 5)) * 0.5f) + rng.nextFloat() * 3.5f
            return if (aScore >= bScore) aId else bId
        }

        private fun pickStageForRound(round: TournamentRound, slot: Int, seed: Long): String {
            val stages = StageCatalog.stages
            if (stages.isEmpty()) return "neon_rooftop"
            if (round == TournamentRound.FINAL) {
                return stages.firstOrNull { it.id == "final_throne" }?.id ?: stages.last().id
            }
            val idx = ((seed ushr (slot + round.stageNumber * 3)).toInt().and(0x7FFF)) % stages.size
            return stages[idx].id
        }
    }
}
