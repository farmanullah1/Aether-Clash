package com.example

import com.example.engine.CombatEngine
import com.example.engine.MatchReplayRecorder
import com.example.engine.MatchReplayTape
import com.example.model.CloudProfileSnapshot
import com.example.model.CustomTouchLayout
import com.example.model.DailyChallengeCatalog
import com.example.model.DailyChallengeProgress
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterRecord
import com.example.model.GameMode
import com.example.model.PlayerInputState
import com.example.model.StageCatalog
import com.example.model.TouchControlId
import com.example.model.TouchControlPlacement
import com.example.model.TouchLayoutPreset
import com.example.model.mergeCloudProfiles
import com.example.model.sanitizeDisplayName
import com.example.ui.components.AetherWindowWidthClass
import com.example.ui.components.classifyWidthDp
import com.example.ui.components.isPortraitContainer
import com.example.ui.components.shouldUseNavRail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveFourPureJvmTest {

    @Test
    fun replay_encodeDecodeRoundTrip_preservesMetadataAndRuns() {
        val recorder = MatchReplayRecorder()
        val p1Walk = PlayerInputState(moveX = 0.8f, lightPressed = true)
        val p2Block = PlayerInputState(moveX = -0.25f, blockHeld = true)
        repeat(15) { recorder.recordFrame(roundNumber = 1, p1Input = p1Walk, p2Input = p2Block) }
        repeat(10) { recorder.recordFrame(roundNumber = 2, p1Input = PlayerInputState(specialPressed = true), p2Input = PlayerInputState(dodgeTrigger = true)) }

        val original = recorder.buildTape(
            id = "rep_001",
            timestampMillis = 1_766_390_000_000L,
            p1FighterId = "seraph",
            p2FighterId = "titan",
            stageId = "ruined_sector",
            mode = GameMode.VERSUS,
            difficulty = Difficulty.HARD,
            isP2Human = true,
            stageHazardsEnabled = false,
            p1StartHealthFraction = 0.75f,
            p1StartMeter = 40f,
            p1Won = true,
            p1RoundsWon = 2,
            p2RoundsWon = 1,
            grade = "S"
        )

        val decoded = MatchReplayTape.decode(original.encode())
        assertNotNull(decoded)
        decoded!!
        assertEquals(original.metadata, decoded.metadata)
        assertEquals(25, decoded.metadata.totalFrames)
        assertEquals(listOf(0, 15), decoded.metadata.roundStartFrames)
        assertEquals(2, decoded.runs.size)
        assertTrue(decoded.frameAt(0).toP1Input().lightPressed)
        assertTrue(decoded.frameAt(0).toP2Input().blockHeld)
        assertTrue(decoded.frameAt(15).toP1Input().specialPressed)
        assertTrue(decoded.frameAt(15).toP2Input().dodgeTrigger)
        assertNull(MatchReplayTape.decode("CORRUPT_HEADER"))
    }

    @Test
    fun replay_deterministicEnginePlayback_matchesExactHealthAndPositions() {
        val p1 = FighterCatalog.fighters[0]
        val p2 = FighterCatalog.fighters[1]
        val stage = StageCatalog.stages[0]

        val recorder = MatchReplayRecorder()
        val liveEngine = CombatEngine(onSfx = {}, onAnnounce = {}, onSpark = {})
        liveEngine.startMatch(p1, p2, stage, GameMode.VERSUS, Difficulty.NORMAL, hazardsEnabled = false, isP2Human = true)
        var liveSnap = liveEngine.step(PlayerInputState(), PlayerInputState())
        recorder.recordFrame(liveSnap.roundNumber, PlayerInputState(), PlayerInputState())

        for (frame in 1 until 180) {
            val inp1 = if (frame < 75) PlayerInputState(moveX = 1f) else PlayerInputState(lightPressed = (frame % 15 == 0))
            val inp2 = if (frame in 100..140) PlayerInputState(blockHeld = true) else PlayerInputState(moveX = -0.5f)
            liveSnap = liveEngine.step(inp1, inp2)
            recorder.recordFrame(liveSnap.roundNumber, inp1, inp2)
        }

        val tape = MatchReplayTape.decode(
            recorder.buildTape(
                id = "det_01",
                timestampMillis = 123L,
                p1FighterId = p1.id,
                p2FighterId = p2.id,
                stageId = stage.id,
                mode = GameMode.VERSUS,
                difficulty = Difficulty.NORMAL,
                isP2Human = true,
                stageHazardsEnabled = false,
                p1StartHealthFraction = 1f,
                p1StartMeter = 0f,
                p1Won = true,
                p1RoundsWon = 1,
                p2RoundsWon = 0,
                grade = "A"
            ).encode()
        )!!

        val replayEngine = CombatEngine(onSfx = {}, onAnnounce = {}, onSpark = {})
        replayEngine.startMatch(p1, p2, stage, GameMode.VERSUS, Difficulty.NORMAL, hazardsEnabled = false, isP2Human = true, isReplayMode = true)
        var replaySnap = liveSnap
        for (i in 0 until tape.metadata.totalFrames) {
            val rf = tape.frameAt(i)
            replaySnap = replayEngine.step(rf.toP1Input(), rf.toP2Input())
        }

        assertEquals(liveSnap.p1.health, replaySnap.p1.health, 0.001f)
        assertEquals(liveSnap.p2.health, replaySnap.p2.health, 0.001f)
        assertEquals(liveSnap.p1.x, replaySnap.p1.x, 0.001f)
        assertEquals(liveSnap.p2.x, replaySnap.p2.x, 0.001f)
    }

    @Test
    fun dailyChallenge_isUtcDateDeterministic_andRollsStreakCorrectly() {
        val specA = DailyChallengeCatalog.specForDateKey("2026-12-22")
        val specB = DailyChallengeCatalog.specForDateKey("2026-12-22")
        assertEquals(specA, specB)
        assertTrue(specA.targetSurvivalWave in 3..4)

        val dateKey = DailyChallengeCatalog.utcDateKeyFromEpochMillis(0L)
        assertEquals("1970-01-01", dateKey)
        assertEquals("00h 59m", DailyChallengeCatalog.formatCountdown(3_599_000L))

        val day1 = DailyChallengeProgress().recordCompletion("2026-12-20", "2026-12-19", isComboTask = true)
        assertEquals(1, day1.currentStreak)
        assertEquals(1, day1.bestStreak)
        assertTrue(day1.isComboClearedFor("2026-12-20"))
        assertFalse(day1.isSurvivalClearedFor("2026-12-20"))

        val day1Both = day1.recordCompletion("2026-12-20", "2026-12-19", isComboTask = false)
        assertEquals(1, day1Both.currentStreak)
        assertTrue(day1Both.isFullyClearedFor("2026-12-20"))

        val day2 = day1Both.recordCompletion("2026-12-21", "2026-12-20", isComboTask = true)
        assertEquals(2, day2.currentStreak)
        assertEquals(2, day2.bestStreak)

        val afterGap = day2.recordCompletion("2026-12-25", "2026-12-24", isComboTask = true)
        assertEquals(1, afterGap.currentStreak)
        assertEquals(2, afterGap.bestStreak)
    }

    @Test
    fun customTouchLayout_clampsSnapsAndRoundTrips() {
        val base = CustomTouchLayout(snapToGrid = true)
            .withPlacement(TouchControlId.LIGHT, TouchControlPlacement(1.4f, 0.05f, 2.5f))
        val clamped = base.placementFor(TouchControlId.LIGHT, TouchLayoutPreset.DEFAULT)
        assertEquals(TouchControlPlacement.MAX_X, clamped.xPercent, 0.001f)
        assertEquals(TouchControlPlacement.MIN_Y, clamped.yPercent, 0.001f)
        assertEquals(TouchControlPlacement.MAX_SCALE, clamped.scale, 0.001f)

        val serialized = CustomTouchLayout.serialize(base)
        val parsed = CustomTouchLayout.parse(serialized, snapToGrid = true)
        assertTrue(parsed.hasCustomPlacements)
        assertEquals(clamped, parsed.placementFor(TouchControlId.LIGHT))

        val corrupt = CustomTouchLayout.parse("BAD:1,2;LIGHT:NaN,0.5,1.0", snapToGrid = false)
        assertFalse(corrupt.hasCustomPlacements)
    }

    @Test
    fun cloudMerge_isMonotonicAndStripsEmailPii() {
        val local = CloudProfileSnapshot(
            displayName = "pilot.one@example.com",
            arcadeBestScore = 4000,
            survivalBestStreak = 7,
            survivalBestFighterId = "seraph",
            survivalPerFighterBest = mapOf("seraph" to 7),
            clearedComboTrials = setOf("trial_a"),
            fighterRecords = mapOf("seraph" to FighterRecord(wins = 5, losses = 1, highestCombo = 6)),
            dailyCurrentStreak = 2,
            dailyBestStreak = 2,
            dailyLastCompletedDateKey = "2026-12-20"
        )
        val remote = CloudProfileSnapshot(
            displayName = "RemoteHero",
            arcadeBestScore = 9500,
            survivalBestStreak = 4,
            survivalBestFighterId = "titan",
            survivalPerFighterBest = mapOf("seraph" to 3, "titan" to 4),
            clearedComboTrials = setOf("trial_b"),
            fighterRecords = mapOf(
                "seraph" to FighterRecord(wins = 2, losses = 4, highestCombo = 9),
                "titan" to FighterRecord(wins = 3, losses = 0, highestCombo = 5)
            ),
            dailyCurrentStreak = 5,
            dailyBestStreak = 6,
            dailyLastCompletedDateKey = "2026-12-22"
        )
        val merged = mergeCloudProfiles(local, remote)
        assertFalse(merged.displayName.contains("@"))
        assertEquals("pilot.one", merged.displayName)
        assertEquals(9500, merged.arcadeBestScore)
        assertEquals(7, merged.survivalBestStreak)
        assertEquals("seraph", merged.survivalBestFighterId)
        assertEquals(mapOf("seraph" to 7, "titan" to 4), merged.survivalPerFighterBest)
        assertEquals(setOf("trial_a", "trial_b"), merged.clearedComboTrials)
        assertEquals(FighterRecord(wins = 5, losses = 4, highestCombo = 9), merged.fighterRecords["seraph"])
        assertEquals(5, merged.dailyCurrentStreak)
        assertEquals(6, merged.dailyBestStreak)
        assertEquals("2026-12-22", merged.dailyLastCompletedDateKey)

        assertEquals("Challenger", sanitizeDisplayName("   "))
        assertEquals(24, sanitizeDisplayName("A".repeat(40)).length)
    }

    @Test
    fun adaptiveLayoutHelpers_classifyWidthPortraitAndNavRail() {
        assertEquals(AetherWindowWidthClass.COMPACT, classifyWidthDp(412f))
        assertEquals(AetherWindowWidthClass.MEDIUM, classifyWidthDp(700f))
        assertEquals(AetherWindowWidthClass.EXPANDED, classifyWidthDp(1024f))
        assertTrue(isPortraitContainer(412f, 915f))
        assertFalse(isPortraitContainer(960f, 480f))
        assertTrue(shouldUseNavRail(960f, 600f))
        assertFalse(shouldUseNavRail(412f, 915f))
    }
}
