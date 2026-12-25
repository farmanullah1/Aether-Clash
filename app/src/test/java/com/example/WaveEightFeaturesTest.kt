package com.example

import com.example.engine.MatchReplayFrame
import com.example.engine.MatchReplayMetadata
import com.example.engine.MatchReplayTape
import com.example.engine.ReplayRunEntry
import com.example.model.CloudProfileSnapshot
import com.example.model.ComboTrialTier
import com.example.model.ComboTrialsCatalog
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterDialogueCatalog
import com.example.model.FighterMasteryCatalog
import com.example.model.FighterMasteryRank
import com.example.model.GameMode
import com.example.model.LeaderboardBoardType
import com.example.model.OnboardingTutorialCatalog
import com.example.model.TournamentBracketState
import com.example.model.TournamentRound
import com.example.model.mergeCloudProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveEightFeaturesTest {

    @Test
    fun tournamentBracketSerializeDeserializeRoundTrip() {
        val initial = TournamentBracketState.create(
            playerFighterId = "kaelen",
            seed = 42L,
            bestOfFinal = true
        )
        assertTrue(initial.isActive)
        assertTrue(initial.bestOfFinal)
        assertEquals(2, initial.roundsToWinForCurrentRound())

        val sf = initial.resolvePlayerMatch(playerWon = true, scoreEarned = 1800)
        assertEquals(TournamentRound.SEMIFINAL, sf.currentRound)
        val raw = sf.serialize()
        val restored = TournamentBracketState.deserialize(raw)
        assertNotNull(restored)
        assertEquals(sf.seed, restored!!.seed)
        assertEquals(sf.playerFighterId, restored.playerFighterId)
        assertEquals(sf.currentRound, restored.currentRound)
        assertEquals(sf.totalScore, restored.totalScore)
        assertEquals(sf.bestOfFinal, restored.bestOfFinal)
        assertEquals(4, restored.quarterfinals.size)
        assertEquals(2, restored.semifinals.size)

        val gf = restored.resolvePlayerMatch(playerWon = true, scoreEarned = 2200)
        assertEquals(TournamentRound.FINAL, gf.currentRound)
        assertEquals(3, gf.roundsToWinForCurrentRound(defaultRounds = 2))

        assertNull(TournamentBracketState.deserialize(null))
        assertNull(TournamentBracketState.deserialize("corrupt;data"))
    }

    @Test
    fun fighterMasteryProgressionAndXpAwards() {
        assertEquals(0, FighterMasteryCatalog.xpAwardForMatch(true, 5, 2, GameMode.TRAINING))
        val winTourney = FighterMasteryCatalog.xpAwardForMatch(true, 4, 2, GameMode.TOURNAMENT)
        val lossVersus = FighterMasteryCatalog.xpAwardForMatch(false, 0, 0, GameMode.VERSUS)
        assertTrue(winTourney > lossVersus)

        val rookie = FighterMasteryCatalog.computeMastery(0)
        assertEquals(1, rookie.level)
        assertEquals(FighterMasteryRank.ROOKIE, rookie.rank)
        assertEquals(0f, rookie.progressFraction, 0.001f)

        val veteran = FighterMasteryCatalog.computeMastery(1500)
        assertTrue(veteran.level >= 5)
        assertTrue(veteran.progressFraction in 0f..1f)

        val grand = FighterMasteryCatalog.computeMastery(50_000)
        assertEquals(FighterMasteryRank.GRANDMASTER, grand.rank)
    }

    @Test
    fun allRosterFightersHaveIntroVictoryAndEndingDialogue() {
        for (fighter in FighterCatalog.fighters) {
            val d = FighterDialogueCatalog.forFighter(fighter.id)
            assertTrue("Missing intro for ${fighter.id}", d.introLine.isNotBlank())
            assertTrue("Missing victory quote for ${fighter.id}", d.victoryQuote.isNotBlank())
            assertTrue("Missing arcade ending for ${fighter.id}", d.arcadeEnding.isNotBlank())
        }
    }

    @Test
    fun cloudProfileMergesMasteryXpMonotonicallyAndHasCrownsBoard() {
        assertTrue(LeaderboardBoardType.entries.contains(LeaderboardBoardType.TOURNAMENT_CROWNS))

        val local = CloudProfileSnapshot(
            tournamentCrowns = 3,
            fighterMasteryXp = mapOf("kaelen" to 400, "mira" to 120)
        )
        val remote = CloudProfileSnapshot(
            tournamentCrowns = 5,
            fighterMasteryXp = mapOf("kaelen" to 250, "drax" to 900)
        )
        val merged = mergeCloudProfiles(local, remote)
        assertEquals(5, merged.tournamentCrowns)
        assertEquals(400, merged.fighterMasteryXp["kaelen"])
        assertEquals(120, merged.fighterMasteryXp["mira"])
        assertEquals(900, merged.fighterMasteryXp["drax"])
    }

    @Test
    fun replayFavoritePersistsThroughEncodeDecode() {
        val tape = MatchReplayTape(
            metadata = MatchReplayMetadata(
                id = "r_fav_1",
                timestampMillis = 123456L,
                p1FighterId = "seraph",
                p2FighterId = "titan",
                stageId = "ruined_sector",
                mode = GameMode.TOURNAMENT,
                difficulty = Difficulty.HARD,
                isP2Human = false,
                stageHazardsEnabled = true,
                p1Won = true,
                p1RoundsWon = 2,
                p2RoundsWon = 1,
                grade = "S",
                totalFrames = 5,
                isFavorite = true
            ),
            runs = listOf(ReplayRunEntry(5, MatchReplayFrame(0f, 0, 0f, 0f, 0, 0f)))
        )
        val decoded = MatchReplayTape.decode(tape.encode())
        assertNotNull(decoded)
        assertTrue(decoded!!.metadata.isFavorite)
        assertEquals(GameMode.TOURNAMENT, decoded.metadata.mode)

        val nonFav = tape.copy(metadata = tape.metadata.copy(isFavorite = false))
        assertFalse(MatchReplayTape.decode(nonFav.encode())!!.metadata.isFavorite)
    }

    @Test
    fun onboardingTutorialAndComboTrialTiersValid() {
        assertEquals(5, OnboardingTutorialCatalog.steps.size)
        OnboardingTutorialCatalog.steps.forEachIndexed { idx, step ->
            assertEquals(idx, step.index)
            assertTrue(step.title.isNotBlank())
            assertTrue(step.controlsHint.isNotBlank())
        }
        val kaelenTrials = ComboTrialsCatalog.trialsFor(FighterCatalog.byId("kaelen"))
        assertTrue(kaelenTrials.isNotEmpty())
        val tiers = kaelenTrials.map { ComboTrialTier.classify(it) }
        assertTrue(tiers.all { it != ComboTrialTier.ALL })
    }
}
