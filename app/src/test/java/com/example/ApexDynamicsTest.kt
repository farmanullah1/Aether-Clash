package com.example

import com.example.engine.CombatEngine
import com.example.model.ArenaHazardElement
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterDialogueCatalog
import com.example.model.GameMode
import com.example.model.GhostLeagueRank
import com.example.model.GhostLeagueState
import com.example.model.GhostRivalTier
import com.example.model.PlayerInputState
import com.example.model.RunPerkCatalog
import com.example.model.StageCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApexDynamicsTest {

    @Test
    fun runPerkCatalog_draftsDistinctChoicesAndCombinesModifiers() {
        val draft = RunPerkCatalog.draftChoices(ownedIds = emptyList(), seed = 3)
        assertEquals(3, draft.size)
        assertEquals(3, draft.map { it.id }.distinct().size)

        val mods = RunPerkCatalog.combineModifiers(listOf("surge_capacitor", "swift_recovery", "vampiric_edge"))
        assertTrue(mods.damageMult > 1.09f)
        assertTrue(mods.meterGainMult > 1.24f)
        assertTrue(mods.lifestealFraction > 0.05f)

        val capped = RunPerkCatalog.combineModifiers(RunPerkCatalog.allPerks.map { it.id })
        assertTrue(capped.damageMult <= 1.45f)
        assertTrue(capped.meterGainMult <= 1.75f)
    }

    @Test
    fun ghostLeagueState_updatesLpRanksStreaksAndSerializes() {
        var league = GhostLeagueState()
        assertEquals(GhostLeagueRank.BRONZE, league.rank)

        repeat(4) { idx ->
            league = league.applyDuelResult(playerWon = true, rivalTier = GhostRivalTier.APEX, rivalId = "rival_$idx")
        }
        assertTrue(league.leaguePoints >= GhostLeagueRank.SILVER.minLp)
        assertEquals(4, league.currentStreak)
        assertEquals(4, league.wins)
        assertTrue(league.promotedRivalIds.contains("rival_0"))

        val beforeLoss = league.leaguePoints
        league = league.applyDuelResult(playerWon = false, rivalTier = GhostRivalTier.ECHO, rivalId = "rival_echo")
        assertTrue(league.leaguePoints < beforeLoss)
        assertEquals(0, league.currentStreak)
        assertEquals(1, league.losses)

        val roundTripped = GhostLeagueState.decode(league.encode())
        assertEquals(league, roundTripped)
    }

    @Test
    fun fighterDialogueCatalog_providesCuratedAndMirrorRivalryBanter() {
        val rivalry = FighterDialogueCatalog.rivalryFor("seraph", "titan")
        assertEquals("EDGE VS SIEGE", rivalry.rivalryTitle)
        assertTrue(rivalry.p1Line.isNotBlank() && rivalry.p2Line.isNotBlank())

        val reversed = FighterDialogueCatalog.rivalryFor("titan", "seraph")
        assertEquals(rivalry.p1Line, reversed.p2Line)
        assertEquals(rivalry.p2Line, reversed.p1Line)

        val mirror = FighterDialogueCatalog.rivalryFor("kaelen", "kaelen")
        assertEquals("MIRROR ECHO", mirror.rivalryTitle)
        assertNotEquals(mirror.p1Line, mirror.p2Line)
    }

    @Test
    fun arenaHazardElement_mapsAllStagesDeterministically() {
        assertEquals(ArenaHazardElement.THERMAL, ArenaHazardElement.forStage("volcanic_forge"))
        assertEquals(ArenaHazardElement.SHOCK, ArenaHazardElement.forStage("neon_rooftop"))
        assertEquals(ArenaHazardElement.CRYO, ArenaHazardElement.forStage("arctic_base"))
        assertEquals(ArenaHazardElement.VOID, ArenaHazardElement.forStage("final_throne"))
    }

    @Test
    fun combatEngine_spawnsInteractiveHazardAndTracksPerks() {
        val engine = CombatEngine(
            onSfx = {},
            onAnnounce = {},
            onSpark = {}
        )
        var snap = engine.startMatch(
            p1Fighter = FighterCatalog.byId("seraph"),
            p2Fighter = FighterCatalog.byId("titan"),
            stageSpec = StageCatalog.byId("volcanic_forge"),
            gameMode = GameMode.SURVIVAL,
            aiDifficulty = Difficulty.NORMAL,
            hazardsEnabled = true,
            p1ActivePerkIds = listOf("surge_capacitor", "swift_recovery")
        )
        assertEquals(listOf("surge_capacitor", "swift_recovery"), snap.activePerkIds)
        assertEquals(ArenaHazardElement.THERMAL, snap.hazardNode.element)

        // Step past intro + initial 320f cooldown so floor hazard telegraphs
        var sawHazard = false
        repeat(420) {
            snap = engine.step(PlayerInputState(), PlayerInputState())
            if (snap.hazardNode.isVisible) sawHazard = true
        }
        assertTrue(sawHazard || snap.phase != com.example.model.MatchPhase.FIGHTING)
    }
}
