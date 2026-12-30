package com.example

import com.example.ai.parseMatchupScoutingCardJson
import com.example.engine.TrainingRecorder
import com.example.model.AltPaletteCatalog
import com.example.model.ArcadeEpilogueCatalog
import com.example.model.DailyBountyCatalog
import com.example.model.DailyBountyKind
import com.example.model.DailyBountyProgressState
import com.example.model.FighterCatalog
import com.example.model.PhotoCameraPreset
import com.example.model.PhotoColorFilter
import com.example.model.PhotoModeState
import com.example.model.PillarIntegrity
import com.example.model.PlayerInputState
import com.example.model.StagePillarState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SovereignImpactTest {

    @Test
    fun stagePillarFractureTransitionsIntactToCrackedToShattered() {
        val pillars = StagePillarState.defaultForStage(5.4f)
        assertEquals(4, pillars.size)
        val p0 = pillars.first()
        assertEquals(PillarIntegrity.INTACT, p0.integrity)

        val cracked = p0.applyDamage(1)
        assertEquals(PillarIntegrity.CRACKED, cracked.integrity)
        assertTrue(cracked.flashFrames > 0)

        val shattered = cracked.applyDamage(1)
        assertEquals(PillarIntegrity.SHATTERED, shattered.integrity)
        assertEquals(0, shattered.hp)
        assertEquals(0, shattered.applyDamage(3).hp)
    }

    @Test
    fun altPaletteMasteryGatingAndRoundTripEncoding() {
        val origin = AltPaletteCatalog.byId("default")
        val astral = AltPaletteCatalog.byId("astral_prism")
        assertTrue(AltPaletteCatalog.isUnlocked(origin, masteryLevel = 1, enforceLocks = true))
        assertFalse(AltPaletteCatalog.isUnlocked(astral, masteryLevel = 3, enforceLocks = true))
        assertTrue(AltPaletteCatalog.isUnlocked(astral, masteryLevel = 8, enforceLocks = true))
        assertTrue(AltPaletteCatalog.isUnlocked(astral, masteryLevel = 1, enforceLocks = false))

        val encoded = AltPaletteCatalog.encodeMap(mapOf("kael" to "solar_gilded", "mira" to "obsidian_chrome"))
        val decoded = AltPaletteCatalog.decodeMap(encoded)
        assertEquals("solar_gilded", decoded["kael"])
        assertEquals("obsidian_chrome", decoded["mira"])
    }

    @Test
    fun dailyBountiesAndSeasonTrackClaimAndEncode() {
        val dateKey = "2026-12-30"
        val bounties = DailyBountyCatalog.bountiesForDate(dateKey)
        assertEquals(3, bounties.size)
        assertEquals(bounties, DailyBountyCatalog.bountiesForDate(dateKey))

        val target = bounties.first()
        var state = DailyBountyProgressState()
        state = state.increment(dateKey, target.kind, target.target)
        assertTrue(state.canClaim(target))

        state = state.claimBounty(dateKey, target.id)
        assertTrue(state.isClaimed(target.id))
        assertEquals(target.xpReward, state.seasonXp)

        val decoded = DailyBountyProgressState.decode(state.encode())
        assertEquals(state.seasonXp, decoded.seasonXp)
        assertTrue(decoded.isClaimed(target.id))

        val afterDayRoll = decoded.resetIfNewDay("2026-12-31")
        assertEquals(decoded.seasonXp, afterDayRoll.seasonXp)
        assertTrue(afterDayRoll.claimedIds.isEmpty())
    }

    @Test
    fun photoModePresetsAndOrbitClampingWorkCorrectly() {
        val base = PhotoModeState(enabled = true)
        val low = base.applyPreset(PhotoCameraPreset.HERO_LOW).copy(filter = PhotoColorFilter.NOIR)
        assertEquals(PhotoCameraPreset.HERO_LOW, low.preset)
        assertEquals(PhotoColorFilter.NOIR, low.filter)

        val extreme = low.orbitBy(deltaYaw = 999f, deltaPitch = -999f).zoomBy(10f)
        assertEquals(120f, extreme.yawDeg, 0.01f)
        assertEquals(2f, extreme.pitchDeg, 0.01f)
        assertTrue(extreme.zoom in 0.55f..1.55f)
    }

    @Test
    fun arcadeEpilogueScoutingJsonAndRecorderLoopGap() {
        val fighter = FighterCatalog.fighters.first()
        val epilogue = ArcadeEpilogueCatalog.epilogueFor(fighter)
        assertEquals(3, epilogue.chapters.size)

        val card = parseMatchupScoutingCardJson(
            """
            {
              "winCondition": "Control mid-screen space and whiff punish heavies.",
              "keyPunish": "Parry rising launcher on wake-up.",
              "dangerRange": "Close-Mid (2.0m)",
              "recommendedStriker": "Mira",
              "openingTip": "Lead with safe jab check into block."
            }
            """.trimIndent()
        )
        assertNotNull(card)
        assertEquals("Mira", card?.recommendedStriker)

        val recorder = TrainingRecorder()
        recorder.loopGapFrames = 3
        recorder.startRecording()
        recorder.recordFrame(PlayerInputState(lightPressed = true), dummyFacing = 1f)
        recorder.stop()
        assertTrue(recorder.startPlayback())
        assertTrue(recorder.nextPlaybackFrame(1f).lightPressed)
        // Loop gap inserts 3 neutral frames before looping back to frame 0
        repeat(3) {
            assertFalse(recorder.nextPlaybackFrame(1f).lightPressed)
        }
        assertTrue(recorder.nextPlaybackFrame(1f).lightPressed)
    }
}
