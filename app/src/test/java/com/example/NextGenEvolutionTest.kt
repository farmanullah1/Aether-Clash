package com.example

import com.example.engine.AiFighterProfile
import com.example.engine.CombatEngine
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.GameMode
import com.example.model.GhostDnaCodec
import com.example.model.GhostRivalRecord
import com.example.model.GhostRivalTier
import com.example.model.PlayerInputState
import com.example.model.ShadowGhostDna
import com.example.model.StageCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NextGenEvolutionTest {

    private fun sampleDna(id: String = "ghost_1"): ShadowGhostDna = ShadowGhostDna(
        replayId = id,
        fighterId = "seraph",
        sourceLabel = "SERAPH • Apex Test",
        styleTag = "RUSHDOWN GHOST",
        grade = "S",
        totalFrames = 900,
        aggression = 0.72f,
        guardRate = 0.38f,
        jumpRate = 0.22f,
        specialRate = 0.44f,
        heavyRate = 0.31f,
        grabRate = 0.14f,
        dodgeRate = 0.18f,
        prefersCloseRange = true
    )

    @Test
    fun ghostDnaCodec_roundTripsAndRejectsTamperedCodes() {
        val original = sampleDna("dna_roundtrip")
        val encoded = GhostDnaCodec.encode(original)
        assertTrue(encoded.startsWith(GhostDnaCodec.PREFIX))

        val decoded = GhostDnaCodec.decode(encoded)
        assertNotNull(decoded)
        assertTrue(decoded!!.replayId.startsWith("ghost_code_${original.fighterId}_"))
        assertEquals(original.fighterId, decoded.fighterId)
        assertEquals(original.styleTag, decoded.styleTag)
        assertEquals(original.grade, decoded.grade)
        assertEquals(original.aggression, decoded.aggression, 0.01f)
        assertEquals(original.guardRate, decoded.guardRate, 0.01f)

        assertNull(GhostDnaCodec.decode("BAD-PREFIX:abc:1234"))
        val tampered = encoded.dropLast(1) + if (encoded.last() == '0') "1" else "0"
        assertNull(GhostDnaCodec.decode(tampered))

        val second = sampleDna("dna_second").copy(fighterId = "titan")
        val listEncoded = GhostDnaCodec.encodeList(listOf(encoded, GhostDnaCodec.encode(second)))
        val listDecoded = GhostDnaCodec.decodeList(listEncoded)
        assertEquals(2, listDecoded.size)
        assertEquals("titan", listDecoded[1].fighterId)
    }

    @Test
    fun ghostRivalTier_promotesAndScalesAiProfile() {
        assertEquals(GhostRivalTier.ECHO, GhostRivalTier.fromRecord(0, 0))
        assertEquals(GhostRivalTier.VETERAN, GhostRivalTier.fromRecord(2, 0))
        assertEquals(GhostRivalTier.APEX, GhostRivalTier.fromRecord(4, 1))
        assertEquals(GhostRivalTier.NEMESIS, GhostRivalTier.fromRecord(6, 2))

        val dna = sampleDna()
        val echo = AiFighterProfile.fromGhostDna(dna, GhostRivalTier.ECHO)
        val nemesis = AiFighterProfile.fromGhostDna(dna, GhostRivalTier.NEMESIS)
        assertTrue(nemesis.blockPatienceDelta > echo.blockPatienceDelta)
        assertTrue(nemesis.rushLightBias > echo.rushLightBias)
        assertTrue(nemesis.exBias > echo.exBias)

        val records = mapOf(
            "g1" to GhostRivalRecord("g1", ghostWins = 5, ghostLosses = 2),
            "g2" to GhostRivalRecord("g2", ghostWins = 1, ghostLosses = 3)
        )
        val decoded = GhostRivalRecord.decodeMap(GhostRivalRecord.encodeMap(records))
        assertEquals(GhostRivalTier.NEMESIS, decoded["g1"]!!.tier)
        assertEquals(5, decoded["g1"]!!.ghostWins)
        assertEquals(2, decoded["g1"]!!.ghostLosses)
        assertEquals(GhostRivalTier.VETERAN, decoded["g2"]!!.tier)
    }

    @Test
    fun combatEngine_tracksIntroFlyInStrikerAssistAndDriveCancel() {
        val engine = CombatEngine(
            onSfx = {},
            onAnnounce = {},
            onSpark = {}
        )
        val initial = engine.startMatch(
            p1Fighter = FighterCatalog.byId("kaelen"),
            p2Fighter = FighterCatalog.byId("titan"),
            stageSpec = StageCatalog.byId("ruined_sector"),
            gameMode = GameMode.VERSUS,
            aiDifficulty = Difficulty.NORMAL,
            shadowGhostDna = sampleDna(),
            shadowGhostTier = GhostRivalTier.APEX,
            p1StrikerId = "sable"
        )
        assertTrue(initial.introFlyInActive)
        assertEquals("sable", initial.assistFighterId)
        assertEquals(GhostRivalTier.APEX.label, initial.activeGhostRivalTier)
        assertEquals(0, initial.stageDestructionLevel)

        // Advance past round intro countdown into live FIGHT phase
        var snap = initial
        repeat(180) {
            snap = engine.step(PlayerInputState(), PlayerInputState())
        }
        assertTrue(!snap.introFlyInActive)

        // Trigger Tag-Assist Striker call-in
        val afterAssist = engine.step(PlayerInputState(assistPressed = true), PlayerInputState())
        assertTrue(afterAssist.assistCooldownFraction > 0.9f)
        assertTrue(afterAssist.assistActiveFrames > 0)

        // Verify Drive-Cancel consumes 25 meter mid-attack in Training Lab (clean meter & idle dummy)
        engine.startMatch(
            p1Fighter = FighterCatalog.byId("kaelen"),
            p2Fighter = FighterCatalog.byId("titan"),
            stageSpec = StageCatalog.byId("ruined_sector"),
            gameMode = GameMode.TRAINING,
            aiDifficulty = Difficulty.NORMAL,
            p1StrikerId = "sable"
        )
        repeat(150) { engine.step(PlayerInputState(), PlayerInputState()) }
        engine.refillTrainingMeters()
        snap = engine.step(PlayerInputState(lightPressed = true), PlayerInputState())
        val meterBeforeCancel = snap.p1.ultimateMeter
        repeat(5) {
            snap = engine.step(PlayerInputState(), PlayerInputState())
        }
        val afterCancel = engine.step(PlayerInputState(driveCancelPressed = true), PlayerInputState())
        assertTrue(afterCancel.p1.ultimateMeter <= meterBeforeCancel - 24f)
        assertTrue(afterCancel.driveCancelFlashFrames > 0)
    }
}
