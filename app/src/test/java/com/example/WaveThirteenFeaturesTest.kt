package com.example

import com.example.engine.CombatEngine
import com.example.model.Difficulty
import com.example.model.FavoriteStagesCodec
import com.example.model.FighterCatalog
import com.example.model.FighterMatchupTipsCatalog
import com.example.model.GameMode
import com.example.model.PersonalBestFlags
import com.example.model.StageCatalog
import com.example.model.StageFilterMode
import com.example.model.TrainingDummyPreset
import com.example.model.WeeklyQuestCatalog
import com.example.model.WeeklyQuestState
import com.example.model.WeeklyQuestType
import com.example.model.computeWeeklyXpTotals
import com.example.model.formatTrainingDps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveThirteenFeaturesTest {

    @Test
    fun `favorite stages codec sorts, deduplicates, and ignores blanks`() {
        val raw = setOf(" zen_temple ", "neo_tokyo", "zen_temple", "", "   ", "astral_nexus")
        val encoded = FavoriteStagesCodec.encode(raw)
        assertEquals("astral_nexus,neo_tokyo,zen_temple", encoded)
        assertEquals(
            setOf("astral_nexus", "neo_tokyo", "zen_temple"),
            FavoriteStagesCodec.decode(encoded)
        )
        assertTrue(FavoriteStagesCodec.decode("").isEmpty())
        assertTrue(FavoriteStagesCodec.decode(null).isEmpty())
    }

    @Test
    fun `stage filter modes expose all expected categories`() {
        val labels = StageFilterMode.entries.map { it.label }
        assertTrue(labels.contains("ALL"))
        assertTrue(labels.contains("STANDARD"))
        assertTrue(labels.contains("HAZARDS"))
        assertTrue(labels.contains("LOW-G"))
        assertTrue(labels.contains("★ FAV"))
    }

    @Test
    fun `fighter matchup tips catalog returns tailored advice for roster styles`() {
        val p1 = FighterCatalog.fighters.first()
        val grappler = FighterCatalog.byId("gor")
        val zoner = FighterCatalog.byId("nyx")

        val grapplerTip = FighterMatchupTipsCatalog.tipFor(p1, grappler)
        assertTrue(grapplerTip.headline.contains("GRAPPLER"))
        assertEquals("Point-Blank", grapplerTip.dangerRange)
        assertTrue(grapplerTip.advice.isNotBlank())

        val zonerTip = FighterMatchupTipsCatalog.tipFor(p1, zoner)
        assertTrue(zonerTip.headline.contains("ZONER"))
        assertEquals("Full Screen", zonerTip.dangerRange)
        assertTrue(zonerTip.advice.isNotBlank())
    }

    @Test
    fun `compute weekly xp totals counts claimed xp and unclaimed completed quests`() {
        val weekKey = "2026-W52"
        val quests = WeeklyQuestCatalog.questsForWeek(weekKey)
        val winQuest = quests.first { it.type == WeeklyQuestType.WIN_MATCHES }
        val comboQuest = quests.first { it.type == WeeklyQuestType.LAND_COMBOS }

        val state = WeeklyQuestState(
            weekKey = weekKey,
            progressByType = mapOf(
                WeeklyQuestType.WIN_MATCHES to winQuest.targetCount,
                WeeklyQuestType.LAND_COMBOS to comboQuest.targetCount
            ),
            claimedQuestIds = setOf(winQuest.id)
        )

        val (claimedXp, claimableCount) = computeWeeklyXpTotals(weekKey, state)
        assertEquals(winQuest.bonusMasteryXp, claimedXp)
        assertEquals(1, claimableCount)
    }

    @Test
    fun `format training dps and personal best flags behave accurately`() {
        assertEquals("0 DPS", formatTrainingDps(0f))
        assertEquals("0 DPS", formatTrainingDps(0.05f))
        assertEquals("420 DPS", formatTrainingDps(420.7f))

        assertFalse(PersonalBestFlags().hasAny)
        assertTrue(PersonalBestFlags(newBestCombo = true).hasAny)
        assertTrue(PersonalBestFlags(newBestTowerTime = true).hasAny)
        assertTrue(PersonalBestFlags(newBestTowerStars = true).hasAny)
    }

    @Test
    fun `combat engine resets drill scorecard and clears training combo dps metrics`() {
        val engine = CombatEngine(
            onSfx = {},
            onAnnounce = {},
            onSpark = {}
        )
        val p1 = FighterCatalog.fighters.first()
        val p2 = FighterCatalog.fighters[1]
        val stage = StageCatalog.stages.first()
        engine.startMatch(
            p1Fighter = p1,
            p2Fighter = p2,
            stageSpec = stage,
            gameMode = GameMode.TRAINING,
            aiDifficulty = Difficulty.NORMAL
        )
        engine.setTrainingDummyPreset(TrainingDummyPreset.DRILL_DEFENSE)
        val resetSnap = engine.resetDrillScorecard()
        assertEquals(0, resetSnap.drillScorecard?.landed ?: 0)
        assertEquals(0, resetSnap.drillScorecard?.streak ?: 0)
        assertEquals(0, resetSnap.drillScorecard?.bestStreak ?: 0)
        assertEquals(0f, resetSnap.trainingComboDamage, 0.001f)
        assertEquals(0f, resetSnap.trainingPeakComboDamage, 0.001f)
        assertEquals(0f, resetSnap.trainingComboDps, 0.001f)
    }
}
