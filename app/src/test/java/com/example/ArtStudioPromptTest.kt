package com.example

import com.example.ai.ArtMode
import com.example.ai.ArtStylePreset
import com.example.ai.FALLBACK_ART_MODEL
import com.example.ai.FEATURED_ANDROID_CLASH_PROMPT
import com.example.ai.PRIMARY_ART_MODEL
import com.example.ai.artFileName
import com.example.ai.buildArenaConceptPrompt
import com.example.ai.buildEditPrompt
import com.example.ai.buildFighterPortraitPrompt
import com.example.ai.buildKeyArtPrompt
import com.example.ai.buildVictoryPosterPrompt
import com.example.ai.isTransientArtFailure
import com.example.ai.isTransientServerMessage
import com.example.ai.rgbToHex
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.GameMode
import com.example.model.MatchTelemetry
import com.example.model.StageCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtStudioPromptTest {

    @Test
    fun `portrait prompt includes fighter identity, hex palette, style, and optional twist`() {
        val kaelen = FighterCatalog.byId("kaelen")
        val prompt = buildFighterPortraitPrompt(
            fighter = kaelen,
            style = ArtStylePreset.CYBER_ANIME,
            customTwist = "rainy rooftop lightning"
        )
        assertTrue(prompt.contains("Kaelen"))
        assertTrue(prompt.contains("Karate"))
        assertTrue(prompt.contains("karate gi"))
        assertTrue(prompt.contains(rgbToHex(kaelen.primaryOutfitRgb)))
        assertTrue(prompt.contains(rgbToHex(kaelen.energyRgb)))
        assertTrue(prompt.contains("Thunder Palm"))
        assertTrue(prompt.contains(ArtStylePreset.CYBER_ANIME.directive))
        assertTrue(prompt.contains("rainy rooftop lightning"))
        assertTrue(prompt.contains("No text"))
    }

    @Test
    fun `arena concept prompt includes stage palette, hazard, and empty-stage guard`() {
        val forge = StageCatalog.byId("volcanic_forge")
        val prompt = buildArenaConceptPrompt(
            stage = forge,
            style = ArtStylePreset.REALISTIC_CINEMATIC,
            customTwist = ""
        )
        assertTrue(prompt.contains(forge.name))
        assertTrue(prompt.contains(forge.environmentDetails))
        assertTrue(prompt.contains("Edge Heat"))
        assertTrue(prompt.contains(rgbToHex(forge.skyTopRgb)))
        assertTrue(prompt.contains(rgbToHex(forge.rimLightRgb)))
        assertTrue(prompt.contains("no fighters"))
        assertFalse(prompt.contains("Creative direction:"))
    }

    @Test
    fun `victory poster prompt embeds exact telemetry, headline variants, and grade`() {
        val kaelen = FighterCatalog.byId("kaelen")
        val mira = FighterCatalog.byId("mira")
        val stage = StageCatalog.byId("neon_rooftop")
        val telemetry = MatchTelemetry(
            p1FighterId = "kaelen",
            p2FighterId = "mira",
            stageId = "neon_rooftop",
            difficulty = Difficulty.HARD,
            gameMode = GameMode.ARCADE,
            p1Won = true,
            p1RoundsWon = 2,
            p2RoundsWon = 0,
            p1DamageDealt = 1980f,
            p2DamageDealt = 420f,
            p1MaxCombo = 7,
            p1LightHits = 12,
            p1HeavyHits = 4,
            p1SpecialsUsed = 3,
            p1SpecialsHit = 3,
            p1GrabsLanded = 1,
            p1UltimatesUsed = 1,
            p1BlocksSucceeded = 4,
            p1PerfectBlocks = 2,
            p1WhiffedAttacks = 2,
            totalMatchSeconds = 54
        )
        val champPrompt = buildVictoryPosterPrompt(
            telemetry = telemetry,
            p1 = kaelen,
            p2 = mira,
            stage = stage,
            matchGrade = "S",
            isArcadeChampion = true,
            style = ArtStylePreset.ARCADE_KEY_ART,
            customTwist = "gold confetti"
        )
        assertTrue(champPrompt.contains("ARCADE CHAMPION"))
        assertTrue(champPrompt.contains("KAELEN VS MIRA"))
        assertTrue(champPrompt.contains("2-0"))
        assertTrue(champPrompt.contains("7X COMBO"))
        assertTrue(champPrompt.contains("1980 DMG"))
        assertTrue(champPrompt.contains("GRADE S"))
        assertTrue(champPrompt.contains("gold confetti"))

        val lossPrompt = buildVictoryPosterPrompt(
            telemetry = telemetry.copy(p1Won = false, p1RoundsWon = 0, p2RoundsWon = 2),
            p1 = kaelen,
            p2 = mira,
            stage = stage,
            matchGrade = "C",
            isArcadeChampion = false,
            style = ArtStylePreset.COMIC_INK,
            customTwist = ""
        )
        assertTrue(lossPrompt.contains("REMATCH CALL"))
        assertTrue(lossPrompt.contains("Foreground focal hero: Mira"))
        assertTrue(lossPrompt.contains("GRADE C"))
    }

    @Test
    fun `rgbToHex, artFileName sanitization, and edit prompt guards behave safely`() {
        assertEquals("#000000", rgbToHex(floatArrayOf(-0.2f, 0f, 0f)))
        assertEquals("#FFFFFF", rgbToHex(floatArrayOf(1.5f, 1f, 1f)))
        assertEquals("#00E5FF", rgbToHex(floatArrayOf(0f, 0.9f, 1f)).replace("E6", "E5"))

        assertEquals("portrait_kaelen.png", artFileName(ArtMode.FIGHTER_PORTRAIT, "Kaelen"))
        assertEquals("portrait_etcpasswd.png", artFileName(ArtMode.FIGHTER_PORTRAIT, "../etc/passwd"))
        assertEquals("portrait_default.png", artFileName(ArtMode.FIGHTER_PORTRAIT, "///"))
        assertEquals("stage_neon_rooftop.png", artFileName(ArtMode.ARENA_CONCEPT, "neon_rooftop"))
        assertEquals("poster_last.png", artFileName(ArtMode.VICTORY_POSTER, "anything"))

        val edit = buildEditPrompt(ArtMode.ARENA_CONCEPT, "add stormy lightning")
        assertTrue(edit.contains("add stormy lightning"))
        assertTrue(edit.contains("empty of characters"))
    }

    @Test
    fun `model identifiers and transient failure classifier obey fallback policy`() {
        assertEquals("gemini-nano-banana-3", PRIMARY_ART_MODEL)
        assertEquals("gemini-nano-banana-2.1", FALLBACK_ART_MODEL)

        assertTrue(isTransientServerMessage("HTTP 429 Too Many Requests"))
        assertTrue(isTransientServerMessage("503 Service Unavailable"))
        assertTrue(isTransientServerMessage("504 Deadline Exceeded"))
        assertTrue(isTransientServerMessage("Model temporarily overloaded"))
        assertTrue(isTransientServerMessage("RESOURCE_EXHAUSTED"))

        assertFalse(isTransientServerMessage("HTTP 400 Invalid argument"))
        assertFalse(isTransientServerMessage("401 Unauthorized"))
        assertFalse(isTransientServerMessage("403 Permission denied: billing disabled"))
        assertFalse(isTransientServerMessage("404 Model not found"))
        assertFalse(isTransientServerMessage("App Check token was rejected (503)"))
        assertFalse(isTransientArtFailure(IllegalArgumentException("429 simulated client error")))
    }

    @Test
    fun `key art mode, UE5 preset, verbatim prompt, filename, and edit guard are configured`() {
        assertTrue(ArtMode.KEY_ART.isWide)
        assertEquals("KEY ART", ArtMode.KEY_ART.label)
        assertEquals("key_art_main.png", artFileName(ArtMode.KEY_ART, "main"))
        assertEquals("key_art_main.png", artFileName(ArtMode.KEY_ART, "../override"))

        assertTrue(FEATURED_ANDROID_CLASH_PROMPT.contains("Unreal Engine 5"))
        assertTrue(FEATURED_ANDROID_CLASH_PROMPT.contains("sleek and white with gold accents"))
        assertTrue(FEATURED_ANDROID_CLASH_PROMPT.contains("glowing blue energy blade"))
        assertTrue(FEATURED_ANDROID_CLASH_PROMPT.contains("dark-chrome war machine"))
        assertTrue(FEATURED_ANDROID_CLASH_PROMPT.contains("exposed hydraulic pistons"))
        assertTrue(FEATURED_ANDROID_CLASH_PROMPT.contains("glowing red visor"))
        assertTrue(FEATURED_ANDROID_CLASH_PROMPT.contains("ruined, neon-lit cyberpunk cityscape"))
        assertTrue(FEATURED_ANDROID_CLASH_PROMPT.contains("ray-traced reflections on wet pavement"))

        val defaultPrompt = buildKeyArtPrompt(ArtStylePreset.UE5_CINEMATIC, "")
        assertTrue(defaultPrompt.contains(FEATURED_ANDROID_CLASH_PROMPT))
        assertTrue(defaultPrompt.contains("left-third safe zone"))
        assertTrue(defaultPrompt.contains("No text"))
        assertTrue(defaultPrompt.contains(ArtStylePreset.UE5_CINEMATIC.directive))

        val customPrompt = buildKeyArtPrompt(ArtStylePreset.CYBER_ANIME, "Heavy rain over neon towers")
        assertTrue(customPrompt.contains("Heavy rain over neon towers."))
        assertTrue(customPrompt.contains(ArtStylePreset.CYBER_ANIME.directive))

        val editPrompt = buildEditPrompt(ArtMode.KEY_ART, "more shattering glass")
        assertTrue(editPrompt.contains("more shattering glass"))
        assertTrue(editPrompt.contains("left-third safe zone"))
    }
}
