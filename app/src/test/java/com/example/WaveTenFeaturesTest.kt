package com.example

import com.example.engine.CombatEngine
import com.example.model.AiRivalStyle
import com.example.model.ChallengeTowerCatalog
import com.example.model.CloudProfileSnapshot
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.GameMode
import com.example.model.LeaderboardBoardType
import com.example.model.MatchPhase
import com.example.model.PlayerInputState
import com.example.model.StageCatalog
import com.example.model.TrainingDummyPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class WaveTenFeaturesTest {

    @Test
    fun towerHasTwentyValidFloorsWithBossRushFinale() {
        val floors = ChallengeTowerCatalog.floors
        assertEquals(20, floors.size)
        assertEquals(60, ChallengeTowerCatalog.TOTAL_MAX_STARS)
        val fighterIds = FighterCatalog.fighters.map { it.id }.toSet()
        val stageIds = StageCatalog.stages.map { it.id }.toSet()
        val bossRush = floors.filter { it.floor in 16..20 }
        assertEquals(5, bossRush.size)
        floors.forEach { f ->
            assertTrue("Invalid opponent ${f.opponentId} on floor ${f.floor}", f.opponentId in fighterIds)
            assertTrue("Invalid stage ${f.stageId} on floor ${f.floor}", f.stageId in stageIds)
        }
        assertTrue(bossRush.all { it.difficulty == Difficulty.HARD })
    }

    @Test
    fun towerStarsLeaderboardBoardAndCapWorkProperly() {
        assertTrue(LeaderboardBoardType.entries.contains(LeaderboardBoardType.TOWER_STARS))
        val cappedProfile = CloudProfileSnapshot(
            towerStars = (1..25).associateWith { 3 }
        )
        assertEquals(60, cappedProfile.totalTowerStars)
        val partialProfile = CloudProfileSnapshot(
            towerStars = mapOf(1 to 3, 2 to 2, 3 to 1)
        )
        assertEquals(6, partialProfile.totalTowerStars)
    }

    @Test
    fun aiRivalStylesHaveDistinctBiasesAndRunCleanlyInEngine() {
        assertEquals(5, AiRivalStyle.entries.size)
        assertTrue(AiRivalStyle.AGGRESSIVE.rushDelta > AiRivalStyle.DEFENSIVE.rushDelta)
        assertTrue(AiRivalStyle.DEFENSIVE.blockDelta > AiRivalStyle.AGGRESSIVE.blockDelta)
        assertTrue(AiRivalStyle.ZONER.zoneDelta > AiRivalStyle.GRAPPLER.zoneDelta)
        assertTrue(AiRivalStyle.GRAPPLER.grabDelta > AiRivalStyle.ZONER.grabDelta)

        val engine = CombatEngine(onSfx = {}, onAnnounce = {}, onSpark = {}, aiRandom = Random(7))
        val p1 = FighterCatalog.fighters[0]
        val p2 = FighterCatalog.fighters[1]
        val stage = StageCatalog.stages.first()
        var snap = engine.startMatch(
            p1Fighter = p1,
            p2Fighter = p2,
            stageSpec = stage,
            gameMode = GameMode.VERSUS,
            aiDifficulty = Difficulty.NORMAL,
            p2RivalStyle = AiRivalStyle.AGGRESSIVE
        )
        for (i in 0 until 120) {
            snap = engine.step(PlayerInputState())
        }
        assertTrue(snap.phase == MatchPhase.INTRO || snap.phase == MatchPhase.FIGHTING)
    }

    @Test
    fun newTrainingDrillsExecuteWithoutErrors() {
        val drills = listOf(
            TrainingDummyPreset.DRILL_DEFENSE,
            TrainingDummyPreset.DRILL_ANTI_AIR,
            TrainingDummyPreset.DRILL_WHIFF_PUNISH,
            TrainingDummyPreset.DRILL_PARRY
        )
        val p1 = FighterCatalog.fighters[0]
        val p2 = FighterCatalog.fighters[1]
        val stage = StageCatalog.stages.first()
        drills.forEach { drill ->
            val engine = CombatEngine(onSfx = {}, onAnnounce = {}, onSpark = {}, aiRandom = Random(11))
            var snap = engine.startMatch(
                p1Fighter = p1,
                p2Fighter = p2,
                stageSpec = stage,
                gameMode = GameMode.TRAINING,
                aiDifficulty = Difficulty.NORMAL,
                dummyPreset = drill
            )
            repeat(150) {
                snap = engine.step(PlayerInputState())
            }
            assertTrue("Drill $drill should stay in active phase", snap.phase == MatchPhase.INTRO || snap.phase == MatchPhase.FIGHTING)
        }
    }
}
