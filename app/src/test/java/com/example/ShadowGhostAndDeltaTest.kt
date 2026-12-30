package com.example

import com.example.engine.AiFighterProfile
import com.example.engine.CombatEngine
import com.example.engine.MatchReplayFrame
import com.example.engine.MatchReplayMetadata
import com.example.engine.MatchReplayTape
import com.example.engine.ReplayRunEntry
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.GameMode
import com.example.model.MatchDeltaSummary
import com.example.model.MatchTelemetry
import com.example.model.PlayerInputState
import com.example.model.ShadowGhostDna
import com.example.model.StageCatalog
import com.example.model.TrainingDrillPrescription
import com.example.model.TrainingDummyPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShadowGhostAndDeltaTest {

    @Test
    fun shadowGhostDna_distillsRushdownAndTurtleProfilesFromReplayTape() {
        val guardFrame = MatchReplayFrame.fromInputs(
            p1 = PlayerInputState(blockHeld = true),
            p2 = PlayerInputState()
        )
        val turtleTape = MatchReplayTape(
            metadata = MatchReplayMetadata(
                id = "rep_turtle",
                timestampMillis = 1000L,
                p1FighterId = "kaelen",
                p2FighterId = "titan",
                stageId = "ruined_sector",
                mode = GameMode.VERSUS,
                difficulty = Difficulty.NORMAL,
                isP2Human = false,
                stageHazardsEnabled = true,
                p1Won = true,
                p1RoundsWon = 2,
                p2RoundsWon = 0,
                grade = "A",
                totalFrames = 120
            ),
            runs = listOf(ReplayRunEntry(count = 120, frame = guardFrame))
        )
        val turtleDna = ShadowGhostDna.fromReplay(turtleTape, useP1 = true)
        assertEquals("TURTLE GHOST", turtleDna.styleTag)
        assertEquals("kaelen", turtleDna.fighterId)
        val turtleProfile = AiFighterProfile.fromGhostDna(turtleDna)
        assertEquals("TURTLE GHOST", turtleProfile.archetypeLabel)
        assertTrue(turtleProfile.blockPatienceDelta > 0f)

        val aggFrame = MatchReplayFrame.fromInputs(
            p1 = PlayerInputState(moveX = 1f, lightPressed = true, heavyPressed = false),
            p2 = PlayerInputState()
        )
        val rushTape = turtleTape.copy(
            metadata = turtleTape.metadata.copy(id = "rep_rush", p1FighterId = "seraph"),
            runs = listOf(ReplayRunEntry(count = 120, frame = aggFrame))
        )
        val rushDna = ShadowGhostDna.fromReplay(rushTape, useP1 = true)
        assertEquals("RUSHDOWN GHOST", rushDna.styleTag)
        assertTrue(rushDna.prefersCloseRange)
        assertTrue(rushDna.summaryLine.contains("AGG"))
    }

    @Test
    fun matchDeltaSummary_computesImprovementAndRegressions() {
        val prev = MatchTelemetry(
            p1FighterId = "seraph",
            p2FighterId = "titan",
            stageId = "ruined_sector",
            gameMode = GameMode.VERSUS,
            difficulty = Difficulty.NORMAL,
            p1Won = false,
            p1RoundsWon = 1,
            p2RoundsWon = 2,
            totalMatchSeconds = 75,
            p1DamageDealt = 400f,
            p2DamageDealt = 650f,
            p1MaxCombo = 3,
            p1LightHits = 6,
            p1HeavyHits = 2,
            p1SpecialsUsed = 2,
            p1SpecialsHit = 1,
            p1GrabsLanded = 1,
            p1UltimatesUsed = 0,
            p1BlocksSucceeded = 2,
            p1WhiffedAttacks = 6,
            p1PerfectBlocks = 0
        )
        val curr = prev.copy(
            p1Won = true,
            p1DamageDealt = 620f,
            p1MaxCombo = 6,
            p1PerfectBlocks = 2,
            p1WhiffedAttacks = 2,
            p1SpecialsHit = 2
        )
        val delta = MatchDeltaSummary.compute(curr, prev)
        assertEquals(220, delta.damageDelta)
        assertEquals(3, delta.maxComboDelta)
        assertEquals(2, delta.perfectBlockDelta)
        assertEquals(1, delta.specialHitDelta)
        assertTrue(delta.whiffRateDeltaPct < 0)
        assertTrue(delta.hasImprovement)
    }

    @Test
    fun trainingDrillPrescription_mapsWeaknessToCorrectPreset() {
        val noParry = MatchTelemetry(
            p1FighterId = "kaelen",
            p2FighterId = "mira",
            stageId = "neon_rooftop",
            gameMode = GameMode.VERSUS,
            difficulty = Difficulty.NORMAL,
            p1Won = false,
            p1RoundsWon = 0,
            p2RoundsWon = 2,
            totalMatchSeconds = 40,
            p1DamageDealt = 200f,
            p2DamageDealt = 500f,
            p1MaxCombo = 2,
            p1LightHits = 4,
            p1HeavyHits = 1,
            p1SpecialsUsed = 1,
            p1SpecialsHit = 0,
            p1GrabsLanded = 0,
            p1UltimatesUsed = 0,
            p1BlocksSucceeded = 1,
            p1WhiffedAttacks = 2,
            p1PerfectBlocks = 0
        )
        assertEquals(TrainingDummyPreset.DRILL_PARRY, TrainingDrillPrescription.recommend(noParry).preset)

        val highWhiff = noParry.copy(
            p1BlocksSucceeded = 5,
            p1PerfectBlocks = 2,
            p1WhiffedAttacks = 10,
            p1LightHits = 4,
            p1HeavyHits = 1
        )
        assertEquals(TrainingDummyPreset.DRILL_WHIFF_PUNISH, TrainingDrillPrescription.recommend(highWhiff).preset)

        val strongMatch = noParry.copy(
            p1BlocksSucceeded = 6,
            p1PerfectBlocks = 3,
            p1LightHits = 12,
            p1HeavyHits = 5,
            p1WhiffedAttacks = 1,
            p2HeavyHits = 1,
            p1MaxCombo = 7
        )
        assertEquals(TrainingDummyPreset.COUNTER_ATTACK, TrainingDrillPrescription.recommend(strongMatch).preset)
    }

    @Test
    fun combatEngine_startsGhostDuelWithActiveGhostLabelAndFullCornerHp() {
        val dna = ShadowGhostDna(
            replayId = "rep_test",
            fighterId = "seraph",
            sourceLabel = "SERAPH (P1) • Versus",
            styleTag = "RUSHDOWN GHOST",
            grade = "S",
            totalFrames = 600,
            aggression = 0.85f,
            guardRate = 0.25f,
            jumpRate = 0.15f,
            specialRate = 0.45f,
            heavyRate = 0.30f,
            grabRate = 0.20f,
            dodgeRate = 0.20f,
            prefersCloseRange = true
        )
        val engine = CombatEngine(
            onSfx = {},
            onAnnounce = {},
            onSpark = {}
        )
        val snap = engine.startMatch(
            p1Fighter = FighterCatalog.byId("kaelen"),
            p2Fighter = FighterCatalog.byId("seraph"),
            stageSpec = StageCatalog.byId("ruined_sector"),
            gameMode = GameMode.VERSUS,
            aiDifficulty = Difficulty.NORMAL,
            shadowGhostDna = dna
        )
        assertEquals(3, snap.leftCornerHp)
        assertEquals(3, snap.rightCornerHp)
        assertNotNull(snap.activeGhostLabel)
        assertTrue(snap.activeGhostLabel!!.contains("GHOST"))
    }
}
