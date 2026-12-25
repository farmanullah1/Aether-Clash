package com.example

import com.example.engine.CombatEngine
import com.example.model.AiRivalStyle
import com.example.model.Difficulty
import com.example.model.DrillBestStreaksCodec
import com.example.model.FighterCatalog
import com.example.model.GameMode
import com.example.model.ReplayBookmarksCodec
import com.example.model.ReplayHighlightFormatter
import com.example.model.StageCatalog
import com.example.model.TowerBestTimesCodec
import com.example.model.TournamentBracketRecapFormatter
import com.example.model.TournamentBracketState
import com.example.model.TrainingDummyPreset
import com.example.model.WeeklyQuestCatalog
import com.example.model.WeeklyQuestState
import com.example.model.WeeklyQuestType
import com.example.model.gradeRankScore
import com.example.model.rivalStyleForFighterId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveTwelveFeaturesTest {

    @Test
    fun `weekly quests generate deterministically and reset on new UTC week`() {
        val wkA = WeeklyQuestCatalog.utcWeekKeyFromEpochMillis(1_760_000_000_000L)
        val questsA = WeeklyQuestCatalog.questsForWeek(wkA)
        val questsB = WeeklyQuestCatalog.questsForWeek(wkA)
        assertEquals(4, questsA.size)
        assertEquals(questsA, questsB)

        val winQuest = questsA.first { it.type == WeeklyQuestType.WIN_MATCHES }
        val state = WeeklyQuestState(
            weekKey = wkA,
            progressByType = mapOf(WeeklyQuestType.WIN_MATCHES to winQuest.targetCount),
            claimedQuestIds = setOf(winQuest.id)
        )
        val decodedSameWeek = WeeklyQuestState.decode(state.encode(), wkA)
        assertTrue(decodedSameWeek.isCompleted(winQuest))
        assertTrue(decodedSameWeek.isClaimed(winQuest))

        val decodedNextWeek = WeeklyQuestState.decode(state.encode(), "2099-W01")
        assertFalse(decodedNextWeek.isCompleted(winQuest))
        assertFalse(decodedNextWeek.isClaimed(winQuest))
    }

    @Test
    fun `tower best times codec round-trips and formats mm_ss`() {
        val original = mapOf(1 to 42, 5 to 95, 10 to 125)
        val encoded = TowerBestTimesCodec.encode(original)
        val decoded = TowerBestTimesCodec.decode(encoded)
        assertEquals(original, decoded)
        assertEquals("42s", TowerBestTimesCodec.formatSeconds(42))
        assertEquals("1:35", TowerBestTimesCodec.formatSeconds(95))
    }

    @Test
    fun `drill best streaks codec round-trips valid drill presets`() {
        val original = mapOf(
            TrainingDummyPreset.DRILL_DEFENSE to 9,
            TrainingDummyPreset.DRILL_PARRY to 5
        )
        val decoded = DrillBestStreaksCodec.decode(DrillBestStreaksCodec.encode(original))
        assertEquals(original, decoded)
    }

    @Test
    fun `replay bookmarks codec sorts, deduplicates, and caps per replay`() {
        val raw = mapOf("rep_1" to listOf(300, 120, 120, 45, 999, 60, 80, 110, 200, 500, 700))
        val decoded = ReplayBookmarksCodec.decode(ReplayBookmarksCodec.encode(raw))
        val frames = decoded["rep_1"].orEmpty()
        assertEquals(ReplayBookmarksCodec.MAX_BOOKMARKS_PER_REPLAY, frames.size)
        assertEquals(frames.sorted(), frames)
        assertEquals(frames.distinct(), frames)
    }

    @Test
    fun `grade rank ordering and rival style mapping are deterministic`() {
        assertTrue(gradeRankScore("S+") > gradeRankScore("S"))
        assertTrue(gradeRankScore("S") > gradeRankScore("A"))
        assertTrue(gradeRankScore("A") > gradeRankScore("B"))
        assertTrue(gradeRankScore("B") > gradeRankScore("C"))
        assertEquals(AiRivalStyle.GRAPPLER, rivalStyleForFighterId("gor"))
        assertEquals(AiRivalStyle.ZONER, rivalStyleForFighterId("nyx"))
    }

    @Test
    fun `share formatters include key match details`() {
        val bracket = TournamentBracketState.create(playerFighterId = "rook", seed = 42L, bestOfFinal = true)
        val bracketText = TournamentBracketRecapFormatter.buildShareText(bracket, totalCrowns = 3)
        assertTrue(bracketText.contains("TOURNAMENT BRACKET"))
        assertTrue(bracketText.contains("BO5"))

        val replayText = ReplayHighlightFormatter.buildShareText(
            p1Name = "Kaelen",
            p2Name = "Nyx",
            stageName = "Neon Rooftop",
            modeLabel = "TOWER",
            grade = "S",
            p1RoundsWon = 2,
            p2RoundsWon = 1,
            durationSeconds = 74,
            bookmarkCount = 2
        )
        assertTrue(replayText.contains("KAELEN"))
        assertTrue(replayText.contains("GRADE: S", ignoreCase = true))
        assertTrue(replayText.contains("Keyframes Bookmarked: 2"))
    }

    @Test
    fun `combat engine initializes comboDamageScalingPct at 100 and tracks hazard active flag`() {
        val engine = CombatEngine(onSfx = {}, onAnnounce = {}, onSpark = {})
        val f1 = FighterCatalog.fighters.first()
        val f2 = FighterCatalog.fighters.last()
        val stage = StageCatalog.stages.first()
        val snap = engine.startMatch(
            p1Fighter = f1,
            p2Fighter = f2,
            stageSpec = stage,
            gameMode = GameMode.VERSUS,
            aiDifficulty = Difficulty.NORMAL,
            hazardsEnabled = false
        )
        assertEquals(100, snap.comboDamageScalingPct)
        assertFalse(snap.stageHazardsActive)
    }
}
