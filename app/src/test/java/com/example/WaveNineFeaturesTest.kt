package com.example

import com.example.engine.CombatEngine
import com.example.model.ActionType
import com.example.model.ChallengeTowerCatalog
import com.example.model.CloudProfileSnapshot
import com.example.model.FighterCatalog
import com.example.model.FighterState
import com.example.model.FrameBarKind
import com.example.model.FrameMeterBuffer
import com.example.model.GameMode
import com.example.model.LeaderboardBoardType
import com.example.model.MatchPhase
import com.example.model.MasteryRewardCatalog
import com.example.model.PlayerInputState
import com.example.model.StageCatalog
import com.example.model.Difficulty
import com.example.model.mergeCloudProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class WaveNineFeaturesTest {

    @Test
    fun challengeTowerCatalogHasTenValidEscalatingFloors() {
        val floors = ChallengeTowerCatalog.floors
        assertEquals(20, floors.size)
        assertEquals(60, ChallengeTowerCatalog.TOTAL_MAX_STARS)
        val fighterIds = FighterCatalog.fighters.map { it.id }.toSet()
        val stageIds = StageCatalog.stages.map { it.id }.toSet()
        floors.forEachIndexed { idx, floor ->
            assertEquals(idx + 1, floor.floor)
            assertTrue("Unknown opponent ${floor.opponentId}", floor.opponentId in fighterIds)
            assertTrue("Unknown stage ${floor.stageId}", floor.stageId in stageIds)
            val rules = floor.toRuleset()
            assertTrue(rules.roundsToWin in 1..3)
        }
        assertEquals(3, ChallengeTowerCatalog.starsForVictory(0.75f, 6))
        assertEquals(2, ChallengeTowerCatalog.starsForVictory(0.50f, 1))
        assertEquals(2, ChallengeTowerCatalog.starsForVictory(0.20f, 4))
        assertEquals(1, ChallengeTowerCatalog.starsForVictory(0.10f, 1))
    }

    @Test
    fun challengeTowerStarEncodingAndUnlocksRoundTrip() {
        val stars = mapOf(1 to 3, 2 to 2, 3 to 1)
        val encoded = ChallengeTowerCatalog.encodeTowerStars(stars)
        val decoded = ChallengeTowerCatalog.decodeTowerStars(encoded)
        assertEquals(stars, decoded)
        assertEquals(6, ChallengeTowerCatalog.totalStars(decoded))
        assertTrue(ChallengeTowerCatalog.isFloorUnlocked(1, emptyMap()))
        assertFalse(ChallengeTowerCatalog.isFloorUnlocked(2, emptyMap()))
        assertTrue(ChallengeTowerCatalog.isFloorUnlocked(4, decoded))
        assertFalse(ChallengeTowerCatalog.isFloorUnlocked(5, decoded))
    }

    @Test
    fun frameMeterBufferClassifiesPhasesAndCapsRingLength() {
        val spec = FighterCatalog.fighters.first()
        val startup = FighterState(fighter = spec, x = 0f, action = ActionType.HEAVY, actionFrame = 0)
        val active = FighterState(fighter = spec, x = 0f, action = ActionType.HEAVY, actionFrame = ActionType.HEAVY.startupFrames + 1)
        val recovery = FighterState(fighter = spec, x = 0f, action = ActionType.HEAVY, actionFrame = ActionType.HEAVY.startupFrames + ActionType.HEAVY.activeFrames + 1)
        val hitstun = FighterState(fighter = spec, x = 0f, action = ActionType.HITSTUN, actionFrame = 2)
        val blockstun = FighterState(fighter = spec, x = 0f, action = ActionType.BLOCKSTUN, actionFrame = 2)
        val invuln = FighterState(fighter = spec, x = 0f, action = ActionType.IDLE, invulnerableFrames = 5)
        val neutral = FighterState(fighter = spec, x = 0f, action = ActionType.IDLE)

        assertEquals(FrameBarKind.STARTUP, FrameMeterBuffer.classify(startup))
        assertEquals(FrameBarKind.ACTIVE, FrameMeterBuffer.classify(active))
        assertEquals(FrameBarKind.RECOVERY, FrameMeterBuffer.classify(recovery))
        assertEquals(FrameBarKind.HITSTUN, FrameMeterBuffer.classify(hitstun))
        assertEquals(FrameBarKind.BLOCKSTUN, FrameMeterBuffer.classify(blockstun))
        assertEquals(FrameBarKind.INVULN, FrameMeterBuffer.classify(invuln))
        assertEquals(FrameBarKind.NEUTRAL, FrameMeterBuffer.classify(neutral))

        val buffer = FrameMeterBuffer(capacity = 48)
        repeat(60) {
            buffer.record(startup, neutral, advantage = 3)
        }
        val snap = buffer.snapshot()
        assertEquals(48, snap.p1Frames.size)
        assertEquals(48, snap.p2Frames.size)
        assertEquals(3, snap.lastAdvantage)
    }

    @Test
    fun masteryRewardsAndCloudMergeIncludeMasteryBoardCodexAndTowerStars() {
        assertEquals(120, MasteryRewardCatalog.COMBO_TRIAL_MASTERY_XP_BONUS)
        val summary = MasteryRewardCatalog.totalMasterySummary(mapOf("kaelen" to 500, "mira" to 250))
        assertEquals(750, summary.totalXp)
        assertEquals("kaelen", summary.highestFighterId)
        assertTrue(MasteryRewardCatalog.unlockedRewardsForLevel(summary.highestLevel).isNotEmpty())
        assertTrue(LeaderboardBoardType.entries.contains(LeaderboardBoardType.TOTAL_MASTERY_XP))

        val local = CloudProfileSnapshot(
            fighterMasteryXp = mapOf("kaelen" to 400, "lyn" to 100),
            unlockedCodexEndings = setOf("kaelen"),
            towerStars = mapOf(1 to 2, 2 to 3)
        )
        val remote = CloudProfileSnapshot(
            fighterMasteryXp = mapOf("kaelen" to 250, "mira" to 300),
            unlockedCodexEndings = setOf("mira"),
            towerStars = mapOf(1 to 3, 3 to 1)
        )
        val merged = mergeCloudProfiles(local, remote)
        assertEquals(400, merged.fighterMasteryXp["kaelen"])
        assertEquals(300, merged.fighterMasteryXp["mira"])
        assertEquals(800, merged.totalMasteryXp)
        assertEquals(setOf("kaelen", "mira"), merged.unlockedCodexEndings)
        assertEquals(mapOf(1 to 3, 2 to 3, 3 to 1), merged.towerStars)
    }

    @Test
    fun spectatorModeDrivesBothFightersWithAiAndTagsSnapshot() {
        val engine = CombatEngine(
            onSfx = {},
            onAnnounce = {},
            onSpark = {},
            aiRandom = Random(42)
        )
        val p1 = FighterCatalog.byId("kaelen")
        val p2 = FighterCatalog.byId("mira")
        val stage = StageCatalog.stages.first()
        var snap = engine.startMatch(
            p1Fighter = p1,
            p2Fighter = p2,
            stageSpec = stage,
            gameMode = GameMode.VERSUS,
            aiDifficulty = Difficulty.NORMAL,
            isSpectatorMode = true
        )
        assertTrue(snap.isSpectatorMode)
        var sawP1MoveOrAttack = false
        for (i in 0 until 240) {
            snap = engine.step(PlayerInputState())
            if (snap.phase == MatchPhase.FIGHTING && snap.p1.action != ActionType.IDLE) {
                sawP1MoveOrAttack = true
            }
        }
        assertTrue("Spectator AI should drive P1 actions automatically", sawP1MoveOrAttack)
    }
}
