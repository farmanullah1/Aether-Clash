package com.example

import com.example.engine.AdaptiveAiTracker
import com.example.engine.AiFighterProfile
import com.example.engine.TrainingRecorder
import com.example.model.ActionType
import com.example.model.CloudProfileSnapshot
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterRecord
import com.example.model.FighterState
import com.example.model.HapticFeedbackPolicy
import com.example.model.HapticImpactKind
import com.example.model.HeadToHeadRecord
import com.example.model.MilestoneCatalog
import com.example.model.PlayerInputState
import com.example.model.SpecialStyle
import com.example.model.StageCatalog
import com.example.model.TournamentBracketState
import com.example.model.TournamentRound
import com.example.model.mergeCloudProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveSevenFeaturesTest {

    @Test
    fun tournamentBracket_createsEightUniqueSeedsAndAdvancesToChampion() {
        val fighters = FighterCatalog.fighters.map { it.id }
        val stages = StageCatalog.stages.map { it.id }
        val playerId = fighters.first()

        var bracket = TournamentBracketState.create(
            playerFighterId = playerId,
            allFighterIds = fighters,
            allStageIds = stages,
            seed = 42L
        )
        assertEquals(8, bracket.seededFighterIds.toSet().size)
        assertEquals(4, bracket.quarterfinals.size)
        assertEquals(TournamentRound.QUARTERFINAL, bracket.currentRound)
        assertTrue(bracket.isActive)
        assertNotNull(bracket.currentPlayerMatch())

        // Win QF -> advances to SF with simulated CPU quarterfinals
        bracket = bracket.resolvePlayerMatch(playerWon = true, scoreEarned = 2000)
        assertEquals(TournamentRound.SEMIFINAL, bracket.currentRound)
        assertEquals(4, bracket.quarterfinals.count { it.isComplete })
        assertEquals(2, bracket.semifinals.size)
        assertEquals(2000, bracket.totalScore)

        // Win SF -> advances to Grand Final
        bracket = bracket.resolvePlayerMatch(playerWon = true, scoreEarned = 2500)
        assertEquals(TournamentRound.FINAL, bracket.currentRound)
        assertEquals(2, bracket.semifinals.count { it.isComplete })
        assertNotNull(bracket.grandFinal)

        // Win Final -> Champion!
        bracket = bracket.resolvePlayerMatch(playerWon = true, scoreEarned = 4000)
        assertTrue(bracket.championWon)
        assertFalse(bracket.eliminated)
        assertFalse(bracket.isActive)
        assertNull(bracket.currentPlayerMatch())
        assertEquals(8500, bracket.totalScore)
    }

    @Test
    fun tournamentBracket_lossEliminatesPlayerImmediately() {
        val fighters = FighterCatalog.fighters.map { it.id }
        val stages = StageCatalog.stages.map { it.id }
        val bracket = TournamentBracketState.create(
            playerFighterId = fighters.first(),
            allFighterIds = fighters,
            allStageIds = stages,
            seed = 99L
        )
        val afterLoss = bracket.resolvePlayerMatch(playerWon = false, scoreEarned = 100)
        assertTrue(afterLoss.eliminated)
        assertFalse(afterLoss.championWon)
        assertFalse(afterLoss.isActive)
        assertNull(afterLoss.currentPlayerMatch())
        assertEquals(100, afterLoss.totalScore)
    }

    @Test
    fun adaptiveAiTracker_easyIgnoresHabitsAndHardCountersTurtleAndJumper() {
        val fighter = FighterCatalog.fighters.first()
        val base = AiFighterProfile.forStyle(SpecialStyle.THUNDER_PALM_PROJECTILE)

        val turtleTracker = AdaptiveAiTracker()
        val idleState = FighterState(fighter = fighter, x = 0f, action = ActionType.IDLE)
        val guardingState = FighterState(fighter = fighter, x = 0f, action = ActionType.BLOCK)
        repeat(10) {
            turtleTracker.observe(idleState)
            turtleTracker.observe(guardingState)
        }

        val easyAdapted = turtleTracker.adaptProfile(base, Difficulty.EASY)
        assertEquals(base.grabBias, easyAdapted.grabBias, 0.0001f)

        val hardAdapted = turtleTracker.adaptProfile(base, Difficulty.HARD)
        assertTrue("Hard AI should raise grabBias vs guard turtle", hardAdapted.grabBias > base.grabBias)

        val jumpTracker = AdaptiveAiTracker()
        val jumpState = FighterState(fighter = fighter, x = 0f, y = 1.4f, action = ActionType.JUMP)
        repeat(10) {
            jumpTracker.observe(idleState)
            jumpTracker.observe(jumpState)
        }

        val hardAntiAir = jumpTracker.adaptProfile(base, Difficulty.HARD)
        assertTrue("Hard AI should raise antiAirBias vs frequent jumper", hardAntiAir.antiAirBias > base.antiAirBias)
    }

    @Test
    fun hapticFeedbackPolicy_enforcesCooldownsAndDisabledFlag() {
        val policy = HapticFeedbackPolicy()
        assertFalse(policy.shouldTrigger(HapticImpactKind.HEAVY_THUD, nowMs = 1000L, enabled = false))
        assertTrue(policy.shouldTrigger(HapticImpactKind.HEAVY_THUD, nowMs = 1000L, enabled = true))
        assertFalse(policy.shouldTrigger(HapticImpactKind.HEAVY_THUD, nowMs = 1040L, enabled = true))
        assertTrue(policy.shouldTrigger(HapticImpactKind.HEAVY_THUD, nowMs = 1100L, enabled = true))

        // Different impact kind is independently gated
        assertTrue(policy.shouldTrigger(HapticImpactKind.PARRY_RING, nowMs = 1045L, enabled = true))

        assertEquals(HapticImpactKind.PARRY_RING, HapticFeedbackPolicy.classifySpark(0.2f, isPerfectBlock = true))
        assertEquals(HapticImpactKind.HEAVY_THUD, HapticFeedbackPolicy.classifySpark(0.9f, isPerfectBlock = false))
        assertEquals(HapticImpactKind.LIGHT_TAP, HapticFeedbackPolicy.classifySpark(0.3f, isPerfectBlock = false))
    }

    @Test
    fun milestoneCatalog_evaluatesProgressAndUnlockSet() {
        val specs = MilestoneCatalog.evaluate(
            tournamentCrowns = 1,
            clearedTrialsCount = 6,
            survivalBestStreak = 4,
            fighterRecords = mapOf("seraph" to FighterRecord(wins = 5, losses = 1, highestCombo = 9)),
            headToHead = mapOf("seraph_vs_titan" to HeadToHeadRecord(wins = 3, losses = 1))
        )
        val byId = specs.associateBy { it.id }
        assertTrue(byId.getValue(MilestoneCatalog.FIRST_CROWN).unlocked)
        assertFalse(byId.getValue(MilestoneCatalog.TOURNAMENT_LEGEND).unlocked)
        assertEquals(1f / 3f, byId.getValue(MilestoneCatalog.TOURNAMENT_LEGEND).progressFraction, 0.01f)
        assertTrue(byId.getValue(MilestoneCatalog.TRIAL_ADEPT).unlocked)
        assertTrue(byId.getValue(MilestoneCatalog.COMBO_VIRTUOSO).unlocked)
        assertFalse(byId.getValue(MilestoneCatalog.RIVAL_HUNTER).unlocked)
    }

    @Test
    fun cloudMerge_combinesTournamentCrownsAndMilestonesMonotonically() {
        val local = CloudProfileSnapshot(
            tournamentCrowns = 2,
            unlockedMilestones = setOf(MilestoneCatalog.FIRST_CROWN, MilestoneCatalog.TRIAL_ADEPT)
        )
        val remote = CloudProfileSnapshot(
            tournamentCrowns = 4,
            unlockedMilestones = setOf(MilestoneCatalog.TOURNAMENT_LEGEND, MilestoneCatalog.COMBO_VIRTUOSO)
        )
        val merged = mergeCloudProfiles(local, remote)
        assertEquals(4, merged.tournamentCrowns)
        assertEquals(
            setOf(
                MilestoneCatalog.FIRST_CROWN,
                MilestoneCatalog.TRIAL_ADEPT,
                MilestoneCatalog.TOURNAMENT_LEGEND,
                MilestoneCatalog.COMBO_VIRTUOSO
            ),
            merged.unlockedMilestones
        )
    }

    @Test
    fun trainingRecorder_clearActiveSlotOnlyClearsSelectedSlot() {
        val recorder = TrainingRecorder()
        recorder.selectSlot(0)
        recorder.startRecording()
        recorder.recordFrame(PlayerInputState(moveX = 1f), dummyFacing = 1f)
        recorder.stop()

        recorder.selectSlot(1)
        recorder.startRecording()
        recorder.recordFrame(PlayerInputState(moveX = -1f), dummyFacing = 1f)
        recorder.stop()

        assertEquals(listOf(1, 1, 0), recorder.slotFrameCounts)
        recorder.clearActiveSlot()
        assertEquals(listOf(1, 0, 0), recorder.slotFrameCounts)
    }
}
