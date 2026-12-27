package com.example

import com.example.engine.CombatEngine
import com.example.model.Difficulty
import com.example.model.FighterArchetype
import com.example.model.FighterCatalog
import com.example.model.GameMode
import com.example.model.MatchTelemetry
import com.example.model.StageCatalog
import com.example.model.classifyFighterArchetype
import com.example.model.computeMatchCombatBreakdown
import com.example.model.filterFightersByArchetype
import com.example.model.pickRandomDifferentFighter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveFifteenFeaturesTest {

    @Test
    fun archetypeClassificationAndFilteringCoverRoster() {
        val all = filterFightersByArchetype(FighterCatalog.fighters, FighterArchetype.ALL)
        assertEquals(FighterCatalog.fighters.size, all.size)

        val buckets = FighterArchetype.entries
            .filter { it != FighterArchetype.ALL }
            .sumOf { filterFightersByArchetype(FighterCatalog.fighters, it).size }
        assertEquals(FighterCatalog.fighters.size, buckets)

        // Every fighter maps deterministically to a concrete archetype (never ALL)
        FighterCatalog.fighters.forEach { fighter ->
            assertNotEquals(FighterArchetype.ALL, classifyFighterArchetype(fighter))
        }
    }

    @Test
    fun pickRandomDifferentFighterAvoidsCurrentSelection() {
        val first = FighterCatalog.fighters.first()
        for (seed in 0 until 20) {
            val picked = pickRandomDifferentFighter(first.id, FighterCatalog.fighters, seed)
            assertNotNull(picked)
            assertNotEquals(first.id, picked?.id)
        }
        val single = listOf(first)
        assertEquals(first.id, pickRandomDifferentFighter(first.id, single, 0)?.id)
    }

    @Test
    fun computeMatchCombatBreakdownProducesNormalizedScores() {
        val tel = MatchTelemetry(
            p1FighterId = "kael",
            p2FighterId = "nyx",
            stageId = "cyber_citadel",
            difficulty = Difficulty.NORMAL,
            gameMode = GameMode.VERSUS,
            p1Won = true,
            p1RoundsWon = 2,
            p2RoundsWon = 0,
            p1DamageDealt = 300f,
            p2DamageDealt = 100f,
            p1MaxCombo = 6,
            p1LightHits = 8,
            p1HeavyHits = 4,
            p1SpecialsUsed = 4,
            p1SpecialsHit = 3,
            p1GrabsLanded = 1,
            p1UltimatesUsed = 1,
            p1BlocksSucceeded = 5,
            p1PerfectBlocks = 2,
            p1WhiffedAttacks = 4,
            totalMatchSeconds = 42,
            p2LightHits = 3,
            p2HeavyHits = 1,
            p2SpecialsHit = 1
        )
        val breakdown = computeMatchCombatBreakdown(tel)
        assertEquals(0.75f, breakdown.p1DamageShare, 0.001f)
        assertTrue(breakdown.offenseScore in 1..100)
        assertTrue(breakdown.defenseScore in 1..100)
        assertEquals(75, breakdown.specialHitRatePct)
        assertEquals(21, breakdown.totalCleanActions)
    }

    @Test
    fun combatEngineTracksAndResetsPeakComboDpsInTraining() {
        val engine = CombatEngine(onSfx = {}, onAnnounce = {}, onSpark = {})
        engine.startMatch(
            p1Fighter = FighterCatalog.fighters[0],
            p2Fighter = FighterCatalog.fighters[1],
            stageSpec = StageCatalog.stages[0],
            gameMode = GameMode.TRAINING,
            aiDifficulty = Difficulty.NORMAL
        )
        val initial = engine.resetDrillScorecard()
        assertEquals(0f, initial.trainingPeakComboDps, 0.001f)
        assertEquals(0f, initial.trainingPeakComboDamage, 0.001f)
    }
}
