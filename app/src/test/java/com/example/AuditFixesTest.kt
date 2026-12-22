package com.example

import com.example.ai.ArtStatusBanner
import com.example.ai.buildCoachMatchKey
import com.example.ai.computeInSampleSize
import com.example.ai.isTransientAiFailure
import com.example.ai.isTransientServerMessage
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.GameMode
import com.example.model.MatchTelemetry
import com.example.model.StageCatalog
import com.example.ui.components.computeAdaptiveGridColumns
import com.example.ui.screens.calloutHapticKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuditFixesTest {

    private fun baseTelemetry() = MatchTelemetry(
        p1FighterId = "seraph",
        p2FighterId = "titan",
        stageId = "ruined_sector",
        difficulty = Difficulty.NORMAL,
        gameMode = GameMode.VERSUS,
        p1Won = true,
        p1RoundsWon = 2,
        p2RoundsWon = 1,
        p1DamageDealt = 1850f,
        p2DamageDealt = 1400f,
        p1MaxCombo = 4,
        p1LightHits = 10,
        p1HeavyHits = 4,
        p1SpecialsUsed = 3,
        p1SpecialsHit = 2,
        p1GrabsLanded = 1,
        p1UltimatesUsed = 0,
        p1BlocksSucceeded = 5,
        p1PerfectBlocks = 2,
        p1WhiffedAttacks = 3,
        totalMatchSeconds = 68
    )

    @Test
    fun `calloutHapticKey stays constant while decaying and changes on repeated identical callout`() {
        assertNull(calloutHapticKey(null, 30, 100L))
        assertNull(calloutHapticKey("", 30, 100L))
        assertNull(calloutHapticKey("PARRY!", 0, 100L))
        assertNull(calloutHapticKey("PARRY!", -1, 100L))

        val startKey = calloutHapticKey("PARRY!", 34, 100L)
        val midKey = calloutHapticKey("PARRY!", 24, 110L)
        val lastFrameKey = calloutHapticKey("PARRY!", 1, 133L)
        assertEquals(startKey, midKey)
        assertEquals(startKey, lastFrameKey)

        // Repeated identical PARRY! triggered before the prior banner expired resets calloutFrames to 34
        val repeatKey = calloutHapticKey("PARRY!", 34, 111L)
        assertNotEquals(startKey, repeatKey)

        // Different label with identical expiry tick remains distinct
        val otherLabelKey = calloutHapticKey("WALL BOUNCE!", 34, 100L)
        assertNotEquals(startKey, otherLabelKey)
    }

    @Test
    fun `buildCoachMatchKey distinguishes stageId and p1Won`() {
        val base = baseTelemetry()
        assertEquals(buildCoachMatchKey(base), buildCoachMatchKey(base.copy()))
        assertNotEquals(
            buildCoachMatchKey(base),
            buildCoachMatchKey(base.copy(stageId = "neon_rooftop"))
        )
        assertNotEquals(
            buildCoachMatchKey(base),
            buildCoachMatchKey(base.copy(p1Won = false))
        )
    }

    @Test
    fun `computeInSampleSize never exceeds requested max dimension`() {
        assertEquals(1, computeInSampleSize(0, 0, 256))
        assertEquals(1, computeInSampleSize(256, 256, 256))
        assertEquals(2, computeInSampleSize(257, 256, 256))
        assertEquals(2, computeInSampleSize(512, 512, 256))
        assertEquals(4, computeInSampleSize(1024, 1024, 256))
        assertEquals(2, computeInSampleSize(1024, 576, 512))
        assertEquals(8, computeInSampleSize(4096, 512, 512))
        assertEquals(1, computeInSampleSize(1280, 720, 1280))
        assertEquals(2, computeInSampleSize(2560, 1440, 1280))
        assertEquals(1, computeInSampleSize(1024, 1024, 0))
    }

    @Test
    fun `shared transient AI failure classifier treats 404 as non-transient by default`() {
        assertTrue(isTransientServerMessage("429 Too Many Requests"))
        assertTrue(isTransientServerMessage("503 Service Unavailable"))
        assertTrue(isTransientServerMessage("504 gateway timeout"))
        assertTrue(isTransientServerMessage("temporarily overloaded due to high demand"))

        assertFalse(isTransientServerMessage("400 Bad Request"))
        assertFalse(isTransientServerMessage("401 Unauthorized"))
        assertFalse(isTransientServerMessage("403 Forbidden"))
        assertFalse(isTransientServerMessage("404 Model not found"))
        assertFalse(isTransientServerMessage("404 unavailable"))
        assertTrue(isTransientServerMessage("404 unavailable", treatNotFoundAsNonTransient = false))
        assertFalse(isTransientServerMessage("App Check rejected (503)"))
        assertFalse(isTransientServerMessage(null))
        assertFalse(isTransientAiFailure(IllegalStateException("503 Service Unavailable")))
    }

    @Test
    fun `ArtStatusBanner defaults to non-warning severity`() {
        val success = ArtStatusBanner("Saved")
        assertFalse(success.isWarning)
        assertEquals("Saved", success.message)

        val warning = ArtStatusBanner("Generation canceled.", isWarning = true)
        assertTrue(warning.isWarning)
    }

    @Test
    fun `computeAdaptiveGridColumns scales cleanly across landscape and split-screen widths`() {
        // Stage select grid (minCell = 175dp, spacing = 10dp, step = 185dp)
        assertEquals(4, computeAdaptiveGridColumns(920f, 175f, 10f))
        assertEquals(4, computeAdaptiveGridColumns(760f, 175f, 10f))
        assertEquals(3, computeAdaptiveGridColumns(729f, 175f, 10f))
        assertEquals(3, computeAdaptiveGridColumns(545f, 175f, 10f))
        assertEquals(2, computeAdaptiveGridColumns(544f, 175f, 10f))
        assertEquals(2, computeAdaptiveGridColumns(300f, 175f, 10f))

        // Character select roster grid (minCell = 98dp, spacing = 8dp, step = 106dp)
        assertEquals(4, computeAdaptiveGridColumns(424f, 98f, 8f))
        assertEquals(3, computeAdaptiveGridColumns(330f, 98f, 8f))
        assertEquals(2, computeAdaptiveGridColumns(256f, 98f, 8f))

        // Guard rails and degenerate inputs
        assertEquals(2, computeAdaptiveGridColumns(0f, 100f, 8f))
        assertEquals(2, computeAdaptiveGridColumns(-50f, 100f, 8f))
        assertEquals(2, computeAdaptiveGridColumns(800f, 0f, 8f))
        assertEquals(1, computeAdaptiveGridColumns(0f, 100f, 8f, minColumns = 0, maxColumns = 4))
        assertEquals(5, computeAdaptiveGridColumns(800f, 100f, 8f, minColumns = 5, maxColumns = 2))
        assertEquals(4, computeAdaptiveGridColumns(400f, 100f, -10f))
    }

    @Test
    fun `fighter and stage catalog ARGB tokens are all opaque 32-bit colors`() {
        assertTrue(FighterCatalog.fighters.isNotEmpty())
        FighterCatalog.fighters.forEach { fighter ->
            assertEquals(
                "Fighter ${fighter.id} accentColorArgb must be 0xFFRRGGBB",
                0xFFL,
                fighter.accentColorArgb ushr 24
            )
        }

        assertTrue(StageCatalog.stages.isNotEmpty())
        StageCatalog.stages.forEach { stage ->
            assertEquals(
                "Stage ${stage.id} badgeColorArgb must be 0xFFRRGGBB",
                0xFFL,
                stage.badgeColorArgb ushr 24
            )
        }
    }
}

