package com.example

import com.example.model.DojoBootcampCatalog
import com.example.model.FighterGearCatalog
import com.example.model.NextBestGoalRecommender
import com.example.model.NextGoalKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AscensionForgeTest {

    @Test
    fun gearCatalogHasSixUniquePositiveModsAndSafeDefault() {
        val mods = FighterGearCatalog.mods
        assertEquals(6, mods.size)
        assertEquals(6, mods.map { it.id }.toSet().size)
        mods.forEach { mod ->
            assertTrue(mod.name.isNotBlank())
            assertTrue(mod.shortBadge.isNotBlank())
            assertTrue(mod.damageMult > 0f)
            assertTrue(mod.defenseMult > 0f)
            assertTrue(mod.meterGainMult > 0f)
            assertTrue(mod.speedMult > 0f)
            assertTrue(mod.extraParryFrames >= 0)
        }
        assertEquals(FighterGearCatalog.DEFAULT_ID, FighterGearCatalog.byId("missing_id").id)
        assertEquals("gear_striker", FighterGearCatalog.byId("gear_striker").id)
    }

    @Test
    fun dojoBootcampCatalogHasFiveUniqueGuidedLessons() {
        val lessons = DojoBootcampCatalog.lessons
        assertEquals(5, lessons.size)
        assertEquals(5, lessons.map { it.id }.toSet().size)
        lessons.forEach { lesson ->
            assertTrue(lesson.title.isNotBlank())
            assertTrue(lesson.objective.isNotBlank())
            assertTrue(lesson.inputHint.isNotBlank())
            assertTrue(lesson.rewardXp > 0)
        }
    }

    @Test
    fun nextBestGoalPrioritizesActiveRunThenQuestsThenBountyThenDojoThenGhostThenTower() {
        assertEquals(
            NextGoalKind.CONTINUE_RUN,
            NextBestGoalRecommender.recommend(
                continueLabel = "ARCADE 2/4",
                dailyBountyFloorNumber = 5,
                dailyBountyClaimed = false,
                unclaimedWeeklyQuestsCount = 2,
                hasSavedGhost = true,
                tutorialCompleted = false,
                towerStarsCount = 4
            ).kind
        )
        assertEquals(
            NextGoalKind.CLAIM_QUESTS,
            NextBestGoalRecommender.recommend(
                continueLabel = null,
                dailyBountyFloorNumber = 5,
                dailyBountyClaimed = false,
                unclaimedWeeklyQuestsCount = 2,
                hasSavedGhost = true,
                tutorialCompleted = false,
                towerStarsCount = 4
            ).kind
        )
        assertEquals(
            NextGoalKind.DAILY_BOUNTY,
            NextBestGoalRecommender.recommend(
                continueLabel = null,
                dailyBountyFloorNumber = 5,
                dailyBountyClaimed = false,
                unclaimedWeeklyQuestsCount = 0,
                hasSavedGhost = true,
                tutorialCompleted = false,
                towerStarsCount = 4
            ).kind
        )
        assertEquals(
            NextGoalKind.DOJO_LESSON,
            NextBestGoalRecommender.recommend(
                continueLabel = null,
                dailyBountyFloorNumber = 5,
                dailyBountyClaimed = true,
                unclaimedWeeklyQuestsCount = 0,
                hasSavedGhost = true,
                tutorialCompleted = false,
                towerStarsCount = 4
            ).kind
        )
        assertEquals(
            NextGoalKind.CHALLENGE_GHOST,
            NextBestGoalRecommender.recommend(
                continueLabel = null,
                dailyBountyFloorNumber = 5,
                dailyBountyClaimed = true,
                unclaimedWeeklyQuestsCount = 0,
                hasSavedGhost = true,
                tutorialCompleted = true,
                towerStarsCount = 4
            ).kind
        )
        assertEquals(
            NextGoalKind.TOWER_PUSH,
            NextBestGoalRecommender.recommend(
                continueLabel = null,
                dailyBountyFloorNumber = 0,
                dailyBountyClaimed = true,
                unclaimedWeeklyQuestsCount = 0,
                hasSavedGhost = false,
                tutorialCompleted = true,
                towerStarsCount = 18
            ).kind
        )
    }
}
