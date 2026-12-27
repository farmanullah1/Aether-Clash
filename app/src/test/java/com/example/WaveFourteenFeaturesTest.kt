package com.example

import com.example.engine.CombatEngine
import com.example.model.CloudProfileSnapshot
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.GameMode
import com.example.model.StageCatalog
import com.example.model.TrainingDummyPreset
import com.example.model.WeeklyQuestCatalog
import com.example.model.WeeklyQuestState
import com.example.model.WeeklyQuestType
import com.example.model.computeTowerSpeedrunSummary
import com.example.model.findNextUnbeatenTowerFloor
import com.example.model.formatTournamentSeedCode
import com.example.model.mergeCloudProfiles
import com.example.model.mergeWeeklyQuestRaw
import com.example.model.nextHighlightReelBookmark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveFourteenFeaturesTest {

    @Test
    fun towerSpeedrunSummaryComputesRanksCorrectly() {
        val empty = computeTowerSpeedrunSummary(emptyMap())
        assertEquals("UNRANKED", empty.rankLabel)
        assertEquals(0, empty.timedFloorsCount)

        val sRank = computeTowerSpeedrunSummary(mapOf(1 to 28, 2 to 32, 3 to 30))
        assertEquals("S", sRank.rankLabel)
        assertEquals(90, sRank.totalSeconds)
        assertEquals(30, sRank.averageSeconds)
        assertEquals(3, sRank.timedFloorsCount)

        val aRank = computeTowerSpeedrunSummary(mapOf(1 to 40, 2 to 48))
        assertEquals("A", aRank.rankLabel)

        val bRank = computeTowerSpeedrunSummary(mapOf(1 to 60, 2 to 68))
        assertEquals("B", bRank.rankLabel)

        val cRank = computeTowerSpeedrunSummary(mapOf(1 to 85))
        assertEquals("C", cRank.rankLabel)

        // Ignores out-of-range floors or non-positive values
        val filtered = computeTowerSpeedrunSummary(mapOf(0 to 10, 999 to 10, 1 to -5, 2 to 25))
        assertEquals(1, filtered.timedFloorsCount)
        assertEquals(25, filtered.totalSeconds)
    }

    @Test
    fun findNextUnbeatenTowerFloorPrioritizesZeroThenIncomplete() {
        val first = findNextUnbeatenTowerFloor(emptyMap())
        assertNotNull(first)
        assertEquals(1, first?.floor)

        // Floor 1 cleared with 2 stars, floor 2 unlocked with 0 stars -> picks floor 2
        val picksUnbeaten = findNextUnbeatenTowerFloor(mapOf(1 to 2))
        assertEquals(2, picksUnbeaten?.floor)

        // All floors cleared, floor 2 only has 2 stars -> picks floor 2
        val allClearedMap = (1..20).associateWith { if (it == 2) 2 else 3 }
        val picksIncomplete = findNextUnbeatenTowerFloor(allClearedMap)
        assertEquals(2, picksIncomplete?.floor)
    }

    @Test
    fun nextHighlightReelBookmarkSkipsForwardAndWraps() {
        assertNull(nextHighlightReelBookmark(emptyList(), 0))
        val marks = listOf(120, 480, 900)
        assertEquals(120, nextHighlightReelBookmark(marks, 0))
        assertEquals(480, nextHighlightReelBookmark(marks, 120))
        assertEquals(480, nextHighlightReelBookmark(marks, 145)) // within 30-frame window skips forward
        assertEquals(900, nextHighlightReelBookmark(marks, 500))
        assertEquals(120, nextHighlightReelBookmark(marks, 910)) // wraps around
    }

    @Test
    fun mergeWeeklyQuestRawHandlesNewerWeekAndSameWeekMaxUnion() {
        val older = WeeklyQuestState(
            weekKey = "2026-W50",
            progressByType = mapOf(WeeklyQuestType.WIN_MATCHES to 5),
            claimedQuestIds = setOf("2026-W50:win_matches")
        ).encode()
        val newer = WeeklyQuestState(
            weekKey = "2026-W51",
            progressByType = mapOf(WeeklyQuestType.WIN_MATCHES to 1),
            claimedQuestIds = emptySet()
        ).encode()
        assertEquals(newer, mergeWeeklyQuestRaw(older, newer))
        assertEquals(newer, mergeWeeklyQuestRaw(newer, older))

        val sameA = WeeklyQuestState(
            weekKey = "2026-W51",
            progressByType = mapOf(WeeklyQuestType.WIN_MATCHES to 2, WeeklyQuestType.CLEAR_TOWER_FLOORS to 1),
            claimedQuestIds = setOf("q1")
        ).encode()
        val sameB = WeeklyQuestState(
            weekKey = "2026-W51",
            progressByType = mapOf(WeeklyQuestType.WIN_MATCHES to 4, WeeklyQuestType.LAND_COMBOS to 3),
            claimedQuestIds = setOf("q2")
        ).encode()
        val merged = WeeklyQuestState.decode(mergeWeeklyQuestRaw(sameA, sameB), "2026-W51")
        assertEquals(4, merged.progressByType[WeeklyQuestType.WIN_MATCHES])
        assertEquals(1, merged.progressByType[WeeklyQuestType.CLEAR_TOWER_FLOORS])
        assertEquals(3, merged.progressByType[WeeklyQuestType.LAND_COMBOS])
        assertEquals(setOf("q1", "q2"), merged.claimedQuestIds)
    }

    @Test
    fun formatTournamentSeedCodeIsDeterministicAndHandlesMinValue() {
        val a = formatTournamentSeedCode(123456789L)
        val b = formatTournamentSeedCode(123456789L)
        assertEquals(a, b)
        assertTrue(a.startsWith("TRN-"))
        assertTrue(formatTournamentSeedCode(Long.MIN_VALUE).startsWith("TRN-"))
    }

    @Test
    fun mergeCloudProfilesMergesWaveFourteenFieldsMonotonically() {
        val local = CloudProfileSnapshot(
            towerBestTimes = mapOf(1 to 40, 2 to 25),
            drillBestStreaks = mapOf(TrainingDummyPreset.DRILL_ANTI_AIR to 4),
            favoriteStageIds = setOf("cyber_citadel"),
            weeklyQuestStateRaw = WeeklyQuestState(
                weekKey = "2026-W52",
                progressByType = mapOf(WeeklyQuestType.WIN_MATCHES to 2),
                claimedQuestIds = setOf("a")
            ).encode(),
            tournamentChampionStreak = 3,
            tournamentBestChampionStreak = 5
        )
        val remote = CloudProfileSnapshot(
            towerBestTimes = mapOf(1 to 32, 3 to 50),
            drillBestStreaks = mapOf(TrainingDummyPreset.DRILL_ANTI_AIR to 2, TrainingDummyPreset.DRILL_WHIFF_PUNISH to 6),
            favoriteStageIds = setOf("solar_temple"),
            weeklyQuestStateRaw = WeeklyQuestState(
                weekKey = "2026-W52",
                progressByType = mapOf(WeeklyQuestType.WIN_MATCHES to 4),
                claimedQuestIds = setOf("b")
            ).encode(),
            tournamentChampionStreak = 1,
            tournamentBestChampionStreak = 7
        )
        val merged = mergeCloudProfiles(local, remote)
        assertEquals(mapOf(1 to 32, 2 to 25, 3 to 50), merged.towerBestTimes)
        assertEquals(4, merged.drillBestStreaks[TrainingDummyPreset.DRILL_ANTI_AIR])
        assertEquals(6, merged.drillBestStreaks[TrainingDummyPreset.DRILL_WHIFF_PUNISH])
        assertEquals(setOf("cyber_citadel", "solar_temple"), merged.favoriteStageIds)
        assertEquals(3, merged.tournamentChampionStreak)
        assertEquals(7, merged.tournamentBestChampionStreak)

        val mergedWeekly = WeeklyQuestState.decode(merged.weeklyQuestStateRaw, "2026-W52")
        assertEquals(4, mergedWeekly.progressByType[WeeklyQuestType.WIN_MATCHES])
        assertEquals(setOf("a", "b"), mergedWeekly.claimedQuestIds)
        assertTrue(WeeklyQuestCatalog.questsForWeek("2026-W52").isNotEmpty())
    }

    @Test
    fun combatEngineTrainingRegenAndRefillMetersWork() {
        val engine = CombatEngine(
            onSfx = {},
            onAnnounce = {},
            onSpark = {}
        )
        engine.startMatch(
            p1Fighter = FighterCatalog.fighters[0],
            p2Fighter = FighterCatalog.fighters[1],
            stageSpec = StageCatalog.stages[0],
            gameMode = GameMode.TRAINING,
            aiDifficulty = Difficulty.NORMAL
        )
        val full = engine.refillTrainingMeters()
        assertEquals(100f, full.p1.ultimateMeter, 0.01f)
        assertEquals(100f, full.p2.ultimateMeter, 0.01f)
        assertTrue(full.trainingDummyRegenEnabled)

        val regenOff = engine.setTrainingDummyRegen(false)
        assertFalse(regenOff.trainingDummyRegenEnabled)

        val regenOn = engine.setTrainingDummyRegen(true)
        assertTrue(regenOn.trainingDummyRegenEnabled)
    }
}
