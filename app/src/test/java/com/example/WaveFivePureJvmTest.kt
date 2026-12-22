package com.example

import com.example.engine.CombatEngine
import com.example.engine.MatchReplayFrame
import com.example.engine.MatchReplayMetadata
import com.example.engine.MatchReplayTape
import com.example.engine.ReplayRunEntry
import com.example.model.CardBorderId
import com.example.model.ColorblindPaletteId
import com.example.model.CustomMatchRuleset
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterSkinId
import com.example.model.GameMode
import com.example.model.MatchModifier
import com.example.model.MusicMoodId
import com.example.model.PlayerBadgeId
import com.example.model.PlayerCustomization
import com.example.model.PlayerInputState
import com.example.model.PlayerTitleId
import com.example.model.SfxPackId
import com.example.model.StageCatalog
import com.example.model.StageMoodId
import com.example.model.UiAccentThemeId
import com.example.model.VfxHueId
import com.example.model.applySkinAndVfx
import com.example.model.applyStageMood
import com.example.model.mergeCustomizations
import com.example.model.resolveMirrorP2Skin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveFivePureJvmTest {

    @Test
    fun skinVfxAndMoodTinting_modifyColorsWithoutMutatingBaseCatalog() {
        val baseFighter = FighterCatalog.fighters.first()
        val origPrimary = baseFighter.primaryOutfitRgb.copyOf()
        val origEnergy = baseFighter.energyRgb.copyOf()

        val tinted = applySkinAndVfx(baseFighter, FighterSkinId.EMBER, VfxHueId.SOLAR_GOLD)
        assertEquals(baseFighter.id, tinted.id)
        assertEquals(VfxHueId.SOLAR_GOLD.swatchHex, tinted.accentColorArgb)
        assertNotEquals(origPrimary[0], tinted.primaryOutfitRgb[0], 0.001f)
        assertNotEquals(origEnergy[1], tinted.energyRgb[1], 0.001f)
        // Base fighter remains unmutated
        assertEquals(origPrimary[0], baseFighter.primaryOutfitRgb[0], 0.0001f)
        assertEquals(origEnergy[1], baseFighter.energyRgb[1], 0.0001f)

        val baseStage = StageCatalog.stages.first()
        val origSky = baseStage.skyTopRgb.copyOf()
        val moodStage = applyStageMood(baseStage, StageMoodId.ECLIPSE)
        assertEquals(baseStage.id, moodStage.id)
        assertNotEquals(origSky[0], moodStage.skyTopRgb[0], 0.001f)
        assertEquals(origSky[0], baseStage.skyTopRgb[0], 0.0001f)
    }

    @Test
    fun mirrorMatchAutoContrast_shiftsIdenticalSkinOnlyOnMirror() {
        assertEquals(
            FighterSkinId.EMBER,
            resolveMirrorP2Skin(FighterSkinId.ORIGINAL, FighterSkinId.ORIGINAL, isMirrorMatch = true)
        )
        assertEquals(
            FighterSkinId.ASTRAL,
            resolveMirrorP2Skin(FighterSkinId.EMBER, FighterSkinId.EMBER, isMirrorMatch = true)
        )
        assertEquals(
            FighterSkinId.OBSIDIAN,
            resolveMirrorP2Skin(FighterSkinId.ASTRAL, FighterSkinId.ASTRAL, isMirrorMatch = true)
        )
        assertEquals(
            FighterSkinId.ORIGINAL,
            resolveMirrorP2Skin(FighterSkinId.OBSIDIAN, FighterSkinId.OBSIDIAN, isMirrorMatch = true)
        )
        // Distinct skins or non-mirror matches stay untouched
        assertEquals(
            FighterSkinId.ORIGINAL,
            resolveMirrorP2Skin(FighterSkinId.ASTRAL, FighterSkinId.ORIGINAL, isMirrorMatch = true)
        )
        assertEquals(
            FighterSkinId.ORIGINAL,
            resolveMirrorP2Skin(FighterSkinId.ORIGINAL, FighterSkinId.ORIGINAL, isMirrorMatch = false)
        )
    }

    @Test
    fun colorblindPalettes_haveDistinctValid8DigitArgbHexValues() {
        ColorblindPaletteId.entries.forEach { pal ->
            assertNotEquals("P1 and P2 bar must differ for $pal", pal.p1BarHex, pal.p2BarHex)
            assertNotEquals("Hitbox and hurtbox must differ for $pal", pal.hitboxHex, pal.hurtboxHex)
            assertNotEquals("Plus and minus chips must differ for $pal", pal.plusHex, pal.minusHex)
            // Alpha byte should be 0xFF (opaque) for crisp HUD readability
            assertEquals("Opaque minusHex for $pal", 0xFFL, (pal.minusHex ushr 24) and 0xFFL)
        }
        assertEquals(0xFFF0ABFCL, ColorblindPaletteId.TEAL_MAGENTA.minusHex)
    }

    @Test
    fun customMatchRuleset_sanitizeAndCompactRoundTrip() {
        val raw = CustomMatchRuleset(
            roundsToWin = 9,
            roundTimerSec = 45, // snaps to 60
            startingMeter = 70f, // snaps to 50
            damageScale = 2.5f, // snaps to 1.5
            modifiers = setOf(MatchModifier.LOW_GRAVITY, MatchModifier.GLASS_CANNON)
        )
        val sanitized = raw.sanitized
        assertEquals(3, sanitized.roundsToWin)
        assertEquals(60, sanitized.roundTimerSec)
        assertEquals(50f, sanitized.startingMeter, 0.001f)
        assertEquals(1.5f, sanitized.damageScale, 0.001f)
        assertFalse(sanitized.isStandard)

        val encoded = sanitized.encodeCompact()
        val decoded = CustomMatchRuleset.decodeCompact(encoded)
        assertEquals(sanitized, decoded)
        assertEquals(CustomMatchRuleset.STANDARD, CustomMatchRuleset.decodeCompact("corrupt"))
    }

    @Test
    fun combatEngine_appliesCustomRulesetMeterInfiniteTimerAndModifiers() {
        val f1 = FighterCatalog.fighters[0]
        val f2 = FighterCatalog.fighters[1]
        val stage = StageCatalog.stages[0]

        val rules = CustomMatchRuleset(
            roundsToWin = 3,
            roundTimerSec = 0, // infinite
            startingMeter = 100f,
            damageScale = 1.5f,
            modifiers = setOf(MatchModifier.LOW_GRAVITY, MatchModifier.TURBO_SPEED, MatchModifier.HYPER_METER)
        )
        val engine = CombatEngine(onSfx = {}, onAnnounce = {}, onSpark = {})
        val startSnap = engine.startMatch(
            p1Fighter = f1,
            p2Fighter = f2,
            stageSpec = stage,
            gameMode = GameMode.VERSUS,
            aiDifficulty = Difficulty.NORMAL,
            isP2Human = true,
            customRuleset = rules
        )
        assertEquals(100f, startSnap.p1.ultimateMeter, 0.01f)
        assertEquals(100f, startSnap.p2.ultimateMeter, 0.01f)
        assertEquals(99, startSnap.timerSeconds)

        // Advance past intro and verify infinite timer does not count down
        repeat(150) {
            engine.step(PlayerInputState(), PlayerInputState())
        }
        val afterWait = engine.step(PlayerInputState(), PlayerInputState())
        assertEquals(99, afterWait.timerSeconds)
    }

    @Test
    fun combatEngine_turboSpeedIncreasesMovementAndLowGravityExtendsAirTime() {
        val f1 = FighterCatalog.fighters[0]
        val f2 = FighterCatalog.fighters[1]
        val stage = StageCatalog.stages[0]

        val baseEngine = CombatEngine(onSfx = {}, onAnnounce = {}, onSpark = {})
        baseEngine.startMatch(f1, f2, stage, GameMode.VERSUS, Difficulty.NORMAL, isP2Human = true)
        repeat(130) { baseEngine.step(PlayerInputState(), PlayerInputState()) }
        val baseStartX = baseEngine.step(PlayerInputState(), PlayerInputState()).p1.x
        repeat(20) { baseEngine.step(PlayerInputState(moveX = 1f), PlayerInputState()) }
        val baseDeltaX = baseEngine.step(PlayerInputState(), PlayerInputState()).p1.x - baseStartX

        val turboEngine = CombatEngine(onSfx = {}, onAnnounce = {}, onSpark = {})
        turboEngine.startMatch(
            f1, f2, stage, GameMode.VERSUS, Difficulty.NORMAL, isP2Human = true,
            customRuleset = CustomMatchRuleset(modifiers = setOf(MatchModifier.TURBO_SPEED, MatchModifier.LOW_GRAVITY))
        )
        repeat(130) { turboEngine.step(PlayerInputState(), PlayerInputState()) }
        val turboStartX = turboEngine.step(PlayerInputState(), PlayerInputState()).p1.x
        repeat(20) { turboEngine.step(PlayerInputState(moveX = 1f), PlayerInputState()) }
        val turboDeltaX = turboEngine.step(PlayerInputState(), PlayerInputState()).p1.x - turboStartX

        assertTrue("Turbo speed ($turboDeltaX) should move farther than base ($baseDeltaX)", turboDeltaX > baseDeltaX + 0.05f)

        // Low-gravity jump air time comparison
        baseEngine.step(PlayerInputState(jumpPressed = true), PlayerInputState())
        turboEngine.step(PlayerInputState(jumpPressed = true), PlayerInputState())
        var baseAirFrames = 0
        var turboAirFrames = 0
        repeat(80) {
            if (baseEngine.step(PlayerInputState(), PlayerInputState()).p1.y > 0.01f) baseAirFrames++
            if (turboEngine.step(PlayerInputState(), PlayerInputState()).p1.y > 0.01f) turboAirFrames++
        }
        assertTrue("Low gravity ($turboAirFrames) should stay airborne longer than base ($baseAirFrames)", turboAirFrames > baseAirFrames)
    }

    @Test
    fun replayTape_roundTripsCustomRulesetHeaderAndHandlesLegacyReplays() {
        val rules = CustomMatchRuleset(
            roundsToWin = 1,
            roundTimerSec = 60,
            startingMeter = 50f,
            damageScale = 0.75f,
            modifiers = setOf(MatchModifier.HYPER_METER)
        )
        val tape = MatchReplayTape(
            metadata = MatchReplayMetadata(
                id = "r_wave5",
                timestampMillis = 123456L,
                p1FighterId = "kairo",
                p2FighterId = "nyx",
                stageId = "neon_rift",
                mode = GameMode.VERSUS,
                difficulty = Difficulty.HARD,
                isP2Human = true,
                stageHazardsEnabled = false,
                p1Won = true,
                p1RoundsWon = 1,
                p2RoundsWon = 0,
                grade = "S",
                totalFrames = 10,
                customRulesetCompact = rules.encodeCompact()
            ),
            runs = listOf(ReplayRunEntry(10, MatchReplayFrame(0f, 0, 0f, 0f, 0, 0f)))
        )

        val encoded = tape.encode()
        assertTrue(encoded.contains("rsc="))
        val decoded = MatchReplayTape.decode(encoded)
        assertNotNull(decoded)
        assertEquals(rules, CustomMatchRuleset.decodeCompact(decoded!!.metadata.customRulesetCompact))

        // Legacy replay without rsc= line decodes cleanly to STANDARD
        val legacyEncoded = encoded.lineSequence().filterNot { it.startsWith("rsc=") }.joinToString("\n")
        val legacyDecoded = MatchReplayTape.decode(legacyEncoded)
        assertNotNull(legacyDecoded)
        assertEquals("", legacyDecoded!!.metadata.customRulesetCompact)
        assertEquals(CustomMatchRuleset.STANDARD, CustomMatchRuleset.decodeCompact(legacyDecoded.metadata.customRulesetCompact))
    }

    @Test
    fun playerCustomization_skinSerializationSanitizationAndLwwMerge() {
        val base = PlayerCustomization()
            .withFighterSkin("kairo", FighterSkinId.ASTRAL, 100L)
            .withFighterSkin("nyx", FighterSkinId.OBSIDIAN, 120L)
            .withFighterSkin("kairo", FighterSkinId.ORIGINAL, 130L)
        assertEquals(FighterSkinId.ORIGINAL, base.skinFor("kairo"))
        assertEquals(FighterSkinId.OBSIDIAN, base.skinFor("nyx"))

        val serialized = PlayerCustomization.serializeFighterSkins(base.fighterSkins)
        val parsed = PlayerCustomization.parseFighterSkins(serialized)
        assertEquals(mapOf("nyx" to FighterSkinId.OBSIDIAN), parsed)

        val older = PlayerCustomization(
            uiAccentTheme = UiAccentThemeId.AETHER_CYAN,
            playerCallsign = "OldName",
            announcerPitch = 0.2f, // sanitized to 0.6f
            announcerSpeed = 2.0f, // sanitized to 1.35f
            updatedAtMillis = 500L
        )
        val newer = PlayerCustomization(
            uiAccentTheme = UiAccentThemeId.SOLAR_GOLD,
            colorblindPalette = ColorblindPaletteId.BLUE_AMBER,
            playerCallsign = "bad@email.com",
            titleId = PlayerTitleId.FRAME_WIZARD,
            badgeId = PlayerBadgeId.CROWN,
            cardBorderId = CardBorderId.GOLD,
            musicMood = MusicMoodId.ECLIPSE_BASS,
            sfxPack = SfxPackId.HEAVY_BASS,
            announcerPitch = 1.1f,
            announcerSpeed = 0.9f,
            updatedAtMillis = 900L
        )

        val merged = mergeCustomizations(older, newer)
        assertEquals(UiAccentThemeId.SOLAR_GOLD, merged.uiAccentTheme)
        assertEquals(ColorblindPaletteId.BLUE_AMBER, merged.colorblindPalette)
        assertFalse(merged.playerCallsign.contains("@"))
        assertEquals(PlayerTitleId.FRAME_WIZARD, merged.titleId)
        assertEquals(PlayerBadgeId.CROWN, merged.badgeId)
        assertEquals(CardBorderId.GOLD, merged.cardBorderId)
        assertEquals(MusicMoodId.ECLIPSE_BASS, merged.musicMood)
        assertEquals(SfxPackId.HEAVY_BASS, merged.sfxPack)
        assertEquals(0.60f, older.sanitized().announcerPitch, 0.001f)
        assertEquals(1.35f, older.sanitized().announcerSpeed, 0.001f)
    }
}
